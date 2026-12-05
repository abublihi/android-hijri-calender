package com.hijricalendar

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.luminance
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.LocalSize
import androidx.glance.appwidget.SizeMode
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.compose.ui.graphics.toArgb
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

// ================================================================ per-widget settings

/** What the user chose on the widget settings screen. Stored per widget. */
data class WCfg(
    val label: Int = 0,            // 0 = number + name, 1 = number only, 2 = name only
    val greg: Boolean = true,      // second calendar line
    val holidays: Boolean = true,  // occasions and official holidays
    val events: Boolean = true,    // the user's own events
    val theme: Int = 0,            // 0 = system, 1 = light, 2 = dark
    val accent: Int = 1,             // 1 = system (Material You), 0 = app color, otherwise custom
    val opacity: Int = 90,         // background, percent
    val textSize: Int = 1,         // 0 small, 1 normal, 2 large
    val bg: Int = 1,               // 1 = system (Material You), 0 = automatic, otherwise custom
    val action: Int = -1,          // corner button: -1 default of the widget, 0 none, 1 new event, 2 open app
)

object WidgetCfg {
    private fun p(ctx: Context) = ctx.getSharedPreferences("widget_cfg", Context.MODE_PRIVATE)

    fun load(ctx: Context, id: Int): WCfg {
        val sp = p(ctx)
        val d = WCfg()
        return WCfg(
            label = sp.getInt("$id.label", d.label),
            greg = sp.getBoolean("$id.greg", d.greg),
            holidays = sp.getBoolean("$id.holidays", d.holidays),
            events = sp.getBoolean("$id.events", d.events),
            theme = sp.getInt("$id.theme", d.theme),
            accent = sp.getInt("$id.accent", d.accent),
            opacity = sp.getInt("$id.opacity", d.opacity),
            textSize = sp.getInt("$id.textSize", d.textSize),
            bg = sp.getInt("$id.bg", d.bg),
            action = sp.getInt("$id.action", d.action),
        )
    }

    fun save(ctx: Context, id: Int, c: WCfg) {
        p(ctx).edit()
            .putInt("$id.label", c.label).putBoolean("$id.greg", c.greg)
            .putBoolean("$id.holidays", c.holidays).putBoolean("$id.events", c.events)
            .putInt("$id.theme", c.theme).putInt("$id.accent", c.accent)
            .putInt("$id.opacity", c.opacity).putInt("$id.textSize", c.textSize)
            .putInt("$id.bg", c.bg).putInt("$id.action", c.action)
            .apply()
    }

    fun delete(ctx: Context, id: Int) {
        val e = p(ctx).edit()
        p(ctx).all.keys.filter { it.startsWith("$id.") }.forEach { e.remove(it) }
        e.apply()
    }
}

// ================================================================ colors and data

internal class WPal(val card: Color, val tx: Color, val tx2: Color, val accent: Color, val onAccent: Color, val red: Color)

private fun isCustom(v: Int) = v != 0 && v != 1

private fun palette(ctx: Context, c: WCfg, s: Settings): WPal {
    val canDyn = android.os.Build.VERSION.SDK_INT >= 31
    val dark = when {
        isCustom(c.bg) -> Color(c.bg).luminance() < 0.45f
        c.theme == 1 -> false
        c.theme == 2 -> true
        else -> (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
    val dynBg = canDyn && c.bg == 1
    val dynAcc = canDyn && c.accent == 1
    val sch = if (dynBg || dynAcc) {
        if (dark) androidx.compose.material3.dynamicDarkColorScheme(ctx) else androidx.compose.material3.dynamicLightColorScheme(ctx)
    } else null
    val base = when {
        dynAcc && sch != null -> sch.primary
        isCustom(c.accent) -> Color(c.accent)
        else -> ACCENTS[s.accent.coerceIn(0, ACCENTS.lastIndex)]
    }
    // On a dark card, lighten a fixed accent so it stays readable.
    val acc = if (dark && !(dynAcc && sch != null)) androidx.compose.ui.graphics.lerp(base, Color.White, 0.35f) else base
    val onAcc = if (dynAcc && sch != null) sch.onPrimary else if (dark) Color(0xFF08201A) else Color.White
    val card = when {
        dynBg && sch != null -> sch.secondaryContainer
        isCustom(c.bg) -> Color(c.bg)
        dark -> Color(0xFF161C19)
        else -> Color(0xFFFFFFFF)
    }
    val tx = if (dynBg && sch != null) sch.onSecondaryContainer else if (dark) Color(0xFFE9EFEB) else Color(0xFF17201C)
    val tx2 = if (dynBg && sch != null) sch.onSecondaryContainer.copy(alpha = 0.75f) else if (dark) Color(0xFFA3B0A9) else Color(0xFF58635D)
    return WPal(card, tx, tx2, acc, onAcc, if (dark) Color(0xFFF28B82) else Color(0xFFB3261E))
}

internal class WSnap(val s: Settings, val today: LocalDate, val all: List<EventEntity>, val byDay: Map<LocalDate, List<EventEntity>>)

private suspend fun loadSnap(ctx: Context): WSnap {
    val s = loadSettings(ctx)
    HijriEngine.method = s.method
    HijriEngine.adjust = s.adjust
    val all = AppDb.get(ctx).dao().snapshot()
    val today = LocalDate.now()
    return WSnap(s, today, all, expand(all, today.minusDays(1), today.plusDays(45)))
}

private fun WSnap.monthLabel(c: WCfg, d: LocalDate, withYear: Boolean = false): String {
    val (n, name) = if (s.hijriPrimary) HijriEngine.toHijri(d).let { it.month to s.hijriMonthName(it.month) } else d.monthValue to s.gregMonthName(d.monthValue)
    val year = if (withYear) " " + s.num(if (s.hijriPrimary) HijriEngine.toHijri(d).year else d.year) else ""
    return when (c.label) { 0 -> "$name (${s.num(n)})"; 1 -> s.num(n); else -> name } + year
}

private fun WSnap.dateLine(c: WCfg, d: LocalDate, hijri: Boolean): String {
    val dd: Int; val mm: Int; val yy: Int; val name: String
    if (hijri) { val h = HijriEngine.toHijri(d); dd = h.day; mm = h.month; yy = h.year; name = s.hijriMonthName(h.month) }
    else { dd = d.dayOfMonth; mm = d.monthValue; yy = d.year; name = s.gregMonthName(d.monthValue) }
    return when (c.label) {
        0 -> "${s.num(dd)} $name (${s.num(mm)}) ${s.num(yy)}"
        1 -> "${s.num(dd)}/${s.num(mm)}/${s.num(yy)}"
        else -> "${s.num(dd)} $name ${s.num(yy)}"
    }
}

private fun WSnap.dayNumber(d: LocalDate) = s.num(if (s.hijriPrimary) HijriEngine.toHijri(d).day else d.dayOfMonth)

private class Item(val title: String, val time: String, val color: Color, val occasion: Boolean, val day: LocalDate)

/** Occasions, holidays and the user's events of one day, in the order shown in the app. */
private fun WSnap.itemsOf(d: LocalDate, c: WCfg): List<Item> {
    val out = ArrayList<Item>()
    val h = HijriEngine.toHijri(d)
    if (c.holidays) {
        s.occasionOf(h)?.let { out += Item(if (s.arabic) it.ar else it.en, "", Color(0xFFBF4A00), true, d) }
        s.specialsOn(d, h).forEach { out += Item(it.label(s), "", Color(0xFFBF4A00), true, d) }
    }
    if (c.events) {
        byDay[d].orEmpty().sortedWith(compareBy({ !it.allDay }, { it.startMin })).forEach {
            out += Item(
                it.title.ifBlank { s.t("(No title)", "(بدون عنوان)") },
                if (it.allDay) s.t("All day", "طوال اليوم") else s.timeText(it.startMin),
                eventColor(it.color), false, d,
            )
        }
    }
    return out
}

// ================================================================ shared pieces

private val OPEN_APP = "com.hijricalendar.OPEN"
private val NEW_EVENT = "com.hijricalendar.NEW_EVENT"
private val OPEN_DAY = "com.hijricalendar.OPEN_DAY"

/** Opens the app on a given day. The day is in the data so each day gets its own pending intent. */
private fun openDayAction(ctx: Context, d: LocalDate) = actionStartActivity(
    Intent(ctx, MainActivity::class.java).setAction(OPEN_DAY).setData(android.net.Uri.parse("ahilla://day/${d.toEpochDay()}")),
)

private fun fs(c: WCfg, v: Float) = (v * when (c.textSize) { 0 -> 0.9f; 2 -> 1.15f; else -> 1f }).sp

private fun txt(c: WCfg, size: Float, color: Color, bold: Boolean = false, align: TextAlign? = null) =
    TextStyle(color = ColorProvider(color), fontSize = fs(c, size), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = align)

@Composable
private fun Card(ctx: Context, c: WCfg, p: WPal, padH: Int, padV: Int, content: @Composable () -> Unit) {
    Box(
        GlanceModifier.fillMaxSize()
            .background(ColorProvider(p.card.copy(alpha = c.opacity / 100f)))
            .cornerRadius(32.dp)
            .padding(horizontal = padH.dp, vertical = padV.dp)
            .clickable(actionStartActivity(Intent(ctx, MainActivity::class.java).setAction(OPEN_APP))),
    ) { content() }
}

/** Moon drawn for a Hijri day from its approximate age: thin crescent on the 1st, full on the 14th to 15th, thin again by the 28th. */
private fun moonBitmap(day: Int, len: Int, lit: Color, dark: Color, px: Int = 256): android.graphics.Bitmap {
    val bmp = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    val cx = px / 2f; val r = px / 2f - 6f
    val d = day.coerceIn(1, len)
    // A Hijri day starts about a day or two after the new moon; the moon's age at midday is roughly day + 0.8.
    val p = ((d + 0.8f) / 29.53f).coerceIn(0f, 1f)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.color = dark.toArgb(); cv.drawCircle(cx, cx, r, paint)
    val rx = r * kotlin.math.abs(kotlin.math.cos(2 * Math.PI * p)).toFloat()
    val circle = android.graphics.RectF(cx - r, cx - r, cx + r, cx + r)
    val ell = android.graphics.RectF(cx - rx, cx - r, cx + rx, cx + r)
    val path = android.graphics.Path()
    val waxing = p < 0.5f
    val crescent = (p < 0.25f) || (p > 0.75f)
    path.arcTo(circle, -90f, 180f)                       // right half of the disc, top to bottom
    if (crescent) path.arcTo(ell, 90f, -180f) else path.arcTo(ell, 90f, 180f)
    path.close()
    paint.color = lit.toArgb()
    cv.save()
    if (!waxing) cv.scale(-1f, 1f, cx, cx)               // waning: lit side on the left
    if (p in 0.02f..0.985f) cv.drawPath(path, paint)
    cv.restore()
    return bmp
}

private fun moonFor(d: LocalDate): Pair<Int, Int> {
    val h = HijriEngine.toHijri(d)
    return h.day to HijriEngine.monthLength(h.year, h.month)
}

/** The small button in a corner: adds an event, shows the moon, or is hidden, as chosen for the widget. */
@Composable
private fun ActionButton(ctx: Context, c: WCfg, p: WPal, default: Int, size: Int = 40) {
    val a = if (c.action < 0) default else c.action
    if (a == 0) return
    if (a == 2) {
        val (day, len) = moonFor(LocalDate.now())
        Image(
            provider = ImageProvider(moonBitmap(day, len, p.accent, p.tx2.copy(alpha = 0.3f))),
            contentDescription = null, modifier = GlanceModifier.size(size.dp),
        )
        return
    }
    Box(
        GlanceModifier.size(size.dp).background(ColorProvider(p.accent)).cornerRadius((size / 3).dp)
            .clickable(actionStartActivity(Intent(ctx, MainActivity::class.java).setAction(NEW_EVENT))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_plus), contentDescription = null,
            colorFilter = ColorFilter.tint(ColorProvider(p.onAccent)),
            modifier = GlanceModifier.size((size * 0.55f).dp),
        )
    }
}

internal abstract class BaseWidget : GlanceAppWidget() {
    open val pad: Int = 16
    open val padH: Int get() = pad
    @Composable abstract fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val wid = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val snap0 = loadSnap(context)
        val c0 = WidgetCfg.load(context, wid)
        provideContent {
            // Glance keeps a session alive for a while and reuses it on update, so reload when the bus ticks.
            val ver by WidgetBus.version.collectAsState()
            val start = remember { ver }
            var snap by remember { mutableStateOf(snap0) }
            var c by remember { mutableStateOf(c0) }
            LaunchedEffect(ver) {
                if (ver != start) {
                    snap = loadSnap(context)
                    c = WidgetCfg.load(context, wid)
                }
            }
            val p = palette(context, c, snap.s)
            Card(context, c, p, padH, pad) { Body(context, snap, c, p) }
        }
    }
}

object WidgetBus {
    val version = kotlinx.coroutines.flow.MutableStateFlow(0)
}

// ================================================================ the five widgets

internal class StripWidget : BaseWidget() {
    override val pad = 6
    override val padH get() = 20
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val today = snap.today
        val second = if (c.greg && s.secondaryText(today) != null) snap.dateLine(c, today, !s.hijriPrimary) else null
        Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                Text(
                    s.dowName(today.dayOfWeek) + (if (second != null) " · $second" else ""),
                    style = txt(c, 13f, p.tx2), maxLines = 1,
                )
                Text(snap.dateLine(c, today, s.hijriPrimary), style = txt(c, 21f, p.tx, bold = true), maxLines = 1)
            }
            ActionButton(ctx, c, p, 2, 44)
        }
    }
}

internal class TodayWidget : BaseWidget() {
    override val pad = 12
    override val padH get() = 16
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val today = snap.today
        val special = snap.itemsOf(today, c.copy(events = false)).firstOrNull()
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s.dowName(today.dayOfWeek), style = txt(c, 13f, p.tx2, bold = true), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                ActionButton(ctx, c, p, 2, 26)
            }
            Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.CenterStart) {
                Text(snap.dayNumber(today), style = txt(c, 54f, p.accent, bold = true), maxLines = 1)
            }
            Text(snap.monthLabel(c, today, withYear = true), style = txt(c, if (c.label == 1) 18f else 13f, p.tx, bold = true), maxLines = 1)
            if (c.greg && s.secondaryText(today) != null) Text(snap.dateLine(c, today, !s.hijriPrimary), style = txt(c, 11f, p.tx2), maxLines = 1)
            if (special != null) Text(special.title, style = txt(c, 11f, p.accent, bold = true), maxLines = 1)
        }
    }
}

internal class MoonWidget : BaseWidget() {
    override val pad = 10
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val (day, len) = moonFor(snap.today)
        val h = HijriEngine.toHijri(snap.today)
        Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(GlanceModifier.defaultWeight().fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(
                    provider = ImageProvider(moonBitmap(day, len, p.accent, p.tx2.copy(alpha = 0.3f))),
                    contentDescription = null, modifier = GlanceModifier.size(52.dp),
                )
            }
            Text(s.num(day) + " " + s.hijriMonthName(h.month), style = txt(c, 18f, p.tx, bold = true), maxLines = 1)
            val greg = if (c.greg) s.secondaryText(snap.today)?.let { " · $it" } ?: "" else ""
            Text(s.num(h.year) + greg, style = txt(c, 12f, p.tx2), maxLines = 1)
        }
    }
}

internal class SeasonWidget : BaseWidget() {
    override val pad = 12
    override val padH get() = 16
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val k = Stars.at(snap.today)
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(s.t("Season", "الموسم"), style = txt(c, 12f, p.tx2, bold = true), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                ActionButton(ctx, c, p, 2, 26)
            }
            Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.CenterStart) {
                Text(SEASONS[k.season].name(s), style = txt(c, 26f, SEASON_COLOR, bold = true), maxLines = 1)
            }
            Text(
                s.t("Day ${s.num(k.seasonDay)} of ${s.num(k.seasonLen)}", "اليوم ${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"),
                style = txt(c, 12f, p.tx2), maxLines = 1,
            )
            Spacer(GlanceModifier.height(6.dp))
            androidx.glance.appwidget.LinearProgressIndicator(
                progress = k.seasonDay.toFloat() / k.seasonLen.coerceAtLeast(1),
                modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                color = ColorProvider(SEASON_COLOR),
                backgroundColor = ColorProvider(SEASON_COLOR.copy(alpha = 0.2f)),
            )
            Spacer(GlanceModifier.height(6.dp))
            Text(
                s.t("Star ", "نوء ") + NAWHS[k.nawh].name(s) + " · " + s.num(k.nawhDay) + "/" + s.num(k.nawhLen),
                style = txt(c, 12f, p.tx, bold = true), maxLines = 1,
            )
        }
    }
}

internal class NextWidget : BaseWidget() {
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val now = LocalDateTime.now()
        val nowMin = now.hour * 60 + now.minute
        var found: EventEntity? = null
        var more = 0
        var foundDay = snap.today
        for (i in 0..40) {
            val d = snap.today.plusDays(i.toLong())
            val list = snap.byDay[d].orEmpty()
                .filter { i > 0 || it.allDay || it.endMin >= nowMin }
                .sortedWith(compareBy({ !it.allDay }, { it.startMin }))
            if (list.isNotEmpty()) { found = list.first(); more = list.size - 1; foundDay = d; break }
        }
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(s.t("Next event", "الحدث القادم"), style = txt(c, 12f, p.tx2, bold = true), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                ActionButton(ctx, c, p, 2, 30)
            }
            Spacer(GlanceModifier.height(8.dp))
            if (found == null) {
                Text(s.t("No upcoming events", "لا أحداث قادمة"), style = txt(c, 15f, p.tx2))
            } else {
                val e = found
                Row(GlanceModifier.fillMaxWidth().clickable(openDayAction(ctx, foundDay))) {
                    Box(GlanceModifier.width(5.dp).height(44.dp).background(ColorProvider(eventColor(e.color))).cornerRadius(3.dp)) {}
                    Spacer(GlanceModifier.width(10.dp))
                    Column {
                        Text(e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }, style = txt(c, 16f, p.tx, bold = true), maxLines = 2)
                        val time = if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin) + " – " + s.timeText(e.endMin)
                        Text(time, style = txt(c, 12f, p.tx2), maxLines = 1)
                        if (foundDay != snap.today) Text(s.dowName(foundDay.dayOfWeek) + " · " + s.primaryText(foundDay), style = txt(c, 11f, p.accent, bold = true), maxLines = 1)
                    }
                }
                Spacer(GlanceModifier.defaultWeight())
                if (more > 0) Text(s.t("+$more more", "+${s.num(more)} أخرى"), style = txt(c, 12f, p.accent, bold = true))
            }
        }
    }
}

internal class AgendaWidget : BaseWidget() {
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val rows = ArrayList<Pair<String?, Item?>>()   // (day header, item)
        for (i in 0..14) {
            val d = snap.today.plusDays(i.toLong())
            val items = snap.itemsOf(d, c)
            if (items.isEmpty() && i > 0) continue
            if (i > 0) rows += (if (i == 1) s.t("Tomorrow", "غدًا") else s.dowName(d.dayOfWeek) + " " + snap.dayNumber(d)) to null
            items.forEach { rows += null to it }
            if (rows.size >= 6) break
        }
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    Text(
                        s.dowName(snap.today.dayOfWeek) + " " + snap.dateLine(c, snap.today, s.hijriPrimary),
                        style = txt(c, 16f, p.tx, bold = true), maxLines = 1,
                    )
                    if (c.greg && s.secondaryText(snap.today) != null)
                        Text(snap.dateLine(c, snap.today, !s.hijriPrimary), style = txt(c, 12f, p.tx2), maxLines = 1)
                }
                ActionButton(ctx, c, p, 1, 30)
            }
            Spacer(GlanceModifier.height(4.dp))
            if (rows.isEmpty()) Text(s.t("No events", "لا توجد أحداث"), style = txt(c, 13f, p.tx2))
            rows.take(6).forEach { (head, item) ->
                if (head != null) {
                    Text(head, style = txt(c, 12f, p.accent, bold = true), modifier = GlanceModifier.padding(top = 4.dp))
                } else if (item != null) {
                    Row(GlanceModifier.fillMaxWidth().height(28.dp).clickable(openDayAction(ctx, item.day)), verticalAlignment = Alignment.CenterVertically) {
                        Box(GlanceModifier.width(4.dp).height(20.dp).background(ColorProvider(item.color)).cornerRadius(2.dp)) {}
                        Spacer(GlanceModifier.width(10.dp))
                        Text(
                            (if (item.occasion) "✦ " else "") + item.title,
                            style = txt(c, 14f, if (item.occasion) p.accent else p.tx, bold = !item.occasion),
                            modifier = GlanceModifier.defaultWeight(), maxLines = 1,
                        )
                        if (item.time.isNotEmpty()) Text(item.time, style = txt(c, 12f, p.tx2), maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Today and the next days with events, as colored rows; used beside the month grid on big screens. */
@Composable
private fun AgendaPanel(ctx: Context, snap: WSnap, c: WCfg, p: WPal, maxRows: Int, big: Boolean) {
    val s = snap.s
    val rows = ArrayList<Pair<String?, Item?>>()
    for (i in 0..20) {
        val d = snap.today.plusDays(i.toLong())
        val items = snap.itemsOf(d, c)
        if (items.isEmpty() && i > 0) continue
        rows += (if (i == 0) s.t("Today", "اليوم") + " · " + s.dowName(d.dayOfWeek) + " " + snap.dayNumber(d)
        else if (i == 1) s.t("Tomorrow", "غدًا") else s.dowName(d.dayOfWeek) + " " + snap.dayNumber(d)) to null
        items.forEach { rows += null to it }
        if (rows.size >= maxRows) break
    }
    Column(GlanceModifier.fillMaxSize()) {
        var shownAny = false
        rows.take(maxRows).forEach { (head, item) ->
            if (head != null) {
                Text(head, style = txt(c, if (big) 15f else 13f, p.accent, bold = true), maxLines = 1, modifier = GlanceModifier.padding(top = 6.dp, bottom = 2.dp))
            } else if (item != null) {
                shownAny = true
                Row(
                    GlanceModifier.fillMaxWidth().height(if (big) 34.dp else 28.dp).clickable(openDayAction(ctx, item.day)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(GlanceModifier.width(4.dp).height(if (big) 24.dp else 18.dp).background(ColorProvider(item.color)).cornerRadius(2.dp)) {}
                    Spacer(GlanceModifier.width(8.dp))
                    Text(
                        (if (item.occasion) "✦ " else "") + item.title,
                        style = txt(c, if (big) 15f else 13f, if (item.occasion) p.accent else p.tx, bold = !item.occasion),
                        modifier = GlanceModifier.defaultWeight(), maxLines = 1,
                    )
                    if (item.time.isNotEmpty()) Text(item.time, style = txt(c, 12f, p.tx2), maxLines = 1)
                }
            }
        }
        if (!shownAny) Text(s.t("No events", "لا توجد أحداث"), style = txt(c, 14f, p.tx2), modifier = GlanceModifier.padding(top = 6.dp))
    }
}

/**
 * The month grid. It reads the real widget size: numbers grow with the cells, the day circle and dots scale,
 * and on very wide sizes (foldables, tablets) an agenda panel appears beside the grid.
 */
internal class MonthWidget : BaseWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override val pad = 12
    override val padH get() = 14

    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val today = snap.today
        val size = LocalSize.current
        val w = size.width.value - 28f
        val hAll = size.height.value - 24f
        val wide = w >= 380f
        val m = s.monthOf(today)
        val cells = s.cells(m)
        val off = s.offset(m.first)
        val weeks = (off + cells.size + 6) / 7
        val byDay = expand(snap.all, m.first, m.first.plusDays(m.len - 1L))
        val sub = if (c.greg && s.mode != CalMode.HIJRI_ONLY)
            s.dowName(today.dayOfWeek) + " · " + snap.dateLine(c, today, !s.hijriPrimary)
        else null
        val gridW = if (wide) w * 0.56f else w
        val headerH = if (sub != null) 50f else 34f
        val cellW = gridW / 7f
        val cellH = ((hAll - headerH - 22f) / weeks).coerceAtLeast(18f)
        val numSize = minOf(cellW * 0.36f, cellH * 0.3f).coerceIn(10f, 17f)
        val circle = (numSize * 1.75f)
        val dot = (cellW * 0.13f).coerceIn(4f, 7f)
        val barText = (numSize * 0.62f).coerceIn(8f, 11f)
        val barH = barText * 1.45f
        val showSec = c.greg && s.mode != CalMode.HIJRI_ONLY
        val secSize = (numSize * 0.66f).coerceIn(8f, 11f)
        val maxBars = if (cellW >= 40f) ((cellH - circle - 4f - (if (showSec) secSize * 1.3f else 0f)) / (barH + 1.5f)).toInt().coerceIn(0, 3) else 0
        val line = ColorProvider(p.tx2.copy(alpha = 0.22f))

        Row(GlanceModifier.fillMaxSize()) {
            Column(if (wide) GlanceModifier.width(gridW.dp).fillMaxHeight() else GlanceModifier.fillMaxSize()) {
                Column(GlanceModifier.fillMaxWidth()) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight()) {
                        Text(snap.monthLabel(c, today, withYear = true), style = txt(c, if (w >= 300f) 19f else 16f, p.tx, bold = true), maxLines = 1)
                        if (sub != null) Text(sub, style = txt(c, 12f, p.tx2), maxLines = 1)
                    }
                    ActionButton(ctx, c, p, 1, if (w >= 300f) 32 else 28)
                }
                Spacer(GlanceModifier.height(4.dp))
                Row(GlanceModifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    s.weekdayOrder().forEach { d ->
                        Box(GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                            Text(s.dowName(d, narrow = true), style = txt(c, (numSize * 0.72f).coerceIn(11f, 17f), if (s.isWeekend(d)) p.red else p.tx2, bold = true))
                        }
                    }
                }
                }
                Box(GlanceModifier.fillMaxWidth().height(1.dp).background(line)) {}
                for (r in 0 until weeks) {
                  Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                        for (col in 0..6) {
                            val cl = cells.getOrNull(r * 7 + col - off)
                            val weekendCol = s.isWeekend(s.weekdayOrder()[col])
                            Row(GlanceModifier.defaultWeight().fillMaxHeight()) {
                                Column(
                                    GlanceModifier.defaultWeight().fillMaxHeight()
                                        
                                        .let { if (cl != null) it.clickable(openDayAction(ctx, cl.date)) else it },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    if (cl != null) {
                                        val isToday = cl.date == today
                                        val holiday = c.holidays && s.specialsOn(cl.date, cl.hijri).any { it.kind == SpecialKind.HOLIDAY }
                                        val evs = if (c.events) byDay[cl.date].orEmpty() else emptyList()
                                        Spacer(GlanceModifier.height(1.dp))
                                        Box(
                                            GlanceModifier.size(circle.dp).background(ColorProvider(if (isToday) p.accent else Color.Transparent)).cornerRadius((circle / 2).dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                s.num(cl.primary),
                                                style = txt(
                                                    c, numSize,
                                                    when {
                                                        isToday -> p.onAccent
                                                        holiday -> p.accent
                                                        s.isWeekend(cl.date.dayOfWeek) -> p.red
                                                        else -> p.tx
                                                    },
                                                    bold = isToday || holiday, align = TextAlign.Center,
                                                ),
                                            )
                                        }
                                        if (showSec && cl.secondary != null) Text(s.num(cl.secondary), style = txt(c, secSize, p.tx2, align = TextAlign.Center), maxLines = 1)
                                        if (c.holidays) {
                                            val sp = s.specialsOn(cl.date, cl.hijri)
                                            val band = when {
                                                sp.any { it.kind == SpecialKind.HOLIDAY } -> Color(0xFFC9972B)
                                                sp.any { it.kind == SpecialKind.SCHOOL } -> Color(0xFF14A3B3)
                                                else -> null
                                            }
                                            if (band != null) Box(GlanceModifier.fillMaxWidth().height(3.dp).background(ColorProvider(band))) {}
                                        }
                                        if (evs.isNotEmpty()) {
                                            if (maxBars > 0) {
                                                val shown = if (evs.size > maxBars) maxBars - 1 else evs.size
                                                evs.take(shown).forEach { e ->
                                                    val col2 = eventColor(e.color)
                                                    Box(GlanceModifier.fillMaxWidth().padding(horizontal = 1.dp, vertical = 0.5.dp)) {
                                                        Text(
                                                            e.title.ifBlank { "•" },
                                                            modifier = GlanceModifier.fillMaxWidth().background(ColorProvider(col2)).cornerRadius(6.dp).padding(horizontal = 2.dp),
                                                            style = txt(c, barText, if (col2.luminance() > 0.6f) Color.Black else Color.White, bold = true),
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                                if (evs.size > maxBars) Text("+" + s.num(evs.size - shown), style = txt(c, barText, p.tx2, bold = true), maxLines = 1)
                                            } else {
                                                Spacer(GlanceModifier.height(2.dp))
                                                Box(GlanceModifier.size(dot.dp).background(ColorProvider(eventColor(evs.first().color))).cornerRadius((dot / 2).dp)) {}
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (r < weeks - 1) Box(GlanceModifier.fillMaxWidth().height(1.dp).background(line)) {}
                  }
                }
            }
            if (wide) {
                Spacer(GlanceModifier.width(14.dp))
                Box(GlanceModifier.width(1.dp).fillMaxHeight().background(ColorProvider(p.tx2.copy(alpha = 0.25f)))) {}
                Spacer(GlanceModifier.width(14.dp))
                Box(GlanceModifier.defaultWeight().fillMaxHeight()) {
                    AgendaPanel(ctx, snap, c, p, ((hAll - 20f) / 30f).toInt().coerceAtLeast(3), big = hAll >= 300f)
                }
            }
        }
    }
}

// ================================================================ receivers

abstract class BaseReceiver : GlanceAppWidgetReceiver() {
    override fun onEnabled(context: Context) { super.onEnabled(context); WidgetTick.schedule(context) }
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetTick.schedule(context)
    }
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetCfg.delete(context, it) }
    }
}

class StripReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = StripWidget() }
class TodayReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = TodayWidget() }
class NextReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = NextWidget() }
class AgendaReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = AgendaWidget() }
class SeasonReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = SeasonWidget() }
class MoonReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = MoonWidget() }
class MonthReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = MonthWidget() }

// ================================================================ keeping them current

object WidgetUpdater {
    suspend fun all(ctx: Context) {
        WidgetBus.version.value++
        runCatching { StripWidget().updateAll(ctx) }
        runCatching { TodayWidget().updateAll(ctx) }
        runCatching { NextWidget().updateAll(ctx) }
        runCatching { AgendaWidget().updateAll(ctx) }
        runCatching { MonthWidget().updateAll(ctx) }
        runCatching { MoonWidget().updateAll(ctx) }
        runCatching { SeasonWidget().updateAll(ctx) }
    }

    /** Which widget class (by name) a widget id belongs to, then refresh just that kind. */
    suspend fun refreshKind(ctx: Context, appWidgetId: Int) {
        WidgetBus.version.value++
        val cls = AppWidgetManager.getInstance(ctx).getAppWidgetInfo(appWidgetId)?.provider?.className ?: return all(ctx)
        when {
            cls.endsWith("StripReceiver") -> StripWidget().updateAll(ctx)
            cls.endsWith("TodayReceiver") -> TodayWidget().updateAll(ctx)
            cls.endsWith("NextReceiver") -> NextWidget().updateAll(ctx)
            cls.endsWith("AgendaReceiver") -> AgendaWidget().updateAll(ctx)
            cls.endsWith("MonthReceiver") -> MonthWidget().updateAll(ctx)
            cls.endsWith("MoonReceiver") -> MoonWidget().updateAll(ctx)
            cls.endsWith("SeasonReceiver") -> SeasonWidget().updateAll(ctx)
            else -> all(ctx)
        }
    }
}

/** Refreshes the widgets after midnight, and when the clock or time zone changes. */
class WidgetTick : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try { WidgetUpdater.all(context) } finally { schedule(context); pending.finish() }
        }
    }

    companion object {
        fun schedule(ctx: Context) {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val next = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 5_000
            val pi = PendingIntent.getBroadcast(
                ctx, 4711, Intent(ctx, WidgetTick::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.set(AlarmManager.RTC, next, pi)
        }
    }
}
