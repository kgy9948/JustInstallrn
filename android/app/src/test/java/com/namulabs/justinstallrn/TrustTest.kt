package com.namulabs.justinstallrn

import com.namulabs.justinstallrn.core.*
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** 0.11.0: 확인 값 · 흉내 낸 이름 · 전에 본 서명 · 차이 · 이사 꾸러미 · 업데이트는 맞는 확인 값이 있을 때만 */
class TrustTest {
    private val a = "ab".repeat(32); private val b = "0123456789abcdef".repeat(4)
    @Test fun hashes() {
        assertEquals(listOf(a), Trust.hashes("SHA-256: " + a.uppercase())); assertEquals(listOf(a), Trust.hashes(a.chunked(2).joinToString(":"))); assertEquals(listOf(a, b), Trust.hashes("$a  app.apk\n$b  x")); assertEquals(emptyList<String>(), Trust.hashes("ab".repeat(20) + " 안녕")); assertEquals(emptyList<String>(), Trust.hashes("ab".repeat(40)))
        assertEquals(Trust.Match.FILE, Trust.match("x $a", a, setOf(b))); assertEquals(Trust.Match.SIGNER, Trust.match(b, a, setOf(b))); assertEquals(Trust.Match.OTHER, Trust.match("cd".repeat(32), a, setOf(b))); assertEquals(Trust.Match.NONE, Trust.match("확인", a, setOf(b)))
    }
    @Test fun twins() {
        val l = listOf(Trust.Who("com.bank.real", "Happy Pay", setOf("s1")), Trust.Who("com.memo", "메모", setOf("s2")))
        for (n in listOf("Happy Pay", "happy pay", "Hаppy Pаy", "Happy-Pay", "HAPPY PAY\u200B", "Happy  Pay!")) assertEquals(n, "com.bank.real", Trust.twin(n, "com.other", setOf("z"), l)?.pkg)
        assertEquals("com.memo", Trust.twin("메 모", "x.y", setOf("z"), l)?.pkg); assertNull("같은 사람", Trust.twin("Happy Pay", "com.bank.lite", setOf("s1"), l)); assertNull("같은 앱", Trust.twin("Happy Pay", "com.bank.real", setOf("z"), l)); assertNull(Trust.twin("Happy Play", "com.other", setOf("z"), l)); assertNull(Trust.twin("메모장", "x.y", setOf("z"), l))
        assertTrue(Trust.hidden("은행\u202Eabc")); assertTrue(Trust.hidden("a\u200Bb")); assertFalse(Trust.hidden("우리 은행 👨‍👩‍👧 (새 버전)"))
    }
    @Test fun seen() { val f = File.createTempFile("seen", "").also { it.delete() }; Trust.Seen(f).apply { add("a.b", setOf("1")); add("a.b", setOf("1", "2")); add("c.d", emptySet()) }; val s = Trust.Seen(f); assertEquals(setOf("1", "2"), s.of("a.b")); assertEquals(emptySet<String>(), s.of("c.d")); f.writeText("{깨짐"); assertEquals(emptySet<String>(), Trust.Seen(f).of("a.b")); f.delete() }
    private fun apk(perm: List<String>, target: Int = 34, debug: Boolean = false, comps: List<Comp> = emptyList(), size: Long = 1_000_000) = Apk(File("x"), "a.b", null, 1, "1", 26, target, null, debug, false, false, false, perm, comps, emptyList(), null, false, size)
    @Test fun diff() {
        val p = "android.permission."; val d = Trust.diff(Trust.Side(listOf(apk(listOf(p + "INTERNET", p + "VIBRATE"))), 34), Trust.Side(listOf(apk(listOf(p + "INTERNET", p + "READ_SMS"), 28, true, listOf(Comp("receiver", "a.b.Door", true)), 3_000_000)), 34)) { "$it" }; assertEquals(6, d.size); assertTrue(d[0].ko.contains("문자 읽기") && d[0].look); assertTrue(d.count { it.look } == 3); assertTrue(d.any { it.en.contains("Door") })
        assertEquals(0, Trust.diff(Trust.Side(listOf(apk(listOf(p + "CAMERA"))), 34), Trust.Side(listOf(apk(listOf(p + "CAMERA"))), 34)) { "" }.size)
    }

    private val dir = File.createTempFile("move", "").let { it.delete(); it.mkdirs(); it }
    private fun f(n: String, t: String) = File(dir, n).apply { parentFile!!.mkdirs(); writeText(t) }
    private fun app(pkg: String, vararg l: File, code: Long = 5) = Moving.App(pkg, "$code-" + Packs.sha256(l[0]).take(10), "이름 $pkg", code, "1.$code", "sig", false, l.mapIndexed { i, x -> Moving.Part(if (i == 0) "base.apk" else "split_0$i.apk", x.length(), Packs.sha256(x)) }) to l.toList()
    private fun make(vararg l: Pair<Moving.App, List<File>>) = ByteArrayOutputStream().also { Moving.write(it, 7L, l.toList(), listOf(Moving.Set_("세트", l.map { x -> x.first.ref })), "읽어 주세요") }.toByteArray()
    private class Got(val put: MutableMap<String, List<String>> = LinkedHashMap(), var rep: Moving.Report? = null)
    private fun read(z: ByteArray, has: Set<String> = emptySet(), check: (Moving.App) -> Say? = { null }): Got { val g = Got(); val t = File(dir, "tmp").apply { deleteRecursively(); mkdirs() }; g.rep = Moving.read(ByteArrayInputStream(z), t, { it.ref in has }, { a, _ -> check(a) }, { a, l -> g.put[a.pkg] = l.map { it.readText() } }, { it.ko }); return g }
    /** 꾸러미의 항목을 바꿔 다시 쌈 */
    private fun redo(z: ByteArray, edit: (String, ByteArray) -> Pair<String, ByteArray>?): ByteArray { val o = ByteArrayOutputStream(); ZipOutputStream(o).use { w -> ZipInputStream(ByteArrayInputStream(z)).use { r -> while (true) { val e = r.nextEntry ?: break; val (n, b) = edit(e.name, r.readBytes()) ?: continue; w.putNextEntry(ZipEntry(n)); w.write(b); w.closeEntry() } } }; return o.toByteArray() }
    @Test fun move() {
        val one = app("com.one", f("a", "하나 기본"), f("b", "하나 조각")); val two = app("com.two", f("c", "둘")); val z = make(one, two); val i = Moving.peek(ByteArrayInputStream(z)); assertEquals(listOf("com.one", "com.two"), i.apps.map { it.pkg }); assertEquals(2, i.sets[0].refs.size); assertEquals(7L, i.time)
        var g = read(z); assertEquals(mapOf("com.one" to listOf("하나 기본", "하나 조각"), "com.two" to listOf("둘")), g.put); assertEquals(0, g.rep!!.failed.size)
        g = read(z, setOf(one.first.ref)); assertEquals(setOf("com.two"), g.put.keys); assertEquals(listOf(one.first.ref), g.rep!!.had)
        g = read(z, check = { if (it.pkg == "com.one") Say("서명이 다름", "x") else null }); assertEquals(setOf("com.two"), g.put.keys); assertEquals("서명이 다름", g.rep!!.failed.single().second)
        // 깨진 파일 · 더 큰 파일 · 빠진 파일: 그 앱만 빠짐
        g = read(redo(z) { n, b -> n to if (n.endsWith("split_01.apk")) b.copyOf().also { it[0] = 1 } else b }); assertEquals(setOf("com.two"), g.put.keys); assertEquals(1, g.rep!!.failed.size); g = read(redo(z) { n, b -> n to if (n.contains("com.two")) b + ByteArray(5_000_000) else b }); assertEquals(setOf("com.one"), g.put.keys); g = read(redo(z) { n, b -> if (n.contains("com.two")) null else n to b }); assertEquals(setOf("com.one"), g.put.keys); assertEquals(1, g.rep!!.failed.size)
        // 목록에 없는 것은 그냥 지나침
        g = read(redo(z) { n, b -> (if (n == "README.txt") "apps/../../x.apk" else n) to b }); assertEquals(2, g.put.size); assertEquals(0, File(dir, "tmp").listFiles()!!.count { it.name.contains("x") })
    }
    @Test fun moveBad() {
        val z = make(app("com.one", f("a", "하나"))); fun bad(from: String, to: String) { val w = redo(z) { n, b -> n to if (n == "list.json") String(b).replace(from, to).toByteArray() else b }; assertThrows(from, Say::class.java) { read(w) } }
        bad("com.one", "../../evil"); bad("com.one", "com.one/../x"); bad("base.apk", "../base.apk"); bad("\"id\": \"5-", "\"id\": \"../5-"); bad("justinstallrn-move", "other"); bad("\"v\": 1", "\"v\": 2"); bad("\"size\": ", "\"size\": -"); assertThrows(Say::class.java) { read("아님".toByteArray()) }; assertThrows(Say::class.java) { read(redo(z) { n, b -> (if (n == "list.json") "x.json" else n) to b }) }
        assertThrows(Say::class.java) { val x = app("com.one", f("a", "하나")); f("a", "바뀜!"); Moving.write(ByteArrayOutputStream(), 1, listOf(x), emptyList(), "") }
    }
    @Test fun update() {
        val w = "https://github.com"; val u = "$w/kgy9948/JustInstallrn/releases/download/v1.2.3/JustInstallrn-1.2.3.apk"; assertTrue(UpdateCore.ours(u, w, "1.2.3")); for (x in listOf(u.replace("kgy9948", "other"), u.replace("github.com", "github.com.evil.io"), u.replace("JustInstallrn/rel", "Other/rel"), "$u?x", u.replace("v1.2.3", "v9"), "http" + u.substring(5))) assertFalse(x, UpdateCore.ours(x, w, "1.2.3"))
        val f = f("u.apk", "새 버전"); val sum = Packs.sha256(f); val r = Release("1.2.3", "", u, f.length(), ""); assertEquals(UpdateCore.Bad.NOSUM, UpdateCore.checkFile(f, r)); assertEquals(UpdateCore.Bad.HASH, UpdateCore.checkFile(f, r.copy(sha256 = a))); assertNull(UpdateCore.checkFile(f, r.copy(sha256 = sum)))
        val site = """{"generated":1,"repos":{"JustInstallrn":[{"tag_name":"v1.2.3","assets":[{"name":"JustInstallrn-1.2.3.apk","digest":"sha256:$sum","size":9}]}]}}"""; assertEquals(sum, UpdateCore.digest(site, "1.2.3")); assertEquals("", UpdateCore.digest(site, "1.2.4"))
    }
    @Test fun space() { assertEquals(Reasons.of("INSTALL_FAILED_INSUFFICIENT_STORAGE"), Reasons.of("Failed to free 520598857 on storage device at /data")) }
}
