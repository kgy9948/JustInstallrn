// 설정 · 처음 설정 · 업데이트 창
package com.namulabs.justinstallrn

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.namulabs.adb.shell
import com.namulabs.justinstallrn.core.*
import com.namulabs.theme.*
import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.namulabs.justinstallrn.core.Release
import com.namulabs.justinstallrn.core.UpdateCore

@Composable
fun SettingsScreen() = NowPage(t("설정", "Settings"), t("설치하는 길과 화면을 정합니다.", "Choose how apps get installed and how this looks.")) {
    NowPanes(listOf(
        Pane(t("설치하는 길", "How it installs"), t("'알아서' 는 연결된 것 가운데 가장 많은 일을 할 수 있는 길을 씁니다.", "'Auto' uses the connected one that can do the most.")) { WaySettings() },
        Pane(t("화면", "Look")) { ThemeSettings(); val ctx = LocalContext.current; var boot by remember { mutableStateOf(NowBoot.wanted(ctx)) }; NowToggle(t("켤 때 상자 애니메이션 보기", "Box animation at start"), null, boot) { boot = it; NowBoot.setWanted(ctx, it) }
            Body(t("언어", "Language")); NowChips(listOf("auto" to t("폰을 따름", "Same as phone"), "ko" to "한국어", "en" to "English"), Prefs.lang) { Prefs.saveLang(it) } },
        Pane(t("보관함", "Vault"), t("업데이트할 때 넣어 둔 옛 버전을 앱마다 몇 개까지 남길지. 고정한 것과 세트에 든 것은 늘 남깁니다.", "How many old versions to keep per app. Pinned ones and those in sets always stay.")) { NowChips(listOf("1", "2", "3", "5", "10").map { it to it }, "${Prefs.keep}") { Prefs.saveKeep(it.toInt()) }; Hint(t("지금 ", "Now ") + sizeText(Vault.size)) },
        Pane(t("내 서명 열쇠", "Your signing key"), t("바꾼 앱에 서명할 때 씁니다. 잃어버리면 바꿔서 깐 앱을 이어서 업데이트할 수 없으니 한 번 내보내 두세요.", "Signs the apps you change. Without it you can't update those apps later, so export a copy once.")) { KeySettings() },
        Pane(t("새 버전", "Updates"), t("쓰고 있는 버전: ", "You have ") + BuildConfig.VERSION_NAME) { UpdateSettings() },
        Pane(t("실험실", "Labs"), t("아직 다듬는 중인 기능입니다. 기본으로 꺼져 있습니다.", "Still being polished. Off by default.")) { NowToggle(t("무선 디버깅을 스스로 다시 켜기", "Turn wireless debugging back on by itself"), t("폰을 껐다 켜면 꺼지는 무선 디버깅을, 허용한 Wi-Fi 에서 JustInstallrn 을 열 때 다시 켭니다. 먼저 연결되어 있어야 합니다", "Android switches it off at reboot. This turns it on again when you open JustInstallrn on an allowed Wi-Fi. Connect once first"), Prefs.keepOn && Adb.me.canEnable, Adb.connected || Adb.me.canEnable) { on -> bg { val r = runCatching { if (on) { if (!Adb.me.canEnable) Adb.me.allowRestart(); Prefs.saveOnce(false) }; Prefs.saveKeepOn(on) }; ui { Ways.tick++; r.exceptionOrNull()?.let { toast(it.say()) } } } } },
        Pane(t("Android 개발자 확인", "Android developer verification"), t("새 제도, 막혀도 설치하는 법, 위험한 설정, 반대 글.", "The policy, installing when blocked, risky settings, the protest.")) { Buttons { NowBtn(t("페이지 열기", "Open the page")) { Nav.tab = "policy" }; NowBtn(t("처음 쓰는 분을 위한 안내", "First-time guide")) { Nav.tab = "guide" } } },
        Pane(t("정보", "About")) { About() }))
}

@Composable
private fun WaySettings() {
    val ctx = LocalContext.current; Ways.tick; val opts = listOf("auto" to t("알아서", "Auto"), "normal" to t("일반", "Normal"), "adb" to t("무선 디버깅", "Wireless debugging"), "shizuku" to "Shizuku", "root" to t("루트", "Root")); val l = LocalLook.current
    NowChips(opts, Prefs.way) { Prefs.saveWay(it); Ways.tick++ }; Hint(t("지금: ", "Now: ") + Ways.name(Ways.now()) + ". " + wayText(Ways.now()))
    Body(t("일반 설치", "Normal install"), true); if (Ways.canAsk()) Hint(t("허용되어 있습니다.", "Allowed.")) else NowBtn(t("앱 설치 허용하러 가기", "Allow installing apps")) { Ways.askSource(ctx) }
    HorizontalDivider(color = l.line); Body(t("무선 디버깅", "Wireless debugging"), true); AdbSettings()
    HorizontalDivider(color = l.line); Body("Shizuku", true); val s = Ways.shizuku()
    Hint(when (s) { Ways.Shi.READY -> t("쓸 수 있습니다.", "Ready."); Ways.Shi.ASK -> t("켜져 있습니다. JustInstallrn 을 허용해 주세요.", "Running. Allow JustInstallrn."); Ways.Shi.STOPPED -> t("깔려 있지만 꺼져 있습니다.", "Installed but not running."); Ways.Shi.NONE -> t("이 폰에 없습니다. 없어도 됩니다.", "Not on this phone, and not required.") }); if (s == Ways.Shi.ASK || s == Ways.Shi.STOPPED) NowBtn(if (s == Ways.Shi.ASK) t("허용 요청", "Ask for access") else t("Shizuku 열기", "Open Shizuku")) { Ways.askShizuku(ctx) }
    if (Ways.hasRoot) { HorizontalDivider(color = l.line); Body(t("루트", "Root"), true); if (Ways.rootOk) Hint(t("쓸 수 있습니다.", "Ready.")) else NowBtn(t("루트 권한 요청", "Ask for root")) { Ways.askRoot() } }
}

@Composable
fun AdbSettings() { AdbLink(); if (Build.VERSION.SDK_INT >= 30 && (Adb.me.paired || Adb.me.canEnable)) OnceSettings() }

/** 설치할 때만 디버깅 켜기: 스위치 · 지금 상태 · 최근에 켜 둔 때 · 권한 돌려주기 */
@Composable
private fun OnceSettings() {
    Ways.tick; val on = Once.wanted; val can = Adb.me.canEnable || Adb.connected || Ways.shizuku() == Ways.Shi.READY || Ways.rootOk
    NowToggle(t("설치할 때만 디버깅 켜기", "Debugging only while installing"), if (can) t("설치를 시작할 때 무선 디버깅을 켜고, 끝나면 켜기 전 상태로 되돌립니다", "Switches wireless debugging on for an install and back to how it was afterwards") else t("먼저 무선 디버깅을 켜고 한 번 연결해 주세요", "First turn on wireless debugging and connect once"), on, !Once.busy && (on || can)) { if (it) Once.asking = true else bg { Prefs.saveOnce(false); ui { Ways.tick++ } } }
    if (on) { Hint(if (Once.stuck) t("무선 디버깅을 끄지 못했습니다. 개발자 옵션에서 직접 꺼 주세요.", "Couldn't switch it off. Please turn it off in Developer options.") else if (Once.on) t("지금 설치하느라 켜져 있습니다.", "On right now for an install.") else if (Adb.me.enabled == true) t("지금은 직접 켜 두신 상태라 설치가 끝나도 그대로 둡니다.", "You have it on yourself, so it stays on after installs.") else t("지금은 꺼져 있습니다.", "Off right now."))
        val h = Once.history(); if (h.isNotEmpty()) { Body(t("최근에 켜 둔 때", "Recently on")); h.forEach { Hint(it) } } }
    if (Adb.me.canEnable) { Hint(t("JustInstallrn 은 디버깅 스위치를 바꿀 권한을 갖고 있습니다. 돌려주면 이 기능도 꺼지고, 앱이 한 번 닫힐 수 있습니다.", "JustInstallrn holds the right to switch debugging. Giving it back turns this off, and the app may close once.")); NowBtn(t("권한 돌려주기", "Give the right back"), kind = Kind.QUIET, enabled = !Once.busy && !Jobs.running) { Once.giveBack() } }
    if (Once.busy) NowDots(); Once.error?.let { Text(it, color = LocalLook.current.danger) }
}

/** 짝지은 뒤 한 번 · 설정에서 켤 때: 무엇을 바꾸는지 알리고 허락받기 */
@Composable
fun OnceDialog() {
    if (!Once.asking) return; val no = { Prefs.askedOnce(); Once.asking = false }
    Ask(t("설치할 때만 디버깅을 켤까요?", "Debugging only while installing?"), no, { NowBtn(t("지금처럼 쓰기", "Keep it as it is"), kind = Kind.QUIET, onClick = no); NowBtn(t("설치할 때만 켜기", "Only while installing"), kind = Kind.FILL) { no(); Once.turnOn() } }) {
        Body(t("설치를 시작할 때 무선 디버깅을 켜고, 끝나거나 멈추면 켜기 전 상태로 되돌립니다. 지금 켜져 있는 무선 디버깅은 끕니다. 짝지은 것은 남아 코드를 다시 적지 않습니다.", "Wireless debugging comes on when an install starts and goes back to how it was when it ends or stops. It's switched off now. The pairing stays, so there's no new code to type."))
        Body(t("JustInstallrn 이 스스로에게 디버깅 스위치를 바꿀 권한(WRITE_SECURE_SETTINGS)을 줍니다. 다른 보안 설정도 바꿀 수 있는 큰 권한이지만, 개발자 옵션과 무선 디버깅 스위치에만 씁니다. 설정에서 언제든 돌려줄 수 있습니다.", "JustInstallrn gives itself the right to switch debugging (WRITE_SECURE_SETTINGS). That right could change other secure settings too; it's used only for the Developer options and Wireless debugging switches. Give it back any time in Settings."))
        Hint(t("Wi-Fi 가 있어야 합니다. 처음 쓰는 Wi-Fi 에서는 Android 가 허용할지 묻습니다. '항상 허용' 을 고르면 다시 묻지 않습니다.", "Needs Wi-Fi. On a new network Android asks whether to allow it; tick 'Always allow' and it won't ask again."))
    }
}

@Composable
private fun AdbLink() {
    val ctx = LocalContext.current; val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) Pairing.start(ctx) else toast(t("코드를 알림에서 적으므로 알림을 허용해야 합니다", "You type the code in a notification, so notifications must be allowed")) }
    if (Build.VERSION.SDK_INT < 30) { Hint(t("Android 11 부터 됩니다.", "Needs Android 11 or newer.")); return }
    if (Once.wanted && Adb.me.paired && !Pairing.on && !Adb.connected && Adb.me.enabled != true) { Hint(t("짝지어져 있습니다. 꺼 두었다가 설치할 때 켭니다.", "Paired. Off until the next install.")); Buttons { NowBtn(t("다시 짝짓기", "Pair again"), kind = Kind.QUIET) { if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else Pairing.start(ctx) } }; return }
    if (Adb.connected) { Hint(t("이 폰에 연결되어 있습니다.", "Connected to this phone.")); NowBtn(t("연결 끊기", "Disconnect"), kind = Kind.QUIET) { Adb.drop() }; return }
    if (Pairing.on) { Hint(t("코드를 기다리고 있습니다. 설정에서 '페어링 코드로 기기 페어링' 을 누르고, 창을 둔 채 위의 알림에 코드를 적어 주세요.", "Waiting for the code. In Settings tap 'Pair device with pairing code', leave it open and type the code into the notification.")); Buttons { NowBtn(t("무선 디버깅 화면 열기", "Open that screen")) { Pairing.open(ctx) }; NowBtn(t("그만두기", "Stop"), kind = Kind.QUIET) { Pairing.stop() } } }
    else { Hint(t("컴퓨터 없이 이 폰 혼자 됩니다. Wi-Fi 에 연결하고, 개발자 옵션(설정 › 휴대전화 정보 › 빌드 번호를 일곱 번 누름)에서 무선 디버깅을 켜 주세요.", "Works on this phone alone, no computer. Join a Wi-Fi network and turn on Wireless debugging in Developer options (Settings › About › tap Build number seven times)."))
        Buttons { NowBtn(if (Adb.me.paired) t("다시 짝짓기", "Pair again") else t("코드로 짝짓기", "Pair with a code"), kind = if (Adb.me.paired) Kind.LINE else Kind.FILL) { if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else Pairing.start(ctx) }; if (Adb.me.paired) NowBtn(t("연결", "Connect"), kind = Kind.FILL, enabled = !Adb.busy) { Adb.connect() } } }
    if (Adb.busy) NowDots(); Adb.error?.let { Text(it, color = LocalLook.current.danger) }
}

@Composable
private fun KeySettings() {
    var mode by remember { mutableStateOf("") }; var data by remember { mutableStateOf<ByteArray?>(null) }; var pw by remember { mutableStateOf("") }; val ctx = LocalContext.current; var id by remember { mutableStateOf("") }; LaunchedEffect(mode) { if (MyKey.exists) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { id = runCatching { MyKey.get().id }.getOrDefault("") } }
    val out = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-pkcs12")) { u -> val p = pw.toCharArray(); pw = ""; if (u != null) bg { val r = runCatching { val d = MyKey.get().export(p); ctx.contentResolver.openOutputStream(u, "wt")!!.use { it.write(d) } }; toast(if (r.isSuccess) t("열쇠를 내보냈습니다. 암호를 잊지 마세요", "Key exported. Don't forget the password") else r.exceptionOrNull()!!.say()) } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) bg { val d = runCatching { ctx.contentResolver.openInputStream(u)!!.use { i -> i.readNBytesSafe(1 shl 20) } }.getOrNull(); ui { data = d; if (d != null) mode = "in" } } }
    if (id.isNotEmpty()) Fact(t("지문", "SHA-256"), id) else Hint(t("처음 앱을 바꿀 때 만들어집니다.", "Made the first time you change an app.")); Buttons { NowBtn(t("내보내기", "Export")) { mode = "out" }; NowBtn(t("가져오기", "Import")) { pick.launch(arrayOf("*/*")) } }
    if (mode != "") Ask(if (mode == "out") t("열쇠 내보내기", "Export the key") else t("열쇠 가져오기", "Import a key"), { mode = ""; pw = "" }, { NowBtn(t("그만두기", "Cancel"), kind = Kind.QUIET) { mode = ""; pw = "" }; NowBtn(if (mode == "out") t("저장할 곳 고르기", "Choose where") else t("가져오기", "Import"), kind = Kind.FILL, enabled = if (mode == "out") pw.length >= 8 else pw.isNotEmpty()) { if (mode == "out") { mode = ""; out.launch("justinstallrn-key.p12") } else { val d = data; val p = pw.toCharArray(); pw = ""; mode = ""; bg { val r = runCatching { MyKey.put(SignKey.import(d!!, p)) }; Flow.keyChanged(); toast(if (r.isSuccess) t("이제 이 열쇠로 서명합니다", "This key signs from now on") else r.exceptionOrNull()!!.say()) } } } }) {
        Body(if (mode == "out") t("열쇠 파일을 잠글 암호를 정하세요 (8자 이상). 암호를 잊으면 열 수 없습니다.", "Set a password for the key file (8 characters or more). It can't be opened without it.") else t("지금 열쇠를 바꿉니다. 지금 열쇠로 서명해 깐 앱은 새 열쇠로 업데이트할 수 없으니, 필요하면 먼저 내보내세요.", "This replaces the current key. Apps signed with it can't be updated with the new one, so export it first if you need it."))
        NowField(pw, { pw = it }, Modifier.fillMaxWidth(), label = { Text(t("암호", "Password")) }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()) }
}
private fun java.io.InputStream.readNBytesSafe(max: Int): ByteArray { val o = java.io.ByteArrayOutputStream(); val b = ByteArray(8192); while (o.size() <= max) { val n = read(b); if (n < 0) return o.toByteArray(); o.write(b, 0, n) }; throw Say("열쇠 파일이 아닙니다", "Not a key file") }
fun com.namulabs.adb.AdbClient.shell2(cmd: String) = shell(cmd).ok

@Composable
private fun UpdateSettings() {
    if (!BuildConfig.SELF_UPDATE) { Body(t("이 빌드는 스스로 새 버전을 찾지 않습니다. 받은 곳에서 새 버전을 받으세요", "This build doesn't look for updates by itself. Get new versions where you got it")); return }
    NowToggle(t("하루에 한 번 새 버전 보기", "Look for updates once a day"), t("앱을 열 때만 봅니다", "Only when you open the app"), Updater.auto) { Updater.saveAuto(it) }; run { val cx = androidx.compose.ui.platform.LocalContext.current; val re = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(AfterUpdate.on(cx)) }; NowToggle(t("업데이트한 뒤 다시 켜기", "Reopen after updating"), t("바로 열리지 않으면 알림으로 알려 줍니다", "You get a notification if it can’t open by itself"), re.value) { re.value = it; AfterUpdate.setOn(cx, it) } }; NowToggle(t("시험 버전도 받기", "Include test versions"), t("먼저 나오지만 덜 다듬어진 버전입니다", "Earlier, but less polished"), Updater.betas) { Updater.saveBetas(it) }
    val s = Updater.state; NowBtn(if (s is Updater.State.Found || s is Updater.State.Getting || s is Updater.State.Ready) t("새 버전 보기", "See the update") else t("지금 찾아보기", "Look now")) { if (s is Updater.State.Found || s is Updater.State.Getting || s is Updater.State.Ready) Updater.open = true else Updater.check() }
}

@Composable
fun UpdateDialog() {
    if (!Updater.open) return; val s = Updater.state; val ctx = LocalContext.current; val close = { Updater.open = false }
    @Composable fun Notes(r: Release) { Body("${BuildConfig.VERSION_NAME} → ${r.version}" + if (r.size > 0) " · " + sizeText(r.size) else "", true); Hint(UpdateCore.notes(r.notes, isKo()).ifEmpty { t("바뀐 점은 사이트에 있습니다.", "What changed is on the website.") }) }
    Ask(when (s) { is Updater.State.Found, is Updater.State.Getting, is Updater.State.Ready, is Updater.State.Installing -> t("JustInstallrn 새 버전", "JustInstallrn update"); else -> t("업데이트 확인", "Update check") }, close, {
        if (s is Updater.State.Found) NowBtn(t("이번은 넘기기", "Skip this one"), kind = Kind.QUIET) { Updater.skip(s.r) }; NowBtn(t("나중에", "Later"), kind = Kind.QUIET, onClick = close)
        when (s) { is Updater.State.Found -> NowBtn(t("받기", "Get it"), kind = Kind.FILL) { AfterUpdate.ask(ctx); Updater.download(s.r) }; is Updater.State.Getting -> NowBtn(t("그만 받기", "Stop")) { Updater.cancel() }; is Updater.State.Ready -> NowBtn(if (Updater.needPermission) t("설치 허용하러 가기", "Allow installing") else t("지금 설치", "Install now"), kind = Kind.FILL, enabled = !Jobs.running) { if (Updater.needPermission) Updater.askPermission(ctx) else Updater.install(ctx) }; is Updater.State.Failed -> NowBtn(t("다시 해 보기", "Try again"), kind = Kind.FILL) { s.again?.let { Updater.download(it) } ?: Updater.check() }; else -> {} } }) {
        when (s) { Updater.State.Idle, Updater.State.Checking -> NowProgress(null); Updater.State.Latest -> Body(t("지금 쓰는 ${BuildConfig.VERSION_NAME} 이 가장 새것입니다.", "${BuildConfig.VERSION_NAME} is the newest.")); is Updater.State.Failed -> Body(s.text); is Updater.State.Found -> Notes(s.r); is Updater.State.Getting -> { NowProgress(if (s.total > 0) s.done.toFloat() / s.total else null); Hint(sizeText(s.done)) }; is Updater.State.Installing -> { Body(t("설치하는 중입니다. 끝나면 앱이 닫힙니다.", "Installing. The app closes when it's done.")); NowProgress(null) }
            is Updater.State.Ready -> { Body(if (Updater.needPermission) t("JustInstallrn 이 앱을 설치하도록 먼저 허용해 주세요. 받은 파일은 그대로 있습니다.", "First allow JustInstallrn to install apps. The download stays.") else if (Jobs.running) t("설치 줄이 끝난 뒤에 할 수 있습니다.", "Available once the queue is finished.") else t("파일과 서명을 확인했습니다. 보관함과 설정은 그대로 남습니다.", "File and signature check out. Your vault and settings stay.")); Notes(s.r) } } }
}

@Composable
private fun About() {
    val ctx = LocalContext.current; var report by remember { mutableStateOf(false) }; fun open(u: String) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) } }
    Body("JustInstallrn ${BuildConfig.VERSION_NAME}", true); Hint(t("앱을 원하는 대로 설치하고, 바꾸고, 버전을 되돌립니다. 파일과 기록은 이 폰 밖으로 나가지 않습니다.", "Install apps your way, change them, go back to old versions. Files and history never leave this phone.")); Hint("NAMU.LABS · MIT License")
    Buttons { NowBtn(t("문제 알리기", "Report a problem"), icon = Icons.Outlined.BugReport) { report = true }; NowBtn(t("이메일", "Email")) { open("mailto:$MAIL?subject=" + Uri.encode("[JustInstallrn ${BuildConfig.VERSION_NAME}]")) }; NowBtn("X") { open(X_URL) }; NowBtn(t("후원", "Support")) { open(DONATE) }; NowBtn(t("웹사이트", "Website")) { open(SITE) }; NowBtn(t("처음 설정 다시 보기", "Run setup again")) { Nav.setup = true } }
    Hint(t("쓰인 것: ", "Made with: ") + "ARSCLib · apksig · Shizuku API · AndroidX · FreeDroidWarn (Apache License 2.0)")
    val wc = LocalContext.current; NowBtn(FreeDroidWarn.againText()) { FreeDroidWarn.again(wc) { warnLook(wc) } }
    if (report) { var what by remember { mutableStateOf("") }
        Ask(t("문제 알리기", "Report a problem"), { report = false }, { NowBtn(t("그만두기", "Cancel"), kind = Kind.QUIET) { report = false }; NowBtn(t("메일 앱으로", "To the mail app"), kind = Kind.FILL) { report = false; Log.report(ctx, what) } }) { Body(t("최근 기록을 이름 · 주소를 가려 묶은 뒤 메일 쓰기 화면에 붙입니다. 보내는 것은 직접 하세요.", "Bundles the recent log with names and addresses hidden, attached to a mail draft. You press send.")); NowField(what, { what = it }, Modifier.fillMaxWidth().heightIn(min = 96.dp), placeholder = { Text(t("어떤 앱을 설치하다가 무엇이 잘못됐나요?", "Which app, and what went wrong?")) }); Hint(Log.device(ctx)) } }
}

/** 처음 설정: 단계마다 건너뛸 수 있음 */
@Composable
fun SetupScreen() {
    var step by remember { mutableIntStateOf(0) }; val ctx = LocalContext.current; val l = LocalLook.current; fun end() { Prefs.doneSetup(); Nav.setup = false }; Ways.tick
    BackHandler { if (step > 0) step-- else end() }
    Box(Modifier.fillMaxSize().background(l.window).systemBarsPadding()) { NowPage(listOf(t("반갑습니다", "Hello"), t("설치 허용", "Allow installing"), t("더 많은 일을 하려면", "Unlock everything"))[step], t("${step + 1} / 3", "${step + 1} of 3"), dock = { NowDock { if (step < 2) NowBtn(t("건너뛰기", "Skip"), kind = Kind.QUIET) { end() }; if (step > 0) NowBtn(t("이전", "Back")) { step-- }; NowBtn(if (step < 2) t("다음", "Next") else t("시작하기", "Start"), kind = Kind.FILL) { if (step < 2) step++ else end() } } }) {
        when (step) {
            0 -> { NowSection(t("앱을 원하는 대로 설치합니다", "Install apps your way")) { listOf(t("APK 와 나뉜 앱 묶음을 열어 권한 · 서명 · 버전을 미리 봅니다.", "Open APKs and bundles, and see permissions, signer and version first."), t("이름 · 아이콘 · 패키지 · 권한을 바꿔서 설치할 수 있습니다.", "Change the name, icon, package or permissions before installing."), t("업데이트할 때 옛 버전을 보관해 되돌릴 수 있습니다.", "Keeps old versions when updating, so you can go back.")).forEach { Body("• $it") } }
                NowSection(t("언어", "Language")) { NowChips(listOf("auto" to t("폰을 따름", "Same as phone"), "ko" to "한국어", "en" to "English"), Prefs.lang) { Prefs.saveLang(it) } } ; NowSection(t("화면", "Look")) { ThemeSettings() } }
            1 -> NowSection(t("디버깅 없이 설치하기", "Install without debugging"), t("이것만 켜도 대부분의 앱을 설치할 수 있습니다.", "This alone covers most apps.")) { if (Ways.canAsk()) Body(t("허용되어 있습니다.", "Allowed.")) else { Body(t("다음 화면에서 '이 출처 허용' 을 켜고 돌아오세요.", "On the next screen turn on 'Allow from this source' and come back.")); NowBtn(t("허용하러 가기", "Open the setting"), kind = Kind.FILL) { Ways.askSource(ctx) } } }
            else -> NowSection(t("무선 디버깅 (골라서)", "Wireless debugging (optional)"), t("묻지 않고 설치 · 옛 버전 덮어쓰기 · 모든 권한 미리 주기 같은 옵션이 열립니다. 나중에 설정에서 해도 됩니다.", "Unlocks installs without questions, going back and granting permissions. You can do it later in Settings.")) { AdbSettings() }
        } } }
}
