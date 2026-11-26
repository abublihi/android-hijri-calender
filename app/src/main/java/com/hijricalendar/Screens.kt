@file:OptIn(ExperimentalMaterial3Api::class)

package com.hijricalendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

fun eventColor(i: Int) = Color(EVENT_COLORS[i.coerceIn(0, EVENT_COLORS.lastIndex)])

// ================================================================ YEAR OVERVIEW

@Composable
fun YearScreen(
    s: Settings,
    anchor: LocalDate,
    today: LocalDate,
    events: List<EventEntity>,
    onDay: (LocalDate) -> Unit,
    onMonth: (LocalDate) -> Unit,
) {
    val yearKey = s.yearTitle(anchor)
    val months = remember(s, yearKey) { s.monthsOfYear(anchor) }
    val byDay = remember(events, months) {
        val last = months.last()
        expand(events, months.first().first, last.first.plusDays(last.len - 1L))
    }
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val currentMonth = remember(s, today) { s.monthOf(today).first }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (landscape) 4 else 3),
        contentPadding = PaddingValues(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(months) { m ->
            MiniMonth(s, m, today, m.first == currentMonth, byDay, onDay, onMonth)
        }
    }
}

@Composable
private fun MiniMonth(
    s: Settings,
    m: MonthModel,
    today: LocalDate,
    isCurrent: Boolean,
    byDay: Map<LocalDate, List<EventEntity>>,
    onDay: (LocalDate) -> Unit,
    onMonth: (LocalDate) -> Unit,
) {
    val cells = remember(s, m) { s.cells(m) }
    val off = s.offset(m.first)
    val rows = (off + cells.size + 6) / 7
    val outline = if (isCurrent) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)) else Modifier

    Column(
        Modifier
            .then(outline)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(4.dp)
    ) {
        Text(
            m.name,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onMonth(m.first) }
                .padding(2.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            s.weekdayOrder().forEach { d ->
                Text(
                    s.dowName(d, narrow = true),
                    fontSize = 8.sp,
                    textAlign = TextAlign.Center,
                    color = if (s.isWeekend(d)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
            }
        }
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0..6) {
                    val idx = r * 7 + c - off
                    if (idx in cells.indices) {
                        val cell = cells[idx]
                        MiniDay(s, cell, today, byDay[cell.date]?.size ?: 0, byDay[cell.date].orEmpty()) { onDay(cell.date) }
                    } else {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.MiniDay(
    s: Settings,
    cell: Cell,
    today: LocalDate,
    count: Int,
    list: List<EventEntity>,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val occ = s.occasionOf(cell.hijri)
    val major = occ?.major == true
    val isToday = cell.date == today
    val inRamadan = s.occasions && cell.hijri.month == 9
    val white = s.whiteDays && cell.hijri.day in 13..15
    val weekend = s.isWeekend(cell.date.dayOfWeek)

    var bg = Color.Transparent
    var fg = if (weekend) cs.error else cs.onSurface
    var shape = RoundedCornerShape(3.dp)
    if (inRamadan) bg = cs.primary.copy(alpha = 0.14f)
    if (white) bg = cs.secondary.copy(alpha = 0.18f)
    if (s.markers == 1 && count > 0) bg = cs.primary.copy(alpha = (0.15f * count + 0.1f).coerceAtMost(0.75f))
    if (major) { bg = cs.tertiary; fg = cs.onTertiary }
    if (isToday) { bg = cs.primary; fg = cs.onPrimary; shape = RoundedCornerShape(50) }

    var m = Modifier
        .weight(1f)
        .aspectRatio(1f)
        .padding(0.5.dp)
        .clip(shape)
        .background(bg)
    if (occ != null && !major && !isToday) m = m.border(BorderStroke(1.dp, cs.tertiary), shape)
    Box(m.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(s.num(cell.primary), fontSize = 9.sp, color = fg, maxLines = 1)
            if (s.markers == 0 && count > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    list.take(3).forEach { e ->
                        Box(Modifier.size(3.dp).background(eventColor(e.color), CircleShape))
                    }
                }
            }
        }
    }
}

// ================================================================ MONTH

@Composable
fun MonthScreen(
    s: Settings,
    anchor: LocalDate,
    today: LocalDate,
    events: List<EventEntity>,
    onDay: (LocalDate) -> Unit,
) {
    val m = remember(s, anchor) { s.monthOf(anchor) }
    val cells = remember(s, m) { s.cells(m) }
    val byDay = remember(events, m) { expand(events, m.first, m.first.plusDays(m.len - 1L)) }
    val off = s.offset(m.first)
    val rows = (off + cells.size + 6) / 7
    val maxBars = when {
        s.fontScale > 1.5f -> 1
        s.fontScale > 1.25f -> 2
        else -> 3
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            s.weekdayOrder().forEach { d ->
                Text(
                    s.dowName(d).take(if (s.arabic) 6 else 3),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    color = if (s.isWeekend(d)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                for (c in 0..6) {
                    val idx = r * 7 + c - off
                    if (idx in cells.indices) {
                        val cell = cells[idx]
                        MonthCell(s, cell, today, cell.date == anchor, byDay[cell.date].orEmpty(), maxBars) { onDay(cell.date) }
                    } else {
                        Spacer(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.MonthCell(
    s: Settings,
    cell: Cell,
    today: LocalDate,
    selected: Boolean,
    events: List<EventEntity>,
    maxBars: Int,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val occ = s.occasionOf(cell.hijri)
    val isToday = cell.date == today
    val weekend = s.isWeekend(cell.date.dayOfWeek)
    val inRamadan = s.occasions && cell.hijri.month == 9

    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(if (inRamadan) cs.primary.copy(alpha = 0.07f) else Color.Transparent)
            .border(0.5.dp, cs.outlineVariant)
            .then(if (selected) Modifier.border(1.5.dp, cs.primary) else Modifier)
            .clickable(onClick = onClick)
            .clipToBounds()
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .then(if (isToday) Modifier.background(cs.primary, CircleShape) else Modifier)
                .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
            Text(
                s.num(cell.primary),
                fontSize = 13.sp,
                fontWeight = if (isToday || occ?.major == true) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isToday -> cs.onPrimary
                    occ?.major == true -> cs.tertiary
                    weekend -> cs.error
                    else -> cs.onSurface
                },
            )
        }
        if (cell.secondary != null) {
            Text(s.num(cell.secondary), fontSize = 8.sp, color = cs.onSurfaceVariant, maxLines = 1)
        }
        if (occ != null) {
            Text(occ.label(s), fontSize = 8.sp, color = cs.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        events.take(maxBars).forEach { e ->
            Text(
                e.title,
                fontSize = 9.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .fillMaxWidth()
                    .background(eventColor(e.color), RoundedCornerShape(2.dp))
                    .padding(horizontal = 2.dp),
            )
        }
        if (events.size > maxBars) {
            Text("+" + s.num(events.size - maxBars), fontSize = 9.sp, color = cs.onSurfaceVariant)
        }
    }
}

// ================================================================ AGENDA

private data class AgendaDay(val date: LocalDate, val occasion: Occasion?, val events: List<EventEntity>)

@Composable
fun AgendaScreen(
    s: Settings,
    anchor: LocalDate,
    events: List<EventEntity>,
    onDay: (LocalDate) -> Unit,
    onEdit: (EventEntity) -> Unit,
) {
    val days = remember(s, events, anchor) {
        val to = anchor.plusDays(180)
        val byDay = expand(events, anchor, to)
        generateSequence(anchor) { it.plusDays(1) }
            .takeWhile { !it.isAfter(to) }
            .mapNotNull { d ->
                val ev = byDay[d].orEmpty()
                val occ = s.occasionOf(HijriEngine.toHijri(d))
                if (ev.isEmpty() && occ == null) null else AgendaDay(d, occ, ev)
            }
            .toList()
    }
    if (days.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(s.t("No upcoming events", "لا توجد أحداث قادمة"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
        items(days) { d ->
            Column(Modifier.fillMaxWidth().clickable { onDay(d.date) }.padding(vertical = 8.dp)) {
                Text(s.fullDate(d.date), fontWeight = FontWeight.Bold)
                s.secondaryText(d.date)?.let {
                    Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                d.occasion?.let { Text(it.label(s), color = MaterialTheme.colorScheme.tertiary) }
                d.events.forEach { e -> EventRow(s, e) { onEdit(e) } }
            }
            HorizontalDivider()
        }
    }
}

@Composable
fun EventRow(s: Settings, e: EventEntity, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(eventColor(e.color), CircleShape))
        Column(Modifier.padding(horizontal = 10.dp)) {
            Text(e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") })
            val time = if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin) + " – " + s.timeText(e.endMin)
            Text(time, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ================================================================ DAY SHEET

@Composable
fun DaySheet(
    s: Settings,
    day: LocalDate,
    events: List<EventEntity>,
    onAdd: () -> Unit,
    onEdit: (EventEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val list = remember(events, day, s) { expand(events, day, day)[day].orEmpty() }
    val occ = remember(s, day) { s.occasionOf(HijriEngine.toHijri(day)) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(s.fullDate(day), style = MaterialTheme.typography.titleMedium)
            s.secondaryText(day)?.let {
                Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            occ?.let { Text(it.label(s), color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 4.dp)) }
            Spacer(Modifier.size(8.dp))
            if (list.isEmpty()) {
                Text(s.t("No events", "لا توجد أحداث"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            list.forEach { e -> EventRow(s, e) { onEdit(e) } }
            Spacer(Modifier.size(12.dp))
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text(s.t("Add event", "إضافة حدث")) }
            Spacer(Modifier.size(24.dp))
        }
    }
}
