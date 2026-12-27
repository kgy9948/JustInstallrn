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
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.namulabs.justinstallrn.core.Typed
import com.namulabs.theme.*

private fun open(c: android.content.Context, url: String) = runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

@Composable
fun PolicyScreen() {
    val ctx = LocalContext.current; Ways.tick; Policy.anythingOff
    NowPage(t("Android 개발자 확인", "Android developer verification"), onBack = { Nav.tab = "install" }) {
        if (Policy.anythingOff) RestoreBar()
        NowSection(t("지금 이 폰", "This phone right now"), t("모두 폰에서 읽은 값입니다. 읽지 못한 것은 '알 수 없음'으로 적습니다.", "All read from the phone; shown as 'can't tell' when it can't be read.")) {
            Policy.facts().forEach { f -> Fact(if (isKo()) f.ko else f.en, f.value ?: t("알 수 없음", "can't tell")) }
        }
        NowSection(t("언제부터, 어디에서", "When and where"), t("developer.android.com/developer-verification 에서 $POLICY_CHECKED 에 확인했습니다.", "Checked on developer.android.com/developer-verification on $POLICY_CHECKED.")) {
            Body(t("2026년 9월 30일에 브라질, 인도네시아, 싱가포르, 태국에서 시작했습니다. 지금은 참여하는 앱 스토어에서 받는 앱에만 적용됩니다. Android 8 이상의 인증된 폰과 태블릿이 대상입니다.", "It began on 30 September 2026 in Brazil, Indonesia, Singapore and Thailand. For now it only covers apps from participating stores, on certified phones and tablets with Android 8 or newer."))
            Body(t("Google 은 2027년에 전 세계로 넓히겠다고 밝혔습니다. 그 뒤로는 직접 받은 앱도, 만든 사람이 등록되어 있지 않으면 고급 절차를 거치거나 ADB 로만 설치하고 업데이트할 수 있습니다.", "Google plans to go worldwide in 2027. From then on, apps you download yourself can only be installed or updated through the advanced flow or ADB if their developer isn't registered."))
            Body(t("ADB 로 설치하는 방법은 바뀌지 않습니다. 이 앱의 무선 디버깅도 ADB 를 씁니다.", "Installing with ADB doesn't change. This app's wireless debugging uses ADB too."))
            Body(t("학생과 취미 개발자는 신분증과 수수료 없이 계정을 만들 수 있지만, 기기 50대까지만 앱을 나눌 수 있습니다.", "Students and hobbyists can get an account without ID or fee, but may only share apps with up to 50 devices."))
            Buttons { NowBtn(t("Google 의 설명 보기", "Google's explanation"), icon = Icons.Outlined.OpenInNew) { open(ctx, "https://developer.android.com/developer-verification") } }
        }
        NowSection(t("막혔을 때 설치하는 법", "Installing when it's blocked"), t("Android 가 개발자 확인을 이유로 설치를 막으면, 설치 줄에 다른 방법으로 이어 가는 단추가 나옵니다.", "When Android refuses an install because of developer verification, the queue shows a button for each other way.")) {
            val ways = Ways.unchecked()
            Hint(if (ways.isNotEmpty()) t("지금 쓸 수 있는 방법: ", "Ready now: ") + ways.joinToString(", ") { Ways.name(it) } else t("아직 준비된 방법이 없습니다. 설정에서 무선 디버깅을 한 번 맞춰 두면 됩니다.", "Nothing is ready yet. Set up wireless debugging once in Settings."))
            if (ways.isEmpty()) NowBtn(t("무선 디버깅 준비하기", "Set up wireless debugging")) { Nav.tab = "settings" }
            HorizontalDivider(color = LocalLook.current.line)
            Body(t("Android 의 고급 절차", "Android's advanced flow"), true)
            Body(t("한 번 거쳐 두면 확인되지 않은 개발자의 앱도 설치할 수 있습니다. 개발자 옵션을 켜고, 누가 시켜서 하는 일이 아닌지 답하고, 폰을 다시 시작한 뒤 하루를 기다립니다. 그런 다음 지문이나 PIN 으로 확인하면 7일 동안 또는 계속 켜 둘 수 있습니다.", "Done once, it lets you install apps from unverified developers. Turn on Developer options, confirm nobody is talking you into it, restart the phone and wait a day. Then confirm with fingerprint or PIN and keep it on for 7 days or for good."))
            val flow = remember { Policy.advancedFlow() }
            Hint(if (flow != null) t("설정 › 시스템 › 개발자 옵션의 'Apps from unverified developers' 화면입니다. 한국어 이름은 폰마다 조금 다를 수 있습니다.", "It's 'Apps from unverified developers' in Settings › System › Developer options.") else t("이 폰에서는 바로 열 수 있는 화면을 찾지 못했습니다. 나온 폰이라면 설정의 개발자 옵션 안에 'Apps from unverified developers' 라는 항목이 있습니다.", "No screen for it was found on this phone. Where it exists, look for 'Apps from unverified developers' inside Developer options."))
            Buttons { if (flow != null && Policy.devOptions) NowBtn(t("고급 절차 화면 열기", "Open the advanced flow"), icon = Icons.Outlined.Settings) { runCatching { ctx.startActivity(flow) }.onFailure { toast(t("열지 못했습니다. 개발자 옵션에서 찾아 주세요.", "Couldn't open it. Look in Developer options.")) } }
                else NowBtn(if (Policy.devOptions) t("개발자 옵션 열기", "Open Developer options") else t("휴대폰 정보 열기", "Open About phone"), icon = Icons.Outlined.Settings) { runCatching { ctx.startActivity(Intent(if (Policy.devOptions) android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS else android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS)) } } }
            if (!Policy.devOptions) Hint(t("개발자 옵션이 꺼져 있습니다. 휴대폰 정보에서 빌드 번호를 일곱 번 누르면 켜집니다.", "Developer options are off. Tap the build number seven times in About phone to turn them on."))
            HorizontalDivider(color = LocalLook.current.line)
            Body(t("컴퓨터로 설치하기", "Install from a PC"), true); Hint(t("Wi-Fi 가 없거나 Android 10 이하라면 컴퓨터에서 이 명령으로 설치할 수 있습니다.", "Without Wi-Fi, or on Android 10 and older, use this command on a PC."))
            CopyLine(Policy.pcCommand())
        }
        AutoBlockerCard()
        RiskySection()
        NowSection(t("왜 반대하는가", "Why I object"), null) { ProtestBody(); Buttons { NowBtn(t("Keep Android Open 보기", "Keep Android Open"), icon = Icons.Outlined.OpenInNew) { open(ctx, KEEP_ANDROID_OPEN) } } }
        FreeDroidWarnPromo()
    }
}

@Composable private fun ProtestBody() { PROTEST.forEach { Body(it.t()) }; Hint(t("이 앱을 만든 NAMU.LABS 의 의견입니다. FreeDroidWarn 을 만든 분의 뜻과는 상관없습니다.", "This is the opinion of NAMU.LABS, who made this app. It doesn't speak for the author of FreeDroidWarn.")) }
/** 앱과 웹 페이지에 같은 글이 있음: 고칠 때 docs/index.html 도 함께 */
private val PROTEST = listOf(
    "내 폰에서 어떤 앱을 쓸지는 내가 정합니다. 내가 고른 앱을 내 기기에 설치하는데, 그 앱을 만든 사람이 Google 에 신원을 등록했는지부터 따지는 제도에 반대합니다." to "I decide which apps run on my phone. I object to a rule that checks, before I may install an app I chose on a device I own, whether its maker has registered an identity with Google.",
    "스토어 밖에서 앱을 나누는 사람까지 Google 에 이름과 신분증을 내야 합니다. 취미로 앱을 만드는 사람, 대가 없이 오픈소스 앱을 나누는 사람, 이름이 알려지면 위험해지는 사람이 먼저 밀려납니다. 신분증 없이 만드는 계정으로는 기기 50대까지만 나눌 수 있습니다." to "Even people who share apps outside any store must give Google their name and ID. Hobbyists, volunteers who give away open-source apps and people who would be in danger if named are pushed out first. The account without ID stops at 50 devices.",
    "확인되지 않은 앱을 설치하는 길이 남아 있다고는 하지만, 개발자 옵션을 켜고 폰을 다시 시작하고 하루를 기다려야 합니다. 내 기기에서 내가 고른 일이 하루를 기다려 허락받을 일은 아닙니다." to "There is still a way to install unverified apps, but it takes Developer options, a restart and a day of waiting. What I choose to do on my own device should not need a day's wait for permission.",
    "Google 은 사기와 악성 앱을 줄이려면 앱을 만든 사람에게 책임을 물을 수 있어야 한다고 설명합니다. 그 목적에는 공감합니다. 그러나 모두의 신원을 한 회사에 모으는 방법에는 동의하지 않습니다." to "Google says that cutting down scams and malware requires makers who can be held accountable. I share that goal. I do not agree with collecting everyone's identity at one company to reach it.",
    "같은 생각이시라면 Keep Android Open 에서 할 수 있는 일을 확인해 주세요. 이 앱은 아무것도 대신 보내지 않습니다." to "If you agree, see what you can do at Keep Android Open. This app never sends anything for you.")

// ── 삼성 '보안 위험 자동 차단'(Auto Blocker) 안내: 설명만, 아무것도 바꾸지 않음 ──
@Composable private fun AutoBlockerCard() {
    val ctx = LocalContext.current; val samsung = android.os.Build.MANUFACTURER.equals("samsung", true)
    NowSection(t("삼성 '보안 위험 자동 차단'", "Samsung Auto Blocker"), t("삼성 폰에만 있는 기능입니다. 이 앱은 이 설정을 바꾸지 않습니다.", "A Samsung-only feature. This app does not change it.")) {
        Body(t("이 기능이 켜져 있으면 스토어 밖에서 받은 앱을 설치하거나 디버깅을 쓰는 것이 막힐 수 있습니다. 설치가 자꾸 막히면 설정 › 보안 및 개인정보 보호 › 보안 위험 자동 차단을 확인해 보세요.",
               "If Samsung One UI's Auto Blocker is on, it can block installs from outside a store and USB/wireless debugging. If installs keep failing, check Settings › Security and privacy › Auto Blocker yourself."))
        Hint(t("끄면 보호가 줄어드니 직접 판단해 주세요. 이 앱은 설정 화면을 열어 드리기만 합니다.", "Turning it off reduces protection; that choice is yours. This app only opens the screen."))
        if (samsung) NowBtn(t("보안 설정 열기", "Open security settings"), icon = Icons.Outlined.OpenInNew) {
            runCatching { ctx.startActivity(Intent("com.samsung.android.sm.ACTION_AUTO_BLOCKER").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { toast(t("이 폰에는 그 화면이 없습니다.", "No such screen on this phone.")) } }
        }
    }
}

@Composable private fun FreeDroidWarnPromo() {
    val ctx = LocalContext.current
    NowSection("FreeDroidWarn", t("앱이 켜질 때 개발자 확인 제도를 알려 주는 오픈소스 라이브러리입니다. woheller69 님이 만들었고, 이 앱의 안내문도 여기서 가져왔습니다.", "A small open-source library by woheller69 (Apache-2.0) that lets an app tell its users about developer verification. This app's notice is based on it.")) {
        Body(t("앱을 만드신다면 여러분의 앱에도 넣어 주세요. 그렇지 않더라도 GitHub 에서 별을 눌러 널리 알려 주시면 큰 힘이 됩니다.", "App developers: add it to your app. Everyone else: star it and share."))
        NowBtn("github.com/woheller69/FreeDroidWarn ★", kind = Kind.FILL, icon = Icons.Outlined.OpenInNew) { open(ctx, FREEDROIDWARN) }
    }
}

// ── 위험한 설정 ──
@Composable private fun RiskySection() {
    val ctx = LocalContext.current; Ways.tick
    NowSection(t("위험한 설정", "Risky settings"), t("권하지 않습니다. 앱 하나를 설치하려는 것이라면 위에 적은 방법이 더 안전합니다.", "Not recommended. To install a single app, the ways above are safer.")) {
        var gate by remember { mutableStateOf<String?>(null) }; var cannot by remember { mutableStateOf<String?>(null) }
        if (Policy.anythingOff) { Body(t("지금 꺼 둔 것이 있습니다.", "Something is off right now."), true); TimerRow() }
        Body(t("Play 프로텍트 설치 검사", "Play Protect install scan"), true)
        Hint(t("처음 보는 앱을 Google 에 보내 검사하는 데 동의한다는 값입니다. 끄면 설치할 때 검사하자고 묻지 않습니다. 폰에 따라 다를 수 있고, 이미 깔린 앱을 살피는 검사는 Play 프로텍트 화면에서 따로 꺼야 합니다.", "Your consent to sending unknown apps to Google for a scan. When off, you aren't asked for that scan during installs. Phones may differ, and the scan of apps you already have is a separate switch on the Play Protect screen."))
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
        Hint(t("이 설정을 바꿔도 설치하기 전에 서명과 권한은 늘 보여 드립니다. 은행이나 회사 앱은 보호가 꺼진 폰에서 열리지 않을 수 있고, 시스템 업데이트가 이 설정을 되돌릴 수도 있습니다. 모두 본인 책임입니다.", "Whatever you change here, you still see the signer and permissions before an install. Banking and company apps may refuse to run without the protection, and a system update can switch it back on. You do this at your own risk."))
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
    val lost = if (verifier) t("설치하는 앱을 만든 사람이 누구인지 더는 확인하지 않습니다. 확인되지 않은 개발자의 앱도 경고 없이 설치됩니다.", "Your phone stops checking who made the apps you install. Apps from unverified developers go in without a warning.")
               else t("처음 보는 앱을 Google 이 검사해 주는 보호가 꺼집니다. 악성 앱을 설치해도 모르고 지나갈 수 있습니다.", "The protection that scans new apps with Google is off. Malware may not be caught.")
    val wrong = if (verifier) t("은행이나 회사 앱이 이 상태를 알아보고 열리지 않을 수 있습니다. 시스템 업데이트가 이 서비스를 다시 켤 수도 있습니다.", "Banking/company apps may detect this and refuse, and a system update can re-enable the verifier.")
                else t("보호가 꺼진 것을 알아보고 열리지 않는 앱이 있을 수 있습니다. 시스템 업데이트가 이 값을 되돌릴 수도 있습니다.", "Some apps may notice the protection is off, and a system update can switch it back.")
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
        else { Body(t("아래 문장을 직접 입력해 주세요. 붙여 넣기는 되지 않습니다.", "Type this sentence yourself. Pasting doesn't work.")); Body("\u201C$phrase\u201D", true)
            var pasted by remember { mutableStateOf(false) }
            // 붙여 넣기 메뉴를 띄우지 않고, 한꺼번에 들어온 글은 어디서 왔든 받지 않음
            CompositionLocalProvider(LocalTextToolbar provides NoMenu) { NowField(typed, { x -> if (Typed.ok(typed, x)) { typed = x; pasted = false } else pasted = true }, Modifier.fillMaxWidth(), singleLine = true, isError = pasted, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Text)) }
            if (pasted) Hint(t("붙여 넣은 글은 받지 않습니다. 한 글자씩 입력해 주세요.", "Pasted text isn't accepted. Please type it.")) }
    }
}

private object NoMenu : TextToolbar { override val status = TextToolbarStatus.Hidden; override fun hide() {}; override fun showMenu(rect: androidx.compose.ui.geometry.Rect, onCopyRequested: (() -> Unit)?, onPasteRequested: (() -> Unit)?, onCutRequested: (() -> Unit)?, onSelectAllRequested: (() -> Unit)?) {} }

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
        NowSection(t("먼저 읽어 주세요", "Please read first"), null) {
            Body(t("믿을 수 있는 곳에서 받은 파일만 설치하세요. 설치하기 전에 누가 서명했는지, 어떤 권한을 쓰는지 꼭 확인하세요.", "Only install files from places you trust. Before installing, check who signed the app and which permissions it uses."))
            Body(t("무선 디버깅, Shizuku, 루트로 설치하면 Google 의 개발자 확인을 거치지 않습니다. 편한 만큼 걸러 주는 것도 줄어듭니다.", "Installs with wireless debugging, Shizuku or root skip Google's developer verification. That's convenient, but less is filtered out for you."))
            Body(t("'위험한 설정'에서 Play 프로텍트나 검증 서비스를 끄면 폰의 보호가 줄어듭니다. 은행이나 회사 앱이 열리지 않을 수도 있습니다.", "Turning off Play Protect or the verifier under 'Risky settings' weakens the phone's protection. Banking and company apps may refuse to open."))
            Body(t("바꿔서 설치한 앱은 서명이 달라집니다. 원래 앱 위에 덮어쓸 수 없고, 원래 만든 곳의 업데이트도 받을 수 없습니다. 앱의 약관에 어긋나는지도 확인하세요.", "A changed app has a different signature. It can't replace the original or get its updates. Check whether the app's terms allow it."))
            Body(t("다른 사람의 폰에는 허락 없이 쓰지 마세요. 이 앱은 Google 과 관계가 없고, 보증 없이 제공됩니다.", "Never use it on someone else's phone without their permission. This app has nothing to do with Google and comes without warranty."))
        }
        NowSection(t("첫 앱 설치하기", "Install your first app"), null) {
            Body(t("1. '설치' 화면에서 앱 설치를 한 번 허용합니다.", "1. On the Install screen, allow installing apps once.")); Body(t("2. '파일 고르기'를 눌러 받아 둔 앱 파일을 엽니다.", "2. Tap 'Pick files' and open the app file you downloaded."))
            Body(t("3. 서명과 권한을 확인하고 '설치'를 누릅니다. Android 의 창이 뜨면 거기서도 답해 주세요.", "3. Check the signer and permissions, then tap 'Install'. Answer Android's own window when it appears."))
        }
        NowSection(t("설치하는 세 가지 방법", "Three ways to install"), null) {
            Body(t("일반 설치", "Normal install"), true); Body(t("준비할 것이 없습니다. Android 의 설치 창이 앱마다 물어봅니다.", "Nothing to set up. Android's install window asks for each app."))
            Body(t("무선 디버깅", "Wireless debugging"), true); Body(t("컴퓨터 없이 이 폰만으로 됩니다. 설정에서 코드로 한 번 짝지으면 그다음부터는 묻지 않고 설치합니다. Android 11 이상과 Wi-Fi 가 필요합니다.", "Works on the phone alone, without a computer. Pair once with a code in Settings and later installs don't ask. Needs Android 11 or newer and Wi-Fi."))
            Body(t("Shizuku 나 루트", "Shizuku or root"), true); Body(t("이미 쓰고 계시다면 설정에서 허용만 하면 됩니다.", "If you already use one, just allow it in Settings."))
            NowBtn(t("설정 열기", "Open Settings")) { Nav.tab = "settings" }
        }
        NowSection(t("설치가 막히면", "If an install is blocked"), null) {
            Body(t("개발자 확인 때문에 막히면 설치 줄에 다른 방법으로 이어 가는 단추가 나옵니다. 제도의 내용과 Android 의 고급 절차는 '개발자 확인' 화면에 적어 두었습니다.", "If developer verification blocks an app, the queue shows buttons for the other ways. The 'Developer verification' screen explains the rule and Android's advanced flow."))
            NowBtn(t("개발자 확인 화면 열기", "Open developer verification"), icon = Icons.Outlined.Policy) { Nav.tab = "policy" }
        }
        NowSection(t("옛 버전으로 되돌리기", "Going back to an old version"), null) {
            Body(t("앱을 업데이트할 때 옛 버전을 보관함에 넣어 둡니다. 새 버전이 마음에 들지 않으면 보관함에서 골라 되돌릴 수 있고, 파일로 내보내 다른 기기로 옮길 수도 있습니다.", "Updating an app puts its old version in the vault. If you don't like the new one, pick the old one there, or export it to a file for another device."))
        }
        FreeDroidWarnPromo()
        NowSection(t("전체 안내", "Full guide"), null) { Buttons { NowBtn("GitHub", icon = Icons.Outlined.OpenInNew) { open(ctx, "https://github.com/kgy9948/JustInstallrn/blob/main/GUIDE.md") }; NowBtn(t("웹 안내", "Web guide"), icon = Icons.Outlined.OpenInNew) { open(ctx, SITE) } } }
    }
}
