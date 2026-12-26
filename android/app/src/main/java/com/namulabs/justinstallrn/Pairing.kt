// 코드로 짝짓기: 설정의 코드 창은 다른 앱으로 넘어가면 닫히므로, 알림에서 바로 적게 함
package com.namulabs.justinstallrn

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput

object Pairing {
    /** 코드를 기다리는 중 */
    var on by mutableStateOf(false); private set
    private var text: String? = null
    fun start(c: Context) { on = true; text = null; WorkService.start(); open(c) }
    fun stop() { on = false; WorkService.stop() }
    /** 무선 디버깅 화면. 폰마다 길이 달라 안 되면 개발자 옵션 → 기기 정보 */
    fun open(c: Context) {
        val dev = runCatching { Settings.Global.getInt(c.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1 }.getOrDefault(false)
        val l = if (dev) listOf(Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS"), Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).putExtra(":settings:fragment_args_key", "toggle_adb_wireless")) else listOf(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS), Intent(Settings.ACTION_SETTINGS))
        l.firstOrNull { i -> runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
    }
    fun note(c: Context): Notification {
        val i = PendingIntent.getBroadcast(c, 2, Intent(c, Reply::class.java), PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val r = NotificationCompat.Action.Builder(0, t("코드 적기", "Enter code"), i).addRemoteInput(RemoteInput.Builder("code").setLabel(t("여섯 자리 코드", "Six-digit code")).build()).setAllowGeneratedReplies(false).build()
        return NotificationCompat.Builder(c, "ask").setSmallIcon(R.drawable.ic_stat).setContentTitle(text ?: t("짝짓기 코드를 기다립니다", "Waiting for the pairing code"))
            .setStyle(NotificationCompat.BigTextStyle().bigText(t("무선 디버깅에서 '페어링 코드로 기기 페어링' 을 누르고, 창을 닫지 말고 이 알림에 코드를 적어 주세요.", "In Wireless debugging tap 'Pair device with pairing code'. Leave that window open and type the code here."))).setOngoing(true).setOnlyAlertOnce(text == null).setPriority(NotificationCompat.PRIORITY_HIGH).addAction(r).build()
    }
    private fun say(s: String) { text = s; App.ctx.getSystemService(NotificationManager::class.java).notify(1, note(App.ctx)) }
    fun code(raw: String) {
        val code = raw.filter { it.isDigit() }; if (code.length != 6) { say(t("숫자 여섯 자리를 적어 주세요", "Please type six digits")); return }
        say(t("짝짓는 중…", "Pairing…"))
        bg { val r = runCatching { Adb.me.pair(code) }; ui { if (r.isSuccess) { stop(); Adb.connect { Log.i("adb 연결됨"); if (Once.wanted) bg { Once.settle(); toast(t("짝지었습니다. 무선 디버깅은 끄고, 설치할 때만 켭니다", "Paired. Wireless debugging is off again and only comes on for installs")) } } } else { val e = r.exceptionOrNull()!!; Log.e("pair", e); say(e.say()); Adb.error = e.say() } } }
    }
    class Reply : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { RemoteInput.getResultsFromIntent(i)?.getCharSequence("code")?.let { code(it.toString()) } } }
}
