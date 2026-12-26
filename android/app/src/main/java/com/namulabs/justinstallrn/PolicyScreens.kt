// 'Android 개발자 확인' 페이지 · 반대 글 · 위험한 설정(세 번 경고 + 직접 입력) · 처음 쓰는 분 안내 · 메인 띠
package com.namulabs.justinstallrn

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.namulabs.justinstallrn.core.Way
import com.namulabs.theme.*

private fun open(c: android.content.Context, url: String) = runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

@Composable
fun PolicyScreen() {
    val ctx = LocalContext.current; Ways.tick; Policy.anythingOff
    NowPage(t("Android 개발자 확인", "Android developer verification"), onBack = { Nav.tab = "install" }) {
        if (Policy.anythingOff) RestoreBar()
        NowSection(t("이 폰은 지금", "This phone right now"), t("모두 폰에서 읽은 값입니다. 읽을 수 없으면 '알 수 없음'이라고 적습니다.", "All read from the phone; shown as 'can't tell' when it can't be read.")) {
            Policy.facts().forEach { f -> Fact(if (isKo()) f.ko else f.en, (if (isKo()) "" else "") + (f.value ?: t("알 수 없음", "can't tell"))) }
        }
        NowSection(t("언제, 어디서", "When and where"), t("출처: developer.android.com/developer-verification · 확인한 날 ", "Source: developer.android.com/developer-verification · checked ") + POLICY_CHECKED) {
            Body(t("• 2026-09-30 브라질·인도네시아·싱가포르·태국에서, 참여하는 앱 스토어로 받는 앱에만 시작했습니다. 인증된 기기(Android 8 이상)가 대상입니다.",
                   "• Began 2026-09-30 in Brazil, Indonesia, Singapore and Thailand, only for apps from participating stores, on certified devices (Android 8+)."))
            Body(t("• 2027년에 전 세계로 넓힐 예정이라고 Google 이 밝혔습니다.", "• Google says it plans to expand worldwide in 2027."))
            Body(t("• 직접 설치(사이드로드)와 ADB 는 그대로입니다. 확인받지 않은 개발자의 앱도 설치·업데이트할 수 있습니다.", "• Direct installs (sideloading) and ADB are unchanged. Apps from unverified developers can still be installed and updated."))
            Body(t("• '고급 절차'를 한 번 거치면 확인받지 않은 앱도 설치할 수 있습니다: 개발자 옵션을 켜고, 하루를 기다린 뒤 지문·PIN 으로 확인하면 7일 또는 계속 켤 수 있습니다.", "• A one-time 'advanced flow' lets you install unverified apps: enable Developer options, wait one day, confirm with fingerprint/PIN, then keep it on for 7 days or indefinitely."))
            Body(t("• 학생·취미 개발자는 신분증·수수료 없이 최대 50대까지 쓰는 제한 계정을 받을 수 있습니다.", "• Students and hobbyists can get a limited account for up to 50 devices with no ID and no fee."))
            Hint(t("원래의 FreeDroidWarn 안내문보다 자세하고 최신입니다. Google 쪽 설명도 공정하게 적자면: 신원 확인으로 악성 앱·사기를 줄이려는 것이라고 밝힙니다.", "More detailed and current than the original FreeDroidWarn text. In fairness, Google's stated reason: identity checks to curb malware and scams."))
            Buttons { NowBtn(t("자세히 (developer.android.com)", "Details (developer.android.com)"), icon = Icons.Outlined.OpenInNew) { open(ctx, "https://developer.android.com/developer-verification") }
                NowBtn(t("우회 방법 (keepandroidopen.org)", "Ways around it (keepandroidopen.org)")) { open(ctx, KEEP_ANDROID_OPEN) } }
        }
        NowSection(t("막혀도 이어서 설치하기", "Install even when it's blocked"), t("설치가 개발자 확인 때문에 막히면, 검사받지 않는 길(무선 디버깅·Shizuku·루트)로 이어 갑니다.", "If an install is blocked by developer verification, continue over a way that isn't checked (wireless debugging, Shizuku, root).")) {
            val w = Policy.shellWay()
            Hint(if (w != null) t("지금 바로 쓸 수 있는 길: ", "Ready now: ") + Ways.name(w) else t("아직 준비된 길이 없습니다. 설정에서 무선 디버깅을 한 번 맞춰 두세요.", "No way is ready yet. Set up wireless debugging once in Settings."))
            NowToggle(t("막히면 검사받지 않는 길로 알아서", "Always take the unchecked way when blocked"), t("일반 설치가 개발자 확인으로 막히면 묻지 않고 넘어갑니다.", "When a normal install is blocked by verification, switch over without asking."), Prefs.alwaysUnchecked) { Prefs.saveAlwaysUnchecked(it) }
            if (w == null) NowBtn(t("무선 디버깅 맞추기", "Set up wireless debugging")) { Nav.tab = "settings" }
            Body(t("고급 절차(advanced flow)", "The advanced flow"), true); Hint(t("한 번만 설정해 두면 확인받지 않은 앱도 설치됩니다. 하루 기다림이 있습니다.", "A one-time setup that lets unverified apps install, with a one-day wait."))
            NowBtn(t("설치 권한 설정 열기", "Open the install-sources setting"), icon = Icons.Outlined.Settings) { Policy.openAdvancedFlow(ctx) }
            Body(t("컴퓨터로 설치하기", "Install from a PC"), true); Hint(t("Wi-Fi 가 없거나 Android 10 이하면, PC 에서 다음 명령으로 설치할 수 있습니다:", "No Wi-Fi, or Android 10 or older? Install from a PC with:"))
            CopyLine(Policy.pcCommand())
        }
        AutoBlockerCard()
        RiskySection()
        NowSection(t("왜 이 앱을 만들었나 — 이용자의 말", "Why this app exists — the user's words"), null) {
            ProtestBody(); Buttons { NowBtn(t("규제 기관에 의견 내기 (keepandroidopen.org)", "Tell a regulator (keepandroidopen.org)")) { open(ctx, KEEP_ANDROID_OPEN) } } }
        FreeDroidWarnPromo()
        NowSection(t("안내", "Notice"), null) { Hint(t("검사받지 않는 길은 말 그대로 검사를 건너뜁니다. 믿을 수 있는 파일만 설치하세요. 설치 전 미리 보기(서명·권한)는 늘 먼저 보여 줍니다.", "The unchecked ways skip a check, so only install files you trust. The preview (signer, permissions) is always shown first.")) }
    }
}

@Composable private fun ProtestBody() {
    Body(t("내 손안의 기기에서 무엇을 실행할지는 내가 정합니다. 신원을 Google 에 넘기지 않으면 앱이 설치조차 되지 않게 하는 방향은, 기기를 가진 사람의 권리를 좁힙니다.",
           "I decide what runs on my own device. Making apps refuse to install unless the developer hands identity to Google narrows the rights of the person who owns the phone."))
    Body(t("무료·취미 앱, F-Droid, 그리고 정치·보안상 이유로 신원을 밝힐 수 없거나 밝히지 않으려는 개발자가 특히 어려워집니다.",
           "Free and hobby apps, F-Droid, and developers who cannot or will not reveal their identity for political or safety reasons are hit hardest."))
    Body(t("할 수 있는 일: Keep Android Open 같은 곳에 뜻을 보태고, Google 의 의견 창구에 글을 남기고, 한국·EU 의 소비자·경쟁 당국에 알리는 방법이 있습니다. 공식 창구만 쓰세요. 이 앱은 아무것도 혼자 보내지 않습니다.",
           "What you can do: add your voice at places like Keep Android Open, leave feedback with Google, and tell consumer/competition authorities in Korea and the EU. Use official channels only. This app sends nothing on its own."))
    Hint(t("※ 이 글은 이 앱 이용자의 의견입니다. FreeDroidWarn 의 글쓴이나 다른 누구의 입장이 아닙니다.", "This is the opinion of this app's user, not of FreeDroidWarn's author or anyone else."))
}

// ── 삼성 '보안 위험 자동 차단'(Auto Blocker) 안내: 설명만, 아무것도 바꾸지 않음 ──
@Composable private fun AutoBlockerCard() {
    val ctx = LocalContext.current; val samsung = android.os.Build.MANUFACTURER.equals("samsung", true)
    NowSection(t("삼성 '보안 위험 자동 차단'", "Samsung Auto Blocker"), t("삼성 폰에만 있는 기능입니다. 이 앱은 이 설정을 바꾸지 않습니다.", "A Samsung-only feature. This app does not change it.")) {
        Body(t("삼성 One UI 의 '보안 위험 자동 차단(Auto Blocker)'이 켜져 있으면, 스토어 밖에서 받은 앱 설치와 USB·무선 디버깅이 막힐 수 있습니다. 설치가 자꾸 막히면 설정 › 보안 및 개인 정보 보호 › 보안 위험 자동 차단에서 직접 확인해 보세요.",
               "If Samsung One UI's Auto Blocker is on, it can block installs from outside a store and USB/wireless debugging. If installs keep failing, check Settings › Security and privacy › Auto Blocker yourself."))
        Hint(t("끄면 보호가 줄어듭니다. 켜고 끄는 것은 본인이 직접 정하세요. 이 앱은 열어 주기만 합니다.", "Turning it off reduces protection; that choice is yours. This app only opens the screen."))
        if (samsung) NowBtn(t("보안 설정 열기", "Open security settings"), icon = Icons.Outlined.OpenInNew) {
            runCatching { ctx.startActivity(Intent("com.samsung.android.sm.ACTION_AUTO_BLOCKER").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { toast(t("이 폰에는 그 화면이 없습니다.", "No such screen on this phone.")) } }
        }
    }
}

@Composable private fun FreeDroidWarnPromo() {
    val ctx = LocalContext.current
    NowSection("FreeDroidWarn", t("woheller69 님이 만든 작은 오픈소스 라이브러리(Apache-2.0)로, 앱이 이용자에게 개발자 확인 제도를 알려 줄 수 있게 해 줍니다. 이 앱의 안내문은 여기서 가져왔습니다.", "A small open-source library by woheller69 (Apache-2.0) that lets an app tell its users about developer verification. This app's notice is based on it.")) {
        Body(t("앱 개발자라면: 여러분의 앱에도 넣어 주세요. 그 밖의 분은: 별(star)을 눌러 널리 알려 주세요.", "App developers: add it to your app. Everyone else: star it and share."))
        NowBtn("github.com/woheller69/FreeDroidWarn ★", kind = Kind.FILL, icon = Icons.Outlined.OpenInNew) { open(ctx, FREEDROIDWARN) }
    }
}

// ── 위험한 설정 ──
@Composable private fun RiskySection() {
    val ctx = LocalContext.current; Ways.tick
    NowSection(t("위험한 설정", "Risky settings"), t("권하지 않습니다. 설치는 위의 '검사받지 않는 길'로 하는 것이 낫습니다. 꼭 필요할 때만, 직접 켜세요.", "Not recommended. Prefer the unchecked ways above. Only if you really need to, and only you can turn these on.")) {
        var gate by remember { mutableStateOf<String?>(null) }; var cannot by remember { mutableStateOf<String?>(null) }
        if (Policy.anythingOff) { Body(t("지금 꺼 둔 것이 있습니다.", "Something is off right now."), true); TimerRow() }
        Body(t("Play 프로텍트 설치 검사", "Play Protect install scan"), true)
        Hint(t("새 앱을 Google 에 보내 검사하는 것에 대한 동의입니다. 끄면 그 검사를 건너뜁니다. 폰 제조사에 따라 효과가 다를 수 있고, Play 스토어 자체 검사는 Play 프로텍트 화면에서 꺼야 합니다.", "Your consent to scanning new apps with Google. Off = that scan is skipped. The effect varies by phone, and the Play Store's own scan is turned off in the Play Protect screen."))
        NowToggle(t("설치 검사 동의", "Install-scan consent"), null, !Policy.ppOff, enabled = !Policy.busy) { on -> if (on) Policy.setPlayProtect(true) { told(it, true) } else gate = "pp" }
        NowBtn(t("Play 프로텍트 화면 열기", "Open the Play Protect screen")) { runCatching { ctx.startActivity(Intent("com.google.android.gms.security.settings.VerifyAppsSettingsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { toast(t("이 폰에는 그 화면이 없습니다.", "No such screen on this phone.")) } }
        HorizontalDivider(color = LocalLook.current.line)
        Body(t("시스템 개발자 검증 서비스", "System developer verifier"), true)
        val vp = Policy.verifierPkg()
        Hint(if (vp == null) t("이 폰에서는 검증 서비스를 찾지 못했습니다. 끌 것이 없습니다.", "No verifier service found on this phone; nothing to turn off.")
             else t("이 서비스를 꺼 두면 개발자 확인 검사를 하지 않습니다. 지우지 않고 끄기만 합니다. 끌 때도 다시 켤 때도 무선 디버깅, Shizuku, 루트 가운데 하나가 있어야 합니다.", "Turning this off stops the verification check. It is only switched off, never removed. Both off and back on need wireless debugging, Shizuku or root."))
        if (vp != null) NowToggle(t("검증 서비스", "Verifier service"), if (Policy.busy) t("폰에서 확인하는 중", "Checking on the phone") else if (Policy.verifierOff) t("지금 꺼져 있습니다", "Off right now") else null, !Policy.verifierOff, enabled = !Policy.busy) { on ->
            if (on) Policy.setVerifier(true) { told(it, true) } else Policy.prove { why -> if (why == null) gate = "ver" else cannot = why } }
        cannot?.let { why -> Ask(t("지금은 끌 수 없습니다", "Can't turn it off now"), { cannot = null }, { NowBtn(t("설정으로 가기", "Go to Settings"), kind = Kind.QUIET) { cannot = null; Nav.tab = "settings" }; NowBtn(t("닫기", "Close"), kind = Kind.FILL) { cannot = null } }) {
            Body(t("끄기 전에 다시 켤 수 있는지 시험해 보았는데 되지 않았습니다. 그래서 아무것도 바꾸지 않았습니다.", "Before switching it off, the app tests that it can switch it back on. That test failed, so nothing was changed.")); Hint(why) } }
        Hint(t("※ 설치 미리 보기(서명·권한)는 이 설정과 상관없이 늘 먼저 보여 줍니다. 은행·회사 앱은 이런 설정을 바꾸면 안 될 수 있고, 시스템 업데이트가 되돌릴 수 있습니다. 바꾸기 전에 중요한 앱을 백업해 두세요. 모두 본인 책임입니다.", "The install preview (signer, permissions) is always shown regardless. Banking or company apps may refuse to run, and a system update can switch these back. Back up important apps first. You do this at your own risk."))
        gate?.let { g -> RiskyGate(if (g == "pp") t("Play 프로텍트 설치 검사", "Play Protect install scan") else t("시스템 개발자 검증 서비스", "System developer verifier"), g == "ver", { gate = null }) {
            gate = null; if (g == "pp") Policy.setPlayProtect(false) { told(it, false) } else Policy.setVerifier(false) { told(it, false) } } }
    }
}

/** 폰에서 다시 읽은 결과대로만 말함 */
private fun told(why: String?, on: Boolean) = toast(if (why != null) t("바꾸지 못했습니다: ", "Not changed: ") + why else if (on) t("도로 켰습니다. 폰에서 켜진 것을 확인했습니다.", "Back on, checked on the phone.") else t("껐습니다. 폰에서 꺼진 것을 확인했습니다.", "Off, checked on the phone."))

@Composable private fun TimerRow() {
    val ctx = LocalContext.current; val u = Policy.until; val late = u > 0 && u < System.currentTimeMillis()
    Hint(t("저절로 되돌리기", "Turn back on by itself"))
    NowChips(listOf("0" to t("안 함", "off"), "10" to t("10분 뒤", "in 10 min"), "60" to t("1시간 뒤", "in 1 h")), if (u == 0L) "0" else "?", {
        Policy.setTimer(it.toInt()); if (it != "0" && android.os.Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) runCatching { (ctx as android.app.Activity).requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 8) } })
    if (late) Hint(t("되돌릴 시각이 지났지만 아직 되돌리지 못했습니다. 앱이 다시 해 봅니다.", "The time has passed but it isn't back on yet. The app keeps trying."))
    else if (u > 0) Hint(t("${dateText(u)} 무렵에 되돌립니다. 앱을 닫거나 폰을 다시 켜도 됩니다. 그때 무선 디버깅에 연결할 수 없으면 알림으로 알려 드립니다. 폰 설정에서 이 앱을 '강제 종료'하면 앱을 다시 열 때까지 되돌리지 못합니다.", "Goes back on around ${dateText(u)}, also after closing the app or restarting the phone. If wireless debugging can't be reached then, you get a notification. After a 'Force stop' in the phone's settings nothing happens until you open the app again."))
}

@Composable private fun RestoreBar() {
    var cmd by remember { mutableStateOf(false) }
    NowBox { Body(offText(), true); Hint(t("한 번 눌러 모두 되돌립니다. 앱에서 안 되면 PC 명령으로 할 수 있습니다.", "Tap once to put it all back. If the app can't, the PC command does it."))
        Policy.problem?.let { Hint(t("되돌리지 못했습니다: ", "Couldn't put it back: ") + it) }
        Buttons { NowBtn(if (Policy.busy) t("되돌리는 중", "Working") else t("모두 되돌리기", "Put it all back"), kind = Kind.FILL, enabled = !Policy.busy) { Policy.restoreAll { if (it != null) cmd = true; told(it, true) } }; NowBtn(t("PC 명령 보기", "Show the PC command")) { cmd = !cmd } }
        if (cmd) CopyLine(Policy.restoreCommand()) }
}
/** 정말 꺼져 있는 것만 적음 */
private fun offText() = if (Policy.ppOff && Policy.verifierOff) t("Play 프로텍트 검사와 개발자 검증 서비스가 꺼져 있습니다", "Play Protect's scan and the developer verifier are off") else if (Policy.verifierOff) t("개발자 검증 서비스가 꺼져 있습니다", "The developer verifier is off") else t("Play 프로텍트 설치 검사가 꺼져 있습니다", "Play Protect's install scan is off")

/** 세 번 경고 + 문장 입력. 취소가 늘 기본값, 단추는 몇 초 뒤에 활성화 */
@Composable
private fun RiskyGate(name: String, verifier: Boolean, onCancel: () -> Unit, onDone: () -> Unit) {
    var step by remember { mutableStateOf(0) }
    val lost = if (verifier) t("개발자 확인 검사가 완전히 꺼집니다. 확인받지 않은 앱이 걸러지지 않습니다.", "The developer-verification check is fully off. Unverified apps are no longer screened.")
               else t("새 앱을 Google 로 보내 검사하는 보호가 꺼집니다. 악성 앱이 걸러지지 않을 수 있습니다.", "The protection that scans new apps with Google is off. Malware may not be caught.")
    val wrong = if (verifier) t("은행·회사 앱이 이 상태를 감지해 안 될 수 있고, 시스템 업데이트가 검증 서비스를 다시 켤 수 있습니다.", "Banking/company apps may detect this and refuse, and a system update can re-enable the verifier.")
                else t("일부 앱이 보호가 꺼진 것을 감지할 수 있습니다. 시스템 업데이트가 되돌릴 수 있습니다.", "Some apps may notice the protection is off, and a system update can switch it back.")
    val undo = if (verifier && Policy.needsWifi) t("되돌릴 때도 무선 디버깅이 있어야 합니다. Wi-Fi 가 없거나 짝짓기가 지워졌으면 먼저 다시 맞추어야 합니다. 그럴 때는 PC 에서 아래 명령으로 켤 수 있으니 적어 두세요. 모두 본인 책임입니다.", "Putting it back also needs wireless debugging. Without Wi-Fi, or if the pairing is gone, you must set that up again first. In that case the command below turns it on from a PC, so write it down. You do this at your own risk.")
               else t("'모두 되돌리기'로 되돌릴 수 있습니다. 앱에서 안 되면 PC 에서 아래 명령으로 켤 수 있으니 적어 두세요. 모두 본인 책임입니다.", "'Put it all back' undoes this. If the app can't, the command below does it from a PC, so write it down. You do this at your own risk.")
    val command = if (verifier) Policy.verifierCommand() else "adb shell settings put global package_verifier_user_consent 1"
    val phrase = t("위험을 감수하고 끕니다", "I turn this off at my own risk")
    var typed by remember { mutableStateOf("") }
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(step) { armed = false; kotlinx.coroutines.delay(if (step < 3) 4000 else 0); armed = true }
    val msg = listOf(lost, wrong, undo)
    Ask(name + " — " + t("끄기 ${minOf(step + 1, 3)}/3", "turn off ${minOf(step + 1, 3)}/3"), onCancel, {
        NowBtn(t("취소", "Cancel"), kind = Kind.FILL, onClick = onCancel)
        if (step < 3) NowBtn(t("이해했습니다", "I understand"), kind = Kind.DANGER, enabled = armed) { step++ }
        else NowBtn(t("끄기", "Turn off"), kind = Kind.DANGER, enabled = typed.trim() == phrase) { onDone() }
    }) {
        if (step < 3) { Body(msg[step]); if (step == 2) CopyLine(command) }
        else { Body(t("아래 문장을 그대로 입력하세요 (붙여넣기 금지):", "Type this sentence exactly (no paste):")); Body("\u201C$phrase\u201D", true)
            NowField(typed, { typed = it }, Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password)) }
    }
}

@Composable
private fun CopyLine(text: String) {
    val ctx = LocalContext.current; val l = LocalLook.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Text(text, Modifier.weight(1f), color = l.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        NowBtn(t("복사", "Copy"), kind = Kind.QUIET, icon = Icons.Outlined.ContentCopy) { ctx.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("cmd", text)); toast(t("복사했습니다", "Copied")) }
    }
}

/** 메인 화면 맨 위: 무언가 꺼져 있으면 띠 */
@Composable
fun PolicyBanner() {
    Ways.tick; if (!Policy.anythingOff) return; val l = LocalLook.current
    NowBox(onClick = { Nav.tab = "policy" }) { Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Outlined.GppMaybe, null, tint = l.warn)
        Column(Modifier.weight(1f)) { Body(offText(), true); Hint(t("눌러서 되돌리기", "Tap to restore")) } } }
}

@Composable
fun GuideScreen() {
    val ctx = LocalContext.current
    NowPage(t("처음 쓰는 분을 위한 안내", "First-time guide"), onBack = { Nav.tab = "install" }) {
        NowSection(t("꼭 읽어 주세요", "Please read first"), null) {
            Body(t("• 믿을 수 있는 곳에서 받은 파일만 설치하세요. 설치 전 미리 보기에서 서명·권한을 꼭 확인하세요.", "• Only install files from places you trust. Check the signer and permissions in the preview first."))
            Body(t("• 무선 디버깅·Shizuku·루트, 고급 절차는 Google 의 개발자 확인 검사를 건너뜁니다.", "• Wireless debugging, Shizuku, root and the advanced flow skip Google's developer-verification check."))
            Body(t("• '위험한 설정'으로 Play 프로텍트나 검증을 끄면 보호가 사라집니다. 은행·회사 앱이 안 될 수 있고, 시스템 업데이트가 되돌릴 수 있습니다. 바꾸기 전에 백업하세요.", "• Turning off Play Protect or the verifier in 'Risky settings' removes protection. Banking/company apps may stop working and a system update can switch it back. Back up first."))
            Body(t("• 바꿔서 설치한 앱은 서명이 달라져 원래 앱 위에 덮어쓸 수 없고 이어서 업데이트할 수 없으며, 일부 앱의 약관에 어긋날 수 있습니다.", "• A changed app has a different signature: it can't overwrite the original or be updated later, and may break some apps' terms."))
            Body(t("• 다른 사람의 폰에는 그 사람의 동의 없이 쓰지 마세요. 보증은 없습니다(MIT). 이 앱은 Google 이 만들거나 보증한 것이 아닙니다.", "• Never use it on someone else's phone without their consent. No warranty (MIT). Not made or endorsed by Google."))
        }
        NowSection(t("세 가지 설치 길", "Three ways to install"), null) {
            Body(t("1) 일반 설치 — 디버깅 없이 Android 의 설치 창으로. 앱마다 한 번 허용합니다.", "1) Normal — Android's own install window, no debugging. Allow once per app."))
            Body(t("2) 이 폰의 무선 디버깅 — 컴퓨터 없이 됩니다. 설정에서 한 번 짝지으세요(Android 11+, Wi-Fi 필요). 삼성은 설정 › 개발자 옵션 › 무선 디버깅, 픽셀도 같습니다.", "2) This phone's wireless debugging — no computer. Pair once in Settings (Android 11+, needs Wi-Fi). On Samsung and Pixel: Settings › Developer options › Wireless debugging."))
            Body(t("3) Shizuku 또는 루트 — 있으면 설정에서 허용하세요.", "3) Shizuku or root — if you have them, allow in Settings."))
            NowBtn(t("설치 길 설정 열기", "Open install settings")) { Nav.tab = "settings" }
        }
        NowSection(t("막히면", "If it's blocked"), null) {
            Body(t("Google 의 개발자 확인으로 막히면, 위의 2·3 번 길이나 '고급 절차'로 설치하세요. Wi-Fi 가 없으면 PC 에서 adb install 로 됩니다. 자세한 것은 '개발자 확인' 페이지에 있습니다.", "If developer verification blocks it, use way 2/3 above or the advanced flow. No Wi-Fi? Install from a PC with adb install. See the 'Developer verification' page."))
            NowBtn(t("개발자 확인 페이지", "Developer verification page"), icon = Icons.Outlined.Policy) { Nav.tab = "policy" }
        }
        NowSection(t("되돌리기 · 내보내기", "Go back · export"), null) {
            Body(t("업데이트 전에 지금 버전을 보관함에 넣어 두면 나중에 되돌릴 수 있습니다. 보관함에서 내보내 다른 기기로 옮기거나, 규칙이 바뀌기 전에 미리 받아 두세요.", "Keep the current version in the Vault before updating so you can go back. Export from the Vault to move to another device, or save copies before the rules change."))
        }
        FreeDroidWarnPromo()
        NowSection(t("전체 안내", "Full guide"), null) { Buttons { NowBtn("GitHub", icon = Icons.Outlined.OpenInNew) { open(ctx, "https://github.com/kgy9948/JustInstallrn/blob/main/GUIDE.md") }; NowBtn(t("웹 안내", "Web guide"), icon = Icons.Outlined.OpenInNew) { open(ctx, SITE) } } }
    }
}
