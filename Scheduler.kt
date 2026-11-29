package com.example.taskreminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object Scheduler {
    private const val SNOOZE_OFFSET = 1_000_000_000

    private fun pi(ctx: Context, requestCode: Int, id: Int, snooze: Boolean) =
        PendingIntent.getBroadcast(
            ctx, requestCode,
            Intent(ctx, AlarmReceiver::class.java).putExtra("id", id).putExtra("snooze", snooze),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun setAt(ctx: Context, time: Long, pending: PendingIntent) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
    }

    /** Schedules the next daily occurrence of this task. */
    fun schedule(ctx: Context, t: Task) {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, t.hour); set(Calendar.MINUTE, t.minute)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= System.currentTimeMillis() + 1000) c.add(Calendar.DAY_OF_YEAR, 1)
        setAt(ctx, c.timeInMillis, pi(ctx, t.id, t.id, false))
    }

    fun snooze(ctx: Context, id: Int, minutes: Int = 10) {
        setAt(ctx, System.currentTimeMillis() + minutes * 60_000L, pi(ctx, id + SNOOZE_OFFSET, id, true))
    }

    fun cancelSnooze(ctx: Context, id: Int) {
        (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(ctx, id + SNOOZE_OFFSET, id, true))
    }

    fun cancelAll(ctx: Context, id: Int) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pi(ctx, id, id, false))
        cancelSnooze(ctx, id)
    }

    fun rescheduleAll(ctx: Context) = Store.load(ctx).forEach { schedule(ctx, it) }
}
