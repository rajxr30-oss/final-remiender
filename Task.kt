package com.example.taskreminder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class Task(
    val id: Int,
    var title: String,
    var hour: Int,
    var minute: Int,
    val doneDates: MutableList<String> = mutableListOf()
) {
    fun isDoneToday() = doneDates.contains(todayStr())

    fun timeLabel(): String {
        val h12 = if (hour % 12 == 0) 12 else hour % 12
        return String.format("%d:%02d %s", h12, minute, if (hour < 12) "AM" else "PM")
    }

    fun doneInLast7Days(): Int {
        val cal = Calendar.getInstance()
        var n = 0
        repeat(7) {
            if (doneDates.contains(fmt().format(cal.time))) n++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return n
    }
}

fun fmt() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
fun todayStr(): String = fmt().format(Date())

object Store {
    private const val PREFS = "tasks_prefs"
    private const val KEY = "tasks"

    fun load(ctx: Context): MutableList<Task> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]")!!
        val arr = JSONArray(raw)
        val out = mutableListOf<Task>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val dates = mutableListOf<String>()
            val da = o.optJSONArray("done") ?: JSONArray()
            for (j in 0 until da.length()) dates.add(da.getString(j))
            out.add(Task(o.getInt("id"), o.getString("title"), o.getInt("h"), o.getInt("m"), dates))
        }
        return out
    }

    fun save(ctx: Context, tasks: List<Task>) {
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id); put("title", t.title); put("h", t.hour); put("m", t.minute)
                put("done", JSONArray(t.doneDates.takeLast(120)))
            })
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun find(ctx: Context, id: Int): Task? = load(ctx).firstOrNull { it.id == id }
}
