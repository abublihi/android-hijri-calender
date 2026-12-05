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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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

/** The star calendar tab: today's season and star, then the list of seasons or stars. */
@Composable
fun StarsScreen(s: Settings, today: LocalDate, onOpenNawh: (Int) -> Unit, onOpenSettings: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val k = remember(today) { Stars.at(today) }
    var tab by rememberSaveable { mutableStateOf(0) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surfaceContainerLowest)) {
                Column(
                    Modifier.fillMaxWidth().clickable { onOpenNawh(NAWHS.indexOfFirst { it.season == k.season }) }.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Tag(Icons.Default.Star, s.t("Season", "الموسم"), SEASON_COLOR)
                        Text(
                            s.t("Day ${s.num(k.seasonDay)} of ${s.num(k.seasonLen)}", "اليوم ${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"),
                            fontSize = 12.sp, color = cs.onSurfaceVariant,
                        )
                    }
                    Text(SEASONS[k.season].name(s), fontFamily = Amiri, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Bar(k.seasonDay.toFloat() / k.seasonLen, SEASON_COLOR)
                    val next = (k.season + 1) % SEASONS.size
                    val nextStart = Stars.seasonRange(k.season, today).second.plusDays(1)
                    val days = java.time.temporal.ChronoUnit.DAYS.between(today, nextStart).toInt()
                    Text(
                        s.t(
                            "${SEASONS[next].name(s)} in ${s.num(days)} days · ${s.dayMonth(nextStart)}",
                            "${SEASONS[next].name(s)} بعد ${s.num(days)} ${if (days in 3..10) "أيام" else "يومًا"} · ${s.dayMonth(nextStart)}",
                        ),
                        fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
                    )
                }
                HorizontalDivider(color = cs.outlineVariant)
                Column(
                    Modifier.fillMaxWidth().background(NAWH_COLOR.copy(alpha = 0.10f)).clickable { onOpenNawh(k.nawh) }.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Tag(null, s.t("Star", "النوء"), NAWH_COLOR)
                        Text(
                            s.t("Day ${s.num(k.nawhDay)} of ${s.num(k.nawhLen)}", "اليوم ${s.num(k.nawhDay)} من ${s.num(k.nawhLen)}"),
                            fontSize = 12.sp, color = cs.onSurfaceVariant,
                        )
                    }
                    Text(NAWHS[k.nawh].name(s), fontFamily = Amiri, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(
                        s.range(k.nawhStart, k.nawhEnd),
                        fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }

        item {
            val labels = listOf(
                s.t("Seasons · ${s.num(SEASONS.size)}", "المواسم · ${s.num(SEASONS.size)}"),
                s.t("Stars · ${s.num(NAWHS.size)}", "الأنواء · ${s.num(NAWHS.size)}"),
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                labels.forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = tab == i,
                        onClick = { tab = i },
                        shape = SegmentedButtonDefaults.itemShape(i, labels.size),
                    ) { Text(label, maxLines = 1) }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cs.surfaceContainerLowest)) {
                if (tab == 0) {
                    SEASONS.forEachIndexed { i, def ->
                        val (from, to) = Stars.seasonRange(i, today)
                        val current = i == k.season
                        val past = to.isBefore(today)
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (current) SEASON_COLOR.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { onOpenNawh(NAWHS.indexOfFirst { it.season == i }) }
                                .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                seasonIcon(def), contentDescription = null, modifier = Modifier.size(24.dp),
                                tint = if (current) SEASON_COLOR else if (past) cs.outline else cs.onSurfaceVariant,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    def.name(s), fontSize = if (current) 16.sp else 15.sp,
                                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                    color = if (past) cs.onSurfaceVariant else cs.onSurface,
                                )
                                Text(s.range(from, to), fontSize = 11.sp, color = cs.onSurfaceVariant)
                            }
                            Text(
                                if (current) s.t("Now", "الحالي") else if (past) s.t("Past", "مضى") else "",
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                color = if (current) SEASON_COLOR else cs.onSurfaceVariant,
                            )
                        }
                        if (i < SEASONS.lastIndex) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    }
                } else {
                    STAR_ORDER.forEachIndexed { pos, i ->
                        val n = NAWHS[i]
                        val (from, to) = Stars.nawhRange(i, today)
                        val current = i == k.nawh
                        val past = to.isBefore(today)
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (current) NAWH_COLOR.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { onOpenNawh(i) }
                                .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(28.dp).clip(CircleShape).background(if (current) NAWH_COLOR else cs.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    s.num(pos + 1),
                                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                    color = if (current) Color.White else cs.onSurfaceVariant,
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    n.name(s), fontSize = if (current) 16.sp else 15.sp,
                                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                    color = if (past) cs.onSurfaceVariant else cs.onSurface,
                                )
                                Text(s.range(from, to), fontSize = 11.sp, color = cs.onSurfaceVariant)
                            }
                            Text(
                                if (current) s.t("Now", "الحالي") else if (past) s.t("Past", "مضى") else "",
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                color = if (current) NAWH_COLOR else cs.onSurfaceVariant,
                            )
                        }
                        if (pos < STAR_ORDER.lastIndex) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(s.t("Source: Umm al-Qura calendar", "المرجع: تقويم أم القرى"), fontSize = 12.sp, color = cs.onSurfaceVariant)
                Text(
                    s.t("Settings", "الإعدادات"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.primary,
                    modifier = Modifier.clickable(onClick = onOpenSettings),
                )
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cs.surfaceContainerLowest).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cs.primary)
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
    val place = remember(s.country) { Sky.placeFor(s) }
    val view = remember(day, place, dawn) { Sky.view(day, place, dawn) }
    val measurer = rememberTextMeasurer()
    val labelColor = Color(0xFFDCE6F2)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(s.t("Sky", "السماء"), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
        val labels = listOf(s.t("Dawn", "الفجر"), s.t("After sunset", "بعد المغرب"))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, label ->
                SegmentedButton(
                    selected = (i == 0) == dawn,
                    onClick = { dawn = i == 0 },
                    shape = SegmentedButtonDefaults.itemShape(i, labels.size),
                ) { Text(label, maxLines = 1) }
            }
        }
        Canvas(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(14.dp))) {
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
            view.forEach { st ->
                if (st.alt < 1.0 || st.az < 50.0 || st.az > 310.0) return@forEach
                val x = ((st.az - 50.0) / 260.0 * w).toFloat()
                val y = (horizon - (st.alt / 75.0) * (horizon - 24.dp.toPx())).toFloat()
                val isFocus = st.def.ar == focus
                drawCircle(if (isFocus) Color(0xFFFFE9B8) else Color.White, radius = (if (isFocus) 3.5f else 2.2f).dp.toPx(), center = Offset(x, y))
                if (isFocus) drawCircle(Color(0xFFFFD58A), radius = 11.dp.toPx(), center = Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                val layout = measurer.measure(st.def.name(s), if (isFocus) big else small)
                val lx = (x - layout.size.width / 2f).coerceIn(2.dp.toPx(), w - layout.size.width - 2.dp.toPx())
                drawText(layout, topLeft = Offset(lx, y - layout.size.height - 7.dp.toPx()))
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
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cs.surfaceContainerLowest)) {
            FactRow(s.t("Rising in the east", "يطلع في الشرق"), rising.ifBlank { "—" })
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            FactRow(s.t("Setting in the west", "يغيب في الغرب"), setting.ifBlank { "—" })
        }
        Text(
            s.t(
                "A rough view of the sky of ${place.name(s)} on ${s.dayMonth(day)}, worked out from the stars' positions.",
                "رسم تقريبي لسماء ${place.name(s)} يوم ${s.dayMonth(day)}، يُحسب من مواقع النجوم.",
            ),
            fontSize = 12.sp, lineHeight = 20.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/** One star: its dates, its season and where the sun is when it begins. */
@Composable
fun NawhScreen(s: Settings, today: LocalDate, idx: Int) {
    val cs = MaterialTheme.colorScheme
    val n = NAWHS[idx]
    val season = SEASONS[n.season]
    val (from, to) = Stars.nawhRange(idx, today)
    val inside = !today.isBefore(from) && !today.isAfter(to)
    val number = (idx + 26) % NAWHS.size + 1
    val firstOfSeason = NAWHS.indexOfFirst { it.season == n.season }
    val inSeason = idx - firstOfSeason + 1
    val (sFrom, sTo) = Stars.seasonRange(n.season, today)
    val seasonLen = java.time.temporal.ChronoUnit.DAYS.between(sFrom, sTo).toInt() + 1

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(NAWH_COLOR.copy(alpha = 0.10f)).padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(s.t("Star ${s.num(number)} of ${s.num(NAWHS.size)}", "النوء ${s.num(number)} من ${s.num(NAWHS.size)}"), fontSize = 13.sp, color = NAWH_COLOR, fontWeight = FontWeight.SemiBold)
            Text(n.name(s), fontFamily = Amiri, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text(s.range(from, to), fontSize = 14.sp, color = cs.onSurfaceVariant)
            if (inside) {
                val d = java.time.temporal.ChronoUnit.DAYS.between(from, today).toInt() + 1
                val len = java.time.temporal.ChronoUnit.DAYS.between(from, to).toInt() + 1
                Spacer(Modifier.height(10.dp))
                Bar(d.toFloat() / len, NAWH_COLOR)
                Text(
                    s.t("Day ${s.num(d)} of ${s.num(len)}", "اليوم ${s.num(d)} من ${s.num(len)}"),
                    fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cs.surfaceContainerLowest)) {
            FactRow(s.t("Season", "الموسم"), season.name(s))
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            FactRow(
                s.t("Place in the season", "ترتيبه في الموسم"),
                s.t("${s.num(inSeason)} of ${s.num(Stars.starsIn(n.season))}", "${s.num(inSeason)} من ${s.num(Stars.starsIn(n.season))}"),
            )
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            FactRow(s.t("Season dates", "فترة الموسم"), s.range(sFrom, sTo))
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            FactRow(
                s.t("Length", "المدة"),
                s.t("${s.num(java.time.temporal.ChronoUnit.DAYS.between(from, to).toInt() + 1)} days", "${s.num(java.time.temporal.ChronoUnit.DAYS.between(from, to).toInt() + 1)} يومًا"),
            )
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
            FactRow(
                s.t("Sun at the start", "الشمس عند بدايته"),
                s.num(n.signDay) + " " + s.t(SIGNS[n.sign].second, SIGNS[n.sign].first),
            )
        }

        SkySection(s, if (inside) today else from.plusDays(6), n.ar)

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
                s.t("What is known", "ما عُرف عنها"),
                s.t(
                    "The start of winter for the Arabs. Cold grows at night and by day as it goes on, and its signs are fog, dew, breath showing in the air and falling leaves. Description: Al-Zaaq calendar.",
                    "البداية الفعلية للشتاء عند العرب. يزداد البرد في الليل والنهار مع تقدّم أيامها، ومن علاماتها الضباب والندى وخروج البخار من الفم وتساقط أوراق الشجر. الوصف: تقويم الزعاق.",
                ),
            )
        }

        Text(
            s.t(
                "Dates: Umm al-Qura calendar. A traditional calendar that describes nature and does not govern it.",
                "المواعيد: تقويم أم القرى. تقويم تراثي يصف الطبيعة ولا يحكمها.",
            ),
            fontSize = 12.sp, lineHeight = 20.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(16.dp))
    }
}
