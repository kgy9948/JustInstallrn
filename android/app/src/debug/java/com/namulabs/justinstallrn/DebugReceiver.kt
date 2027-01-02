package com.namulabs.justinstallrn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.namulabs.justinstallrn.core.Plan
import com.namulabs.justinstallrn.core.Way
import com.namulabs.theme.NowThemes
import java.io.File

/** am broadcast -n <pkg>/com.namulabs.justinstallrn.DebugReceiver --es do open --es f a.apk,b.apk */
class DebugReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val out: (String) -> Unit = { android.util.Log.i("JIT", it) }; val o = Flow.current
        when (i.getStringExtra("do")) {
            "open" -> { Flow.close(); Nav.tab = "install"; Flow.open(i.getStringExtra("f")!!.split(',').map { Uri.fromFile(File(c.getExternalFilesDir(null), it)) }) }
            "state" -> out("busy=${Flow.busy} err=${Flow.error} open=${Flow.opened.size} chosen=${o?.chosen} issues=${o?.issues()?.map { "${it.level}/${it.fix}" }} way=${o?.way ?: Ways.now()} vault=${Vault.items.map { "${it.pkg}:${it.code}" }} jobs=${Jobs.list.map { "${it.way}:${it.state}:${it.text.replace('\n', ' ')}" }} raw=${Jobs.list.lastOrNull()?.raw?.replace('\n', ' ')} hist=${History.items.size} adb=${Adb.connected} once=${Prefs.once} can=${Adb.me.canEnable} on=${Once.on} stuck=${Once.stuck} asking=${Once.asking} port=${Once.listening()} step=${Jobs.list.find { it.live }?.step} pp=${Policy.playProtect()} ppOff=${Policy.ppOff} verpkg=${Policy.verifierPkg()} verOff=${Policy.verifierOff} until=${Policy.until} anyoff=${Policy.anythingOff} bulk=${BulkKeep.running}:${BulkKeep.at}/${BulkKeep.total}:${BulkKeep.saved}:${BulkKeep.madeSet} nonstore=${Vault.nonStore().size}")
            "risk" -> { val on = i.getBooleanExtra("on", false); val say: (String?) -> Unit = { out("risk ${i.getStringExtra("what")}=$on: ${it ?: "ok"}") }; if (i.getStringExtra("what") == "pp") Policy.setPlayProtect(on, say) else Policy.setVerifier(on, say) }
            "restore" -> Policy.restoreAll { out("restore: ${it ?: "ok"}") }
            "timer" -> Policy.timer(System.currentTimeMillis() + i.getIntExtra("sec", 60) * 1000L)
            "bulk" -> { BulkKeep.clear(); BulkKeep.start(Vault.nonStore()) }
            "plan" -> o!!.plan = Plan(label = i.getStringExtra("label") ?: "Changed demo", pkg = i.getStringExtra("pkg"), version = "9.9", code = 99, cleartext = true, userCa = true, dropPermissions = setOf("android.permission.CAMERA"), dropTestOnly = true)
            "opts" -> o!!.opts = o.opts.copy(downgrade = i.getBooleanExtra("down", false), grantAll = i.getBooleanExtra("grant", false), fresh = i.getBooleanExtra("fresh", false), test = i.getBooleanExtra("test", false), oldTarget = i.getBooleanExtra("old", false), compile = i.getBooleanExtra("compile", false), installer = i.getStringExtra("inst") ?: "")
            "pair" -> Pairing.start(c)
            "connect" -> Adb.connect { out("connected") }
            "code" -> Pairing.code(i.getStringExtra("c")!!)
            "once" -> Once.turnOn()
            "stop" -> Jobs.list.find { it.live }?.let { Jobs.stop(it) }
            "giveback" -> Once.giveBack()
            "queue" -> { Jobs.clear(); Jobs.add(*Flow.opened.map { it.job() }.toTypedArray()); Flow.close() }
            "way" -> o!!.way = Way.valueOf(i.getStringExtra("w")!!)
            "go" -> { Jobs.clear(); Jobs.add(o!!.job().also { j -> val stop = i.getStringExtra("stop"); val die = i.getStringExtra("die"); val slow = i.getIntExtra("slow", 0); var slept = false
                j.probe = { s -> if (stop != null && s.startsWith(stop)) j.stop = true; if (slow > 0 && !slept && s.startsWith("Installing")) { slept = true; Thread.sleep(slow.toLong()) }; if (die != null && s.startsWith(die)) android.os.Process.killProcess(android.os.Process.myPid()) } }); Flow.close() }
            "mkmove" -> VaultWork.make(Uri.fromFile(File(c.getExternalFilesDir(null), i.getStringExtra("f")!!)), Vault.items.groupBy { it.pkg }.values.flatMap { l -> if (i.getBooleanExtra("all", false)) l else listOf(l.maxBy { it.code }) })
            "openmove" -> VaultWork.open(Uri.fromFile(File(c.getExternalFilesDir(null), i.getStringExtra("f")!!)))
            "vcheck" -> VaultWork.check()
            "hurt" -> Vault.items.first { it.pkg == i.getStringExtra("pkg") && it.code == i.getIntExtra("code", 0).toLong() }.files[0].let { f -> java.io.RandomAccessFile(f, "rw").use { r -> r.seek(f.length() / 2); val b = r.read(); r.seek(f.length() / 2); r.write(b xor 1) } }
            "oldmeta" -> { Vault.items.forEach { k -> File(k.dir, "meta.json").let { f -> f.writeText(org.json.JSONObject(f.readText()).apply { remove("sums") }.toString()) } }; Vault.reload() }   // 0.10 에서 넣은 것처럼
            "vdel" -> Vault.items.forEach { Vault.delete(it) }
            "vwork" -> out("vwork=${VaultWork.what} said=${VaultWork.said} bad=${VaultWork.bad} items=${Vault.items.map { "${it.pkg}:${it.code}:${it.sums.size}" }} sets=${Vault.sets.map { it.name + it.refs.size }}")
            "hints" -> out("hints=${o?.hints?.map { it.en }}")
            "die" -> android.os.Process.killProcess(android.os.Process.myPid())   // 메모리가 모자라 Android 가 앱을 끈 것처럼
            "kept" -> Flow.openKept(Vault.items.first { it.pkg == i.getStringExtra("pkg") && it.code == i.getIntExtra("code", 0).toLong() })
            "remove" -> Installed.row(i.getStringExtra("pkg")!!)?.let { r -> Jobs.uninstall(r, Way.valueOf(i.getStringExtra("w")!!), i.getBooleanExtra("data", false), true) { out("removed ${it.ok} ${it.raw}") } }
            "ui" -> { i.getStringExtra("theme")?.let { NowThemes.choose(it) }; i.getStringExtra("lang")?.let { Prefs.saveLang(it) }; i.getStringExtra("tab")?.let { Nav.tab = it }; Nav.setup = i.getBooleanExtra("setup", false); if (!Nav.setup) Prefs.doneSetup(); if (i.hasExtra("edit")) Flow.editing = i.getBooleanExtra("edit", false); NowBoot.setWanted(c, false) }
        }

    }
}
