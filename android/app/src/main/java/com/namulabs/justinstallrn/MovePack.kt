// 보관함 점검 · 새 폰으로 이사(꾸러미 만들기 · 열기) · 전에 본 서명
package com.namulabs.justinstallrn

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.namulabs.justinstallrn.core.*
import java.io.File
import java.io.InputStream

/** 오래 걸리는 보관함 일 하나 (점검 · 꾸러미). 화면을 벗어나도 이어 감 */
object VaultWork {
    enum class What { CHECK, MAKE, OPEN }
    var what by mutableStateOf<What?>(null); private set
    var progress by mutableStateOf<Float?>(null); private set
    var now by mutableStateOf(""); private set
    /** 끝난 뒤 알릴 글 · 문제가 있었던 것 (이름 · 까닭) · 지워도 되는 깨진 것 */
    var said by mutableStateOf<String?>(null); private set
    var bad by mutableStateOf<List<Pair<String, String>>>(emptyList()); private set
    var broken by mutableStateOf<List<Kept>>(emptyList()); private set
    @Volatile private var halt = false
    fun stop() { halt = true }
    fun clear() { if (what == null) { said = null; bad = emptyList(); broken = emptyList() } }
    private fun go(w: What, a: () -> Unit) { if (what != null) return; halt = false; what = w; progress = 0f; now = ""; said = null; bad = emptyList(); broken = emptyList(); WorkService.extra++; WorkService.start()
        bg { try { a() } catch (e: Throwable) { Log.e("vault", e); ui { said = e.say() } } finally { ui { what = null; progress = null; now = ""; WorkService.extra--; WorkService.stop() } } } }
    private var shown = 0L
    private fun show(p: Float, s: String) { val n = System.currentTimeMillis(); if (n - shown < 100 && p < 1f) return; shown = n; ui { progress = p; now = s } }

    /** 보관한 파일이 넣을 때 그대로인지: 확인 값과 서명 */
    fun check() = go(What.CHECK) {
        val l = Vault.items; val no = ArrayList<Kept>(); val why = ArrayList<Pair<String, String>>(); val total = l.sumOf { it.size }.coerceAtLeast(1); var done = 0L
        for (k in l) { if (halt) throw Say("점검을 그만두었습니다", "The check was stopped"); show(done / total.toFloat(), k.label); val w = Vault.wrong(k); done += k.size; if (w != null) { no += k; why += "${k.label} ${k.version}" to w.t() } }
        ui { broken = no; bad = why; said = if (no.isEmpty()) t("${l.size}개를 모두 확인했습니다. 넣을 때 그대로입니다.", "Checked all ${l.size}. They are exactly as they were saved.") else t("${l.size}개 가운데 ${no.size}개가 깨졌습니다. 이 파일로는 설치할 수 없습니다.", "${no.size} of ${l.size} are damaged and can't be installed.") }
    }

    /** 꾸러미 만들기. 다 쓰지 못하면 지움 */
    fun make(u: Uri, items: List<Kept>) = go(What.MAKE) {
        val r = App.ctx.contentResolver; var ok = false; try {
            val apps = items.map { k -> if (halt) throw Say("그만두었습니다", "Stopped"); show(0f, k.label); val sums = Vault.sums(k); val files = k.files; Moving.App(k.pkg, k.id, k.label, k.code, k.version, k.signer, k.pinned, files.map { Moving.Part(it.name, it.length(), sums.getValue(it.name)) }) to files }; val refs = items.map { it.ref }.toSet()
            val sets = Vault.sets.map { Moving.Set_(it.name, it.refs.filter { x -> x in refs }) }.filter { it.refs.isNotEmpty() }
            (r.openOutputStream(u, "wt") ?: throw Say("그 자리에 파일을 쓸 수 없습니다", "Can't write to that place")).use { o -> Moving.write(o, System.currentTimeMillis(), apps, sets, readme(items), { halt }) { show(it, "") } }
            // 정말 다 적혔는지 도로 읽어 견줌 (SD 카드 · 클라우드에 덜 적힌 것을 성공으로 여기지 않게)
            show(0f, t("적힌 것을 확인하는 중", "Checking what was written")); val tmp = tmp(); try { val rep = (r.openInputStream(u) ?: throw java.io.IOException("open")).use { Moving.read(it, tmp, { false }, { _, l -> l.forEach { f -> f.delete() }; null }, { _, _ -> }, { it.t() }, { halt }) { p, _ -> show(p, t("적힌 것을 확인하는 중", "Checking what was written")) } }; if (rep.failed.isNotEmpty() || rep.added.size != items.size) throw Say("파일이 제대로 적히지 않았습니다. 다른 곳에 다시 만들어 주세요", "The file wasn't written correctly. Please make it again somewhere else") } finally { tmp.deleteRecursively() }
            ok = true; ui { said = t("앱 ${items.size}개를 담았습니다. 새 폰에 이 파일을 옮긴 뒤 JustInstallrn 의 보관함에서 여세요.", "Packed ${items.size} apps. Copy the file to the new phone and open it in JustInstallrn's vault.") }
        } finally { if (!ok) runCatching { android.provider.DocumentsContract.deleteDocument(r, u) } }
    }
    private fun tmp() = File(File(App.ctx.cacheDir, "moving"), System.nanoTime().toString()).apply { mkdirs() }

    /** 꾸러미 열기: 앱마다 확인 값 · 패키지 · 버전 · 서명이 목록과 같을 때만 보관함에 */
    fun open(u: Uri) = go(What.OPEN) { (App.ctx.contentResolver.openInputStream(u) ?: throw Say("파일을 열 수 없습니다", "Can't open the file")).use { take(it) } }
    internal fun take(i: InputStream) {
        val root = tmp(); try {
            val r = Moving.read(i, root, { a -> Vault.has(a.ref) }, { a, l -> look(a, l) }, { a, l -> Vault.put(a, l); Names.seen.add(a.pkg, setOf(a.signer)) }, { it.t() }, { halt }) { p, s -> show(p, s) }
            val all = (r.added + r.had).toSet(); val name = t("이사 꾸러미 ", "Moving bundle ") + dateText(System.currentTimeMillis()); if (r.added.isNotEmpty()) Vault.saveSet(name, newest(r.added + r.had)); Vault.reload()
            ui { bad = r.failed; said = (if (r.added.isNotEmpty()) t("보관함에 ${r.added.size}개를 넣고 설치 세트 '$name' 을 만들었습니다. 세트를 열면 앱마다 서명과 권한을 보고 설치할 수 있습니다.", "Put ${r.added.size} in the vault and made the install set '$name'. Open the set to check each app's signer and permissions, then install.") else t("새로 넣은 것이 없습니다.", "Nothing new was added.")) + if (r.had.isNotEmpty()) t(" 이미 있던 것 ${r.had.size}개.", " ${r.had.size} were already there.") else "" }
        } finally { root.deleteRecursively() }
    }
    /** 앱마다 가장 새 버전 하나 */
    private fun newest(refs: List<String>) = refs.groupBy { it.substringBefore('/') }.values.map { l -> l.maxBy { it.substringAfter('/').substringBefore('-').toLongOrNull() ?: 0 } }
    private fun look(a: Moving.App, l: List<File>): Say? = try {
        val b = Packs.apk(l[0], a.files[0].name); val s = Signs.read(l[0], Build.VERSION.SDK_INT); when { b.pkg != a.pkg || b.code != a.code || !b.base -> Say("목록에 적힌 앱과 다릅니다", "It isn't the app named in the list"); !s.ok && b.min <= Build.VERSION.SDK_INT -> Say("서명이 없거나 바뀌었습니다", "Not signed, or changed after signing"); s.ok && a.signer.isNotEmpty() && a.signer !in s.ids -> Say("서명이 목록과 다릅니다", "Its signer differs from the list")
            !a.id.endsWith("-" + a.files[0].sha.take(10)) || a.id.substringBefore('-') != "${a.code}" -> Say("목록에 적힌 앱과 다릅니다", "It isn't the app named in the list"); l.drop(1).any { f -> Packs.apk(f).let { it.pkg != a.pkg || it.code != a.code } } -> Say("다른 앱의 조각이 섞여 있습니다", "It contains parts of another app"); else -> null }
    } catch (e: Say) { e }
    private fun readme(l: List<Kept>) = buildString {
        append("JustInstallrn 이사 꾸러미 · ${l.size}개\r\n새 폰에 JustInstallrn 을 설치하고, 보관함 › 새 폰으로 이사 › '꾸러미 열기' 에서 이 파일을 고르세요.\r\n앱의 데이터와 로그인은 들어 있지 않습니다.\r\n\r\n컴퓨터로 설치하려면 이 zip 을 풀고 앱마다:\r\n  adb install --user 0 base.apk                (파일이 하나일 때)\r\n  adb install-multiple --user 0 *.apk          (조각이 여럿일 때)\r\n\r\n---\r\n\r\nJustInstallrn moving bundle, ${l.size} apps\r\nInstall JustInstallrn on the new phone, then pick this file in the vault under Move to a new phone > Open a bundle.\r\nApp data and sign-ins are not included.\r\n\r\nWith a computer: unzip, then run the adb commands above for each app.\r\n\r\n")
        l.forEach { append("${it.label.filter { c -> c.code >= 32 }}  ${it.version}  ${it.pkg}  ->  apps/${it.ref}\r\n") }
    }
}

/** 이름과 서명을 견줄 것들 */
object Names {
    lateinit var seen: Trust.Seen; private set
    fun init(c: Context) { seen = Trust.Seen(File(c.filesDir, "seen.json")) }
    /** 깔린 앱들의 이름과 서명 (여는 동안 한 번) */
    private fun all(): List<Pair<String, String>> { val pm = App.ctx.packageManager; return pm.queryIntentActivities(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER), 0).mapNotNull { it.activityInfo?.applicationInfo }.distinctBy { it.packageName }.map { it.packageName to it.loadLabel(pm).toString() } }
    /** 연 앱에 붙일 알림 */
    fun issues(label: String, pkg: String, signed: Signed, now: Now?): List<Issue> = buildList {
        if (Trust.hidden(label)) add(Issue(Issue.Level.WARN, "앱 이름에 눈에 보이지 않는 글자가 들어 있습니다. 다른 앱인 척하는 것일 수 있습니다", "The app's name contains invisible characters. It may be posing as another app"))
        val b = Trust.bones(label); val like = all().filter { it.first != pkg && Trust.bones(it.second) == b }.map { Trust.Who(it.first, it.second, Installed.info(it.first)?.let(Installed::signers) ?: emptySet()) }
        Trust.twin(label, pkg, signed.ids, like)?.let { w -> add(Issue(Issue.Level.WARN, "깔려 있는 '${w.label}' 과 이름이 같지만 다른 사람이 만든 다른 앱입니다 (깔린 것: ${w.pkg}, 이 파일: $pkg)", "It has the same name as the installed '${w.label}', but it's a different app by someone else (installed: ${w.pkg}, this file: $pkg)")) }
        if (now == null && signed.ids.isNotEmpty()) { val old = seen.of(pkg) + Vault.items.filter { it.pkg == pkg }.map { it.signer }.filter { it.isNotEmpty() }; if (old.isNotEmpty() && old.intersect(signed.ids).isEmpty()) add(Issue(Issue.Level.WARN, "전에 이 폰에 있던 같은 앱과 서명한 사람이 다릅니다. 받은 곳이 맞는지 확인해 주세요", "It's signed by someone else than the same app you had on this phone before. Check where you got it")) }
    }
    /** 설치가 끝난 앱의 서명을 기억 */
    fun learn(pkg: String) { Installed.info(pkg)?.let { seen.add(pkg, Installed.signers(it)) } }
}
