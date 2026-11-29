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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
    val cfg = LocalConfiguration.current
    val landscape = cfg.screenWidthDp > cfg.screenHeightDp
    // Every month box is the same size; with large text the grid goes to 2 columns and scrolls.
    val columns = when {
        s.fontScale > 1.3f -> 2
        landscape -> 4
        else -> 3
    }
    val currentMonth = remember(s, today) { s.monthOf(today).first }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
    val cs = MaterialTheme.colorScheme
    val cells = remember(s, m) { s.cells(m) }
    val off = s.offset(m.first)
    val shape = RoundedCornerShape(10.dp)

    Column(
        Modifier
            .clip(shape)
            .background(cs.surfaceVariant.copy(alpha = 0.35f))
            .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) cs.primary else cs.outlineVariant, shape)
            .padding(6.dp)
    ) {
        Text(
            m.name,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = cs.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onMonth(m.first) }
                .padding(bottom = 4.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            s.weekdayOrder().forEach { d ->
                Text(
                    s.dowName(d, narrow = true),
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    color = if (s.isWeekend(d)) cs.error else cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
            }
        }
        // Always six rows so every month box has the same height.
        for (r in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0..6) {
                    val idx = r * 7 + c - off
                    val cell = cells.getOrNull(idx)
                    MiniDay(s, cell, today, cell?.let { byDay[it.date] }.orEmpty()) { cell?.let { onDay(it.date) } }
                }
            }
        }
    }
}

@Composable
private fun RowScope.MiniDay(
    s: Settings,
    cell: Cell?,
    today: LocalDate,
    list: List<EventEntity>,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var bg = Color.Transparent
    var fg = cs.onSurface
    var shape = RoundedCornerShape(4.dp)
    var occ: Occasion? = null
    if (cell != null) {
        occ = s.occasionOf(cell.hijri)
        val major = occ?.major == true
        val isToday = cell.date == today
        val inRamadan = s.occasions && cell.hijri.month == 9
        val white = s.whiteDays && cell.hijri.day in 13..15
        if (s.isWeekend(cell.date.dayOfWeek)) fg = cs.error
        if (inRamadan) bg = cs.primary.copy(alpha = 0.14f)
        if (white) bg = cs.secondary.copy(alpha = 0.18f)
        if (s.markers == 1 && list.isNotEmpty()) bg = cs.primary.copy(alpha = (0.15f * list.size + 0.1f).coerceAtMost(0.75f))
        if (major) { bg = cs.tertiary; fg = cs.onTertiary }
        if (isToday) { bg = cs.primary; fg = cs.onPrimary; shape = RoundedCornerShape(50) }
    }

    var m = Modifier.weight(1f).padding(0.5.dp).clip(shape).background(bg)
    if (occ?.major == false && cell?.date != today) m = m.border(BorderStroke(1.dp, cs.tertiary), shape)
    if (cell != null) m = m.clickable(onClick = onClick)
    Box(m.padding(vertical = 1.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // blank cells still reserve the same height as filled ones
            Text(
                if (cell != null) s.num(cell.primary) else "0",
                fontSize = 10.sp,
                color = if (cell != null) fg else Color.Transparent,
                maxLines = 1,
            )
            Box(Modifier.height(3.dp)) {
                if (s.markers == 0 && list.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        list.take(3).forEach { e -> Box(Modifier.size(3.dp).background(eventColor(e.color), CircleShape)) }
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

// ================================================================ COMPACT MONTH (agenda + date picker)

/** Month grid with only the primary day numbers and event dots. Always six rows. */
@Composable
fun CompactMonth(
    s: Settings,
    m: MonthModel,
    today: LocalDate,
    selected: LocalDate?,
    byDay: Map<LocalDate, List<EventEntity>>,
    onPick: (LocalDate) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val cells = remember(s, m) { s.cells(m) }
    val off = s.offset(m.first)
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            s.weekdayOrder().forEach { d ->
                Text(
                    s.dowName(d, narrow = true),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    color = if (s.isWeekend(d)) cs.error else cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
            }
        }
        for (r in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0..6) {
                    val cell = cells.getOrNull(r * 7 + c - off)
                    val isSel = cell != null && cell.date == selected
                    val isToday = cell != null && cell.date == today
                    val list = cell?.let { byDay[it.date] }.orEmpty()
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(1.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) cs.primaryContainer else Color.Transparent)
                            .then(if (cell != null) Modifier.clickable { onPick(cell.date) } else Modifier)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.then(if (isToday) Modifier.background(cs.primary, CircleShape) else Modifier)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    if (cell != null) s.num(cell.primary) else "0",
                                    fontSize = 14.sp,
                                    color = when {
                                        cell == null -> Color.Transparent
                                        isToday -> cs.onPrimary
                                        s.isWeekend(cell.date.dayOfWeek) -> cs.error
                                        else -> cs.onSurface
                                    },
                                )
                            }
                            Box(Modifier.height(5.dp)) {
                                if (list.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        list.take(3).forEach { e -> Box(Modifier.size(4.dp).background(eventColor(e.color), CircleShape)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================================================================ AGENDA: month on top, the day's agenda below

@Composable
fun AgendaScreen(
    s: Settings,
    anchor: LocalDate,
    today: LocalDate,
    events: List<EventEntity>,
    onSelect: (LocalDate) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onEvent: (EventEntity) -> Unit,
) {
    val m = remember(s, anchor) { s.monthOf(anchor) }
    val byDay = remember(events, m) { expand(events, m.first, m.first.plusDays(m.len - 1L)) }
    val dayEvents = remember(events, anchor, s) { expand(events, anchor, anchor)[anchor].orEmpty() }
    val occ = remember(s, anchor) { s.occasionOf(HijriEngine.toHijri(anchor)) }

    Column(Modifier.fillMaxSize()) {
        CompactMonth(s, m, today, anchor, byDay, onSelect)
        HorizontalDivider(Modifier.padding(top = 4.dp))
        LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(16.dp)) {
            item {
                Text(s.fullDate(anchor), style = MaterialTheme.typography.titleMedium)
                s.secondaryText(anchor)?.let {
                    Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                occ?.let {
                    Text(it.label(s), color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 4.dp))
                }
            }
            if (dayEvents.isEmpty()) {
                item {
                    Text(
                        s.t("No events", "لا توجد أحداث"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
            items(dayEvents.size) { i ->
                val e = dayEvents[i]
                EventRow(s, e) { onEvent(e) }
            }
            item {
                OutlinedButton(onClick = { onOpenDay(anchor) }, modifier = Modifier.padding(top = 12.dp)) {
                    Text(s.t("Open day timeline", "عرض اليوم بالساعات"))
                }
            }
        }
    }
}

@Composable
fun EventRow(s: Settings, e: EventEntity, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).background(eventColor(e.color), CircleShape))
        Column(Modifier.padding(horizontal = 12.dp)) {
            Text(e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") })
            val time = if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin) + " – " + s.timeText(e.endMin)
            Text(time, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
