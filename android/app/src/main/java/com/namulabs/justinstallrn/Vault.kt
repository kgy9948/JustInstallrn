// 보관함: 깔린 앱의 설치 파일을 버전마다 모아 두고 되돌리기 · 설치 세트 · 내 서명 열쇠
package com.namulabs.justinstallrn

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.namulabs.justinstallrn.core.*
import com.namulabs.justinstallrn.core.Packs.hex
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** 깔려 있는 앱 */
class AppRow(val pkg: String, val label: String, val code: Long, val version: String, val system: Boolean, val time: Long, val size: Long, val splits: Int, val installer: String?, val target: Int)

object Installed {
    private val pm get() = App.ctx.packageManager
    fun info(pkg: String): PackageInfo? = runCatching { pm.getPackageInfo(pkg, flag()) }.getOrNull()
    private fun flag() = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else @Suppress("DEPRECATION") PackageManager.GET_SIGNATURES
    fun code(p: PackageInfo) = @Suppress("DEPRECATION") if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else p.versionCode.toLong()
    fun signers(p: PackageInfo): Set<String> { @Suppress("DEPRECATION") val s = (if (Build.VERSION.SDK_INT >= 28) p.signingInfo?.let { if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory } else null) ?: p.signatures ?: return emptySet(); return s.map { MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).hex() }.toSet() }
    fun system(a: ApplicationInfo) = a.flags and ApplicationInfo.FLAG_SYSTEM != 0
    fun now(pkg: String): Now? { val p = info(pkg) ?: return null; val a = p.applicationInfo ?: return null; return Now(code(p), p.versionName ?: "", signers(p), system(a), a.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0, a.targetSdkVersion) }
    fun files(a: ApplicationInfo) = listOf(File(a.sourceDir)) + (a.splitSourceDirs?.map { File(it) } ?: emptyList())
    fun list(system: Boolean): List<AppRow> = pm.getInstalledPackages(0).filter { p -> p.applicationInfo.let { it != null && (system || !system(it)) } && p.packageName != App.ctx.packageName }.map { row(it) }.sortedBy { it.label.lowercase() }
    fun row(pkg: String) = info(pkg)?.let { row(it) }
    private fun row(p: PackageInfo): AppRow { val a = p.applicationInfo!!; return AppRow(p.packageName, a.loadLabel(pm).toString(), code(p), p.versionName ?: "", system(a), p.lastUpdateTime, files(a).sumOf { it.length() }, a.splitSourceDirs?.size ?: 0, installer(p.packageName), a.targetSdkVersion) }
    fun installer(pkg: String): String? = runCatching { if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg).installingPackageName else @Suppress("DEPRECATION") pm.getInstallerPackageName(pkg) }.getOrNull()
    fun icon(pkg: String): Drawable? = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
    /** 파일 속 이름 · 아이콘 (시스템이 리소스까지 읽어 줌) */
    fun face(f: File, parts: List<String> = emptyList()): Pair<String?, Drawable?> { val a = pm.getPackageArchiveInfo(f.path, 0)?.applicationInfo ?: return null to null; a.sourceDir = f.path; a.publicSourceDir = f.path; if (parts.isNotEmpty()) { a.splitSourceDirs = parts.toTypedArray(); a.splitPublicSourceDirs = a.splitSourceDirs }; return runCatching { a.loadLabel(pm).toString() }.getOrNull() to runCatching { a.loadIcon(pm) }.getOrNull() }
}

class Kept(val pkg: String, val id: String, val label: String, val code: Long, val version: String, val time: Long, val size: Long, val pinned: Boolean, val signer: String, val dir: File, /** 파일마다 SHA-256 (0.10 까지 넣은 것은 비어 있음) */ val sums: Map<String, String> = emptyMap()) {
    val ref get() = "$pkg/$id"
    val files get() = dir.listFiles()?.filter { it.name.endsWith(".apk") }?.sortedBy { if (it.name == "base.apk") "" else it.name } ?: emptyList()
    fun json() = JSONObject().put("label", label).put("code", code).put("version", version).put("time", time).put("size", size).put("pinned", pinned).put("signer", signer).put("sums", JSONObject(sums))
}
class AppSet(val name: String, val refs: List<String>)

object Vault {
    private lateinit var root: File; private lateinit var setsFile: File
    var items by mutableStateOf<List<Kept>>(emptyList()); private set
    var sets by mutableStateOf<List<AppSet>>(emptyList()); private set
    fun init(c: Context) { root = File(c.filesDir, "vault").apply { mkdirs() }; setsFile = File(c.filesDir, "sets.json"); reload(true) }
    /** clean = 켤 때 한 번: 넣다 만 것 치우기 (그 뒤에는 지금 넣는 중인 것일 수 있어 건드리지 않음) */
    fun reload(clean: Boolean = false) = bg { val l = if (clean) synchronized(this) { scan(true) } else scan(); val s = runCatching { val a = JSONArray(setsFile.readText()); (0 until a.length()).map { i -> a.getJSONObject(i).let { o -> AppSet(o.getString("name"), o.getJSONArray("refs").let { r -> (0 until r.length()).map { r.getString(it) } }) } } }.getOrDefault(emptyList()); ui { items = l; sets = s } }
    private fun scan(clean: Boolean = false) = root.listFiles()?.flatMap { p -> p.listFiles()?.mapNotNull { d -> if (d.name.endsWith(".tmp")) { if (clean) d.deleteRecursively(); null } else runCatching { JSONObject(File(d, "meta.json").readText()).let { Kept(p.name, d.name, it.getString("label"), it.getLong("code"), it.getString("version"), it.getLong("time"), it.getLong("size"), it.optBoolean("pinned"), it.optString("signer"), d, it.optJSONObject("sums")?.let { o -> o.keys().asSequence().associateWith { x -> o.getString(x) } } ?: emptyMap()) } }.getOrNull() } ?: emptyList() }?.sortedWith(compareBy<Kept> { it.label.lowercase() }.thenByDescending { it.code }.thenByDescending { it.time }) ?: emptyList()
    val size get() = items.sumOf { it.size }
    fun find(ref: String) = items.find { it.ref == ref }

    /** 널리 쓰이는 앱 스토어들 (설치 출처가 이것이면 '스토어에서 받은 앱'으로 봄) */
    val STORES = setOf("com.android.vending", "com.sec.android.app.samsungapps", "com.amazon.venezia", "com.huawei.appmarket",
        "com.xiaomi.mipicks", "com.heytap.market", "com.oppo.market", "com.vivo.appstore", "com.qihoo.appstore")
    /** 스토어에서 받지 않은(직접 설치한) 앱 목록. 규칙이 바뀌기 전에 한꺼번에 보관하는 데 씀 */
    fun nonStore(): List<AppRow> = Installed.list(false).filter { it.pkg != App.ctx.packageName && it.installer !in STORES }

    /** 지금 깔린 앱을 보관. 이미 같은 것이 있으면 그것 */
    @Synchronized fun saveInstalled(pkg: String, progress: (Float) -> Unit = {}): Kept { val p = Installed.info(pkg) ?: throw Say("깔려 있지 않은 앱입니다", "That app isn't installed"); val a = p.applicationInfo!!; return save(pkg, a.loadLabel(App.ctx.packageManager).toString(), Installed.code(p), p.versionName ?: "", Installed.signers(p).firstOrNull() ?: "", Installed.files(a), progress) }
    @Synchronized fun savePack(p: Pack, chosen: Set<String>, label: String, signer: String) = save(p.pkg, label, p.main.code, p.main.version, signer, p.chosen(chosen).map { it.file }) { }
    private fun save(pkg: String, label: String, code: Long, version: String, signer: String, files: List<File>, progress: (Float) -> Unit): Kept {
        val dir0 = File(root, pkg); val id = "$code-" + Packs.sha256(files[0]).take(10); val dir = File(dir0, id); val was = scan().find { it.pkg == pkg && it.id == id }; if (was != null) { if (wrong(was) == null) return was; Log.i("보관한 것이 깨져 있어 새로 넣음: $id"); dir.deleteRecursively() }   // 깨진 것을 믿고 옛 앱을 지우지 않게
        val total = files.sumOf { it.length() }; if (root.usableSpace < total + (50L shl 20)) throw Say("보관할 공간이 모자랍니다 (${sizeText(total)} 필요)", "Not enough space to keep it (needs ${sizeText(total)})")
        val tmp = File(dir0, "$id.tmp").apply { deleteRecursively(); mkdirs() }; var done = 0L
        try {
            val sums = LinkedHashMap<String, String>(); files.forEachIndexed { i, f -> val to = File(tmp, if (i == 0) "base.apk" else "split_%02d_%s.apk".format(i, f.name.removeSuffix(".apk").replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(60))); val sha = f.inputStream().use { s -> to.outputStream().use { o -> Moving.copy(s, o) { done += it; progress(done / total.toFloat()) }.second.also { o.fd.sync() } } }; if (Packs.sha256(to) != sha) throw Say("보관한 파일이 원본과 다릅니다. 저장 공간에 문제가 있을 수 있습니다", "The kept copy differs from the original. The storage may be failing"); sums[to.name] = sha }
            val k = Kept(pkg, id, label, code, version, System.currentTimeMillis(), total, false, signer, dir, sums); meta(k, tmp); if (!tmp.renameTo(dir)) throw java.io.IOException("rename")
            trim(pkg, id); reload(); return k
        } finally { tmp.deleteRecursively() }
    }
    /** 앱마다 정한 수만 남김 (고정한 것 · 세트에 든 것은 세지 않고 남김) */
    private fun trim(pkg: String, fresh: String) { val used = sets.flatMap { it.refs }.toSet(); scan().filter { it.pkg == pkg && !it.pinned && it.ref !in used }.sortedByDescending { it.time }.drop(Prefs.keep.coerceAtLeast(1)).filter { it.id != fresh }.forEach { it.dir.deleteRecursively() } }
    fun delete(k: Kept) = bg { k.dir.deleteRecursively(); k.dir.parentFile?.delete(); val left = sets.map { AppSet(it.name, it.refs - k.ref) }.filter { it.refs.isNotEmpty() }; store(left); reload() }
    fun pin(k: Kept, on: Boolean) = bg { meta(Kept(k.pkg, k.id, k.label, k.code, k.version, k.time, k.size, on, k.signer, k.dir, k.sums)); reload() }
    /** 통째로 바꿔 씀: 중간에 꺼져도 보관한 앱이 목록에서 사라지지 않게 */
    private fun meta(k: Kept, at: File = k.dir) { val t = File(at, "meta.json.new"); t.outputStream().use { o -> o.write(k.json().toString().toByteArray()); o.fd.sync() }; if (!t.renameTo(File(at, "meta.json"))) throw java.io.IOException("rename") }
    fun has(ref: String) = File(root, ref).let { File(it, "meta.json").isFile }
    /** 꾸러미에서 온 앱 한 벌 (이미 확인한 파일들을 옮겨 넣음) */
    @Synchronized fun put(a: Moving.App, files: List<File>) {
        val dir0 = File(root, a.pkg); val dir = File(dir0, a.id); if (has(a.ref)) return; val tmp = File(dir0, "${a.id}.tmp").apply { deleteRecursively(); mkdirs() }
        try { files.forEachIndexed { i, f -> val to = File(tmp, a.files[i].name); if (!f.renameTo(to)) { f.copyTo(to); f.delete() } }; meta(Kept(a.pkg, a.id, a.label.ifBlank { a.pkg }, a.code, a.version, System.currentTimeMillis(), a.size, a.pinned, a.signer, dir, a.files.associate { it.name to it.sha }), tmp); dir.deleteRecursively(); if (!tmp.renameTo(dir)) throw java.io.IOException("rename") } finally { tmp.deleteRecursively() }
    }
    /** 파일마다 확인 값. 옛 버전에서 넣은 것이라 없으면 지금 셈 */
    fun sums(k: Kept): Map<String, String> = k.files.associate { it.name to (k.sums[it.name] ?: Packs.sha256(it)) }
    /** 넣을 때와 달라졌으면 까닭 */
    fun wrong(k: Kept): Say? { val l = k.files; if (l.isEmpty() || l[0].name != "base.apk" || k.sums.isNotEmpty() && l.map { it.name }.toSet() != k.sums.keys) return Say("파일이 빠져 있습니다", "Files are missing"); return try { l.forEachIndexed { i, f -> val s = Packs.sha256(f); if (k.sums[f.name]?.let { it != s } == true || i == 0 && !k.id.endsWith(s.take(10))) return Say("넣을 때와 내용이 다릅니다", "Its content changed since it was saved") }; if (k.sums.isEmpty() && l.any { f -> Signs.read(f).let { !it.ok && it.ids.isEmpty() && it.error != null } }) Say("서명을 읽을 수 없습니다", "Its signature can't be read") else null } catch (e: java.io.IOException) { Say("읽을 수 없습니다", "It can't be read") } }
    fun pack(k: Kept) = Packs.open(k.files, File(App.ctx.cacheDir, "work"), Build.VERSION.SDK_INT).single()
    /** 묶음 하나(.apks)로 내보내기 */
    fun export(k: Kept, out: OutputStream) { ZipOutputStream(out).use { z -> z.setLevel(0); k.files.forEach { f -> z.putNextEntry(ZipEntry(f.name)); f.inputStream().use { it.copyTo(z) }; z.closeEntry() } } }

    private fun store(l: List<AppSet>) { val a = JSONArray(); l.forEach { a.put(JSONObject().put("name", it.name).put("refs", JSONArray(it.refs))) }; val t = File(setsFile.path + ".tmp"); t.writeText(a.toString()); t.renameTo(setsFile); ui { sets = l } }
    fun saveSet(name: String, refs: List<String>) = bg { store(sets.filter { it.name != name } + AppSet(name, refs)) }
    fun deleteSet(s: AppSet) = bg { store(sets.filter { it.name != s.name }) }
}

/** 규칙이 바뀌기 전에 — 스토어에서 받지 않은 앱을 모두 보관함에 넣기 (진행 상황 · 공간 확인 · 실패 목록 · 되돌릴 설치 세트) */
object BulkKeep {
    var running by mutableStateOf(false); private set
    var at by mutableStateOf(0); private set
    var total by mutableStateOf(0); private set
    var saved by mutableStateOf(0); private set
    var now by mutableStateOf(""); private set
    /** 보관하지 못한 앱: 이름 · 까닭 */
    var failed by mutableStateOf<List<Pair<String, String>>>(emptyList()); private set
    /** 끝난 뒤 만든 설치 세트 이름 (null = 아직) */
    var madeSet by mutableStateOf<String?>(null); private set

    fun clear() { if (!running) { total = 0; saved = 0; at = 0; failed = emptyList(); madeSet = null; now = "" } }
    /** rows 를 하나씩 보관. 성공한 것으로 '되돌릴' 설치 세트를 만듦 */
    fun start(rows: List<AppRow>) {
        if (running || rows.isEmpty()) return
        running = true; failed = emptyList(); saved = 0; at = 0; total = rows.size; madeSet = null
        bg {
            val refs = ArrayList<String>()
            for ((i, r) in rows.withIndex()) {
                ui { at = i + 1; now = r.label }
                try { refs += Vault.saveInstalled(r.pkg).ref; ui { saved++ } }
                catch (e: Throwable) { Log.e("bulk ${r.pkg}", e); val why = e.say(); ui { failed = failed + (r.label to why) } }
            }
            if (refs.isNotEmpty()) { val name = t("폰 백업 ", "Phone backup ") + dateText(System.currentTimeMillis()); Vault.saveSet(name, refs); ui { madeSet = name } }
            ui { running = false; now = "" }
        }
    }
}

/** 바꾼 앱에 쓰는 이 사람만의 서명 열쇠. 파일은 Android Keystore 의 열쇠로 잠가 둠 */
object MyKey {
    private val file get() = File(App.ctx.noBackupFilesDir, "sign.key")
    private fun wrap(): SecretKey { val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }; (ks.getKey("sign-wrap", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance("AES", "AndroidKeyStore").apply { init(KeyGenParameterSpec.Builder("sign-wrap", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build()) }.generateKey() }
    private val PW = "justinstallrn".toCharArray()   // 겉 잠금은 위의 AES. PKCS12 는 담는 그릇일 뿐
    val exists get() = file.exists()
    @Synchronized fun get(): SignKey { if (!exists) return SignKey.create("JustInstallrn user key").also { put(it) }
        try { val d = file.readBytes(); val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE, wrap(), GCMParameterSpec(128, d, 0, 12)); return SignKey.import(c.doFinal(d, 12, d.size - 12), PW) } catch (e: Say) { throw e } catch (e: Exception) { throw Say("서명 열쇠를 열지 못했습니다. 설정에서 내보내 둔 열쇠를 가져오세요", "Can't open your signing key. Import your saved copy in Settings") } }
    @Synchronized fun put(k: SignKey) { val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, wrap()); val t = File(file.path + ".tmp"); t.writeBytes(c.iv + c.doFinal(k.export(PW))); if (!t.renameTo(file)) throw java.io.IOException("rename") }
}
