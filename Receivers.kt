package com.example.taskreminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra("id", -1)
        val isSnooze = intent.getBooleanExtra("snooze", false)
        val task = Store.find(ctx, id) ?: return          // task was deleted
        if (!isSnooze) Scheduler.schedule(ctx, task)      // queue tomorrow's alarm
        if (task.isDoneToday()) return                    // already completed
        Notifier.show(ctx, task)
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra("id", -1)
        when (intent.action) {
            Notifier.ACTION_DONE -> Actions.done(ctx, id)
            Notifier.ACTION_SNOOZE -> Actions.snooze(ctx, id)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Scheduler.rescheduleAll(ctx)
    }
}
