package com.example.taskreminder

import android.Manifest
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private var tasks = mutableListOf<Task>()
    private lateinit var adapter: TaskAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        adapter = TaskAdapter()
        findViewById<ListView>(R.id.list).adapter = adapter
        findViewById<Button>(R.id.btnAdd).setOnClickListener { showAddDialog() }
        requestPermissions()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        tasks = Store.load(this)
        findViewById<TextView>(R.id.tvEmpty).visibility = if (tasks.isEmpty()) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!am.canScheduleExactAlarms()) {
                AlertDialog.Builder(this)
                    .setTitle("Allow exact alarms")
                    .setMessage("Needed so reminders appear exactly on time.")
                    .setPositiveButton("Open settings") { _, _ ->
                        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                    }.setNegativeButton("Later", null).show()
            }
        }
        if (Build.VERSION.SDK_INT >= 34) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (!nm.canUseFullScreenIntent()) {
                try {
                    startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
                } catch (_: Exception) {}
            }
        }
    }

    private fun showAddDialog() {
        val v = layoutInflater.inflate(R.layout.dialog_add, null)
        val et = v.findViewById<EditText>(R.id.etTitle)
        val tp = v.findViewById<TimePicker>(R.id.timePicker)
        AlertDialog.Builder(this)
            .setTitle("New daily task")
            .setView(v)
            .setPositiveButton("Save") { _, _ ->
                val title = et.text.toString().trim()
                if (title.isEmpty()) { Toast.makeText(this, "Enter a task name", Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                val t = Task((System.currentTimeMillis() % 100_000_000L).toInt(), title, tp.hour, tp.minute)
                val all = Store.load(this); all.add(t); Store.save(this, all)
                Scheduler.schedule(this, t)
                refresh()
            }
            .setNegativeButton("Cancel", null).show()
    }

    inner class TaskAdapter : BaseAdapter() {
        override fun getCount() = tasks.size
        override fun getItem(p: Int) = tasks[p]
        override fun getItemId(p: Int) = tasks[p].id.toLong()
        override fun getView(p: Int, convert: View?, parent: ViewGroup): View {
            val v = convert ?: LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
            val t = tasks[p]
            v.findViewById<TextView>(R.id.tvName).text = t.title
            v.findViewById<TextView>(R.id.tvInfo).text =
                "${t.timeLabel()} daily  •  " + (if (t.isDoneToday()) "✓ Done today" else "Pending today") +
                    "  •  ${t.doneInLast7Days()}/7 days this week"
            v.findViewById<Button>(R.id.btnMark).apply {
                text = if (t.isDoneToday()) "Undo" else "Mark done"
                setOnClickListener {
                    val all = Store.load(this@MainActivity)
                    all.firstOrNull { it.id == t.id }?.let {
                        if (it.isDoneToday()) it.doneDates.remove(todayStr()) else it.doneDates.add(todayStr())
                        Store.save(this@MainActivity, all)
                    }
                    if (!t.isDoneToday()) { Scheduler.cancelSnooze(this@MainActivity, t.id); Notifier.dismiss(this@MainActivity, t.id) }
                    refresh()
                }
            }
            v.findViewById<Button>(R.id.btnDelete).setOnClickListener {
                Scheduler.cancelAll(this@MainActivity, t.id)
                Notifier.dismiss(this@MainActivity, t.id)
                val all = Store.load(this@MainActivity); all.removeAll { it.id == t.id }; Store.save(this@MainActivity, all)
                refresh()
            }
            return v
        }
    }
}
