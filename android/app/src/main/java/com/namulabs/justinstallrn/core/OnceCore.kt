// '설치할 때만 디버깅 켜기' 의 셈: 켜기 전 상태를 먼저 적어 두고, 끝나면 그 상태로. 사용자가 그사이 직접 켠 것은 그대로 둠
package com.namulabs.justinstallrn.core

/** 폰의 스위치 셋. usb 는 읽기만 하고 바꾸지 않음 */
interface Switches { var dev: Boolean; var wifi: Boolean; val usb: Boolean }
/** 앱이 꺼져도 남는 쪽지 한 장. write 는 저장이 끝난 뒤에 돌아와야 함 */
interface Slip { fun read(): String?; fun write(s: String?) }

class OnceCore(private val sw: Switches, private val slip: Slip, private val now: () -> Long = System::currentTimeMillis) {
    /** OPENING 켰지만 아직 못 붙음(허용 창) · OPEN 붙음 · NET Wi-Fi 가 끊겨 꺼짐 · LOST 누가 끔 · THEIRS 누가 끄고 다시 켬 · LATE 포기했지만 허용 창이 남아 있을 수 있음 */
    enum class Phase { OPENING, OPEN, NET, LOST, THEIRS, LATE }
    enum class End { /** 우리가 켠 것이 없음 */ NONE, BACK, /** 사용자가 켠 것이라 둠 */ LEFT, /** 끄지 못함: 쪽지를 남겨 다시 해 봄 */ STUCK }
    private class Note(val dev: Boolean, val usb: Boolean, val phase: Phase, val time: Long)

    private fun load(): Note? = slip.read()?.split('|')?.let { a -> runCatching { Note(a[0] == "1", a[1] == "1", Phase.valueOf(a[2]), a[3].toLong()) }.getOrElse { Note(true, true, Phase.OPEN, 0) } }   // 읽을 수 없는 쪽지: 무선 디버깅만 끔
    private fun save(n: Note?) = slip.write(n?.run { "${if (dev) 1 else 0}|${if (usb) 1 else 0}|$phase|$time" })
    private fun Note.to(p: Phase) = Note(dev, usb, p, time)

    /** 개발자 옵션도 꺼야 하는지: 우리가 켰을 때만. 사용자가 그사이 USB 디버깅을 켰으면 그대로 둠 */
    private val Note.closesDev get() = !dev && sw.dev && !(sw.usb && !usb)
    /** 권한을 돌려준 뒤 셸이 대신 꺼야 할 것 (개발자 옵션, 무선 디버깅) */
    @Synchronized fun owed(): Pair<Boolean, Boolean> = load()?.takeIf { it.phase != Phase.LATE && it.phase != Phase.THEIRS }?.let { it.closesDev to true } ?: (false to false)

    /** 되돌릴 것이 남아 있음 */
    val pending: Boolean @Synchronized get() = load() != null
    val phase: Phase? @Synchronized get() = load()?.phase

    /** 켜기. false = 사용자가 이미 켜 둔 것이라 손대지 않음 */
    @Synchronized fun begin(): Boolean {
        val n = load(); if (sw.wifi) { if (n == null || n.phase == Phase.LATE) { save(null); return false }; return n.phase != Phase.THEIRS }
        save(if (n != null && n.phase != Phase.LATE) n.to(Phase.OPENING) else Note(sw.dev, sw.usb, Phase.OPENING, now()))
        if (!sw.dev) sw.dev = true; sw.wifi = true; return true
    }
    /** 연결까지 됨: 이제부터 꺼졌다 켜지면 사용자가 한 일 */
    @Synchronized fun opened() { load()?.let { if (it.phase in setOf(Phase.OPENING, Phase.NET)) save(it.to(Phase.OPEN)) } }
    /** 무선 디버깅 스위치가 바뀐 것을 봄. true = 늦게 허용되어 켜진 것을 다시 끔 */
    @Synchronized fun seen(on: Boolean, network: Boolean): Boolean {
        val n = load() ?: return false
        when (n.phase) {
            Phase.OPEN -> if (!on) save(n.to(if (network) Phase.LOST else Phase.NET))
            Phase.LOST -> if (on) save(n.to(Phase.THEIRS))
            Phase.THEIRS -> if (!on) save(n.to(Phase.LOST))
            Phase.LATE -> if (on) { val ours = now() - n.time in 0..LATE_MS; if (ours) sw.wifi = false; save(null); return ours }
            Phase.OPENING, Phase.NET -> {}
        }
        return false
    }
    /** 켜기 전 상태로 */
    @Synchronized fun end(): End {
        val n = load() ?: return End.NONE
        if (n.phase == Phase.LATE) { if (sw.wifi && now() - n.time in 0..LATE_MS) sw.wifi = false; if (now() - n.time !in 0..LATE_MS) save(null); return End.NONE }
        if (n.phase == Phase.THEIRS && sw.wifi) { save(null); return End.LEFT }
        if (sw.wifi) sw.wifi = false
        if (n.closesDev) sw.dev = false
        if (sw.wifi) return End.STUCK
        save(if (n.phase == Phase.OPENING) Note(n.dev, n.usb, Phase.LATE, now()) else null); return End.BACK
    }
    companion object { /** 허용 창에 늦게 답해도 켜진 채로 두지 않는 동안 */ const val LATE_MS = 180_000L }
}
