// Android 의 설치 창이 마지막으로 준 답을 뜻으로 옮김. '아니요' 를 다른 길로 넘어가도 된다는 뜻으로 읽지 않는 것이 가장 중요함
package com.namulabs.justinstallrn.core

object Verdict {
    /** PackageInstaller.STATUS_FAILURE_ABORTED: 개발자 확인의 거절도, 사람이 그만둔 것도 이 값으로 옴 */
    private const val ABORTED = 3
    private const val DEV = "DEV_VERIFICATION"
    /** android.content.pm.PackageInstaller (Android 16 QPR2 부터) */
    const val EXTRA = "android.content.pm.extra.DEVELOPER_VERIFICATION_FAILURE_REASON"
    const val CONFIRM = "android.content.pm.action.CONFIRM_DEVELOPER_VERIFICATION"
    /** EXTRA 의 값 */
    const val UNKNOWN = 0; const val NETWORK = 1; const val BLOCKED = 2

    /** why = EXTRA (없으면 null), asked = Android 가 개발자 확인 창을 보여 준 뒤의 답인지. 개발자 확인과 상관없으면 null */
    fun raw(status: Int, why: Int?, asked: Boolean, msg: String): String? = if (why == null || why < 0 || status <= 0) null else "$DEV $why ${if (status != ABORTED) "odd" else if (asked) "asked" else "told"} $msg".trim()
    /** 개발자 확인 때문이면 그 까닭 */
    fun reason(raw: String): Int? = if (raw.startsWith("$DEV ")) raw.split(' ')[1].toIntOrNull() else null
    /** 개발자가 확인되지 않아 막힘: 이때만 다른 길을 고르는 단추를 보여 줌. 스스로 넘어가지는 않음 —
     *  Android 17 은 막을 때마다 창을 띄우고, 사람이 그 창에서 그만둔 것과 똑같은 답을 주므로 둘을 가릴 수 없음 */
    fun refused(raw: String) = reason(raw) == BLOCKED && raw.split(' ').getOrNull(2) != "odd"
    /** 셸로 설치할 때는 까닭이 글로만 옴 (Android 17 에서 본 글). 이름 붙이는 데만 씀 */
    private fun told(raw: String): Int? = if ("VERIFICATION_FAILURE" !in raw) null else when { "Verifier rejected" in raw -> BLOCKED; "unavailable network" in raw -> NETWORK; "Verification cannot be completed" in raw || "verifier agent" in raw -> UNKNOWN; else -> null }
    fun text(raw: String): Pair<String, String>? = when (reason(raw) ?: told(raw)) {
        null -> null
        BLOCKED -> "개발자 확인에 막혔습니다. 이 앱을 만든 사람이 Google 에 등록되어 있지 않습니다" to "Blocked by developer verification: whoever made this app isn't registered with Google"
        NETWORK -> "인터넷에 연결되지 않아 개발자 확인을 하지 못했고, 그래서 설치되지 않았습니다. 연결한 뒤 다시 설치해 보세요" to "Not installed: developer verification couldn't reach the internet. Connect and try again"
        else -> "개발자 확인이 끝나지 않아 설치되지 않았습니다. Android 가 까닭은 알려 주지 않았습니다. 잠시 뒤 다시 설치해 보세요" to "Not installed: developer verification didn't finish, and Android gave no reason. Try again in a moment"
    }
}
