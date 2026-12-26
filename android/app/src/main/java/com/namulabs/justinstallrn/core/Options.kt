// 설치 옵션: 방법(일반 · 무선 디버깅 · Shizuku · 루트)마다 되는 것과 안 되는 까닭, pm 명령으로 옮기기
package com.namulabs.justinstallrn.core

enum class Way { NORMAL, ADB, SHIZUKU, ROOT; val shell get() = this != NORMAL }

data class Opts(
    /** 새 버전 위에 옛 버전 */ val downgrade: Boolean = false, val test: Boolean = false, val grantAll: Boolean = false, val restrict: Boolean = false, val oldTarget: Boolean = false, val instant: Boolean = false,
    /** 설치한 앱으로 적힐 패키지 */ val installer: String = "", /** 0 모름 · 1 정책 · 2 복원 · 3 새 기기 · 4 직접 */ val reason: Int = 4, /** 0 자동 · 1 내장 · 2 외장 먼저 */ val place: Int = 0, val abi: String = "",
    /** 옛 앱과 데이터를 지우고 새로 */ val fresh: Boolean = false,
    /** 설치한 뒤 */ val verify: Boolean = true, val compile: Boolean = false, val open: Boolean = false, val deleteSource: Boolean = false, /** 덮어쓰기 전에 지금 버전 보관 */ val keepOld: Boolean = true,
)

enum class Opt { DOWNGRADE, TEST, GRANT, RESTRICT, OLD_TARGET, INSTANT, INSTALLER, ABI, COMPILE }

object Options {
    /** 쓸 수 없으면 까닭 */
    fun blocked(o: Opt, way: Way, sdk: Int): Pair<String, String>? {
        val need = when (o) { Opt.OLD_TARGET -> 34; Opt.RESTRICT -> 29; else -> 26 }
        return when {
            sdk < need -> "Android ${name(need)} 부터 있는 기능입니다" to "Needs Android ${name(need)}"
            !way.shell -> "일반 설치에서는 Android 가 허락하지 않습니다. 무선 디버깅 · Shizuku · 루트로 설치할 때 됩니다" to "Android doesn't allow this in a normal install. Works with wireless debugging, Shizuku or root"
            else -> null
        }
    }
    /** 셸로만 되는 옵션을 골랐는지 */
    fun shellOnly(o: Opts) = o.downgrade || o.test || o.grantAll || o.restrict || o.oldTarget || o.instant || o.compile || o.installer.isNotBlank() || o.abi.isNotBlank()
    fun name(sdk: Int) = when (sdk) { 26 -> "8.0"; 27 -> "8.1"; 28 -> "9"; 29 -> "10"; 30 -> "11"; 31 -> "12"; 32 -> "12L"; else -> if (sdk in 33..36) "${sdk - 20}" else if (sdk > 36) "${sdk - 20}" else OLD[sdk] ?: "$sdk" }
    private val OLD = mapOf(1 to "1.0", 14 to "4.0", 15 to "4.0.3", 16 to "4.1", 17 to "4.2", 18 to "4.3", 19 to "4.4", 20 to "4.4W", 21 to "5.0", 22 to "5.1", 23 to "6.0", 24 to "7.0", 25 to "7.1")

    /** pm install-create 에 넘길 것. 늘 기본 사용자(0)에게만 */
    fun flags(o: Opts, sdk: Int, inherit: String? = null): List<String> = buildList {
        add("-r"); if (inherit != null) { add("-p"); add(inherit) }
        if (o.downgrade) add("-d"); if (o.test) add("-t"); if (o.grantAll) add("-g"); if (o.restrict && sdk >= 29) add("--restrict-permissions"); if (o.oldTarget && sdk >= 34) add("--bypass-low-target-sdk-block"); if (o.instant) add("--instant")
        if (o.installer.isNotBlank() && Packs.NAME.matches(o.installer)) { add("-i"); add(o.installer) }
        if (o.place in 1..2) { add("--install-location"); add("${o.place}") }; if (o.reason in 1..4) { add("--install-reason"); add("${o.reason}") }; if (o.abi.isNotBlank()) { add("--abi"); add(o.abi) }
        add("--user"); add("0")
    }
}

/** 설치하기 전에 미리 보이는 문제 */
class Issue(val level: Level, val ko: String, val en: String, val fix: Fix? = null) {
    enum class Level { STOP, WARN, INFO }
    enum class Fix { DOWNGRADE, TEST, OLD_TARGET, FRESH, MODIFY }
}

/** 지금 깔려 있는 앱 */
class Now(val code: Long, val version: String, val signers: Set<String>, val system: Boolean, val debuggable: Boolean, val target: Int)

object Preflight {
    fun check(p: Pack, chosen: Set<String>, now: Now?, signers: Set<String>, signOk: Boolean, d: Device, way: Way, o: Opts): List<Issue> = buildList {
        val b = p.main; fun stop(ko: String, en: String, f: Issue.Fix? = null) = add(Issue(Issue.Level.STOP, ko, en, f))
        fun warn(ko: String, en: String, f: Issue.Fix? = null) = add(Issue(Issue.Level.WARN, ko, en, f))
        if (p.base == null) { if (now == null || now.code != b.code) stop("기본 APK 가 없습니다. 같은 버전(${b.code})이 깔려 있어야 조각만 더할 수 있습니다", "The base APK is missing. Parts can only be added to the same installed version (${b.code})") else add(Issue(Issue.Level.INFO, "깔려 있는 앱에 조각만 더합니다", "Only adds parts to the installed app")) }
        if (!signOk) stop("서명이 없거나 파일이 바뀌었습니다. Android 가 설치하지 않습니다. '바꿔서 설치' 로 내 열쇠로 다시 서명할 수 있습니다", "Not signed, or changed after signing. Android won't install it. 'Change first' can sign it with your own key", Issue.Fix.MODIFY)
        if (b.min > d.sdk) stop("Android ${Options.name(b.min)} 부터 되는 앱입니다 (이 폰은 ${Options.name(d.sdk)})", "Needs Android ${Options.name(b.min)} (this phone has ${Options.name(d.sdk)})")
        val abis = p.chosen(chosen).flatMap { it.abis }.toSet()
        if (abis.isNotEmpty() && abis.none { it in d.abis }) stop("이 폰의 프로세서(${d.abis.firstOrNull()})용이 아닙니다. 들어 있는 것: ${abis.joinToString()}", "Not made for this phone's processor (${d.abis.firstOrNull()}). It contains: ${abis.joinToString()}")
        if (b.needsSplits && p.base != null && p.splits.none { it.split in chosen }) warn("조각이 더 있어야 하는 앱입니다. 이 파일만으로는 설치되지 않거나 바로 꺼질 수 있습니다", "This app needs more parts. With this file alone it may not install or may close at once")
        if (now != null && !o.fresh) {
            if (signers.isNotEmpty() && now.signers.isNotEmpty() && signers.intersect(now.signers).isEmpty()) stop("깔려 있는 앱과 서명이 다릅니다. 옛 앱을 지워야 깔 수 있고, 지우면 앱의 데이터도 사라집니다", "Its signature differs from the installed app. You'd have to remove the old app first, which erases its data", if (now.system) null else Issue.Fix.FRESH)
            if (b.code < now.code && !(o.downgrade && way.shell)) stop("깔려 있는 ${now.version} 보다 옛 버전입니다" + if (way.shell) "" else ". 일반 설치로는 데이터를 둔 채 되돌릴 수 없습니다", "Older than the installed ${now.version}" + if (way.shell) "" else ". A normal install can't go back and keep the data", if (way.shell) Issue.Fix.DOWNGRADE else if (now.system) null else Issue.Fix.FRESH)
            if (b.code < now.code && o.downgrade && way.shell && !now.debuggable) warn("보통 앱은 Android 가 옛 버전 덮어쓰기를 막는 폰이 많습니다. 막히면 아무것도 바뀌지 않습니다", "Many phones refuse to put an older version over a normal app. If refused, nothing changes", if (now.system) null else Issue.Fix.FRESH)
        }
        if (b.testOnly && !(o.test && way.shell)) stop("시험용으로 만든 앱입니다" + if (way.shell) ". '시험용 앱 허용' 을 켜세요" else ". 일반 설치로는 깔리지 않습니다", "Marked as a test build" + if (way.shell) ". Turn on 'Allow test apps'" else ", which a normal install refuses", if (way.shell) Issue.Fix.TEST else Issue.Fix.MODIFY)
        val low = when { d.sdk >= 35 -> 24; d.sdk >= 34 -> 23; else -> 0 }
        if (b.target < low && (now == null || now.target >= low) && !(o.oldTarget && way.shell)) stop("아주 옛 Android 용이라 이 폰이 막습니다 (대상 Android ${Options.name(b.target)})", "Made for a very old Android, so this phone blocks it (target Android ${Options.name(b.target)})", if (way.shell) Issue.Fix.OLD_TARGET else Issue.Fix.MODIFY)
        if (o.fresh && now != null) warn("옛 앱을 지우고 새로 깝니다. 그 앱의 데이터 · 로그인은 되돌릴 수 없습니다", "The old app is removed first. Its data and sign-in can't be brought back")
        if (b.debuggable) add(Issue(Issue.Level.INFO, "디버그용으로 만든 앱입니다. 다른 도구가 앱 안을 들여다볼 수 있습니다", "A debug build: other tools can look inside this app"))
    }
}

/** 시스템이 돌려준 실패 이유를 사람 말로 */
object Reasons {
    private val MAP = listOf(
        "UPDATE_INCOMPATIBLE" to ("깔려 있는 앱과 서명이 다릅니다. 옛 앱을 지운 뒤에 깔 수 있습니다 (데이터도 지워짐)" to "The installed app has another signature. Remove it first (its data goes too)"),
        "SHARED_USER_INCOMPATIBLE" to ("함께 쓰는 앱(sharedUserId)과 서명이 달라 깔 수 없습니다" to "Its signature differs from the apps it shares storage with (sharedUserId)"),
        "VERSION_DOWNGRADE" to ("더 새 버전이 깔려 있습니다. 이 폰은 데이터를 둔 채 옛 버전으로 바꾸는 것을 막습니다" to "A newer version is installed, and this phone doesn't allow going back while keeping the data"),
        "INSUFFICIENT_STORAGE" to ("저장 공간이 모자랍니다" to "Not enough storage"),
        "NO_MATCHING_ABIS" to ("이 폰의 프로세서용이 아닙니다" to "Not made for this phone's processor"),
        "OLDER_SDK" to ("이 폰의 Android 보다 새 버전이 있어야 합니다" to "Needs a newer Android than this phone has"),
        "DEPRECATED_SDK_VERSION" to ("너무 옛 Android 용이라 막혔습니다" to "Blocked: made for a very old Android"),
        "TEST_ONLY" to ("시험용 앱이라 막혔습니다" to "Blocked: it's a test build"),
        "MISSING_SPLIT" to ("앱의 조각이 모자랍니다. 묶음 파일(.apks · .xapk · .apkm)을 통째로 여세요" to "Parts of the app are missing. Open the whole bundle (.apks, .xapk, .apkm)"),
        "CONFLICTING_PROVIDER" to ("같은 내부 창구를 쓰는 앱이 이미 있습니다. 그 앱을 지우거나 '바꿔서 설치' 로 이름을 바꾸세요" to "Another app already uses the same provider name. Remove that app or rename this one with 'Change first'"),
        "DUPLICATE_PERMISSION" to ("다른 앱이 같은 권한을 먼저 만들어 두었습니다" to "Another app already defines the same permission"),
        "NO_CERTIFICATES" to ("서명이 없거나 깨졌습니다" to "The signature is missing or broken"), "INVALID_APK" to ("앱 파일이 깨졌거나 조각의 버전이 서로 다릅니다" to "The file is damaged, or its parts are from different versions"), "BAD_SIGNATURE" to ("앱 파일이 깨졌습니다" to "The file is damaged"), "PARSE_FAILED" to ("Android 가 앱 파일을 읽지 못했습니다" to "Android couldn't read this app file"),
        "VERIFICATION" to ("Play 프로텍트나 다른 검사가 막았습니다" to "Blocked by Play Protect or another checker"), "USER_RESTRICTED" to ("이 폰의 설정이 설치를 막습니다. 샤오미 등은 개발자 옵션의 'USB 를 통해 설치' 도 켜야 합니다" to "A setting on this phone blocks installs. Some brands also need 'Install via USB' in Developer options"),
        "DEV_VERIFICATION" to ("Google 의 개발자 확인에 막혔습니다. 검사받지 않는 길(무선 디버깅·Shizuku·루트)이나 고급 절차로 설치하세요" to "Blocked by Google's developer verification. Install over an unchecked way (wireless debugging, Shizuku, root) or the advanced flow"),
        "ABORTED" to ("설치를 그만두었습니다" to "The install was cancelled"), "BLOCKED" to ("시스템이 설치를 막았습니다" to "The system blocked the install"), "MISSING_SHARED_LIBRARY" to ("이 폰에 없는 라이브러리가 필요한 앱입니다" to "Needs a library this phone doesn't have"),
        "DELETE_FAILED_DEVICE_POLICY_MANAGER" to ("기기 관리자 앱이라 지울 수 없습니다. 설정 › 보안에서 먼저 해제하세요" to "It's a device admin app. Turn that off in Settings first"), "DELETE_FAILED" to ("Android 가 지우지 못했습니다" to "Android couldn't remove it"),
    )
    fun of(raw: String): Pair<String, String> = MAP.find { it.first in raw }?.second ?: if (SPACE.containsMatchIn(raw)) of("INSUFFICIENT_STORAGE") else clean(raw).let { m -> if (m.isEmpty()) "Android 가 설치를 거절했습니다" to "Android refused the install" else "Android 가 설치를 거절했습니다: $m" to "Android refused the install: $m" }
    /** 자리가 모자랄 때 Android 가 코드 없이 주는 글들 */
    private val SPACE = Regex("not enough space|no space left|ENOSPC|allocatable|insufficient storage", RegexOption.IGNORE_CASE)
    /** 모르는 이유는 시스템이 준 글의 첫 줄을 그대로 덧붙임 */
    private fun clean(raw: String) = raw.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty().removePrefix("Failure ").trim('[', ']').take(140)
    fun code(raw: String) = Regex("""(INSTALL|DELETE)_[A-Z_]+""").find(raw)?.value ?: ""
}

/** 위험 권한(물어보고 주는 것)과 특별 권한을 쉬운 말로 */
object Perms {
    class P(val ko: String, val en: String, val danger: Boolean = true)
    private const val A = "android.permission."
    private val M: Map<String, P> = mapOf(
        "CAMERA" to P("카메라로 사진 · 동영상 찍기", "Take photos and videos"), "RECORD_AUDIO" to P("마이크로 녹음하기", "Record with the microphone"),
        "ACCESS_FINE_LOCATION" to P("정확한 위치 알기", "Know your exact location"), "ACCESS_COARSE_LOCATION" to P("대략의 위치 알기", "Know your rough location"), "ACCESS_BACKGROUND_LOCATION" to P("쓰지 않을 때도 위치 알기", "Know your location even when not in use"),
        "READ_CONTACTS" to P("연락처 읽기", "Read your contacts"), "WRITE_CONTACTS" to P("연락처 바꾸기", "Change your contacts"), "GET_ACCOUNTS" to P("폰의 계정 목록 보기", "See the accounts on this phone"),
        "READ_CALENDAR" to P("일정 읽기", "Read your calendar"), "WRITE_CALENDAR" to P("일정 바꾸기", "Change your calendar"),
        "READ_PHONE_STATE" to P("통화 상태 · 기기 정보 읽기", "Read call state and phone details"), "READ_PHONE_NUMBERS" to P("내 전화번호 읽기", "Read your phone number"), "CALL_PHONE" to P("바로 전화 걸기 (요금이 들 수 있음)", "Place calls (may cost money)"), "ANSWER_PHONE_CALLS" to P("걸려 온 전화 받기", "Answer calls"), "READ_CALL_LOG" to P("통화 기록 읽기", "Read your call log"), "WRITE_CALL_LOG" to P("통화 기록 바꾸기", "Change your call log"), "PROCESS_OUTGOING_CALLS" to P("거는 전화 살피기", "Watch outgoing calls"),
        "SEND_SMS" to P("문자 보내기 (요금이 들 수 있음)", "Send texts (may cost money)"), "RECEIVE_SMS" to P("오는 문자 받기", "Receive texts"), "READ_SMS" to P("문자 읽기 (인증번호 포함)", "Read texts, including codes"), "RECEIVE_MMS" to P("MMS 받기", "Receive MMS"),
        "READ_EXTERNAL_STORAGE" to P("사진 · 파일 읽기", "Read photos and files"), "WRITE_EXTERNAL_STORAGE" to P("사진 · 파일 바꾸기", "Change photos and files"), "READ_MEDIA_IMAGES" to P("사진 보기", "See your photos"), "READ_MEDIA_VIDEO" to P("동영상 보기", "See your videos"), "READ_MEDIA_AUDIO" to P("음악 · 녹음 듣기", "Read music and audio"), "ACCESS_MEDIA_LOCATION" to P("사진 속 촬영 위치 보기", "See where photos were taken"),
        "BODY_SENSORS" to P("심박수 등 몸 센서", "Body sensors such as heart rate"), "ACTIVITY_RECOGNITION" to P("걷기 · 뛰기 알기", "Notice walking and running"), "BLUETOOTH_SCAN" to P("주변 블루투스 기기 찾기", "Find nearby Bluetooth devices"), "BLUETOOTH_CONNECT" to P("블루투스 기기에 연결", "Connect to Bluetooth devices"), "BLUETOOTH_ADVERTISE" to P("주변 기기에 이 폰 알리기", "Be visible to nearby devices"), "NEARBY_WIFI_DEVICES" to P("주변 Wi-Fi 기기 찾기", "Find nearby Wi-Fi devices"), "POST_NOTIFICATIONS" to P("알림 보내기", "Send notifications"),
        "SYSTEM_ALERT_WINDOW" to P("다른 앱 위에 표시하기", "Draw over other apps"), "MANAGE_EXTERNAL_STORAGE" to P("모든 파일 읽고 바꾸기", "Read and change all files"), "REQUEST_INSTALL_PACKAGES" to P("다른 앱 설치하기", "Install other apps"), "BIND_ACCESSIBILITY_SERVICE" to P("화면 내용을 읽고 대신 누르기 (접근성)", "Read the screen and tap for you (accessibility)"), "BIND_DEVICE_ADMIN" to P("기기 관리자", "Device admin"), "BIND_NOTIFICATION_LISTENER_SERVICE" to P("모든 알림 읽기", "Read all notifications"), "BIND_VPN_SERVICE" to P("인터넷 통로가 되기 (VPN)", "Route your internet (VPN)"), "PACKAGE_USAGE_STATS" to P("어떤 앱을 쓰는지 보기", "See which apps you use"), "WRITE_SETTINGS" to P("시스템 설정 바꾸기", "Change system settings"), "SCHEDULE_EXACT_ALARM" to P("정해진 때에 깨우기", "Wake at exact times"),
        "INTERNET" to P("인터넷", "Internet", false), "ACCESS_NETWORK_STATE" to P("연결 상태 보기", "See network state", false), "VIBRATE" to P("진동", "Vibrate", false), "WAKE_LOCK" to P("화면이 꺼져도 일하기", "Work while the screen is off", false), "FOREGROUND_SERVICE" to P("오래 걸리는 일 이어서 하기", "Keep long work running", false), "RECEIVE_BOOT_COMPLETED" to P("폰을 켤 때 함께 시작", "Start with the phone", false), "USE_BIOMETRIC" to P("지문 · 얼굴 확인", "Fingerprint or face check", false), "QUERY_ALL_PACKAGES" to P("깔린 앱 모두 보기", "See every installed app"), "NFC" to P("NFC", "NFC", false),
    )
    fun of(name: String): P? = if (name.startsWith(A)) M[name.substring(A.length)] else null
    fun short(name: String) = name.substringAfterLast('.')
}
