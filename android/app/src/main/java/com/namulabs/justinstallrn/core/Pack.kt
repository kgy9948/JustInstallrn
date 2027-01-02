// 앱 파일 읽기 (Android 화면 · 시스템 의존 없음 → 단위 시험): APK 하나, 나뉜 APK 여러 개, .apks / .xapk / .apkm, OBB
package com.namulabs.justinstallrn.core

import com.reandroid.arsc.chunk.xml.AndroidManifestBlock
import com.reandroid.arsc.chunk.xml.ResXmlElement
import com.reandroid.arsc.value.ValueType
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipFile

/** 화면에 그대로 보여 줄 수 있는 문제 */
class Say(val ko: String, val en: String) : IOException(en)

class Comp(val kind: String, val name: String, val exported: Boolean?)

/** APK 파일 하나에서 읽은 것 */
class Apk(
    val file: File, val pkg: String, val split: String?, val code: Long, val version: String, val min: Int, val target: Int, val label: String?, val debuggable: Boolean, val testOnly: Boolean,
    val feature: Boolean, val needsSplits: Boolean, val permissions: List<String>, val comps: List<Comp>, val abis: List<String>, val sharedUser: String?, val coreApp: Boolean, val size: Long = file.length(), /** 이 Android 까지만 쓰는 권한 (maxSdkVersion) */ val ends: Map<String, Int> = emptyMap(),
) {
    val base get() = split == null
    val part: Part by lazy { Part.of(split, abis) }
}

/** 나뉜 조각의 종류 */
class Part(val kind: Kind, val value: String, /** 어느 기능 묶음의 조각인지. 빈칸 = 기본 */ val of: String) {
    enum class Kind { BASE, ABI, DENSITY, LANG, FEATURE, OTHER }
    companion object {
        val ABI = mapOf("arm64_v8a" to "arm64-v8a", "armeabi_v7a" to "armeabi-v7a", "armeabi" to "armeabi", "x86" to "x86", "x86_64" to "x86_64", "mips" to "mips", "mips64" to "mips64", "riscv64" to "riscv64")
        val DENSITY = mapOf("ldpi" to 120, "mdpi" to 160, "tvdpi" to 213, "hdpi" to 240, "xhdpi" to 320, "xxhdpi" to 480, "xxxhdpi" to 640)
        private val LANG = Regex("""[a-z]{2,3}([_-]r?[A-Za-z]{2,4})?|b\+[A-Za-z0-9+]+""")
        fun of(split: String?, abis: List<String> = emptyList()): Part {
            if (split == null) return Part(Kind.BASE, "", "")
            val i = split.lastIndexOf("config."); if (i < 0) return if (abis.size == 1 && split.replace('-', '_').contains(abis[0].replace('-', '_'))) Part(Kind.ABI, abis[0], "") else Part(Kind.FEATURE, split, split)
            val v = split.substring(i + 7); val of = split.substring(0, i).trimEnd('.')
            return when { v in ABI -> Part(Kind.ABI, ABI.getValue(v), of); v in DENSITY -> Part(Kind.DENSITY, v, of); LANG.matches(v) -> Part(Kind.LANG, v.removePrefix("b+").split('+', '_', '-')[0], of); else -> Part(Kind.OTHER, v, of) }
        }
    }
}

/** 설치할 앱 한 벌 */
class Pack(val name: String, val apks: List<Apk>, val obbs: List<Obb> = emptyList(), /** 뺀 조각의 까닭 등 알릴 것 */ val notes: List<Pair<String, String>> = emptyList()) {
    class Obb(val pkg: String, val name: String, val size: Long, val open: () -> InputStream)
    /** 기본 APK. 조각만 있으면 null (깔린 앱에 조각을 더하기) */
    val base: Apk? = apks.find { it.base }
    val main: Apk get() = base ?: apks[0]
    val pkg get() = main.pkg
    val splits get() = apks.filter { !it.base }
    val size get() = apks.sumOf { it.size } + obbs.sumOf { it.size }
    val permissions get() = apks.flatMap { it.permissions }.distinct()
    /** 이 폰에서 정말 쓰는 권한. 깔린 앱과 견줄 때는 Android 도 빼고 알려 주므로 똑같이 뺌 */
    fun permissionsOn(sdk: Int) = apks.flatMap { a -> a.permissions.filter { (a.ends[it] ?: Int.MAX_VALUE) >= sdk } }.distinct()
    val abis get() = apks.flatMap { it.abis }.distinct()
    fun chosen(names: Set<String>) = apks.filter { it.base || it.split in names }
}

/** 조각을 고를 때 견줄 이 기기 */
class Device(val sdk: Int, val abis: List<String>, val dpi: Int, val langs: List<String>)

object Packs {
    val EXT = setOf("apk", "apks", "xapk", "apkm", "zip")
    fun looksLike(name: String) = name.substringAfterLast('.', "").lowercase() in EXT - "zip"

    fun apk(f: File, name: String = f.name): Apk {
        try {
            ZipFile(f).use { z ->
                val e = z.getEntry("AndroidManifest.xml") ?: throw Say("앱 파일이 아닙니다 (AndroidManifest.xml 이 없음)", "Not an app file (no AndroidManifest.xml)")
                val m = z.getInputStream(e).use { AndroidManifestBlock.load(it) }
                val abis = z.entries().asSequence().mapNotNull { x -> x.name.takeIf { it.startsWith("lib/") && it.endsWith(".so") }?.split('/')?.getOrNull(1) }.distinct().toList()
                return read(f, m, abis)
            }
        } catch (e: Say) { throw e } catch (e: Exception) { throw Say("앱 파일을 읽지 못했습니다. 파일이 깨졌거나 덜 받은 것 같습니다: $name", "Can't read this app file; it looks damaged or incomplete: $name") }
    }
    private fun read(f: File, m: AndroidManifestBlock, abis: List<String>): Apk {
        val root = m.manifestElement ?: throw Say("앱 파일의 안내 정보가 비어 있습니다", "The app file has no manifest")
        val app = root.getElement("application")
        fun ResXmlElement.a(name: String) = searchAttributeByName(name)
        fun ResXmlElement.s(name: String): String? = a(name)?.valueAsString
        fun ResXmlElement.b(name: String): Boolean? = a(name)?.takeIf { it.valueType == ValueType.BOOLEAN }?.valueAsBoolean
        fun ResXmlElement.n(name: String): Int? = a(name)?.let { x -> if (x.valueType == ValueType.STRING) x.valueAsString?.toIntOrNull() else x.data }
        val sdk = root.getElement("uses-sdk"); val pkg = root.s("package") ?: throw Say("패키지 이름이 없습니다", "The package name is missing")
        val comps = ArrayList<Comp>()
        if (app != null) for (e in app.getElements()) { val x = e as ResXmlElement; if (x.name in COMPS) x.s("name")?.let { comps += Comp(x.name, full(pkg, it), x.b("exported")) } }
        val split = root.s("split")?.ifEmpty { null }; val min = sdk?.n("minSdkVersion") ?: 1
        val code = ((root.n("versionCodeMajor") ?: 0).toLong() shl 32) or ((root.n("versionCode") ?: 0).toLong() and 0xFFFFFFFFL)
        return Apk(f, pkg, split, code, root.s("versionName") ?: "", min, sdk?.n("targetSdkVersion") ?: min, app?.a("label")?.takeIf { it.valueType == ValueType.STRING }?.valueAsString,
            app?.b("debuggable") ?: false, app?.b("testOnly") ?: false, root.b("isFeatureSplit") ?: false, (app?.b("isSplitRequired") ?: root.b("isSplitRequired") ?: false) || root.s("requiredSplitTypes")?.isNotEmpty() == true,
            root.getElements("uses-permission").asSequence().map { it as ResXmlElement }.plus(root.getElements("uses-permission-sdk-23").asSequence().map { it as ResXmlElement }).mapNotNull { it.s("name") }.distinct().toList(),
            comps, abis, root.s("sharedUserId"), root.b("coreApp") ?: false, ends = root.getElements("uses-permission").asSequence().map { it as ResXmlElement }.mapNotNull { e -> e.s("name")?.let { n -> e.n("maxSdkVersion")?.let { n to it } } }.toMap())
    }
    val COMPS = setOf("activity", "activity-alias", "service", "receiver", "provider")
    fun full(pkg: String, n: String) = if (n.startsWith(".")) pkg + n else if ('.' !in n) "$pkg.$n" else n

    /**
     * 파일들을 앱별로 묶음. zip 꼴 묶음(.apks …)은 [work] 에 풀어 놓는다.
     * [progress] 는 0..1
     */
    fun open(files: List<File>, work: File, sdk: Int, names: Map<File, String> = emptyMap(), progress: (Float) -> Unit = {}): List<Pack> {
        val apks = ArrayList<Apk>(); val obbs = ArrayList<Pack.Obb>(); val notes = ArrayList<Pair<String, String>>(); val label = LinkedHashMap<String, String>()
        files.forEachIndexed { k, f ->
            val n = names[f] ?: f.name; val got = ArrayList<Apk>()
            if (isApk(f, n)) got += apk(f, n) else unpack(f, File(work, "u$k").apply { mkdirs() }, got, obbs) { progress((k + it) / files.size) }
            if (got.isEmpty() && obbs.isEmpty()) throw Say("안에 앱 파일이 없습니다: $n", "There's no app file inside: $n")
            got.forEach { label.putIfAbsent(it.pkg, n) }; apks += got; progress((k + 1f) / files.size)
        }
        return apks.groupBy { it.pkg }.map { (pkg, l0) ->
            // 버전이 섞여 있으면 기본 APK 의 버전에 맞는 조각만
            val code = l0.filter { it.base }.maxOfOrNull { it.code } ?: l0.maxOf { it.code }; val l = l0.filter { it.code == code }; val mine = ArrayList(notes)
            if (l.size < l0.size) mine += "버전이 다른 조각 ${l0.size - l.size}개는 뺐습니다" to "Left out ${l0.size - l.size} parts of another version"
            // 같은 조각이 둘이면 이 Android 에 맞는 것 중 가장 새것 (bundletool 의 변형)
            val one = l.groupBy { it.split }.values.map { v -> v.filter { it.min <= sdk }.maxByOrNull { it.min } ?: v.minBy { it.min } }
            Pack(label[pkg] ?: pkg, one.sortedBy { it.split ?: "" }, obbs.filter { it.pkg == pkg }, mine)
        }
    }
    fun isApk(f: File, name: String = f.name): Boolean = try { ZipFile(f).use { it.getEntry("AndroidManifest.xml") != null } } catch (e: Exception) { throw Say("앱 파일이 아니거나 깨졌습니다: $name", "Not an app file, or it is damaged: $name") }

    private fun unpack(f: File, dir: File, out: MutableList<Apk>, obbs: MutableList<Pack.Obb>, progress: (Float) -> Unit) {
        val z = ZipFile(f); var keep = false
        try {
            val all = z.entries().toList().filter { !it.isDirectory }
            // bundletool 묶음: splits/ 가 있으면 standalones/ 는 옛 기기용이라 필요 없음
            var apks = all.filter { it.name.endsWith(".apk", true) }; if (apks.any { it.name.startsWith("splits/") }) apks = apks.filter { !it.name.startsWith("standalones/") }
            if (apks.isEmpty() && f.name.endsWith(".apkm", true)) throw Say("암호가 걸린 옛 .apkm 파일은 열 수 없습니다", "Old encrypted .apkm files can't be opened")
            if (z.getEntry("list.json") != null && all.any { it.name.startsWith("apps/") }) throw Say("이사 꾸러미입니다. '보관함'의 '새 폰으로 이사'에서 열어 주세요", "This is a moving bundle. Open it in the vault, under 'Move to a new phone'")
            // 작은 묶음이 풀면 폰을 채우는 일이 없게: 자리와 개수를 먼저 보고, 적힌 것보다 많이 나오면 멈춤
            val need = apks.sumOf { it.size.coerceAtLeast(0) }; if (apks.size > 2000 || need < 0 || dir.usableSpace < need + (50L shl 20)) throw Say("풀 공간이 모자랍니다. 이 묶음을 풀면 ${need shr 20} MB 입니다", "Not enough space: this bundle unpacks to ${need shr 20} MB")
            val total = apks.sumOf { it.size.coerceAtLeast(1) }.toFloat(); var done = 0L
            apks.forEachIndexed { i, e ->
                // 안에 적힌 이름은 쓰지 않음 (../ 로 다른 곳에 쓰려는 파일을 막음)
                val o = File(dir, "%03d_%s".format(i, e.name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(80)))
                z.getInputStream(e).use { s -> o.outputStream().use { t -> val b = ByteArray(1 shl 17); var k = 0L; while (true) { val n = s.read(b); if (n < 0) break; k += n; if (k > e.size) throw Say("묶음 파일이 깨졌거나 꾸며졌습니다 (적힌 크기보다 큼)", "The bundle is damaged or made up (larger than it says)"); t.write(b, 0, n); done += n; progress(done / total) } } }
                out += apk(o)
            }
            for (e in all) { val n = e.name.substringAfterLast('/'); if (!n.endsWith(".obb", true)) continue; val pkg = OBB.find(n)?.groupValues?.get(1) ?: e.name.split('/').dropLast(1).lastOrNull() ?: continue; if (!NAME.matches(pkg)) continue; obbs += Pack.Obb(pkg, n, e.size) { z.getInputStream(e) }; keep = true }
        } finally { if (!keep) z.close() }
    }
    private val OBB = Regex("""^(?:main|patch)\.\d+\.(.+)\.obb$""")
    val NAME = Regex("""[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+""")

    /** 이 기기에 알맞은 조각 */
    fun suggest(p: Pack, d: Device): Set<String> {
        val out = LinkedHashSet<String>()
        for ((_, g) in p.splits.groupBy { it.part.of }) {
            val by = g.groupBy { it.part.kind }
            by[Part.Kind.ABI]?.let { l -> d.abis.firstNotNullOfOrNull { a -> l.find { it.part.value == a } }?.let { out += it.split!! } }
            by[Part.Kind.DENSITY]?.let { l -> val s = l.sortedBy { Part.DENSITY[it.part.value] }; out += (s.find { Part.DENSITY[it.part.value]!! >= d.dpi } ?: s.last()).split!! }
            by[Part.Kind.LANG]?.filter { x -> d.langs.any { same(it, x.part.value) } }?.forEach { out += it.split!! }
            by[Part.Kind.FEATURE]?.forEach { out += it.split!! }; by[Part.Kind.OTHER]?.forEach { out += it.split!! }
        }
        return out
    }
    private val OLD = mapOf("iw" to "he", "in" to "id", "ji" to "yi", "tl" to "fil")
    fun same(a: String, b: String) = (OLD[a] ?: a) == (OLD[b] ?: b)

    fun sha256(f: File): String = f.inputStream().use { hash(it) }
    fun hash(i: InputStream): String { val md = MessageDigest.getInstance("SHA-256"); val b = ByteArray(1 shl 17); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) }; return md.digest().hex() }
    fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}
