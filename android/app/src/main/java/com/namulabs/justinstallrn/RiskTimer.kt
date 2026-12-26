// 꺼 둔 보호를 정한 시각에 되돌리기: 알람 + 작업(JobScheduler). 앱이 꺼져도, 폰을 다시 켜도 돌고, 못 되돌리면 알림으로 알림
package com.namulabs.justinstallrn

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

object RiskTimer {
    private const val JOB = 8; private const val NOTE = 8
    private fun tap(c: Context) = PendingIntent.getBroadcast(c, 8, Intent(c, Ring::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    /** at = 되돌릴 시각, 0 = 없앰. 알람은 폰을 다시 켜면 사라지므로 켜질 때 다시 부름. 작업은 폰을 다시 켜도 남음 */
    fun set(c: Context, at: Long) {
        val am = c.getSystemService(AlarmManager::class.java); val js = c.getSystemService(JobScheduler::class.java)
        if (at <= 0) { am.cancel(tap(c)); js.cancel(JOB); c.getSystemService(NotificationManager::class.java).cancel(NOTE); return }
        val now = System.currentTimeMillis()
        if (at > now) runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, tap(c)) }.onFailure { Log.e("alarm", it) }
        val wait = (at - now).coerceAtLeast(0) + if (at > now) 30_000 else 1_000
        runCatching { js.schedule(JobInfo.Builder(JOB, ComponentName(c, Later::class.java)).setMinimumLatency(wait).setOverrideDeadline(wait + 60_000).setBackoffCriteria(5 * 60_000L, JobInfo.BACKOFF_POLICY_LINEAR).setPersisted(true).build()) }.onFailure { Log.e("job", it) }
    }
    /** 때가 되었으면 되돌림. true = 할 일이 남지 않음 */
    @Synchronized fun due(c: Context, force: Boolean = false): Boolean {
        val at = c.getSharedPreferences("policy", Context.MODE_PRIVATE).getLong("until", 0L)
        if (!force && (at <= 0 || System.currentTimeMillis() < at)) return true
        val why = Policy.restoreNow(); val nm = c.getSystemService(NotificationManager::class.java); if (why == null) { nm.cancel(NOTE); return true }
        val open = PendingIntent.getActivity(c, 9, Intent(c, MainActivity::class.java).putExtra("open", "policy").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        runCatching { nm.notify(NOTE, NotificationCompat.Builder(c, "ask").setSmallIcon(R.drawable.ic_stat).setContentTitle(t("꺼 둔 보호를 도로 켜지 못했습니다", "Protection couldn't be turned back on"))
            .setStyle(NotificationCompat.BigTextStyle().bigText(why)).setContentText(why).setPriority(NotificationCompat.PRIORITY_HIGH).setContentIntent(open).addAction(0, t("다시 시도", "Try again"), tap(c)).build()) }
        return false
    }
    /** 알람 · 알림의 '다시 시도' */
    class Ring : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { val p = goAsync(); bg { try { due(App.ctx) } finally { p.finish() } } } }
    class Later : JobService() {
        override fun onStartJob(j: JobParameters): Boolean { bg { jobFinished(j, !runCatching { due(App.ctx) }.getOrDefault(false)) }; return true }
        override fun onStopJob(j: JobParameters) = true
    }
}
