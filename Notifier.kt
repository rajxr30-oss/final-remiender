package com.example.taskreminder

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

object Notifier {
    const val CHANNEL = "task_reminders"
    const val ACTION_DONE = "com.example.taskreminder.DONE"
    const val ACTION_SNOOZE = "com.example.taskreminder.SNOOZE"

    fun show(ctx: Context, t: Task) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Task reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Daily task reminders"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(true)
                }
            )
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(
            ctx, t.id,
            Intent(ctx, ReminderActivity::class.java).putExtra("id", t.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            flags
        )
        fun action(a: String, rc: Int) = PendingIntent.getBroadcast(
            ctx, rc,
            Intent(ctx, ActionReceiver::class.java).setAction(a).putExtra("id", t.id), flags
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Task: ${t.title}")
            .setContentText("Scheduled for ${t.timeLabel()}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .addAction(0, "Done", action(ACTION_DONE, t.id + 1))
            .addAction(0, "Remind in 10 min", action(ACTION_SNOOZE, t.id + 2))
            .build()
        nm.notify(t.id, n)
    }

    fun dismiss(ctx: Context, id: Int) {
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id)
    }
}

object Actions {
    fun done(ctx: Context, id: Int) {
        val all = Store.load(ctx)
        all.firstOrNull { it.id == id }?.let {
            if (!it.isDoneToday()) it.doneDates.add(todayStr())
            Store.save(ctx, all)
        }
        Scheduler.cancelSnooze(ctx, id)
        Notifier.dismiss(ctx, id)
    }

    fun snooze(ctx: Context, id: Int) {
        Scheduler.snooze(ctx, id, 10)
        Notifier.dismiss(ctx, id)
    }
}
