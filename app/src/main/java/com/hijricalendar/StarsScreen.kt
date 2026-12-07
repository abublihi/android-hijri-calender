@file:OptIn(ExperimentalMaterial3Api::class)

package com.hijricalendar

import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Amber for seasons, blue for stars: the same two accents the design uses. */
internal val SEASON_COLOR = Color(0xFFB26A00)
internal val NAWH_COLOR = Color(0xFF3F7CB8)

/** Display order: the Umm al-Qura list starts at Al-Thurayya, so Al-Sharatan and Al-Butain come last. */
private val STAR_ORDER: List<Int> = (2 until 28) + (0 until 2)

private val iconCache = HashMap<String, ImageVector>()

private fun seasonIcon(def: SeasonDef): ImageVector = iconCache.getOrPut(def.en) {
    ImageVector.Builder(
        defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(def.icon),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = if (def.filled) 3.2f else 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}

/** "٧ ديسمبر" / "7 December" */
internal fun Settings.dayMonth(d: LocalDate): String {
    val loc = if (arabic) Locale("ar") else Locale.ENGLISH
    return num(d.dayOfMonth) + " " + d.month.getDisplayName(TextStyle.FULL, loc)
}

private fun Settings.range(a: LocalDate, b: LocalDate) = dayMonth(a) + " – " + dayMonth(b)

@Composable
private fun Bar(fraction: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(color.copy(alpha = 0.18f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(color))
    }
}

@Composable
private fun Tag(icon: ImageVector?, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

/** The star calendar tab (design: Stars, StarsList): today's season and star on a night card, then cards per season or star. */
@Composable
fun StarsScreen(s: Settings, today: LocalDate, onOpenNawh: (Int) -> Unit, onOpenSettings: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val tn = tones()
    val k = remember(today) { Stars.at(today) }
    var tab by rememberSaveable { mutableStateOf(0) }
    fun daysUntil(d: LocalDate) = java.time.temporal.ChronoUnit.DAYS.between(today, d).toInt()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + LocalBarInset.current),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (tab == 0) item {
            val next = (k.season + 1) % SEASONS.size
            val nextStart = Stars.seasonRange(k.season, today).second.plusDays(1)
            NightCard(
                seasonLabel = s.t("Current season", "الموسم الحالي"),
                seasonDay = s.t("Day ${s.num(k.seasonDay)} of ${s.num(k.seasonLen)}", "اليوم ${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"),
                season = SEASONS[k.season].name(s),
                progress = k.seasonDay.toFloat() / k.seasonLen,
                nextLine = SEASONS[next].name(s) + " " + relativeDay(s, nextStart, today) + " · " + s.dayMonth(nextStart),
                nawhLabel = s.t("Star", "النوء"),
                nawhDay = s.t("Day ${s.num(k.nawhDay)} of ${s.num(k.nawhLen)}", "اليوم ${s.num(k.nawhDay)} من ${s.num(k.nawhLen)}"),
                nawh = NAWHS[k.nawh].name(s),
                onSeason = { onOpenNawh(NAWHS.indexOfFirst { it.season == k.season }) },
                onNawh = { onOpenNawh(k.nawh) },
            )
        }

        item {
            Seg(listOf(s.t("Seasons", "المواسم"), s.t("Stars", "الأنواء")), tab, Modifier.padding(vertical = 4.dp)) { tab = it }
        }

        if (tab == 0) {
            // Always in the fixed order of the cycle (Al-Thurayya first), with this cycle's dates.
            val nextSeason = (k.season + 1) % SEASONS.size
            items(SEASONS.size) { i ->
                val def = SEASONS[i]
                val (from, to) = Stars.seasonRange(i, today)
                val current = i == k.season
                val past = to.isBefore(today)
                val len = java.time.temporal.ChronoUnit.DAYS.between(from, to).toInt() + 1
                val starNames = STAR_ORDER.filter { NAWHS[it].season == i }.joinToString(" · ") { NAWHS[it].name(s) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (current) tn.seaC else cs.surfaceContainerLowest)
                        .then(if (current) Modifier else Modifier.border(1.dp, cs.outlineVariant, RoundedCornerShape(26.dp)))
                        .clickable { onOpenNawh(NAWHS.indexOfFirst { it.season == i }) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IconTile(
                        seasonIcon(def),
                        if (current) cs.surfaceContainerLowest else cs.surfaceVariant,
                        if (current) tn.sea else cs.onSurface,
                        size = 44.dp, iconSize = 22.dp,
                    )
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(def.name(s), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (current) tn.sea else if (past) cs.onSurfaceVariant else cs.onSurface)
                            if (current) Text(s.t("Now", "الآن"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tn.sea)
                            else if (past) Text(s.t("Passed", "مضى"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                            else if (i == nextSeason && from.isAfter(today)) DChip(relativeDay(s, from, today), cs.surfaceVariant, cs.onSurfaceVariant)
                        }
                        Text(
                            s.range(from, to) + " · " + s.t("${s.num(len)} days", "${s.num(len)} يومًا"),
                            fontSize = 12.5.sp, color = cs.onSurfaceVariant,
                        )
                        Text(starNames, fontSize = 12.5.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        } else {
            // Always in the fixed order of the list (Al-Thurayya first), with this cycle's dates.
            val nextNawh = STAR_ORDER[(STAR_ORDER.indexOf(k.nawh).coerceAtLeast(0) + 1) % STAR_ORDER.size]
            items(STAR_ORDER.size) { pos ->
                val i = STAR_ORDER[pos]
                val n = NAWHS[i]
                val (from, to) = Stars.nawhRange(i, today)
                val current = i == k.nawh
                val past = to.isBefore(today)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (current) tn.stC else cs.surfaceContainerLowest)
                        .then(if (current) Modifier else Modifier.border(1.dp, cs.outlineVariant, RoundedCornerShape(22.dp)))
                        .clickable { onOpenNawh(i) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(if (current) cs.surfaceContainerLowest else cs.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(s.num(pos + 1), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (current) tn.st else cs.onSurfaceVariant)
                        }
                        // Both share the width (the name more), so on a narrow screen with large text the status
                        // wraps between words instead of pressing the name and dates to a letter per line.
                        Column(Modifier.weight(1.4f)) {
                            Text(n.name(s), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (current) tn.st else if (past) cs.onSurfaceVariant else cs.onSurface)
                            Text(s.range(from, to), fontSize = 12.5.sp, color = cs.onSurfaceVariant)
                        }
                        if (current) Text(
                            s.t("Now · day ${s.num(k.nawhDay)} of ${s.num(k.nawhLen)}", "الآن · اليوم ${s.num(k.nawhDay)} من ${s.num(k.nawhLen)}"),
                            Modifier.weight(1f, fill = false),
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tn.st,
                        ) else if (past) Text(s.t("Passed", "مضى"), Modifier.weight(1f, fill = false), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                        else if (i == nextNawh && from.isAfter(today)) Text(relativeDay(s, from, today), Modifier.weight(1f, fill = false), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                    }
                    if (current) {
                        Box(
                            Modifier.padding(start = 52.dp, top = 8.dp).fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(cs.surfaceContainerLowest),
                        ) {
                            Box(Modifier.fillMaxWidth(k.nawhDay.toFloat() / k.nawhLen).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(tn.st))
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(s.t("Source: Umm al-Qura calendar", "المرجع: تقويم أم القرى"), fontSize = 12.sp, color = cs.onSurfaceVariant)
                Text(
                    s.t("Settings", "الإعدادات"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.primary,
                    modifier = Modifier.clickable(onClick = onOpenSettings),
                )
            }
        }
    }
}

/** Night-sky card: the current season (amber) with its progress, and below a line the current star (blue). */
@Composable
private fun NightCard(
    seasonLabel: String, seasonDay: String, season: String, progress: Float, nextLine: String,
    nawhLabel: String, nawhDay: String, nawh: String,
    onSeason: () -> Unit, onNawh: () -> Unit,
) {
    val amber = Color(0xFFF2B661)
    val blue = Color(0xFF8DBBEA)
    val dots = remember {
        val r = java.util.Random(7)
        List(30) { Triple(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat()) }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1A33), Color(0xFF143055), Color(0xFF1E4A6E))))
            .drawBehind { dots.forEach { (x, y, r) -> drawCircle(Color.White.copy(alpha = 0.6f), r * density, Offset(x * size.width, y * size.height)) } },
    ) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onSeason).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.starFilled, contentDescription = null, tint = amber, modifier = Modifier.size(14.dp))
                Text(seasonLabel, Modifier.weight(1f).padding(start = 6.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = amber)
                Text(seasonDay, fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
            }
            Text(season, fontFamily = Amiri, fontSize = 44.sp, lineHeight = 56.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.18f))) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(amber))
            }
            Text(nextLine, fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.padding(top = 8.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.14f)))
        Column(Modifier.fillMaxWidth().clickable(onClick = onNawh).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.moon, contentDescription = null, tint = blue, modifier = Modifier.size(14.dp))
                Text(nawhLabel, Modifier.weight(1f).padding(start = 6.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = blue)
                Text(nawhDay, fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
            }
            Text(nawh, fontFamily = Amiri, fontSize = 30.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).border(1.dp, cs.outlineVariant, RoundedCornerShape(26.dp)).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
        Text(body, fontSize = 14.sp, lineHeight = 24.sp, color = cs.onSurface, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun FactRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** The sky at dawn or after sunset on [day], with the stars that rise and set near the horizon. */
@Composable
private fun SkySection(s: Settings, day: LocalDate, focus: String) {
    val cs = MaterialTheme.colorScheme
    var dawn by rememberSaveable { mutableStateOf(true) }
    val place = remember(s.country, s.skyMine, s.skyLat, s.skyLon) { Sky.placeFor(s) }
    val view = remember(day, place, dawn) { Sky.view(day, place, dawn) }
    val measurer = rememberTextMeasurer()
    val labelColor = Color(0xFFDCE6F2)

    val tn = tones()
    DCard {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(s.t("Sky", "السماء"), fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(end = 16.dp))
            // Wide enough for «بعد المغرب» at large text sizes; it only grows into the free space.
            Seg(
                listOf(s.t("Dawn", "الفجر"), s.t("After sunset", "بعد المغرب")), if (dawn) 0 else 1,
                Modifier.weight(1f).widthIn(max = 300.dp), height = 40.dp,
            ) { dawn = it == 0 }
        }
        Canvas(Modifier.fillMaxWidth().height(200.dp)) {
            val w = size.width
            val h = size.height
            val horizon = h * 0.84f
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF0F2540), Color(0xFF2F4F7A), Color(0xFFE8B58A)),
                    startY = 0f, endY = horizon,
                ),
                size = Size(w, horizon),
            )
            drawRect(Color(0xFF1B1F1D), topLeft = Offset(0f, horizon), size = Size(w, h - horizon))
            val small = androidx.compose.ui.text.TextStyle(color = labelColor, fontSize = 10.sp)
            val big = androidx.compose.ui.text.TextStyle(color = Color(0xFFFFE9B8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            // Labels are placed focus star first, then the others; a label that would cover one already drawn
            // moves below its star, or further up, so names never sit on top of each other.
            val placed = ArrayList<androidx.compose.ui.geometry.Rect>()
            val gap = 7.dp.toPx()
            view.filter { st -> !(st.alt < 1.0 || st.az < 50.0 || st.az > 310.0) }
                .sortedBy { if (it.def.ar == focus) 0 else 1 }
                .forEach { st ->
                    val x = ((st.az - 50.0) / 260.0 * w).toFloat()
                    val y = (horizon - (st.alt / 75.0) * (horizon - 24.dp.toPx())).toFloat()
                    val isFocus = st.def.ar == focus
                    drawCircle(if (isFocus) Color(0xFFFFE9B8) else Color.White, radius = (if (isFocus) 3.5f else 2.2f).dp.toPx(), center = Offset(x, y))
                    if (isFocus) drawCircle(Color(0xFFFFD58A), radius = 11.dp.toPx(), center = Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                    val layout = measurer.measure(st.def.name(s), if (isFocus) big else small)
                    val lw = layout.size.width.toFloat()
                    val lh = layout.size.height.toFloat()
                    val lx = (x - lw / 2f).coerceIn(2.dp.toPx(), w - lw - 2.dp.toPx())
                    val above = y - lh - gap
                    val below = y + gap
                    val tries = listOf(above, below, above - lh, below + lh, above - 2 * lh)
                        .filter { it >= 0f && it + lh <= horizon }
                    val ly = tries.firstOrNull { ty ->
                        val r = androidx.compose.ui.geometry.Rect(lx, ty, lx + lw, ty + lh)
                        placed.none { it.overlaps(r) }
                    }
                    // No free spot: leave the star without a label rather than drawing over another name.
                    if (ly != null) {
                        placed.add(androidx.compose.ui.geometry.Rect(lx, ly, lx + lw, ly + lh))
                        drawText(layout, topLeft = Offset(lx, ly))
                    }
                }
            val edge = measurer.measure(s.t("East", "شرق"), big.copy(color = Color.White))
            drawText(edge, topLeft = Offset(8.dp.toPx(), h - edge.size.height - 4.dp.toPx()))
            val west = measurer.measure(s.t("West", "غرب"), big.copy(color = Color.White))
            drawText(west, topLeft = Offset(w - west.size.width - 8.dp.toPx(), h - west.size.height - 4.dp.toPx()))
            val south = measurer.measure(s.t("South", "جنوب"), small)
            drawText(south, topLeft = Offset((w - south.size.width) / 2f, h - south.size.height - 4.dp.toPx()))
        }
        val rising = Sky.nearHorizon(view, east = true).joinToString(s.t(", then ", " ثم ")) { it.def.name(s) }
        val setting = Sky.nearHorizon(view, east = false).joinToString(s.t(", then ", " ثم ")) { it.def.name(s) }
        Spacer(Modifier.height(4.dp))
        // The star names go under the label, so a long list never squeezes the label into one letter per line.
        SkyRow(Ic.up, s.t("Rising in the east", "يطلع في الشرق"), rising.ifBlank { "—" }, tn.st)
        SkyRow(Ic.down, s.t("Setting in the west", "يغيب في الغرب"), setting.ifBlank { "—" }, tn.st)
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Ic.loc, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Text(
                s.t("Worked out for ${place.name(s)} · ${s.dayMonth(day)}", "حسابًا " + place.name(s).let { if (it.startsWith("ال")) "لل" + it.drop(2) else "لـ$it" } + " · " + s.dayMonth(day)),
                fontSize = 12.sp, color = cs.onSurfaceVariant,
            )
        }
    }
}

/** A row of the sky card: icon tile, the label, and the star names on the line below it. */
@Composable
private fun SkyRow(icon: ImageVector, label: String, names: String, color: Color) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().rowLine().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconTile(icon, cs.surfaceVariant, cs.onSurface)
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, lineHeight = 20.sp, color = cs.onSurfaceVariant)
            Text(names, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

/** One star: its dates, its season and where the sun is when it begins. */
@Composable
fun NawhScreen(s: Settings, today: LocalDate, idx: Int, onBack: () -> Unit = {}, onOpen: (Int) -> Unit = {}) {
    val cs = MaterialTheme.colorScheme
    val tn = tones()
    val n = NAWHS[idx]
    val season = SEASONS[n.season]
    val (from, to) = Stars.nawhRange(idx, today)
    val inside = !today.isBefore(from) && !today.isAfter(to)
    val len = java.time.temporal.ChronoUnit.DAYS.between(from, to).toInt() + 1
    val pos = STAR_ORDER.indexOf(idx)
    val prev = STAR_ORDER[(pos + STAR_ORDER.size - 1) % STAR_ORDER.size]
    val next = STAR_ORDER[(pos + 1) % STAR_ORDER.size]
    val dots = remember {
        val r = java.util.Random(11)
        List(36) { Triple(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat()) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ---- night header: back, season tag, the star's name and its progress
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0B1A33), Color(0xFF143055), Color(0xFF1E4A6E))))
                .drawBehind { dots.forEach { (x, y, r) -> drawCircle(Color.White.copy(alpha = 0.6f), r * density, Offset(x * size.width, y * size.height)) } }
                .statusBarsPadding()
                .padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.IconButton(onClick = onBack) {
                    Icon(Ic.back, contentDescription = s.t("Back", "رجوع"), tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(
                    s.t("Star · ${season.name(s)}", "نوء · ${season.name(s)}"),
                    Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 5.dp),
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF2B661),
                )
            }
            Column(Modifier.padding(start = 12.dp, top = 6.dp)) {
                Text(n.name(s), fontFamily = Amiri, fontSize = 48.sp, lineHeight = 60.sp, fontWeight = FontWeight.Bold, color = Color.White)
                val d = java.time.temporal.ChronoUnit.DAYS.between(from, today).toInt() + 1
                Text(
                    if (inside) s.t("Day ${s.num(d)} of ${s.num(len)} · ends ${s.dayMonth(to)}", "اليوم ${s.num(d)} من ${s.num(len)} · ينتهي ${s.dayMonth(to)}")
                    else s.range(from, to),
                    fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f),
                )
                if (inside) {
                    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.18f))) {
                        Box(Modifier.fillMaxWidth(d.toFloat() / len).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.85f)))
                    }
                }
            }
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SkySection(s, if (inside) today else from.plusDays(6), n.ar)

            DCard {
                DRow(Ic.cal, s.t("Dates", "المدة"), neutralTile = true) {
                    Text(s.range(from, to) + " · " + s.t("${s.num(len)} days", "${s.num(len)} يومًا"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                val firstOfSeason = NAWHS.indexOfFirst { it.season == n.season }
                DRow(Ic.sparkle, s.t("Place in the season", "ترتيبه في الموسم"), neutralTile = true) {
                    Text(
                        s.t("${s.num(idx - firstOfSeason + 1)} of ${s.num(Stars.starsIn(n.season))}", "${s.num(idx - firstOfSeason + 1)} من ${s.num(Stars.starsIn(n.season))}"),
                        fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    )
                }
                DRow(Ic.sun, s.t("Sun in", "الشمس في"), neutralTile = true) {
                    Text(s.t(SIGNS[n.sign].second, SIGNS[n.sign].first) + " " + s.num(n.signDay), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (idx <= 2) {
                InfoCard(
                    s.t("Al-Kinna", "الكنة"),
                    s.t(
                        "The Pleiades disappear for about forty days, from 28 April until 6 June.",
                        "تختفي الثريا نحو أربعين يومًا، من ٢٨ أبريل حتى ٦ يونيو.",
                    ),
                )
            }
            if (n.season == 7) {
                InfoCard(
                    s.t("What is known", "ما اشتهر به"),
                    s.t(
                        "The start of winter for the Arabs. Cold grows at night and by day as it goes on, and its signs are fog, dew, breath showing in the air and falling leaves. Description: Al-Zaaq calendar.",
                        "البداية الفعلية للشتاء عند العرب. يزداد البرد في الليل والنهار مع تقدّم أيامها، ومن علاماتها الضباب والندى وخروج البخار من الفم وتساقط أوراق الشجر. الوصف: تقويم الزعاق.",
                    ),
                )
            }

            // ---- previous and next star
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(prev to s.t("Previous", "السابق"), next to s.t("Next", "التالي")).forEachIndexed { i, (j, label) ->
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(cs.surfaceVariant).clickable { onOpen(j) }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (i == 0) Icon(Ic.chevBack, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(label, fontSize = 12.sp, color = cs.onSurfaceVariant)
                            Text(NAWHS[j].name(s), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        if (i == 1) Icon(Ic.chevForward, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Text(
                s.t(
                    "Dates: Umm al-Qura calendar. A traditional calendar that describes nature and does not govern it.",
                    "المواعيد: تقويم أم القرى. تقويم تراثي يصف الطبيعة ولا يحكمها.",
                ),
                fontSize = 12.sp, lineHeight = 20.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
