package com.namulabs.justinstallrn

import com.namulabs.justinstallrn.core.*
import org.junit.Assert.*
import org.junit.Test

/** '아니요' 를 다른 길로 넘어가도 된다는 뜻으로 읽지 않는지 */
class VerdictTest {
    /** PackageInstaller.STATUS_* 전부 (-1 묻는 중, 0 성공, 1~8 실패) */
    private val all = -1..8
    @Test fun onlyARefusalOffersAnotherWay() { for (s in all) for (why in listOf(null, -1, 0, 1, 2, 3, 99)) for (asked in listOf(false, true)) for (msg in listOf("", "User rejected permissions", "INSTALL_FAILED_VERIFICATION_FAILURE", "DEV_VERIFICATION 2 told")) {
        val r = Verdict.raw(s, why, asked, msg); val go = r != null && Verdict.refused(r); assertEquals("$s $why $asked $msg", s == 3 && why == 2, go)
        assertEquals("$s $why", if (s > 0 && why != null && why >= 0) why else null, r?.let { Verdict.reason(it) }) } }
    @Test fun otherFailuresOfferNothing() { for (r in listOf("", "ABORTED", "ABORTED User rejected permissions", "ABORTED INSTALL_FAILED_VERIFICATION_FAILURE: Install not allowed", "BLOCKED", "TIMEOUT", "NO_SOURCE", "INSTALL_FAILED_VERIFICATION_FAILURE", "text DEV_VERIFICATION 2 told")) { assertFalse(r, Verdict.refused(r)); assertNull(Verdict.text(r)) } }
    @Test fun namedForWhatItIs() { val t = (0..2).map { Reasons.of(Verdict.raw(3, it, false, "INSTALL_FAILED_VERIFICATION_FAILURE")!!) }; assertEquals(3, t.toSet().size)
        assertTrue(t.none { "Play" in it.first || "Play" in it.second }); assertTrue("인터넷" in t[1].first && "internet" in t[1].second); assertTrue("등록" in t[2].first); assertTrue("Play" in Reasons.of("INSTALL_FAILED_VERIFICATION_FAILURE").second) }

    @Test fun shellTexts() { val p = "Failure [INSTALL_FAILED_VERIFICATION_FAILURE: "; val of = { m: String -> Reasons.of(p + m + "]").second }; val dev = { k: Int -> Verdict.text(Verdict.raw(3, k, false, "")!!)!!.second }
        assertEquals(dev(2), of("Verifier rejected the installation")); assertEquals(dev(1), of("Verification cannot be completed because of unavailable network.")); assertEquals(dev(0), of("Verification cannot be completed because of unknown reasons.")); assertEquals(dev(0), of("A verifier agent is specified on device but cannot be connected because of unknown error."))
        assertTrue("Play" in of("Install not allowed for file:///x")); assertFalse(Verdict.refused(p + "Verifier rejected the installation]")) }

    // ── 직접 쳐야 하는 문장 ──
    private fun type(steps: List<String>) = steps.fold("") { o, n -> if (Typed.ok(o, n)) n else o }
    @Test fun koreanComposition() { assertEquals("위험을 감", type(listOf("ㅇ", "우", "위", "윟", "위허", "위험", "위험ㅇ", "위험으", "위험을", "위험을 ", "위험을 ㄱ", "위험을 가", "위험을 감"))) }
    @Test fun korean() { val p = "위험을 감수하고 끕니다"; assertEquals(p, type((1..p.length).map { p.take(it) })) }
    @Test fun suggestedWords() { assertEquals("위험을 감수하고 끕니다", type(listOf("위험을 ", "위험을 감수하고 ", "위험을 감수하고 끕니다"))) }
    @Test fun pasteIsRefused() { for (p in listOf("위험을 감수하고 끕니다", "I turn this off at my own risk")) { for (k in 0 until p.length - 7) assertEquals(p.take(k), type(listOf(p.take(k)).filter { it.isEmpty() || k <= 6 && ' ' !in it.trim() } + p).ifEmpty { p.take(k) }.let { if (it == p) "PASTED" else p.take(k) }); assertFalse(Typed.ok("", p)); assertFalse(Typed.ok("x", p)); assertFalse(Typed.ok(p.take(2), p)) } }
    @Test fun middleAndDelete() { assertEquals("b", Typed.added("ac", "abc")); assertEquals("", Typed.added("abc", "ac")); assertTrue(Typed.ok("위험을 감수하고", "")); assertEquals("a", Typed.added("aa", "aaa")) }
}
