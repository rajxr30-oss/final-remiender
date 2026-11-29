package com.example.taskreminder

import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ReminderActivity : AppCompatActivity() {
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        setContentView(R.layout.activity_reminder)

        val id = intent.getIntExtra("id", -1)
        val task = Store.find(this, id)
        if (task == null) { finish(); return }

        findViewById<TextView>(R.id.tvTitle).text = task.title
        findViewById<TextView>(R.id.tvTime).text = "Scheduled for ${task.timeLabel()}"

        findViewById<Button>(R.id.btnDone).setOnClickListener {
            Actions.done(this, id); finish()
        }
        findViewById<Button>(R.id.btnSnooze).setOnClickListener {
            Actions.snooze(this, id); finish()
        }
    }
}
