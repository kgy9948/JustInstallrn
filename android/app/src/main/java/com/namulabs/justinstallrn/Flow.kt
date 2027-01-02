// 여는 일: 고른 파일 · 공유 · 폴더 훑기 · 주소에서 받기 → 앱 한 벌씩으로
package com.namulabs.justinstallrn

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.drawable.toBitmap
import com.namulabs.justinstallrn.core.*
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** 연 앱 하나와 화면에 보일 것 */
class Opened(val pack: Pack, val label: String, val icon: Bitmap?, val signed: Signed, val now: Now?, val nowPerms: Set<String>, val sources: List<Uri>, val sha: String, /** 이름 · 서명에서 눈에 띄는 것 */ val hints: List<Issue> = emptyList()) {
    var chosen by mutableStateOf(Packs.suggest(pack, Flow.device())); var opts by mutableStateOf(Prefs.opts); var way by mutableStateOf(Ways.now()); var plan by mutableStateOf<Plan?>(null)
    /** 바꿀 것이 있으면 바꾼 뒤의 모습으로 미리 확인 */
    fun issues(): List<Issue> = if (Ways.mainUser) look() + hints else listOf(Issue(Issue.Level.STOP, NotMain.ko, NotMain.en)) + look()
    private fun look(): List<Issue> {
        val p = plan ?: return Preflight.check(pack, chosen, now, signed.ids, signed.ok, Flow.device(), way, opts)
        val b = pack.main; val pkg = p.pkg ?: b.pkg; val n = if (pkg == b.pkg) now else Installed.now(pkg)
        val a = Apk(b.file, pkg, null, p.code ?: b.code, p.version ?: b.version, p.min ?: b.min, p.target ?: b.target, null, p.debuggable ?: b.debuggable, b.testOnly && !p.dropTestOnly, false, false, emptyList(), emptyList(), pack.chosen(chosen).flatMap { it.abis }.distinct().filter { p.abis == null || it in p.abis }, null, false)
        return Preflight.check(Pack(pack.name, listOf(a)), emptySet(), n, setOf(Flow.myKey), true, Flow.device(), way, opts)
    }
    fun job() = Job(plan?.label ?: label, plan?.pkg ?: pack.pkg, plan?.version ?: pack.main.version, way, opts, sources, plan) { pack to chosen }
}

object Flow {
    var opened by mutableStateOf<List<Opened>>(emptyList())
    var current by mutableStateOf<Opened?>(null)
    var editing by mutableStateOf(false)
    var busy by mutableStateOf<String?>(null); private set
    var progress by mutableStateOf<Float?>(null); private set
    var error by mutableStateOf<String?>(null)
    /** 내 서명 열쇠의 지문 (바꾼 앱끼리는 이어서 업데이트할 수 있는지 보려고) */
    var myKey = "-"; private set
    @Volatile private var turn = 0
    class Found(val name: String, val size: Long, val uri: Uri)
    /** 폴더에서 찾은 앱 파일 */
    var found by mutableStateOf<List<Found>?>(null)

    fun device(): Device { val r = App.ctx.resources; val l = r.configuration.locales; return Device(Build.VERSION.SDK_INT, Build.SUPPORTED_ABIS.toList(), r.displayMetrics.densityDpi, (0 until l.size()).map { l[it].language }.distinct()) }
    private fun work(): File = File(App.ctx.cacheDir, "work/${System.nanoTime()}").apply { mkdirs() }
    private fun go(what: String, a: (Int) -> Unit) { val n = ++turn; busy = what; progress = null; error = null; bg { try { if (MyKey.exists && myKey == "-") runCatching { myKey = MyKey.get().id }; a(n) } catch (e: Throwable) { Log.e("open", e); ui { if (n == turn) error = e.say() } } finally { ui { if (n == turn) busy = null } } } }
    fun keyChanged() { bg { myKey = runCatching { MyKey.get().id }.getOrDefault("-") } }
    fun cancel() { turn++; busy = null }
    fun close() { current = null; editing = false; opened = emptyList(); found = null; tidy() }
    /** 풀어 둔 임시 파일 치우기 (쓰는 곳이 없을 때만) */
    fun tidy() { if (Jobs.running || Jobs.list.any { it.refused } || opened.isNotEmpty() || busy != null) return; val l = File(App.ctx.cacheDir, "work").listFiles() ?: return; bg { l.forEach { it.deleteRecursively() } } }
    fun back() { if (editing) editing = false else if (opened.size > 1 && current != null) current = null else close() }

    fun open(uris: List<Uri>) { if (uris.isEmpty()) return; go(t("앱 파일을 읽는 중", "Reading the app file")) { n ->
        val dir = work(); val names = HashMap<File, String>(); val need = uris.sumOf { size(it).coerceAtLeast(0) }; if (dir.usableSpace < need + (50L shl 20)) throw Say("파일을 풀 공간이 모자랍니다 (${sizeText(need)} 넘게 필요)", "Not enough space to unpack (needs over ${sizeText(need)})")
        val files = ArrayList<File>(); var done = 0L
        for ((i, u) in uris.withIndex()) { val name = name(u); val f = File(dir, "in$i." + name.substringAfterLast('.', "apk").filter { it.isLetterOrDigit() }.take(5)); names[f] = name
            (App.ctx.contentResolver.openInputStream(u) ?: throw Say("파일을 열 수 없습니다: $name", "Can't open the file: $name")).use { s -> f.outputStream().use { o -> val b = ByteArray(1 shl 17); while (true) { if (n != turn) return@go; val k = s.read(b); if (k < 0) break; o.write(b, 0, k); done += k; if (need > 0) set(n, done / need.toFloat() * .5f) } } }; files += f }
        finish(n, files, names, dir, uris) } }
    fun openKept(k: Kept) = go(t("보관한 앱을 여는 중", "Opening the kept app")) { n -> show(n, listOf(look(Vault.pack(k), emptyList()))) }
    /** 설치 세트: 묶인 앱을 모두 열어 서명 · 버전 · 권한을 보여 주고, 고른 것만 설치 */
    fun openSet(s: AppSet) = go(t("설치 세트를 여는 중", "Opening the set")) { n -> val bad = ArrayList<String>()
        val l = s.refs.mapNotNull { Vault.find(it) }.mapIndexedNotNull { i, k -> set(n, i / s.refs.size.toFloat()); runCatching { look(Vault.pack(k), emptyList()) }.onFailure { Log.e("set", it); bad += k.label }.getOrNull() }
        val gone = s.refs.size - l.size - bad.size; if (l.isEmpty()) throw Say("이 세트의 앱을 하나도 열 수 없습니다", "None of the apps in this set can be opened"); show(n, l)
        if (bad.isNotEmpty() || gone > 0) ui { error = t("열지 못한 앱: ", "Couldn't open: ") + (bad + if (gone > 0) listOf(t("보관함에서 지워진 것 ${gone}개", "$gone deleted from the vault")) else emptyList()).joinToString() } }
    private fun set(n: Int, f: Float) = ui { if (n == turn) progress = f }
    private fun finish(n: Int, files: List<File>, names: Map<File, String>, dir: File, src: List<Uri>) { val l = Packs.open(files, dir, Build.VERSION.SDK_INT, names) { set(n, .5f + it * .4f) }; show(n, l.map { look(it, if (l.size == 1) src else emptyList()) }) }
    private fun show(n: Int, l: List<Opened>) = ui { if (n == turn) { opened = l; current = l.singleOrNull(); editing = false; found = null } }
    private fun look(p: Pack, src: List<Uri>): Opened {
        val m = p.main; val pm = App.ctx.packageManager; val face = runCatching { Installed.face(m.file, p.apks.filter { it !== m && it.split in Packs.suggest(p, device()) }.map { it.file.path }) }.getOrDefault(null to null); val info = runCatching { pm.getPackageInfo(p.pkg, android.content.pm.PackageManager.GET_PERMISSIONS) }.getOrNull()
        val s = Signs.read(m.file, Build.VERSION.SDK_INT); val bad = p.apks.filter { it !== m }.any { x -> Signs.read(x.file, Build.VERSION.SDK_INT).let { !it.ok || it.ids != s.ids } }
        val label = face.first?.takeIf { it != p.pkg } ?: m.label ?: info?.applicationInfo?.loadLabel(pm)?.toString() ?: p.pkg; val sg = if (bad) Signed(false, s.ids, s.names, s.schemes, "parts") else s; val now = Installed.now(p.pkg)
        return Opened(p, label, runCatching { (face.second ?: Installed.icon(p.pkg))?.toBitmap(144, 144) }.getOrNull(), sg, now, info?.requestedPermissions?.toSet() ?: emptySet(), src, Packs.sha256(m.file), runCatching { Names.issues(label, p.pkg, sg, now) }.onFailure { Log.e("names", it) }.getOrDefault(emptyList()))
    }

    private fun name(u: Uri): String = runCatching { App.ctx.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: u.lastPathSegment?.substringAfterLast('/') ?: "app.apk"
    private fun size(u: Uri): Long = runCatching { App.ctx.contentResolver.query(u, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else 0 } }.getOrNull() ?: 0

    /** 주소에서 받기: 사용자가 적은 https 주소만, 앱 파일인지 확인 */
    fun link(raw: String) { val u = raw.trim(); if (!u.startsWith("https://")) { error = t("https:// 로 시작하는 주소를 넣어 주세요", "Enter an address that starts with https://"); return }
        go(t("받는 중", "Downloading")) { n -> val dir = work(); val c = URL(u).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 15_000; c.readTimeout = 30_000; c.setRequestProperty("User-Agent", "JustInstallrn"); val code = c.responseCode; if (code != 200) throw Say("받을 수 없습니다 (서버 답: $code)", "Can't download it (server said $code)"); if (c.url.protocol != "https") throw Say("안전하지 않은 주소로 넘어가서 그만두었습니다", "Stopped: the address moved to an insecure one")
                val total = c.contentLengthLong; if (total > 0 && dir.usableSpace < total * 2 + (50L shl 20)) throw Say("받을 공간이 모자랍니다 (${sizeText(total)})", "Not enough space (${sizeText(total)})")
                val name = Regex("""filename="?([^";]+)""").find(c.getHeaderField("Content-Disposition") ?: "")?.groupValues?.get(1) ?: c.url.path.substringAfterLast('/').ifEmpty { "app.apk" }; val f = File(dir, "dl." + name.substringAfterLast('.', "apk").filter { it.isLetterOrDigit() }.take(5)); var done = 0L
                c.inputStream.use { s -> f.outputStream().use { o -> val b = ByteArray(1 shl 16); while (true) { if (n != turn) return@go; val k = s.read(b); if (k < 0) break; if (total <= 0 && done shr 24 != (done + k) shr 24 && dir.usableSpace < (200L shl 20)) throw Say("받을 공간이 모자랍니다", "Not enough space"); if (done == 0L && k >= 2 && (b[0] != 'P'.code.toByte() || b[1] != 'K'.code.toByte())) throw Say("앱 파일이 아니라 웹 페이지 등을 돌려주는 주소입니다. 파일로 바로 이어지는 주소가 필요합니다", "That address returns something else, such as a web page. Use a direct link to the file"); o.write(b, 0, k); done += k; if (total > 0) set(n, done / total.toFloat() * .5f) } } }
                if (total > 0 && done != total) throw java.net.SocketTimeoutException(); finish(n, listOf(f), mapOf(f to name), dir, emptyList())
            } finally { c.disconnect() } } }

    /** 고른 폴더 안의 앱 파일 (하위 폴더 포함) */
    fun scan(tree: Uri) = go(t("폴더를 훑는 중", "Looking through the folder")) { n ->
        val r = App.ctx.contentResolver; val out = ArrayList<Found>(); val todo = ArrayDeque(listOf(DocumentsContract.getTreeDocumentId(tree))); var seen = 0; val col = DocumentsContract.Document::class.java.let { arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE) }
        while (todo.isNotEmpty() && n == turn && seen < 20000) r.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, todo.removeFirst()), col, null, null, null)?.use { c -> while (c.moveToNext()) { seen++; val name = c.getString(1) ?: ""; if (c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) todo += c.getString(0) else if (Packs.looksLike(name)) out += Found(name, c.getLong(3), DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))) } }
        ui { if (n == turn) { if (out.isEmpty()) error = t("이 폴더에는 앱 파일이 없습니다", "No app files in this folder") else found = out.sortedBy { it.name.lowercase() } } } }

    @Suppress("DEPRECATION")
    fun incoming(i: Intent?): Boolean {
        i ?: return false; val l = when (i.action) { Intent.ACTION_VIEW, Intent.ACTION_INSTALL_PACKAGE -> listOfNotNull(i.data); Intent.ACTION_SEND -> listOfNotNull(i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)); Intent.ACTION_SEND_MULTIPLE -> i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.toList() ?: emptyList(); else -> emptyList() }
        if (l.isEmpty()) { if (i.action == Intent.ACTION_SEND) i.getStringExtra(Intent.EXTRA_TEXT)?.let { s -> Regex("""https://\S+""").find(s)?.let { pendingLink = it.value; return true } }; return false }
        // 다른 앱이 이 앱의 안쪽 파일을 가리키는 주소를 보내는 것을 막음
        if (l.any { it.scheme != "content" || it.authority?.startsWith(App.ctx.packageName) == true }) { error = t("이 파일은 직접 골라서 열어 주세요", "Please pick this file yourself"); return true }
        open(l); return true
    }
    /** 다른 앱이 공유한 주소: 바로 받지 않고 칸에 채워 두기만 함 */
    var pendingLink by mutableStateOf("")
}
