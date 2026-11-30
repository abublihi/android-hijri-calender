@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hijricalendar

import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.InputChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AlertDialog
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding

/** Full-screen event editor with date and time pickers for start and end. */
@Composable
fun EventEditor(
    s: Settings,
    event: EventEntity,
    onSave: (EventEntity) -> Unit,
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
    var reminders by remember(event) { mutableStateOf(event.reminderList) }
    var pickReminders by remember { mutableStateOf(false) }

    fun duration() = (endDay - startDay) * 1440L + endMin - startMin
    fun setEnd(totalMinutes: Long) {
        endDay = startDay + Math.floorDiv(totalMinutes, 1440L)
        endMin = Math.floorMod(totalMinutes, 1440L).toInt()
    }


    if (pickReminders) {
        ReminderPicker(
            s, allDay, reminders,
            onDone = { reminders = it; pickReminders = false },
            onCancel = { pickReminders = false },
        )
    }

    val cs = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = cs.surfaceContainer) {
            Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                // ---- top bar: close, title, Save
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = s.t("Cancel", "إلغاء"))
                    }
                    Text(
                        if (event.id == 0L) s.t("New event", "حدث جديد") else s.t("Edit event", "تعديل الحدث"),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            onSave(
                                event.copy(
                                    title = title.trim(), notes = notes, location = location, allDay = allDay,
                                    startDay = startDay, endDay = maxOf(endDay, startDay),
                                    startMin = startMin, endMin = endMin, color = color, repeat = repeat,
                                    reminders = reminders.toReminderString(),
                                )
                            )
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier.padding(end = 12.dp),
                    ) { Text(s.t("Save", "حفظ")) }
                }

                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                    // ---- title
                    Box(Modifier.fillMaxWidth().background(cs.surfaceContainerLowest).padding(horizontal = 20.dp, vertical = 12.dp)) {
                        TextField(
                            value = title, onValueChange = { title = it },
                            placeholder = { Text(s.t("Title", "العنوان"), style = MaterialTheme.typography.headlineSmall) },
                            textStyle = MaterialTheme.typography.headlineSmall,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                            ),
                        )
                    }
                    Spacer(Modifier.size(8.dp))

                    // ---- when
                    Group {
                        SwitchRow(null, s.t("All day", "طوال اليوم"), null, allDay) { allDay = it }
                        DateTimeRow(
                            s, s.t("Starts", "يبدأ"), startDay, startMin, allDay,
                            onDay = { new -> val d = new - startDay; startDay = new; endDay += d },
                            onMin = { new -> val dur = duration(); startMin = new; setEnd(startMin + dur) },
                        )
                        DateTimeRow(
                            s, s.t("Ends", "ينتهي"), endDay, endMin, allDay,
                            onDay = { new -> endDay = new; if (duration() < 0) setEnd(startMin.toLong()) },
                            onMin = { new -> endMin = new; if (duration() < 0) setEnd(startMin.toLong()) },
                        )
                    }
                    Spacer(Modifier.size(12.dp))

                    // ---- repeat
                    Group {
                        PickRow(
                            Icons.Filled.Refresh, s.t("Repeat", "التكرار"),
                            REPEATS.map { s.repeatLabel(it) }, REPEATS.indexOf(repeat).coerceAtLeast(0), s,
                        ) { repeat = REPEATS[it] }
                        if (repeat.startsWith("HIJRI")) {
                            Text(
                                s.t(
                                    "Repeats on the Hijri date of the start day. If the day is 30 and the month has 29 days, it moves to the last day.",
                                    "يتكرر في نفس التاريخ الهجري ليوم البداية. إذا كان اليوم 30 والشهر 29 يوماً يُنقل إلى آخر يوم."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().background(cs.surfaceContainerLowest).padding(start = 60.dp, end = 20.dp, bottom = 12.dp),
                            )
                        }
                    }
                    Spacer(Modifier.size(12.dp))

                    // ---- reminders: any number
                    Group {
                        reminders.forEach { r ->
                            Row56(Icons.Filled.Notifications, s.reminderLabel(r, allDay)) {
                                IconButton(onClick = { reminders = reminders - r }) {
                                    Icon(Icons.Filled.Close, contentDescription = s.t("Remove", "إزالة"), tint = cs.onSurfaceVariant)
                                }
                            }
                        }
                        Row56(null, s.t("Add reminder", "إضافة تذكير"), onClick = { pickReminders = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = cs.primary)
                        }
                    }
                    Spacer(Modifier.size(12.dp))

                    // ---- color, location, notes
                    Group {
                        Column(Modifier.fillMaxWidth().background(cs.surfaceContainerLowest).padding(horizontal = 20.dp, vertical = 12.dp)) {
                            Text(s.t("Color", "اللون"), style = MaterialTheme.typography.bodyLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 10.dp),
                            ) {
                                EVENT_COLORS.indices.forEach { i ->
                                    Box(
                                        Modifier
                                            .size(36.dp)
                                            .background(eventColor(i), CircleShape)
                                            .then(if (i == color) Modifier.border(3.dp, cs.onSurface, CircleShape) else Modifier)
                                            .clickable { color = i }
                                    )
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().background(cs.surfaceContainerLowest).padding(horizontal = 12.dp)) {
                            TextField(
                                value = location, onValueChange = { location = it },
                                label = { Text(s.t("Location", "الموقع")) }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent),
                            )
                        }
                        Box(Modifier.fillMaxWidth().background(cs.surfaceContainerLowest).padding(horizontal = 12.dp)) {
                            TextField(
                                value = notes, onValueChange = { notes = it },
                                label = { Text(s.t("Notes", "ملاحظات")) }, minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A row like the design: label on the left, date and time buttons on the right. */
@Composable
private fun DateTimeRow(
    s: Settings,
    label: String,
    epochDay: Long,
    minutes: Int,
    allDay: Boolean,
    onDay: (Long) -> Unit,
    onMin: (Int) -> Unit,
) {
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(epochDay)
    Row56(null, label, s.secondaryText(date)) {
        TextButton(onClick = { pickDate = true }) {
            Text(s.dowName(date.dayOfWeek) + " " + s.primaryText(date), fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        if (!allDay) {
            TextButton(onClick = { pickTime = true }) { Text(s.timeText(minutes), fontWeight = FontWeight.Bold) }
        }
    }
    if (pickDate) {
        CalendarPickerDialog(s, date, onPick = { onDay(it.toEpochDay()); pickDate = false }, onDismiss = { pickDate = false })
    }
    if (pickTime) {
        PickTimeDialog(s, minutes, onPick = { onMin(it); pickTime = false }, onDismiss = { pickTime = false })
    }
}

/** A row with a date button and (unless all-day) a time button; each opens its own picker. */
@Composable
private fun DateTimeField(
    s: Settings,
    label: String,
    epochDay: Long,
    minutes: Int,
    allDay: Boolean,
    onDay: (Long) -> Unit,
    onMin: (Int) -> Unit,
) {
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(epochDay)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.weight(1f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.dowName(date.dayOfWeek) + "، " + s.primaryText(date), maxLines = 1)
                    s.secondaryText(date)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
            if (!allDay) {
                OutlinedButton(onClick = { pickTime = true }) {
                    Text(s.timeText(minutes), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (pickDate) {
        CalendarPickerDialog(s, date, onPick = { onDay(it.toEpochDay()); pickDate = false }, onDismiss = { pickDate = false })
    }
    if (pickTime) {
        PickTimeDialog(s, minutes, onPick = { onMin(it); pickTime = false }, onDismiss = { pickTime = false })
    }
}

/** Month grid picker. A switch chooses Hijri or Gregorian; both start on the app's primary calendar. */
@Composable
fun CalendarPickerDialog(s: Settings, initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val canToggle = s.mode != CalMode.HIJRI_ONLY
    var hijri by remember { mutableStateOf(s.hijriPrimary) }
    var shown by remember { mutableStateOf(initial) }
    val ps = remember(s, hijri) {
        s.copy(mode = if (hijri) CalMode.HIJRI_PRIMARY else CalMode.GREGORIAN_PRIMARY, showSecondary = false)
    }
    val m = remember(ps, shown) { ps.monthOf(shown) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 6.dp) {
            Column(Modifier.padding(vertical = 12.dp)) {
                if (canToggle) {
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = hijri, onClick = { hijri = true }, label = { Text(s.t("Hijri", "هجري")) })
                        FilterChip(selected = !hijri, onClick = { hijri = false }, label = { Text(s.t("Gregorian", "ميلادي")) })
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { shown = ps.shift(shown, AppView.YEAR, -1) }) { Text("«") }
                    IconButton(onClick = { shown = ps.shift(shown, AppView.MONTH, -1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = s.t("Previous month", "الشهر السابق"))
                    }
                    Text(m.title, Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 1,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    IconButton(onClick = { shown = ps.shift(shown, AppView.MONTH, 1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = s.t("Next month", "الشهر التالي"))
                    }
                    TextButton(onClick = { shown = ps.shift(shown, AppView.YEAR, 1) }) { Text("»") }
                }
                CompactMonth(ps, m, LocalDate.now(), initial, emptyMap(), onPick)
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(s.t("Cancel", "إلغاء")) }
                }
            }
        }
    }
}

@Composable
private fun PickTimeDialog(s: Settings, minutes: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = s.hour24)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 6.dp, modifier = Modifier.padding(16.dp)) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                TimePicker(state = state)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(s.t("Cancel", "إلغاء")) }
                    TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) { Text(s.t("OK", "موافق")) }
                }
            }
        }
    }
}


/** A short list of reminders to tick (bottom sheet); anything else goes through "Custom…". */
@Composable
internal fun ReminderPicker(
    s: Settings,
    allDay: Boolean,
    current: List<Int>,
    onDone: (List<Int>) -> Unit,
    onCancel: () -> Unit,
) {
    var chosen by remember { mutableStateOf(current.toSet()) }
    var showCustom by remember { mutableStateOf(false) }
    val presets = if (allDay) listOf(0, 1440, 2880, 10080) else listOf(0, 10, 30, 60, 1440, 10080)
    val all = (presets + chosen).distinct().sorted()

    ModalBottomSheet(
        onDismissRequest = onCancel,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Text(
                s.t("Reminders", "التذكيرات"),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                s.t("Tick as many as you want.", "اختر ما تشاء من التذكيرات."),
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                all.forEach { m ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { chosen = if (m in chosen) chosen - m else chosen + m }
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Checkbox(checked = m in chosen, onCheckedChange = null)
                        Text(s.reminderLabel(m, allDay), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { showCustom = true }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        s.t("Custom…", "مخصص…"), Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = onCancel) { Text(s.t("Cancel", "إلغاء")) }
                Button(onClick = { onDone(chosen.toList().sorted()) }) { Text(s.t("Done", "تم")) }
            }
        }
    }

    if (showCustom) CustomReminderDialog(s, onDismiss = { showCustom = false }) { minutes ->
        chosen = chosen + minutes
        showCustom = false
    }
}

@Composable
private fun CustomReminderDialog(s: Settings, onDismiss: () -> Unit, onAdd: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(60) }
    val units = listOf(1 to s.t("min", "دقيقة"), 60 to s.t("hours", "ساعات"), 1440 to s.t("days", "أيام"), 10080 to s.t("weeks", "أسابيع"))
    val minutes = text.toIntOrNull()?.takeIf { it in 1..(525_600 / unit) }?.times(unit)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.t("Custom reminder", "تذكير مخصص")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TextField(
                    value = text,
                    onValueChange = { v -> text = v.filter { it.isDigit() }.take(4) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(s.t("Number", "العدد")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    units.forEachIndexed { i, (u, l) ->
                        SegmentedButton(
                            selected = unit == u,
                            onClick = { unit = u },
                            shape = SegmentedButtonDefaults.itemShape(i, units.size),
                            label = { Text(l, maxLines = 1) },
                        )
                    }
                }
                Text(
                    minutes?.let { s.reminderLabel(it, false) } ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = { minutes?.let(onAdd) }, enabled = minutes != null) { Text(s.t("Add", "إضافة")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.t("Cancel", "إلغاء")) } },
    )
}
