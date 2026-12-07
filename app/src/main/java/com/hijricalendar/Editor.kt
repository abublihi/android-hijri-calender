@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.hijricalendar

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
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
    fun save() = onSave(
        event.copy(
            title = title.trim(), notes = notes, location = location, allDay = allDay,
            startDay = startDay, endDay = maxOf(endDay, startDay),
            startMin = startMin, endMin = endMin, color = color, repeat = repeat,
            reminders = reminders.toReminderString(),
        )
    )
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
    )
    // The editor grows out of the add button (or the event) and shrinks back when closed; + turns into ×.
    val rv = rememberReveal(350)
    val revealScope = rememberCoroutineScope()
    val close: () -> Unit = { revealScope.launch { rv.close(); onDismiss() } }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize().reveal(rv), color = cs.background) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                // ---- top bar: close, heading, Save
                Row(
                    Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = close) {
                        Icon(
                            Ic.close, contentDescription = s.t("Cancel", "إلغاء"),
                            modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = (1f - rv.p.value) * -45f },
                        )
                    }
                    Text(
                        if (event.id == 0L) s.t("New event", "حدث جديد") else s.t("Edit event", "تعديل الحدث"),
                        fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { save() },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.height(44.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                    ) { Text(s.t("Save", "حفظ"), fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                }

                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // ---- title: large display type over an accent line
                    Column(Modifier.padding(horizontal = 6.dp)) {
                        TextField(
                            value = title, onValueChange = { title = it },
                            placeholder = { Text(s.t("Title", "العنوان"), fontFamily = Amiri, fontSize = 34.sp, fontWeight = FontWeight.Bold) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Amiri, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = cs.onSurface),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = fieldColors,
                        )
                        Box(Modifier.fillMaxWidth().height(2.dp).background(cs.primary))
                    }

                    // ---- when
                    DCard {
                        DRow(null, s.t("All day", "طوال اليوم"), onClick = { allDay = !allDay }, toggled = allDay) { DSwitch(allDay, null) }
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

                    // ---- repeat and reminders
                    DCard {
                        var pickRepeat by remember { mutableStateOf(false) }
                        DRow(
                            Ic.repeat, s.t("Repeat", "التكرار"), s.repeatLabel(repeat), neutralTile = true,
                            onClick = { pickRepeat = true },
                        ) { Icon(Ic.chevDown, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
                        if (pickRepeat) PickSheet(
                            s.t("Repeat", "التكرار"), REPEATS.map { s.repeatLabel(it) }, REPEATS.indexOf(repeat).coerceAtLeast(0),
                            onDismiss = { pickRepeat = false },
                        ) { repeat = REPEATS[it]; pickRepeat = false }
                        if (repeat.startsWith("HIJRI")) {
                            Text(
                                s.t(
                                    "Repeats on the Hijri date of the start day. If the day is 30 and the month has 29 days, it moves to the last day.",
                                    "يتكرر في نفس التاريخ الهجري ليوم البداية. إذا كان اليوم 30 والشهر 29 يوماً يُنقل إلى آخر يوم."
                                ),
                                fontSize = 12.5.sp, lineHeight = 18.sp,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(start = 70.dp, end = 16.dp, bottom = 12.dp),
                            )
                        }
                        reminders.forEach { r ->
                            DRow(Ic.bell, s.reminderLabel(r, allDay), neutralTile = true) {
                                IconButton(onClick = { reminders = reminders - r }) {
                                    Icon(Ic.close, contentDescription = s.t("Remove", "إزالة"), tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        DRow(Ic.plus, s.t("Add reminder", "إضافة تذكير"), titleColor = cs.primary, onClick = { pickReminders = true })
                    }

                    // ---- colour
                    DCard {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(s.t("Colour", "اللون"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 10.dp),
                            ) {
                                // Older events may use one of the earlier colours; it stays shown so it can be kept.
                                (EVENT_CHOICES + if (color in EVENT_CHOICES) emptyList() else listOf(color)).forEach { i ->
                                    val sel = i == color
                                    Box(
                                        Modifier
                                            .size(40.dp)
                                            .then(if (sel) Modifier.border(2.dp, eventColor(i), CircleShape).padding(4.dp) else Modifier.padding(2.dp))
                                            .background(eventColor(i), CircleShape)
                                            .clip(CircleShape)
                                            .selectable(selected = sel, role = Role.RadioButton) { color = i }
                                            .semantics { contentDescription = s.eventColorName(i) },
                                        contentAlignment = Alignment.Center,
                                    ) { if (sel) Icon(Ic.check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }

                    // ---- place and notes
                    DCard {
                        FieldRow(Ic.pin, location, s.t("Location", "الموقع"), singleLine = true) { location = it }
                        FieldRow(Ic.note, notes, s.t("Notes", "ملاحظات"), singleLine = false) { notes = it }
                    }
                }
            }
        }
    }
}

/** Card row with an icon tile and a borderless text field (place, notes). */
@Composable
private fun FieldRow(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, hint: String, singleLine: Boolean, onChange: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().rowLine().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.padding(top = if (singleLine) 0.dp else 6.dp)) { IconTile(icon, cs.surfaceVariant, cs.onSurface) }
        TextField(
            value = value, onValueChange = onChange,
            placeholder = { Text(hint, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface) },
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp, color = cs.onSurface),
            singleLine = singleLine, minLines = if (singleLine) 1 else 2,
            modifier = Modifier.weight(1f),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}

/** Start or end row: small label, the date with the other calendar under it, and the time as a mint chip. */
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
    val cs = MaterialTheme.colorScheme
    DRow(
        null, s.dowName(date.dayOfWeek) + " " + s.primaryText(date), s.secondaryText(date),
        onClick = { pickDate = true },
        leading = { Text(label, fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.width(44.dp)) },
    ) {
        if (!allDay) {
            Text(
                s.timeText(minutes),
                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer, maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.primaryContainer)
                    .clickable { pickTime = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
    if (pickDate) {
        CalendarPickerDialog(s, date, onPick = { onDay(it.toEpochDay()); pickDate = false }, onDismiss = { pickDate = false })
    }
    if (pickTime) {
        PickTimeDialog(s, minutes, title = if (label == s.t("Starts", "يبدأ")) s.t("Start time", "وقت البدء") else s.t("End time", "وقت الانتهاء"), onPick = { onMin(it); pickTime = false }, onDismiss = { pickTime = false })
    }
}

/** Date picker sheet (design: DatePick): Hijri or Gregorian, month grid with the other calendar small, Today and Done. */
@Composable
fun CalendarPickerDialog(s: Settings, initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val tn = tones()
    val canToggle = s.mode != CalMode.HIJRI_ONLY
    var hijri by remember { mutableStateOf(s.hijriPrimary) }
    var shown by remember { mutableStateOf(initial) }
    var chosen by remember { mutableStateOf(initial) }
    val ps = remember(s, hijri) {
        s.copy(mode = if (hijri) CalMode.HIJRI_PRIMARY else CalMode.GREGORIAN_PRIMARY, showSecondary = false)
    }
    val m = remember(ps, shown) { ps.monthOf(shown) }
    val cells = remember(ps, m) { ps.cells(m) }
    val off = ps.offset(m.first)
    val today = LocalDate.now()
    val state = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = cs.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
          // On low screens (a phone on its side, a cover screen) the picker scrolls and the buttons stay in view.
          Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (canToggle) {
                Seg(listOf(s.t("Hijri", "هجري"), s.t("Gregorian", "ميلادي")), if (hijri) 0 else 1) { hijri = it == 0 }
                Spacer(Modifier.height(14.dp))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundNav(Ic.chevBack, s.t("Previous month", "الشهر السابق")) { shown = ps.shift(shown, AppView.MONTH, -1) }
                // Smaller rather than losing the year («جمادى الآخرة (٦) ١٤٤٨») on narrow screens.
                FitText(
                    m.title, Modifier.weight(1f),
                    fontFamily = Amiri, fontSize = 26.sp, minSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.primary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                RoundNav(Ic.chevForward, s.t("Next month", "الشهر التالي")) { shown = ps.shift(shown, AppView.MONTH, 1) }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                ps.weekdayOrder().forEach { d ->
                    Text(
                        ps.dowLetter(d), Modifier.weight(1f),
                        fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 1,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            val rows = (off + cells.size + 6) / 7
            // Day circles grow with the system font size so both numbers fit (they were cut at large text).
            val gk = gridScale()
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0..6) {
                        val cell = cells.getOrNull(r * 7 + c - off)
                        Box(Modifier.weight(1f).height(48.dp * gk), contentAlignment = Alignment.Center) {
                            if (cell != null) {
                                val sel = cell.date == chosen
                                val isToday = cell.date == today
                                val weekend = s.isWeekend(cell.date.dayOfWeek)
                                val other = if (hijri) cell.date.dayOfMonth else cell.hijri.day
                                Column(
                                    Modifier
                                        .size(44.dp * gk)
                                        .clip(CircleShape)
                                        .background(if (sel) cs.primary else Color.Transparent)
                                        .then(if (isToday && !sel) Modifier.border(1.5.dp, cs.primary, CircleShape) else Modifier)
                                        .clickable { chosen = cell.date },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        s.num(cell.primary), fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp,
                                        color = when { sel -> cs.onPrimary; weekend -> tn.wk; else -> cs.onSurface },
                                    )
                                    if (s.mode != CalMode.HIJRI_ONLY || !hijri) Text(
                                        s.num(other), fontSize = 10.sp, lineHeight = 11.sp,
                                        color = when { sel -> cs.onPrimary.copy(alpha = 0.85f); weekend -> tn.wk; else -> cs.onSurfaceVariant },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
          }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.FilledTonalButton(
                    onClick = { chosen = today; shown = today },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = cs.surfaceVariant, contentColor = cs.onSurface),
                ) { Text(s.t("Today", "اليوم"), fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { onPick(chosen) },
                    modifier = Modifier.weight(2f).height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                ) { Text(s.t("Done", "تم"), fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** Round 44 dp grey button holding a chevron (month arrows of the pickers). */
@Composable
private fun RoundNav(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = desc, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp)) }
}

/** Time picker sheet (design: TimePick): wheels for hour, minute and AM/PM over a mint band. */
@Composable
private fun PickTimeDialog(s: Settings, minutes: Int, title: String = "", onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val h24 = s.hour24
    val step = if (minutes % 5 == 0) 5 else 1
    val mins = (0 until 60 step step).toList()
    var hour by remember { mutableStateOf(minutes / 60) }
    var minute by remember { mutableStateOf(minutes % 60) }
    val hours = if (h24) (0..23).toList() else (1..12).toList()
    val state = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = cs.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
          // On low screens (a phone on its side, a cover screen) the picker scrolls and the buttons stay in view.
          Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Text(
                if (title.isNotEmpty()) title else s.t("Time", "الوقت"),
                fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp),
            )
            Box(Modifier.fillMaxWidth().height(WHEEL_ROW * 5), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().height(WHEEL_ROW).clip(RoundedCornerShape(18.dp)).background(cs.primaryContainer))
                // Wheels are laid out left to right as on a clock: hour, minute, then AM/PM.
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val h12 = if (h24) hour else (hour % 12).let { if (it == 0) 12 else it }
                        Wheel(hours.map { s.num(it) }, hours.indexOf(h12).coerceAtLeast(0), Modifier.weight(1f)) { i ->
                            val v = hours[i]
                            hour = if (h24) v else (v % 12) + if (hour >= 12) 12 else 0
                        }
                        Text(":", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer)
                        Wheel(mins.map { s.num(it).padStart(2, if (s.num(0) == "0") '0' else '٠') }, mins.indexOf(minute - minute % step).coerceAtLeast(0), Modifier.weight(1f)) { i ->
                            minute = mins[i]
                        }
                        if (!h24) {
                            Wheel(listOf(s.t("AM", "ص"), s.t("PM", "م")), if (hour >= 12) 1 else 0, Modifier.weight(1f)) { i ->
                                hour = hour % 12 + if (i == 1) 12 else 0
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
          }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = cs.surfaceVariant, contentColor = cs.onSurface),
                ) { Text(s.t("Cancel", "إلغاء"), fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { onPick(hour * 60 + minute) },
                    modifier = Modifier.weight(2f).height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                ) { Text(s.t("Done", "تم"), fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

private val WHEEL_ROW = 52.dp

/** A scrolling column that snaps to one item; the item in the middle row is the chosen one. */
@Composable
private fun Wheel(labels: List<String>, initial: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val list = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = initial)
    val fling = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(lazyListState = list)
    val center by remember {
        androidx.compose.runtime.derivedStateOf {
            val info = list.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - mid) }?.index ?: initial
        }
    }
    val latest by androidx.compose.runtime.rememberUpdatedState(onChange)
    androidx.compose.runtime.LaunchedEffect(list) {
        androidx.compose.runtime.snapshotFlow { list.isScrollInProgress }
            .collect { moving -> if (!moving) latest(center.coerceIn(0, labels.lastIndex)) }
    }
    androidx.compose.foundation.lazy.LazyColumn(
        state = list,
        flingBehavior = fling,
        modifier = modifier.height(WHEEL_ROW * 5),
        contentPadding = PaddingValues(vertical = WHEEL_ROW * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(labels.size) { i ->
            val on = i == center
            Box(Modifier.height(WHEEL_ROW).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    labels[i],
                    fontSize = if (on) 26.sp else 20.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    color = if (on) cs.onPrimaryContainer else cs.onSurfaceVariant.copy(alpha = 0.55f),
                )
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
