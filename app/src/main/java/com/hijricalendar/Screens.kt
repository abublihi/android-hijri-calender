@file:OptIn(ExperimentalMaterial3Api::class)

package com.hijricalendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

fun eventColor(i: Int) = Color(EVENT_COLORS[i.coerceIn(0, EVENT_COLORS.lastIndex)])

// ================================================================ YEAR OVERVIEW

/**
 * All twelve months on one screen: three columns by four rows (four by three in landscape).
 * The boxes share the available height, so nothing scrolls at normal text sizes. Only when the
 * text is enlarged (system or app setting) does it switch to a scrolling two-column grid.
 */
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
    val currentMonth = remember(s, today) { s.monthOf(today).first }
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (fontScale <= 1.15f) {
            val cols = if (maxWidth > maxHeight) 4 else 3
            val rows = 12 / cols
            Column(
                Modifier.fillMaxSize().padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until cols) {
                            val m = months[r * cols + c]
                            MiniMonth(
                                s, m, today, m.first == currentMonth, byDay, true, onDay, onMonth,
                                Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(months) { m ->
                    MiniMonth(s, m, today, m.first == currentMonth, byDay, false, onDay, onMonth, Modifier)
                }
            }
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
    fill: Boolean,
    onDay: (LocalDate) -> Unit,
    onMonth: (LocalDate) -> Unit,
    modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val cells = remember(s, m) { s.cells(m) }
    val off = s.offset(m.first)
    val shape = RoundedCornerShape(if (fill) 8.dp else 10.dp)
    val titleSize = if (fill) 11.sp else 13.sp

    Column(
        modifier
            .clip(shape)
            .background(if (isCurrent) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceVariant.copy(alpha = 0.35f))
            .border(if (isCurrent) 1.5.dp else 0.5.dp, if (isCurrent) cs.primary else cs.outlineVariant, shape)
            .padding(horizontal = 3.dp, vertical = if (fill) 3.dp else 6.dp)
    ) {
        Text(
            m.name,
            fontSize = titleSize,
            lineHeight = titleSize,
            fontWeight = FontWeight.Bold,
            color = cs.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onMonth(m.first) }
                .padding(start = 3.dp, end = 3.dp, top = 1.dp, bottom = 2.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            s.weekdayOrder().forEach { d ->
                Text(
                    s.dowName(d, narrow = true),
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    textAlign = TextAlign.Center,
                    color = if (s.isWeekend(d)) cs.error else cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
            }
        }
        // Always six rows so every month box has the same layout.
        for (r in 0 until 6) {
            Row(if (fill) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth()) {
                for (c in 0..6) {
                    val cell = cells.getOrNull(r * 7 + c - off)
                    MiniDay(s, cell, today, cell?.let { byDay[it.date] }.orEmpty(), fill) { cell?.let { onDay(it.date) } }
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
    fill: Boolean,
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
    m = if (fill) m.fillMaxHeight() else m.padding(vertical = 3.dp)
    Box(m, contentAlignment = Alignment.Center) {
        Text(
            if (cell != null) s.num(cell.primary) else "0",
            fontSize = 10.sp,
            lineHeight = 10.sp,
            color = if (cell != null) fg else Color.Transparent,
            maxLines = 1,
            softWrap = false,
        )
        if (s.markers == 0 && list.isNotEmpty()) {
            Row(Modifier.align(Alignment.BottomCenter), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                list.take(3).forEach { e -> Box(Modifier.size(2.5.dp).background(eventColor(e.color), CircleShape)) }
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
    selectedDay: LocalDate? = null,
    onDay: (LocalDate) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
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
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            s.weekdayOrder().forEach { d ->
                Text(
                    s.dowName(d).take(if (s.arabic) 6 else 3),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    color = if (s.isWeekend(d)) cs.error else cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f).border(1.dp, cs.outlineVariant.copy(alpha = 0.7f))) {
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                for (c in 0..6) {
                    val idx = r * 7 + c - off
                    if (idx in cells.indices) {
                        val cell = cells[idx]
                        MonthCell(s, cell, today, cell.date == selectedDay, byDay[cell.date].orEmpty(), maxBars) { onDay(cell.date) }
                    } else {
                        val edge = cs.outlineVariant.copy(alpha = 0.7f)
                        Spacer(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(cs.onSurface.copy(alpha = 0.04f))
                                .drawBehind {
                                    val w = 1.dp.toPx()
                                    drawLine(edge, Offset(size.width - w / 2, 0f), Offset(size.width - w / 2, size.height), w)
                                    drawLine(edge, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
                                },
                        )
                    }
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
    val specials = remember(s, cell.date) { s.specialsOn(cell.date, cell.hijri) }
    val isToday = cell.date == today
    val weekend = s.isWeekend(cell.date.dayOfWeek)
    val inRamadan = s.occasions && cell.hijri.month == 9
    val line = cs.outlineVariant.copy(alpha = 0.45f)

    // A soft ring pulses around today's number when today is selected.
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(selected, isToday) {
        if (selected && isToday) {
            repeat(2) {
                pulse.snapTo(0f)
                pulse.animateTo(1f, tween(800))
            }
        }
        pulse.snapTo(1f)
    }

    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(
                when {
                    selected -> cs.primaryContainer.copy(alpha = 0.45f)
                    inRamadan -> cs.primary.copy(alpha = 0.06f)
                    weekend -> cs.onSurface.copy(alpha = 0.03f)
                    else -> Color.Transparent
                }
            )
            .drawBehind {
                val w = 1.dp.toPx()
                drawLine(line, Offset(size.width - w / 2, 0f), Offset(size.width - w / 2, size.height), w)
                drawLine(line, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
                if (selected) {
                    drawRect(cs.primary, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 2.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(24.dp)
                    .drawBehind {
                        val p = pulse.value
                        if (isToday && p < 1f) {
                            drawCircle(
                                cs.primary.copy(alpha = 0.55f * (1f - p)),
                                radius = size.minDimension / 2f * (1f + 1.1f * p),
                            )
                        }
                    }
                    .then(if (isToday) Modifier.background(cs.primary, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s.num(cell.primary),
                    fontSize = 13.sp,
                    fontWeight = if (isToday || occ?.major == true) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        isToday -> cs.onPrimary
                        occ?.major == true -> cs.tertiary
                        weekend -> cs.error
                        else -> cs.onSurface
                    },
                )
            }
            Spacer(Modifier.weight(1f))
            if (cell.secondary != null) {
                Text(s.num(cell.secondary), fontSize = 10.sp, color = cs.onSurfaceVariant, maxLines = 1)
            }
        }
        if (occ != null) {
            Text(occ.label(s), fontSize = 9.sp, color = cs.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(Modifier.fillMaxWidth().clipToBounds()) {
            val shownSpecials = specials.take(maxBars)
            shownSpecials.forEach { sp ->
                val col = if (sp.kind == SpecialKind.SCHOOL) cs.secondary else cs.tertiary
                Row(
                    Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(4.dp))
                        .background(col.copy(alpha = 0.16f)),
                ) {
                    Box(Modifier.width(2.5.dp).fillMaxHeight().background(col))
                    Text(sp.label(s), fontSize = 9.sp, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.padding(horizontal = 3.dp))
                }
            }
            val room = (maxBars - shownSpecials.size).coerceAtLeast(0)
            events.take(room).forEach { e ->
                val col = eventColor(e.color)
                Row(
                    Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(4.dp))
                        .background(col.copy(alpha = 0.16f)),
                ) {
                    Box(Modifier.width(2.5.dp).fillMaxHeight().background(col))
                    Text(
                        e.title,
                        fontSize = 9.sp,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.padding(horizontal = 3.dp),
                    )
                }
            }
            if (events.size > room) {
                Text(
                    "+" + s.num(events.size - room) + " " + s.t("more", "أخرى"),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant,
                )
            }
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
                s.specialsOn(anchor, HijriEngine.toHijri(anchor)).forEach {
                    Text(it.label(s), color = if (it.kind == SpecialKind.SCHOOL) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 4.dp))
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
