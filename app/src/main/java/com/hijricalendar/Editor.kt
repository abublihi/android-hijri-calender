@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hijricalendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate

/** Full-screen event editor. */
@Composable
fun EventEditor(
    s: Settings,
    event: EventEntity,
    onSave: (EventEntity) -> Unit,
    onDelete: (EventEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(event) { mutableStateOf(event.title) }
    var notes by remember(event) { mutableStateOf(event.notes) }
    var location by remember(event) { mutableStateOf(event.location) }
    var allDay by remember(event) { mutableStateOf(event.allDay) }
    var startDay by remember(event) { mutableStateOf(event.startDay) }
    var endDay by remember(event) { mutableStateOf(event.endDay) }
    var startMin by remember(event) { mutableStateOf(event.startMin) }
    var endMin by remember(event) { mutableStateOf(event.endMin) }
    var color by remember(event) { mutableStateOf(event.color) }
    var repeat by remember(event) { mutableStateOf(event.repeat) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text(s.t("Cancel", "إلغاء")) }
                    Text(
                        if (event.id == 0L) s.t("New event", "حدث جديد") else s.t("Edit event", "تعديل الحدث"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(
                        onClick = {
                            onSave(
                                event.copy(
                                    title = title.trim(), notes = notes, location = location, allDay = allDay,
                                    startDay = startDay, endDay = maxOf(endDay, startDay),
                                    startMin = startMin, endMin = endMin, color = color, repeat = repeat,
                                )
                            )
                        },
                        enabled = title.isNotBlank(),
                    ) { Text(s.t("Save", "حفظ")) }
                }

                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text(s.t("Title", "العنوان")) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.t("All day", "طوال اليوم"), Modifier.weight(1f))
                    Switch(checked = allDay, onCheckedChange = { allDay = it })
                }

                DateField(s, s.t("Starts", "يبدأ"), startDay) {
                    startDay = it
                    if (endDay < it) endDay = it
                }
                if (!allDay) TimeField(s, startMin) {
                    startMin = it
                    if (startDay == endDay && endMin <= it) endMin = minOf(it + 60, 23 * 60 + 59)
                }

                DateField(s, s.t("Ends", "ينتهي"), endDay) { endDay = maxOf(it, startDay) }
                if (!allDay) TimeField(s, endMin) { endMin = if (startDay == endDay) maxOf(it, startMin) else it }

                Text(s.t("Repeat", "التكرار"), fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    REPEATS.forEach { r ->
                        FilterChip(selected = repeat == r, onClick = { repeat = r }, label = { Text(s.repeatLabel(r)) })
                    }
                }
                if (repeat.startsWith("HIJRI")) {
                    Text(
                        s.t(
                            "Repeats on the Hijri date of the start day. If the day is 30 and the month has 29 days, it moves to the last day.",
                            "يتكرر في نفس التاريخ الهجري ليوم البداية. إذا كان اليوم 30 والشهر 29 يوماً يُنقل إلى آخر يوم."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(s.t("Color", "اللون"), fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EVENT_COLORS.indices.forEach { i ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .background(eventColor(i), CircleShape)
                                .then(if (i == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { color = i }
                        )
                    }
                }

                OutlinedTextField(
                    value = location, onValueChange = { location = it },
                    label = { Text(s.t("Location", "الموقع")) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it },
                    label = { Text(s.t("Notes", "ملاحظات")) }, modifier = Modifier.fillMaxWidth(), minLines = 3,
                )

                if (event.id != 0L) {
                    OutlinedButton(onClick = { onDelete(event) }, modifier = Modifier.fillMaxWidth()) {
                        Text(s.t("Delete event", "حذف الحدث"), color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.size(32.dp))
            }
        }
    }
}

@Composable
private fun TimeField(s: Settings, minutes: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(s.t("Time", "الوقت"), Modifier.weight(1f))
        Stepper("−1h") { onChange((minutes - 60).coerceAtLeast(0)) }
        Stepper("−15") { onChange((minutes - 15).coerceAtLeast(0)) }
        Text(s.timeText(minutes), fontWeight = FontWeight.Bold)
        Stepper("+15") { onChange((minutes + 15).coerceAtMost(23 * 60 + 59)) }
        Stepper("+1h") { onChange((minutes + 60).coerceAtMost(23 * 60 + 59)) }
    }
}

@Composable
private fun Stepper(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Date field with year / month / day steppers. A switch picks whether the steppers move the date
 * in the Hijri or Gregorian calendar (it starts on the app's primary calendar).
 */
@Composable
private fun DateField(s: Settings, label: String, epochDay: Long, onChange: (Long) -> Unit) {
    val date = LocalDate.ofEpochDay(epochDay)
    var hijriInput by remember { mutableStateOf(s.hijriPrimary) }
    val canToggle = s.mode != CalMode.HIJRI_ONLY

    fun move(unit: Char, dir: Int) {
        val next: LocalDate = if (hijriInput || !canToggle) {
            val h = HijriEngine.toHijri(date)
            when (unit) {
                'd' -> date.plusDays(dir.toLong())
                else -> {
                    var y = h.year
                    var m = h.month
                    if (unit == 'y') y += dir else {
                        m += dir
                        if (m > 12) { m = 1; y++ }
                        if (m < 1) { m = 12; y-- }
                    }
                    HijriEngine.toGregorian(y, m, minOf(h.day, HijriEngine.monthLength(y, m)))
                }
            }
        } else {
            when (unit) {
                'd' -> date.plusDays(dir.toLong())
                'm' -> date.plusMonths(dir.toLong())
                else -> date.plusYears(dir.toLong())
            }
        }
        onChange(next.toEpochDay())
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), fontWeight = FontWeight.Bold)
            if (canToggle) {
                FilterChip(
                    selected = hijriInput, onClick = { hijriInput = true },
                    label = { Text(s.t("Hijri", "هجري")) },
                )
                Spacer(Modifier.size(6.dp))
                FilterChip(
                    selected = !hijriInput, onClick = { hijriInput = false },
                    label = { Text(s.t("Gregorian", "ميلادي")) },
                )
            }
        }
        val useHijri = hijriInput || !canToggle
        Text(
            if (useHijri) s.dowName(date.dayOfWeek) + "، " + s.hijriText(HijriEngine.toHijri(date))
            else s.dowName(date.dayOfWeek) + "، " + s.gregText(date),
            style = MaterialTheme.typography.titleMedium,
        )
        if (s.mode != CalMode.HIJRI_ONLY) {
            Text(
                if (useHijri) s.gregText(date) else s.hijriText(HijriEngine.toHijri(date)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Stepper(s.t("−Y", "−سنة")) { move('y', -1) }
            Stepper(s.t("+Y", "+سنة")) { move('y', 1) }
            Stepper(s.t("−M", "−شهر")) { move('m', -1) }
            Stepper(s.t("+M", "+شهر")) { move('m', 1) }
            Stepper(s.t("−D", "−يوم")) { move('d', -1) }
            Stepper(s.t("+D", "+يوم")) { move('d', 1) }
        }
    }
}
