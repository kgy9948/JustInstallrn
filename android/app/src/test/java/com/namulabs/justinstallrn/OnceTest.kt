package com.namulabs.justinstallrn

import com.namulabs.justinstallrn.core.*
import com.namulabs.justinstallrn.core.OnceCore.End
import com.namulabs.justinstallrn.core.OnceCore.Phase
import org.junit.Assert.*
import org.junit.Test

/** 켜기 전 상태로 되돌리는 셈: 모든 처음 상태 · 앱이 꺼진 뒤 · 사용자가 그사이 바꾼 것 */
class OnceTest {
    private class Phone(override var dev: Boolean, wifi: Boolean, override var usb: Boolean = false) : Switches, Slip {
        var note: String? = null; /** 쪽지보다 먼저 스위치를 바꾸면 안 됨 */ var early = false; var refuse = false
        override var wifi = wifi; set(v) { if (v && note == null) early = true; if (!refuse) field = v }
        override fun read() = note; override fun write(s: String?) { note = s }
        val state get() = Triple(dev, wifi, usb)
    }
    private var clock = 1_000_000L
    private fun core(p: Phone) = OnceCore(p, p) { clock }
    private val T = listOf(false, true)

    @Test fun backToEveryStartingState() { for (dev in T) for (wifi in T) for (usb in T) { val p = Phone(dev, wifi, usb); val was = p.state; val c = core(p)
        assertEquals(!wifi, c.begin()); assertTrue(p.wifi); assertTrue(p.dev || wifi); c.opened(); assertEquals(if (wifi) End.NONE else End.BACK, c.end()); assertEquals(was, p.state); assertFalse(c.pending); assertFalse(p.early) } }
    @Test fun appClosedOrRebooted() { for (dev in T) for (off in T) { val p = Phone(dev, false); core(p).run { begin(); opened() }; if (off) p.wifi = false   /* Android 이 부팅할 때 끔 */; assertEquals(End.BACK, core(p).end()); assertEquals(Triple(dev, false, false), p.state); assertNull(p.note) } }
    @Test fun oneSessionForManyInstalls() { val p = Phone(false, false); val c = core(p); c.begin(); c.opened(); assertTrue(c.begin()); assertEquals(Phase.OPEN, c.phase); c.end(); assertEquals(Triple(false, false, false), p.state) }
    @Test fun userSwitchedItOnMeanwhile() { val p = Phone(false, false); val c = core(p); c.begin(); c.opened()
        p.wifi = false; c.seen(false, true); p.wifi = true; c.seen(true, true); assertEquals(End.LEFT, c.end()); assertEquals(Triple(true, true, false), p.state); assertFalse(c.pending) }
    @Test fun userSwitchedItOff() { val p = Phone(false, false); val c = core(p); c.begin(); c.opened(); p.wifi = false; c.seen(false, true); assertEquals(End.BACK, c.end()); assertEquals(Triple(false, false, false), p.state)
        val q = Phone(false, false); val d = core(q); d.begin(); d.opened(); q.wifi = false; d.seen(false, true); assertTrue(d.begin()); d.opened(); assertTrue(q.wifi); d.end(); assertEquals(Triple(false, false, false), q.state) }
    @Test fun networkDropIsNotTheUser() { val p = Phone(false, false); val c = core(p); c.begin(); c.opened(); p.wifi = false; c.seen(false, false); p.wifi = true; c.seen(true, true); assertEquals(End.BACK, c.end()); assertEquals(Triple(false, false, false), p.state) }
    @Test fun usbDebuggingTurnedOnMeanwhileKeepsDeveloperOptions() { val p = Phone(false, false); val c = core(p); c.begin(); c.opened(); p.usb = true; c.end(); assertEquals(Triple(true, false, true), p.state) }
    @Test fun lateAnswerToTheAllowWindow() { val p = Phone(false, false); val c = core(p); c.begin(); p.wifi = false; c.seen(false, true); assertEquals(End.BACK, c.end()); assertFalse(p.dev); assertEquals(Phase.LATE, c.phase)
        clock += 60_000; p.wifi = true; assertTrue(c.seen(true, true)); assertFalse(p.wifi); assertFalse(c.pending) }
    @Test fun muchLaterItIsTheUser() { val p = Phone(false, false); val c = core(p); c.begin(); p.wifi = false; c.end(); clock += OnceCore.LATE_MS + 1; p.wifi = true; assertFalse(c.seen(true, true)); assertTrue(p.wifi); assertFalse(c.pending)
        val q = Phone(true, false); val d = core(q); d.begin(); q.wifi = false; d.end(); clock += OnceCore.LATE_MS + 1; q.wifi = true; assertEquals(End.NONE, d.end()); assertTrue(q.wifi); assertFalse(d.pending) }
    @Test fun lateThenNewInstall() { val p = Phone(false, false); val c = core(p); c.begin(); p.wifi = false; c.end(); assertTrue(c.begin()); c.opened(); assertEquals(End.BACK, c.end()); assertEquals(Triple(false, false, false), p.state); assertFalse(c.pending) }
    @Test fun refusedToGoOffIsTriedAgain() { val p = Phone(false, false); val c = core(p); c.begin(); c.opened(); p.refuse = true; assertEquals(End.STUCK, c.end()); assertTrue(c.pending); p.refuse = false; assertEquals(End.BACK, c.end()); assertFalse(p.wifi); assertFalse(c.pending) }
    @Test fun brokenNoteStillSwitchesOff() { val p = Phone(true, true); p.note = "x"; assertEquals(End.BACK, core(p).end()); assertEquals(Triple(true, false, false), p.state) }
    @Test fun whatTheShellOwesAfterGivingTheRightBack() { for (dev in T) for (usb in T) { val p = Phone(dev, false, usb); val c = core(p); assertEquals(false to false, c.owed()); c.begin(); c.opened(); assertEquals(!dev to true, c.owed()) }
        val p = Phone(false, true); val c = core(p); c.begin(); assertEquals(false to false, c.owed()) }
    @Test fun optionsThatNeedTheShell() { assertFalse(Options.shellOnly(Opts(fresh = true, open = true))); assertTrue(Options.shellOnly(Opts(downgrade = true))); assertTrue(Options.shellOnly(Opts(installer = "a.b"))) }
}
