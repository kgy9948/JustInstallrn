// 설치하기 전에 바꾸기: 이름 · 아이콘 · 패키지 · 버전 · 권한 · 부품 · 덜어 내기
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
import com.namulabs.justinstallrn.core.Issue
import com.namulabs.theme.*
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import java.io.ByteArrayOutputStream
import java.io.File

@Composable
fun ChangeScreen(o: Opened) {
    val m = o.pack.main; val old = o.plan; val ctx = LocalContext.current; val dev = remember { Flow.device() }
    var label by remember { mutableStateOf(old?.label ?: o.label) }; var icon by remember { mutableStateOf(old?.icon) }; var pkg by remember { mutableStateOf(old?.pkg ?: m.pkg) }; var code by remember { mutableStateOf("${old?.code ?: m.code}") }; var ver by remember { mutableStateOf(old?.version ?: m.version) }
    var min by remember { mutableStateOf("${old?.min ?: m.min}") }; var target by remember { mutableStateOf("${old?.target ?: m.target}") }; var perms by remember { mutableStateOf(old?.dropPermissions ?: emptySet()) }; var comps by remember { mutableStateOf(old?.dropComps ?: emptySet()) }
    var backup by remember { mutableStateOf(old?.backup) }; var debug by remember { mutableStateOf(old?.debuggable) }; var clear by remember { mutableStateOf(old?.cleartext) }; var ca by remember { mutableStateOf(old?.userCa ?: false) }; var test by remember { mutableStateOf(old?.dropTestOnly ?: m.testOnly) }
    var lang by remember { mutableStateOf(old?.langs != null) }; var dpi by remember { mutableStateOf(old?.dpi != null) }; var abi by remember { mutableStateOf(old?.abis != null) }; val assets = remember { mutableStateMapOf<String, File>().apply { old?.assets?.let { putAll(it) } } }
    var kind by remember { mutableStateOf("receiver") }; var find by remember { mutableStateOf("") }; var ask by remember { mutableStateOf(false) }; var saving by remember { mutableStateOf<Float?>(null) }
    fun plan() = Plan(label.trim().takeIf { it != o.label && it.isNotEmpty() }, icon, pkg.trim().takeIf { it != m.pkg }, code.toLongOrNull()?.takeIf { it != m.code }, ver.takeIf { it != m.version }, min.toIntOrNull()?.takeIf { it != m.min }, target.toIntOrNull()?.takeIf { it != m.target }, perms, comps, backup, debug, clear, ca, test && m.testOnly,
        if (lang) dev.langs.toSet() + "en" else null, if (dpi) dev.dpi else null, if (abi) o.pack.abis.filter { it == dev.abis.firstOrNull { a -> a in o.pack.abis } }.toSet().ifEmpty { null } else null, assets.toMap())
    val bad = Edit.check(plan()) ?: if (code.toLongOrNull() == null || min.toIntOrNull() == null || target.toIntOrNull() == null) Say("번호 칸에는 숫자만 넣어 주세요", "Use digits in the number fields") else null
    val pickIcon = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) bg { val b = runCatching { square(u) }.getOrNull(); ui { if (b != null) icon = b else toast(t("그림을 읽지 못했습니다", "Couldn't read that picture")) } } }
    val pickAsset = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { l -> bg { l.forEach { u -> val f = File(File(ctx.cacheDir, "work").apply { mkdirs() }, "asset-${System.nanoTime()}"); runCatching { ctx.contentResolver.openInputStream(u)!!.use { i -> f.outputStream().use { i.copyTo(it) } }; val n = ctx.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: f.name; ui { assets[n] = f } } } } }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")) { u -> if (u != null) { val p = plan(); saving = 0f; bg { val f = File(File(ctx.cacheDir, "work").apply { mkdirs() }, "save-${System.nanoTime()}.apk"); val r = runCatching { Edit.build(o.pack.chosen(o.chosen), p, MyKey.get(), f) { x -> ui { saving = x } }; ctx.contentResolver.openOutputStream(u, "wt")!!.use { out -> f.inputStream().use { it.copyTo(out) } } }; f.delete(); r.exceptionOrNull()?.let { Log.e("save", it) }; ui { saving = null; Flow.keyChanged(); if (r.isSuccess) toast(t("바꾼 앱을 파일로 저장했습니다", "Saved the changed app")) else Flow.error = r.exceptionOrNull()!!.say() } } } }

    NowPage(t("바꿔서 설치", "Change first"), t("설치하기 전에 앱을 고칩니다.", "Edit the app before installing."), onBack = { Flow.back() }, dock = { NowDock(bad?.t()) { NowBtn(t("파일로 저장", "Save as file"), enabled = bad == null) { save.launch("${pkg.trim()}-${ver.trim()}.apk") }; NowBtn(t("이대로 설치 준비", "Use these changes"), kind = Kind.FILL, enabled = bad == null) { ask = true } } }) {
        NowSection(t("먼저 알아 두세요", "Good to know first")) { facts(o.now != null && pkg.trim() == m.pkg).forEach { Body("• $it") } }
        NowSection(t("이름과 아이콘", "Name and icon")) { NowField(label, { label = it.take(80) }, Modifier.fillMaxWidth(), label = { Text(t("앱 이름", "App name")) }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { AppIcon(remember(icon) { icon?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } } ?: o.icon, 52.dp); NowBtn(t("그림 고르기", "Pick a picture")) { pickIcon.launch(arrayOf("image/*")) }; if (icon != null) NowBtn(t("원래대로", "Original"), kind = Kind.QUIET) { icon = null } } }
        NowSection(t("패키지와 버전", "Package and version"), t("패키지 이름을 바꾸면 원래 앱 옆에 따로 깔립니다.", "With another package name it installs next to the original.")) {
            NowToggle(t("원래 앱 옆에 따로 깔기", "Install side by side"), t("이름을 직접 부르는 기능은 안 될 수 있습니다", "Features that call the old name may stop working"), pkg.trim() != m.pkg) { on -> pkg = if (on) m.pkg + ".copy" else m.pkg; if (on && label == o.label) label = o.label + " 2" else if (!on && label == o.label + " 2") label = o.label }
            if (pkg.trim() != m.pkg) NowField(pkg, { pkg = it }, Modifier.fillMaxWidth(), label = { Text(t("패키지 이름", "Package name")) }, singleLine = true)
            NowField(ver, { ver = it.take(60) }, Modifier.fillMaxWidth(), label = { Text(t("버전 이름", "Version name")) }, singleLine = true); val num = KeyboardOptions(keyboardType = KeyboardType.Number)
            NowField(code, { code = it }, Modifier.fillMaxWidth(), label = { Text(t("버전 번호 (클수록 새것)", "Version number (higher is newer)")) }, singleLine = true, keyboardOptions = num)
            NowField(min, { min = it }, Modifier.fillMaxWidth(), label = { Text(t("최소 Android (API)", "Minimum Android (API)") + (min.toIntOrNull()?.let { " · " + Options.name(it) } ?: "")) }, singleLine = true, keyboardOptions = num); NowField(target, { target = it }, Modifier.fillMaxWidth(), label = { Text(t("대상 Android (API)", "Target Android (API)") + (target.toIntOrNull()?.let { " · " + Options.name(it) } ?: "")) }, singleLine = true, keyboardOptions = num)
            Hint(t("최소 버전을 낮춰도 앱이 새 기능을 쓰면 켜지지 않습니다.", "Lowering the minimum doesn't help if the app uses newer features.")) }
        NowSection(t("성질", "Behaviour")) { Three(t("백업 허용", "Allow backup"), backup) { backup = it }; Three(t("디버깅 허용", "Allow debugging"), debug) { debug = it }; Three(t("암호화되지 않은 연결(http)", "Unencrypted connections (http)"), clear) { clear = it }
            NowToggle(t("내가 넣은 인증서 믿기", "Trust certificates I added"), t("내 서버나 디버깅용. 앱의 네트워크 규칙을 새로 씁니다", "For your own server or debugging. Replaces the app's network rules"), ca) { ca = it }; if (m.testOnly) NowToggle(t("시험용 표시 떼기", "Remove the test mark"), t("일반 설치로도 깔리게 합니다", "So a normal install accepts it"), test) { test = it } }
        if (o.pack.permissions.isNotEmpty()) NowSection(t("권한 빼기", "Remove permissions"), t("빼면 그 기능을 쓸 때 앱이 꺼질 수 있습니다.", "The app may close when it needs one you removed.")) { o.pack.permissions.sortedByDescending { Perms.of(it)?.danger == true }.forEach { n -> Tick(Perms.of(n)?.let { t(it.ko, it.en) } ?: Perms.short(n), n + if (n in perms) t(" · 뺌", " · removed") else "", n !in perms) { perms = if (it) perms - n else perms + n } } }
        NowSection(t("부품 빼기", "Remove components"), t("폰을 켤 때 함께 시작하는 것(받는 부품) 등을 뺄 수 있습니다. 잘 모르면 그대로 두세요.", "Such as receivers that start with the phone. Leave it if unsure.")) {
            NowChips(listOf("receiver" to t("받는 부품", "Receivers"), "service" to t("서비스", "Services"), "activity" to t("화면", "Screens"), "provider" to t("자료 창구", "Providers")), kind) { kind = it }; NowField(find, { find = it }, Modifier.fillMaxWidth(), placeholder = { Text(t("이름으로 찾기", "Search by name")) }, singleLine = true)
            val l = o.pack.apks.flatMap { it.comps }.filter { it.kind == kind && find.lowercase() in it.name.lowercase() }; if (l.isEmpty()) Hint(t("없습니다", "None")); l.take(60).forEach { c -> Tick(c.name.substringAfterLast('.'), c.name, c.name !in comps) { comps = if (it) comps - c.name else comps + c.name } }; if (l.size > 60) Hint(t("${l.size - 60}개 더 있습니다. 이름으로 찾아 보세요", "${l.size - 60} more. Search by name")) }
        NowSection(t("덜어 내기", "Slim down"), t("이 폰에 필요 없는 자료를 빼서 작게 만듭니다.", "Leaves out what this phone doesn't need.")) { NowToggle(t("이 폰의 언어만", "Only this phone's languages"), t("영어와 기본 언어는 남깁니다", "English and the default stay"), lang) { lang = it }; NowToggle(t("이 폰의 화면 밀도만", "Only this phone's screen density"), null, dpi) { dpi = it }; if (o.pack.abis.size > 1) NowToggle(t("이 폰의 프로세서만", "Only this phone's processor"), dev.abis.firstOrNull { it in o.pack.abis } ?: "", abi) { abi = it } }
        NowSection(t("파일 넣기", "Add files"), t("앱 안의 assets 폴더에 넣습니다. 앱이 그 이름을 찾아 쓸 때만 뜻이 있습니다.", "They go into the app's assets folder and only matter if the app looks for them.")) { assets.keys.toList().forEach { n -> RowItem({ Icon(Icons.Outlined.InsertDriveFile, null, tint = LocalLook.current.sub) }, n, sizeText(assets[n]!!.length()), null) { IconButton({ assets.remove(n) }) { Icon(Icons.Outlined.Close, t("빼기", "Remove")) } } }; NowBtn(t("파일 고르기", "Pick files")) { pickAsset.launch(arrayOf("*/*")) } }
    }
    if (ask) Ask(t("이렇게 바꿔 설치할까요?", "Install with these changes?"), { ask = false }, { NowBtn(t("더 고치기", "Keep editing"), kind = Kind.QUIET) { ask = false }; NowBtn(t("네, 준비합니다", "Yes, continue"), kind = Kind.FILL) { ask = false; o.plan = plan(); Flow.editing = false; bg { runCatching { MyKey.get() }.onFailure { e -> ui { Flow.error = e.say() } }; Flow.keyChanged() } } }) { facts(o.now != null && pkg.trim() == m.pkg).forEach { Body("• $it") } }
    saving?.let { f -> Ask(t("앱을 바꾸는 중", "Changing the app"), {}, {}) { NowProgress(f) } }
}
private fun facts(over: Boolean) = listOfNotNull(
    t("서명이 만든 사람의 것에서 내 열쇠로 바뀝니다. 원래 앱의 업데이트는 이 앱에 더 깔리지 않습니다.", "The signature changes from the maker's to your key. Updates of the original won't install over it."),
    if (over) t("이미 깔린 원래 앱 위에는 덮어쓸 수 없습니다. 지우고 깔면 그 앱의 데이터가 사라집니다. '따로 깔기' 를 쓰면 원래 앱은 그대로 있습니다.", "It can't replace the installed original. Removing that erases its data. With side by side, the original stays.") else null,
    t("은행 앱처럼 바뀐 것을 알아채고 켜지지 않는 앱이 있습니다. 구글 로그인 · 지도 · 알림 · 결제가 안 될 수 있습니다.", "Some apps, such as banking ones, notice and refuse to run. Google sign-in, maps, notifications and purchases may fail."),
    t("실행 코드는 고치지 않습니다. 내 것이거나 바꿔도 되는 앱에만 쓰세요.", "The app's code isn't touched. Only use this on apps you may change."))

@Composable
private fun Three(name: String, v: Boolean?, set: (Boolean?) -> Unit) { Body(name); NowChips(listOf("" to t("그대로", "As is"), "1" to t("켬", "On"), "0" to t("끔", "Off")), when (v) { null -> ""; true -> "1"; else -> "0" }) { set(when (it) { "1" -> true; "0" -> false; else -> null }) } }

/** 가운데를 네모로 잘라 192px PNG */
private fun square(u: Uri): ByteArray { val r = App.ctx.contentResolver; val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }; r.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, b) }; val s = minOf(b.outWidth, b.outHeight); val d = BitmapFactory.Options().apply { inSampleSize = (s / 384).coerceAtLeast(1) }
    val i = r.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, d) }!!; val n = minOf(i.width, i.height); return ByteArrayOutputStream().also { Bitmap.createScaledBitmap(Bitmap.createBitmap(i, (i.width - n) / 2, (i.height - n) / 2, n, n), 192, 192, true).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray() }
