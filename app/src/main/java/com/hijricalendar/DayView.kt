package com.hijricalendar

import androidx.compose.foundation.background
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
    val firstHour = (blocks.minOfOrNull { it.start }?.div(60) ?: 7).coerceIn(0, 22)
    val scroll = rememberScrollState(with(density) { (HOUR_HEIGHT * maxOf(firstHour - 1, 0)).roundToPx() })

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            s.secondaryText(day)?.let { Text(it, fontSize = 13.sp, color = cs.onSurfaceVariant) }
            occ?.let { DayBanner(it.label(s), cs.tertiary) }
            s.starLine(day)?.let { DayBanner(it, SEASON_COLOR) }
            s.seasonEntry(day)?.let { (_, def) -> DayBanner(s.t("Season begins: ${def.name(s)}", "دخول ${def.name(s)}"), SEASON_COLOR) }
            s.specialsOn(day, HijriEngine.toHijri(day)).forEach {
                DayBanner(it.label(s), if (it.kind == SpecialKind.SCHOOL) cs.secondary else cs.tertiary)
            }
            allDay.forEach { e ->
                Text(
                    e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") },
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth()
                        .background(eventColor(e.color), RoundedCornerShape(6.dp))
                        .clickable { onEvent(e) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        HorizontalDivider()
        Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().height(HOUR_HEIGHT * 24)) {
                // hour lines and labels
                for (h in 0..23) {
                    Row(Modifier.offset(y = HOUR_HEIGHT * h).fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Text(
                            s.timeText(h * 60),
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
                        val top = HOUR_HEIGHT * (b.start / 60f) + 8.dp
                        val h = HOUR_HEIGHT * ((b.end - b.start) / 60f)
                        Column(
                            Modifier
                                .offset(x = colW * b.col, y = top)
                                .width(colW - 2.dp)
                                .height(h - 2.dp)
                                .background(eventColor(b.e.color), RoundedCornerShape(6.dp))
                                .clickable { onEvent(b.e) }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                b.e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") },
                                color = Color.White, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                s.timeText(b.start) + " – " + s.timeText(b.end % 1440),
                                color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, maxLines = 1,
                            )
                        }
                    }
                    if (day == today) {
                        val now = LocalTime.now()
                        val y = HOUR_HEIGHT * ((now.hour * 60 + now.minute) / 60f) + 8.dp
                        Box(Modifier.offset(y = y).fillMaxWidth().height(2.dp).background(cs.error))
                    }
                }
            }
        }
    }
}

/** A rounded tinted band for a general event, season or star on the day. */
@Composable
private fun DayBanner(text: String, col: Color) {
    Text(
        text,
        color = col,
        fontSize = 13.sp,
        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .padding(top = 4.dp)
            .fillMaxWidth()
            .background(col.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
