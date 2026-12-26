// 설치하기 전에 바꾸기: 나뉜 조각 합치기 · 매니페스트와 리소스 고치기 · 정렬 · 서명.
// 실행 코드(dex · so)는 절대 고치지 않는다. 사용 확인 · 결제 · 광고 · 복제 방지를 건드리는 기능은 넣지 않는다.
package com.namulabs.justinstallrn.core

import com.android.apksig.ApkSigner
import com.reandroid.apk.ApkBundle
import com.reandroid.apk.ApkModule
import com.reandroid.archive.ByteInputSource
import com.reandroid.archive.FileInputSource
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock
import com.reandroid.arsc.chunk.xml.ResXmlDocument
import com.reandroid.arsc.chunk.xml.ResXmlElement
import com.reandroid.arsc.value.Entry
import com.reandroid.arsc.value.ResConfig
import com.reandroid.arsc.value.ValueType
import java.io.File
import java.util.zip.ZipEntry

/** 바꿀 것. null · 빈 값 = 그대로 */
data class Plan(
    val label: String? = null, val icon: ByteArray? = null, val pkg: String? = null, val code: Long? = null, val version: String? = null, val min: Int? = null, val target: Int? = null,
    val dropPermissions: Set<String> = emptySet(), val dropComps: Set<String> = emptySet(), val backup: Boolean? = null, val debuggable: Boolean? = null, val cleartext: Boolean? = null,
    /** 폰에 사용자가 넣은 인증서도 믿기 (자기 서버 · 디버깅용) */ val userCa: Boolean = false, val dropTestOnly: Boolean = false,
    val langs: Set<String>? = null, val dpi: Int? = null, val abis: Set<String>? = null, val assets: Map<String, File> = emptyMap(),
) {
    /** 합치기 · 새 서명 말고 바뀌는 것이 있는지 */
    val any get() = this != Plan()
}

object Edit {
    private const val LABEL = 0x01010001; private const val ICON = 0x01010002; private const val ROUND = 0x0101052c; private const val BACKUP = 0x01010280; private const val CLEAR = 0x010104ec; private const val NET = 0x01010527
    private const val TEST_ONLY = 0x01010272; private const val MAJOR = 0x01010576; private const val EXTRACT = 0x010104ea

    /** 시스템의 뼈대가 되는 앱은 바꾸지 않는다. 까닭 또는 null */
    fun refuse(a: Apk): Say? {
        val p = a.pkg; val core = p == "android" || (p.startsWith("com.android.") && p != "com.android.chrome") || p in setOf("com.google.android.gms", "com.google.android.gsf", "com.google.android.webview", "com.google.android.packageinstaller", "com.google.android.permissioncontroller", "com.google.android.ext.services", "com.google.android.trichromelibrary")
        return if (core || a.coreApp || a.sharedUser?.startsWith("android.uid.") == true) Say("Android 의 뼈대가 되는 앱이라 바꾸지 않습니다. 바꾼 채로 깔면 폰이 켜지지 않을 수 있습니다", "This app is part of Android itself, so JustInstallrn won't change it. A changed copy could stop the phone from starting") else null
    }
    fun check(plan: Plan): Say? = when {
        plan.pkg != null && (!Packs.NAME.matches(plan.pkg) || plan.pkg.length > 200) -> Say("패키지 이름은 com.example.app 처럼 영문 · 숫자 · 점으로, 점이 하나 넘게 있어야 합니다", "A package name looks like com.example.app: letters, digits and at least one dot")
        plan.pkg != null && (plan.pkg == "android" || plan.pkg.startsWith("com.android.") || plan.pkg.startsWith("com.google.android.")) -> Say("시스템 앱처럼 보이는 이름은 쓸 수 없습니다", "Names that look like system apps can't be used")
        plan.code != null && plan.code < 1 -> Say("버전 번호는 1 이상이어야 합니다", "The version number must be 1 or more")
        plan.min != null && plan.target != null && plan.min > plan.target -> Say("최소 Android 가 대상 Android 보다 높습니다", "The minimum Android is above the target")
        plan.assets.keys.any { it.isBlank() || it.startsWith("/") || it.split('/').any { x -> x == ".." || x == "." || x.isEmpty() } } -> Say("넣을 파일의 자리가 올바르지 않습니다", "The place for an added file isn't valid")
        else -> null
    }

    /** 끝나면 [out] 에 서명된 APK 하나. 알릴 것들을 돌려준다 */
    fun build(apks: List<Apk>, plan: Plan, key: SignKey, out: File, progress: (Float) -> Unit = {}): List<Pair<String, String>> {
        val base = apks.find { it.base } ?: throw Say("기본 APK 가 없어 바꿀 수 없습니다", "Can't change this: the base APK is missing")
        refuse(base)?.let { throw it }; check(plan)?.let { throw it }
        val notes = ArrayList<Pair<String, String>>(); val raw = File(out.path + ".raw"); val open = ArrayList<ApkModule>()
        try {
            val mods = (listOf(base) + apks.filter { !it.base }).map { a -> ApkModule.loadApkFile(a.file, if (a.base) "base" else a.split).apply { setLoadDefaultFramework(false) }.also { open += it } }; progress(.1f)
            val m = if (mods.size == 1) mods[0] else ApkBundle().apply { mods.forEach { addModule(it) } }.mergeModules().apply { setLoadDefaultFramework(false) }.also { open += it }; progress(.35f)
            val man = m.androidManifest ?: throw Say("앱의 안내 정보를 읽지 못했습니다", "Can't read the app's manifest")
            if (mods.size > 1) unsplit(man)
            manifest(m, man, plan, notes); progress(.45f)
            cut(m, plan); progress(.55f)
            plan.assets.forEach { (n, f) -> m.add(FileInputSource(f, "assets/$n")) }
            // 옛 서명 조각은 빼고, 꼭 그대로 담아야 하는 것(리소스 표 · 풀지 않는 라이브러리)은 압축하지 않음
            m.listInputSources().map { it.alias }.filter { SIG.matches(it) }.forEach { m.removeInputSource(it) }; m.apkSignatureBlock = null
            val stay = man.applicationElement?.searchAttributeByResourceId(EXTRACT)?.let { it.valueType == ValueType.BOOLEAN && !it.valueAsBoolean } ?: false
            m.listInputSources().forEach { s -> if (s.alias == "resources.arsc" || (stay && s.alias.startsWith("lib/") && s.alias.endsWith(".so"))) s.method = ZipEntry.STORED }
            m.tableBlock?.refresh(); man.refresh(); m.writeApk(raw); progress(.8f)
            sign(raw, out, key, plan.min ?: base.min); progress(.95f)
            val r = Signs.read(out); if (!r.ok || r.ids != setOf(key.id)) throw Say("만든 파일의 서명을 확인하지 못해 버렸습니다", "The finished file failed its signature check and was thrown away")
            val a = Packs.apk(out); if (a.pkg != (plan.pkg ?: base.pkg)) throw Say("만든 파일이 바라던 것과 달라 버렸습니다", "The finished file isn't what was asked for, so it was thrown away")
            progress(1f); return notes
        } catch (e: Throwable) { out.delete(); throw if (e is OutOfMemoryError) Say("이 앱은 이 폰의 메모리로 바꾸기에 너무 큽니다", "This app is too big to change with this phone's memory") else e }
        finally { raw.delete(); open.forEach { runCatching { it.close() } } }
    }
    private val SIG = Regex("""META-INF/(MANIFEST\.MF|[^/]+\.(SF|RSA|DSA|EC)|SIG-[^/]*)""", RegexOption.IGNORE_CASE)

    fun sign(src: File, dst: File, key: SignKey, min: Int) {
        val c = ApkSigner.SignerConfig.Builder("JUSTINST", key.key, listOf(key.cert)).build()
        ApkSigner.Builder(listOf(c)).setInputApk(src).setOutputApk(dst).setMinSdkVersion(min.coerceIn(1, 28)).setV1SigningEnabled(true).setV2SigningEnabled(true).setV3SigningEnabled(true).setV4SigningEnabled(false)
            .setAlignmentPreserved(false).setLibraryPageAlignmentBytes(16384).setCreatedBy("JustInstallrn").build().sign()
    }

    private fun ResXmlElement.kids(): List<ResXmlElement> = getElements().asSequence().map { it as ResXmlElement }.toList()
    private fun ResXmlElement.str(name: String) = searchAttributeByName(name)?.valueAsString
    private fun ResXmlElement.bool(name: String, id: Int, v: Boolean) { getOrCreateAndroidAttribute(name, id).setValueAsBoolean(v) }
    private fun ResXmlElement.dropAll(p: (ResXmlElement) -> Boolean): Int { val l = kids().filter(p); l.forEach { remove(it) }; return l.size }
    private fun launcher(e: ResXmlElement) = e.kids().any { f -> f.name == "intent-filter" && f.kids().any { it.str("name") == "android.intent.category.LAUNCHER" || it.str("name") == "android.intent.category.LEANBACK_LAUNCHER" } }

    /** 합친 뒤에는 '조각이 더 있어야 함' 표시가 남으면 설치되지 않음 */
    private fun unsplit(man: AndroidManifestBlock) {
        val root = man.manifestElement; val app = man.applicationElement ?: return; val names = setOf("isSplitRequired", "requiredSplitTypes", "splitTypes", "isFeatureSplit", "isolatedSplits", "split", "configForSplit")
        root.removeAttributeIf { it.name in names }; app.removeAttributeIf { it.name in names }; for (c in app.kids()) c.removeAttributeIf { it.name == "splitName" }
        app.dropAll { it.name == "meta-data" && (it.str("name") == "com.android.vending.splits.required" || it.str("name") == "com.android.vending.splits" || it.str("name") == "com.android.stamp.type" || it.str("name") == "com.android.stamp.source") }
    }

    private fun manifest(m: ApkModule, man: AndroidManifestBlock, p: Plan, notes: MutableList<Pair<String, String>>) {
        val root = man.manifestElement; val app = man.getOrCreateApplicationElement(); val old = man.packageName
        // 지울 부품은 옛 이름으로 골랐으므로 먼저
        if (p.dropPermissions.isNotEmpty()) root.dropAll { it.name.startsWith("uses-permission") && it.str("name") in p.dropPermissions }
        if (p.dropComps.isNotEmpty()) app.dropAll { it.name in Packs.COMPS && it.str("name")?.let { n -> Packs.full(old, n) } in p.dropComps }
        app.dropAll { it.name == "activity-alias" && it.str("targetActivity")?.let { n -> Packs.full(old, n) } in p.dropComps }
        p.code?.let { c -> man.setVersionCode((c and 0xFFFFFFFFL).toInt()); val hi = (c ushr 32).toInt(); root.removeAttributesWithId(MAJOR); if (hi != 0) root.getOrCreateAndroidAttribute("versionCodeMajor", MAJOR).setTypeAndData(ValueType.DEC, hi) }
        p.version?.let { man.setVersionName(it) }; p.min?.let { man.setMinSdkVersion(it) }; p.target?.let { man.setTargetSdkVersion(it) }
        p.backup?.let { app.bool("allowBackup", BACKUP, it) }; p.debuggable?.let { man.setDebuggable(it) }; if (p.dropTestOnly) app.removeAttributesWithId(TEST_ONLY)
        val doors = app.kids().filter { (it.name == "activity" || it.name == "activity-alias") && launcher(it) }
        p.label?.let { l -> app.getOrCreateAndroidAttribute("label", LABEL).setValueAsString(l); doors.forEach { d -> d.removeAttributesWithId(LABEL) } }
        p.icon?.let { png ->
            val id = addRes(m, "mipmap", "justinstallrn_icon", "-xxxhdpi", "res/justinstallrn_icon.png", png)
            app.getOrCreateAndroidAttribute("icon", ICON).setTypeAndData(ValueType.REFERENCE, id); if (app.searchAttributeByResourceId(ROUND) != null) app.getOrCreateAndroidAttribute("roundIcon", ROUND).setTypeAndData(ValueType.REFERENCE, id)
            doors.forEach { d -> d.removeAttributesWithId(ICON); d.removeAttributesWithId(ROUND) }
        }
        if (p.cleartext != null || p.userCa) {
            val own = app.searchAttributeByResourceId(NET) != null; val clear = p.cleartext ?: (app.searchAttributeByResourceId(CLEAR)?.takeIf { it.valueType == ValueType.BOOLEAN }?.valueAsBoolean ?: false)
            app.bool("usesCleartextTraffic", CLEAR, clear)
            // 앱이 자기 규칙을 갖고 있으면 위의 값은 무시되므로 규칙을 새로 써 넣음
            if (own || p.userCa) {
                val x = ResXmlDocument(); val c = x.newElement("network-security-config") as ResXmlElement; val b = c.newElement("base-config") as ResXmlElement
                b.createAttribute("cleartextTrafficPermitted", 0).setValueAsString(clear.toString()); val t = b.newElement("trust-anchors") as ResXmlElement
                for (s in if (p.userCa) listOf("system", "user") else listOf("system")) (t.newElement("certificates") as ResXmlElement).createAttribute("src", 0).setValueAsString(s)
                x.refreshFull(); val id = addRes(m, "xml", "justinstallrn_net", "", "res/justinstallrn_net.xml", x.bytes)
                app.getOrCreateAndroidAttribute("networkSecurityConfig", NET).setTypeAndData(ValueType.REFERENCE, id)
                if (own) notes += "앱이 갖고 있던 네트워크 규칙을 새 규칙으로 바꿨습니다" to "The app's own network rules were replaced"
            }
        }
        if (p.pkg != null && p.pkg != old) rename(m, man, old, p.pkg, notes)
    }

    private fun addRes(m: ApkModule, type: String, name: String, config: String, path: String, data: ByteArray): Int {
        m.ensureTableBlock(); val t = m.tableBlock; val pk = t.packages.asSequence().maxByOrNull { x -> if (x.id == 0x7f) 1 else 0 } ?: t.newPackage(0x7f, m.packageName)
        val e = pk.getOrCreate(config, type, name); e.setValueAsString(path); m.add(ByteInputSource(data, path)); return e.resourceId
    }

    /** 패키지 이름 바꾸기 (원래 앱 옆에 따로 깔기): 겹치면 설치가 거절되는 이름들을 함께 바꾼다 */
    private fun rename(m: ApkModule, man: AndroidManifestBlock, old: String, new: String, notes: MutableList<Pair<String, String>>) {
        val root = man.manifestElement; val app = man.applicationElement
        val cls = setOf("name", "targetActivity", "parentActivityName", "manageSpaceActivity", "backupAgent", "appComponentFactory", "zygotePreloadName")
        for (e in listOf(app) + app.kids().filter { it.name in Packs.COMPS } + root.kids().filter { it.name == "instrumentation" }) for (n in cls) e.searchAttributeByName(n)?.takeIf { it.valueType == ValueType.STRING }?.let { a -> val v = a.valueAsString ?: return@let; val f = Packs.full(old, v); if (f != v) a.setValueAsString(f) }
        fun swap(v: String) = if (v == old) new else if (v.startsWith("$old.")) new + v.substring(old.length) else null
        // 앱이 스스로 만든 권한 이름
        val made = root.kids().filter { it.name in setOf("permission", "permission-group", "permission-tree") }.mapNotNull { it.str("name") }.associateWith { swap(it) ?: "$new.$it" }
        if (made.isNotEmpty()) for (e in listOf(root) + root.kids() + app.kids() + app.kids().flatMap { it.kids() }) for (n in listOf("name", "permission", "readPermission", "writePermission", "permissionGroup")) {
            if (n == "name" && e.name !in setOf("permission", "permission-group", "permission-tree", "uses-permission", "uses-permission-sdk-23")) continue
            e.searchAttributeByName(n)?.takeIf { it.valueType == ValueType.STRING }?.let { a -> made[a.valueAsString]?.let { a.setValueAsString(it) } }
        }
        var odd = 0
        for (e in app.kids()) {
            if (e.name == "provider") e.searchAttributeByName("authorities")?.let { a ->
                val v = if (a.valueType == ValueType.REFERENCE) m.tableBlock?.getResource(a.data)?.get()?.valueAsString else a.valueAsString; if (v == null) return@let
                a.setValueAsString(v.split(';').filter { it.isNotBlank() }.joinToString(";") { x -> swap(x) ?: if (old in x) x.replace(old, new) else { odd++; "$new.$x" } })
            }
            for (n in listOf("taskAffinity", "process")) e.searchAttributeByName(n)?.takeIf { it.valueType == ValueType.STRING }?.let { a -> a.valueAsString?.let(::swap)?.let { a.setValueAsString(it) } }
        }
        for (n in listOf("taskAffinity", "process")) app.searchAttributeByName(n)?.takeIf { it.valueType == ValueType.STRING }?.let { a -> a.valueAsString?.let(::swap)?.let { a.setValueAsString(it) } }
        root.kids().filter { it.name == "instrumentation" }.forEach { i -> i.searchAttributeByName("targetPackage")?.let { a -> a.valueAsString?.let(::swap)?.let { a.setValueAsString(it) } } }
        if (root.removeAttributeIf { it.name in setOf("sharedUserId", "sharedUserLabel", "sharedUserMaxSdkVersion") }) notes += "다른 앱과 저장 공간을 함께 쓰던 연결(sharedUserId)은 끊었습니다" to "The link that shared storage with sibling apps (sharedUserId) was cut"
        if (odd > 0) notes += "이름이 겹치는 내부 창구 ${odd}개의 이름을 바꿨습니다. 앱이 옛 이름을 직접 부르면 그 기능은 안 될 수 있습니다" to "Renamed $odd internal providers that would clash. Features that call the old names may fail"
        man.setPackageName(new); m.tableBlock?.packages?.asSequence()?.filter { it.name == old }?.forEach { it.setName(new) }
    }

    /** 쓰지 않는 언어 · 화면 밀도 · 기계어 라이브러리 덜어 내기. 다른 데 없는 자료는 남겨 둔다 */
    private fun cut(m: ApkModule, p: Plan) {
        p.abis?.let { keep -> val has = m.listInputSources().mapNotNull { s -> s.alias.takeIf { it.startsWith("lib/") }?.split('/')?.getOrNull(1) }.toSet(); if (has.any { it in keep }) (has - keep).forEach { a -> m.listInputSources().map { it.alias }.filter { it.startsWith("lib/$a/") }.forEach { m.removeInputSource(it) } } }
        if (p.langs == null && p.dpi == null) return
        val t = m.tableBlock ?: return; val files = m.listResFiles(); val gone = HashSet<Entry>()
        for (pk in t.packages.asSequence().toList()) for (pair in pk.listSpecTypePairs()) {
            val blocks = pair.typeBlocks.asSequence().toList()
            if (p.langs != null) {
                val drop = blocks.filter { b -> b.resConfig.language.let { l -> !l.isNullOrEmpty() && p.langs.none { Packs.same(it, l) } } }; val stay = blocks - drop.toSet()
                for (b in drop) for (e in b.listEntries(true)) if (stay.any { s -> s.getEntry(e.id)?.isNull == false }) gone += e
            }
            if (p.dpi != null) for (g in blocks.filter { it.resConfig.densityValue.let { d -> d != 0 && d < 0xfff0 } }.groupBy { plain(it.resConfig) }.values.filter { it.size > 1 }) {
                val s = g.sortedBy { it.resConfig.densityValue }; val ids = s.flatMap { b -> b.listEntries(true).map { it.id } }.toSet()
                for (id in ids) { val l = s.mapNotNull { b -> b.getEntry(id)?.takeIf { !it.isNull }?.let { b.resConfig.densityValue to it } }; val best = l.find { it.first >= p.dpi } ?: l.last(); l.forEach { if (it !== best) gone += it.second } }
            }
        }
        if (gone.isEmpty()) return
        files.filter { f -> f.entryList.isNotEmpty() && f.entryList.all { it in gone } }.forEach { m.removeInputSource(it.filePath) }
        gone.forEach { it.setNull(true) }; t.packages.asSequence().forEach { pk -> pk.listSpecTypePairs().forEach { it.removeEmptyTypeBlocks() } }
    }
    private fun plain(c: ResConfig) = c.qualifiers.split('-').filter { it !in Part.DENSITY && !it.endsWith("dpi") }.joinToString("-")
}
