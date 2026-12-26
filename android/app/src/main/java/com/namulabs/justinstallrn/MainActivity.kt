package com.namulabs.justinstallrn

import android.content.Intent
import androidx.compose.ui.graphics.toArgb
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.*
import com.namulabs.theme.*

/** 켤 때 나오는 'Android 개발자 확인' 안내의 색 (설정 '안내 다시 보기'도 같이 씀) */
internal fun warnLook(c: android.content.Context) = NowThemes.lookNow(c).let { FreeDroidWarn.Look(it.surface.toArgb(), it.text.toArgb(), it.sub.toArgb(), it.line.toArgb(), it.accent.toArgb(), it.cardRadius.value) }

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); AfterUpdate.korean = { isKo() }; AfterUpdate.seen(this); if (b == null && Flow.incoming(intent)) Nav.tab = "install"; intent?.getStringExtra("open")?.let { Nav.tab = it }
        setContent { NowLook { if (Nav.setup) SetupScreen() else Root(); UpdateDialog(); OnceDialog() } }
        NowBoot.play(this, b, NowThemes.isDark(this))
        FreeDroidWarn.korean = { isKo() }; FreeDroidWarn.attach(this, b, { warnLook(this) }, ready = { !Nav.setup && !NowBoot.showing })
        if (Adb.me.paired && !(Once.wanted && Adb.me.enabled == false)) Adb.connect(quiet = true); if (Prefs.setupDone) Updater.quiet()
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); FreeDroidWarn.newIntent(this, i); setIntent(i); if (Flow.incoming(i)) Nav.tab = "install"; i.getStringExtra("open")?.let { Nav.tab = it } }
    override fun onResume() { super.onResume(); Asking.resumed(this); Adb.check(); Ways.tick++; Updater.resumed(this) }
    override fun onPause() { Asking.paused(this); super.onPause() }
}

object Nav { var tab by mutableStateOf("install"); var setup by mutableStateOf(!Prefs.setupDone) }

@Composable
private fun Root() {
    val n = Jobs.list.count { it.live }
    BackHandler(Nav.tab != "install") { Nav.tab = "install" }
    NowScaffold(listOf(
        NavItem("install", Icons.Outlined.InstallMobile, t("설치", "Install"), if (n > 0) "$n" else null), NavItem("apps", Icons.Outlined.Apps, t("앱", "Apps")), NavItem("vault", Icons.Outlined.Inventory2, t("보관함", "Vault")),
        NavItem("history", Icons.Outlined.History, t("기록", "History")), NavItem("settings", Icons.Outlined.Settings, t("설정", "Settings"))), Nav.tab, { if (it == "install" && Nav.tab == it) Flow.close(); Nav.tab = it }) {
        when (Nav.tab) { "apps" -> AppsScreen(); "vault" -> VaultScreen(); "history" -> HistoryScreen(); "settings" -> SettingsScreen(); "policy" -> PolicyScreen(); "guide" -> GuideScreen(); else -> InstallScreen() }
    }
}
