package com.tkb.timetable

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title")
        val text = intent.getStringExtra("text")
        if (title != null && text != null) {
            Notifier.show(
                context,
                intent.getIntExtra("nid", 1),
                title,
                text,
                intent.getIntExtra("color", 0xFF2563EB.toInt())
            )
        }
        // Đặt lại các báo thức tiếp theo
        Notifier.scheduleUpcoming(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Notifier.ensureChannel(context)
        Notifier.scheduleUpcoming(context)
    }
}
