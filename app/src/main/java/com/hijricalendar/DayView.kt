@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.hijricalendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime

private val HOUR_HEIGHT = 64.dp
private val LABEL_WIDTH = 56.dp

private data class Block(val e: EventEntity, val start: Int, val end: Int, var col: Int = 0, var cols: Int = 1)

/** Lays out overlapping events side by side. */
private fun layoutBlocks(list: List<Block>): List<Block> {
    val sorted = list.sortedWith(compareBy({ it.start }, { -it.end }))
    var cluster = ArrayList<Block>()
    var clusterEnd = -1
    val done = ArrayList<Block>()
    fun flush() {
        if (cluster.isEmpty()) return
        val colEnds = ArrayList<Int>()
        for (b in cluster) {
            var c = colEnds.indexOfFirst { it <= b.start }
            if (c < 0) { colEnds.add(b.end); c = colEnds.size - 1 } else colEnds[c] = b.end
            b.col = c
        }
        cluster.forEach { it.cols = colEnds.size }
        done.addAll(cluster)
        cluster = ArrayList()
    }
    for (b in sorted) {
        if (b.start >= clusterEnd) { flush(); clusterEnd = b.end } else clusterEnd = maxOf(clusterEnd, b.end)
        cluster.add(b)
    }
    flush()
    return done
}

@Composable
fun DayScreen(
    s: Settings,
    day: LocalDate,
    today: LocalDate,
    events: List<EventEntity>,
    onEvent: (EventEntity) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val dayEvents = remember(events, day, s) { expand(events, day, day)[day].orEmpty() }
    val occ = remember(s, day) { s.occasionOf(HijriEngine.toHijri(day)) }
    val d = day.toEpochDay()

    val allDay = dayEvents.filter { it.allDay }
    val timed = dayEvents.filter { !it.allDay }.map { e ->
        val single = e.repeat != "NONE"
        val start = if (single || d == e.startDay) e.startMin else 0
        val end = when {
            single -> if (e.endDay > e.startDay) 1440 else e.endMin
            d == e.endDay -> e.endMin
            else -> 1440
        }
        Block(e, start, maxOf(end, start + 30).coerceAtMost(1440))
    }
    val blocks = remember(timed) { layoutBlocks(timed) }

    val density = LocalDensity.current
    // Hours grow with the system font size, so an hour-long event still has room for its title and time.
    val hourH = HOUR_HEIGHT * density.fontScale.coerceIn(1f, 1.5f)
    // Below this height a block shows title and time on one line instead of cutting the time off.
    val twoLines = with(density) { (14.sp.toDp() + 11.sp.toDp()) * 1.45f } + 12.dp
    val firstHour = (blocks.minOfOrNull { it.start }?.div(60) ?: 7).coerceIn(0, 22)
    val scroll = rememberScrollState(with(density) { (hourH * maxOf(firstHour - 1, 0)).roundToPx() })

    val tn = tones()
    val h = remember(day, s) { HijriEngine.toHijri(day) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Big title: weekday, day and month; the year and the other calendar go on the line below.
            val title = s.dowName(day.dayOfWeek) + " " + if (s.hijriPrimary) "${s.num(h.day)} ${s.hijriMonthName(h.month)}" else "${s.num(day.dayOfMonth)} ${s.gregMonthName(day.monthValue)}"
            Column {
                Text(title, fontFamily = Amiri, fontSize = 38.sp, lineHeight = 48.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = cs.primary)
                val sub = listOfNotNull(
                    s.secondaryText(day),
                    if (s.hijriPrimary) s.num(h.year) + s.t(" AH", " هـ") else s.num(day.year),
                ).joinToString(" · ")
                Text(sub, fontSize = 14.sp, color = cs.onSurfaceVariant)
            }
            val k = remember(day) { Stars.at(day) }
            if (occ != null || s.starsSeason || s.starsNawh) {
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    occ?.let { DChip(it.label(s), tn.goldC, tn.gold) }
                    if (s.starsSeason) DChip(
                        SEASONS[k.season].name(s) + " · " + s.t("${s.num(k.seasonDay)} of ${s.num(k.seasonLen)}", "${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"),
                        tn.seaC, tn.sea, Ic.starFilled,
                    )
                    if (s.starsNawh) DChip(
                        NAWHS[k.nawh].name(s) + " · " + s.t("${s.num(k.nawhDay)} of ${s.num(k.nawhLen)}", "${s.num(k.nawhDay)} من ${s.num(k.nawhLen)}"),
                        tn.stC, tn.st, Ic.moon,
                    )
                }
            }
            // The user's all-day events first, then the season entry and general events.
            allDay.forEach { e ->
                val col = eventColor(e.color)
                Text(
                    e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") },
                    color = cs.onSurface,
                    fontSize = 14.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(lerp(col, cs.background, if (tn.dark) 0.7f else 0.82f))
                        .border(1.dp, col.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .clickable { onEvent(e) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            s.seasonEntry(day)?.let { (_, def) ->
                DayBand(Ic.star, s.t("${def.name(s)} begins", "دخول ${def.name(s)}"), null, tn.seaC, tn.sea)
            }
            s.specialsOn(day, h).forEach { sp ->
                val (i, n) = remember(day, sp.label(s)) { runOf(s, day, sp) }
                val school = sp.kind == SpecialKind.SCHOOL
                DayBand(
                    if (school) Ic.school else Ic.flag, sp.label(s),
                    if (n > 1) s.t("Day ${s.num(i)} of ${s.num(n)}", "اليوم ${s.num(i)} من ${s.num(n)}") else null,
                    if (school) tn.tealC else tn.goldC, if (school) tn.teal else tn.gold,
                )
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll).padding(bottom = LocalBarInset.current)) {
            Box(Modifier.fillMaxWidth().height(hourH * 24)) {
                // hour lines and labels
                for (h in 0..23) {
                    Row(Modifier.offset(y = hourH * h).fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Text(
                            if (s.hour24) s.pad2(h) else s.num(if (h % 12 == 0) 12 else h % 12) + " " + if (h < 12) s.t("AM", "ص") else s.t("PM", "م"),
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.width(LABEL_WIDTH).padding(horizontal = 8.dp),
                        )
                        HorizontalDivider(Modifier.padding(top = 8.dp), color = cs.outlineVariant)
                    }
                }
                // events
                BoxWithConstraints(Modifier.fillMaxSize().padding(start = LABEL_WIDTH, end = 8.dp)) {
                    val full = maxWidth
                    blocks.forEach { b ->
                        val colW: Dp = full / b.cols
                        val top = hourH * (b.start / 60f) + 8.dp
                        val blockH = hourH * ((b.end - b.start) / 60f)
                        val col = eventColor(b.e.color)
                        Column(
                            Modifier
                                .offset(x = colW * b.col, y = top)
                                .width(colW - 3.dp)
                                .height(blockH - 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(lerp(col, cs.background, if (tn.dark) 0.7f else 0.82f))
                                .border(1.dp, col.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .clickable { onEvent(b.e) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            val title = b.e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }
                            val time = s.timeText(b.start) + " – " + s.timeText(b.end % 1440)
                            if (blockH - 3.dp < twoLines) {
                                Text(
                                    androidx.compose.ui.text.buildAnnotatedString {
                                        withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = cs.onSurface)) { append(title) }
                                        withStyle(androidx.compose.ui.text.SpanStyle(fontSize = 11.sp, color = cs.onSurfaceVariant)) { append("  $time") }
                                    },
                                    fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Text(
                                    title,
                                    color = cs.onSurface, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                    maxLines = if (blockH - 3.dp < twoLines * 1.6f) 1 else 2, overflow = TextOverflow.Ellipsis,
                                )
                                Text(time, color = cs.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                    if (day == today) {
                        val now = LocalTime.now()
                        val y = hourH * ((now.hour * 60 + now.minute) / 60f) + 8.dp
                        Box(Modifier.offset(y = y).fillMaxWidth().height(2.dp).background(tn.wk))
                        Box(Modifier.offset(x = (-5).dp, y = y - 4.dp).size(10.dp).clip(CircleShape).background(tn.wk))
                    }
                }
            }
        }
    }
}

/** Tinted band for a general event or a season entry, with its day count at the end. */
@Composable
private fun DayBand(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, end: String?, bg: Color, fg: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(text, Modifier.weight(1f), color = fg, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (end != null) Text(end, color = fg, fontSize = 12.sp, maxLines = 1)
    }
}

/** Where [day] falls in the run of consecutive days carrying the same general event: (day number, length). */
internal fun runOf(s: Settings, day: LocalDate, sp: Special): Pair<Int, Int> {
    fun has(d: LocalDate) = s.specialsOn(d, HijriEngine.toHijri(d)).any { it.ar == sp.ar && it.kind == sp.kind }
    var first = day
    var n = 0
    while (n < 60 && has(first.minusDays(1))) { first = first.minusDays(1); n++ }
    var last = day
    n = 0
    while (n < 60 && has(last.plusDays(1))) { last = last.plusDays(1); n++ }
    return (java.time.temporal.ChronoUnit.DAYS.between(first, day).toInt() + 1) to (java.time.temporal.ChronoUnit.DAYS.between(first, last).toInt() + 1)
}
