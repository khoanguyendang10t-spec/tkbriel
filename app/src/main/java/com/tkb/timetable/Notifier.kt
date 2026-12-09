package com.tkb.timetable

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDateTime
import java.time.ZoneId

object Notifier {
    const val CHANNEL_ID = "class_reminder"
    const val LEAD_MINUTES = 30L
    private const val MAX_ALARMS = 48

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL_ID, "Nhắc giờ học", NotificationManager.IMPORTANCE_HIGH)
        ch.description = "Thông báo trước ${LEAD_MINUTES} phút khi tiết học bắt đầu"
        nm.createNotificationChannel(ch)
    }

    private fun pending(ctx: Context, index: Int, occ: Occurrence?): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java)
        if (occ != null) {
            val s = occ.session
            intent.putExtra("title", "Sắp học: ${s.subject.name}")
            intent.putExtra(
                "text",
                "${occ.timeRange()} · ${s.room} · bắt đầu sau ${LEAD_MINUTES} phút"
            )
            intent.putExtra("nid", (occ.start.atZone(ZoneId.systemDefault()).toEpochSecond() / 60).toInt())
            intent.putExtra("color", s.subject.colorLight)
        }
        return PendingIntent.getBroadcast(
            ctx, index, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Hủy các báo thức cũ rồi đặt lại cho các tiết học sắp tới. */
    fun scheduleUpcoming(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        for (i in 0 until MAX_ALARMS) am.cancel(pending(ctx, i, null))
        if (!Prefs.notifyEnabled(ctx)) return

        val now = LocalDateTime.now()
        val list = Schedule.allOccurrences()
            .filter { it.start.minusMinutes(LEAD_MINUTES).isAfter(now) }
            .take(MAX_ALARMS)

        val canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        list.forEachIndexed { i, occ ->
            val trigger = occ.start.minusMinutes(LEAD_MINUTES)
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val pi = pending(ctx, i, occ)
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            }
        }
    }

    fun show(ctx: Context, id: Int, title: String, text: String, color: Int) {
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setColor(color)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(id, n)
    }
}
