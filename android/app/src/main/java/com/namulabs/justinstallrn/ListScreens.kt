// 깔린 앱 · 보관함(버전 · 세트) · 기록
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
import com.namulabs.justinstallrn.core.*
import com.namulabs.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 깔린 앱 목록과 하나 자세히 */
@Composable
fun AppsScreen() {
    val tick = Ways.tick; val all = Prefs.allApps; val list by produceState<List<AppRow>?>(null, tick, all) { value = withContext(Dispatchers.IO) { Installed.list(all) } }; var find by remember { mutableStateOf("") }; var sel by remember { mutableStateOf<String?>(null) }
    val cur = list?.find { it.pkg == sel }
    NowListDetail(cur != null, { sel = null }, nothing = t("앱을 고르면 여기에 나옵니다.", "Pick an app to see it here."), list = {
        NowPage(t("깔린 앱", "Installed apps"), list?.let { t("앱 ${it.size}개", "${it.size} apps") }, full = true) {
            Column(Modifier.nowColumn().padding(horizontal = 16.dp), Arrangement.spacedBy(6.dp)) { NowField(find, { find = it }, Modifier.fillMaxWidth(), placeholder = { Text(t("이름 · 패키지로 찾기", "Search name or package")) }, singleLine = true); NowToggle(t("시스템 앱도 보기", "Show system apps"), null, all) { Prefs.saveAll(it) } }
            val l = list; if (l == null) Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) { NowDots() } else LazyColumn(Modifier.nowColumn(), contentPadding = PaddingValues(16.dp, 4.dp)) { items(l.filter { find.isBlank() || find.lowercase() in it.label.lowercase() || find.lowercase() in it.pkg }, { it.pkg }) { a -> RowItem({ LazyIcon(a.pkg) { Installed.icon(a.pkg) } }, a.label, "${a.version} · ${sizeText(a.size)}", { sel = a.pkg }) } }
        } }) { if (cur != null) key(cur.pkg) { AppScreen(cur) { sel = null } } }
}

@Composable
private fun AppScreen(a: AppRow, back: () -> Unit) {
    val ctx = LocalContext.current; var busy by remember { mutableStateOf(false) }; var remove by remember { mutableStateOf(false) }; val kept = Vault.items.filter { it.pkg == a.pkg }; val way = Ways.now(); val u = Uri.parse("package:" + a.pkg)
    fun go(vararg i: Intent) { i.firstOrNull { runCatching { ctx.startActivity(it) }.isSuccess } ?: toast(t("이 폰에는 그 화면이 없습니다", "This phone doesn't have that screen")) }
    NowPage(a.label, "${a.version} (${a.code})", onBack = back, dock = { NowDock(if (busy) t("보관하는 중", "Saving") else null) { if (!a.system) NowBtn(t("지우기", "Remove"), kind = Kind.DANGER) { remove = true }; NowBtn(t("이 버전 보관", "Keep this version"), kind = Kind.FILL, enabled = !busy) { busy = true; bg { val r = runCatching { Vault.saveInstalled(a.pkg) }; ui { busy = false; toast(if (r.isSuccess) t("보관함에 넣었습니다", "Saved to the vault") else r.exceptionOrNull()!!.say()) } } } } }) {
        NowBox { Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { LazyIcon(a.pkg, 52.dp) { Installed.icon(a.pkg) }; Column(Modifier.weight(1f)) { Body(a.pkg); Hint(sizeText(a.size) + if (a.splits > 0) t(" · 조각 ${a.splits}개", " · ${a.splits} parts") else "") } }; Fact(t("마지막 업데이트", "Last update"), dateText(a.time)); Fact(t("설치한 앱", "Installed by"), a.installer ?: t("알 수 없음", "Unknown")); Fact(t("대상 Android", "Target Android"), Options.name(a.target)) }
        NowSection(t("바로 가기", "Shortcuts")) { Buttons {
            ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let { i -> NowBtn(t("열기", "Open")) { go(i) } }; NowBtn(t("앱 정보", "App info")) { go(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, u)) }
            NowBtn(t("권한", "Permissions")) { go(Intent("android.intent.action.MANAGE_APP_PERMISSIONS").putExtra("android.intent.extra.PACKAGE_NAME", a.pkg), Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, u)) }
            NowBtn(t("알림", "Notifications")) { go(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.pkg)) }; NowBtn(t("배터리 제한 풀기", "Battery limits")) { go(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } } }
        NowSection(t("보관한 버전", "Kept versions"), if (kept.isEmpty()) t("아직 없습니다. '이 버전 보관' 을 누르면 나중에 되돌릴 수 있습니다.", "None yet. Tap 'Keep this version' so you can come back to it.") else null) { kept.forEach { KeptRow(it, a.code) } }
    }
    if (remove) { var data by remember { mutableStateOf(false) }; var save by remember { mutableStateOf(true) }
        Ask(t("'${a.label}' 앱을 지울까요?", "Remove ${a.label}?"), { remove = false }, { NowBtn(t("그만두기", "Cancel"), kind = Kind.QUIET) { remove = false }; NowBtn(t("지우기", "Remove"), kind = Kind.DANGER) { remove = false; Jobs.uninstall(a, way, data && way.shell, save) { r -> toast(if (r.ok) t("지웠습니다", "Removed") else r.text); if (r.ok) back() } } }) {
            Body(if (data && way.shell) t("앱만 지우고 데이터는 폰에 남깁니다. 같은 서명의 앱을 다시 깔면 이어서 씁니다.", "Removes the app but leaves its data. It comes back when you reinstall an app with the same signature.") else t("앱의 데이터 · 로그인도 함께 지워지고 되돌릴 수 없습니다.", "Its data and sign-ins go too, for good.")); Tick(t("설치 파일은 보관함에 남기기", "Keep the app file in the vault"), null, save) { save = it }
            Tick(t("데이터 남기기", "Keep its data"), if (way.shell) null else t("무선 디버깅 · Shizuku · 루트로 연결했을 때만 됩니다", "Only with wireless debugging, Shizuku or root"), data && way.shell, way.shell) { data = it } } }
}

@Composable
private fun KeptRow(k: Kept, installed: Long?) { var menu by remember { mutableStateOf(false) }; val out = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { u -> if (u != null) bg { val r = runCatching { App.ctx.contentResolver.openOutputStream(u, "wt")!!.use { Vault.export(k, it) } }; toast(if (r.isSuccess) t("파일로 내보냈습니다", "Exported") else r.exceptionOrNull()!!.say()) } }
    RowItem({ Icon(if (k.pinned) Icons.Outlined.PushPin else Icons.Outlined.Inventory2, if (k.pinned) t("고정함", "Pinned") else null, tint = LocalLook.current.sub) }, k.version + when { installed == null -> ""; k.code == installed -> t(" · 지금 버전", " · current"); k.code < installed -> t(" · 옛 버전", " · older"); else -> t(" · 새 버전", " · newer") }, "${dateText(k.time)} · ${sizeText(k.size)} · ${k.code}", { Flow.openKept(k); Nav.tab = "install" }) {
        Box { IconButton({ menu = true }) { Icon(Icons.Outlined.MoreVert, t("더 보기", "More")) }; DropdownMenu(menu, { menu = false }) { DropdownMenuItem({ Text(if (k.pinned) t("고정 풀기", "Unpin") else t("늘 남기기 (고정)", "Always keep (pin)")) }, { menu = false; Vault.pin(k, !k.pinned) }); DropdownMenuItem({ Text(t("파일로 내보내기", "Export to a file")) }, { menu = false; out.launch("${k.pkg}-${k.version}.apks") }); DropdownMenuItem({ Text(t("보관함에서 지우기", "Delete from the vault"), color = LocalLook.current.danger) }, { menu = false; Vault.delete(k) }) } } } }

@Composable
fun VaultScreen() {
    var making by remember { mutableStateOf(false) }; val by = Vault.items.groupBy { it.pkg }; val now by produceState<Map<String, Long>>(emptyMap(), Vault.items, Ways.tick) { value = withContext(Dispatchers.IO) { by.keys.mapNotNull { p -> Installed.info(p)?.let { p to Installed.code(it) } }.toMap() } }
    NowPage(t("보관함", "Vault"), if (by.isEmpty()) t("아직 보관한 앱이 없습니다.", "Nothing kept yet.") else t("앱 ${by.size}개의 버전 ${Vault.items.size}개, ${sizeText(Vault.size)} 를 씁니다.", "${Vault.items.size} versions of ${by.size} apps, using ${sizeText(Vault.size)}.")) {
        NowSection(t("설치 세트", "Install sets"), t("보관한 앱을 묶어 두었다가 한 번에 차례로 설치합니다.", "Group kept apps and install them all in one go.")) {
            Vault.sets.forEach { s -> RowItem({ Icon(Icons.Outlined.Layers, null, tint = LocalLook.current.sub) }, s.name, s.refs.mapNotNull { Vault.find(it)?.label }.joinToString(), null) { NowBtn(t("설치", "Install")) { Jobs.add(*s.refs.mapNotNull(Vault::find).map(::keptJob).toTypedArray()); Nav.tab = "install" }; IconButton({ Vault.deleteSet(s) }) { Icon(Icons.Outlined.Close, t("세트 없애기", "Drop the set")) } } }
            NowBtn(t("세트 만들기", "Make a set"), icon = Icons.Outlined.Add, enabled = by.isNotEmpty()) { making = true } }
        BeforeRulesSection()
        if (by.isEmpty()) NowEmpty(t("'앱' 에서 고른 앱의 지금 버전을 보관할 수 있습니다. 업데이트할 때는 옛 버전을 알아서 넣어 둡니다.", "Keep an app's current version from 'Apps'. Updates put the old version here by themselves."), t("앱 고르기", "Choose apps")) { Nav.tab = "apps" }
        by.values.forEach { l -> NowSection(l[0].label, l[0].pkg + (if (now[l[0].pkg] == null) t(" · 지금은 깔려 있지 않음", " · not installed now") else "")) { l.forEach { KeptRow(it, now[it.pkg]) } } }
    }
    if (making) { var name by remember { mutableStateOf("") }; var on by remember { mutableStateOf(emptySet<String>()) }
        Ask(t("설치 세트 만들기", "Make an install set"), { making = false }, { NowBtn(t("그만두기", "Cancel"), kind = Kind.QUIET) { making = false }; NowBtn(t("만들기", "Make it"), kind = Kind.FILL, enabled = name.isNotBlank() && on.isNotEmpty()) { Vault.saveSet(name.trim(), Vault.items.map { it.ref }.filter { it in on }); making = false } }) {
            NowField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), label = { Text(t("세트 이름", "Set name")) }, singleLine = true); by.values.forEach { l -> l.forEach { k -> Tick("${k.label} ${k.version}", null, k.ref in on) { x -> on = (on - l.map { it.ref }.toSet()) + if (x) setOf(k.ref) else emptySet() } } } } }
}
fun keptJob(k: Kept) = Job(k.label, k.pkg, k.version, Ways.now(), Prefs.opts) { val p = Vault.pack(k); p to p.splits.map { it.split!! }.toSet() }

/** 규칙이 바뀌기 전에 — 스토어에서 받지 않은 앱을 한꺼번에 보관 */
@Composable
private fun BeforeRulesSection() {
    val tick = Ways.tick; BulkKeep.running; BulkKeep.at; BulkKeep.saved
    val rows by produceState<List<AppRow>?>(null, tick, Vault.items) { value = withContext(Dispatchers.IO) { Vault.nonStore() } }
    var ask by remember { mutableStateOf(false) }
    NowSection(t("규칙이 바뀌기 전에", "Before the rules change"), t("스토어에서 받지 않고 직접 설치한 앱을 한꺼번에 보관함에 넣어 둡니다. 나중에 '폰 백업' 설치 세트로 되돌릴 수 있습니다.", "Keep every app you sideloaded (not from a store) in the vault, all at once. A 'Phone backup' install set lets you bring them back later.")) {
        val l = rows
        if (BulkKeep.running) {
            Body(t("보관하는 중 ${BulkKeep.at}/${BulkKeep.total}", "Saving ${BulkKeep.at}/${BulkKeep.total}") + (if (BulkKeep.now.isNotEmpty()) " · ${BulkKeep.now}" else ""), true)
            LinearProgressIndicator(progress = { if (BulkKeep.total == 0) 0f else BulkKeep.at / BulkKeep.total.toFloat() }, modifier = Modifier.fillMaxWidth(), color = LocalLook.current.accent)
        } else {
            if (l == null) Hint(t("앱을 세는 중…", "Counting apps…"))
            else {
                val est = l.sumOf { it.size }; val free = App.ctx.filesDir.usableSpace
                Hint(t("직접 설치한 앱 ${l.size}개 · 약 ${sizeText(est)} · 남은 공간 ${sizeText(free)}", "${l.size} sideloaded apps · about ${sizeText(est)} · ${sizeText(free)} free"))
                if (est > free - (100L shl 20)) Hint(t("⚠ 남은 공간이 빠듯합니다. 일부는 보관하지 못할 수 있습니다.", "⚠ Space is tight; some may not fit."))
                if (BulkKeep.total > 0) {
                    Body(t("보관함에 ${BulkKeep.saved}개 넣었습니다.", "Kept ${BulkKeep.saved} in the vault.") + (BulkKeep.madeSet?.let { t(" 설치 세트 '$it' 을 만들었습니다.", " Made the install set '$it'.") } ?: ""), true)
                    if (BulkKeep.failed.isNotEmpty()) { Hint(t("보관하지 못한 앱 ${BulkKeep.failed.size}개:", "${BulkKeep.failed.size} could not be kept:")); BulkKeep.failed.forEach { Hint("• ${it.first} — ${it.second}") } }
                }
                NowBtn(t("직접 설치한 앱 모두 보관", "Keep all sideloaded apps"), icon = Icons.Outlined.Inventory2, enabled = !l.isEmpty()) { ask = true }
            }
        }
    }
    if (ask) { val l = rows ?: emptyList()
        Ask(t("직접 설치한 앱 ${l.size}개를 보관할까요?", "Keep ${l.size} sideloaded apps?"), { ask = false }, { NowBtn(t("그만두기", "Cancel"), kind = Kind.QUIET) { ask = false }; NowBtn(t("보관", "Keep"), kind = Kind.FILL) { ask = false; BulkKeep.clear(); BulkKeep.start(l) } }) {
            Body(t("각 앱의 지금 설치 파일(조각 모두)을 보관함에 복사합니다. 앱 자체는 그대로 둡니다. 시간이 걸릴 수 있습니다.", "Copies each app's current install file (all splits) into the vault. The apps themselves are left alone. This can take a while.")) } }
}

@Composable
fun HistoryScreen() {
    val l = History.items; var wipe by remember { mutableStateOf(false) }; val look = LocalLook.current
    NowPage(t("기록", "History"), if (l.isEmpty()) t("아직 설치한 것이 없습니다.", "Nothing installed yet.") else t("최근 ${l.size}건. 이 폰에만 남습니다.", "Last ${l.size}. Stays on this phone."), actions = { if (l.isNotEmpty()) IconButton({ wipe = true }) { Icon(Icons.Outlined.DeleteSweep, t("기록 지우기", "Clear history")) } }, full = true) {
        if (l.isEmpty()) NowEmpty(t("설치하거나 지운 앱이 여기에 적히고, 잘못되면 되돌릴 수 있습니다.", "Installs and removals show up here, ready to undo if something goes wrong."))
        LazyColumn(Modifier.nowColumn(), contentPadding = PaddingValues(16.dp)) { items(l, { "${it.time}${it.pkg}" }) { e ->
            val what = when (e.kind) { "new" -> t("새로 설치 ", "Installed ") + e.to; "remove" -> t("지움 ", "Removed ") + e.from; "back" -> t("옛 버전으로 ", "Went back ") + "${e.from} → ${e.to}"; else -> t("업데이트 ", "Updated ") + "${e.from} → ${e.to}" } + if (e.changed) t(" · 바꿔서", " · changed") else ""
            val kept = e.kept.takeIf { it.isNotEmpty() }?.let(Vault::find)
            RowItem({ if (e.ok) LazyIcon(e.pkg) { Installed.icon(e.pkg) } else Icon(Icons.Outlined.ErrorOutline, t("실패", "Failed"), tint = look.danger) }, e.label, (if (e.ok) what else t("실패: ", "Failed: ") + e.text) + "\n" + dateText(e.time) + " · " + Ways.name(Way.valueOf(e.way)), null) {
                if (e.ok) when { e.kind == "new" && Installed.info(e.pkg) != null -> NowBtn(t("지우기", "Remove"), kind = Kind.QUIET) { Installed.row(e.pkg)?.let { r -> Jobs.uninstall(r, Ways.now(), false, true) { x -> toast(if (x.ok) t("지웠습니다. 설치 파일은 보관함에 있습니다", "Removed. The app file is in the vault") else x.text) } } }; kept != null -> NowBtn(if (e.kind == "remove") t("다시 설치", "Reinstall") else t("되돌리기", "Undo"), kind = Kind.QUIET) { Flow.openKept(kept); Nav.tab = "install" } } } } }
    }
    if (wipe) Ask(t("기록을 지울까요?", "Clear the history?"), { wipe = false }, { NowBtn(t("그만두기", "Cancel"), kind = Kind.QUIET) { wipe = false }; NowBtn(t("기록 지우기", "Clear"), kind = Kind.DANGER) { wipe = false; History.clear() } }) { Body(t("깔린 앱과 보관함은 그대로입니다.", "Installed apps and the vault stay as they are.")) }
}
