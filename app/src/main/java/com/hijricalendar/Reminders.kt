package com.hijricalendar

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Options shown in the editor: minutes before the start. */
val TIMED_REMINDERS = listOf(0, 5, 10, 15, 30, 60, 120, 1440, 2880, 10080)
val ALLDAY_REMINDERS = listOf(0, 1440, 2880, 10080)

fun Settings.reminderLabel(m: Int, allDay: Boolean): String {
    if (m < 0) return t("No reminder", "بدون تذكير")
    // The time follows the chosen digits and clock, like every other time in the app.
    val nine = if (allDay) t(", ", "، ") + timeText(9 * 60) else ""
    return when {
        allDay && m == 0 -> t("On the day, ", "في نفس اليوم، ") + timeText(9 * 60)
        m == 0 -> t("At start time", "عند البداية")
        m % 10080 == 0 -> (m / 10080).let { t("${enCount(it, "week", "weeks")} before", "قبل " + arCount(it, "أسبوع", "أسبوعين", "أسابيع", "أسبوعًا", "أسبوع")) } + nine
        m % 1440 == 0 -> (m / 1440).let { t("${enCount(it, "day", "days")} before", "قبل " + arCount(it, "يوم", "يومين", "أيام", "يومًا", "يوم")) } + nine
        m % 60 == 0 -> (m / 60).let { t("${enCount(it, "hour", "hours")} before", "قبل " + arCount(it, "ساعة", "ساعتين", "ساعات", "ساعة")) } + nine
        else -> t("${num(m)} min before", "قبل " + arCount(m, "دقيقة", "دقيقتين", "دقائق", "دقيقة")) + nine
    }
}

object Reminders {
    const val CHANNEL = "events"
    const val ACTION = "com.hijricalendar.REMINDER"
    private const val PREFS = "reminders"
    private const val LAST = "lastFired"
    private val zone get() = ZoneId.systemDefault()

    private fun trigger(e: EventEntity, day: LocalDate, minutes: Int): Long {
        val base = if (e.allDay) day.atTime(9, 0) else day.atTime(e.startMin / 60, e.startMin % 60)
        return base.minusMinutes(minutes.toLong()).atZone(zone).toInstant().toEpochMilli()
    }

    private data class Due(val at: Long, val event: EventEntity, val day: LocalDate, val minutes: Int)

    private fun upcoming(events: List<EventEntity>, fromMs: Long, toMs: Long): List<Due> {
        val withReminder = events.filter { it.reminderList.isNotEmpty() }
        if (withReminder.isEmpty()) return emptyList()
        val d0 = Instant.ofEpochMilli(fromMs).atZone(zone).toLocalDate().minusDays(2)
        val d1 = Instant.ofEpochMilli(toMs).atZone(zone).toLocalDate().plusDays(2)
        val out = ArrayList<Due>()
        for ((day, list) in expand(withReminder, d0, d1)) {
            for (e in list) {
                if (e.repeat == "NONE" && day.toEpochDay() != e.startDay) continue
                for (m in e.reminderList) out.add(Due(trigger(e, day, m), e, day, m))
            }
        }
        return out
    }

    private suspend fun prepare(ctx: Context): Pair<Settings, List<EventEntity>> {
        val s = loadSettings(ctx)
        HijriEngine.method = s.method
        HijriEngine.adjust = s.adjust
        return s to AppDb.get(ctx).dao().snapshot()
    }

    private fun pending(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 1, Intent(ctx, ReminderReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Sets one alarm for the next reminder due after now. */
    suspend fun scheduleNext(ctx: Context) {
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            if (!prefs.contains(LAST)) prefs.edit().putLong(LAST, now).apply()
            val after = maxOf(prefs.getLong(LAST, now), now)
            val (_, events) = prepare(ctx)
            val next = upcoming(events, after, after + 400L * 86_400_000L)
                .filter { it.at > after }
                .minByOrNull { it.at }
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = pending(ctx)
            if (next == null) {
                am.cancel(pi)
                return
            }
            try {
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at, pi)
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at, pi)
                }
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.at, pi)
            }
        }
    }

    /** Posts notifications for every reminder that became due since the last run. */
    suspend fun fireDue(ctx: Context) {
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val horizon = now + 30_000L
            val last = prefs.getLong(LAST, now)
            val from = maxOf(last, now - 6 * 3_600_000L)
            val (s, events) = prepare(ctx)
            val due = upcoming(events, from, horizon).filter { it.at > from && it.at <= horizon }
            prefs.edit().putLong(LAST, horizon).apply()
            if (due.isEmpty()) return
            ensureChannel(ctx, s)
            val nm = NotificationManagerCompat.from(ctx)
            if (!nm.areNotificationsEnabled()) return
            for (d in due) {
                val e = d.event
                val whenText = if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin)
                val open = PendingIntent.getActivity(
                    ctx, 0, Intent(ctx, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val n = NotificationCompat.Builder(ctx, CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
                    .setContentTitle(e.title.ifBlank { s.t("Event", "حدث") })
                    .setContentText("$whenText · ${s.primaryText(d.day)}")
                    .setStyle(NotificationCompat.BigTextStyle().bigText("$whenText · ${s.fullDate(d.day)}" + if (e.location.isNotBlank()) "\n${e.location}" else ""))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_EVENT)
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build()
                runCatching { nm.notify((e.id * 31 + d.day.toEpochDay() * 7 + d.minutes).toInt(), n) }
            }
        }
    }

    private fun ensureChannel(ctx: Context, s: Settings) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, s.t("Event reminders", "تذكيرات الأحداث"), NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == Reminders.ACTION) Reminders.fireDue(ctx)
                Reminders.scheduleNext(ctx)
                WidgetUpdater.all(ctx); WidgetTick.schedule(ctx)
            } finally {
                result.finish()
            }
        }
    }
}

/** Re-arms the reminder alarm after a reboot, app update or time change. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Reminders.scheduleNext(ctx)
            } finally {
                result.finish()
            }
        }
    }
}
