package com.example.as_final

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** 本機通知：報名確認、帶隊者回覆、出發前提醒（前一天、前一小時）。 */
object Notify {
    private const val CHANNEL = "outing"

    fun init(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "出遊通知", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "報名結果、帶隊者回覆與出發提醒"
                },
            )
        }
    }

    fun post(ctx: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    private fun reminderIntent(ctx: Context, t: Trip, hoursBefore: Int, text: String?): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
            .putExtra("title", if (hoursBefore >= 24) "明天要出遊囉：${t.name}" else "再 1 小時集合：${t.name}")
            .putExtra("text", text)
        return PendingIntent.getBroadcast(ctx, (t.id + hoursBefore).hashCode(), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun scheduleReminders(ctx: Context, t: Trip) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val text = "${fmtDate(t.start)} 在「${t.meetPlace}」集合。身體不舒服可以直接取消，不用說明理由。"
        for (h in listOf(24, 1)) {
            val whenMs = t.start - h * HOUR
            // shortcut: 用非精準鬧鐘（可能晚幾分鐘），免去精準鬧鐘權限；需要準時再改 setExactAndAllowWhileIdle。
            if (whenMs > System.currentTimeMillis()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, reminderIntent(ctx, t, h, text))
        }
    }

    fun cancelReminders(ctx: Context, t: Trip) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        for (h in listOf(24, 1)) am.cancel(reminderIntent(ctx, t, h, null))
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Notify.post(ctx, intent.getStringExtra("title").hashCode(), intent.getStringExtra("title") ?: return, intent.getStringExtra("text") ?: "")
    }
}

/** 重開機會清掉所有鬧鐘，開機後把「自己已確認、還沒出發」的提醒排回去。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val store = Store(ctx.applicationContext)
        store.regs.filter { it.mine && it.status == RegStatus.CONFIRMED }
            .mapNotNull { store.trip(it.tripId) }
            .forEach { Notify.scheduleReminders(ctx, it) }
    }
}
