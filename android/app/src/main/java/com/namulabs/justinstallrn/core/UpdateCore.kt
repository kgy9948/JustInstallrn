// 업데이트의 판단 부분 (Android 의존 없음 → 단위 시험): 릴리스 JSON 읽기 · 버전 비교 · 파일 확인
package com.namulabs.justinstallrn.core

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** 새 버전 하나. size 0 = 모름, sha256 빈칸 = 릴리스 정보에 없음 */
data class Release(val version: String, val notes: String, val url: String, val size: Long, val sha256: String, val beta: Boolean = false)

object UpdateCore {
    const val FRESH_MS = 3 * 3600_000L

    fun versionOf(tag: String): String? = Regex("""(\d+)\.(\d+)(?:\.(\d+))?""").find(tag)?.let { m -> "${m.groupValues[1]}.${m.groupValues[2]}.${m.groupValues[3].ifEmpty { "0" }}" }
    fun newer(a: String, b: String): Boolean {
        val x = a.split('.').map { it.toIntOrNull() ?: 0 }; val y = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) { val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }; if (d != 0) return d > 0 }
        return false
    }
    fun assetName(version: String) = "JustInstallrn-$version.apk"

    /** GitHub 릴리스 하나 → Release (이 앱의 APK 가 없으면 null) */
    fun release(o: JSONObject): Release? {
        val v = versionOf(o.optString("tag_name")) ?: return null
        val assets = o.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            if (a.optString("name") != assetName(v)) continue
            val d = if (a.isNull("digest")) "" else a.optString("digest")
            return Release(v, if (o.isNull("body")) "" else o.optString("body"), a.optString("browser_download_url"), a.optLong("size"), if (d.startsWith("sha256:")) d.substring(7).lowercase() else "", o.optBoolean("prerelease"))
        }
        return null
    }

    /** 사이트의 releases.json. 3시간이 지났거나 이 앱이 없으면 null (→ 다음 방법으로) */
    fun fromSite(text: String, now: Long, betas: Boolean): Release? {
        val j = JSONObject(text)
        val age = now - j.optLong("generated") * 1000
        if (age > FRESH_MS || age < -FRESH_MS) return null
        val l: JSONArray = j.optJSONObject("repos")?.optJSONArray("JustInstallrn") ?: return null
        return best(l, betas)
    }
    /** 릴리스 목록에서 가장 새것. betas 가 꺼져 있으면 사전 릴리스는 보지 않는다 */
    fun best(l: JSONArray, betas: Boolean): Release? = (0 until l.length()).mapNotNull { l.optJSONObject(it) }.filter { !it.optBoolean("draft") && (betas || !it.optBoolean("prerelease")) }
        .mapNotNull { release(it) }.reduceOrNull { a, b -> if (newer(b.version, a.version)) b else a }

    /** 이 앱의 릴리스에서 온 주소인지. 버전과 파일 이름까지 맞아야 함 */
    fun ours(url: String, web: String, version: String) = Regex(Regex.escape("$web/kgy9948/JustInstallrn/releases/download/") + "v?" + Regex.escape(version) + "/" + Regex.escape(assetName(version))).matches(url)
    /** 사이트의 releases.json 에 적힌 확인 값 (오래된 것이어도 됨: 버전이 같으면 파일도 같음). 없으면 빈칸 */
    fun digest(text: String, version: String): String = JSONObject(text).optJSONObject("repos")?.optJSONArray("JustInstallrn")?.let { l -> (0 until l.length()).mapNotNull { l.optJSONObject(it) }.mapNotNull { release(it) }.find { it.version == version }?.sha256 } ?: ""

    /** '최신 릴리스' 주소가 넘겨 준 곳(…/releases/tag/v1.2.0)에서 */
    fun fromRedirect(location: String, web: String): Release? {
        val tag = Regex("""/releases/tag/([^/?#]+)""").find(location)?.groupValues?.get(1) ?: return null
        val v = versionOf(tag) ?: return null
        return Release(v, "", "$web/kgy9948/JustInstallrn/releases/download/$tag/${assetName(v)}", 0, "")
    }

    /** 변경 내역에서 화면 언어 쪽만 (한국어 먼저, --- 아래가 영어), 꾸밈 기호는 뺌 */
    fun notes(body: String, ko: Boolean): String {
        val parts = body.replace("\r", "").split(Regex("""(?m)^---+\s*$"""), 2)
        val s = if (!ko && parts.size > 1) parts[1] else parts[0]
        return s.lines().joinToString("\n") { l ->
            l.replace(Regex("""^#+\s*"""), "").replace(Regex("""^(\s*)[-*]\s+"""), "$1• ").replace("**", "").replace("`", "").replace(Regex("""\[([^\]]+)]\([^)]*\)"""), "$1")
        }.trim()
    }

    fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256"); val b = ByteArray(1 shl 16)
        f.inputStream().use { i -> while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    enum class Bad { /** 확인 값이 없음 */ NOSUM, SIZE, HASH, NOT_APK, PACKAGE, SIGNER, OLD }
    /** 받은 파일이 릴리스 정보와 같은지 (크기 · SHA-256) */
    fun checkFile(f: File, r: Release): Bad? = when {
        !r.sha256.matches(Regex("[0-9a-f]{64}")) -> Bad.NOSUM
        r.size > 0 && f.length() != r.size -> Bad.SIZE
        sha256(f) != r.sha256 -> Bad.HASH
        else -> null
    }
    /** APK 안의 정보가 이 앱의 다음 버전이 맞는지 */
    fun checkApk(pkg: String?, code: Long, signers: Set<String>, myPkg: String, myCode: Long, mySigners: Set<String>): Bad? = when {
        pkg == null -> Bad.NOT_APK
        pkg != myPkg -> Bad.PACKAGE
        signers.isEmpty() || signers != mySigners -> Bad.SIGNER
        code <= myCode -> Bad.OLD
        else -> null
    }
}
