package com.hijricalendar

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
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
import java.time.temporal.ChronoUnit

// ================================================================ per-widget settings

/** What the user chose on the widget settings screen. Stored per widget. */
data class WCfg(
    val label: Int = 0,            // 0 = number + name, 1 = number only, 2 = name only
    val greg: Boolean = true,      // second calendar line
    val holidays: Boolean = true,  // occasions and official holidays
    val events: Boolean = true,    // the user's own events
    val theme: Int = 0,            // 0 = system, 1 = light, 2 = dark
    val accent: Int = 0,           // 0 = the app's colour, 1 = system (Material You), otherwise custom
    val opacity: Int = 90,         // background, percent
    val textSize: Int = 1,         // 0 small, 1 normal, 2 large
    val bg: Int = 0,               // 0 = the app's colours, 1 = system (Material You), otherwise custom
    val action: Int = -1,          // corner button: -1 default of the widget, 0 none, 1 new event, 2 moon phase
    val side: Int = 0,             // date strip, beside the date: 0 auto (next event today, else the next occasion), 1 season, 2 countdown, 3 none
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
            side = sp.getInt("$id.side", d.side),
        )
    }

    fun save(ctx: Context, id: Int, c: WCfg) {
        p(ctx).edit()
            .putInt("$id.label", c.label).putBoolean("$id.greg", c.greg)
            .putBoolean("$id.holidays", c.holidays).putBoolean("$id.events", c.events)
            .putInt("$id.theme", c.theme).putInt("$id.accent", c.accent)
            .putInt("$id.opacity", c.opacity).putInt("$id.textSize", c.textSize)
            .putInt("$id.bg", c.bg).putInt("$id.action", c.action).putInt("$id.side", c.side)
            .apply()
    }

    fun delete(ctx: Context, id: Int) {
        val e = p(ctx).edit()
        p(ctx).all.keys.filter { it.startsWith("$id.") }.forEach { e.remove(it) }
        e.apply()
    }
}

// ================================================================ colours (design: tokens.json, WidgetsAll)

internal class WPal(
    val card: Color, val tx: Color, val tx2: Color, val accent: Color, val onAccent: Color, val red: Color,
    val accC: Color, val onAccC: Color, val line: Color, val tn: Tones,
)

private fun isCustom(v: Int) = v != 0 && v != 1

private fun palette(ctx: Context, c: WCfg, s: Settings): WPal {
    val canDyn = android.os.Build.VERSION.SDK_INT >= 31
    val dark = when {
        isCustom(c.bg) -> Color(c.bg).luminance() < 0.45f
        c.theme == 1 -> false
        c.theme == 2 -> true
        else -> (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
    val sysBg = canDyn && c.bg == 1
    val sysAcc = canDyn && c.accent == 1
    val sch = if (sysBg || sysAcc) {
        if (dark) androidx.compose.material3.dynamicDarkColorScheme(ctx) else androidx.compose.material3.dynamicLightColorScheme(ctx)
    } else null
    val appAcc = s.accent.coerceIn(0, ACCENTS.lastIndex)
    // The design's own tokens when nothing is customised.
    val exact = !isCustom(c.accent) && !(sysAcc && sch != null) && appAcc == 0
    val card = when {
        sysBg && sch != null -> sch.secondaryContainer
        isCustom(c.bg) -> Color(c.bg)
        dark -> Color(0xFF161C19)
        else -> Color(0xFFFFFFFF)
    }
    val accent = when {
        sysAcc && sch != null -> sch.primary
        exact -> if (dark) Color(0xFF5FD0B4) else Color(0xFF0E7C66)
        else -> (if (isCustom(c.accent)) Color(c.accent) else ACCENTS[appAcc]).let { if (dark) lerp(it, Color.White, 0.35f) else it }
    }
    val onAccent = when {
        sysAcc && sch != null -> sch.onPrimary
        dark -> Color(0xFF04281F)
        else -> Color.White
    }
    val accC = when {
        sysAcc && sch != null -> sch.primaryContainer
        exact -> if (dark) Color(0xFF174D40) else Color(0xFFD3EEE4)
        else -> lerp(card, accent, if (dark) 0.28f else 0.16f)
    }
    val onAccC = when {
        sysAcc && sch != null -> sch.onPrimaryContainer
        exact -> if (dark) Color(0xFFC4F3E4) else Color(0xFF05382D)
        else -> accent
    }
    val tx = if (sysBg && sch != null) sch.onSecondaryContainer else if (dark) Color(0xFFE9EFEB) else Color(0xFF17201C)
    val tx2 = if (sysBg && sch != null) sch.onSecondaryContainer.copy(alpha = 0.75f) else if (dark) Color(0xFFA3B0A9) else Color(0xFF58635D)
    val line = if (sysBg || isCustom(c.bg)) tx2.copy(alpha = 0.22f) else if (dark) Color(0xFF2A3430) else Color(0xFFE2E5DD)
    val tn = if (dark) DARK_TONES else LIGHT_TONES
    return WPal(card, tx, tx2, accent, onAccent, tn.wk, accC, onAccC, line, tn)
}

private val SKY_TOP = Color(0xFF0B1733)
private val SKY_MID = Color(0xFF143055)
private val SKY_LOW = Color(0xFF1D5565)
private val SEA_STAR = Color(0xFFFFC66B)
private val BLU_STAR = Color(0xFF9CC8F5)
private val SKY_TX2 = Color(0xFFC9D6EA)
private val SKY_TX3 = Color(0xFFDCE6F5)

// ================================================================ data

internal class WSnap(val s: Settings, val today: LocalDate, val all: List<EventEntity>, val byDay: Map<LocalDate, List<EventEntity>>)

private suspend fun loadSnap(ctx: Context): WSnap {
    val s = loadSettings(ctx)
    HijriEngine.method = s.method
    HijriEngine.adjust = s.adjust
    val all = AppDb.get(ctx).dao().snapshot()
    val today = LocalDate.now()
    return WSnap(s, today, all, expand(all, today.minusDays(1), today.plusDays(45)))
}

/** A month's name as the widget shows it: with its number in brackets, the number alone, or the name alone. */
private fun WSnap.monthName(c: WCfg, n: Int, hijri: Boolean): String {
    val name = if (hijri) s.hijriMonthName(n) else s.gregMonthName(n)
    return when (c.label) {
        1 -> s.num(n)
        2 -> name
        else -> if (s.monthNumber) "$name (${s.num(n)})" else name
    }
}

/** «جمادى الآخرة (٦) ١٤٤٨»: the month of [d] in the primary calendar, with its year. */
private fun WSnap.monthTitle(c: WCfg, d: LocalDate): String =
    if (s.hijriPrimary) HijriEngine.toHijri(d).let { monthName(c, it.month, true) + " " + s.num(it.year) }
    else monthName(c, d.monthValue, false) + " " + s.num(d.year)

/** «٢٥ جمادى الآخرة (٦)» with the year when [year] is set; label 1 gives «٢٥/٦/١٤٤٨». */
private fun WSnap.dateLine(c: WCfg, d: LocalDate, hijri: Boolean, year: Boolean = true): String {
    val dd: Int; val mm: Int; val yy: Int
    if (hijri) { val h = HijriEngine.toHijri(d); dd = h.day; mm = h.month; yy = h.year }
    else { dd = d.dayOfMonth; mm = d.monthValue; yy = d.year }
    if (c.label == 1) return "${s.num(dd)}/${s.num(mm)}" + if (year) "/${s.num(yy)}" else ""
    return "${s.num(dd)} ${monthName(c, mm, hijri)}" + if (year) " ${s.num(yy)}" else ""
}

private fun WSnap.dayNumber(d: LocalDate) = s.num(if (s.hijriPrimary) HijriEngine.toHijri(d).day else d.dayOfMonth)

/** The other calendar's line, or null when it is hidden. */
private fun WSnap.secondLine(c: WCfg, d: LocalDate, year: Boolean = true): String? =
    if (c.greg && s.secondaryText(d) != null) dateLine(c, d, !s.hijriPrimary, year) else null

/** «السبت · ٢٥» for agenda day headers; the first of a Hijri month reads «غرة رجب». */
private fun WSnap.dayHead(c: WCfg, d: LocalDate): String {
    val h = HijriEngine.toHijri(d)
    val day = if (s.hijriPrimary && h.day == 1) s.t("1 ", "غرة ") + monthName(c.copy(label = 2), h.month, true) else dayNumber(d)
    val rel = when (ChronoUnit.DAYS.between(today, d).toInt()) {
        0 -> s.t("Today", "اليوم") + " · "
        1 -> s.t("Tomorrow", "غدًا") + " · "
        else -> ""
    }
    return rel + s.dowName(d.dayOfWeek) + (if (rel.isEmpty()) " · " else " ") + day
}

/** True once a timed event of today has ended: lists show what is left of the day, not what has passed. */
private fun ended(e: EventEntity, d: LocalDate, today: LocalDate, nowMin: Int): Boolean =
    d == today && !e.allDay && e.endMin <= nowMin && (e.repeat != "NONE" || e.endDay <= today.toEpochDay())

private fun nowMinute(): Int = LocalDateTime.now().let { it.hour * 60 + it.minute }

/** kind: 0 event, 1 occasion, 2 holiday, 3 school, 4 start of a season. */
private class Item(val title: String, val time: String, val color: Color, val kind: Int, val day: LocalDate)

/** The user's events of one day, then its occasion, holidays and the start of a season, in the order shown in the app. */
private fun WSnap.itemsOf(d: LocalDate, c: WCfg): List<Item> {
    val out = ArrayList<Item>()
    val h = HijriEngine.toHijri(d)
    if (c.events) {
        val nowMin = nowMinute()
        byDay[d].orEmpty().filter { !ended(it, d, today, nowMin) }.sortedWith(compareBy({ !it.allDay }, { it.startMin })).forEach {
            out += Item(
                it.title.ifBlank { s.t("(No title)", "(بدون عنوان)") },
                if (it.allDay) s.t("All day", "طوال اليوم") else s.timeText(it.startMin),
                eventColor(it.color), 0, d,
            )
        }
    }
    if (c.holidays) {
        s.occasionOf(h)?.let { out += Item(if (s.arabic) it.ar else it.en, "", Color.Unspecified, 1, d) }
        s.specialsOn(d, h).forEach { out += Item(it.label(s), "", Color.Unspecified, if (it.kind == SpecialKind.HOLIDAY) 2 else 3, d) }
        if (s.starsCard) {
            val k = Stars.at(d)
            if (k.isSeasonStart) out += Item(
                s.t("Start of ", "دخول ") + SEASONS[k.season].name(s) + " · " + s.t("${k.seasonLen} days", "${s.num(k.seasonLen)} " + if (k.seasonLen in 3..10) "أيام" else "يومًا"),
                "", Color.Unspecified, 4, d,
            )
        }
    }
    return out
}

/**
 * The Arabs named every three nights of the month after the moon's light in them (al-Jawaliqi, «Takmilat
 * islah ma taghlat fihi al-'amma»): ghurar, nufal, tusa', 'ushar, bid, dura', zulam, hanadis, da'adi, mihaq.
 */
internal fun Settings.nightsName(day: Int): String = when (day) {
    in 1..3 -> t("Ghurar nights", "ليالي الغُرَر")
    in 4..6 -> t("Nufal nights", "ليالي النُّفَل")
    in 7..9 -> t("Tusa' nights", "ليالي التُّسَع")
    in 10..12 -> t("'Ushar nights", "ليالي العُشَر")
    in 13..15 -> t("White nights", "ليالي البِيض")
    in 16..18 -> t("Dura' nights", "ليالي الدُّرَع")
    in 19..21 -> t("Zulam nights", "ليالي الظُّلَم")
    in 22..24 -> t("Hanadis nights", "ليالي الحَنادِس")
    in 25..27 -> t("Da'adi nights", "ليالي الدَّآدِئ")
    else -> t("Mihaq nights", "ليالي المِحاق")
}

/** «بعد يومين», «بعد ٥ أيام», «بعد ١٣ يومًا», «غدًا», «اليوم»; English «in 2 days», «tomorrow», «today». */
internal fun Settings.inDays(n: Int): String = when {
    n <= 0 -> t("today", "اليوم")
    n == 1 -> t("tomorrow", "غدًا")
    else -> t("in $n days", "بعد " + arCount(n, "يوم", "يومين", "أيام", "يومًا", "يوم"))
}

/** The moon widget's last line: days to the full moon (the 14th) in the first half, then to the next month. */
internal fun Settings.moonCountdown(d: LocalDate): String {
    val h = HijriEngine.toHijri(d)
    return if (h.day < 14) t("Full moon ", "البدر ") + inDays(14 - h.day)
    else hijriMonthName(h.month % 12 + 1) + " " + inDays(HijriEngine.monthLength(h.year, h.month) - h.day + 1)
}

/** The next occasion from [from] on (today included) and the days to it, or null when occasions are off. */
private fun WSnap.nextOccasion(from: LocalDate = today): Pair<Occasion, LocalDate>? {
    for (i in 0..400) {
        val d = from.plusDays(i.toLong())
        s.occasionOf(HijriEngine.toHijri(d))?.let { return it to d }
    }
    return null
}

// ================================================================ shared pieces

private val OPEN_APP = "com.hijricalendar.OPEN"
private val NEW_EVENT = "com.hijricalendar.NEW_EVENT"
private val OPEN_DAY = "com.hijricalendar.OPEN_DAY"

private fun openApp(ctx: Context) = actionStartActivity(Intent(ctx, MainActivity::class.java).setAction(OPEN_APP))

/** Opens the app on a given day. The day is in the data so each day gets its own pending intent. */
private fun openDayAction(ctx: Context, d: LocalDate) = actionStartActivity(
    Intent(ctx, MainActivity::class.java).setAction(OPEN_DAY).setData(android.net.Uri.parse("ahilla://day/${d.toEpochDay()}")),
)

private fun scale(c: WCfg) = when (c.textSize) { 0 -> 0.9f; 2 -> 1.15f; else -> 1f }

/** weight: 0 regular, 1 medium (the design's 600), 2 bold. */
/**
 * Widget text is sized in dp, not scaled again by the system font size: every widget layout is worked out in
 * dp from the space it gets, and a large system font made the text taller than its row and cut it
 * (weekday names, band labels, the second calendar's numbers). The titles in [BmpText] were already in dp.
 */
private val sysFontScale: Float get() = android.content.res.Resources.getSystem().configuration.fontScale.coerceAtLeast(0.5f)

private fun txt(c: WCfg, size: Float, color: Color, weight: Int = 0, align: TextAlign? = null) =
    TextStyle(
        color = ColorProvider(color), fontSize = (size * scale(c) / sysFontScale).sp, textAlign = align,
        fontWeight = when (weight) { 2 -> FontWeight.Bold; 1 -> FontWeight.Medium; else -> FontWeight.Normal },
    )

private object WFonts {
    private val cache = HashMap<Int, android.graphics.Typeface>()
    fun get(ctx: Context, res: Int): android.graphics.Typeface = synchronized(cache) {
        cache.getOrPut(res) {
            runCatching { androidx.core.content.res.ResourcesCompat.getFont(ctx, res) }.getOrNull() ?: android.graphics.Typeface.DEFAULT_BOLD
        }
    }
}

private class TextImg(val bmp: Bitmap, val w: Float, val h: Float)

/**
 * Text drawn into a bitmap, so the widget can use the app's fonts (Amiri for titles and big numbers).
 * When it is wider than [maxW] (dp) it is drawn smaller: titles are never cut short.
 */
private fun textImg(ctx: Context, text: String, sizeSp: Float, color: Color, font: Int, maxW: Float): TextImg {
    val d = ctx.resources.displayMetrics.density
    val paint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        typeface = WFonts.get(ctx, font); textSize = sizeSp * d; this.color = color.toArgb()
    }
    var w = android.text.Layout.getDesiredWidth(text, paint)
    val maxPx = maxW * d
    if (maxPx > 0f && w > maxPx) { paint.textSize = paint.textSize * maxPx / w; w = android.text.Layout.getDesiredWidth(text, paint) }
    val lw = kotlin.math.ceil(w).toInt().coerceAtLeast(1) + 2
    val layout = android.text.StaticLayout.Builder.obtain(text, 0, text.length, paint, lw)
        .setTextDirection(android.text.TextDirectionHeuristics.FIRSTSTRONG_LTR)
        .setIncludePad(true).setMaxLines(1).build()
    val h = layout.height.coerceAtLeast(1)
    val full = Bitmap.createBitmap(lw, h, Bitmap.Config.ARGB_8888)
    layout.draw(android.graphics.Canvas(full))
    // Crop the font's tall line box to the drawn glyphs, so the text sits where the design puts it.
    val px = IntArray(lw * h)
    full.getPixels(px, 0, lw, 0, 0, lw, h)
    fun empty(y: Int): Boolean { for (x in 0 until lw) if ((px[y * lw + x] ushr 24) != 0) return false; return true }
    var top = 0; var bot = h - 1
    while (top < bot && empty(top)) top++
    while (bot > top && empty(bot)) bot--
    val pad = (2 * d).toInt()
    val t = (top - pad).coerceAtLeast(0); val b = (bot + pad).coerceAtMost(h - 1)
    return TextImg(Bitmap.createBitmap(full, 0, t, lw, b - t + 1), lw / d, (b - t + 1) / d)
}

/** Weekday names for a widget grid: full when they all fit [colW] dp at [sizeDp], else short, else one letter. */
private fun weekNames(s: Settings, colW: Float, sizeDp: Float, bold: Boolean): List<String> {
    val d = android.content.res.Resources.getSystem().displayMetrics.density
    val paint = android.graphics.Paint().apply {
        textSize = sizeDp * d
        typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
    }
    val room = (colW - 4f) * d
    val days = s.weekdayOrder()
    val full = days.map { s.dowName(it) }
    val short = days.map { s.dowShort(it) }
    return when {
        full.all { paint.measureText(it) <= room } -> full
        short.all { paint.measureText(it) <= room } -> short
        else -> days.map { s.dowLetter(it) }
    }
}

/** A title or a big number in the app's fonts. [font] is a font resource; [maxW] in dp. */
@Composable
private fun BmpText(ctx: Context, c: WCfg, text: String, size: Float, color: Color, font: Int, maxW: Float, modifier: GlanceModifier = GlanceModifier) {
    val ti = textImg(ctx, text, size * scale(c), color, font, maxW)
    Image(
        provider = ImageProvider(ti.bmp), contentDescription = text,
        modifier = modifier.width(ti.w.dp).height(ti.h.dp), contentScale = ContentScale.Fit,
    )
}

/** Lit side of the moon and the craters on it (design: Moon, revision 4). */
private val MOON_LIT = Color(0xFFD3E0E3)
private val MOON_CRATER = Color(0xFFA9C6C9)
/** Dark side on light cards; on dark cards it is the card darkened, so it stays visible. */
private val MOON_SHADE = Color(0xFF2F4F4F)

/** Craters on the lit side, as (x, y, half width, half height) in parts of the radius before the tilt. */
private val MOON_CRATERS = floatArrayOf(
    0.02f, -0.58f, 0.20f, 0.09f,
    -0.08f, 0.00f, 0.16f, 0.16f,
    0.50f, 0.18f, 0.16f, 0.30f,
    0.62f, -0.32f, 0.09f, 0.09f,
    0.28f, 0.74f, 0.14f, 0.09f,
    -0.50f, 0.42f, 0.08f, 0.08f,
    -0.62f, -0.12f, 0.14f, 0.20f,
)

/** Colour of the moon's dark side on a card of colour [card]. */
private fun moonShade(card: Color): Color {
    val l = card.luminance()
    return when {
        l > 0.3f -> MOON_SHADE
        l < 0.03f -> MOON_SHADE
        else -> lerp(card, Color.Black, 0.4f)
    }
}

/**
 * Moon drawn for a Hijri day from its approximate age: thin crescent on the 1st, full on the 14th to 15th, thin again
 * by the 28th. The dark side is a plain disc, the lit side carries the craters, and the whole moon leans 40°.
 * Crescents never go thinner than a tenth of the radius, so the first and last days still show, and still grow day by day.
 */
private fun moonBitmap(day: Int, len: Int, shade: Color, px: Int = 256): Bitmap {
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    val c = px / 2f; val r = px / 2f - 2f
    val d = day.coerceIn(1, len)
    // A Hijri day starts about a day or two after the new moon; the moon's age at midday is roughly day + 0.8.
    val p = ((d + 0.8f) / 29.53f).coerceIn(0f, 1f)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    cv.rotate(-40f, c, c)
    paint.color = shade.toArgb(); cv.drawCircle(c, c, r, paint)

    val crescent = p < 0.25f || p > 0.75f
    var rx = r * kotlin.math.abs(kotlin.math.cos(2 * Math.PI * p)).toFloat()
    if (crescent) rx = r - (0.1f * r + (r - rx) * 0.9f)
    val circle = android.graphics.RectF(c - r, c - r, c + r, c + r)
    val ell = android.graphics.RectF(c - rx, c - r, c + rx, c + r)
    val lit = android.graphics.Path()
    lit.arcTo(circle, -90f, 180f)                        // right half of the disc, top to bottom
    if (crescent) lit.arcTo(ell, 90f, -180f) else lit.arcTo(ell, 90f, 180f)
    lit.close()
    if (p >= 0.5f) lit.transform(android.graphics.Matrix().apply { setScale(-1f, 1f, c, c) }) // waning: lit side on the left

    cv.save()
    cv.clipPath(lit)
    paint.color = MOON_LIT.toArgb(); cv.drawCircle(c, c, r, paint)
    paint.color = MOON_CRATER.toArgb()
    val o = android.graphics.RectF()
    for (i in MOON_CRATERS.indices step 4) {
        val x = c + MOON_CRATERS[i] * r; val y = c + MOON_CRATERS[i + 1] * r
        val w = MOON_CRATERS[i + 2] * r; val h = MOON_CRATERS[i + 3] * r
        o.set(x - w, y - h, x + w, y + h); cv.drawOval(o, paint)
    }
    cv.restore()
    return bmp
}

private fun moonFor(d: LocalDate): Pair<Int, Int> {
    val h = HijriEngine.toHijri(d)
    return h.day to HijriEngine.monthLength(h.year, h.month)
}

@Composable
private fun MoonImage(p: WPal, sizeDp: Float, day: LocalDate = LocalDate.now()) {
    val (d, len) = moonFor(day)
    Image(
        provider = ImageProvider(moonBitmap(d, len, moonShade(p.card))),
        contentDescription = null, modifier = GlanceModifier.size(sizeDp.dp),
    )
}

/** Night sky of the season widgets (design: SKY): a 165° gradient with a few stars. */
private fun skyBitmap(ctx: Context, wDp: Float, hDp: Float): Bitmap {
    val k = (1.5f).coerceAtMost(700f / maxOf(wDp, hDp, 1f))
    val w = (wDp * k).toInt().coerceAtLeast(8); val h = (hDp * k).toInt().coerceAtLeast(8)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    val a = Math.toRadians(165.0)
    val vx = kotlin.math.sin(a).toFloat(); val vy = -kotlin.math.cos(a).toFloat()
    val half = (kotlin.math.abs(w * vx) + kotlin.math.abs(h * vy)) / 2f
    val cx = w / 2f; val cy = h / 2f
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.shader = android.graphics.LinearGradient(
        cx - vx * half, cy - vy * half, cx + vx * half, cy + vy * half,
        intArrayOf(SKY_TOP.toArgb(), SKY_MID.toArgb(), SKY_LOW.toArgb()), floatArrayOf(0f, 0.58f, 1f),
        android.graphics.Shader.TileMode.CLAMP,
    )
    cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    paint.shader = null
    val rnd = java.util.Random((wDp.toInt() * 31 + hDp.toInt()).toLong())
    val count = (wDp * hDp / 1400f).toInt().coerceIn(6, 60)
    repeat(count) {
        paint.color = android.graphics.Color.argb((90 + rnd.nextInt(150)), 255, 255, 255)
        cv.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, (0.5f + rnd.nextFloat() * 0.9f) * k, paint)
    }
    return bmp
}

/** The round button in a corner: adds an event, shows the moon, or is hidden, as chosen for the widget. */
@Composable
private fun ActionButton(ctx: Context, c: WCfg, p: WPal, default: Int, size: Int = 32) {
    val a = if (c.action < 0) default else c.action
    if (a == 0) return
    if (a == 2) { MoonImage(p, size.toFloat()); return }
    Box(
        GlanceModifier.size(size.dp).background(ColorProvider(p.accent)).cornerRadius((size / 2).dp)
            .clickable(actionStartActivity(Intent(ctx, MainActivity::class.java).setAction(NEW_EVENT))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_plus), contentDescription = null,
            colorFilter = ColorFilter.tint(ColorProvider(p.onAccent)),
            modifier = GlanceModifier.size((size * 0.56f).dp),
        )
    }
}

/** A small rounded label with an optional icon (design: chip). */
@Composable
private fun WChip(c: WCfg, text: String, bg: Color, fg: Color, icon: Int?) {
    Row(
        GlanceModifier.background(ColorProvider(bg)).cornerRadius(13.dp).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(ImageProvider(icon), null, GlanceModifier.size(11.dp), colorFilter = ColorFilter.tint(ColorProvider(fg)))
            Spacer(GlanceModifier.width(5.dp))
        }
        Text(text, style = txt(c, 12f, fg, 2), maxLines = 1)
    }
}

@Composable
private fun SeasonChip(snap: WSnap, c: WCfg, p: WPal, d: LocalDate = snap.today) {
    val s = snap.s
    if (!s.starsSeason) return   // the app's «إظهار الموسم»
    val k = Stars.at(d)
    WChip(c, SEASONS[k.season].name(s) + " · " + s.t("${k.seasonDay} of ${k.seasonLen}", "${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"), p.tn.seaC, p.tn.sea, R.drawable.ic_star_fill)
}

@Composable
private fun NawhChip(snap: WSnap, c: WCfg, p: WPal, full: Boolean) {
    val s = snap.s
    if (!s.starsNawh) return   // the app's «إظهار النوء»
    val k = Stars.at(snap.today)
    val text = NAWHS[k.nawh].name(s) + if (full) " · " + s.t("${k.nawhDay} of ${k.nawhLen}", "${s.num(k.nawhDay)} من ${s.num(k.nawhLen)}") else ""
    WChip(c, text, p.tn.stC, p.tn.st, if (full) R.drawable.ic_moon_line else null)
}

/** An event line (design: ev): a 6×30 colour bar, the title, and the time at the end. */
@Composable
private fun EvRow(ctx: Context, c: WCfg, p: WPal, title: String, time: String, color: Color, day: LocalDate, h: Int = 30) {
    Row(
        GlanceModifier.fillMaxWidth().height(h.dp).clickable(openDayAction(ctx, day)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(GlanceModifier.width(6.dp).height(h.dp).background(ColorProvider(color)).cornerRadius(3.dp)) {}
        Spacer(GlanceModifier.width(10.dp))
        Text(title, style = txt(c, 13.5f, p.tx, 1), maxLines = 1, modifier = GlanceModifier.defaultWeight())
        if (time.isNotEmpty()) {
            Spacer(GlanceModifier.width(6.dp))
            Text(time, style = txt(c, 12f, p.tx2), maxLines = 1)
        }
    }
}

/** An occasion, holiday or season start as a tinted box (design: Agenda 4×4). */
@Composable
private fun ItemBox(ctx: Context, c: WCfg, p: WPal, it: Item) {
    val (bg, fg) = when (it.kind) {
        2 -> p.tn.goldC to p.tn.gold
        3 -> p.tn.tealC to p.tn.teal
        4 -> p.tn.seaC to p.tn.sea
        else -> p.accC to p.onAccC
    }
    Box(
        GlanceModifier.fillMaxWidth().height(32.dp).background(ColorProvider(bg)).cornerRadius(14.dp)
            .padding(horizontal = 10.dp).clickable(openDayAction(ctx, it.day)),
        contentAlignment = Alignment.CenterStart,
    ) { Text(it.title, style = txt(c, 12.5f, fg, 2), maxLines = 1) }
}

@Composable
private fun ItemRow(ctx: Context, c: WCfg, p: WPal, it: Item) {
    if (it.kind == 0) EvRow(ctx, c, p, it.title, it.time, it.color, it.day) else ItemBox(ctx, c, p, it)
}

/** Thin progress bar of the season widgets. */
@Composable
private fun SkyBar(w: Float, frac: Float) {
    Box(GlanceModifier.width(w.dp).height(5.dp).background(ColorProvider(Color.White.copy(alpha = 0.2f))).cornerRadius(3.dp)) {
        Box(GlanceModifier.width((w * frac.coerceIn(0.02f, 1f)).dp).height(5.dp).background(ColorProvider(SEA_STAR)).cornerRadius(3.dp)) {}
    }
}

internal abstract class BaseWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    /** Night sky instead of the glass card (season widgets). */
    open val night: Boolean = false
    open fun pad(w: Float, h: Float): Int = if (h < 100f) 14 else 16

    /** [w] and [h] are the inner size in dp, inside the padding. */
    @Composable abstract fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float)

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
            // What a widget shows (holidays, school, occasions, the other calendar, season and star) follows the
            // app's settings; the widget's own settings are only about how it looks.
            val cfg = c.copy(holidays = true, greg = true)
            val p = palette(context, cfg, snap.s)
            val size = LocalSize.current
            val W = size.width.value; val H = size.height.value
            val pd = pad(W, H)
            // Design: 22 for one row, 28 otherwise, 36 for the full-height month.
            val radius = when { H < 100f -> 22; H >= 520f -> 36; else -> 28 }
            Box(
                GlanceModifier.fillMaxSize()
                    .background(ColorProvider(if (night) SKY_TOP else p.card.copy(alpha = cfg.opacity / 100f)))
                    .cornerRadius(radius.dp)
                    .clickable(openApp(context)),
            ) {
                if (night) Image(ImageProvider(skyBitmap(context, W, H)), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                Box(GlanceModifier.fillMaxSize().padding(pd.dp)) { Body(context, snap, cfg, p, W - 2 * pd, H - 2 * pd) }
            }
        }
    }
}

object WidgetBus {
    val version = kotlinx.coroutines.flow.MutableStateFlow(0)
}

// ================================================================ the widgets (design: WidgetsAll, MonthWidget)

/**
 * Date strip, 4×1 (and 2×1 when narrowed): the moon, the date large with the other calendar over it, and beside
 * it what the widget's setting asks for (design: Strip, StripSettings): the next event of today, else the next
 * occasion (the default), the season, a countdown to the next occasion, or nothing.
 */
internal class StripWidget : BaseWidget() {
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        val s = snap.s
        val today = snap.today
        val narrow = w < 200f
        val second = snap.secondLine(c, today, year = !narrow)
        val top = s.dowName(today.dayOfWeek) + (if (second != null) " · $second" else "")
        val main = snap.dateLine(c, today, s.hijriPrimary, year = !narrow)
        val button = if (narrow) 0f else 46f
        // With something beside it, the date takes at most two thirds and a long month name is drawn a little
        // smaller, so the strip looks the same every month; what is beside it gets the rest.
        val wantSide = !narrow && c.side != 3
        val dateMax = if (wantSide) (w - button) * 0.66f else w - button
        val mainImg = textImg(ctx, main, 19f * scale(c), p.tx, R.font.ibmplexsansarabic_bold, dateMax)
        val topImg = textImg(ctx, top, 11.5f * scale(c), p.tx2, R.font.ibmplexsansarabic_regular, dateMax)
        val sideW = w - button - maxOf(mainImg.w, topImg.w) - 14f
        val side = if (!wantSide || sideW < 64f) 3 else c.side
        Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            if (!narrow) {
                ActionButton(ctx, c, p, 2, 34)
                Spacer(GlanceModifier.width(12.dp))
            }
            Column(GlanceModifier.let { if (side == 3) it.defaultWeight() else it }, verticalAlignment = Alignment.CenterVertically) {
                if (narrow) Text(top, style = txt(c, 11.5f, p.tx2), maxLines = 1)
                else BmpText(ctx, c, top, 11.5f, p.tx2, R.font.ibmplexsansarabic_regular, dateMax)
                Spacer(GlanceModifier.height(2.dp))
                BmpText(ctx, c, main, if (narrow) 16f else 19f, if (narrow) p.accent else p.tx, R.font.ibmplexsansarabic_bold, if (narrow) w else dateMax)
            }
            if (side != 3) {
                Spacer(GlanceModifier.defaultWeight())
                StripSide(ctx, snap, c, p, side, sideW)
            }
        }
    }
}

/** What the date strip shows beside the date, at most [w] dp wide, against the far side. */
@Composable
private fun StripSide(ctx: Context, snap: WSnap, c: WCfg, p: WPal, side: Int, w: Float) {
    val s = snap.s
    val end = Alignment.End
    @Composable fun two(label: String, labelColor: Color, main: String, day: LocalDate) {
        Column(GlanceModifier.width(w.dp).clickable(openDayAction(ctx, day)), horizontalAlignment = end) {
            Text(label, style = txt(c, 11.5f, labelColor, 2, TextAlign.End), maxLines = 1)
            Spacer(GlanceModifier.height(2.dp))
            Text(main, style = txt(c, 15f, p.tx, 2, TextAlign.End), maxLines = 1)
        }
    }
    when (side) {
        1 -> {
            val k = Stars.at(snap.today)
            Column(GlanceModifier.width(w.dp), horizontalAlignment = end) {
                Text(SEASONS[k.season].name(s), style = txt(c, 11.5f, p.tn.sea, 2, TextAlign.End), maxLines = 1)
                Text(s.t("${k.seasonDay} of ${k.seasonLen}", "${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}"), style = txt(c, 15f, p.tx, 2, TextAlign.End), maxLines = 1)
                Spacer(GlanceModifier.height(3.dp))
                Box(GlanceModifier.width(56.dp).height(4.dp).background(ColorProvider(p.tx2.copy(alpha = 0.22f))).cornerRadius(2.dp)) {
                    Box(GlanceModifier.width((56f * (k.seasonDay.toFloat() / k.seasonLen.coerceAtLeast(1)).coerceIn(0.04f, 1f)).dp).height(4.dp).background(ColorProvider(p.tn.sea)).cornerRadius(2.dp)) {}
                }
            }
        }
        2 -> {
            val (o, d) = snap.nextOccasion() ?: return
            val n = ChronoUnit.DAYS.between(snap.today, d).toInt()
            if (n <= 1) { two(o.label(s), p.tn.gold, s.inDays(n).replaceFirstChar { it.uppercase() }, d); return }
            Row(GlanceModifier.width(w.dp).clickable(openDayAction(ctx, d)), verticalAlignment = Alignment.CenterVertically) {
                Spacer(GlanceModifier.defaultWeight())
                Column(horizontalAlignment = end) {
                    Text(s.t("days to", if (n % 100 in 3..10) "أيام على" else "يومًا على"), style = txt(c, 11f, p.tx2, 0, TextAlign.End), maxLines = 1)
                    Text(o.label(s), style = txt(c, 12.5f, p.tx, 2, TextAlign.End), maxLines = 1)
                }
                Spacer(GlanceModifier.width(6.dp))
                BmpText(ctx, c, s.num(n), 30f, p.tn.gold, R.font.amiri_bold, 64f)
            }
        }
        else -> {
            val nowMin = nowMinute()
            val ev = if (c.events) snap.byDay[snap.today].orEmpty().filter { !ended(it, snap.today, snap.today, nowMin) }
                .sortedWith(compareBy({ !it.allDay }, { it.startMin })).firstOrNull() else null
            if (ev != null) {
                two(snap.whenText(ev, snap.today), p.accent, ev.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }, snap.today)
                return
            }
            val (o, d) = snap.nextOccasion() ?: return
            two(o.label(s), p.tn.gold, s.inDays(ChronoUnit.DAYS.between(snap.today, d).toInt()).replaceFirstChar { it.uppercase() }, d)
        }
    }
}

/** Today, 2×2 (and 4×2 when widened): a big Amiri number with the month and year under it. */
internal class TodayWidget : BaseWidget() {
    override fun pad(w: Float, h: Float) = if (w >= 230f && h < 200f) 16 else 14

    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        val s = snap.s
        val today = snap.today
        val title = snap.monthTitle(c, today)
        val second = snap.secondLine(c, today)
        val special = snap.itemsOf(today, c.copy(events = false)).firstOrNull { it.kind != 4 }
        if (w >= 230f && h < 200f) {
            Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                BmpText(ctx, c, snap.dayNumber(today), minOf(92f, h * 0.85f), p.accent, R.font.amiri_bold, w * 0.4f)
                Spacer(GlanceModifier.width(16.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(s.dowName(today.dayOfWeek), style = txt(c, 12.5f, p.tx2), maxLines = 1)
                    BmpText(ctx, c, title, 20f, p.tx, R.font.ibmplexsansarabic_bold, w * 0.6f - 50f)
                    if (second != null) Text(second, style = txt(c, 12f, p.tx2), maxLines = 1)
                    Spacer(GlanceModifier.height(6.dp))
                    if (special != null && h >= 130f) Text(special.title, style = txt(c, 12f, p.accent, 2), maxLines = 1)
                    else SeasonChip(snap, c, p)
                }
                Column(GlanceModifier.fillMaxHeight()) { ActionButton(ctx, c, p, 2, 26) }
            }
            return
        }
        val numSize = minOf(68f, (h - 70f) * 0.95f).coerceAtLeast(28f)
        Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(GlanceModifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionButton(ctx, c, p, 2, 24)
                Spacer(GlanceModifier.defaultWeight())
                Text(s.dowName(today.dayOfWeek), style = txt(c, 12.5f, p.tx2), maxLines = 1)
            }
            Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                BmpText(ctx, c, snap.dayNumber(today), numSize, p.accent, R.font.amiri_bold, w)
            }
            BmpText(ctx, c, title, 13f, p.tx, R.font.ibmplexsansarabic_bold, w)
            if (second != null) Text(second, style = txt(c, 11f, p.tx2, align = TextAlign.Center), maxLines = 1)
            if (special != null && h >= 160f) Text(special.title, style = txt(c, 11f, p.accent, 2, TextAlign.Center), maxLines = 1)
        }
    }
}

/**
 * Moon phase, 1×1 to 2×2: the moon alone, with the day beside it, or (design: Moon, MoonCycle) the name of the
 * month's nights over the moon, the Hijri date with its year and the other calendar under it, and the days to the
 * full moon or to the next month.
 */
internal class MoonWidget : BaseWidget() {
    override fun pad(w: Float, h: Float) = if (w < 100f && h < 100f) 8 else 12

    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        val s = snap.s
        val today = snap.today
        val h0 = HijriEngine.toHijri(today)
        val nights = s.nightsName(h0.day)
        when {
            w < 90f -> Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) { MoonImage(p, minOf(w, h) * 0.66f, today) }
            h < 90f -> Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                MoonImage(p, minOf(30f, h * 0.8f), today)
                Spacer(GlanceModifier.width(10.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(nights, style = txt(c, 11.5f, p.accent, 1), maxLines = 1)
                    BmpText(ctx, c, s.num(h0.day) + " " + snap.monthName(c, h0.month, true), 15f, p.tx, R.font.ibmplexsansarabic_bold, w - 40f)
                }
            }
            else -> {
                val greg = if (s.secondaryText(today) != null || !s.hijriPrimary) snap.dateLine(c, today, false) else null
                // About 70 dp go to the four lines and their gaps; the moon takes what is left.
                val moon = minOf(56f, (h - (if (greg != null) 72f else 56f)) * 0.92f, w * 0.5f).coerceAtLeast(24f)
                Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(nights, style = txt(c, 11.5f, p.accent, 1, TextAlign.Center), maxLines = 1)
                    Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) { MoonImage(p, moon, today) }
                    BmpText(ctx, c, snap.dateLine(c, today, true), 15f, p.tx, R.font.ibmplexsansarabic_bold, w)
                    if (greg != null) Text(greg, style = txt(c, 11f, p.tx2, align = TextAlign.Center), maxLines = 1)
                    Text(s.moonCountdown(today), style = txt(c, 11f, p.tx2, align = TextAlign.Center), maxLines = 1)
                }
            }
        }
    }
}

/** Season, on the night sky: 2×1, 4×1, 2×2 and 4×2 layouts. */
internal class SeasonWidget : BaseWidget() {
    override val night = true
    override fun pad(w: Float, h: Float) = if (h < 100f) 12 else if (w >= 230f) 16 else 16

    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        val s = snap.s
        val k = Stars.at(snap.today)
        val season = SEASONS[k.season].name(s)
        val nawh = NAWHS[k.nawh].name(s)
        val frac = k.seasonDay.toFloat() / k.seasonLen.coerceAtLeast(1)
        val dayOf = s.t("${k.seasonDay} of ${k.seasonLen}", "${s.num(k.seasonDay)} من ${s.num(k.seasonLen)}")
        val white = Color.White
        when {
            h < 90f && w < 200f -> Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(R.drawable.ic_star_fill), null, GlanceModifier.size(18.dp), colorFilter = ColorFilter.tint(ColorProvider(SEA_STAR)))
                Spacer(GlanceModifier.width(8.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(season, style = txt(c, 11f, SEA_STAR), maxLines = 1)
                    Text(dayOf, style = txt(c, 14f, white, 2), maxLines = 1)
                }
            }
            h < 90f -> Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BmpText(ctx, c, season, 24f, white, R.font.amiri_bold, w * 0.5f)
                    Spacer(GlanceModifier.defaultWeight())
                    Text(s.t("Star ", "نوء ") + nawh + " · " + s.num(k.nawhDay) + "/" + s.num(k.nawhLen), style = txt(c, 12f, BLU_STAR, 1), maxLines = 1)
                }
                Spacer(GlanceModifier.height(5.dp))
                SkyBar(w, frac)
            }
            w >= 230f -> {
                val col = (w - 29f) / 2f
                val next = (k.season + 1) % SEASONS.size
                val nextNawh = (k.nawh + 1) % NAWHS.size
                Row(GlanceModifier.fillMaxSize()) {
                    Column(GlanceModifier.width(col.dp).fillMaxHeight()) {
                        Text(s.t("Season · day ", "الموسم · اليوم ") + dayOf, style = txt(c, 12f, SEA_STAR, 1), maxLines = 1)
                        BmpText(ctx, c, season, 40f, white, R.font.amiri_bold, col)
                        Spacer(GlanceModifier.height(4.dp))
                        SkyBar(col, frac)
                        Spacer(GlanceModifier.height(8.dp))
                        Text(SEASONS[next].name(s) + " " + relativeDay(s, k.seasonEnd.plusDays(1), snap.today), style = txt(c, 12f, SKY_TX2), maxLines = 1)
                    }
                    Spacer(GlanceModifier.width(14.dp))
                    Box(GlanceModifier.width(1.dp).fillMaxHeight().background(ColorProvider(white.copy(alpha = 0.18f)))) {}
                    Spacer(GlanceModifier.width(14.dp))
                    Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
                        Text(s.t("Star · ", "النوء · ") + s.t("${k.nawhDay} of ${k.nawhLen}", "${s.num(k.nawhDay)} من ${s.num(k.nawhLen)}"), style = txt(c, 12f, BLU_STAR, 1), maxLines = 1)
                        BmpText(ctx, c, nawh, 34f, white, R.font.amiri_bold, col)
                        Spacer(GlanceModifier.height(6.dp))
                        Text(s.t("Next: ", "التالي: ") + NAWHS[nextNawh].name(s), style = txt(c, 12f, SKY_TX3), maxLines = 1)
                        Text(relativeDay(s, k.nawhEnd.plusDays(1), snap.today), style = txt(c, 12f, SKY_TX3), maxLines = 1)
                    }
                }
            }
            else -> Column(GlanceModifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(ImageProvider(R.drawable.ic_star_fill), null, GlanceModifier.size(13.dp), colorFilter = ColorFilter.tint(ColorProvider(SEA_STAR)))
                    Spacer(GlanceModifier.width(5.dp))
                    Text(s.t("Season", "الموسم"), style = txt(c, 12f, SEA_STAR, 1), maxLines = 1)
                }
                // The name gives way first on short widgets, so «نوء …» at the bottom keeps its place
                // (about 74 dp go to the other lines and gaps; the drawn name is about 1.2 × its size tall).
                BmpText(ctx, c, season, minOf(36f, h * 0.27f, ((h - 32f - 74f) / 1.2f).coerceAtLeast(14f)), white, R.font.amiri_bold, w)
                Spacer(GlanceModifier.height(4.dp))
                SkyBar(w, frac)
                Spacer(GlanceModifier.height(8.dp))
                Text(s.t("Day ", "اليوم ") + dayOf, style = txt(c, 11.5f, SKY_TX2), maxLines = 1)
                Spacer(GlanceModifier.defaultWeight())
                Text(s.t("Star ", "نوء ") + nawh, style = txt(c, 12.5f, BLU_STAR, 1), maxLines = 1)
            }
        }
    }
}

/** The next events after now, at most [max], with their day. */
private fun WSnap.upcoming(max: Int): List<Pair<EventEntity, LocalDate>> {
    val nowMin = nowMinute()
    val out = ArrayList<Pair<EventEntity, LocalDate>>()
    for (i in 0..40) {
        val d = today.plusDays(i.toLong())
        byDay[d].orEmpty()
            .filter { !ended(it, d, today, nowMin) }
            .sortedWith(compareBy({ !it.allDay }, { it.startMin }))
            .forEach { if (out.size < max) out += it to d }
        if (out.size >= max) break
    }
    return out
}

/** «بعد ٣٠ دقيقة», «الآن», «غدًا», «الأحد ٢٦». */
private fun WSnap.whenText(e: EventEntity, d: LocalDate): String {
    val now = LocalDateTime.now()
    val nowMin = now.hour * 60 + now.minute
    if (d == today && !e.allDay) {
        val m = e.startMin - nowMin
        return when {
            m <= 0 -> s.t("Now", "الآن")
            m < 60 -> s.t("in $m min", "بعد " + s.arCount(m, "دقيقة", "دقيقتين", "دقائق", "دقيقة"))
            else -> ((m + 30) / 60).let { hh -> s.t("in $hh h", "بعد " + s.arCount(hh, "ساعة", "ساعتين", "ساعات", "ساعة")) }
        }
    }
    return when (ChronoUnit.DAYS.between(today, d).toInt()) {
        0 -> s.t("Today", "اليوم")
        1 -> s.t("Tomorrow", "غدًا")
        else -> s.dowName(d.dayOfWeek) + " " + dayNumber(d)
    }
}

/** Today's date as the widgets head it: the primary calendar with its year, and the other one under it. */
@Composable
private fun DateHead(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, size: Float = 13.5f) {
    Column {
        BmpText(ctx, c, snap.dateLine(c, snap.today, snap.s.hijriPrimary), size, p.tx, R.font.ibmplexsansarabic_bold, w)
        snap.secondLine(c, snap.today)?.let { Text(it, style = txt(c, 10.5f, p.tx2), maxLines = 1) }
    }
}

/** The next occasion as a gold box: its name and how far it is. Nothing when occasions are off. */
@Composable
private fun OccasionBox(ctx: Context, snap: WSnap, c: WCfg, p: WPal, h: Int = 30) {
    val (o, d) = snap.nextOccasion() ?: return
    Row(
        GlanceModifier.fillMaxWidth().height(h.dp).background(ColorProvider(p.tn.goldC)).cornerRadius(12.dp)
            .padding(horizontal = 10.dp).clickable(openDayAction(ctx, d)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(o.label(snap.s), style = txt(c, 12f, p.tn.gold, 2), maxLines = 1, modifier = GlanceModifier.defaultWeight())
        Spacer(GlanceModifier.width(6.dp))
        Text(snap.s.inDays(ChronoUnit.DAYS.between(snap.today, d).toInt()), style = txt(c, 11f, p.tx2), maxLines = 1)
    }
}

/**
 * Next event (design: Others). 2×2: today's date at the top, a line, and the event with its colour bar: when,
 * the title, the time. With nothing coming: «لا أحداث قادمة» and the next occasion. 4×2: the date, then the
 * next events.
 */
internal class NextWidget : BaseWidget() {
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        val s = snap.s
        if (w >= 230f) {
            val rows = ((h - 40f) / 40f).toInt().coerceIn(1, 4)
            val list = snap.upcoming(rows)
            Column(GlanceModifier.fillMaxSize()) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(GlanceModifier.defaultWeight()) { DateHead(ctx, snap, c, p, w - 34f) }
                    ActionButton(ctx, c, p, 0, 26)
                }
                Spacer(GlanceModifier.height(8.dp))
                if (list.isEmpty()) {
                    Text(s.t("No upcoming events", "لا أحداث قادمة"), style = txt(c, 13f, p.tx2), maxLines = 1)
                    Spacer(GlanceModifier.height(6.dp))
                    OccasionBox(ctx, snap, c, p)
                }
                list.forEachIndexed { i, (e, d) ->
                    if (i > 0) Spacer(GlanceModifier.height(10.dp))
                    val t = if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin)
                    EvRow(ctx, c, p, e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }, if (d == snap.today) t else snap.whenText(e, d) + " · " + t, eventColor(e.color), d)
                }
            }
            return
        }
        val next = snap.upcoming(1).firstOrNull()
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(GlanceModifier.defaultWeight()) { DateHead(ctx, snap, c, p, w - 28f) }
                ActionButton(ctx, c, p, 0, 24)
            }
            Spacer(GlanceModifier.defaultWeight())
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(ColorProvider(p.line))) {}
            Spacer(GlanceModifier.defaultWeight())
            if (next == null) {
                Text(s.t("No upcoming events", "لا أحداث قادمة"), style = txt(c, 13f, p.tx2), maxLines = 1)
                Spacer(GlanceModifier.height(6.dp))
                OccasionBox(ctx, snap, c, p)
                return@Column
            }
            val (e, d) = next
            val time = (if (e.allDay) s.t("All day", "طوال اليوم") else s.timeText(e.startMin)) +
                if (e.location.isNotBlank()) " · " + e.location else ""
            val title = e.title.ifBlank { s.t("(No title)", "(بدون عنوان)") }
            // A long title gets a second line when the widget has room for it (about 88 dp go to the rest).
            val d0 = ctx.resources.displayMetrics.density
            val titleW = android.graphics.Paint().apply { textSize = 15f * scale(c) * d0; typeface = android.graphics.Typeface.DEFAULT_BOLD }.measureText(title) / d0
            val lines = if (titleW > w - 16f && h >= 88f + 22f * scale(c) + 12f) 2 else 1
            Row(GlanceModifier.fillMaxWidth().clickable(openDayAction(ctx, d)), verticalAlignment = Alignment.CenterVertically) {
                Box(GlanceModifier.width(4.dp).height((if (lines == 2) 72 else 52).dp).background(ColorProvider(eventColor(e.color))).cornerRadius(2.dp)) {}
                Spacer(GlanceModifier.width(8.dp))
                Column(GlanceModifier.defaultWeight()) {
                    Text(snap.whenText(e, d), style = txt(c, 11f, p.accent, 2), maxLines = 1)
                    Text(title, style = txt(c, 15f, p.tx, 2), maxLines = lines)
                    Text(time, style = txt(c, 11.5f, p.tx2), maxLines = 1)
                }
            }
        }
    }
}

/** Agenda, 4×3 and 4×4: a header with a round +, then days with their events. */
internal class AgendaWidget : BaseWidget() {
    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        val s = snap.s
        // Fill the height: a header costs about 22 dp, an event or occasion 38 dp.
        var budget = h - 40f
        val days = ArrayList<Pair<LocalDate, List<Item>>>()
        for (i in 0..20) {
            if (budget < 60f) break
            val d = snap.today.plusDays(i.toLong())
            val items = snap.itemsOf(d, c)
            if (items.isEmpty() && i > 0) continue
            budget -= if (days.isEmpty()) 20f else 28f
            val fit = ArrayList<Item>()
            for (it in items) { if (budget < 38f || fit.size >= 4) break; fit += it; budget -= 38f }
            if (items.isEmpty()) budget -= 24f
            days += d to fit
            if (days.size >= 5) break
        }
        // Room left at the bottom: the next occasion, unless it is already in the list (design: Others).
        val occ = snap.nextOccasion()
        val showOcc = occ != null && budget >= 40f && days.none { (_, items) -> items.any { it.kind == 1 && it.day == occ.second } }
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(s.t("Agenda", "الأجندة"), style = txt(c, 14f, p.accent, 2), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                ActionButton(ctx, c, p, 1, 32)
            }
            Spacer(GlanceModifier.height(8.dp))
            days.forEachIndexed { i, (d, items) ->
                Column(GlanceModifier.fillMaxWidth()) {
                    if (d == snap.today) {
                        // Today in full, in both calendars: «اليوم · الخميس ١ رجب (٧) ١٤٤٨ · ١٠ ديسمبر (١٢)».
                        val head = s.t("Today", "اليوم") + " · " + s.dowName(d.dayOfWeek) + " " + snap.dateLine(c, d, s.hijriPrimary) +
                            (snap.secondLine(c, d, year = false)?.let { " · $it" } ?: "")
                        BmpText(ctx, c, head, 12f, p.tx2, R.font.ibmplexsansarabic_bold, w, GlanceModifier.padding(bottom = 4.dp))
                    } else {
                        var head = snap.dayHead(c, d)
                        if (i == 0 && h >= 330f && s.starsSeason) Stars.at(d).let { k -> head += " · " + SEASONS[k.season].name(s) + " " + s.num(k.seasonDay) + "/" + s.num(k.seasonLen) }
                        Text(
                            head, style = txt(c, 12f, p.tx2, 2), maxLines = 1,
                            modifier = GlanceModifier.padding(top = if (i == 0) 0.dp else 8.dp, bottom = 4.dp),
                        )
                    }
                    if (items.isEmpty()) Text(s.t("Nothing left today", "لا شيء متبقٍ اليوم"), style = txt(c, 12.5f, p.tx2), maxLines = 1)
                    items.forEachIndexed { j, it ->
                        if (j > 0) Spacer(GlanceModifier.height(8.dp))
                        ItemRow(ctx, c, p, it)
                    }
                }
            }
            if (showOcc) {
                Spacer(GlanceModifier.height(10.dp))
                OccasionBox(ctx, snap, c, p)
            }
        }
    }
}

/** General events (holidays, school terms) that overlap the month: name, kind and first and last day. */
private class Range(val name: String, val kind: BandKind, val from: LocalDate, val to: LocalDate)

private fun WSnap.rangesIn(first: LocalDate, len: Int): List<Range> {
    val out = ArrayList<Range>()
    for (i in 0 until len) {
        val d = first.plusDays(i.toLong())
        val h = HijriEngine.toHijri(d)
        for (sp in s.specialsOn(d, h)) {
            val name = sp.label(s)
            if (out.any { it.name == name && !d.isAfter(it.to) }) continue
            val (k, n) = runOf(s, d, sp)
            val from = d.minusDays(k - 1L)
            out += Range(name, if (sp.kind == SpecialKind.HOLIDAY) BandKind.HOLIDAY else BandKind.SCHOOL, from, from.plusDays(n - 1L))
        }
    }
    return out
}

private fun WSnap.rangeText(r: Range): String {
    val hijri = !s.hijriPrimary
    fun day(d: LocalDate) = if (hijri) HijriEngine.toHijri(d).day else d.dayOfMonth
    fun month(d: LocalDate) = if (hijri) s.hijriMonthName(HijriEngine.toHijri(d).month) else s.gregMonthName(d.monthValue)
    return if (month(r.from) == month(r.to)) "${s.num(day(r.from))}–${s.num(day(r.to))} ${month(r.to)}"
    else "${s.num(day(r.from))} ${month(r.from)} – ${s.num(day(r.to))} ${month(r.to)}"
}

/**
 * The month (design: WidgetsAll 4×3, 4×4, 6×4 and MonthWidget for the full height). It reads the real size:
 * 4×3 a compact grid, 4×4 adds the season chips, wide sizes add today's events beside the grid, and the
 * full height shows the app's month: bands, event pills, general-event cards and today's list.
 */
internal class MonthWidget : BaseWidget() {
    /** From this inner height (dp) the month shows the app's full layout. Launchers report less than they draw, so it is kept low. */
    private val FULL_H = 360f

    override fun pad(w: Float, h: Float) = if (h >= 300f || w >= 400f) 14 else 12

    @Composable
    override fun Body(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        when {
            h >= FULL_H -> Full(ctx, snap, c, p, w, h)
            w >= 400f -> Row(GlanceModifier.fillMaxSize()) {
                val side = minOf(200f, w * 0.36f)
                Column(GlanceModifier.width((w - side - 29f).dp).fillMaxHeight()) { Compact(ctx, snap, c, p, w - side - 29f, h, big = true, chips = false) }
                Spacer(GlanceModifier.width(14.dp))
                Box(GlanceModifier.width(1.dp).fillMaxHeight().background(ColorProvider(p.line))) {}
                Spacer(GlanceModifier.width(14.dp))
                Column(GlanceModifier.defaultWeight().fillMaxHeight()) { TodaySide(ctx, snap, c, p, side, h) }
            }
            else -> Compact(ctx, snap, c, p, w, h, big = h >= 300f, chips = h >= 300f && (snap.s.starsSeason || snap.s.starsNawh))
        }
    }

    @Composable
    private fun Header(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, big: Boolean) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BmpText(ctx, c, snap.monthTitle(c, snap.today), if (big) 22f else 19f, p.accent, R.font.amiri_bold, w - 44f)
            Spacer(GlanceModifier.defaultWeight())
            ActionButton(ctx, c, p, 1, 32)
        }
    }

    @Composable
    private fun Compact(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float, big: Boolean, chips: Boolean) {
        val s = snap.s
        val today = snap.today
        val m = s.monthOf(today)
        val cells = s.cells(m)
        val off = s.offset(m.first)
        val weeks = (off + cells.size + 6) / 7
        val byDay = if (c.events) expand(snap.all, m.first, m.first.plusDays(m.len - 1L)) else emptyMap()
        val head = 38f
        val wk = 16f
        val chipH = if (chips) 38f else 0f
        val rh = ((h - head - wk - chipH) / weeks - 1f).coerceIn(18f, 48f)
        val num = (rh * 0.5f).coerceIn(11f, 15f)
        Column(GlanceModifier.fillMaxSize()) {
            Header(ctx, snap, c, p, w, big)
            Spacer(GlanceModifier.height(4.dp))
            Row(GlanceModifier.fillMaxWidth().height(wk.dp), verticalAlignment = Alignment.CenterVertically) {
                s.weekdayOrder().forEach { d ->
                    Box(GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                        Text(s.dowLetter(d), style = txt(c, 10.5f, if (s.isWeekend(d)) p.red else p.tx2, align = TextAlign.Center), maxLines = 1)
                    }
                }
            }
            Column(GlanceModifier.fillMaxWidth()) { for (r in 0 until weeks) {
                Row(GlanceModifier.fillMaxWidth().height((rh + 1f).dp).padding(bottom = 1.dp)) {
                    for (col in 0..6) {
                        val cl = cells.getOrNull(r * 7 + col - off)
                        val isToday = cl?.date == today
                        Box(
                            GlanceModifier.defaultWeight().fillMaxHeight()
                                .background(ColorProvider(if (isToday) p.accent else Color.Transparent)).cornerRadius((rh / 2f).dp)
                                .let { if (cl != null) it.clickable(openDayAction(ctx, cl.date)) else it },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (cl != null) {
                                val holiday = c.holidays && s.specialsOn(cl.date, cl.hijri).any { it.kind == SpecialKind.HOLIDAY }
                                val evs = byDay[cl.date].orEmpty()
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        s.num(cl.primary),
                                        style = txt(
                                            c, num,
                                            when {
                                                isToday -> p.onAccent
                                                holiday -> p.tn.gold
                                                s.isWeekend(cl.date.dayOfWeek) -> p.red
                                                else -> p.tx
                                            },
                                            if (isToday) 2 else 1, TextAlign.Center,
                                        ),
                                        maxLines = 1,
                                    )
                                    Box(
                                        GlanceModifier.size(5.dp).cornerRadius(3.dp).background(
                                            ColorProvider(if (evs.isEmpty() || isToday) Color.Transparent else eventColor(evs.first().color)),
                                        ),
                                    ) {}
                                    // Holidays, school terms and Ramadan as a short line under the day.
                                    val band = if (c.holidays) s.topBand(cl.date, cl.hijri) else null
                                    Spacer(GlanceModifier.height(1.dp))
                                    Box(
                                        GlanceModifier.width(16.dp).height(3.dp).cornerRadius(2.dp).background(
                                            ColorProvider(if (band == null || isToday) Color.Transparent else bandAccent(band.kind, p.tn)),
                                        ),
                                    ) {}
                                }
                            }
                        }
                    }
                }
            } }
            if (chips) {
                Spacer(GlanceModifier.height(10.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SeasonChip(snap, c, p)
                    if (s.starsSeason && s.starsNawh) Spacer(GlanceModifier.width(6.dp))
                    NawhChip(snap, c, p, full = false)
                }
            }
        }
    }

    /** Beside the grid on wide sizes: today's date, its events, and the season at the bottom. */
    @Composable
    private fun androidx.glance.layout.ColumnScope.TodaySide(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        val s = snap.s
        val today = snap.today
        val items = snap.itemsOf(today, c)
        val fit = ((h - 70f) / 38f).toInt().coerceIn(0, 4)
        // Drawn smaller when the side is narrow, never cut («الأحد · ٢٦ جمادى الآخرة (٦)»).
        BmpText(ctx, c, s.dowName(today.dayOfWeek) + " · " + snap.dateLine(c, today, s.hijriPrimary, year = false), 13f, p.accent, R.font.ibmplexsansarabic_bold, w)
        Spacer(GlanceModifier.height(8.dp))
        Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
            if (items.isEmpty()) Text(s.t("Nothing left today", "لا شيء متبقٍ اليوم"), style = txt(c, 12.5f, p.tx2), maxLines = 1)
            items.take(fit).forEachIndexed { j, it ->
                if (j > 0) Spacer(GlanceModifier.height(8.dp))
                ItemRow(ctx, c, p, it)
            }
        }
        SeasonChip(snap, c, p)
    }

    /** Full height (design: MonthWidget): the app's month on the home screen. */
    @Composable
    private fun Full(ctx: Context, snap: WSnap, c: WCfg, p: WPal, w: Float, h: Float) {
        val s = snap.s
        val today = snap.today
        val m = s.monthOf(today)
        val cells = s.cells(m)
        val off = s.offset(m.first)
        val weeks = (off + cells.size + 6) / 7
        val byDay = if (c.events) expand(snap.all, m.first, m.first.plusDays(m.len - 1L)) else emptyMap()
        val sub = if (c.greg) s.monthSubtitle(m) else null
        val ranges = if (c.holidays) snap.rangesIn(m.first, m.len).take(2) else emptyList()
        val showSec = c.greg && s.mode != CalMode.HIJRI_ONLY
        val cw = w / 7f
        // On wide widgets (unfolded foldables, tablets) the grid's text grows with the cells: the design's sizes
        // are for a phone cell of about 56 dp, and on a 90 dp cell they looked tiny. Height can hold it back below.
        val gw = (cw / 56f).coerceIn(1f, 1.5f)
        // Header about 62 (title and subtitle, never clipped), chips 42 and weekdays 18 always show. The grid comes next (design cells: 64), then the
        // general-event cards (56) and today's list (41 + 39 a row) if there is room; otherwise the grid grows.
        val stars = s.starsSeason || s.starsNawh
        val avail = h - (62f + (if (stars) 42f else 8f) + 18f * gw)
        var ch = 64f * gw
        var showRanges = false
        var listRows = 0
        var rest = avail - (ch + 2f) * weeks
        if (rest < 0f) ch = (avail / weeks - 2f).coerceAtLeast(40f)
        else {
            if (ranges.isNotEmpty() && rest >= 56f + 80f) { showRanges = true; rest -= 56f }
            listRows = ((rest - 41f) / 39f).toInt().coerceIn(0, 4)
            if (listRows == 0) ch = (ch + rest / weeks).coerceAtMost(76f * gw)
        }
        val g = minOf(gw, maxOf(1f, ch / 64f))
        val tight = ch < 62f * g
        val bandH = (if (tight) 13f else 15f) * g
        val pillA = if (p.tn.dark) 0.25f else 0.15f

        Column(GlanceModifier.fillMaxSize()) {
            // Header: title and subtitle, and the round +.
            Row(GlanceModifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    BmpText(ctx, c, snap.monthTitle(c, today), 28f, p.accent, R.font.amiri_bold, w - 12f - 56f)
                    if (sub != null) Text(sub, style = txt(c, 12.5f, p.tx2), maxLines = 1)
                }
                Spacer(GlanceModifier.width(8.dp))
                ActionButton(ctx, c, p, 1, 48)
            }
            if (stars) Row(GlanceModifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                SeasonChip(snap, c, p)
                if (s.starsSeason && s.starsNawh) Spacer(GlanceModifier.width(6.dp))
                NawhChip(snap, c, p, full = true)
            }
            Row(GlanceModifier.fillMaxWidth().height((18f * gw).dp), verticalAlignment = Alignment.CenterVertically) {
                val names = weekNames(s, cw, 11f * g * scale(c), bold = true)
                s.weekdayOrder().forEachIndexed { i, d ->
                    Box(GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                        Text(names[i], style = txt(c, 11f * g, if (s.isWeekend(d)) p.red else p.tx2, 1, TextAlign.Center), maxLines = 1)
                    }
                }
            }
            Column(GlanceModifier.fillMaxWidth()) { for (r in 0 until weeks) {
                val row = (0..6).map { col -> cells.getOrNull(r * 7 + col - off) }
                // The user's events come before general events: a day with events shows its pill and breaks the band.
                val bands = row.map { cl -> if (cl != null && c.holidays && byDay[cl.date].isNullOrEmpty()) s.topBand(cl.date, cl.hijri) else null }
                Box(GlanceModifier.fillMaxWidth().height((ch + 2f).dp).padding(bottom = 2.dp), contentAlignment = Alignment.BottomStart) {
                    Row(GlanceModifier.fillMaxSize()) {
                        row.forEachIndexed { col, cl ->
                            Box(
                                GlanceModifier.defaultWeight().fillMaxHeight()
                                    .let { if (cl != null) it.clickable(openDayAction(ctx, cl.date)) else it },
                            ) {
                                if (cl != null) FullCell(ctx, snap, c, p, cl, byDay[cl.date].orEmpty(), bands[col] != null, showSec, pillA, tight, g)
                            }
                        }
                    }
                    // Bands of general events across the row, labelled at the start of each run.
                    if (bands.any { it != null }) Row(GlanceModifier.fillMaxWidth().padding(bottom = if (tight) 2.dp else 3.dp)) {
                        var col = 0
                        while (col < 7) {
                            val b = bands[col]
                            var k = 1
                            while (b != null && col + k < 7 && bands[col + k]?.label == b.label && bands[col + k]?.kind == b.kind) k++
                            if (b == null) Spacer(GlanceModifier.width(cw.dp))
                            else Box(GlanceModifier.width((cw * k).dp).padding(horizontal = 3.dp)) {
                                val (fill, fg) = bandColors(b.kind, p.tn)
                                Box(
                                    GlanceModifier.fillMaxWidth().height(bandH.dp).background(ColorProvider(fill)).cornerRadius(8.dp).padding(horizontal = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    // Same short label as the app's month («إجازة الخريف (مدارس)» → «إجازة الخريف» → «الخريف»),
                                    // on one day too: a band is now broken by the user's events and can be left one day long.
                                    Text(shortLabel(b.label, k), style = txt(c, (if (tight) 8.5f else 9f) * g, fg, 1, TextAlign.Center), maxLines = 1)
                                }
                            }
                            col += k
                        }
                    }
                }
            } }
            if (showRanges) Row(GlanceModifier.fillMaxWidth().padding(top = 6.dp)) {
                ranges.forEachIndexed { i, r ->
                    if (i > 0) Spacer(GlanceModifier.width(8.dp))
                    val (fill, fg) = bandColors(r.kind, p.tn)
                    Row(
                        GlanceModifier.defaultWeight().height(50.dp).background(ColorProvider(fill)).cornerRadius(16.dp).padding(horizontal = 10.dp)
                            .clickable(openDayAction(ctx, r.from)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(GlanceModifier.size(8.dp).background(ColorProvider(bandAccent(r.kind, p.tn))).cornerRadius(4.dp)) {}
                        Spacer(GlanceModifier.width(8.dp))
                        Column {
                            Text(r.name, style = txt(c, 12.5f, fg, 2), maxLines = 1)
                            Text(snap.rangeText(r), style = txt(c, 11f, fg), maxLines = 1)
                        }
                    }
                }
            }
            if (listRows > 0) Box(GlanceModifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp)) {
                Box(GlanceModifier.fillMaxWidth().height(1.dp).background(ColorProvider(p.line))) {}
            }
            // Today's events, or the next day that has some.
            var day = today
            var items = snap.itemsOf(today, c)
            if (items.isEmpty()) for (i in 1..14) {
                val d = today.plusDays(i.toLong())
                val it = snap.itemsOf(d, c)
                if (it.isNotEmpty()) { day = d; items = it; break }
            }
            if (listRows > 0) Column(GlanceModifier.fillMaxWidth().defaultWeight().padding(horizontal = 6.dp)) {
                Text(snap.dayHead(c, day), style = txt(c, 12f, p.tx2, 2), maxLines = 1)
                Spacer(GlanceModifier.height(6.dp))
                if (items.isEmpty()) Text(s.t("No events", "لا توجد أحداث"), style = txt(c, 12.5f, p.tx2), maxLines = 1)
                items.take(listRows).forEachIndexed { j, it ->
                    if (j > 0) Spacer(GlanceModifier.height(9.dp))
                    ItemRow(ctx, c, p, it)
                }
            }
        }
    }

    /** One day of the full-height grid (design: month_grid): number, second calendar and dots, a title pill. */
    @Composable
    private fun FullCell(ctx: Context, snap: WSnap, c: WCfg, p: WPal, cl: Cell, evs: List<EventEntity>, hasBand: Boolean, showSec: Boolean, pillA: Float, tight: Boolean, g: Float) {
        val s = snap.s
        val isToday = cl.date == snap.today
        val band = if (c.holidays) s.topBand(cl.date, cl.hijri) else null
        val numColor = when {
            isToday -> p.onAccent
            band?.kind == BandKind.HOLIDAY -> bandColors(BandKind.HOLIDAY, p.tn).second
            s.isWeekend(cl.date.dayOfWeek) -> p.red
            else -> p.tx
        }
        val box = ((if (tight) 26 else 30) * g).toInt()
        Column(GlanceModifier.fillMaxSize().padding(top = if (tight) 3.dp else 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                GlanceModifier.size(box.dp).background(ColorProvider(if (isToday) p.accent else Color.Transparent)).cornerRadius((box / 2).dp),
                contentAlignment = Alignment.Center,
            ) { Text(s.num(cl.primary), style = txt(c, (if (isToday) 16f else 16.5f) * g, numColor, if (isToday) 2 else 1, TextAlign.Center), maxLines = 1) }
            val pill = !hasBand && evs.isNotEmpty()
            Row(GlanceModifier.height(((if (tight) 11f else 12f) * g).dp), verticalAlignment = Alignment.CenterVertically) {
                if (showSec && cl.secondary != null) Text(s.num(cl.secondary), style = txt(c, (if (tight) 9.5f else 10f) * g, p.tx2), maxLines = 1)
                if (!pill) evs.take(3).forEach { e ->
                    Spacer(GlanceModifier.width((3f * g).dp))
                    Box(GlanceModifier.size((5f * g).dp).background(ColorProvider(eventColor(e.color))).cornerRadius(3.dp)) {}
                }
            }
            Spacer(GlanceModifier.defaultWeight())
            if (pill) {
                val e = evs.first()
                Box(GlanceModifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, bottom = if (tight) 2.dp else 3.dp)) {
                    Box(
                        GlanceModifier.fillMaxWidth().height(((if (tight) 13f else 15f) * g).dp).background(ColorProvider(eventColor(e.color).copy(alpha = pillA))).cornerRadius(8.dp).padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            e.title.ifBlank { "•" } + if (evs.size > 1) " +" + s.num(evs.size - 1) else "",
                            style = txt(c, (if (tight) 8.5f else 9.5f) * g, p.tx, 1), maxLines = 1,
                        )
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
        runCatching { WidgetTick.scheduleNext(ctx) }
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
            try { WidgetUpdater.all(context) } finally { pending.finish() }
        }
    }

    companion object {
        fun schedule(ctx: Context) {
            CoroutineScope(Dispatchers.Default).launch { runCatching { scheduleNext(ctx) } }
        }

        /**
         * The next refresh: when one of today's events starts or ends (so past events leave the lists), at most
         * 30 minutes ahead while events remain today (so «بعد ٣٠ دقيقة» stays true), and after midnight otherwise.
         */
        suspend fun scheduleNext(ctx: Context) {
            val zone = ZoneId.systemDefault()
            val now = LocalDateTime.now()
            val today = now.toLocalDate()
            val nowMin = now.hour * 60 + now.minute
            var next = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() + 5_000
            val marks = runCatching { loadSnap(ctx).byDay[today].orEmpty() }.getOrDefault(emptyList())
                .filter { !it.allDay }.flatMap { listOf(it.startMin, it.endMin) }.filter { it in (nowMin + 1)..1439 }
            marks.minOrNull()?.let { m ->
                next = minOf(next, today.atTime(m / 60, m % 60).atZone(zone).toInstant().toEpochMilli() + 5_000)
                next = minOf(next, System.currentTimeMillis() + 30 * 60_000L)
            }
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(
                ctx, 4711, Intent(ctx, WidgetTick::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.set(AlarmManager.RTC, next, pi)
        }
    }
}
