// 위험한 설정의 셈: 끄기 전에 이름과 옛 값을 적어 두고, 끄고 켠 뒤에는 늘 폰의 진짜 상태를 다시 읽어 그대로 말함
package com.namulabs.justinstallrn.core

/** 폰 쪽 일. 시험에서는 가짜로 바꿔 끼움 */
interface RiskPhone {
    /** 검증 서비스를 가진 시스템 앱: 이름 → 켜져 있는지. 꺼 둔 것도 나와야 함 */
    fun verifiers(): Map<String, Boolean>
    /** 이 앱이 켜져 있는지, 없으면 null */
    fun enabled(pkg: String): Boolean?
    /** 셸 명령. 길이 없으면 예외 */
    fun shell(cmd: String): String
    fun get(key: String): String?
    /** 권한으로 바로 쓰기 (null = 지우기). 못 하면 false */
    fun put(key: String, v: String?): Boolean
    /** 앱이 꺼져도 남는 기록. write 는 저장이 끝난 뒤에 돌아와야 함 */
    fun read(key: String): String?
    fun write(vararg kv: Pair<String, String?>)
    fun sleep(ms: Long)
}

class RiskCore(private val p: RiskPhone) {
    companion object {
        const val CONSENT = "package_verifier_user_consent"; const val ADB = "verifier_verify_adb_installs"; private const val NONE = "-"
        private val NAME = Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")
        /** 검증 서비스와 상관없는 것이 분명한 실패. 나머지는 상관이 있을 수 있음 */
        private val OTHER = listOf("ABORTED", "TIMEOUT", "NO_SOURCE", "UPDATE_INCOMPATIBLE", "SHARED_USER", "DOWNGRADE", "INSUFFICIENT_STORAGE", "NO_MATCHING_ABIS", "OLDER_SDK", "DEPRECATED_SDK", "TEST_ONLY", "MISSING_SPLIT", "CONFLICTING_PROVIDER", "DUPLICATE_PERMISSION", "NO_CERTIFICATES", "INVALID_APK", "BAD_SIGNATURE", "MISSING_SHARED_LIBRARY", "PARSE_FAILED")
        fun maybeVerifier(raw: String) = raw.startsWith("DEV_VERIFICATION") || OTHER.none { it in raw }
    }
    /** 적어 둔 이름, 없으면(0.10.1 이전) 지금 폰에서 찾은 것 — 꺼져 있는 것 먼저 */
    fun pkg(): String? { val v = p.verifiers(); return p.read("verPkg")?.takeIf { p.enabled(it) != null } ?: v.entries.firstOrNull { !it.value }?.key ?: v.keys.firstOrNull() }
    /** 진짜 상태: true 켜짐 · false 꺼짐 · null 이 폰에 없음 */
    fun verifierOn(): Boolean? = pkg()?.let { p.enabled(it) }
    fun ppOff() = p.read("ppOff") == "true"

    /** 앱이 켜질 때: 옛 기록을 진짜 상태에 맞춤. 꺼진 채라면 이름을 적어 둠 */
    fun reconcile() {
        val k = pkg()
        if (k != null && p.enabled(k) == false) p.write("verOff" to "true", "verPkg" to k)
        else if (p.read("verOff") == "true" && k != null) p.write("verOff" to null, "verPkg" to null)
        if (ppOff() && (p.get(CONSENT)?.toIntOrNull() ?: 0) >= 0) p.write("ppOff" to null, "ppOld" to null, "adbOld" to null)
    }

    private fun settled(k: String, on: Boolean): Boolean { for (i in 0 until 20) { if (p.enabled(k) == on) return true; p.sleep(150) }; return false }
    private fun failed(out: String) = Say("폰이 받아들이지 않았습니다: ${line(out)}", "The phone didn't accept it: ${line(out)}")
    private fun line(s: String) = s.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.take(160) ?: "-"

    /** 끄기 전에: 이 길로 다시 켤 수 있는지 실제로 해 봄 (켜져 있는 것을 켜 보므로 바뀌는 것은 없음) */
    fun prove(): String {
        val k = pkg()?.takeIf { NAME.matches(it) } ?: throw Say("이 폰에서는 검증 서비스를 찾지 못했습니다", "No verifier service was found on this phone")
        if (p.enabled(k) != true) throw Say("검증 서비스는 이미 꺼져 있습니다", "The verifier is off already")
        val out = p.shell("pm enable --user 0 $k"); if ("enabled" !in out) throw failed(out); return k
    }
    fun verifierOff() {
        val k = prove(); p.write("verPkg" to k, "verOff" to "true")
        val out = try { p.shell("pm disable-user --user 0 $k") } catch (e: Throwable) { reconcile(); throw e }
        if (!settled(k, false)) { reconcile(); throw failed(out) }
    }
    fun verifierBack() {
        val k = pkg()?.takeIf { NAME.matches(it) } ?: throw Say("검증 서비스를 찾지 못했습니다. PC 에서 'adb shell pm list packages -d' 로 꺼진 앱을 찾아 주세요", "The verifier wasn't found. On a PC, 'adb shell pm list packages -d' lists what is off")
        if (p.enabled(k) != true) { val out = p.shell("pm enable --user 0 $k"); if (!settled(k, true)) throw failed(out) }
        p.write("verOff" to null, "verPkg" to null)
    }

    private fun set(key: String, v: String?) {
        if (!p.put(key, v) || p.get(key) != v) p.shell(if (v == null) "settings delete global $key" else "settings put global $key $v")
        if (p.get(key) != v) throw failed("$key=${p.get(key)}")
    }
    fun protectOff() {
        if (!ppOff()) p.write("ppOld" to (p.get(CONSENT) ?: NONE), "adbOld" to (p.get(ADB) ?: NONE), "ppOff" to "true")
        try { set(CONSENT, "-1"); set(ADB, "0") } catch (e: Throwable) { runCatching { protectBack() }; reconcile(); throw e }
    }
    /** 끄기 전 값으로. 값을 적지 않은 옛 판에서 꺼 둔 것은 켜짐(1)으로 */
    fun protectBack() {
        val num = { s: String? -> s?.toIntOrNull()?.toString() }
        val a = p.read("ppOld"); set(CONSENT, if (a == NONE) null else num(a)?.takeIf { it.toInt() >= 0 } ?: "1")
        val b = p.read("adbOld"); if (b != null) set(ADB, if (b == NONE) null else num(b) ?: "1") else if (p.get(ADB) == "0") set(ADB, "1")
        p.write("ppOff" to null, "ppOld" to null, "adbOld" to null)
    }
    /** PC 에서 되돌리는 명령. 늘 진짜 이름으로 */
    fun commands(): List<String> = buildList {
        if (ppOff()) { val a = p.read("ppOld"); add(if (a == NONE) "adb shell settings delete global $CONSENT" else "adb shell settings put global $CONSENT 1"); val b = p.read("adbOld"); add(if (b == NONE) "adb shell settings delete global $ADB" else "adb shell settings put global $ADB ${b?.toIntOrNull() ?: 1}") }
        if (verifierOn() == false) add("adb shell pm enable --user 0 ${pkg()}")
    }
}
