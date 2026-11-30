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
import androidx.glance.GlanceId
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
    val accent: Int = 0xFF0E7C66.toInt(),
    val opacity: Int = 90,         // background, percent
    val textSize: Int = 1,         // 0 small, 1 normal, 2 large
    val bg: Int = 0,               // 0 = automatic, otherwise a custom background color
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

private class WPal(val card: Color, val tx: Color, val tx2: Color, val accent: Color, val onAccent: Color, val red: Color)

private fun palette(ctx: Context, c: WCfg): WPal {
    val custom = c.bg != 0
    val dark = when {
        custom -> Color(c.bg).luminance() < 0.45f
        c.theme == 1 -> false
        c.theme == 2 -> true
        else -> (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
    val accent = Color(c.accent)
    // On a dark card, lighten the accent so it stays readable.
    val acc = if (dark) androidx.compose.ui.graphics.lerp(accent, Color.White, 0.35f) else accent
    val card = if (custom) Color(c.bg) else if (dark) Color(0xFF1B2622) else Color(0xFFF6F8F5)
    return if (dark) WPal(card, Color(0xFFE4EAE6), Color(0xFFB4BFB9), acc, Color(0xFF08201A), Color(0xFFF2897E))
    else WPal(card, Color(0xFF1B1F1D), Color(0xFF4A524E), acc, Color.White, Color(0xFFC0392B))
}

private class WSnap(val s: Settings, val today: LocalDate, val all: List<EventEntity>, val byDay: Map<LocalDate, List<EventEntity>>)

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
    return when (c.label) { 0 -> "${s.num(n)} · $name"; 1 -> s.num(n); else -> name } + year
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

private class Item(val title: String, val time: String, val color: Color, val occasion: Boolean)

/** Occasions, holidays and the user's events of one day, in the order shown in the app. */
private fun WSnap.itemsOf(d: LocalDate, c: WCfg): List<Item> {
    val out = ArrayList<Item>()
    val h = HijriEngine.toHijri(d)
    if (c.holidays) {
        s.occasionOf(h)?.let { out += Item(if (s.arabic) it.ar else it.en, "", Color(0xFFBF4A00), true) }
        s.specialsOn(d, h).forEach { out += Item(it.label(s), "", Color(0xFFBF4A00), true) }
    }
    if (c.events) {
        byDay[d].orEmpty().sortedWith(compareBy({ !it.allDay }, { it.startMin })).forEach {
            out += Item(
                it.title.ifBlank { s.t("(No title)", "(بدون عنوان)") },
                if (it.allDay) s.t("All day", "طوال اليوم") else s.timeText(it.startMin),
                eventColor(it.color), false,
            )
        }
    }
    return out
}

// ================================================================ shared pieces

private val OPEN_APP = "com.hijricalendar.OPEN"
private val NEW_EVENT = "com.hijricalendar.NEW_EVENT"

private fun fs(c: WCfg, v: Float) = (v * when (c.textSize) { 0 -> 0.9f; 2 -> 1.15f; else -> 1f }).sp

private fun txt(c: WCfg, size: Float, color: Color, bold: Boolean = false, align: TextAlign? = null) =
    TextStyle(color = ColorProvider(color), fontSize = fs(c, size), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = align)

@Composable
private fun Card(ctx: Context, c: WCfg, p: WPal, padH: Int, padV: Int, content: @Composable () -> Unit) {
    Box(
        GlanceModifier.fillMaxSize()
            .background(ColorProvider(p.card.copy(alpha = c.opacity / 100f)))
            .cornerRadius(28.dp)
            .padding(horizontal = padH.dp, vertical = padV.dp)
            .clickable(actionStartActivity(Intent(ctx, MainActivity::class.java).setAction(OPEN_APP))),
    ) { content() }
}

/** The small button in a corner: adds an event, opens the app, or is hidden, as chosen for the widget. */
@Composable
private fun ActionButton(ctx: Context, c: WCfg, p: WPal, default: Int, size: Int = 40) {
    val a = if (c.action < 0) default else c.action
    if (a == 0) return
    Box(
        GlanceModifier.size(size.dp).background(ColorProvider(p.accent)).cornerRadius((size / 3).dp)
            .clickable(actionStartActivity(Intent(ctx, MainActivity::class.java).setAction(if (a == 1) NEW_EVENT else OPEN_APP))),
        contentAlignment = Alignment.Center,
    ) {
        if (a == 1) Text("+", style = TextStyle(color = ColorProvider(p.onAccent), fontSize = (size * 0.6f).sp, fontWeight = FontWeight.Bold))
        else Text("📅", style = TextStyle(fontSize = (size * 0.45f).sp))
    }
}

private abstract class BaseWidget : GlanceAppWidget() {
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
            Card(context, c, palette(context, c), padH, pad) { Body(context, snap, c, palette(context, c)) }
        }
    }
}

object WidgetBus {
    val version = kotlinx.coroutines.flow.MutableStateFlow(0)
}

// ================================================================ the five widgets

private class StripWidget : BaseWidget() {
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
            ActionButton(ctx, c, p, 1, 44)
        }
    }
}

private class TodayWidget : BaseWidget() {
    override val pad = 12
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val today = snap.today
        val special = snap.itemsOf(today, c.copy(events = false)).firstOrNull()
        val count = if (c.events) snap.byDay[today].orEmpty().size else 0
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(s.dowName(today.dayOfWeek), style = txt(c, 13f, p.tx2, bold = true), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                ActionButton(ctx, c, p, 0, 30)
            }
            Text(snap.dayNumber(today), style = txt(c, 44f, p.accent, bold = true), maxLines = 1)
            Text(snap.monthLabel(c, today), style = txt(c, if (c.label == 1) 22f else 14f, p.tx, bold = true), maxLines = 1)
            if (special != null) Text(special.title, style = txt(c, 12f, p.accent, bold = true), maxLines = 1)
            else if (c.greg) s.secondaryText(today)?.let { Text(it, style = txt(c, 12f, p.tx2), maxLines = 1) }
            Spacer(GlanceModifier.defaultWeight())
            if (count > 0) Text(s.t("$count events today", "${s.num(count)} أحداث اليوم"), style = txt(c, 11f, p.tx2), maxLines = 1)
        }
    }
}

private class NextWidget : BaseWidget() {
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
                ActionButton(ctx, c, p, 0, 30)
            }
            Spacer(GlanceModifier.height(8.dp))
            if (found == null) {
                Text(s.t("No upcoming events", "لا أحداث قادمة"), style = txt(c, 15f, p.tx2))
            } else {
                val e = found
                Row(GlanceModifier.fillMaxWidth()) {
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

private class AgendaWidget : BaseWidget() {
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
                Text(
                    s.t("Today · ", "اليوم · ") + s.dowName(snap.today.dayOfWeek) + " " + snap.dayNumber(snap.today),
                    style = txt(c, 15f, p.tx, bold = true), modifier = GlanceModifier.defaultWeight(), maxLines = 1,
                )
                ActionButton(ctx, c, p, 1, 30)
            }
            Spacer(GlanceModifier.height(4.dp))
            if (rows.isEmpty()) Text(s.t("No events", "لا توجد أحداث"), style = txt(c, 13f, p.tx2))
            rows.take(6).forEach { (head, item) ->
                if (head != null) {
                    Text(head, style = txt(c, 12f, p.accent, bold = true), modifier = GlanceModifier.padding(top = 4.dp))
                } else if (item != null) {
                    Row(GlanceModifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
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

private class MonthWidget : BaseWidget() {
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal) {
        val s = snap.s
        val today = snap.today
        val m = s.monthOf(today)
        val cells = s.cells(m)
        val off = s.offset(m.first)
        val total = off + cells.size
        val weeks = (total + 6) / 7
        val byDay = expand(snap.all, m.first, m.first.plusDays(m.len - 1L))
        Column(GlanceModifier.fillMaxSize()) {
            Text(snap.monthLabel(c, today, withYear = true), style = txt(c, 16f, p.tx, bold = true), maxLines = 1)
            if (c.greg) s.monthSubtitle(m)?.let { Text(it, style = txt(c, 11f, p.tx2), maxLines = 1) }
            Spacer(GlanceModifier.height(6.dp))
            Row(GlanceModifier.fillMaxWidth()) {
                s.weekdayOrder().forEach { d ->
                    Box(GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                        Text(s.dowName(d, narrow = true), style = txt(c, 11f, if (s.isWeekend(d)) p.red else p.tx2, bold = true))
                    }
                }
            }
            for (r in 0 until weeks) {
                Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    for (col in 0..6) {
                        val cell = cells.getOrNull(r * 7 + col - off)
                        Box(GlanceModifier.defaultWeight().fillMaxHeight(), contentAlignment = Alignment.Center) {
                            if (cell != null) {
                                val isToday = cell.date == today
                                val holiday = c.holidays && s.specialsOn(cell.date, cell.hijri).any { it.kind == SpecialKind.HOLIDAY }
                                val hasEvent = c.events && byDay[cell.date].orEmpty().isNotEmpty()
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        if (isToday) GlanceModifier.size(26.dp).background(ColorProvider(p.accent)).cornerRadius(13.dp) else GlanceModifier.size(26.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            s.num(cell.primary),
                                            style = txt(
                                                c, 12f,
                                                when {
                                                    isToday -> p.onAccent
                                                    holiday -> p.accent
                                                    s.isWeekend(cell.date.dayOfWeek) -> p.red
                                                    else -> p.tx
                                                },
                                                bold = isToday || holiday, align = TextAlign.Center,
                                            ),
                                        )
                                    }
                                    Box(GlanceModifier.size(4.dp).background(ColorProvider(if (hasEvent) p.accent else Color.Transparent)).cornerRadius(2.dp)) {}
                                }
                            }
                        }
                    }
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
