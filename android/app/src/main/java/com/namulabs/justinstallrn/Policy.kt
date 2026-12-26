// 'Android 개발자 확인' 페이지: 이 폰의 지금 상태 · 날짜와 출처가 있는 연표 · 막혀도 이어서 설치 · 반대 글 · 위험한 설정(세 번 경고 + 직접 입력)
// 사실은 developer.android.com/developer-verification 과 Android 소스(android.content.pm)에서 확인(2026-12-27). 추측하지 않고, 폰에서 읽거나 '알 수 없음'으로 적는다.
package com.namulabs.justinstallrn

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    /** 시스템 개발자 검증 서비스가 이 폰에 있는지: 공개된 액션으로 찾는다 (패키지 이름을 박아 넣지 않음) */
    fun verifier(): android.content.pm.ResolveInfo? = runCatching {
        c.packageManager.queryIntentServices(Intent("android.content.pm.action.VERIFY_DEVELOPER"), 0).firstOrNull()
    }.getOrNull()
    fun verifierPkg(): String? = verifier()?.serviceInfo?.packageName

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
        add(Fact2("개발자 검증 서비스", "Developer verifier service", if (v != null) t("있음 ($v)", "present ($v)") else if (sdk >= 36) t("찾지 못함", "not found") else t("이 Android 에는 없음", "not on this Android"), v == null))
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

    // ── 위험한 설정: 끄기 전 상태를 적어 두고, 한 번에 되돌리기 ──
    private fun sp() = c.getSharedPreferences("policy", Context.MODE_PRIVATE)
    var ppOff by mutableStateOf(false); private set     // 이 앱이 Play 프로텍트 동의를 꺼 둔 상태
    var verifierOff by mutableStateOf(false); private set
    var until by mutableStateOf(0L); private set         // 저절로 되돌릴 시각 (0 = 없음)
    val anythingOff get() = ppOff || verifierOff
    private val main = Handler(Looper.getMainLooper())

    fun load() { val s = sp(); ppOff = s.getBoolean("ppOff", false); verifierOff = s.getBoolean("verOff", false); until = s.getLong("until", 0L); if (until > 0) arm() }
    private fun save() { sp().edit().putBoolean("ppOff", ppOff).putBoolean("verOff", verifierOff).putLong("until", until).apply() }

    /** Play 프로텍트 설치 검사 끄기/켜기. 이 앱이 가진 권한이나 셸로. 된 뒤 true */
    fun setPlayProtect(on: Boolean): Boolean {
        val v = if (on) 1 else -1
        val ok = runCatching { Settings.Global.putInt(c.contentResolver, "package_verifier_user_consent", v); true }.getOrDefault(false) ||
            shellWay()?.let { w -> runCatching { Ways.shell(w).run("settings put global package_verifier_user_consent $v"); runCatching { Ways.shell(w).run("settings put global verifier_verify_adb_installs ${if (on) 1 else 0}") }; true }.getOrDefault(false) } ?: false
        if (ok) { ppOff = !on; save() }; Ways.tick++; return ok
    }
    /** 시스템 개발자 검증 서비스 끄기(disable-user, 되돌릴 수 있음)/켜기. 셸이 있어야 함 */
    fun setVerifier(on: Boolean): String? {
        val pkg = verifierPkg() ?: return t("이 폰에서는 검증 서비스를 찾지 못했습니다.", "No verifier service was found on this phone.")
        val w = shellWay() ?: return t("무선 디버깅·Shizuku·루트 중 하나가 있어야 합니다.", "Needs wireless debugging, Shizuku or root.")
        val sh = Ways.shell(w)
        return if (on) { sh.run("pm enable --user 0 $pkg"); verifierOff = false; save(); Ways.tick++; null }
        else {
            sh.run("pm disable-user --user 0 $pkg")
            // 서비스를 끈 뒤에도 설치가 되는지 바로 확인할 수 없으므로 끄기만 함. install-existing 로 언제든 되돌아옴
            verifierOff = true; save(); Ways.tick++; null
        }
    }
    /** 모두 켜 두었던 대로 되돌리기 */
    fun restoreAll(): Boolean { var ok = true; if (ppOff) ok = setPlayProtect(true) && ok; if (verifierOff) setVerifier(true)?.let { ok = false }; until = 0; save(); main.removeCallbacksAndMessages(null); return ok }
    /** 분 뒤에 저절로 되돌리기 (0 = 끔) */
    fun setTimer(minutes: Int) { until = if (minutes <= 0) 0 else System.currentTimeMillis() + minutes * 60_000L; save(); main.removeCallbacksAndMessages(null); if (until > 0) arm() }
    private fun arm() { val d = until - System.currentTimeMillis(); main.postDelayed({ if (until > 0 && System.currentTimeMillis() >= until) restoreAll() }, d.coerceIn(1000, 6 * 3600_000L)) }
    fun restoreCommand(): String { val pkg = verifierPkg() ?: "<verifier>"; return buildList {
        if (ppOff) add("adb shell settings put global package_verifier_user_consent 1")
        if (verifierOff) add("adb shell pm enable --user 0 $pkg") }.joinToString("\n") }
}
