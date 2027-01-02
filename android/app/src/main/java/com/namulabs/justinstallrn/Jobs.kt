// 설치 줄: 하나씩 차례로 · 알림 · 기록과 되돌리기
package com.namulabs.justinstallrn

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.DocumentsContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.namulabs.justinstallrn.core.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class Job(val label: String, val pkg: String, val version: String, way: Way, val opts: Opts, /** 원래 파일 (설치 뒤 지우기용) */ val sources: List<Uri> = emptyList(), val plan: Plan? = null, val undoOf: Long = 0, val load: () -> Pair<Pack, Set<String>>) {
    enum class St { WAIT, WORK, DONE, FAIL }
    /** 무선 디버깅을 켤 수 없으면 일반 설치로 바뀜 */ var way by mutableStateOf(way); internal set
    var state by mutableStateOf(St.WAIT); internal set
    var step by mutableStateOf(""); internal set
    var progress by mutableStateOf<Float?>(null); internal set
    var text by mutableStateOf(""); internal set
    /** 시스템이 준 글 그대로 (시험 · 기록용) */ var raw = ""; internal set
    /** 준비하는 동안 그만두기. 옛 앱을 지웠거나 설치가 끝난 뒤에는 멈추지 않음 */
    @Volatile var stop = false; /** 시험용: 단계마다 불림 */ var probe: ((String) -> Unit)? = null
    var canStop by mutableStateOf(true); internal set
    val live get() = state == St.WAIT || state == St.WORK
    /** 개발자 확인에 막힘: 다른 길을 눌러 이어 갈 수 있음 (그때까지 파일을 남겨 둠) */ val refused get() = state == St.FAIL && way == Way.NORMAL && Verdict.refused(raw)
}

object Jobs {
    val list = mutableStateListOf<Job>()
    val running get() = list.any { it.live }
    private var worker: Thread? = null; private val gate = Object()
    fun init(c: Context) { if (Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java).run { createNotificationChannel(NotificationChannel("work", t("설치 진행", "Installing"), NotificationManager.IMPORTANCE_LOW)); createNotificationChannel(NotificationChannel("ask", t("확인이 필요한 일", "Needs your answer"), NotificationManager.IMPORTANCE_HIGH)) } }

    fun add(vararg j: Job) = ui { list.addAll(j); WorkService.start(); synchronized(gate) { if (worker == null) worker = Thread(::loop, "installs").apply { start() } } }
    /** 그만두기: Android 의 답을 기다리는 중이어도 바로 (Play 스토어가 스스로 업데이트되면 답이 영영 오지 않기도 함) */
    fun stop(j: Job) { j.stop = true; if (j.canStop) SessionWay.giveUp() }
    fun cancelWaiting() { list.removeAll { it.state == Job.St.WAIT } }
    fun clear() { list.removeAll { !it.live }; Flow.tidy() }
    /** 막힌 것을 고른 길로 다시 */
    fun again(j: Job, w: Way) { list.remove(j); add(Job(j.label, j.pkg, j.version, w, j.opts, j.sources, j.plan, j.undoOf, j.load)) }
    private fun loop() {
        while (true) {
            val j = onUi { list.find { it.state == Job.St.WAIT }?.also { it.state = Job.St.WORK } }
            if (j == null) { synchronized(gate) { worker = null }; if (onUi { list.any { it.state == Job.St.WAIT } }) { synchronized(gate) { if (worker != null) return; worker = Thread.currentThread() }; continue }; Once.rest(); ui { WorkService.stop(); Flow.tidy() }; return }
            val r = try { run(j) } catch (e: Throwable) { Log.e("job", e); Result(false, e.say(), e.toString()) }
            Log.i("설치 ${j.way} ${if (r.ok) "성공" else "실패 " + r.raw.take(200)}")
            ui { j.state = if (r.ok) Job.St.DONE else Job.St.FAIL; j.text = r.text; j.raw = r.raw; j.progress = null; j.step = ""; Ways.tick++ }
        }
    }
    private fun <T> onUi(a: () -> T): T { val q = java.util.concurrent.FutureTask(a); ui { q.run() }; return q.get() }

    private fun run(j: Job): Result {
        if (!Ways.mainUser) throw NotMain
        fun step(s: String, f: Float? = null) { j.probe?.invoke(s); if (j.stop && j.canStop) throw Say("설치를 그만두었습니다", "The install was cancelled"); ui { j.step = s; j.progress = f } }
        fun hold() = onUi { j.canStop = false }
        /** 디버깅을 켤 수 없어 일반 설치로 바꾼 까닭 */ var instead: String? = null; var held = false; var gone = false
        step(t("파일을 준비하는 중", "Getting the files ready")); val (pack, chosen) = j.load(); val o = j.opts; val notes = ArrayList<String>(); val work = File(App.ctx.cacheDir, "work").apply { mkdirs() }; var made: File? = null
        try {
            val pkg = j.plan?.pkg ?: pack.pkg; val before = Installed.now(pkg); var kept: Kept? = null
            if (before != null && !before.system && (o.keepOld || o.fresh)) { step(t("지금 버전을 보관하는 중", "Keeping the current version"), 0f); try { kept = Vault.saveInstalled(pkg) { step(t("지금 버전을 보관하는 중", "Keeping the current version"), it) } } catch (e: Exception) { notes += t("지금 버전은 보관하지 못했습니다: ", "The current version couldn't be kept: ") + e.say(); if (o.fresh) throw Say("옛 앱을 보관하지 못해 지우지 않았습니다. " + (if (isKo()) e.say() else ""), "The old app couldn't be kept, so it was not removed. " + (if (isKo()) "" else e.say())) } }
            var files = pack.chosen(chosen).map { it.file }; var code = pack.main.code
            if (j.plan != null) { step(t("앱을 바꾸는 중", "Changing the app"), 0f); made = File(work, "made-${System.nanoTime()}.apk"); Edit.build(pack.chosen(chosen), j.plan, MyKey.get(), made) { step(t("앱을 바꾸는 중", "Changing the app"), it) }.forEach { notes += it.t() }; files = listOf(made); code = j.plan.code ?: code }
            val sh = if (!j.way.shell) null else if (j.way != Way.ADB || !Once.wanted) Ways.shell(j.way) else try { Once.open({ j.stop && j.canStop }) { step(it) }.also { held = true } } catch (e: NoDebug) {
                if (Options.shellOnly(o)) throw Say(e.why.ko + ". 고르신 옵션은 일반 설치로는 되지 않아 설치하지 않았습니다", e.why.en + ". The options you picked don't work in a normal install, so nothing was installed")
                instead = t(e.why.ko + ". 그래서 Android 의 설치 창을 썼습니다", e.why.en + ". Used Android's install window instead"); onUi { j.way = Way.NORMAL }; null }
            val inherit = if (pack.base == null) pkg else null
            if (o.fresh && before != null) { step(t("옛 앱을 지우는 중", "Removing the old app")); val r = if (sh != null) ShellWay.uninstall(sh, pkg, false) else SessionWay.uninstall(pkg); if (!r.ok) return r.also { note(j, pkg, before, code, it, kept) }; hold(); gone = true }
            step(t("설치하는 중", "Installing"), 0f); var r = if (sh != null) ShellWay.install(sh, files, o, inherit) { step(t("설치하는 중", "Installing"), it) } else SessionWay.install(files, o, inherit, j.plan?.label ?: j.label) { step(t("설치하는 중", "Installing"), it) }
            // (줄에는 앞쪽만 보이므로 이 말을 먼저) 검증 서비스를 꺼 둔 채 설치가 막히면 그 때문일 수 있으니 도로 켬. 정말 켜졌을 때만 켰다고 말함
            if (!r.ok && Policy.verifierOff && RiskCore.maybeVerifier(r.raw)) { val why = Policy.verifierBack()
                r = Result(false, (if (why == null) t("검증 서비스를 꺼 둔 탓일 수도 있어 도로 켰습니다. 다시 설치해 보세요.", "The verifier was off, which may be the reason, so it was turned back on. Try installing again.") else t("검증 서비스가 꺼져 있는 탓일 수도 있는데, 도로 켜지 못했습니다: ", "The verifier is off, which may be the reason, but it couldn't be turned back on: ") + why) + "\n" + r.text, r.raw) }
            // 옛 앱을 지웠는데 새 앱이 깔리지 않음: 보관해 둔 옛 앱을 도로 설치
            if (!r.ok && gone) { val k = kept; step(t("옛 앱을 도로 설치하는 중", "Putting the old app back"), 0f); val b = if (k == null) null else runCatching { if (sh != null) ShellWay.install(sh, k.files, Opts(), null) { } else SessionWay.install(k.files, Opts(), null, k.label) { } }.onFailure { Log.e("back", it) }.getOrNull()
                r = Result(false, r.text + "\n" + if (b?.ok == true) t("그래서 옛 앱을 도로 설치했습니다. 지워진 데이터와 로그인은 돌아오지 않습니다.", "So the old app was installed again. Its data and sign-in do not come back.") else t("옛 앱은 보관함에 있습니다. '보관함'에서 다시 설치할 수 있습니다.", "The old app is in the vault, where you can install it again."), r.raw) }
            if (r.ok) { hold(); if (j.plan == null) runCatching { Names.learn(pkg) } }; note(j, pkg, before, code, r, kept); if (!r.ok) return if (instead == null) r else Result(false, r.text + "\n" + instead, r.raw)
            step(t("마무리하는 중", "Finishing"))
            for (b in pack.obbs) try { obb(b) } catch (e: Exception) { try { ShellWay.obb(sh ?: throw e, b) } catch (x: Exception) { notes += t("추가 자료(OBB)는 넣지 못했습니다. 무선 디버깅이나 Shizuku 로 설치하면 됩니다: ${b.name}", "The extra data (OBB) couldn't be placed. It works with wireless debugging or Shizuku: ${b.name}") } }
            if (o.verify) { val p = Installed.info(pkg); val a = p?.applicationInfo; if (a == null || Installed.code(p) != code || (inherit == null && Packs.sha256(File(a.sourceDir)) != Packs.sha256(files[0]))) notes += t("깔린 앱이 파일과 다릅니다. 다시 설치해 보세요", "The installed app differs from the file. Try installing again") }
            if (o.compile && sh != null) { step(t("빠르게 열리도록 다듬는 중", "Optimising for faster start")); if (!runCatching { ShellWay.compile(sh, pkg) }.getOrDefault(false)) notes += t("미리 컴파일은 되지 않았습니다", "Ahead-of-time compiling didn't work") }
            if (o.deleteSource && j.sources.isNotEmpty() && notes.isEmpty()) for (u in j.sources) if (!runCatching { DocumentsContract.deleteDocument(App.ctx.contentResolver, u) }.getOrDefault(false)) { notes += t("원래 파일은 지울 권한이 없어 남겨 두었습니다", "The original file is still there: JustInstallrn isn't allowed to delete it"); break }
            if (o.open) App.ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { i -> ui { Asking.show(i) } }
            return Result(true, (listOfNotNull(instead) + notes).joinToString("\n"))
        } finally { if (held) Once.close(onUi { list.find { it.state == Job.St.WAIT }?.way == Way.ADB }); made?.delete() }
    }
    private fun obb(b: Pack.Obb) { val d = File(android.os.Environment.getExternalStorageDirectory(), "Android/obb/${b.pkg}"); if (!d.isDirectory && !d.mkdirs()) throw java.io.IOException("mkdir"); val f = File(d, b.name); b.open().use { i -> f.outputStream().use { i.copyTo(it) } }; if (f.length() != b.size) throw java.io.IOException("size") }
    private fun note(j: Job, pkg: String, before: Now?, code: Long, r: Result, kept: Kept?) = History.add(Event(System.currentTimeMillis(), if (before == null) "new" else if (code < before.code) "back" else "update", pkg, j.plan?.label ?: j.label, before?.version ?: "", j.plan?.version ?: j.version, j.way.name, r.ok, r.text, kept?.ref ?: "", j.plan != null))

    /** 지우기. keep = 데이터 남기기 (셸로만) */
    fun uninstall(row: AppRow, way: Way, keepData: Boolean, save: Boolean, done: (Result) -> Unit) = bg {
        val r = try { if (!Ways.mainUser) throw NotMain; val k = if (save) Vault.saveInstalled(row.pkg) else null; if (way == Way.ADB) { WorkService.extra++; WorkService.start() }
            var used = way; val x = if (way.shell) try { Ways.use(way) { ShellWay.uninstall(it, row.pkg, keepData) } } catch (e: NoDebug) { if (keepData) throw e.why; used = Way.NORMAL; SessionWay.uninstall(row.pkg) } else SessionWay.uninstall(row.pkg); History.add(Event(System.currentTimeMillis(), "remove", row.pkg, row.label, row.version, "", used.name, x.ok, x.text, k?.ref ?: "", false)); x } catch (e: Throwable) { Log.e("uninstall", e); Result(false, e.say()) }
        ui { Ways.tick++; if (way == Way.ADB) { WorkService.extra--; WorkService.stop() }; done(r) }
    }
}

class Event(val time: Long, /** new · update · back · remove */ val kind: String, val pkg: String, val label: String, val from: String, val to: String, val way: String, val ok: Boolean, val text: String, /** 그 전 버전이 있는 보관함 자리 */ val kept: String, val changed: Boolean)
object History {
    private lateinit var f: File
    var items by mutableStateOf<List<Event>>(emptyList()); private set
    fun init(c: Context) { f = File(c.filesDir, "history.json"); items = runCatching { val a = JSONArray(f.readText()); (0 until a.length()).map { i -> a.getJSONObject(i).run { Event(getLong("t"), getString("k"), getString("p"), getString("l"), optString("f"), optString("v"), optString("w"), optBoolean("ok"), optString("x"), optString("r"), optBoolean("c")) } } }.getOrDefault(emptyList()) }
    private fun store(l: List<Event>) { items = l; val a = JSONArray(); l.forEach { a.put(JSONObject().put("t", it.time).put("k", it.kind).put("p", it.pkg).put("l", it.label).put("f", it.from).put("v", it.to).put("w", it.way).put("ok", it.ok).put("x", it.text).put("r", it.kept).put("c", it.changed)) }; val s = a.toString(); bg { synchronized(this) { val t = File(f.path + ".tmp"); t.writeText(s); t.renameTo(f) } } }
    fun add(e: Event) = ui { store((listOf(e) + items).take(300)) }
    fun clear() = store(emptyList())
}

/** 업무 프로필 · 듀얼 앱 · 보안 폴더 안에서는 아무것도 깔거나 지우지 않음 */
val NotMain get() = Say("여기는 업무 프로필이나 보안 폴더처럼 따로 나뉜 공간입니다. JustInstallrn 은 폰의 기본 공간에서만 설치합니다", "This is a separate space, such as a work profile or secure folder. JustInstallrn only installs in the phone's main space")

/** Android 가 띄우라고 준 확인 창: 앱이 보이면 바로, 아니면 알림으로 */
object Asking {
    private var next: Intent? = null; private var last: Intent? = null; var act: Activity? = null
    /** 확인 창의 답을 기다리는 중 (창이 닫혀 버렸으면 다시 열 수 있게) */
    var waiting by mutableStateOf(false); private set
    fun confirm(i: Intent) = ui { last = i; waiting = true; show(i) }
    fun again() { last?.let { show(it) } }
    fun show(i: Intent) = ui { val a = act; if (a != null) runCatching { a.startActivity(i) } else { next = i
        val c = App.ctx; val n = NotificationCompat.Builder(c, "ask").setSmallIcon(R.drawable.ic_stat).setContentTitle(t("이어서 하려면 눌러 주세요", "Tap to continue")).setContentText(t("Android 가 확인을 기다립니다", "Android is waiting for your answer")).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).setContentIntent(PendingIntent.getActivity(c, 3, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)).build()
        runCatching { c.getSystemService(NotificationManager::class.java).notify(3, n) } } }
    fun resumed(a: Activity) { act = a; next?.let { next = null; clear(); runCatching { a.startActivity(it) } } }
    fun paused(a: Activity) { if (act === a) act = null }
    fun done() = ui { next = null; last = null; waiting = false; clear() }
    private fun clear() { App.ctx.getSystemService(NotificationManager::class.java).cancel(3) }
}

/** 화면을 벗어나도 설치 줄 · 짝짓기 기다리기를 이어 감 */
class WorkService : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val b = note(this); alive = true
        runCatching { if (Build.VERSION.SDK_INT >= 29) startForeground(1, b, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(1, b) }.onFailure { Log.e("fgs", it); stopSelf() }
        if (!busy) { stop(); return START_NOT_STICKY }
        // 디버깅을 켜 둔 채 앱이 꺼지면 Android 가 곧 다시 켜 줌 → App 이 켜지면서 되돌림
        return if (Prefs.once) START_STICKY else START_NOT_STICKY
    }
    override fun onTimeout(startId: Int, type: Int) { stopSelf() }
    override fun onDestroy() { alive = false; super.onDestroy() }
    companion object {
        /** 설치 줄 밖에서 하는 일 (지우기) */ @Volatile var extra = 0; private var alive = false; private val busy get() = Jobs.running || Pairing.on || Once.on || extra > 0
        private fun note(c: Context): Notification = if (Pairing.on) Pairing.note(c) else NotificationCompat.Builder(c, "work").setSmallIcon(R.drawable.ic_stat).setContentTitle(if (Once.on) t("설치하는 동안 무선 디버깅이 켜져 있습니다", "Wireless debugging is on while installing") else if (Jobs.running) t("앱을 설치하고 있습니다", "Installing apps") else t("앱을 정리하고 있습니다", "Working on your apps")).apply { if (Once.on) setContentText(t("끝나면 바로 끕니다", "It goes off as soon as this is done")) }.setOngoing(true).setOnlyAlertOnce(true).setProgress(0, 0, true).setContentIntent(PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)).build()
        /** 떠 있는 알림의 글만 바꿈 */
        fun refresh() { if (alive) runCatching { App.ctx.getSystemService(NotificationManager::class.java).notify(1, note(App.ctx)) } }
        fun start() { runCatching { App.ctx.startForegroundService(Intent(App.ctx, WorkService::class.java)) }.onFailure { Log.e("service", it) } }
        /** 켜자마자 끄면 Android 가 앱을 멈추므로 잠깐 뒤에 */
        fun stop() { android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ if (!busy) App.ctx.stopService(Intent(App.ctx, WorkService::class.java)) else start() }, 1500) }
    }
}
