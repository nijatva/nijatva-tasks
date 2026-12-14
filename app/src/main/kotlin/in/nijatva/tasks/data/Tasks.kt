package `in`.nijatva.tasks.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import `in`.nijatva.tasks.MainActivity
import `in`.nijatva.tasks.ReminderReceiver
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * The task list, stored as JSON in SharedPreferences.
 *
 * A task list is small and rewritten on every change, which is what a preferences file is good
 * at. A database would buy ordering and queries this app does not need yet.
 */
object Tasks {

    private const val FILE = "tasks"
    private const val KEY = "list"

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun load(context: Context): List<Task> {
        val raw = prefs(context).getString(KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    add(
                        Task(
                            id = o.getLong("id"),
                            title = o.optString("title", ""),
                            done = o.optBoolean("done", false),
                            dueAt = o.optLong("dueAt", 0L),
                            createdAt = o.optLong("createdAt", 0L),
                        )
                    )
                }
            }.filter { it.title.isNotBlank() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save(context: Context, tasks: List<Task>) {
        val array = JSONArray()
        tasks.forEach { t ->
            array.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("done", t.done)
                    .put("dueAt", t.dueAt)
                    .put("createdAt", t.createdAt)
            )
        }
        prefs(context).edit().putString(KEY, array.toString()).apply()
    }

    fun add(context: Context, task: Task) {
        save(context, load(context) + task)
        if (task.hasDue && !task.done) schedule(context, task)
    }

    fun update(context: Context, task: Task) {
        val all = load(context).map { if (it.id == task.id) task else it }
        save(context, all)
        if (task.done) cancel(context, task.id) else if (task.hasDue) schedule(context, task)
    }

    fun remove(context: Context, id: Long) {
        cancel(context, id)
        save(context, load(context).filterNot { it.id == id })
    }

    /** Tasks due before the end of today, plus anything already overdue. */
    fun dueToday(context: Context): List<Task> {
        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }.timeInMillis
        return load(context)
            .filter { !it.done && it.hasDue && it.dueAt <= end }
            .sortedBy { it.dueAt }
    }

    fun upcoming(context: Context): List<Task> {
        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }.timeInMillis
        return load(context)
            .filter { !it.done && it.hasDue && it.dueAt > end }
            .sortedBy { it.dueAt }
    }

    fun someday(context: Context): List<Task> =
        load(context).filter { !it.done && !it.hasDue }.sortedBy { it.createdAt }

    fun done(context: Context): List<Task> =
        load(context).filter { it.done }.sortedByDescending { it.dueAt }

    /**
     * setAlarmClock rather than setExact: it is exact without the user granting
     * SCHEDULE_EXACT_ALARM, which is the same reason the clock app uses it.
     */
    fun schedule(context: Context, task: Task) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val fire = PendingIntent.getBroadcast(
            context,
            task.id.toInt(),
            Intent(context, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_ID, task.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val show = PendingIntent.getActivity(
            context,
            task.id.toInt() + 1000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(task.dueAt, show), fire)
    }

    fun cancel(context: Context, id: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val fire = PendingIntent.getBroadcast(
            context,
            id.toInt(),
            Intent(context, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.cancel(fire)
    }

    /** After a reboot the system has forgotten every pending reminder. */
    fun rescheduleAll(context: Context) {
        load(context).filter { it.hasDue && !it.done }.forEach { schedule(context, it) }
    }
}
