package com.namulabs.justinstallrn

import com.namulabs.justinstallrn.core.*
import com.reandroid.apk.ApkModule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class CoreTest {
    @Test fun reasonsWithoutCode() {
        val low = Reasons.of("INSTALL_FAILED_INSUFFICIENT_STORAGE")
        for (r in listOf("Failed to allocate 45795 because only 0 allocatable", "Requested internal only, but not enough space", "write failed: ENOSPC (No space left on device)")) assertEquals(low, Reasons.of(r))
        assertTrue("odd thing" in Reasons.of("Failure [odd thing]\nmore").first); assertEquals("Android 가 설치를 거절했습니다", Reasons.of("").first)
    }
    @get:Rule val tmp = TemporaryFolder()
    private fun res(n: String) = File(javaClass.classLoader!!.getResource(n)!!.toURI())
    private val phone = Device(35, listOf("arm64-v8a", "armeabi-v7a"), 420, listOf("ko", "en"))
    private val key by lazy { SignKey.create("Test key") }
    private fun split() = Packs.open(listOf(res("demo-2.0.apks")), tmp.newFolder(), 35).single()
    private fun fails(ko: String, a: () -> Unit) { try { a() } catch (e: Say) { assertTrue(e.ko, ko in e.ko); return }; fail("no error: $ko") }

    @Test fun readsApk() {
        val a = Packs.apk(res("demo-1.0.apk"))
        assertEquals("com.namulabs.demo", a.pkg); assertEquals(1L, a.code); assertEquals("1.0", a.version); assertEquals(26, a.min); assertEquals(35, a.target); assertTrue(a.base); assertFalse(a.testOnly)
        assertEquals(setOf("arm64-v8a", "x86_64"), a.abis.toSet()); assertTrue("android.permission.CAMERA" in a.permissions)
        assertEquals("com.namulabs.demo.DemoProvider", a.comps.single { it.kind == "provider" }.name); assertTrue(Packs.apk(res("demo-test.apk")).testOnly)
    }
    @Test fun readsBundleAndPicksParts() {
        val p = split(); assertEquals(7, p.apks.size); assertNotNull(p.base)
        assertEquals(setOf("config.arm64_v8a", "config.xxhdpi", "config.ko"), Packs.suggest(p, phone))
        assertEquals(setOf("config.x86_64", "config.hdpi", "config.fr"), Packs.suggest(p, Device(35, listOf("x86_64"), 160, listOf("fr"))))
        assertEquals(4, p.chosen(Packs.suggest(p, phone)).size)
    }
    @Test fun classifiesParts() {
        fun k(s: String) = Part.of(s).let { "${it.kind} ${it.value} ${it.of}".trim() }
        assertEquals("ABI arm64-v8a", k("config.arm64_v8a")); assertEquals("LANG zh", k("config.zh_rTW")); assertEquals("LANG sr", k("config.b+sr+Latn")); assertEquals("DENSITY tvdpi", k("config.tvdpi"))
        assertEquals("FEATURE maps maps", k("maps")); assertEquals("LANG en maps", k("maps.config.en")); assertEquals("OTHER astc", k("config.astc"))
    }
    @Test fun xapkWithObb() {
        val f = tmp.newFile("x.xapk"); ZipOutputStream(f.outputStream()).use { z ->
            z.putNextEntry(ZipEntry("com.namulabs.demo.apk")); res("demo-1.0.apk").inputStream().use { it.copyTo(z) }; z.closeEntry()
            z.putNextEntry(ZipEntry("Android/obb/com.namulabs.demo/main.1.com.namulabs.demo.obb")); z.write("data".toByteArray()); z.closeEntry()
            z.putNextEntry(ZipEntry("Android/obb/../../../x/main.1.nodots.obb")); z.write(1); z.closeEntry() }
        val p = Packs.open(listOf(f), tmp.newFolder(), 35).single(); assertEquals("data", p.obbs.single().open().reader().readText())
    }
    @Test fun severalFilesAreGrouped() {
        val l = Packs.open(listOf(res("demo-1.0.apk"), res("demo-2.0.apks")), tmp.newFolder(), 35); assertEquals(1, l.size); assertEquals(2L, l[0].main.code); assertEquals(1, l[0].notes.size)
    }
    @Test fun badFiles() {
        val f = tmp.newFile("a.apk").apply { writeText("hello") }; fails("깨졌습니다") { Packs.open(listOf(f), tmp.newFolder(), 35) }
        val z = tmp.newFile("b.zip"); ZipOutputStream(z.outputStream()).use { it.putNextEntry(ZipEntry("x.txt")) }; fails("앱 파일이 없습니다") { Packs.open(listOf(z), tmp.newFolder(), 35) }
        val c = tmp.newFile("c.apk"); ZipOutputStream(c.outputStream()).use { it.putNextEntry(ZipEntry("AndroidManifest.xml")); it.write(ByteArray(40) { 7 }) }; fails("읽지 못했습니다") { Packs.open(listOf(c), tmp.newFolder(), 35) }
    }
    @Test fun signers() {
        val a = Signs.read(res("demo-1.0.apk")); val b = Signs.read(res("demo-2.0.apk")); val c = Signs.read(res("demo-2.0-other.apk"))
        assertTrue(a.ok && b.ok && c.ok); assertEquals(a.ids, b.ids); assertNotEquals(a.ids, c.ids)
        val d = tmp.newFile("d.apk"); val bytes = res("demo-1.0.apk").readBytes(); bytes[200] = (bytes[200] + 1).toByte(); d.writeBytes(bytes); assertFalse(Signs.read(d).ok)
    }
    @Test fun keyRoundTrip() {
        val pw = "p w".toCharArray(); val k = SignKey.import(key.export(pw), pw); assertEquals(key.id, k.id); assertArrayEquals(key.key.encoded, k.key.encoded); key.cert.verify(key.cert.publicKey); key.cert.checkValidity()
        fails("암호") { SignKey.import(key.export(pw), "no".toCharArray()) }
    }

    private fun build(apks: List<Apk>, plan: Plan): File { val o = File(tmp.newFolder(), "out.apk"); Edit.build(apks, plan, key, o); return o }
    private fun names(f: File) = ZipFile(f).use { z -> z.entries().toList().map { it.name }.toSet() }

    @Test fun mergesSplits() {
        val o = build(split().apks, Plan()); val a = Packs.apk(o); assertNull(a.split); assertFalse(a.needsSplits); assertEquals(setOf("arm64-v8a", "x86_64"), a.abis.toSet())
        ApkModule.loadApkFile(o).use { m -> assertEquals(setOf("Hello", "안녕", "Bonjour"), m.tableBlock.pickOne().getResource("string", "hello").iterator().asSequence().map { it.valueAsString }.toSet()) }
        assertEquals(setOf(key.id), Signs.read(o).ids); assertTrue(Signs.read(o, 21).schemes.containsAll(listOf("v1", "v2")) && "v3" in Signs.read(o).schemes); assertTrue("META-INF/JUSTINST.RSA" in names(o))
        ZipFile(o).use { z -> assertEquals(ZipEntry.STORED, z.getEntry("resources.arsc").method); assertEquals(ZipEntry.STORED, z.getEntry("lib/arm64-v8a/libdemo.so").method) }
        System.getenv("KEEP_OUT")?.let { o.copyTo(File(it, "merged.apk"), true) }
    }
    @Test fun editsEverything() {
        val add = tmp.newFile("added.txt").apply { writeText("added!") }; val png = ByteArray(90) { it.toByte() }
        val o = build(listOf(Packs.apk(res("demo-1.0.apk"))), Plan(label = "내 데모", icon = res("icon.png").readBytes(), pkg = "com.namulabs.demo.two", code = 77, version = "7.7-내것", min = 28, target = 34, dropPermissions = setOf("android.permission.CAMERA"), dropComps = setOf("com.namulabs.demo.BootReceiver"),
            backup = true, debuggable = true, cleartext = true, userCa = true, langs = setOf("ko"), dpi = 480, abis = setOf("arm64-v8a"), assets = mapOf("added.txt" to add)))
        val a = Packs.apk(o); assertEquals("com.namulabs.demo.two", a.pkg); assertEquals(77L, a.code); assertEquals("7.7-내것", a.version); assertEquals(28, a.min); assertEquals(34, a.target); assertEquals("내 데모", a.label); assertTrue(a.debuggable)
        assertFalse("android.permission.CAMERA" in a.permissions); assertTrue("com.namulabs.demo.two.PRIVATE" in a.permissions); assertEquals(listOf("arm64-v8a"), a.abis)
        assertEquals(setOf("com.namulabs.demo.MainActivity", "com.namulabs.demo.DemoProvider"), a.comps.map { it.name }.toSet())
        val n = names(o); assertTrue("assets/added.txt" in n && "res/justinstallrn_net.xml" in n && "res/justinstallrn_icon.png" in n)
        ApkModule.loadApkFile(o).use { m ->
            assertEquals(setOf("Hello", "안녕"), m.tableBlock.pickOne().getResource("string", "hello").iterator().asSequence().map { it.valueAsString }.toSet()); assertEquals(1, m.tableBlock.pickOne().getResource("drawable", "ic").iterator().asSequence().count { !it.isNull })
            val pr = m.androidManifest.applicationElement.getElement("provider"); assertEquals("com.namulabs.demo.two.files;com.namulabs.demo.two.odd.authority", pr.searchAttributeByName("authorities").valueAsString)
            assertEquals("com.namulabs.demo.DemoApp", m.androidManifest.applicationElement.searchAttributeByName("name").valueAsString)
        }
        System.getenv("KEEP_OUT")?.let { o.copyTo(File(it, "edited.apk"), true) }; assertEquals(90, png.size)
    }
    @Test fun resignOnlyKeepsContent() {
        val src = res("demo-2.0.apk"); val o = build(listOf(Packs.apk(src)), Plan()); val x = ZipFile(src); val y = ZipFile(o)
        x.entries().toList().filter { it.name == "classes.dex" || it.name.startsWith("res/") || it.name.startsWith("lib/") }.forEach { e -> assertArrayEquals(e.name, x.getInputStream(e).readBytes(), y.getInputStream(y.getEntry(e.name)).readBytes()) }; x.close(); y.close()
    }
    @Test fun testOnlyCanBeDropped() { assertFalse(Packs.apk(build(listOf(Packs.apk(res("demo-test.apk"))), Plan(dropTestOnly = true))).testOnly) }
    @Test fun refuses() {
        val a = Packs.apk(res("demo-1.0.apk")); fun like(p: String, shared: String? = null) = Apk(a.file, p, null, 1, "", 26, 35, null, false, false, false, false, emptyList(), emptyList(), emptyList(), shared, false)
        assertNotNull(Edit.refuse(like("com.android.systemui"))); assertNotNull(Edit.refuse(like("com.google.android.gms"))); assertNotNull(Edit.refuse(like("a.b", "android.uid.system"))); assertNull(Edit.refuse(a))
        assertNotNull(Edit.check(Plan(pkg = "nodots"))); assertNotNull(Edit.check(Plan(pkg = "com.android.fake"))); assertNotNull(Edit.check(Plan(assets = mapOf("../x" to a.file)))); assertNull(Edit.check(Plan(pkg = "a.b1", assets = mapOf("d/x.txt" to a.file))))
    }

    @Test fun preflight() {
        val p = Packs.open(listOf(res("demo-1.0.apk")), tmp.newFolder(), 35).single(); val s = Signs.read(p.main.file).ids; val now = Now(2, "2.0", s, false, false, 35)
        fun fixes(n: Now?, w: Way, o: Opts = Opts(), sg: Set<String> = s, d: Device = phone) = Preflight.check(p, emptySet(), n, sg, true, d, w, o).filter { it.level == Issue.Level.STOP }.map { it.fix }
        assertEquals(emptyList<Any>(), fixes(null, Way.NORMAL)); assertEquals(listOf(Issue.Fix.FRESH), fixes(now, Way.NORMAL)); assertEquals(listOf(Issue.Fix.DOWNGRADE), fixes(now, Way.ADB)); assertEquals(emptyList<Any>(), fixes(now, Way.ADB, Opts(downgrade = true)))
        assertEquals(emptyList<Any>(), fixes(now, Way.NORMAL, Opts(fresh = true))); assertEquals(listOf(Issue.Fix.FRESH), fixes(Now(1, "1", setOf("x"), false, false, 35), Way.NORMAL)); assertEquals(1, fixes(null, Way.NORMAL, d = Device(25, listOf("x86"), 160, emptyList())).size.coerceAtMost(1))
    }
    @Test fun flags() {
        assertEquals("-r --install-reason 4 --user 0", Options.flags(Opts(), 35).joinToString(" "))
        assertEquals("-r -d -t -g --bypass-low-target-sdk-block -i com.a.b --user 0", Options.flags(Opts(downgrade = true, test = true, grantAll = true, oldTarget = true, installer = "com.a.b", reason = 0), 34).joinToString(" "))
        assertFalse("--bypass-low-target-sdk-block" in Options.flags(Opts(oldTarget = true), 33)); assertFalse("-i" in Options.flags(Opts(installer = "x; rm -rf /"), 35))
        assertNotNull(Options.blocked(Opt.DOWNGRADE, Way.NORMAL, 35)); assertNull(Options.blocked(Opt.DOWNGRADE, Way.ADB, 35)); assertNotNull(Options.blocked(Opt.OLD_TARGET, Way.ROOT, 33)); assertEquals("16", Options.name(36))
    }
    @Test fun reasons() { assertTrue("서명이 다릅니다" in Reasons.of("Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE: x]").first); assertEquals("INSTALL_FAILED_VERSION_DOWNGRADE", Reasons.code("Failure [INSTALL_FAILED_VERSION_DOWNGRADE: Downgrade detected]")) }
}
