@file:OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.hijricalendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.material3.Icon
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
 * All twelve months on one screen (design: Year, and LYear on wide screens): legend chips on top, then
 * columns of month cards. The number of columns follows the width and the text size (four on a foldable
 * or tablet, three on a phone, two on a phone with large text); every card in a row has the same height,
 * and the day cells grow with the card (15 dp on a phone up to the design's 22 dp on wide screens).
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
        val wide = maxWidth >= 600.dp
        val side = if (wide) 20.dp else 14.dp
        val gap = if (wide) 10.dp else 8.dp
        val avail = maxWidth - side * 2
        // A card needs about 104 dp at normal text size; 2, 3 and 4 columns all divide the twelve months.
        val fit = (avail / (104.dp * fontScale.coerceAtLeast(1f))).toInt()
        val cols = when {
            fit >= 4 -> 4
            fit == 3 -> 3
            else -> 2
        }
        val cardW = (avail - gap * (cols - 1)) / cols
        val pad = if (wide) 10.dp else 7.dp
        val cellW = (cardW - pad * 2) / 7
        val cellH = cellW.coerceIn(15.dp, 24.dp)
        val big = cellH >= 20.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = LocalBarInset.current)) {
            YearLegend(s, side)
            Column(Modifier.padding(horizontal = side).padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
                for (r in 0 until 12 / cols) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (c in 0 until cols) {
                            val m = months[r * cols + c]
                            MiniMonth(
                                s, m, today, m.first == currentMonth, byDay, onDay, onMonth,
                                Modifier.weight(1f).fillMaxHeight(),
                                cellH = cellH, big = big, pad = pad,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Colour key above the year: one chip per layer that is switched on. */
@Composable
private fun YearLegend(s: Settings, side: androidx.compose.ui.unit.Dp = 14.dp) {
    val tn = tones()
    val items = buildList {
        if (s.country != 0 && s.holidays) add(BandKind.HOLIDAY to s.t("Official holidays", "العطل الرسمية"))
        if (s.country == 1 && s.schoolCalendar) add(BandKind.SCHOOL to s.t("School", "الدراسي"))
        if (s.occasions) add(BandKind.RAMADAN to s.t("Ramadan", "رمضان"))
    }
    if (items.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = side, end = side, top = 2.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { (k, label) ->
            val (fill, text) = bandColors(k, tn)
            Row(
                Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(fill).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(bandAccent(k, tn)))
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = text, maxLines = 1)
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
    onDay: (LocalDate) -> Unit,
    onMonth: (LocalDate) -> Unit,
    modifier: Modifier,
    cellH: androidx.compose.ui.unit.Dp = 15.dp,
    big: Boolean = false,
    pad: androidx.compose.ui.unit.Dp = 7.dp,
) {
    val cs = MaterialTheme.colorScheme
    val tn = tones()
    val cells = remember(s, m) { s.cells(m) }
    // Phone cards: 9.5 sp numbers in 15 dp cells; wide cards follow the LYear design (11.5 sp, 22 dp, title 14 sp).
    val numSp = if (big) 11.5.sp else 9.5.sp
    val titleSp = if (big) 14.sp else 13.sp
    val off = s.offset(m.first)
    val rows = (off + cells.size + 6) / 7
    val bands = remember(s, cells) {
        val around = listOf(m.first.minusDays(1)) + cells.map { it.date } + m.first.plusDays(m.len.toLong())
        around.map { d -> s.topBand(d, HijriEngine.toHijri(d)) }
    }
    val shape = RoundedCornerShape(if (big) 22.dp else 20.dp)
    val tight = androidx.compose.material3.LocalTextStyle.current.merge(Tight)

    Column(
        modifier
            .clip(shape)
            .background(if (isCurrent) cs.primaryContainer else cs.surfaceContainerLowest)
            .border(1.dp, if (isCurrent) cs.primary else cs.outlineVariant, shape)
            .clickable { onMonth(m.first) }
            .padding(start = pad, end = pad, top = 10.dp, bottom = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 5.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    append(m.name)
                    // The month's number, small, so the name keeps its room in the narrow card.
                    if (s.monthNumber) withStyle(androidx.compose.ui.text.SpanStyle(fontSize = if (big) 11.sp else 10.sp, fontWeight = FontWeight.Medium)) { append(" (" + s.num(m.number) + ")") }
                },
                Modifier.weight(1f),
                fontSize = titleSp, lineHeight = titleSp * 1.2f, fontWeight = FontWeight.Bold,
                color = if (isCurrent) cs.onPrimaryContainer else cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(s.num(m.len), fontSize = if (big) 10.5.sp else 9.sp, lineHeight = 12.sp, color = if (isCurrent) cs.onPrimaryContainer else cs.onSurfaceVariant)
        }
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth().padding(bottom = 1.dp)) {
                for (c in 0..6) {
                    val i = r * 7 + c - off
                    val cell = cells.getOrNull(i)
                    if (cell == null) { Spacer(Modifier.weight(1f).height(cellH)); continue }
                    val b = bands[i + 1]
                    val joinS = b != null && c > 0 && bands[i] == b
                    val joinE = b != null && c < 6 && bands[i + 2] == b
                    val isToday = cell.date == today
                    val weekend = s.isWeekend(cell.date.dayOfWeek)
                    val occ = s.occasionOf(cell.hijri)
                    val list = byDay[cell.date].orEmpty()
                    val (fill, bandText) = if (b != null) bandColors(b.kind, tn) else (Color.Transparent to cs.onSurface)
                    val heat = s.markers == 1 && list.isNotEmpty()
                    Box(
                        Modifier
                            .weight(1f)
                            .height(cellH)
                            .clip(
                                RoundedCornerShape(
                                    topStart = if (joinS) 0.dp else cellH * 0.4f, bottomStart = if (joinS) 0.dp else cellH * 0.4f,
                                    topEnd = if (joinE) 0.dp else cellH * 0.4f, bottomEnd = if (joinE) 0.dp else cellH * 0.4f,
                                )
                            )
                            .background(if (heat && b == null) cs.primary.copy(alpha = (0.15f * list.size + 0.1f).coerceAtMost(0.6f)) else fill)
                            .clickable { onDay(cell.date) }
                            .semantics { contentDescription = s.daySpoken(cell.date, cell.hijri, today, list) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isToday) {
                            Box(Modifier.size(cellH).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
                                Text(s.num(cell.primary), fontSize = numSp * 0.95f, lineHeight = numSp, fontWeight = FontWeight.Bold, color = cs.onPrimary, style = tight, maxLines = 1, softWrap = false)
                            }
                        } else {
                            Text(
                                s.num(cell.primary),
                                fontSize = numSp, lineHeight = numSp * 1.05f, style = tight, maxLines = 1, softWrap = false,
                                fontWeight = if (b?.kind == BandKind.HOLIDAY || occ?.major == true) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    b != null -> bandText
                                    occ?.major == true -> tn.gold
                                    weekend -> tn.wk
                                    isCurrent -> cs.onPrimaryContainer
                                    else -> cs.onSurface
                                },
                            )
                        }
                        if (s.markers == 0 && list.isNotEmpty() && !isToday) {
                            Box(Modifier.align(Alignment.BottomCenter).size(3.dp).clip(CircleShape).background(eventColor(list[0].color)))
                        }
                    }
                }
            }
        }
    }
}

/**
 * What a screen reader says for a day in a grid: the full date in both calendars, today, the
 * day's events, then the occasion and holidays («الاثنين، ٢٧ جمادى الآخرة ١٤٤٨، ٧ ديسمبر ٢٠٢٦، اليوم، حدثين: …»).
 * The grid itself shows only the day numbers, which say nothing on their own.
 */
internal fun Settings.daySpoken(d: LocalDate, h: HijriDate, today: LocalDate, events: List<EventEntity>): String {
    val parts = mutableListOf(fullDate(d))
    secondaryText(d)?.let { parts += it }
    if (d == today) parts += t("Today", "اليوم")
    if (events.isNotEmpty()) {
        val titles = events.take(3).joinToString(t(", ", "، ")) { it.title.ifBlank { t("(No title)", "(بدون عنوان)") } }
        parts += eventCount(events.size) + ": " + titles
    }
    occasionOf(h)?.let { parts += it.label(this) }
    specialsOn(d, h).forEach { parts += it.label(this) }
    return parts.joinToString(t(", ", "، "))
}

/** Text style without the font's extra top and bottom padding, centred in its line (small labels). */
internal val Tight = androidx.compose.ui.text.TextStyle(
    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
        alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
        trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
    ),
)

/** Dot colour of a band kind in the legend. */
fun bandAccent(k: BandKind, tn: Tones): Color = when (k) {
    BandKind.HOLIDAY -> if (tn.dark) Color(0xFFE9B65A) else Color(0xFFB88A1E)
    BandKind.SCHOOL -> if (tn.dark) Color(0xFF3DBBCB) else Color(0xFF14A3B3)
    BandKind.EXAM -> if (tn.dark) Color(0xFFE86FA0) else Color(0xFFD6457F)
    BandKind.RAMADAN -> if (tn.dark) Color(0xFF5FD0B4) else Color(0xFF0E7C66)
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
    val tn = tones()
    val m = remember(s, anchor) { s.monthOf(anchor) }
    val cells = remember(s, m) { s.cells(m) }
    val byDay = remember(events, m) { expand(events, m.first, m.first.plusDays(m.len - 1L)) }
    val off = s.offset(m.first)
    val rows = (off + cells.size + 6) / 7
    // The general event drawn as a band on each day (one per day, by priority), including the day before
    // and after the month so the ends of a band are rounded only where it really starts or ends. The user's
    // events come first: a day with events shows its title pill, and the band breaks around it.
    val bands = remember(s, cells, byDay) {
        val around = listOf(m.first.minusDays(1)) + cells.map { it.date } + m.first.plusDays(m.len.toLong())
        around.map { d -> if (byDay[d].isNullOrEmpty()) s.topBand(d, HijriEngine.toHijri(d)) else null }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        // Full weekday names when every one fits its column, otherwise the short names (no article).
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val headStyle = androidx.compose.material3.LocalTextStyle.current.merge(androidx.compose.ui.text.TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        val colPx = with(LocalDensity.current) { (maxWidth / 7 - 4.dp).toPx() }
        val days = s.weekdayOrder()
        val names = remember(s.arabic, colPx, days) {
            val full = days.map { s.dowName(it) }
            val short = days.map { s.dowShort(it) }
            when {
                full.all { measurer.measure(it, headStyle).size.width <= colPx } -> full
                short.all { measurer.measure(it, headStyle).size.width <= colPx } -> short
                else -> days.map { s.dowLetter(it) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            days.forEachIndexed { i, d ->
                Text(
                    names[i],
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    color = if (s.isWeekend(d)) tn.wk else cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        }
        // The chosen day's mint square glides from day to day (design: transitions, 220 ms).
        val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        val cellH = monthCell()
        val k = gridScale()
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cw = maxWidth / 7
            val selIdx = if (selectedDay == null) -1 else cells.indexOfFirst { it.date == selectedDay }
            if (selIdx >= 0) {
                val pos = selIdx + off
                val c = pos % 7
                val tx = if (rtl) maxWidth - cw * (c + 1) else cw * c
                val ty = (cellH + 2.dp) * (pos / 7)
                val ax by androidx.compose.animation.core.animateDpAsState(tx, tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "selX")
                val ay by androidx.compose.animation.core.animateDpAsState(ty, tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "selY")
                Box(
                    Modifier
                        .align(androidx.compose.ui.AbsoluteAlignment.TopLeft)
                        .absoluteOffset(x = ax + 1.dp, y = ay)
                        .size(cw - 2.dp, cellH)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cs.primaryContainer),
                )
            }
            Column {
            for (r in 0 until rows) {
                Box(Modifier.fillMaxWidth().height(cellH + 2.dp).padding(bottom = 2.dp)) {
                    Row(Modifier.fillMaxSize()) {
                        for (c in 0..6) {
                            val idx = r * 7 + c - off
                            if (idx in cells.indices) {
                                val cell = cells[idx]
                                MonthCell(s, cell, today, cell.date == selectedDay, byDay[cell.date].orEmpty(), bands[idx + 1] != null) { onDay(cell.date) }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    // Bands across the row: one segment per run of days with the same general event.
                    Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 3.dp)) {
                        var c = 0
                        while (c < 7) {
                            val idx = r * 7 + c - off
                            val b = if (idx in cells.indices) bands[idx + 1] else null
                            if (b == null) { Spacer(Modifier.weight(1f)); c++; continue }
                            var c1 = c
                            while (c1 + 1 < 7 && (r * 7 + c1 + 1 - off) in cells.indices && bands[r * 7 + c1 + 1 - off + 1] == b) c1++
                            val starts = bands[idx] != b
                            val ends = bands[r * 7 + c1 - off + 2] != b
                            val cnt = c1 - c + 1
                            val (fill, text) = bandColors(b.kind, tn)
                            val round = 7.5.dp
                            Box(
                                Modifier
                                    .weight(cnt.toFloat())
                                    .padding(horizontal = 2.dp)
                                    .height(15.dp * k)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = if (starts) round else 3.dp, bottomStart = if (starts) round else 3.dp,
                                            topEnd = if (ends) round else 3.dp, bottomEnd = if (ends) round else 3.dp,
                                        )
                                    )
                                    .background(fill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    shortLabel(b.label, cnt), fontSize = 9.5.sp, lineHeight = 11.sp, style = androidx.compose.material3.LocalTextStyle.current.merge(Tight),
                                    fontWeight = FontWeight.Bold, color = text,
                                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 3.dp),
                                )
                            }
                            c = c1 + 1
                        }
                    }
                }
            }

            }
        }
    }
}

/**
 * Band label for a run of [cells] days: without the bracketed part, and for one or two days without
 * the leading "break"/"start" word, so it fits ("إجازة الخريف (مدارس)" → "إجازة الخريف" → "الخريف").
 */
internal fun shortLabel(label: String, cells: Int): String {
    var t = label.replace(Regex("\\s*\\(.*?\\)"), "").trim()
    if (cells < 3) {
        val words = t.split(" ")
        if (words.size > 1 && words[0] in setOf("إجازة", "بداية", "عودة")) t = words.drop(1).joinToString(" ")
        else if (words.size > 1 && words.last().lowercase() in setOf("break", "begins", "holiday")) t = words.dropLast(1).joinToString(" ")
    }
    return t
}

/** Height of a day in the month grid (design: 68). */
internal val MONTH_CELL = 68.dp

/**
 * How much the month grid's fixed boxes grow with the system font size (1 at normal text, at most 1.5).
 * With large text the numbers, the Gregorian line, the bands and the event pills need taller boxes, or they
 * were cut and the pills covered the Gregorian numbers.
 */
@Composable
internal fun gridScale(): Float = LocalDensity.current.fontScale.coerceIn(1f, 1.5f)

/** Height of a day in the month grid at the current font size. */
@Composable
internal fun monthCell(): androidx.compose.ui.unit.Dp = MONTH_CELL * gridScale()

/** Kinds of general event drawn as bands, in priority order. */
enum class BandKind { HOLIDAY, EXAM, SCHOOL, RAMADAN }

data class DayBandInfo(val label: String, val kind: BandKind)

/** The one band a day shows: holiday first, then school, then the month of Ramadan. */
fun Settings.topBand(d: LocalDate, h: HijriDate): DayBandInfo? {
    val sp = specialsOn(d, h)
    sp.firstOrNull { it.kind == SpecialKind.HOLIDAY }?.let { return DayBandInfo(it.label(this), BandKind.HOLIDAY) }
    sp.firstOrNull { it.kind == SpecialKind.SCHOOL }?.let { return DayBandInfo(it.label(this), BandKind.SCHOOL) }
    if (occasions && h.month == 9) return DayBandInfo(t("Ramadan", "رمضان"), BandKind.RAMADAN)
    return null
}

/** Fill and text colour of a band (design: bands.py). */
fun bandColors(k: BandKind, tn: Tones): Pair<Color, Color> = if (tn.dark) when (k) {
    BandKind.HOLIDAY -> Color(0xFF3A2E12) to Color(0xFFF3C873)
    BandKind.SCHOOL -> Color(0xFF12383D) to Color(0xFF7FD6E2)
    BandKind.EXAM -> Color(0xFF43182C) to Color(0xFFF59AC0)
    BandKind.RAMADAN -> Color(0xFF174D40) to Color(0xFFC4F3E4)
} else when (k) {
    BandKind.HOLIDAY -> Color(0xFFF6E8C7) to Color(0xFF6E4C08)
    BandKind.SCHOOL -> Color(0xFFD2EEF1) to Color(0xFF0A5C66)
    BandKind.EXAM -> Color(0xFFFADCE8) to Color(0xFF8C1F4F)
    BandKind.RAMADAN -> Color(0xFFD3EEE4) to Color(0xFF05382D)
}

/**
 * One day of the month (design: Month): Hijri number, the Gregorian number small with up to three event
 * dots, today in a filled circle, the chosen day on a mint rounded square. A day without a band shows the
 * title of its first event as a small pill.
 */
@Composable
private fun RowScope.MonthCell(
    s: Settings,
    cell: Cell,
    today: LocalDate,
    selected: Boolean,
    events: List<EventEntity>,
    hasBand: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tn = tones()
    val occ = s.occasionOf(cell.hijri)
    val isToday = cell.date == today
    val weekend = s.isWeekend(cell.date.dayOfWeek)
    val holiday = occ?.major == true || s.specialsOn(cell.date, cell.hijri).any { it.kind == SpecialKind.HOLIDAY }
    val seasonStart = remember(cell.date, s.starsSeason) { s.starsSeason && Stars.at(cell.date).isSeasonStart }
    val white = s.whiteDays && cell.hijri.day in 13..15
    val pill = !hasBand && events.isNotEmpty()
    val k = gridScale()

    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(horizontal = 1.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = s.daySpoken(cell.date, cell.hijri, today, events)
                this.selected = selected
            },
    ) {
        if (seasonStart) {
            Icon(Ic.starFilled, contentDescription = null, tint = tn.sea, modifier = Modifier.padding(start = 6.dp, top = 5.dp).size(8.dp))
        } else if (white) {
            Box(Modifier.padding(start = 7.dp, top = 6.dp).size(5.dp).clip(CircleShape).background(tn.gold))
        }
        Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.height(30.dp * k).then(if (isToday) Modifier.size(30.dp * k).clip(CircleShape).background(cs.primary) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s.num(cell.primary),
                    fontSize = if (isToday) 16.sp else 16.5.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        isToday -> cs.onPrimary
                        holiday -> tn.gold
                        weekend -> tn.wk
                        else -> cs.onSurface
                    },
                )
            }
            // Tight style: the Arabic font's tall line box otherwise pushes the digits below this row and cuts them.
            Row(Modifier.height(14.dp * k), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (cell.secondary != null) {
                    Text(
                        s.num(cell.secondary), fontSize = 10.sp, lineHeight = 12.sp, style = androidx.compose.material3.LocalTextStyle.current.merge(Tight), maxLines = 1, softWrap = false,
                        color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    )
                }
                if (!pill) events.take(3).forEach { e -> Box(Modifier.size(5.dp).clip(CircleShape).background(eventColor(e.color))) }
            }
        }
        if (pill) {
            val col = eventColor(events[0].color)
            Text(
                events[0].title.ifBlank { s.t("(No title)", "(بدون عنوان)") } + if (events.size > 1) " +" + s.num(events.size - 1) else "",
                fontSize = 9.5.sp, lineHeight = 15.sp, style = androidx.compose.material3.LocalTextStyle.current.merge(Tight), fontWeight = FontWeight.SemiBold, color = cs.onSurface,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 3.dp, end = 3.dp, bottom = 3.dp)
                    .fillMaxWidth()
                    .height(15.dp * k)
                    .clip(RoundedCornerShape(8.dp))
                    .background(col.copy(alpha = if (tn.dark) 0.25f else 0.15f))
                    .padding(horizontal = 5.dp),
            )
        }
    }
}

/**
 * The day card's title: the weekday, and the day with its month («الاثنين», «٢٧ جمادى الآخرة»), with the
 * month's short name for when there is no room («٢٧ جمادى ٢»).
 */
internal class DayTitle(val dow: String, val date: String, val short: String) {
    val line get() = "$dow $date"
    /** What the title falls back to, in order, when [line] does not fit even at its smallest size. */
    val fallbacks: List<FitStep>
        get() = buildList {
            if (short != date) add(FitStep("$dow $short", 1, 10.sp))
            add(FitStep("$dow\n$short", 2, 12.sp))
            add(FitStep("$dow\n$short", 3, 10.sp))
        }
    /** Every text the title can show. */
    val forms get() = listOf(line, "$dow $short", "$dow\n$short").distinct()
}

internal fun Settings.dayHeader(day: LocalDate, h: HijriDate = HijriEngine.toHijri(day)): DayTitle =
    if (hijriPrimary) DayTitle(dowName(day.dayOfWeek), "${num(h.day)} ${hijriMonthName(h.month)}", "${num(h.day)} ${hijriMonthShort(h.month)}")
    else "${num(day.dayOfMonth)} ${gregMonthName(day.monthValue)}".let { DayTitle(dowName(day.dayOfWeek), it, it) }

/** Bottom card for the selected day in the month view: date, general events and the day's events. */
@Composable
fun DaySheet(
    s: Settings,
    day: LocalDate,
    today: LocalDate,
    events: List<EventEntity>,
    onAgenda: () -> Unit,
    onEvent: (EventEntity) -> Unit,
    modifier: Modifier = Modifier,
    onToday: (() -> Unit)? = null,
    onTimeline: () -> Unit = onAgenda,
    scroll: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    // Part of the page (design revision 2): a thin line above, no box, border, shadow or handle.
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(cs.outlineVariant))
        androidx.compose.animation.AnimatedContent(
            targetState = day,
            transitionSpec = {
                (fadeIn(tween(170, delayMillis = 60)) + slideInVertically(tween(220)) { -it / 40 }) togetherWith
                    (fadeOut(tween(90)) + slideOutVertically(tween(160)) { it / 40 })
            },
            label = "dayCard",
        ) { d -> DayCardContent(s, d, today, events, onAgenda, onEvent, onToday, onTimeline, scroll) }
    }
}

@Composable
private fun DayCardContent(
    s: Settings,
    day: LocalDate,
    today: LocalDate,
    events: List<EventEntity>,
    onAgenda: () -> Unit,
    onEvent: (EventEntity) -> Unit,
    onToday: (() -> Unit)?,
    onTimeline: () -> Unit,
    scroll: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val tn = tones()
    val h = remember(s, day) { HijriEngine.toHijri(day) }
    val specials = remember(s, day) { s.specialsOn(day, h) }
    val occ = s.occasionOf(h)
    val list = remember(events, day) { expand(events, day, day)[day].orEmpty().sortedWith(compareBy({ !it.allDay }, { it.startMin })) }
    val k = remember(day) { Stars.at(day) }
    val entry = s.seasonEntry(day)
    Column(
        Modifier.fillMaxWidth().then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp + LocalBarInset.current),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header: the date opens the agenda on this day; the small button opens the day's timeline.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(
                Modifier.weight(1f).offset(x = (-8).dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onAgenda).padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Smaller rather than «الأحد ٢٦ جماد…» in a narrow day pane or with large text. Only when even
                    // the smallest size is too wide: a short month name («جمادى ٢»), smaller still; then the
                    // weekday on its own line above the date (and, with the largest text sizes, a third line).
                    val title = s.dayHeader(day, h)
                    FitText(
                        title.line,
                        Modifier.weight(1f, fill = false),
                        fontSize = 18.sp, minSize = 12.sp, fontWeight = FontWeight.Bold, color = cs.onSurface,
                        then = title.fallbacks,
                    )
                    Icon(Ic.chevForward, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
                // «٧ ديسمبر ٢٠٢٦ · اليوم»: smaller rather than losing «اليوم»; then the two parts on two lines.
                val sub = listOfNotNull(s.secondaryText(day), relativeDay(s, day, today))
                FitText(
                    sub.joinToString(" · "), fontSize = 12.5.sp, minSize = 10.sp, color = cs.onSurfaceVariant,
                    then = if (sub.size > 1) listOf(FitStep(sub.joinToString("\n"), 2, 10.sp), FitStep(sub.joinToString("\n"), 3, 10.sp))
                    else listOf(FitStep(sub[0], 2, 10.sp)),
                )
            }
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(cs.surfaceVariant)
                    .clickable(onClickLabel = s.t("Day timeline", "الجدول الزمني لليوم"), onClick = onTimeline),
                contentAlignment = Alignment.Center,
            ) { Icon(Ic.timeline, contentDescription = s.t("Day timeline", "الجدول الزمني لليوم"), tint = cs.onSurface, modifier = Modifier.size(20.dp)) }
        }
        // The chips wrap onto a second line when they do not fit (narrow phones, large text); in one row the
        // last ones were squeezed to a few pixels.
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (day != today && onToday != null) {
                FitText(
                    s.t("Back to today", "العودة لليوم"),
                    Modifier.clip(RoundedCornerShape(13.dp)).border(1.dp, cs.primary, RoundedCornerShape(13.dp)).clickable(onClick = onToday)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    fontSize = 12.sp, minSize = 10.sp, fontWeight = FontWeight.SemiBold, color = cs.primary,
                )
            }
            occ?.let { DChip(it.label(s), tn.goldC, tn.gold, Ic.moon) }
            if (s.starsSeason) DChip(
                SEASONS[k.season].name(s) + " · " + s.t("${s.num(k.seasonDay)} of ${s.num(k.seasonLen)}", "${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"),
                tn.seaC, tn.sea, Ic.starFilled,
            )
            if (s.starsNawh) DChip(
                NAWHS[k.nawh].name(s) + " · " + s.t("${s.num(k.nawhDay)} of ${s.num(k.nawhLen)}", "${s.num(k.nawhDay)} من ${s.num(k.nawhLen)}"),
                tn.stC, tn.st, Ic.moon,
            )
        }
        // The user's events first, then general events and the season entry as slim tinted lines.
        Column {
            list.forEachIndexed { i, e ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(cs.outlineVariant))
                Row(
                    // A little room at the end, so the rounded corner of the press shape never clips a long time.
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onEvent(e) }.padding(top = 10.dp, bottom = 10.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.width(4.dp).height(36.dp).clip(RoundedCornerShape(2.dp)).background(eventColor(e.color)))
                    Column(Modifier.weight(1f)) {
                        Text(e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FitText(
                            if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin) + " – " + s.timeText(e.endMin),
                            fontSize = 12.5.sp, minSize = 10.sp, color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        specials.forEach { sp ->
            val school = sp.kind == SpecialKind.SCHOOL
            val (i, n) = remember(day, sp.label(s)) { runOf(s, day, sp) }
            val (fill, text) = bandColors(if (school) BandKind.SCHOOL else BandKind.HOLIDAY, tn)
            TintLine(if (school) Ic.school else Ic.flag, sp.label(s), if (n > 1) s.t("Day ${s.num(i)} of ${s.num(n)}", "اليوم ${s.num(i)} من ${s.num(n)}") else null, fill, text, bandAccent(if (school) BandKind.SCHOOL else BandKind.HOLIDAY, tn))
        }
        entry?.let { (sd, def) ->
            TintLine(Ic.starFilled, s.t("${def.name(s)} begins", "دخول ${def.name(s)}"), s.t("${s.num(sd.seasonLen)} days", "${s.num(sd.seasonLen)} يومًا"), tn.seaC, tn.sea, tn.sea)
        }
        if (list.isEmpty() && entry == null && specials.isEmpty()) {
            Text(s.t("No events", "لا أحداث"), fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/**
 * A 38 dp tinted line: icon, name, and a short note at the end (general event, season entry). With no room
 * (a narrow pane, large text) the name gets smaller, then takes two lines and the line grows to fit; if it
 * still does not fit beside the note, the note goes under the name, which then has the whole width.
 */
@Composable
private fun TintLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, end: String?, bg: Color, fg: Color, iconTint: Color) {
    var stacked by remember(text, end) { mutableStateOf(false) }
    val alone = end == null || stacked
    val name = @Composable { m: Modifier ->
        FitText(
            text, m, fontSize = 13.5.sp, minSize = 11.sp, fontWeight = FontWeight.Bold, color = fg,
            then = if (alone) listOf(FitStep(text, 2, 11.sp), FitStep(text, 3, 8.sp)) else listOf(FitStep(text, 2, 11.sp)),
            onFit = { fits -> if (!fits && !alone) stacked = true },
        )
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 38.dp).clip(RoundedCornerShape(14.dp)).background(bg).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
        if (end != null && stacked) Column(Modifier.weight(1f)) {
            name(Modifier)
            FitText(end, fontSize = 12.sp, minSize = 10.sp, color = fg)
        } else {
            name(Modifier.weight(1f))
            if (end != null) FitText(end, fontSize = 12.sp, minSize = 10.sp, color = fg)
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
                    s.dowLetter(d),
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
                            .then(
                                if (cell != null) Modifier.clickable { onPick(cell.date) }.semantics {
                                    contentDescription = s.daySpoken(cell.date, cell.hijri, today, list)
                                    this.selected = isSel
                                } else Modifier
                            )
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
    focusDay: LocalDate? = null,
) {
    val cs = MaterialTheme.colorScheme
    // One continuous list, like Google Calendar's schedule view: a year back, and it keeps growing forward.
    var forwardDays by remember { mutableStateOf(400) }
    val from = today.minusDays(365)
    val to = today.plusDays(forwardDays.toLong())

    class DayItem(val date: LocalDate, val events: List<EventEntity>, val specials: List<Special>, val occ: Occasion?, val starLine: String?, val entry: Pair<StarDay, SeasonDef>?)
    val rows: List<Any> = remember(events, s, forwardDays, today, focusDay) {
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
            if (evs.isNotEmpty() || sp.isNotEmpty() || oc != null || entry != null || d == today || d == focusDay) {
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
    // Start on today (or on the day opened from the month's day card), and jump back when Today is pressed.
    LaunchedEffect(jumpTick, focusDay) { state.scrollToItem(maxOf(indexOfDay(focusDay ?: today), 0)) }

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

    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(bottom = maxOf(96.dp, 24.dp + LocalBarInset.current))) {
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
                val focused = r.date == focusDay
                val tn = tones()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (focused) cs.primaryContainer.copy(alpha = 0.33f) else if (isToday) cs.surfaceVariant else Color.Transparent)
                        .then(if (focused) Modifier.border(2.dp, cs.primary, RoundedCornerShape(26.dp)) else Modifier)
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
                        // The user's events before the occasion, holidays and season entry.
                        r.events.forEach { e ->
                            val time = if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin) + " – " + s.timeText(e.endMin)
                            AgendaChip(e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }, eventColor(e.color), time) { onEvent(e) }
                        }
                        if (r.occ != null || r.specials.isNotEmpty()) {
                            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
