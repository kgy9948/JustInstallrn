// 설치할 때만 디버깅 켜기: 켜기 전 상태를 적어 두고 → 켜고 → 설치 줄을 끝내고 → 그대로 되돌림. 앱이 꺼지거나 폰이 다시 켜져도 되돌림
package com.namulabs.justinstallrn

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserManager
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.namulabs.adb.AdbException
import com.namulabs.justinstallrn.core.*
import java.net.InetSocketAddress
import java.net.Socket

/** 디버깅을 켤 수 없는 까닭: 일반 설치로 이어 갈 수 있음 */
class NoDebug(val why: Say) : java.io.IOException(why.en)

object Once {
    private const val WIFI = "adb_wifi_enabled"; private const val GRANT = "android.permission.WRITE_SECURE_SETTINGS"; private const val IDLE = 120_000L
    private val cr get() = App.ctx.contentResolver
    private val sw = object : Switches {
        private fun get(k: String) = runCatching { Settings.Global.getInt(cr, k, 0) == 1 }.getOrDefault(false)
        private fun put(k: String, v: Boolean) { runCatching { Settings.Global.putInt(cr, k, if (v) 1 else 0) }.onFailure { Log.e("$k=$v", it) } }
        override var dev: Boolean get() = get(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED); set(v) = put(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, v)
        override var wifi: Boolean get() = get(WIFI); set(v) = put(WIFI, v)
        override val usb: Boolean get() = get(Settings.Global.ADB_ENABLED)
    }
    private lateinit var p: SharedPreferences
    private val core by lazy { OnceCore(sw, object : Slip { override fun read() = p.getString("slip", null); override fun write(s: String?) { p.edit().apply { if (s == null) remove("slip") else putString("slip", s) }.commit() } }) }
    private val main = Handler(Looper.getMainLooper()); private val idle = Any(); private var refs = 0; @Volatile private var active = false

    /** 지금 우리가 켜 둠 */
    var on by mutableStateOf(false); private set
    /** 끄지 못함: 사용자에게 알림 */
    var stuck by mutableStateOf(false); private set
    /** 켤지 묻는 창 */
    var asking by mutableStateOf(false); var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    val supported get() = Build.VERSION.SDK_INT >= 30
    val wanted get() = Prefs.once && supported && Adb.me.canEnable
    fun wifi(): Boolean = App.ctx.getSystemService(ConnectivityManager::class.java).let { m -> @Suppress("DEPRECATION") m.allNetworks.any { m.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true } }

    /** 앱이 켜질 때마다: 지난번에 되돌리지 못한 것이 있으면 바로 되돌림 */
    fun init(c: Context) {
        p = c.getSharedPreferences("once", Context.MODE_PRIVATE)
        cr.registerContentObserver(Settings.Global.getUriFor(WIFI), false, object : ContentObserver(main) { override fun onChange(self: Boolean) { if (core.pending && core.seen(sw.wifi, wifi())) { Log.i("늦게 허용된 무선 디버깅을 다시 끔"); toast(t("이제 이 Wi-Fi 에서 됩니다. 설치할 때 다시 켭니다", "This Wi-Fi is allowed now. Debugging comes on with the next install")) } } })
        if (core.pending) finish(t("앱이 꺼진 뒤에 되돌림", "Switched back after the app was closed"))
    }

    /** 켜고 연결까지. 쓴 뒤에는 꼭 [close] */
    @Synchronized fun open(stop: () -> Boolean = { false }, say: (String) -> Unit = {}): Sh {
        refs++; main.removeCallbacksAndMessages(idle)
        try {
            if (App.ctx.getSystemService(UserManager::class.java).hasUserRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES)) throw NoDebug(Say("이 폰을 관리하는 곳(회사 · 학교)에서 디버깅을 막아 두었습니다", "Your organisation blocks debugging on this phone"))
            if (!wifi()) throw NoDebug(NO_WIFI); if (!Adb.me.canEnable && !sw.wifi) throw NoDebug(Say("디버깅을 켤 권한이 없어졌습니다. 설정에서 '설치할 때만 디버깅 켜기' 를 다시 켜 주세요", "The right to switch debugging is gone. Turn on 'Debugging only while installing' again in Settings"))
            val ours = core.begin(); if (ours && !active) { active = true; arm(); p.edit().putLong("from", System.currentTimeMillis()).commit(); Log.i("무선 디버깅 켬"); onMain { on = true; stuck = false; WorkService.refresh() } }
            say(t("무선 디버깅을 켜는 중", "Turning on wireless debugging")); if (ours && !Adb.me.connected) Thread.sleep(600)   // 허용하지 않은 Wi-Fi 면 Android 가 곧바로 도로 끔
            var find = 2_000L; var up = System.currentTimeMillis(); val asked = up + 60_000
            while (true) {
                if (stop()) throw Say("설치를 그만두었습니다", "The install was cancelled")
                if (!sw.wifi) { if (System.currentTimeMillis() > asked) throw NoDebug(refused()); say(t("폰이 이 Wi-Fi 에서 무선 디버깅을 허용할지 묻고 있습니다. '항상 허용' 을 고르고 허용을 눌러 주세요", "Your phone is asking whether to allow wireless debugging on this Wi-Fi. Tick 'Always allow' and tap Allow")); Thread.sleep(250); up = System.currentTimeMillis(); continue }
                try { val c = Adb.me.client(find, classic = false); core.opened(); ui { Adb.check(); Ways.tick++ }; return Ways.adb(c) } catch (e: AdbException) {
                    if (e.kind == AdbException.Kind.NOT_AUTHORIZED) throw NoDebug(Say("폰에서 짝이 지워졌습니다 (오래 쓰지 않으면 Android 가 지웁니다). 설정에서 다시 짝지어 주세요", "The pairing is gone (Android removes unused ones after a while). Pair again in Settings"))
                    find = minOf(find * 2, 8_000); if (System.currentTimeMillis() - up > 25_000) { Log.e("once", e); throw NoDebug(Say("무선 디버깅을 켰지만 연결되지 않았습니다", "Wireless debugging came on but didn't answer")) }; Thread.sleep(300)
                }
            }
        } catch (e: Throwable) { if (e is NoDebug) Log.i("디버깅을 켤 수 없음: ${e.why.ko}"); close(false); throw e }
    }
    /** more = 곧바로 이어서 쓸 설치가 있음 (그래도 2분 넘게 놀면 끔) */
    @Synchronized fun close(more: Boolean) { refs--; if (refs > 0) return; if (more) main.postAtTime({ bg { rest() } }, idle, android.os.SystemClock.uptimeMillis() + IDLE) else finish("") }
    /** 쓰는 일이 없으면 지금 끔 */
    @Synchronized fun rest() { if (refs == 0 && active) finish("") }

    @Synchronized private fun finish(note: String) {
        main.removeCallbacksAndMessages(idle); active = false; if (!core.pending) { onMain { on = false; WorkService.refresh() }; return }
        if (core.phase == OnceCore.Phase.LATE) { core.end(); return }; if (core.phase != OnceCore.Phase.THEIRS || !sw.wifi) Adb.me.close(); val r = core.end()
        val from = p.getLong("from", 0); val bad = r == OnceCore.End.STUCK
        Log.i("무선 디버깅 끔: $r" + if (note.isEmpty()) "" else " ($note)"); if (!bad) { if (!core.pending) App.ctx.getSystemService(JobScheduler::class.java).cancel(7); val n = if (r == OnceCore.End.LEFT) t("직접 켜신 것이라 켜 둠", "Left on: you turned it on") else note; p.edit().putString("log", (listOf("$from|${System.currentTimeMillis()}|$n") + lines()).take(10).joinToString("\n")).apply() }
        onMain { on = bad; stuck = bad; Adb.check(); Ways.tick++; WorkService.refresh() }
        if (r == OnceCore.End.BACK) bg { val end = System.currentTimeMillis() + 6_000; while (listening() && System.currentTimeMillis() < end) Thread.sleep(200); val open = listening() && !sw.wifi; Log.i(if (open) "포트가 아직 열려 있음" else "포트 닫힘"); if (open) ui { stuck = true } }
    }
    /** 마지막으로 쓴 무선 디버깅 포트가 아직 열려 있는지 */
    fun listening(): Boolean { val n = Adb.me.lastPort; return n > 0 && runCatching { Socket().use { it.connect(InetSocketAddress("127.0.0.1", n), 500) } }.isSuccess }
    private fun lines() = p.getString("log", null)?.lines()?.filter { it.isNotEmpty() } ?: emptyList()
    /** 최근에 켜 둔 때: 언제부터 몇 초 */
    fun history(): List<String> = lines().take(5).mapNotNull { l -> val a = l.split('|', limit = 3); val f = a.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null; val e = a.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null; val s = (e - f + 500) / 1000; dateText(f) + " · " + (if (s < 120) t("${s}초", "$s s") else t("${s / 60}분", "${s / 60} min")) + (a.getOrNull(2)?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: "") }

    private val NO_WIFI = Say("Wi-Fi 에 연결되어 있지 않아 무선 디버깅을 켤 수 없습니다", "Wireless debugging needs Wi-Fi, and this phone isn't on one")
    private fun refused() = maker().let { m -> Say("무선 디버깅이 켜지지 않았습니다. 이 Wi-Fi 를 허용하지 않았거나 폰이 막았습니다" + (m?.let { ". " + it.ko } ?: ""), "Wireless debugging didn't come on: this Wi-Fi wasn't allowed, or the phone blocks it" + (m?.let { ". " + it.en } ?: "")) }
    private fun maker(): Say? = when (Build.MANUFACTURER.lowercase()) {
        "samsung" -> Say("삼성 폰은 '보안 위험 자동 차단' 이 켜져 있으면 막을 수 있습니다", "On Samsung phones Auto Blocker can prevent this")
        "xiaomi", "redmi", "poco" -> Say("샤오미 폰은 개발자 옵션의 'USB 디버깅(보안 설정)' 도 켜야 합니다", "Xiaomi phones also need 'USB debugging (Security settings)' in Developer options")
        "oppo", "realme", "oneplus" -> Say("이 폰은 개발자 옵션의 '권한 모니터링 사용 중지' 를 켜야 할 수 있습니다", "This phone may need 'Disable permission monitoring' in Developer options")
        else -> null
    }

    /** 한 번 허락받고 켜기: 셸로 자기에게 권한을 주고, 켜져 있던 무선 디버깅은 끔 */
    fun turnOn() { if (busy) return; busy = true; error = null; bg {
        val r = runCatching {
            if (!Adb.me.canEnable) { val out = (when { Ways.shizuku() == Ways.Shi.READY -> Ways.shell(Way.SHIZUKU); Ways.rootOk -> Ways.shell(Way.ROOT); else -> Ways.adb(Adb.me.client()) }).run("pm grant --user 0 ${App.ctx.packageName} $GRANT"); val end = System.currentTimeMillis() + 2_000; while (!Adb.me.canEnable && System.currentTimeMillis() < end) Thread.sleep(100)
                if (!Adb.me.canEnable) { Log.i("권한 주기 실패: ${out.take(200)}"); val m = maker(); throw Say("이 폰이 권한을 주지 못하게 막습니다" + (m?.let { ". " + it.ko } ?: ""), "This phone doesn't let the app get that right" + (m?.let { ". " + it.en } ?: "")) } }
            Prefs.saveOnce(true); settle() }
        ui { busy = false; Ways.tick++; r.exceptionOrNull()?.let { Log.e("once", it); error = it.say(); toast(it.say()) } } } }
    /** 고르거나 짝지은 직후: 지금 켜져 있는 무선 디버깅은 끔 */
    @Synchronized fun settle() { if (refs > 0) return; Adb.me.close(); if (sw.wifi) { sw.wifi = false; Log.i("무선 디버깅 끔: 설치할 때만 켜기로 함") }; ui { Adb.check(); Ways.tick++ } }
    /** 권한 돌려주기. 돌려주면 되돌릴 힘도 없어지므로 되돌리기까지 셸에 한꺼번에 맡김 */
    fun giveBack() { if (busy) return; busy = true; error = null; bg {
        val r = runCatching {
            val other = when { Ways.shizuku() == Ways.Shi.READY -> Way.SHIZUKU; Ways.rootOk -> Way.ROOT; else -> null }; val sh = if (other != null) Ways.shell(other) else open()
            try { val (dev, wifi) = core.owed(); val back = (if (dev) "; settings put global ${Settings.Global.DEVELOPMENT_SETTINGS_ENABLED} 0" else "") + if (wifi) "; settings put global $WIFI 0" else ""
                Prefs.saveOnce(false); Prefs.saveKeepOn(false); sh.run("setsid sh -c 'pm revoke --user 0 ${App.ctx.packageName} $GRANT$back' >/dev/null 2>&1 &")
                val end = System.currentTimeMillis() + 8_000; while ((Adb.me.canEnable || (back.isNotEmpty() && sw.wifi)) && System.currentTimeMillis() < end) Thread.sleep(150)
            } finally { if (other == null) close(false) } }
        ui { busy = false; Ways.tick++; r.exceptionOrNull()?.let { Log.e("giveBack", it); error = it.say(); toast(it.say()) } } } }

    /** 앱이 메모리에서 밀려나도 2분쯤 뒤에 Android 가 깨워 되돌리게 함 (다시 켠 뒤에도 남음) */
    private fun arm() { runCatching { App.ctx.getSystemService(JobScheduler::class.java).schedule(JobInfo.Builder(7, ComponentName(App.ctx, Later::class.java)).setMinimumLatency(90_000).setOverrideDeadline(120_000).setBackoffCriteria(60_000, JobInfo.BACKOFF_POLICY_LINEAR).setPersisted(true).build()) }.onFailure { Log.e("job", it) } }
    @Synchronized private fun later(): Boolean { if (refs == 0 && core.pending && !main.hasMessages(0, idle)) finish(""); return core.pending }
    class Later : JobService() {
        override fun onStartJob(j: JobParameters): Boolean { bg { jobFinished(j, runCatching { later() }.getOrDefault(true)) }; return true }
        override fun onStopJob(j: JobParameters) = true
    }
    /** 폰이 다시 켜지거나 이 앱이 업데이트되면 불림: 되돌리기는 [init] 이 함 */
    class Wake : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { Log.i("깨어남: ${i.action?.substringAfterLast('.')}") } }
    private fun onMain(a: () -> Unit) = ui(a)
}
