// 'Android 개발자 확인' 페이지: 이 폰의 지금 상태 · 날짜와 출처가 있는 연표 · 막혀도 이어서 설치 · 반대 글 · 위험한 설정(세 번 경고 + 직접 입력)
// 사실은 developer.android.com/developer-verification 과 Android 소스(android.content.pm)에서 확인(2026-12-27). 추측하지 않고, 폰에서 읽거나 '알 수 없음'으로 적는다.
package com.namulabs.justinstallrn

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.namulabs.justinstallrn.core.RiskCore
import com.namulabs.justinstallrn.core.RiskPhone
import com.namulabs.justinstallrn.core.Say
import com.namulabs.justinstallrn.core.Way

/** 사실 확인 날짜 (화면에 보임) */
const val POLICY_CHECKED = "2026-12-27"
const val KEEP_ANDROID_OPEN = "https://keepandroidopen.org"
const val FREEDROIDWARN = "https://github.com/woheller69/FreeDroidWarn"
/** 2026-09-30 시행이 시작된 네 나라 */
private val FIRST_COUNTRIES = setOf("BR", "ID", "SG", "TH")

/** 폰에서 읽은 사실 하나. sure = 확실, 아니면 '알 수 없음'으로 보임 */
class Fact2(val ko: String, val en: String, val value: String?, val good: Boolean? = null)

object Policy {
    private val c get() = App.ctx
    /** Android 16 QPR2(API 36 QPR) 부터 설치 때 개발자 확인이 붙기 시작 (소스에 API 37 상수) */
    val sdk get() = Build.VERSION.SDK_INT
    /** 시스템 개발자 검증 서비스: 공개된 액션으로 찾는다. 꺼 둔 것도 찾고, 시스템 앱만 (아무 앱이나 같은 액션을 적을 수 있으므로) */
    private const val FIND = PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS
    fun verifierPkg(): String? = core.pkg()

    /** Play 프로텍트(설치 검사)에 대한 사용자 동의 값. 1 켜짐 · -1 꺼짐 · 없으면 null */
    fun playProtect(): Boolean? = runCatching { Settings.Global.getInt(c.contentResolver, "package_verifier_user_consent") }.getOrNull()?.let { it >= 0 }
    fun adbVerify(): Boolean? = runCatching { Settings.Global.getInt(c.contentResolver, "verifier_verify_adb_installs") == 1 }.getOrNull()

    /** SIM · 로케일의 나라 (네 나라에 드는지 보여 주려고). 규칙이 지금 돈다는 증거는 아님 */
    fun country(): String? {
        val tm = runCatching { c.getSystemService(android.telephony.TelephonyManager::class.java) }.getOrNull()
        return (tm?.simCountryIso?.ifBlank { null } ?: tm?.networkCountryIso?.ifBlank { null }
            ?: c.resources.configuration.locales[0].country.ifBlank { null })?.uppercase()
    }
    fun inFirstCountries() = country()?.let { it in FIRST_COUNTRIES }
    /** 시행 시작일(2026-09-30)이 지났는지 */
    fun afterStart() = POLICY_CHECKED >= "2026-09-30"

    fun ready(w: Way) = Ways.ready(w)
    fun anyShell() = ready(Way.ROOT) || ready(Way.SHIZUKU) || ready(Way.ADB)
    /** 지금 바로 셸을 쓸 수 있는 길 (설치 안 막히게 할 때 · 위험한 설정에 씀). Once 를 건드리지 않음 */
    fun shellWay(): Way? = listOf(Way.ROOT, Way.SHIZUKU, Way.ADB).firstOrNull { it != Way.ADB && ready(it) || (it == Way.ADB && Adb.connected) }

    fun facts(): List<Fact2> = buildList {
        add(Fact2("이 폰의 Android", "This phone's Android", "Android " + (Build.VERSION.RELEASE ?: "?") + " · API $sdk", sdk >= 26))
        val v = verifierPkg()
        add(Fact2("개발자 검증 서비스", "Developer verifier service", if (v != null) (if (verifierOff) t("꺼져 있음 ($v)", "off ($v)") else t("켜져 있음 ($v)", "on ($v)")) else if (sdk >= 36) t("찾지 못함", "not found") else t("이 Android 에는 없음", "not on this Android"), v == null))
        val p = playProtect()
        add(Fact2("Play 프로텍트 설치 검사 동의", "Play Protect install-scan consent", when (p) { true -> t("켜짐", "on"); false -> t("꺼짐", "off"); null -> t("알 수 없음", "can't tell") }, if (p == null) null else !p))
        val co = country()
        add(Fact2("이 폰의 나라 (SIM·로케일)", "This phone's country (SIM/locale)", (co ?: t("알 수 없음", "can't tell")) + (if (inFirstCountries() == true) t(" · 처음 시행 네 나라에 듦", " · one of the first four") else ""), null))
        add(Fact2("설치가 막힐 만한 때인가", "Could the rule apply now?", t("시행 시작일(2026-09-30)은 지났습니다. 다만 참여 스토어로 받을 때만이고, 직접 설치·ADB 는 그대로입니다", "The start date (2026-09-30) has passed, but only for installs from participating stores; direct installs and ADB are unchanged"), null))
        add(Fact2("막히지 않는 설치 길", "Ways that aren't checked", listOf(Way.ROOT to t("루트", "root"), Way.SHIZUKU to "Shizuku", Way.ADB to t("무선 디버깅", "wireless debugging")).filter { ready(it.first) }.joinToString(", ") { it.second }.ifEmpty { t("아직 준비 안 됨", "none ready yet") }, anyShell()))
    }

    /** 설치 결과 Intent 에서 개발자 확인 때문인지: 그 코드를 돌려줌 (없으면 null) */
    fun failureReason(i: Intent): Int? = if (sdk >= 36 && i.hasExtra(EXTRA_REASON)) i.getIntExtra(EXTRA_REASON, -1).takeIf { it >= 0 } else null
    const val EXTRA_REASON = "android.content.pm.extra.DEVELOPER_VERIFICATION_FAILURE_REASON"
    fun reasonText(code: Int) = when (code) {
        1 -> t("확인 서버에 닿지 못했습니다(네트워크).", "The verifier couldn't reach the network.")
        2 -> t("개발자가 확인되지 않았다고 Google 이 판단했습니다.", "Google reported the developer as not verified.")
        else -> t("개발자 확인이 끝나지 않았습니다.", "Developer verification didn't complete.")
    }

    // ── 고급 절차(advanced flow) · PC 로 설치하는 길 ──
    fun openAdvancedFlow(ctx: Context) { for (a in listOf("android.settings.MANAGE_APP_ALL_SOURCES_SETTINGS", Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Settings.ACTION_SETTINGS))
        if (runCatching { ctx.startActivity(Intent(a).let { if (a == Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES) it.setData(Uri.parse("package:" + ctx.packageName)) else it }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)) return }
    fun pcCommand(file: String = "app.apk") = "adb install --user 0 \"$file\""

    // ── 위험한 설정 (셈은 core/RiskCore.kt): 셸을 쓰므로 모두 뒤에서 돌고, 끝나면 폰의 진짜 상태를 보여 줌 ──
    private val sp by lazy { c.getSharedPreferences("policy", Context.MODE_PRIVATE) }
    private val phone = object : RiskPhone {
        override fun verifiers() = runCatching { c.packageManager.queryIntentServices(Intent("android.content.pm.action.VERIFY_DEVELOPER"), FIND).mapNotNull { it.serviceInfo?.applicationInfo }.filter { Installed.system(it) }.associate { it.packageName to it.enabled } }.getOrDefault(emptyMap())
        override fun enabled(pkg: String) = runCatching { c.packageManager.getApplicationInfo(pkg, FIND).enabled }.getOrNull()
        override fun shell(cmd: String) = withShell { it.run(cmd) }
        override fun get(key: String) = runCatching { Settings.Global.getString(c.contentResolver, key) }.getOrNull()
        override fun put(key: String, v: String?) = runCatching { Settings.Global.putString(c.contentResolver, key, v) }.getOrDefault(false)
        override fun read(key: String) = sp.all[key]?.toString()
        // 0.10.1 까지는 참 · 거짓으로 적었으므로 지우고 글로 다시 적음
        override fun write(vararg kv: Pair<String, String?>) { sp.edit().apply { kv.forEach { (k, v) -> if (v == null) remove(k) else putString(k, v) } }.commit() }
        override fun sleep(ms: Long) = Thread.sleep(ms)
    }
    private val core = RiskCore(phone)
    /** 되돌리기에 쓸 셸: 루트 · Shizuku · 무선 디버깅. 꺼 둔 무선 디버깅은 켤 권한이 있으면 잠깐 켰다가 그대로 되돌림 */
    private fun <T> withShell(a: (Sh) -> T): T {
        listOf(Way.ROOT, Way.SHIZUKU).firstOrNull { Ways.ready(it) }?.let { return a(Ways.shell(it)) }
        if (!Adb.me.paired) throw Say("무선 디버깅 · Shizuku · 루트 가운데 하나가 준비되어 있어야 합니다", "Needs wireless debugging, Shizuku or root")
        if (Once.supported && Adb.me.canEnable && Adb.me.enabled != true || Once.wanted) { val sh = Once.open(); try { return a(sh) } finally { Once.close(false) } }
        return a(Ways.shell(Way.ADB))
    }
    /** 되돌릴 때 무선 디버깅이 있어야 하는지 */
    val needsWifi get() = listOf(Way.ROOT, Way.SHIZUKU).none { Ways.ready(it) }

    var ppOff by mutableStateOf(false); private set
    /** 폰에서 읽은 상태: 누가 껐든 꺼져 있으면 true */
    var verifierOff by mutableStateOf(false); private set
    var until by mutableLongStateOf(0L); private set         // 저절로 되돌릴 시각 (0 = 없음). 지났는데 남아 있으면 아직 못 되돌린 것
    var busy by mutableStateOf(false); private set
    /** 마지막으로 되돌리지 못한 까닭 */
    var problem by mutableStateOf<String?>(null); private set
    val anythingOff get() = ppOff || verifierOff

    private fun show() { val pp = core.ppOff(); val ver = core.verifierOn() == false; val u = sp.getLong("until", 0L); ui { ppOff = pp; verifierOff = ver; until = u; if (!pp && !ver) problem = null; Ways.tick++ } }
    private fun say(e: Throwable) = if (e is NoDebug) e.why.t() else e.say()
    /** 앱(또는 앱의 알람 · 부팅 알림)이 깨어날 때마다 */
    fun load() { runCatching { core.reconcile() }.onFailure { Log.e("risk", it) }; val u = sp.getLong("until", 0L)
        ppOff = core.ppOff(); verifierOff = core.verifierOn() == false; until = u
        if (u > 0) { if (!anythingOff) timer(0) else RiskTimer.set(c, u) } }

    @Synchronized private fun work(what: String, a: () -> Unit): String? = try { a(); Log.i("위험한 설정: $what 됨"); null } catch (e: Throwable) { Log.e("risk $what", e); say(e) } finally { show() }
    /** 화면에서: 뒤에서 돌리고 까닭(성공이면 null)을 돌려줌 */
    private fun later(a: () -> String?, done: (String?) -> Unit) { if (busy) return; busy = true; bg { val r = runCatching(a).getOrElse { say(it) }; ui { busy = false; done(r) } } }
    fun prove(done: (String?) -> Unit) = later({ work("되켜 보기") { core.prove() } }, done)
    fun setVerifier(on: Boolean, done: (String?) -> Unit) = later({ if (on) verifierBack() else work("검증 끄기") { core.verifierOff() } }, done)
    fun setPlayProtect(on: Boolean, done: (String?) -> Unit) = later({ work("프로텍트 $on") { if (on) core.protectBack() else core.protectOff() } }, done)
    fun restoreAll(done: (String?) -> Unit) = later(::restoreNow, done)
    /** 설치 줄에서: 실패하면 도로 켬 */
    fun verifierBack(): String? = work("검증 켜기") { core.verifierBack() }.also { if (it == null && !core.ppOff()) timer(0) }
    /** 모두 되돌리기. 하나가 안 되어도 나머지는 함. null = 다 됨 */
    fun restoreNow(): String? {
        val bad = listOfNotNull(if (core.ppOff()) work("프로텍트 켜기") { core.protectBack() } else null, if (core.verifierOn() == false) work("검증 켜기") { core.verifierBack() } else null).distinct().joinToString("\n").ifEmpty { null }
        if (bad == null) timer(0); ui { problem = bad }; return bad
    }
    fun setTimer(minutes: Int) = timer(if (minutes <= 0) 0 else System.currentTimeMillis() + minutes * 60_000L)
    /** at 시각에 되돌리기 (0 = 안 함) */
    fun timer(at: Long) { sp.edit().putLong("until", at).commit(); RiskTimer.set(c, at); ui { until = at } }
    fun restoreCommand(): String = core.commands().joinToString("\n")
    /** 끄기 전에 보여 줄, 이 폰의 진짜 이름이 든 명령 */
    fun verifierCommand(): String = "adb shell pm enable --user 0 ${core.pkg()}"
}
