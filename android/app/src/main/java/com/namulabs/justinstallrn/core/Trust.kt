// 믿어도 되는 파일인지 견줄 것들: 만든 사람이 알려 준 확인 값(SHA-256) · 깔린 앱을 흉내 낸 이름 · 전에 본 서명 · 두 버전의 차이
package com.namulabs.justinstallrn.core

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Normalizer

object Trust {
    // ── 확인 값 ──
    private val HEX = Regex("""(?<![0-9A-Fa-f])(?:[0-9A-Fa-f]{2}[:\s-]?){31}[0-9A-Fa-f]{2}(?![0-9A-Fa-f])""")
    /** 붙여 넣은 글 속의 SHA-256 들. 두 글자씩 콜론이나 빈칸으로 나눈 것도 */
    fun hashes(text: String): List<String> = HEX.findAll(text.take(20_000)).map { m -> m.value.filter { it.isLetterOrDigit() }.lowercase() }.filter { it.length == 64 }.distinct().toList()
    enum class Match { /** 파일이 같음 */ FILE, /** 서명한 사람이 같음 */ SIGNER, /** 다름 */ OTHER, /** 글에 확인 값이 없음 */ NONE }
    fun match(text: String, sha: String, signers: Set<String>): Match { val l = hashes(text); return when { l.isEmpty() -> Match.NONE; sha.isNotEmpty() && sha in l -> Match.FILE; signers.any { it in l } -> Match.SIGNER; else -> Match.OTHER } }

    // ── 흉내 낸 이름 ──
    /** 눈으로는 같아 보이는 다른 나라 글자들 */
    private val TWIN = mapOf('а' to 'a', 'в' to 'b', 'е' to 'e', 'ё' to 'e', 'к' to 'k', 'м' to 'm', 'н' to 'h', 'о' to 'o', 'р' to 'p', 'с' to 'c', 'т' to 't', 'у' to 'y', 'х' to 'x', 'і' to 'i', 'ј' to 'j', 'ѕ' to 's', 'ԁ' to 'd', 'ɡ' to 'g', 'α' to 'a', 'β' to 'b', 'ε' to 'e', 'ι' to 'i', 'κ' to 'k', 'ν' to 'v', 'ο' to 'o', 'ρ' to 'p', 'τ' to 't', 'υ' to 'u', 'χ' to 'x', '0' to 'o', '1' to 'l', 'i' to 'l', '|' to 'l', 'ı' to 'l')
    /** 견줄 때 쓰는 뼈대: 대소문자 · 빈칸 · 기호 · 안 보이는 글자를 빼고 닮은 글자를 하나로 */
    fun bones(label: String): String = Normalizer.normalize(label, Normalizer.Form.NFKD).lowercase().filter { it.isLetterOrDigit() || it == '|' || Character.getType(it) == Character.OTHER_LETTER.toInt() }.map { c -> TWIN[c] ?: c }.map { TWIN[it] ?: it }.joinToString("").replace("rn", "m").replace("vv", "w")
    /** 이름에 안 보이는 글자나 방향을 뒤집는 글자가 들어 있는지 */
    fun hidden(label: String) = label.any { it in '\u202A'..'\u202E' || it in '\u2066'..'\u2069' || it == '\u200B' || it == '\u2060' || it == '\u3164' || it == '\u115F' || it == '\uFFA0' || it == '\u200E' || it == '\u200F' || it.code < 32 }
    class Who(val pkg: String, val label: String, val signers: Set<String>)
    /** 이름은 같은데 다른 사람이 만든 다른 앱. 같은 사람이 만든 앱(무료판 · 유료판 등)은 아님 */
    fun twin(label: String, pkg: String, signers: Set<String>, all: List<Who>): Who? { val b = bones(label); if (b.length < 2) return null; return all.firstOrNull { it.pkg != pkg && it.signers.isNotEmpty() && it.signers.intersect(signers).isEmpty() && bones(it.label) == b } }

    // ── 두 버전의 차이 ──
    /** 견줄 한 벌 (깔린 앱 · 보관한 버전 · 연 파일) */
    class Side(val apks: List<Apk>, val sdk: Int) { val main = apks.find { it.base } ?: apks[0]; val perms = apks.flatMap { a -> a.permissions.filter { (a.ends[it] ?: Int.MAX_VALUE) >= sdk } }.toSet(); val open = apks.flatMap { it.comps }.filter { it.exported == true }.map { it.kind to it.name }.toSet(); val abis = apks.flatMap { it.abis }.toSet(); val size = apks.sumOf { it.size } }
    class Diff(val ko: String, val en: String, /** 눈여겨볼 것 */ val look: Boolean = false)
    fun diff(a: Side, b: Side, size: (Long) -> String): List<Diff> = buildList {
        fun names(l: Collection<String>, ko: Boolean) = l.sortedByDescending { Perms.of(it)?.danger == true }.take(6).joinToString(", ") { n -> Perms.of(n)?.let { if (ko) it.ko else it.en } ?: Perms.short(n) } + if (l.size > 6) " …" else ""
        val more = b.perms - a.perms; val less = a.perms - b.perms
        if (more.isNotEmpty()) add(Diff("늘어난 권한 ${more.size}개: ${names(more, true)}", "${more.size} more permissions: ${names(more, false)}", more.any { Perms.of(it)?.danger == true })); if (less.isNotEmpty()) add(Diff("빠진 권한 ${less.size}개: ${names(less, true)}", "${less.size} fewer permissions: ${names(less, false)}"))
        val doors = b.open - a.open; if (doors.isNotEmpty()) add(Diff("다른 앱이 부를 수 있는 문이 ${doors.size}개 늘어남: ${doors.take(4).joinToString(", ") { it.second.substringAfterLast('.') }}", "${doors.size} more entry points open to other apps: ${doors.take(4).joinToString(", ") { it.second.substringAfterLast('.') }}"))
        val x = a.main; val y = b.main; if (x.target != y.target) add(if (y.target < x.target) Diff("더 옛 Android 에 맞춘 버전입니다 (${Options.name(x.target)} → ${Options.name(y.target)}). 새 보호 기능이 덜 걸립니다", "Made for an older Android (${Options.name(x.target)} → ${Options.name(y.target)}), so fewer protections apply", true) else Diff("맞춘 Android: ${Options.name(x.target)} → ${Options.name(y.target)}", "Made for Android: ${Options.name(x.target)} → ${Options.name(y.target)}"))
        if (x.min != y.min) add(Diff("필요한 Android: ${Options.name(x.min)} → ${Options.name(y.min)}", "Needs Android: ${Options.name(x.min)} → ${Options.name(y.min)}")); if (y.debuggable && !x.debuggable) add(Diff("디버그용으로 바뀌었습니다. 다른 도구가 앱 안을 볼 수 있습니다", "It became a debug build: other tools can look inside", true))
        if (x.sharedUser != y.sharedUser) add(Diff("저장 공간을 함께 쓰는 앱 묶음이 바뀌었습니다", "The group of apps it shares storage with changed", true)); val d = b.size - a.size; if (kotlin.math.abs(d) >= 100_000) add(Diff("크기 ${size(a.size)} → ${size(b.size)}", "Size ${size(a.size)} → ${size(b.size)}"))
    }

    // ── 전에 본 서명 ──
    /** 앱마다 이 폰에서 본 서명. 지웠다가 다시 깔 때도 같은 사람이 만든 것인지 알 수 있게 */
    class Seen(private val f: File) {
        private val m = LinkedHashMap<String, Set<String>>(); init { runCatching { val o = JSONObject(f.readText()); for (k in o.keys()) m[k] = o.getJSONArray(k).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } } }
        @Synchronized fun of(pkg: String): Set<String> = m[pkg] ?: emptySet()
        @Synchronized fun add(pkg: String, ids: Set<String>) { if (ids.isEmpty() || m[pkg] == ids) return; m.remove(pkg); m[pkg] = ids; while (m.size > 2000) m.remove(m.keys.first()); val o = JSONObject(); m.forEach { (k, v) -> o.put(k, JSONArray(v.toList())) }; val t = File(f.path + ".tmp"); t.writeText(o.toString()); java.nio.file.Files.move(t.toPath(), f.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING) }
    }
}
