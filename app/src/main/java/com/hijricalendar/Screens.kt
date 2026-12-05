@file:OptIn(ExperimentalMaterial3Api::class)

package com.hijricalendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
                YearLegend(s)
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

/** Colour key under the year overview. */
@Composable
private fun YearLegend(s: Settings) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
        listOf(
            cs.primary to s.t("Today", "اليوم"),
            cs.tertiary to s.t("Holidays", "الإجازات"),
            cs.secondary to s.t("School", "الدراسة"),
        ).forEach { (c, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(8.dp).background(c, CircleShape))
                Text(label, fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1)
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
    val shape = RoundedCornerShape(if (fill) 14.dp else 18.dp)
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
        val sp = s.specialsOn(cell.date, cell.hijri)
        val holiday = sp.any { it.kind == SpecialKind.HOLIDAY }
        val school = sp.any { it.kind == SpecialKind.SCHOOL }
        val major = occ?.major == true || holiday
        val isToday = cell.date == today
        val inRamadan = s.occasions && cell.hijri.month == 9
        val white = s.whiteDays && cell.hijri.day in 13..15
        if (s.isWeekend(cell.date.dayOfWeek)) fg = cs.error
        if (inRamadan) bg = cs.primary.copy(alpha = 0.14f)
        if (white) bg = cs.secondary.copy(alpha = 0.18f)
        if (s.markers == 1 && list.isNotEmpty()) bg = cs.primary.copy(alpha = (0.15f * list.size + 0.1f).coerceAtMost(0.75f))
        if (school && !major) bg = cs.secondary.copy(alpha = 0.24f)
        if (major) { bg = cs.tertiary.copy(alpha = 0.26f); fg = cs.tertiary }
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
    val specials = remember(s, cells) { cells.map { s.specialsOn(it.date, it.hijri) } }
    // With no general event in the month the cells have room for the titles of personal events.
    val showTitles = specials.all { it.isEmpty() }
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
                        val mine = specials[idx]
                        val bands = mine.map { sp ->
                            val prev = idx > 0 && c > 0 && specials[idx - 1].any { it.ar == sp.ar && it.kind == sp.kind }
                            val next = idx < cells.lastIndex && c < 6 && specials[idx + 1].any { it.ar == sp.ar && it.kind == sp.kind }
                            Band(sp, !prev, !next)
                        }
                        MonthCell(s, cell, today, cell.date == selectedDay, byDay[cell.date].orEmpty(), bands, showTitles, maxBars) { onDay(cell.date) }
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

/** One general-event band on a day: the label shows on the first day of a run in the row. */
private class Band(val sp: Special, val start: Boolean, val end: Boolean)

@Composable
private fun RowScope.MonthCell(
    s: Settings,
    cell: Cell,
    today: LocalDate,
    selected: Boolean,
    events: List<EventEntity>,
    bands: List<Band>,
    showTitles: Boolean,
    maxBars: Int,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val occ = s.occasionOf(cell.hijri)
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
                    selected -> cs.primaryContainer.copy(alpha = 0.55f)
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
            .padding(top = 2.dp, bottom = 2.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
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
                    fontSize = 14.sp,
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
            // Small second-calendar number with the day's event dots on the same line.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!showTitles) {
                    events.take(3).forEach { e -> Box(Modifier.size(4.dp).background(eventColor(e.color), CircleShape)) }
                }
                if (cell.secondary != null) {
                    Text(s.num(cell.secondary), fontSize = 10.sp, color = cs.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        if (occ != null) {
            Text(
                occ.label(s), fontSize = 9.sp, color = cs.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 3.dp),
            )
        }
        Column(Modifier.fillMaxWidth().clipToBounds()) {
            val shownBands = bands.take(maxBars)
            shownBands.forEach { b ->
                val col = if (b.sp.kind == SpecialKind.SCHOOL) cs.secondary else cs.tertiary
                val r = 6.dp
                val shape = RoundedCornerShape(
                    topStart = if (b.start) r else 0.dp, bottomStart = if (b.start) r else 0.dp,
                    topEnd = if (b.end) r else 0.dp, bottomEnd = if (b.end) r else 0.dp,
                )
                Box(
                    Modifier
                        .padding(top = 2.dp, start = if (b.start) 2.dp else 0.dp, end = if (b.end) 2.dp else 0.dp)
                        .fillMaxWidth()
                        .height(15.dp)
                        .clip(shape)
                        .background(col.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (b.start) {
                        Text(
                            b.sp.label(s), fontSize = 9.sp, color = col, maxLines = 1, softWrap = false,
                            overflow = TextOverflow.Clip, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
            val room = (maxBars - shownBands.size).coerceAtLeast(0)
            if (showTitles) {
                events.take(room).forEach { e ->
                    val col = eventColor(e.color)
                    Row(
                        Modifier
                            .padding(top = 2.dp, start = 3.dp, end = 3.dp)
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
                        modifier = Modifier.padding(horizontal = 3.dp),
                    )
                }
            }
        }
    }
}

/** Bottom card for the selected day in the month view: date, general events and the day's events. */
@Composable
fun DaySheet(
    s: Settings,
    day: LocalDate,
    today: LocalDate,
    events: List<EventEntity>,
    onOpen: () -> Unit,
    onEvent: (EventEntity) -> Unit,
    modifier: Modifier = Modifier,
    onToday: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val tn = tones()
    val h = remember(s, day) { HijriEngine.toHijri(day) }
    val specials = remember(s, day) { s.specialsOn(day, h) }
    val occ = s.occasionOf(h)
    val list = remember(events, day) { expand(events, day, day)[day].orEmpty() }
    val k = remember(day) { Stars.at(day) }
    val entry = s.seasonEntry(day)
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = cs.surfaceContainerLowest,
        shadowElevation = 12.dp,
    ) {
        Column(
            Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(cs.outlineVariant))
            // Header: the date opens the day; "Today" jumps back when another day is chosen.
            Row(Modifier.fillMaxWidth().clickable(onClick = onOpen), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    s.dowName(day.dayOfWeek) + " " + if (s.hijriPrimary) "${s.num(h.day)} ${s.hijriMonthName(h.month)}" else "${s.num(day.dayOfMonth)} ${s.gregMonthName(day.monthValue)}",
                    Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(s.secondaryText(day), relativeDay(s, day, today)).joinToString(" · "),
                    fontSize = 12.5.sp, color = cs.onSurfaceVariant, maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clipToBounds()) {
                if (day != today && onToday != null) {
                    Text(
                        s.t("Back to today", "العودة لليوم"),
                        Modifier.clip(RoundedCornerShape(13.dp)).border(1.dp, cs.primary, RoundedCornerShape(13.dp)).clickable(onClick = onToday)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.primary, maxLines = 1,
                    )
                }
                occ?.let { DChip(it.label(s), tn.goldC, tn.gold) }
                specials.forEach { sp -> DChip(sp.label(s), if (sp.kind == SpecialKind.SCHOOL) tn.tealC else tn.goldC, if (sp.kind == SpecialKind.SCHOOL) tn.teal else tn.gold) }
                if (s.starsSeason) DChip(
                    SEASONS[k.season].name(s) + " · " + s.t("${s.num(k.seasonDay)} of ${s.num(k.seasonLen)}", "${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"),
                    tn.seaC, tn.sea, Ic.starFilled,
                )
                if (s.starsNawh) DChip(
                    NAWHS[k.nawh].name(s) + " · " + s.t("${s.num(k.nawhDay)} of ${s.num(k.nawhLen)}", "${s.num(k.nawhDay)} من ${s.num(k.nawhLen)}"),
                    tn.stC, tn.st, Ic.moon,
                )
            }
            entry?.let { (sd, def) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tn.seaC).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconTile(Ic.star, cs.surfaceContainerLowest, tn.sea)
                    Column(Modifier.weight(1f)) {
                        Text(s.t("${def.name(s)} begins", "دخول ${def.name(s)}"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = tn.sea)
                        Text(s.t("${s.num(sd.seasonLen)} days", "${s.num(sd.seasonLen)} يومًا"), fontSize = 12.5.sp, color = tn.sea)
                    }
                }
            }
            if (list.isEmpty() && entry == null) {
                Text(s.t("No events", "لا أحداث"), fontSize = 13.sp, color = cs.onSurfaceVariant)
            }
            list.forEach { e ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(18.dp))
                        .clickable { onEvent(e) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.width(5.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(eventColor(e.color)))
                    Column(Modifier.weight(1f)) {
                        Text(e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin) + " – " + s.timeText(e.endMin),
                            fontSize = 12.5.sp, color = cs.onSurfaceVariant, maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** "Today", "Tomorrow", "in 2 days", "3 days ago" (Arabic with its dual and plural forms). */
internal fun relativeDay(s: Settings, day: LocalDate, today: LocalDate): String {
    val n = java.time.temporal.ChronoUnit.DAYS.between(today, day).toInt()
    val a = kotlin.math.abs(n)
    fun arDays(x: Int) = when {
        x == 1 -> "يوم"
        x == 2 -> "يومين"
        x in 3..10 -> "${s.num(x)} أيام"
        else -> "${s.num(x)} يومًا"
    }
    return when (n) {
        0 -> s.t("Today", "اليوم")
        1 -> s.t("Tomorrow", "غدًا")
        -1 -> s.t("Yesterday", "أمس")
        else -> if (n > 0) s.t("in $a days", "بعد ${arDays(a)}") else s.t("$a days ago", "قبل ${arDays(a)}")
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
    today: LocalDate,
    events: List<EventEntity>,
    jumpTick: Int,
    onVisibleDay: (LocalDate) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onEvent: (EventEntity) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    // One continuous list, like Google Calendar's schedule view: a year back, and it keeps growing forward.
    var forwardDays by remember { mutableStateOf(400) }
    val from = today.minusDays(365)
    val to = today.plusDays(forwardDays.toLong())

    class DayItem(val date: LocalDate, val events: List<EventEntity>, val specials: List<Special>, val occ: Occasion?, val starLine: String?, val entry: Pair<StarDay, SeasonDef>?)
    val rows: List<Any> = remember(events, s, forwardDays, today) {
        val byDay = expand(events, from, to)
        val out = ArrayList<Any>()
        var lastMonth = Int.MIN_VALUE
        var d = from
        while (!d.isAfter(to)) {
            val h = HijriEngine.toHijri(d)
            val evs = byDay[d].orEmpty()
            val sp = s.specialsOn(d, h)
            val oc = s.occasionOf(h)
            val entry = s.seasonEntry(d)
            if (evs.isNotEmpty() || sp.isNotEmpty() || oc != null || entry != null || d == today) {
                val mi = s.monthIndex(d)
                if (mi != lastMonth) { out.add(mi); lastMonth = mi }
                out.add(DayItem(d, evs.sortedWith(compareBy({ !it.allDay }, { it.startMin })), sp, oc, s.starLine(d), entry))
            }
            d = d.plusDays(1)
        }
        out
    }

    fun indexOfDay(day: LocalDate): Int {
        val i = rows.indexOfFirst { it is DayItem && !it.date.isBefore(day) }
        return if (i < 0) rows.lastIndex else if (i > 0 && rows[i - 1] is Int) i - 1 else i
    }

    val state = rememberLazyListState()
    // Start on today, and jump back to it when the Today button is pressed.
    LaunchedEffect(jumpTick) { state.scrollToItem(maxOf(indexOfDay(today), 0)) }

    // Tell the title which month is at the top, and load further ahead near the end.
    val onVisible by rememberUpdatedState(onVisibleDay)
    LaunchedEffect(state, rows) {
        snapshotFlow { state.firstVisibleItemIndex }.collect { i ->
            val r = rows.getOrNull(i)
            val day = when (r) {
                is DayItem -> r.date
                is Int -> (rows.getOrNull(i + 1) as? DayItem)?.date
                else -> null
            }
            if (day != null) onVisible(day)
            if (i >= rows.size - 12) forwardDays += 365
        }
    }

    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(bottom = 96.dp)) {
        items(rows.size) { idx ->
            val r = rows[idx]
            if (r is Int) {
                val first = s.monthStartOf(r)
                val title = s.monthOf(first).title
                Text(
                    title,
                    fontFamily = Amiri, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    color = cs.primary,
                    modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 2.dp),
                )
            } else if (r is DayItem) {
                val isToday = r.date == today
                val tn = tones()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (isToday) cs.surfaceVariant else Color.Transparent)
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        Modifier.width(60.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpenDay(r.date) }.padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            s.num(if (s.hijriPrimary) HijriEngine.toHijri(r.date).day else r.date.dayOfMonth),
                            fontFamily = Amiri, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold,
                            color = if (s.isWeekend(r.date.dayOfWeek) && !isToday) tn.wk else cs.primary,
                        )
                        Text(
                            s.dowName(r.date.dayOfWeek, narrow = false),
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            color = if (isToday) cs.primary else cs.onSurfaceVariant,
                            maxLines = 1,
                        )
                        s.secondaryText(r.date)?.let {
                            val short = if (s.hijriPrimary) "${s.num(r.date.dayOfMonth)} ${s.gregMonthName(r.date.monthValue)}"
                            else HijriEngine.toHijri(r.date).let { h -> "${s.num(h.day)} ${s.hijriMonthName(h.month)}" }
                            Text(short, fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        r.starLine?.let { Text(it, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = tn.sea) }
                        if (r.occ != null || r.specials.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clipToBounds()) {
                                r.occ?.let { DChip(it.label(s), tn.goldC, tn.gold, Ic.moon) }
                                r.specials.forEach { sp ->
                                    val school = sp.kind == SpecialKind.SCHOOL
                                    DChip(sp.label(s), if (school) tn.tealC else tn.goldC, if (school) tn.teal else tn.gold, if (school) Ic.school else Ic.flag)
                                }
                            }
                        }
                        r.entry?.let { (k, def) ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tn.seaC).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                IconTile(Ic.star, cs.surfaceContainerLowest, tn.sea)
                                Column(Modifier.weight(1f)) {
                                    Text(s.t("${def.name(s)} begins", "دخول ${def.name(s)}"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = tn.sea)
                                    Text(s.t("${s.num(k.seasonLen)} days", "${s.num(k.seasonLen)} يومًا"), fontSize = 12.5.sp, color = tn.sea)
                                }
                            }
                        }
                        r.events.forEach { e ->
                            val time = if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin) + " – " + s.timeText(e.endMin)
                            AgendaChip(e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }, eventColor(e.color), time) { onEvent(e) }
                        }
                        if (r.events.isEmpty() && r.specials.isEmpty() && r.occ == null && r.entry == null) {
                            Text(s.t("No events", "لا توجد أحداث"), color = cs.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Event card of the agenda: white, thin border, colour bar on the start side, title and time. */
@Composable
private fun AgendaChip(title: String, color: Color, time: String?, onClick: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(18.dp))
            .background(cs.surfaceContainerLowest)
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.width(5.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(color))
        Column {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (time != null) Text(time, fontSize = 13.sp, color = cs.onSurfaceVariant)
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
