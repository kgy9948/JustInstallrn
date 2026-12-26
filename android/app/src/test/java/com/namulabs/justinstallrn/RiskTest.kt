package com.namulabs.justinstallrn

import com.namulabs.justinstallrn.core.*
import org.junit.Assert.*
import org.junit.Test

/** 위험한 설정: 끈 것은 꼭 다시 켤 수 있어야 하고, 안 된 일을 되었다고 하면 안 됨 */
class RiskTest {
    private val V = "com.example.verifier"
    private inner class Phone(var on: Boolean? = true) : RiskPhone {
        val set = HashMap<String, String>(); val slip = HashMap<String, String>(); val ran = ArrayList<String>()
        /** 셸이 없음 · 끄라는 말을 무시함 · 권한이 없음 */ var noShell = false; var deaf = false; var right = true; var slipAtOff: String? = null
        override fun verifiers() = on?.let { mapOf(V to it) } ?: emptyMap()
        override fun enabled(pkg: String) = if (pkg == V) on else null
        override fun shell(cmd: String): String { if (noShell) throw Say("길 없음", "no way"); ran += cmd; val a = cmd.split(' ')
            return when { cmd == "pm enable --user 0 $V" -> { if (!deaf) on = true; if (deaf) "Error: refused" else "Package $V new state: enabled" }
                cmd == "pm disable-user --user 0 $V" -> { slipAtOff = slip["verPkg"]; if (!deaf) on = false; "Package $V new state: disabled-user" }
                cmd.startsWith("settings put global") -> { set[a[3]] = a[4]; "" }; cmd.startsWith("settings delete global") -> { set.remove(a[3]); "" }; else -> error(cmd) } }
        override fun get(key: String) = set[key]
        override fun put(key: String, v: String?): Boolean { if (!right) return false; if (v == null) set.remove(key) else set[key] = v; return true }
        override fun read(key: String) = slip[key]
        override fun write(vararg kv: Pair<String, String?>) = kv.forEach { (k, v) -> if (v == null) slip.remove(k) else slip[k] = v }
        override fun sleep(ms: Long) {}
    }
    private fun fails(a: () -> Unit) = try { a(); fail("should fail") } catch (e: Say) { }

    @Test fun offAndBack() { val p = Phone(); val c = RiskCore(p); c.verifierOff(); assertEquals(false, p.on); assertEquals("name kept before switching off", V, p.slipAtOff)
        assertEquals(listOf("adb shell pm enable --user 0 $V"), c.commands()); RiskCore(p).verifierBack(); assertEquals(true, p.on); assertTrue(p.slip.isEmpty()); assertTrue(c.commands().isEmpty()) }
    @Test fun oldVersionLeftItOff() { val p = Phone(false); p.slip["verOff"] = "true"; val c = RiskCore(p); c.reconcile(); assertEquals(V, p.slip["verPkg"]); assertEquals(false, c.verifierOn()); c.verifierBack(); assertEquals(true, p.on); assertTrue(p.slip.isEmpty()) }
    @Test fun offWithoutAnyRecord() { val p = Phone(false); val c = RiskCore(p); c.reconcile(); assertEquals(false, c.verifierOn()); c.verifierBack(); assertEquals(true, p.on) }
    @Test fun turnedOnElsewhere() { val p = Phone(true); p.slip["verOff"] = "true"; p.slip["verPkg"] = V; RiskCore(p).reconcile(); assertTrue(p.slip.isEmpty()) }
    @Test fun notOffWithoutAWayBack() { val p = Phone(); p.noShell = true; val c = RiskCore(p); fails { c.verifierOff() }; assertEquals(true, p.on); p.noShell = false; p.deaf = true; fails { c.verifierOff() }; assertTrue(p.ran.none { "disable" in it }); assertTrue(p.slip.isEmpty()) }
    @Test fun failedBackStaysKnown() { val p = Phone(); val c = RiskCore(p); c.verifierOff(); p.noShell = true; fails { c.verifierBack() }; p.noShell = false; p.deaf = true; fails { c.verifierBack() }; assertEquals(V, p.slip["verPkg"]); assertEquals(false, c.verifierOn()) }
    @Test fun noVerifier() { val p = Phone(null); val c = RiskCore(p); assertNull(c.verifierOn()); fails { c.verifierOff() }; fails { c.verifierBack() } }
    @Test fun protectKeepsOldValues() { for (old in listOf(null, "1")) for (adb in listOf(null, "0", "1")) for (right in listOf(true, false)) { val p = Phone(); p.right = right; old?.let { p.set[RiskCore.CONSENT] = it }; adb?.let { p.set[RiskCore.ADB] = it }; val was = HashMap(p.set)
        RiskCore(p).protectOff(); assertEquals("-1", p.set[RiskCore.CONSENT]); assertEquals("0", p.set[RiskCore.ADB]); assertTrue(RiskCore(p).ppOff()); RiskCore(p).protectBack(); assertEquals(was, p.set); assertTrue(p.slip.isEmpty()) } }
    @Test fun protectFromOldVersion() { val p = Phone(); p.slip["ppOff"] = "true"; p.set[RiskCore.CONSENT] = "-1"; p.set[RiskCore.ADB] = "0"; val c = RiskCore(p); c.reconcile(); assertTrue(c.ppOff()); c.protectBack(); assertEquals("1", p.set[RiskCore.CONSENT]); assertEquals("1", p.set[RiskCore.ADB]) }
    @Test fun protectNotPossible() { val p = Phone(); p.right = false; p.noShell = true; val c = RiskCore(p); fails { c.protectOff() }; assertNull(p.set[RiskCore.CONSENT]); assertFalse(c.ppOff()) }
    @Test fun whichFailures() { assertTrue(RiskCore.maybeVerifier("DEV_VERIFICATION 2")); assertTrue(RiskCore.maybeVerifier("INSTALL_FAILED_VERIFICATION_FAILURE")); assertTrue(RiskCore.maybeVerifier("")); assertFalse(RiskCore.maybeVerifier("ABORTED user")); assertFalse(RiskCore.maybeVerifier("INSTALL_FAILED_VERSION_DOWNGRADE")) }
}
