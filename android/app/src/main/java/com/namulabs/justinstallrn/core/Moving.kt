// 이사 꾸러미: 보관함의 앱과 설치 세트를 파일 하나(zip)로. 컴퓨터에서도 그냥 열리고, 새 폰에서는 파일마다 확인 값과 서명을 견준 뒤에만 보관함에 넣음
//   list.json (맨 앞) · README.txt · apps/<패키지>/<번호>/<파일>.apk
package com.namulabs.justinstallrn.core

import com.namulabs.justinstallrn.core.Packs.hex
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object Moving {
    const val MARK = "justinstallrn-move"
    class Part(val name: String, val size: Long, val sha: String)
    class App(val pkg: String, val id: String, val label: String, val code: Long, val version: String, val signer: String, val pinned: Boolean, val files: List<Part>) { val ref get() = "$pkg/$id"; val size get() = files.sumOf { it.size } }
    class Set_(val name: String, val refs: List<String>)
    class Info(val time: Long, val apps: List<App>, val sets: List<Set_>) { val size get() = apps.sumOf { it.size } }
    private val ID = Regex("""\d{1,19}-[0-9a-f]{10}"""); private val FILE = Regex("""[A-Za-z0-9_][A-Za-z0-9._-]{0,120}\.apk"""); private val SHA = Regex("[0-9a-f]{64}")
    private val bad get() = Say("JustInstallrn 이사 꾸러미가 아니거나 깨졌습니다", "Not a JustInstallrn moving bundle, or it is damaged")

    /** 파일을 읽으며 해시. [also] 에 쓰고, [max] 를 넘으면 오류 */
    fun copy(i: InputStream, also: OutputStream?, max: Long = Long.MAX_VALUE, on: (Int) -> Unit = {}): Pair<Long, String> { val md = MessageDigest.getInstance("SHA-256"); val b = ByteArray(1 shl 17); var n = 0L; while (true) { val k = i.read(b); if (k < 0) break; n += k; if (n > max) throw bad; md.update(b, 0, k); also?.write(b, 0, k); on(k) }; return n to md.digest().hex() }

    /** 만들기. files = 앱마다 (적을 것, 파일들). 적힌 확인 값과 다른 파일이 있으면 멈춤 */
    fun write(out: OutputStream, time: Long, apps: List<Pair<App, List<File>>>, sets: List<Set_>, readme: String, stop: () -> Boolean = { false }, progress: (Float) -> Unit = {}) {
        val total = apps.sumOf { it.first.size }.coerceAtLeast(1); var done = 0L; ZipOutputStream(out.buffered(1 shl 17)).use { z ->
            z.setLevel(0); z.putNextEntry(ZipEntry("list.json")); z.write(json(Info(time, apps.map { it.first }, sets)).toByteArray()); z.closeEntry(); z.putNextEntry(ZipEntry("README.txt")); z.write(readme.toByteArray()); z.closeEntry()
            for ((a, l) in apps) l.forEachIndexed { k, f -> z.putNextEntry(ZipEntry("apps/${a.ref}/${a.files[k].name}")); val (n, sha) = f.inputStream().use { i -> copy(i, z) { done += it; if (stop()) throw Say("그만두었습니다", "Stopped"); progress(done / total.toFloat()) } }; if (n != a.files[k].size || sha != a.files[k].sha) throw Say("보관한 파일이 깨졌습니다: ${a.label}. '보관함 점검'으로 확인해 주세요", "A kept file is damaged: ${a.label}. Run 'Check the vault'"); z.closeEntry() }
        }
    }
    private fun json(i: Info): String { val l = JSONArray(); i.apps.forEach { a -> val fs = JSONArray(); a.files.forEach { fs.put(JSONObject().put("name", it.name).put("size", it.size).put("sha256", it.sha)) }; l.put(JSONObject().put("package", a.pkg).put("id", a.id).put("label", a.label).put("code", a.code).put("version", a.version).put("signer", a.signer).put("pinned", a.pinned).put("files", fs)) }
        val s = JSONArray(); i.sets.forEach { s.put(JSONObject().put("name", it.name).put("refs", JSONArray(it.refs))) }; return JSONObject().put("kind", MARK).put("v", 1).put("time", i.time).put("apps", l).put("sets", s).toString(1) }

    /** 목록 읽기: 이름은 모두 정해진 모양만 받음 (다른 곳에 쓰려는 꾸러미를 막음) */
    fun info(text: String): Info = try {
        val o = JSONObject(text); if (o.optString("kind") != MARK) throw bad; if (o.optInt("v") != 1) throw Say("더 새로운 JustInstallrn 으로 만든 꾸러미입니다. 앱을 업데이트한 뒤 열어 주세요", "Made by a newer JustInstallrn. Update the app, then open it"); val seen = HashSet<String>(); val l = o.getJSONArray("apps"); if (l.length() > 5000) throw bad
        val apps = (0 until l.length()).map { k -> l.getJSONObject(k).run { val f = getJSONArray("files"); val a = App(getString("package"), getString("id"), optString("label").take(200), getLong("code"), optString("version").take(100), getString("signer"), optBoolean("pinned"), (0 until f.length()).map { x -> f.getJSONObject(x).run { Part(getString("name"), getLong("size"), getString("sha256")) } })
            if (!Packs.NAME.matches(a.pkg) || a.pkg.length > 255 || !ID.matches(a.id) || a.files.isEmpty() || a.files.size > 500 || a.files[0].name != "base.apk" || a.files.map { it.name }.toSet().size != a.files.size || a.files.any { !FILE.matches(it.name) || !SHA.matches(it.sha) || it.size <= 0 || it.size > 1L shl 34 } || !seen.add(a.ref)) throw bad; a } }
        val s = o.optJSONArray("sets") ?: JSONArray(); Info(o.optLong("time"), apps, (0 until minOf(s.length(), 200)).map { k -> s.getJSONObject(k).let { x -> val r = x.getJSONArray("refs"); Set_(x.getString("name").take(40), (0 until r.length()).map { r.getString(it) }.filter { it in seen }) } }.filter { it.refs.isNotEmpty() && it.name.isNotBlank() })
    } catch (e: Say) { throw e } catch (e: Exception) { throw bad }
    private fun first(z: ZipInputStream): Info { val e = z.nextEntry ?: throw bad; if (e.name != "list.json") throw bad; val o = java.io.ByteArrayOutputStream(); copy(z, o, 8L shl 20); return info(o.toString("UTF-8")) }
    /** 목록만 (맨 앞에 있어 바로 읽힘) */
    fun peek(i: InputStream): Info = ZipInputStream(i.buffered()).use { first(it) }

    class Report(val added: List<String>, val had: List<String>, val failed: List<Pair<String, String>>)
    /** 넣기. 앱 하나의 파일이 모두 맞고 [check] 를 지나야 [put]. 하나가 깨졌어도 나머지는 계속. tmp = 이 일에만 쓰는 빈 폴더 */
    fun read(i: InputStream, tmp: File, has: (App) -> Boolean, check: (App, List<File>) -> Say?, put: (App, List<File>) -> Unit, say: (Say) -> String, stop: () -> Boolean = { false }, progress: (Float, String) -> Unit = { _, _ -> }): Report {
        val added = ArrayList<String>(); val had = ArrayList<String>(); val failed = ArrayList<Pair<String, String>>(); ZipInputStream(i.buffered(1 shl 17)).use { z ->
            val info = first(z); val want = HashMap<String, Pair<App, Int>>(); val got = HashMap<String, Array<File?>>(); val dead = HashSet<String>(); val total = info.size.coerceAtLeast(1); var done = 0L; val skip = HashSet<String>()
            for (a in info.apps) { if (has(a)) { skip += a.ref; had += a.ref } else got[a.ref] = arrayOfNulls(a.files.size); a.files.forEachIndexed { k, f -> want["apps/${a.ref}/${f.name}"] = a to k } }
            fun fail(a: App, s: Say) { if (dead.add(a.ref)) failed += a.label to say(s); got.remove(a.ref)?.forEach { it?.delete() } }; var n = 0
            while (true) {
                if (stop()) throw Say("그만두었습니다", "Stopped"); val e = z.nextEntry ?: break; val (a, k) = want.remove(e.name) ?: continue; if (a.ref in skip || a.ref in dead) { done += a.files[k].size; progress(done / total.toFloat(), a.label); continue }; val f = File(tmp, "${n++}.apk"); val p = a.files[k]
                val r = try { f.outputStream().use { o -> copy(z, o, p.size) { done += it; if (stop()) throw Say("그만두었습니다", "Stopped"); progress(done / total.toFloat(), a.label) }.also { _ -> o.fd.sync() } } } catch (x: Say) { f.delete(); if (stop()) throw x; null }
                if (r == null || r.first != p.size || r.second != p.sha) { f.delete(); fail(a, Say("파일이 깨졌습니다 (확인 값이 다름)", "The file is damaged (checksum differs)")); continue }; val s = got.getValue(a.ref); s[k] = f
                if (s.all { it != null }) { val l = s.map { it!! }; val w = check(a, l); if (w != null) fail(a, w) else try { put(a, l); added += a.ref; got.remove(a.ref) } catch (x: Exception) { fail(a, x as? Say ?: Say("보관하지 못했습니다: ${x.message}", "Couldn't keep it: ${x.message}")) } }
            }
            for (a in info.apps) if (a.ref in got) fail(a, Say("꾸러미에 파일이 빠져 있습니다", "Files are missing from the bundle")); return Report(added, had, failed)
        }
    }
}
