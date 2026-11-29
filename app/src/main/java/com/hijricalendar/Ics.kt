package com.hijricalendar

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Reads the events of an iCalendar (.ics) file, the format used when calendar events are shared. */
object Ics {
    private class Prop(val name: String, val params: Map<String, String>, val value: String)

    fun parse(text: String, defaultReminders: String): List<EventEntity> {
        // Unfold continuation lines (a line starting with a space or tab continues the previous one).
        val lines = ArrayList<String>()
        for (raw in text.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            if ((raw.startsWith(" ") || raw.startsWith("\t")) && lines.isNotEmpty()) lines[lines.size - 1] += raw.substring(1)
            else lines.add(raw)
        }
        val result = ArrayList<EventEntity>()
        var cur: MutableList<Prop>? = null
        var alarmDepth = 0
        val alarms = ArrayList<Int>()
        for (line in lines) {
            val u = line.trim()
            when {
                u.equals("BEGIN:VEVENT", true) -> { cur = ArrayList(); alarms.clear(); alarmDepth = 0 }
                u.equals("END:VEVENT", true) -> {
                    cur?.let { toEvent(it, alarms, defaultReminders)?.let(result::add) }
                    cur = null
                }
                cur == null -> {}
                u.equals("BEGIN:VALARM", true) -> alarmDepth++
                u.equals("END:VALARM", true) -> alarmDepth--
                else -> {
                    val p = parseProp(line) ?: continue
                    if (alarmDepth > 0) {
                        if (p.name == "TRIGGER") triggerMinutes(p.value)?.let(alarms::add)
                    } else cur.add(p)
                }
            }
        }
        return result
    }

    private fun parseProp(line: String): Prop? {
        val colon = line.indexOf(':')
        if (colon <= 0) return null
        val head = line.substring(0, colon).split(';')
        val params = head.drop(1).mapNotNull {
            val i = it.indexOf('=')
            if (i > 0) it.substring(0, i).uppercase() to it.substring(i + 1).trim('"') else null
        }.toMap()
        return Prop(head[0].uppercase(), params, line.substring(colon + 1))
    }

    private fun unescape(s: String) = s.replace("\\n", "\n").replace("\\N", "\n")
        .replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\")

    private class When(val day: Long, val min: Int, val allDay: Boolean)

    private fun parseWhen(p: Prop): When? {
        val v = p.value.trim()
        return runCatching {
            if (p.params["VALUE"] == "DATE" || (v.length == 8 && !v.contains('T'))) {
                val d = LocalDate.of(v.substring(0, 4).toInt(), v.substring(4, 6).toInt(), v.substring(6, 8).toInt())
                When(d.toEpochDay(), 0, true)
            } else {
                val ldt = LocalDateTime.of(
                    v.substring(0, 4).toInt(), v.substring(4, 6).toInt(), v.substring(6, 8).toInt(),
                    v.substring(9, 11).toInt(), v.substring(11, 13).toInt(),
                )
                val local = when {
                    v.endsWith("Z") -> ldt.atZone(ZoneOffset.UTC).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
                    p.params["TZID"] != null -> runCatching {
                        ldt.atZone(ZoneId.of(p.params["TZID"]!!)).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
                    }.getOrDefault(ldt)
                    else -> ldt
                }
                When(local.toLocalDate().toEpochDay(), local.hour * 60 + local.minute, false)
            }
        }.getOrNull()
    }

    /** "-PT15M", "-P1D", "-PT1H", "-P1W" -> minutes before the start; null if it isn't relative-before. */
    private fun triggerMinutes(v: String): Int? {
        val m = Regex("^(-?)P(?:(\\d+)W)?(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?)?$").find(v.trim()) ?: return null
        val (sign, w, d, h, mi, _) = m.destructured
        val total = (w.toIntOrNull() ?: 0) * 10080 + (d.toIntOrNull() ?: 0) * 1440 + (h.toIntOrNull() ?: 0) * 60 + (mi.toIntOrNull() ?: 0)
        return if (sign == "-" || total == 0) total else null
    }

    private fun toEvent(props: List<Prop>, alarms: List<Int>, defaultReminders: String): EventEntity? {
        fun get(n: String) = props.firstOrNull { it.name == n }
        val start = get("DTSTART")?.let(::parseWhen) ?: return null
        val end = get("DTEND")?.let(::parseWhen)
        val allDay = start.allDay
        var endDay = start.day
        var endMin = start.min + 60
        if (end != null) {
            if (allDay) endDay = maxOf(start.day, end.day - 1) // all-day DTEND is exclusive
            else { endDay = end.day; endMin = end.min }
        } else if (allDay) endMin = 60
        if (!allDay && endDay == start.day && endMin <= start.min) endMin = minOf(start.min + 60, 24 * 60 - 1)
        if (!allDay && endMin >= 24 * 60) endMin = 24 * 60 - 1

        val freq = get("RRULE")?.value?.split(';')?.firstOrNull { it.startsWith("FREQ=", true) }?.substring(5)?.uppercase()
        val repeat = when (freq) {
            "DAILY" -> "DAILY"
            "WEEKLY" -> "WEEKLY"
            "MONTHLY" -> "GREG_MONTHLY"
            "YEARLY" -> "GREG_YEARLY"
            else -> "NONE"
        }
        val notes = buildString {
            get("DESCRIPTION")?.let { append(unescape(it.value)) }
            get("URL")?.value?.takeIf { it.isNotBlank() }?.let { if (isNotEmpty()) append("\n"); append(it.trim()) }
        }
        val reminders = if (alarms.isNotEmpty()) alarms.distinct().sorted().joinToString(",") else defaultReminders
        return EventEntity(
            title = unescape(get("SUMMARY")?.value ?: "").ifBlank { "(no title)" },
            notes = notes,
            location = unescape(get("LOCATION")?.value ?: ""),
            startDay = start.day, endDay = endDay,
            startMin = start.min, endMin = endMin,
            allDay = allDay, repeat = repeat, reminders = reminders,
        )
    }

    // ---------------------------------------------------------------- writing (sharing an event)

    private fun esc(t: String) = t.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r\n", "\n").replace("\n", "\\n")

    private fun fold(line: String): String {
        if (line.length <= 70) return line
        val sb = StringBuilder()
        var i = 0
        while (i < line.length) {
            val n = if (i == 0) 70 else 69
            sb.append(if (i == 0) "" else "\r\n ").append(line, i, minOf(line.length, i + n))
            i += n
        }
        return sb.toString()
    }

    private fun utc(day: Long, min: Int): String {
        val z = LocalDateTime.of(LocalDate.ofEpochDay(day), java.time.LocalTime.of(min / 60, min % 60))
            .atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneOffset.UTC)
        return "%04d%02d%02dT%02d%02d%02dZ".format(z.year, z.monthValue, z.dayOfMonth, z.hour, z.minute, 0)
    }

    private fun dateOnly(day: Long): String = LocalDate.ofEpochDay(day).let { "%04d%02d%02d".format(it.year, it.monthValue, it.dayOfMonth) }

    /** An iCalendar file for one event, readable by Google Calendar, Outlook, Apple Calendar and this app. */
    fun write(e: EventEntity): String {
        val out = ArrayList<String>()
        out += "BEGIN:VCALENDAR"; out += "VERSION:2.0"; out += "PRODID:-//Ahilla//Calendar//EN"; out += "CALSCALE:GREGORIAN"
        out += "BEGIN:VEVENT"
        out += "UID:ahilla-${e.id}-${e.startDay}-${e.startMin}@ahilla"
        out += "DTSTAMP:" + utc(LocalDate.now().toEpochDay(), 0)
        if (e.allDay) {
            out += "DTSTART;VALUE=DATE:" + dateOnly(e.startDay)
            out += "DTEND;VALUE=DATE:" + dateOnly(e.endDay + 1)
        } else {
            out += "DTSTART:" + utc(e.startDay, e.startMin)
            out += "DTEND:" + utc(e.endDay, e.endMin)
        }
        out += "SUMMARY:" + esc(e.title)
        if (e.location.isNotBlank()) out += "LOCATION:" + esc(e.location)
        if (e.notes.isNotBlank()) out += "DESCRIPTION:" + esc(e.notes)
        when (e.repeat) {
            "DAILY" -> out += "RRULE:FREQ=DAILY"
            "WEEKLY" -> out += "RRULE:FREQ=WEEKLY"
            "GREG_MONTHLY" -> out += "RRULE:FREQ=MONTHLY"
            "GREG_YEARLY" -> out += "RRULE:FREQ=YEARLY"
        }
        for (m in e.reminderList) {
            // All-day reminders in this app are measured from 09:00 of the day, calendars measure from 00:00.
            val before = if (e.allDay) m - 540 else m
            out += "BEGIN:VALARM"; out += "ACTION:DISPLAY"; out += "DESCRIPTION:" + esc(e.title)
            out += if (before >= 0) "TRIGGER:-PT${before}M" else "TRIGGER:PT${-before}M"
            out += "END:VALARM"
        }
        out += "END:VEVENT"; out += "END:VCALENDAR"
        return out.joinToString("\r\n") { fold(it) } + "\r\n"
    }
}
