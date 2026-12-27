// 설치하는 세 가지 길: 일반(PackageInstaller) · 셸(무선 디버깅 · Shizuku · 루트). 늘 기본 사용자에게만 설치
package com.namulabs.justinstallrn

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.namulabs.adb.AdbClient
import com.namulabs.adb.AdbException
import com.namulabs.adb.AdbKeys
import com.namulabs.adb.AdbSelf
import com.namulabs.adb.exec
import com.namulabs.adb.shell
import com.namulabs.adb.shellQuote
import com.namulabs.justinstallrn.core.*
import rikka.shizuku.Shizuku
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** raw = 시스템이 준 글 그대로 */
class Result(val ok: Boolean, val text: String, val raw: String = "") { companion object { fun fail(raw: String) = Result(false, Reasons.of(raw).t(), raw) } }

object Ways {
    var tick by mutableIntStateOf(0)
    private val c get() = App.ctx
    fun name(w: Way) = when (w) { Way.NORMAL -> t("일반 설치", "Normal install"); Way.ADB -> t("무선 디버깅", "Wireless debugging"); Way.SHIZUKU -> "Shizuku"; Way.ROOT -> t("루트", "Root") }
    /** 지금 바로 쓸 수 있는지 (연결을 새로 하지는 않음) */
    fun ready(w: Way): Boolean = when (w) { Way.NORMAL -> true; Way.ADB -> Adb.connected || (Adb.me.paired && (Adb.me.enabled != false || (Once.wanted && Once.wifi()))); Way.SHIZUKU -> shizuku() == Shi.READY; Way.ROOT -> rootOk }
    /** 검사받지 않는 길 가운데 지금 쓸 수 있는 것 */
    fun unchecked() = listOf(Way.ROOT, Way.SHIZUKU, Way.ADB).filter { ready(it) }
    /** 설정한 길, 자동이면 되는 것 중 가장 많은 것을 할 수 있는 길 */
    fun now(): Way { tick; val w = when (Prefs.way) { "normal" -> Way.NORMAL; "adb" -> Way.ADB; "shizuku" -> Way.SHIZUKU; "root" -> Way.ROOT; else -> null }; return if (w != null && ready(w)) w else if (w != null) Way.NORMAL else listOf(Way.ROOT, Way.SHIZUKU, Way.ADB).firstOrNull { ready(it) } ?: Way.NORMAL }
    /** 업무 프로필 · 듀얼 앱 · 보안 폴더 안에서 켜졌으면 설치하지 않음 (기본 사용자에게만 설치) */
    val mainUser = android.os.Process.myUid() / 100_000 == 0
    fun canAsk() = c.packageManager.canRequestPackageInstalls()
    fun askSource(ctx: Context) { val u = Uri.parse("package:" + c.packageName); runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, u)) }.onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) } } }

    enum class Shi { NONE, STOPPED, ASK, READY }
    fun shizuku(): Shi = when {
        !runCatching { Shizuku.pingBinder() }.getOrDefault(false) -> if (runCatching { c.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0) }.isSuccess) Shi.STOPPED else Shi.NONE
        runCatching { Shizuku.isPreV11() }.getOrDefault(true) -> Shi.STOPPED
        runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false) -> Shi.READY
        else -> Shi.ASK
    }
    private var listening = false
    fun askShizuku(ctx: Context) { when (shizuku()) {
        Shi.ASK -> { if (!listening) { listening = true; Shizuku.addRequestPermissionResultListener { _, _ -> ui { tick++ } } }; runCatching { Shizuku.requestPermission(71) } }
        Shi.STOPPED -> c.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")?.let { ctx.startActivity(it) }; else -> tick++ } }
    /** 루트 도구가 있는지 (물어보지는 않음) · 한 번 허락받았는지 */
    val hasRoot by lazy { (System.getenv("PATH") ?: "").split(':').plus(listOf("/system/bin", "/system/xbin", "/sbin", "/data/adb/ksu/bin", "/data/adb/ap/bin")).any { File(it, "su").exists() } }
    var rootOk by mutableStateOf(false); private set
    fun askRoot() = bg { val ok = runCatching { local(Runtime.getRuntime().exec(arrayOf("su", "-c", "id -u")), null, 0) { }.trim() == "0" }.getOrDefault(false); ui { rootOk = ok; tick++ } }

    fun shell(w: Way): Sh = when (w) {
        Way.ADB -> AdbSh(Adb.me.client())
        Way.SHIZUKU -> ProcSh { cmd -> val m = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java).apply { isAccessible = true }; try { m.invoke(null, arrayOf("sh", "-c", cmd), null, null) as Process } catch (e: java.lang.reflect.InvocationTargetException) { throw IOException("Shizuku: ${e.cause?.message}", e.cause) } }
        Way.ROOT -> ProcSh { cmd -> Runtime.getRuntime().exec(arrayOf("su", "-c", cmd)) }
        Way.NORMAL -> throw IllegalStateException("no shell")
    }
    fun adb(c: AdbClient): Sh = AdbSh(c)
    /** 셸을 빌려 씀. '설치할 때만' 이면 켜고 되돌림 */
    fun <T> use(w: Way, more: () -> Boolean = { false }, stop: () -> Boolean = { false }, say: (String) -> Unit = {}, a: (Sh) -> T): T { if (w != Way.ADB || !Once.wanted) return a(shell(w)); val sh = Once.open(stop, say); try { return a(sh) } finally { Once.close(more()) } }
    internal fun local(p: Process, data: InputStream?, size: Long, sent: (Long) -> Unit): String {
        try {
            val err = StringBuilder(); val e = Thread { runCatching { err.append(p.errorStream.bufferedReader().readText()) } }.apply { start() }
            runCatching { p.outputStream.use { o -> if (data != null) { val b = ByteArray(1 shl 17); var left = size; while (left > 0) { val n = data.read(b, 0, minOf(b.size.toLong(), left).toInt()); if (n < 0) break; o.write(b, 0, n); left -= n; sent(size - left) } } } }
            val out = p.inputStream.bufferedReader().readText(); p.waitFor(); e.join(1000); return out + err
        } finally { runCatching { p.destroy() } }
    }
}

/** 셸 명령을 돌리는 것. 돌려주는 글 = 표준 출력 + 오류 */
interface Sh { fun run(cmd: String): String; fun feed(cmd: String, data: InputStream, size: Long, sent: (Long) -> Unit): String }
private class ProcSh(val start: (String) -> Process) : Sh {
    override fun run(cmd: String) = Ways.local(start(cmd), null, 0) { }
    override fun feed(cmd: String, data: InputStream, size: Long, sent: (Long) -> Unit) = Ways.local(start(cmd), data, size, sent)
}
private class AdbSh(val c: AdbClient) : Sh {
    override fun run(cmd: String) = c.shell(cmd, null, 300_000).all
    override fun feed(cmd: String, data: InputStream, size: Long, sent: (Long) -> Unit): String = c.open((if ("cmd" in c.features) "exec:" else "shell:") + cmd).use { s ->
        s.timeoutMs = 120_000; val b = ByteArray(1 shl 18); var left = size
        try { while (left > 0) { val n = data.read(b, 0, minOf(b.size.toLong(), left).toInt()); if (n < 0) break; s.output.write(b, 0, n); left -= n; sent(size - left) } } catch (e: AdbException) { if (e.kind != AdbException.Kind.CLOSED || c.isClosed) throw e }
        String(s.input.readBytes()) }
}

/** 셸로 설치 · 삭제 */
object ShellWay {
    private const val PM = "cmd package"
    fun install(sh: Sh, files: List<File>, o: Opts, inherit: String?, progress: (Float) -> Unit): Result {
        val total = files.sumOf { it.length() }; val made = sh.run("$PM install-create ${Options.flags(o, Build.VERSION.SDK_INT, inherit).joinToString(" ") { shellQuote(it) }} -S $total"); val id = Regex("""\[(\d+)]""").find(made)?.groupValues?.get(1) ?: return Result.fail(made)
        var done = false
        try {
            var before = 0L
            files.forEachIndexed { k, f -> val r = f.inputStream().use { i -> sh.feed("$PM install-write -S ${f.length()} $id part$k.apk -", i, f.length()) { progress((before + it) / total.toFloat() * .9f) } }; if ("Success" !in r) return Result.fail(r); before += f.length() }
            val r = sh.run("$PM install-commit $id"); done = "Success" in r; return if (done) Result(true, "") else Result.fail(r)
        } finally { if (!done) runCatching { sh.run("$PM install-abandon $id") } }
    }
    fun uninstall(sh: Sh, pkg: String, keep: Boolean): Result { val r = sh.run("$PM uninstall ${if (keep) "-k " else ""}--user 0 ${shellQuote(pkg)}"); return if ("Success" in r) Result(true, "") else Result.fail(r) }
    fun compile(sh: Sh, pkg: String) = "Success" in sh.run("$PM compile -m speed-profile -f ${shellQuote(pkg)}")
    fun obb(sh: Sh, o: Pack.Obb) { val d = "/sdcard/Android/obb/${o.pkg}"; sh.run("mkdir -p ${shellQuote(d)}"); o.open().use { sh.feed("sh -c ${shellQuote("cat > " + shellQuote("$d/${o.name}"))}", it, o.size) { } }; val n = sh.run("stat -c %s ${shellQuote("$d/${o.name}")}").trim(); if (n != o.size.toString()) throw IOException("obb $n") }
}

/** 디버깅 없이: Android 의 설치 창을 거침. 전에 JustInstallrn 으로 설치한 앱의 업데이트는 Android 12 부터 묻지 않고 되기도 함 */
object SessionWay {
    /** 앱이 꺼지는 바람에 주인이 없어진 옛 세션 치우기 (공간을 차지함). 방금 것은 확인 창이 아직 떠 있을 수 있어 둠: 답하면 설치되고 기록에 남음 */
    fun tidy() { val pi = App.ctx.packageManager.packageInstaller; val old = runCatching { pi.mySessions }.getOrNull() ?: return; bg { val now = System.currentTimeMillis(); old.forEach { s -> if (!wait.containsKey(s.sessionId) && (Build.VERSION.SDK_INT < 30 || now - s.createdMillis > 15 * 60_000)) runCatching { pi.abandonSession(s.sessionId) } } } }
    private class Ev(val status: Int, val msg: String, val ask: Intent?, val dv: Int? = null)
    private val wait = ConcurrentHashMap<Int, LinkedBlockingQueue<Ev>>()
    const val ACT = "com.namulabs.justinstallrn.SESSION"

    fun install(files: List<File>, o: Opts, inherit: String? = null, name: String = "", progress: (Float) -> Unit): Result {
        val c = App.ctx; val pi = c.packageManager.packageInstaller; if (!Ways.canAsk()) return Result(false, t("JustInstallrn 이 앱을 설치하도록 허용해 주세요", "Allow JustInstallrn to install apps first"), "NO_SOURCE")
        val p = PackageInstaller.SessionParams(if (inherit != null) PackageInstaller.SessionParams.MODE_INHERIT_EXISTING else PackageInstaller.SessionParams.MODE_FULL_INSTALL); val total = files.sumOf { it.length() }
        p.setSize(total); if (inherit != null) p.setAppPackageName(inherit); p.setInstallReason(if (o.reason == 4) PackageManager.INSTALL_REASON_USER else o.reason); if (o.place == 1) p.setInstallLocation(1) else if (o.place == 2) p.setInstallLocation(2)
        if (Build.VERSION.SDK_INT >= 31) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val id = try { pi.createSession(p) } catch (e: Exception) { return Result.fail(e.message ?: "") }; val q = LinkedBlockingQueue<Ev>(); wait[id] = q; var done = false
        try {
            pi.openSession(id).use { s ->
                var sent = 0L; val b = ByteArray(1 shl 17)
                files.forEachIndexed { k, f -> s.openWrite("part$k.apk", 0, f.length()).use { w -> f.inputStream().use { i -> while (true) { val n = i.read(b); if (n < 0) break; w.write(b, 0, n); sent += n; progress(sent / total.toFloat() * .9f) } }; s.fsync(w) } }
                s.commit(sender(id, name))
            }
            return follow(q).also { done = it.ok }
        } catch (e: Say) { throw e } catch (e: IOException) { return Result.fail(if (e.message?.contains("ENOSPC") == true) "INSUFFICIENT_STORAGE" else e.message ?: "") }
        finally { wait.remove(id); if (!done) runCatching { pi.abandonSession(id) } }
    }
    /** 확인을 기다리는 일 그만두기 */
    fun giveUp() = wait.values.forEach { it.put(Ev(PackageInstaller.STATUS_FAILURE_ABORTED, "", null)) }
    fun uninstall(pkg: String): Result { val id = -(1..Int.MAX_VALUE).random(); val q = LinkedBlockingQueue<Ev>(); wait[id] = q; try { App.ctx.packageManager.packageInstaller.uninstall(pkg, sender(id)); return follow(q) } finally { wait.remove(id) } }

    private fun sender(id: Int, name: String = "") = PendingIntent.getBroadcast(App.ctx, id, Intent(ACT).setClass(App.ctx, Receiver::class.java).putExtra("id", id).putExtra("name", name), PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0).intentSender
    /** 사용자에게 묻는 창이 뜨면 답을 기다림 (10분) */
    private fun follow(q: LinkedBlockingQueue<Ev>): Result {
        var asked = false
        while (true) {
            val e = q.poll(10, TimeUnit.MINUTES) ?: run { Asking.done(); return Result(false, t("설치 창에서 답이 없어 그만두었습니다", "Stopped waiting: no answer in the install window"), "TIMEOUT") }
            when (e.status) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> e.ask?.let { i -> if (i.action == Verdict.CONFIRM) asked = true; Asking.confirm(i) }
                PackageInstaller.STATUS_SUCCESS -> { Asking.done(); return Result(true, "") }
                else -> { Asking.done(); Verdict.raw(e.status, e.dv, asked, e.msg)?.let { return Result.fail(it) }; val m = e.msg.ifEmpty { when (e.status) { PackageInstaller.STATUS_FAILURE_ABORTED -> "ABORTED"; PackageInstaller.STATUS_FAILURE_BLOCKED -> "BLOCKED"; PackageInstaller.STATUS_FAILURE_STORAGE -> "INSUFFICIENT_STORAGE"; PackageInstaller.STATUS_FAILURE_CONFLICT -> "UPDATE_INCOMPATIBLE"; PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "OLDER_SDK"; PackageInstaller.STATUS_FAILURE_INVALID -> "INVALID_APK"; else -> "" } }; return if (e.status == PackageInstaller.STATUS_FAILURE_ABORTED) Result(false, Reasons.of("ABORTED").t(), "ABORTED $m") else Result.fail(m) }
            }
        }
    }
    class Receiver : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            @Suppress("DEPRECATION") val ask = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else i.getParcelableExtra(Intent.EXTRA_INTENT)
            val st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE); val msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""; val dv = i.getIntExtra(Verdict.EXTRA, -1).takeIf { it >= 0 }; Log.i("설치 창 답: $st ${msg.take(80)} ${ask?.action ?: ""}${if (dv != null) " 개발자 확인 $dv" else ""}")
            val q = wait[i.getIntExtra("id", 0)]; if (q != null) { q.put(Ev(st, msg, ask, dv)); return }
            // 확인을 기다리는 사이 앱이 꺼졌다가 다시 켜짐: 기록에는 남김
            val name = i.getStringExtra("name") ?: ""; if (st == PackageInstaller.STATUS_SUCCESS && name.isNotEmpty()) { val pkg = i.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME) ?: ""; History.add(Event(System.currentTimeMillis(), "new", pkg, name, "", Installed.info(pkg)?.versionName ?: "", Way.NORMAL.name, true, t("앱이 꺼진 사이에 설치가 끝났습니다", "Finished while JustInstallrn was closed"), "", false)) }
        }
    }
}

/** 이 폰의 무선 디버깅에 스스로 붙기 */
object Adb {
    val me by lazy { AdbSelf(App.ctx, AdbKeys.loadOrCreate(File(App.ctx.noBackupFilesDir, "adb"), "JustInstallrn")).also { it.autoEnable = Prefs.keepOn } }
    var connected by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    /** 이어 보기 (짝짓기를 한 뒤 · 앱을 켤 때) */
    fun connect(quiet: Boolean = false, then: () -> Unit = {}) {
        if (busy) return; busy = true; error = null
        bg { val r = runCatching { me.client().shell("id").ok }; ui { busy = false; connected = r.getOrDefault(false); if (connected && !Prefs.onceAsked && !Once.wanted && Once.supported) Once.asking = true; if (r.isFailure && !quiet) error = r.exceptionOrNull()!!.say(); Ways.tick++; if (connected) then() } }
    }
    fun check() { connected = me.connected }
    fun drop() { bg { me.close(); ui { connected = false; Ways.tick++ } } }
}
fun adbText(e: AdbException) = when (e.kind) {
    AdbException.Kind.UNREACHABLE -> t("무선 디버깅이 꺼져 있습니다. 개발자 옵션에서 켜 주세요 (Wi-Fi 연결 필요)", "Wireless debugging is off. Turn it on in Developer options (needs Wi-Fi)")
    AdbException.Kind.NOT_AUTHORIZED -> t("아직 짝짓지 않았거나 폰에서 짝이 지워졌습니다. 코드로 다시 짝지어 주세요", "Not paired yet, or the pairing was removed. Pair again with a code")
    AdbException.Kind.WRONG_CODE -> t("코드가 맞지 않습니다. 창에 보이는 여섯 자리를 다시 적어 주세요", "That code didn't match. Type the six digits shown in the window again")
    AdbException.Kind.INSTALL -> Reasons.of(e.message ?: "").t()
    AdbException.Kind.TIMEOUT -> t("폰의 디버깅 기능이 답하지 않습니다", "The phone's debugging service isn't answering"); AdbException.Kind.UNSUPPORTED -> t("이 Android 버전에서는 안 됩니다", "Not possible on this Android version")
    else -> t("무선 디버깅 연결이 끊겼습니다", "The wireless debugging connection dropped") + (e.message?.let { " ($it)" } ?: "")
}
