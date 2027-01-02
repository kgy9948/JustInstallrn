// 설치: 여는 곳 · 앱 한 벌 보기 · 옵션 · 진행
package com.namulabs.justinstallrn

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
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
import com.namulabs.justinstallrn.core.*
import com.namulabs.justinstallrn.core.Issue
import com.namulabs.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun InstallScreen() {
    val c = Flow.current
    BackHandler(c != null || Flow.opened.isNotEmpty() || Flow.found != null) { Flow.back() }
    when { c != null && Flow.editing -> ChangeScreen(c); c != null -> PackScreen(c); Flow.opened.size > 1 -> ManyScreen(); Flow.found != null -> FoundScreen(Flow.found!!); else -> HomeScreen() }
    Flow.busy?.let { b -> Ask(b, {}, { NowBtn(t("그만두기", "Stop")) { Flow.cancel() } }) { NowProgress(Flow.progress) } }
    Flow.error?.let { e -> Ask(t("열지 못했습니다", "Couldn't open it"), { Flow.error = null }, { NowBtn(t("알겠습니다", "OK"), kind = Kind.FILL) { Flow.error = null } }) { Body(e) } }
}

@Composable
private fun HomeScreen() {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { Flow.open(it) }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { it?.let(Flow::scan) }
    val way = Ways.now(); val ctx = LocalContext.current
    NowPage(t("설치", "Install"), if (Jobs.running) t("앱을 설치하고 있습니다.", "Installing apps.") else t("설치할 앱 파일을 고르세요.", "Pick an app file to install.")) {
        PolicyBanner()
        if (!Ways.mainUser) NowSection(t("여기에는 설치하지 않습니다", "Nothing is installed here"), NotMain.t()) { }
        else if (!Ways.canAsk() && !way.shell) NowSection(t("먼저 한 번만 허용해 주세요", "Allow this once"), t("Android 는 앱을 설치하는 앱마다 허락을 받게 합니다.", "Android asks you to allow each app that installs others.")) { NowBtn(t("허용하러 가기", "Open the setting"), kind = Kind.FILL) { Ways.askSource(ctx) } }
        NowSection(t("앱 파일 열기", "Open an app file"), t("APK, 여러 조각으로 나뉜 APK, .apks · .xapk · .apkm. 여러 개를 한꺼번에 골라도 됩니다.", "APK, split APKs, .apks, .xapk and .apkm. You can pick several at once.")) {
            Buttons { NowBtn(t("파일 고르기", "Pick files"), kind = Kind.FILL, icon = Icons.Outlined.FileOpen) { pick.launch(arrayOf("*/*")) }; NowBtn(t("폴더 훑기", "Scan a folder"), icon = Icons.Outlined.FolderOpen) { runCatching { folder.launch(null) } } }
        }
        NowSection(t("주소에서 받기", "From a link"), t("앱 파일로 바로 이어지는 https 주소를 넣으세요. 믿을 수 있는 곳에서만 받으세요.", "Paste an https address that leads straight to the file. Only use places you trust.")) {
            NowField(Flow.pendingLink, { Flow.pendingLink = it.trim() }, Modifier.fillMaxWidth(), placeholder = { Text("https://") }, singleLine = true); NowBtn(t("받아서 열기", "Download and open"), icon = Icons.Outlined.Download, enabled = Flow.pendingLink.isNotBlank()) { Flow.link(Flow.pendingLink) }
        }
        if (Jobs.list.isNotEmpty()) QueueSection()
        if (Once.stuck) NowSection(t("무선 디버깅이 아직 켜져 있습니다", "Wireless debugging is still on"), t("끄려고 했지만 폰이 받아들이지 않았습니다. 개발자 옵션에서 직접 꺼 주세요.", "JustInstallrn tried to switch it off, but the phone didn't accept it. Please turn it off in Developer options.")) { NowBtn(t("무선 디버깅 화면 열기", "Open that screen")) { Pairing.open(ctx) } }
        NowSection(t("설치하는 길", "How it installs"), t("지금: ", "Now: ") + Ways.name(way)) { Hint(wayText(way)); if (!way.shell) NowBtn(t("더 많은 옵션 켜기", "Unlock more options")) { Nav.tab = "settings" } }
        NowSection(t("Android 개발자 확인", "Android developer verification"), t("Google 의 새 제도와, 막혀도 설치하는 법.", "Google's new policy, and how to install when it blocks you.")) { Buttons { NowBtn(t("자세히 보기", "Open the page"), icon = Icons.Outlined.Policy) { Nav.tab = "policy" }; NowBtn(t("처음 쓰는 분을 위한 안내", "First-time guide"), icon = Icons.Outlined.Help) { Nav.tab = "guide" } } }
    }
}
fun wayText(w: Way) = when (w) { Way.NORMAL -> t("디버깅 없이 Android 의 설치 창으로 설치합니다. 앱마다 한 번 물어봅니다.", "Uses Android's own install window, no debugging needed. It asks once per app.") + if (Once.wanted && Adb.me.paired && Prefs.way in setOf("auto", "adb") && !Once.wifi()) t(" 지금은 Wi-Fi 가 없어 무선 디버깅을 켤 수 없습니다.", " Without Wi-Fi, wireless debugging can't be switched on right now.") else ""; Way.ADB -> t("이 폰의 무선 디버깅으로 묻지 않고 설치하고, 모든 옵션을 쓸 수 있습니다.", "Installs through this phone's wireless debugging: no questions, all options.") + if (Once.wanted) t(" 설치할 때만 켜고, 끝나면 되돌립니다.", " It comes on for the install only.") else ""; Way.SHIZUKU -> t("Shizuku 의 권한으로 묻지 않고 설치하고, 모든 옵션을 쓸 수 있습니다.", "Installs with Shizuku's rights: no questions, all options."); Way.ROOT -> t("루트 권한으로 묻지 않고 설치하고, 모든 옵션을 쓸 수 있습니다.", "Installs as root: no questions, all options.") }

@Composable
private fun QueueSection() = NowSection(t("설치 줄", "Queue"), t("${Jobs.list.count { it.state == Job.St.DONE }}개 끝남 · ${Jobs.list.count { it.live }}개 남음", "${Jobs.list.count { it.state == Job.St.DONE }} done · ${Jobs.list.count { it.live }} to go")) {
    val l = LocalLook.current; val ctx = LocalContext.current
    if (Once.on && Jobs.running) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon(Icons.Outlined.Wifi, null, Modifier.size(18.dp), tint = l.warn); Hint(t("설치하는 동안 무선 디버깅이 켜져 있습니다. 끝나면 끕니다.", "Wireless debugging is on while installing. It goes off when done.")) }
    Jobs.list.forEach { j ->
        RowItem({ when (j.state) { Job.St.DONE -> Icon(Icons.Outlined.CheckCircle, t("끝남", "Done"), tint = l.good); Job.St.FAIL -> Icon(Icons.Outlined.ErrorOutline, t("실패", "Failed"), tint = l.danger); Job.St.WORK -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp); else -> Icon(Icons.Outlined.Schedule, t("기다림", "Waiting"), tint = l.sub) } }, "${j.label} ${j.version}",
            when (j.state) { Job.St.WAIT -> t("차례를 기다리는 중", "Waiting its turn"); Job.St.WORK -> if (Asking.waiting) t("Android 창의 답을 기다리는 중. Play 프로텍트가 검사를 물으면 그 창에도 답해 주세요", "Waiting for your answer. If Play Protect asks about a scan, answer that window too") else j.step; Job.St.DONE -> j.text.ifEmpty { t("설치했습니다", "Installed") }; Job.St.FAIL -> j.text }, null, if (j.state == Job.St.FAIL) 20 else 3) { if (j.state == Job.St.DONE) ctx.packageManager.getLaunchIntentForPackage(j.pkg)?.let { i -> NowBtn(t("열기", "Open"), kind = Kind.QUIET) { ctx.startActivity(i) } } }
        if (j.refused) RefusedRow(j)
        if (j.state == Job.St.WORK && j.progress != null) NowProgress(j.progress)
        if (j.state == Job.St.WORK && Asking.waiting) Buttons { NowBtn(t("확인 창 다시 열기", "Show the question again")) { Asking.again() }; NowBtn(t("이 설치 그만두기", "Give up on this one"), kind = Kind.QUIET) { SessionWay.giveUp() } }
        else if (j.state == Job.St.WORK && j.canStop) NowBtn(t("그만두기", "Stop"), kind = Kind.QUIET) { Jobs.stop(j) }
    }
    Buttons { if (Jobs.list.any { it.state == Job.St.WAIT }) NowBtn(t("기다리는 것 빼기", "Drop waiting ones")) { Jobs.cancelWaiting() }; if (Jobs.list.any { !it.live }) NowBtn(t("끝난 것 치우기", "Clear finished"), kind = Kind.QUIET) { Jobs.clear() } }
}

/** 개발자 확인에 막힌 앱: 지금 쓸 수 있는 길마다 단추 하나, 없으면 준비하는 법 */
@Composable
private fun RefusedRow(j: Job) {
    var how by remember { mutableStateOf(false) }; Ways.tick; val ways = Ways.unchecked()
    Hint(if (ways.isEmpty()) t("검사받지 않는 방법으로 설치할 수 있지만, 아직 준비된 것이 없습니다.", "It can be installed in a way that isn't checked, but none is set up yet.") else t("아래 방법은 개발자 확인을 거치지 않습니다. 서명과 권한을 보고 믿을 수 있을 때만 누르세요.", "These ways skip developer verification. Only continue if you checked the signer and permissions and trust the app."))
    Buttons { ways.forEach { w -> NowBtn(when (w) { Way.ADB -> t("무선 디버깅으로 설치", "Install with wireless debugging"); Way.SHIZUKU -> t("Shizuku 로 설치", "Install with Shizuku"); else -> t("루트로 설치", "Install as root") }) { Jobs.again(j, w) } }; if (ways.isEmpty()) NowBtn(t("준비하는 법", "How to set it up")) { how = true } }
    if (how) Ask(t("무선 디버깅 준비하기", "Set up wireless debugging"), { how = false }, { NowBtn(t("닫기", "Close"), kind = Kind.QUIET) { how = false }; NowBtn(t("설정으로 가기", "Go to Settings"), kind = Kind.FILL) { how = false; Nav.tab = "settings" } }) {
        Body(t("1. 폰을 Wi-Fi 에 연결합니다.", "1. Connect the phone to Wi-Fi.")); Body(t("2. 설정의 '무선 디버깅'에서 '코드로 짝짓기'를 누르고 안내를 따릅니다. 한 번만 하면 됩니다.", "2. In Settings, under 'Wireless debugging', tap 'Pair with a code' and follow the steps. You only do this once."))
        Body(t("3. 이 화면으로 돌아와 '무선 디버깅으로 설치'를 누릅니다.", "3. Come back here and tap 'Install with wireless debugging'.")); Hint(t("Android 11 이상에서 됩니다. Shizuku 나 루트를 쓰신다면 설정의 '설치하는 길'에서 허용해 주세요.", "Needs Android 11 or newer. If you use Shizuku or root, allow it in Settings under 'How it installs'.")) }
}

@Composable
private fun FoundScreen(found: List<Flow.Found>) {
    var on by remember(found) { mutableStateOf(emptySet<Uri>()) }
    NowPage(t("폴더에서 찾은 앱", "Found in the folder"), t("앱 파일 ${found.size}개가 있습니다.", "${found.size} app files."), onBack = { Flow.back() }, full = true, dock = { NowDock(t("${on.size}개 고름", "${on.size} picked")) { NowBtn(if (on.size == found.size) t("모두 빼기", "Pick none") else t("모두 고르기", "Pick all"), kind = Kind.QUIET) { on = if (on.size == found.size) emptySet() else found.map { it.uri }.toSet() }; NowBtn(t("열기", "Open"), kind = Kind.FILL, enabled = on.isNotEmpty()) { Flow.open(on.toList()) } } }) {
        LazyColumn(Modifier.nowColumn(), contentPadding = PaddingValues(16.dp)) { items(found, { it.uri.toString() }) { f -> Tick(f.name, sizeText(f.size), f.uri in on) { x -> on = if (x) on + f.uri else on - f.uri } } }
    }
}

/** 여러 앱을 한꺼번에 */
@Composable
private fun ManyScreen() {
    val l = Flow.opened; var on by remember(l) { mutableStateOf(l.filter { o -> o.issues().none { it.level == Issue.Level.STOP } }.map { it.pack.pkg }.toSet()) }
    NowPage(t("앱 ${l.size}개", "${l.size} apps"), t("서명과 권한을 확인하고 설치할 것을 고르세요. 앱을 누르면 자세히 볼 수 있습니다.", "Check the signer and permissions, then pick what to install. Tap an app for details."), onBack = { Flow.close() }, full = true, dock = { NowDock(t("${on.size}개 고름", "${on.size} picked")) { NowBtn(t("차례로 설치", "Install in order"), kind = Kind.FILL, enabled = on.isNotEmpty()) { Jobs.add(*l.filter { it.pack.pkg in on }.map { it.job() }.toTypedArray()); Flow.close() } } }) {
        LazyColumn(Modifier.nowColumn(), contentPadding = PaddingValues(16.dp)) { items(l, { it.pack.pkg }) { o ->
            val stop = o.issues().firstOrNull { it.level == Issue.Level.STOP }
            Row(verticalAlignment = Alignment.Top) { NowCheck(o.pack.pkg in on, { x -> on = if (x) on + o.pack.pkg else on - o.pack.pkg }, enabled = stop == null)
                Column(Modifier.weight(1f).clip(LocalLook.current.btn).clickable { Flow.current = o }.padding(4.dp, 6.dp, 4.dp, 12.dp), Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { AppIcon(o.icon, 40.dp); Column(Modifier.weight(1f)) { Body(o.label, true); Hint(versions(o) + " · " + sizeText(o.pack.size)) } }
                    if (stop != null) Text(t(stop.ko, stop.en), color = LocalLook.current.danger, fontSize = 13.sp); Hint(signerLine(o)); Hint(permLine(o)) } } } }
    }
}
/** 누가 서명했는지, 깔린 앱과 같은지 */
private fun signerLine(o: Opened): String = if (!o.signed.ok) t("서명을 확인하지 못했습니다", "The signature couldn't be verified") else t("서명: ", "Signer: ") + (o.signed.names.firstOrNull()?.let { Regex("CN=([^,]+)").find(it)?.groupValues?.get(1) ?: it }?.takeIf { it.isNotBlank() } ?: o.signed.ids.firstOrNull()?.take(16) ?: "-") + (o.now?.let { if (it.signers.intersect(o.signed.ids).isNotEmpty()) t(" (깔린 앱과 같음)", " (same as the installed app)") else t(" (깔린 앱과 다름)", " (differs from the installed app)") } ?: "")
/** 업데이트면 새로 늘어난 권한, 처음 까는 앱이면 눈여겨볼 권한 */
private fun permLine(o: Opened): String { val now = o.now != null; val l = o.pack.permissionsOn(android.os.Build.VERSION.SDK_INT).filter { if (now) it !in o.nowPerms else Perms.of(it)?.danger == true }; val hot = l.mapNotNull { n -> Perms.of(n)?.takeIf { it.danger }?.let { t(it.ko, it.en) } }
    if (l.isEmpty()) return if (now) t("새로 늘어난 권한 없음", "No new permissions") else t("눈여겨볼 권한 없음", "No permissions worth a look")
    return (if (now) t("새로 늘어난 권한 ${l.size}개", "${l.size} new permissions") else t("눈여겨볼 권한 ${l.size}개", "${l.size} permissions worth a look")) + if (hot.isEmpty()) "" else ": " + hot.joinToString(", ") }
private fun versions(o: Opened) = if (o.now == null) o.pack.main.version + t(" · 새로 설치", " · new") else if (o.now.code == o.pack.main.code) o.pack.main.version + t(" · 같은 버전", " · same version") else "${o.now.version} → ${o.pack.main.version}"

@Composable
private fun PackScreen(o: Opened) {
    val p = o.pack; val m = p.main; var fresh by remember { mutableStateOf(false) }; val issues = o.issues(); val stop = issues.any { it.level == Issue.Level.STOP }; val refuse = remember(o) { if (p.base == null) Say("기본 APK 가 없어 바꿀 수 없습니다", "Can't change this: the base APK is missing") else Edit.refuse(m) }
    val fix = { f: Issue.Fix -> when (f) { Issue.Fix.DOWNGRADE -> o.opts = o.opts.copy(downgrade = true); Issue.Fix.TEST -> o.opts = o.opts.copy(test = true); Issue.Fix.OLD_TARGET -> o.opts = o.opts.copy(oldTarget = true); Issue.Fix.FRESH -> fresh = true; Issue.Fix.MODIFY -> if (refuse == null) Flow.editing = true else Flow.error = refuse.t() } }
    NowPage(o.label, versions(o), onBack = { Flow.back() }, dock = { NowDock(if (stop) t("위의 문제부터 풀어 주세요", "Solve the problem above first") else Ways.name(o.way)) {
        NowBtn(if (o.plan != null) t("바꿀 것 고치기", "Edit changes") else t("바꿔서 설치", "Change first"), enabled = refuse == null) { Flow.editing = true }
        NowBtn(if (o.now == null) t("설치", "Install") else if (m.code == o.now.code) t("다시 설치", "Reinstall") else if (m.code < o.now.code) t("옛 버전으로", "Go back") else t("업데이트", "Update"), kind = Kind.FILL, enabled = !stop) { Prefs.saveOpts(o.opts); Jobs.add(o.job()); if (Flow.opened.size > 1) { Flow.opened -= o; Flow.current = null } else Flow.close() } } }) {
        NowBox { Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { AppIcon(o.icon, 56.dp); Column(Modifier.weight(1f)) { Body(o.plan?.label ?: o.label, true); Hint((o.plan?.pkg ?: p.pkg) + "\n" + sizeText(p.size)) } }
            if (o.plan != null) { Hint(t("설치하기 전에 앱을 바꿔 내 열쇠로 서명합니다.", "The app is changed and signed with your key before installing.")); NowBtn(t("바꾸지 않고 설치", "Don't change it"), kind = Kind.QUIET) { o.plan = null } }
            issues.forEach { IssueRow(it) { f -> fix(f) } }; p.notes.forEach { Hint(it.t()) } }
        NowSection(t("설치하는 길", "How to install"), wayText(o.way)) { WayChips(o.way) { o.way = it } }
        if (p.splits.isNotEmpty()) NowSection(t("조각", "Parts"), t("이 폰에 맞는 것을 골라 두었습니다.", "The ones that fit this phone are already picked.")) {
            val fits = remember(o) { Packs.suggest(p, Flow.device()) }
            p.splits.sortedWith(compareBy({ it.split !in fits }, { it.part.kind }, { it.split })).forEach { a -> Tick(partName(a), (if (a.split in fits) t("이 폰에 맞음 · ", "Fits this phone · ") else "") + sizeText(a.size), a.split in o.chosen) { x -> o.chosen = if (x) o.chosen + a.split!! else o.chosen - a.split!! } }
            if (o.chosen != fits) NowBtn(t("추천대로", "Use the suggestion"), kind = Kind.QUIET) { o.chosen = fits } }
        DiffSection(o); PermSection(o); SumSection(o); OptionSection(o)
        NowSection(t("자세히", "Details")) {
            Fact(t("패키지", "Package"), p.pkg); Fact(t("버전", "Version"), "${m.version} (${m.code})" + (o.now?.let { t("\n깔린 것: ", "\nInstalled: ") + "${it.version} (${it.code})" } ?: "")); Fact("Android", t("${Options.name(m.min)} 이상 · ${Options.name(m.target)} 에 맞춤", "${Options.name(m.min)} or newer · made for ${Options.name(m.target)}")); Fact(t("프로세서", "Processor"), p.abis.joinToString().ifEmpty { t("가리지 않음", "Any") })
            Fact(t("서명", "Signed by"), if (!o.signed.ok) t("확인되지 않음", "Not verified") else o.signed.names.joinToString("\n") + "\n" + o.signed.schemes.joinToString(" · ") + (o.now?.let { if (it.signers.intersect(o.signed.ids).isNotEmpty()) t("\n깔린 앱과 같은 서명", "\nSame signer as the installed app") else t("\n깔린 앱과 다른 서명", "\nDifferent signer from the installed app") } ?: "")); Fact(t("서명 지문", "Signer SHA-256"), o.signed.ids.joinToString("\n").ifEmpty { "-" }); Fact(t("파일 SHA-256", "File SHA-256"), o.sha)
            if (p.obbs.isNotEmpty()) Fact(t("추가 자료", "Extra data"), p.obbs.joinToString("\n") { "${it.name} (${sizeText(it.size)})" }) }
    }
    if (fresh) Ask(t("옛 앱을 지우고 설치할까요?", "Remove the old app first?"), { fresh = false }, { NowBtn(t("그만두기", "Cancel"), kind = Kind.QUIET) { fresh = false }; NowBtn(t("지우고 설치로 바꾸기", "Yes, remove it first"), kind = Kind.DANGER) { fresh = false; o.opts = o.opts.copy(fresh = true) } }) { Body(t("${o.label} 의 데이터 · 로그인 · 설정이 모두 사라지고, 되돌릴 수 없습니다. 지금 버전의 설치 파일은 보관함에 남겨 둡니다.", "All data, sign-ins and settings of ${o.label} are lost for good. The current version's app file is kept in the vault.")) }
}
@Composable
fun WayChips(sel: Way, onPick: (Way) -> Unit) = NowChips(Way.entries.filter { Ways.ready(it) || it == sel }.map { it.name to Ways.name(it) }, sel.name) { onPick(Way.valueOf(it)) }
private fun partName(a: Apk): String { val p = a.part; val of = if (p.of.isNotEmpty() && p.kind != Part.Kind.FEATURE) " (${p.of})" else ""; return when (p.kind) { Part.Kind.ABI -> t("프로세서 ", "Processor ") + p.value; Part.Kind.DENSITY -> t("화면 밀도 ", "Screen density ") + p.value; Part.Kind.LANG -> t("언어: ", "Language: ") + java.util.Locale(p.value).getDisplayLanguage(if (isKo()) java.util.Locale.KOREAN else java.util.Locale.ENGLISH); Part.Kind.FEATURE -> t("기능: ", "Feature: ") + p.value; else -> p.value } + of }

/** 깔린 앱과 이 파일이 무엇이 다른지 */
@Composable
private fun DiffSection(o: Opened) {
    val now = o.now ?: return; if (o.plan != null || o.pack.base == null) return
    val l by produceState<List<Trust.Diff>?>(null, o, o.chosen) { value = withContext(Dispatchers.IO) { runCatching { val a = Installed.info(o.pack.pkg)?.applicationInfo ?: return@runCatching emptyList(); val sdk = android.os.Build.VERSION.SDK_INT; Trust.diff(Trust.Side(Installed.files(a).map { Packs.apk(it) }, sdk), Trust.Side(o.pack.chosen(o.chosen), sdk), ::sizeText) }.onFailure { Log.e("diff", it) }.getOrNull() } }
    val d = l ?: return; val same = now.code == o.pack.main.code
    NowSection(t("무엇이 달라지나", "What changes"), if (d.isEmpty()) (if (same) t("깔린 앱과 같은 버전이고, 권한과 맞춘 Android 도 같습니다.", "The same version as the installed app, with the same permissions and target.") else t("권한과 맞춘 Android 는 그대로입니다.", "Permissions and target stay the same.")) else t("깔린 ${now.version} 과 견줬습니다.", "Compared with the installed ${now.version}.")) {
        d.sortedByDescending { it.look }.forEach { x -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Icon(if (x.look) Icons.Outlined.WarningAmber else Icons.Outlined.Info, if (x.look) t("눈여겨볼 것", "Worth a look") else null, Modifier.size(18.dp), tint = if (x.look) LocalLook.current.warn else LocalLook.current.sub); Body(t(x.ko, x.en), modifier = Modifier.weight(1f)) } } }
}
/** 만든 사람이 알려 준 확인 값(SHA-256)과 견주기 */
@Composable
private fun SumSection(o: Opened) {
    var on by remember(o) { mutableStateOf(false) }; var text by remember(o) { mutableStateOf("") }; val l = LocalLook.current
    NowSection(t("확인 값 맞춰 보기", "Check a checksum"), t("만든 사람이 SHA-256 을 알려 주었다면 붙여 넣어 보세요. 파일의 값과 서명 인증서의 값 어느 쪽이든 됩니다.", "If the maker published a SHA-256, paste it here. Either the file's or the signing certificate's works.")) {
        if (!on) NowBtn(t("붙여 넣기", "Paste one"), icon = Icons.Outlined.Fingerprint) { on = true } else {
            NowField(text, { text = it.take(20_000) }, Modifier.fillMaxWidth(), label = { Text("SHA-256") }, maxLines = 4)
            if (text.isNotBlank()) { val m = remember(text, o) { Trust.match(text, o.sha, o.signed.ids) }; val ok = m == Trust.Match.FILE || m == Trust.Match.SIGNER && o.signed.ok
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { if (m != Trust.Match.NONE) Icon(if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, if (ok) t("맞음", "Match") else t("다름", "Different"), Modifier.size(20.dp), tint = if (ok) l.good else l.danger)
                    Body(when { m == Trust.Match.FILE -> t("이 파일과 꼭 같습니다.", "Exactly this file."); m == Trust.Match.SIGNER && o.signed.ok -> t("이 인증서로 서명한 앱이 맞습니다.", "Signed with that certificate."); m == Trust.Match.NONE -> t("아직 SHA-256 이 아닙니다. 0-9, a-f 로 된 64 글자입니다.", "Not a SHA-256 yet. It has 64 characters, 0-9 and a-f."); else -> t("다릅니다. 만든 사람이 알려 준 파일이 아니거나, 다른 버전의 값입니다.", "Different. This isn't the file the maker published, or the value is for another version.") }, modifier = Modifier.weight(1f)) } }
            if (o.pack.splits.isNotEmpty()) Hint(t("조각으로 나뉜 앱은 기본 APK 의 값과 견줍니다.", "For split apps, the base APK is compared.")); Fact(t("이 파일", "This file"), o.sha); o.signed.ids.firstOrNull()?.let { Fact(t("서명 인증서", "Certificate"), it) } }
    }
}

@Composable
private fun PermSection(o: Opened) {
    var all by remember { mutableStateOf(false) }; val l = o.pack.permissionsOn(android.os.Build.VERSION.SDK_INT); val hot = l.filter { Perms.of(it)?.danger == true }; val new = if (o.now != null) l.filter { it !in o.nowPerms }.toSet() else emptySet()
    NowSection(t("권한", "Permissions"), if (l.isEmpty()) t("아무 권한도 쓰지 않습니다.", "It asks for nothing.") else t("${l.size}개 가운데 눈여겨볼 것 ${hot.size}개", "${l.size} in all, ${hot.size} worth a look") + if (new.isNotEmpty()) t(" · 깔린 앱보다 ${new.size}개 늘어남", " · ${new.size} more than the installed app") else "") {
        (if (all) hot + (l - hot.toSet()) else hot).forEach { n -> val p = Perms.of(n); Column(Modifier.padding(vertical = 3.dp)) { Body((p?.let { t(it.ko, it.en) } ?: Perms.short(n)) + if (n in new) t("  · 새로 늘어남", "  · new") else ""); Hint(n) } }
        if (l.size > hot.size) NowBtn(if (all) t("줄여 보기", "Show fewer") else t("나머지도 보기", "Show the rest"), kind = Kind.QUIET) { all = !all }
    }
}

@Composable
private fun OptionSection(o: Opened) {
    val x = o.opts; val sdk = android.os.Build.VERSION.SDK_INT; var more by remember { mutableStateOf(false) }
    @Composable fun T(ko: String, en: String, sk: String, se: String, opt: Opt?, on: Boolean, set: (Boolean) -> Unit) { val b = opt?.let { Options.blocked(it, o.way, sdk) }; NowToggle(t(ko, en), b?.t() ?: t(sk, se), on && b == null, b == null, set) }
    NowSection(t("옵션", "Options")) {
        if (o.now != null && !o.now.system) T("지금 버전 보관", "Keep the current version", "덮어쓰기 전에 보관함에 넣어, 나중에 되돌릴 수 있게 합니다", "Saves it to the vault first, so you can go back later", null, x.keepOld) { o.opts = x.copy(keepOld = it) }
        T("설치한 뒤 확인", "Check afterwards", "깔린 앱이 이 파일과 같은지 견줍니다", "Compares the installed app with this file", null, x.verify) { o.opts = x.copy(verify = it) }
        T("설치한 뒤 바로 열기", "Open it afterwards", "끝나면 앱을 켭니다", "Starts the app when done", null, x.open) { o.opts = x.copy(open = it) }
        if (o.sources.isNotEmpty()) T("설치한 뒤 파일 지우기", "Delete the file afterwards", "성공했을 때만 고른 파일을 지웁니다", "Only deletes the picked file when it worked", null, x.deleteSource) { o.opts = x.copy(deleteSource = it) }
        T("모든 권한 미리 주기", "Grant all permissions", "앱이 묻지 않고 카메라 · 위치 등을 바로 씁니다", "The app can use camera, location and so on without asking", Opt.GRANT, x.grantAll) { o.opts = x.copy(grantAll = it) }
        T("옛 버전 덮어쓰기", "Allow going back", "데이터를 둔 채 옛 버전을 시도합니다. 폰이 거절하면 아무것도 바뀌지 않습니다", "Tries the older version while keeping data. If refused, nothing changes", Opt.DOWNGRADE, x.downgrade) { o.opts = x.copy(downgrade = it) }
        NowBtn(if (more) t("옵션 줄이기", "Fewer options") else t("옵션 더 보기", "More options"), kind = Kind.QUIET) { more = !more }
        if (more) {
            T("시험용 앱 허용", "Allow test apps", "개발 도구가 시험용으로 표시한 앱", "Apps marked as test-only by developer tools", Opt.TEST, x.test) { o.opts = x.copy(test = it) }
            T("아주 옛 앱 허용", "Allow very old apps", "옛 Android 용 앱은 새 보호 기능이 빠진 채 돌아갑니다", "Old apps run without newer protections", Opt.OLD_TARGET, x.oldTarget) { o.opts = x.copy(oldTarget = it) }
            T("민감한 권한 막아 두기", "Hold back sensitive permissions", "문자 · 통화 기록처럼 제한된 권한을 허용할 수 없게 둡니다", "Restricted ones such as SMS and call log can't be granted", Opt.RESTRICT, x.restrict) { o.opts = x.copy(restrict = it) }
            T("인스턴트 앱으로", "As an instant app", "인스턴트용으로 만든 앱만 됩니다", "Only for apps made for it", Opt.INSTANT, x.instant) { o.opts = x.copy(instant = it) }
            T("미리 컴파일", "Compile ahead", "설치가 조금 길어지는 대신 처음 여는 것이 빨라집니다", "Takes a little longer now, opens faster at first", Opt.COMPILE, x.compile) { o.opts = x.copy(compile = it) }
            Body(t("설치할 곳", "Where to install")); NowChips(listOf("0" to t("알아서", "Auto"), "1" to t("내장", "Internal"), "2" to t("SD 카드 먼저", "SD card first")), "${x.place}") { o.opts = x.copy(place = it.toInt()) }
            Body(t("설치 이유", "Install reason")); Hint(t("Android 에 적히는 값입니다. 보통은 그대로 두세요.", "A note for Android. Usually leave it.")); NowChips(listOf("4" to t("직접 설치", "By you"), "2" to t("복원", "Restore"), "3" to t("새 기기", "New device"), "0" to t("적지 않음", "None")), "${x.reason}") { o.opts = x.copy(reason = it.toInt()) }
            val b = Options.blocked(Opt.INSTALLER, o.way, sdk); Body(t("설치한 앱 이름으로 적을 것", "Installer to record")); Hint(b?.t() ?: t("비워 두면 적지 않습니다. 깔려 있는 앱의 패키지 이름만 됩니다.", "Empty means none. Must be the package name of an installed app.")); if (b == null) NowField(x.installer, { v -> o.opts = x.copy(installer = v.trim()) }, Modifier.fillMaxWidth(), placeholder = { Text("com.example.store") }, singleLine = true)
        }
    }
}
