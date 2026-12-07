package com.hijricalendar

import android.icu.util.Calendar as ICal
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

// ---------------------------------------------------------------- models

data class HijriDate(val year: Int, val month: Int, val day: Int)

enum class HijriMethod { UMM_AL_QURA, CIVIL, ASTRONOMICAL }
enum class CalMode { HIJRI_PRIMARY, HIJRI_ONLY, GREGORIAN_PRIMARY }
enum class AppView { YEAR, MONTH, AGENDA, STARS, NAWH, DAY, SETTINGS }

data class Settings(
    val mode: CalMode = CalMode.HIJRI_PRIMARY,
    val method: HijriMethod = HijriMethod.UMM_AL_QURA,
    val adjust: Int = 0,
    /** java.time DayOfWeek value of the first column: 6 = Saturday, 7 = Sunday, 1 = Monday */
    val weekStart: Int = 6,
    /** 0 = Friday-Saturday, 1 = Saturday-Sunday, 2 = Friday only, 3 = Thursday-Friday */
    val weekend: Int = 0,
    val arabic: Boolean = true,
    /** 0 = system, 1 = light, 2 = dark */
    val theme: Int = 0,
    val amoled: Boolean = false,
    val accent: Int = 0,
    /** 0 = default, 1 = sans, 2 = serif, 3 = mono, 4 = cursive */
    val fontFamily: Int = 0,
    val fontScale: Float = 1f,
    /** 0 = auto by language, 1 = western, 2 = arabic-indic */
    val digits: Int = 0,
    val showSecondary: Boolean = true,
    val occasions: Boolean = true,
    val mawlid: Boolean = false,
    val whiteDays: Boolean = false,
    /** index into COUNTRIES; 0 = no official holidays */
    val country: Int = 1,
    /** Saudi school calendar (only used when country = Saudi Arabia) */
    val schoolCalendar: Boolean = false,
    /** 0 = year overview, 1 = month, 2 = agenda */
    val landing: Int = 1,
    /** small second-calendar month/year line under the title */
    val titleSub: Boolean = true,
    /** false = 12-hour with AM/PM (ص/م) */
    val hour24: Boolean = false,
    /** Reminders added to every new event (minutes before, comma-separated). */
    val defaultReminders: String = "10",
    /** 0 = dots, 1 = heat map, 2 = none */
    val markers: Int = 0,
    /** Star calendar: the season line under each agenda day */
    val starsSeason: Boolean = true,
    /** Star calendar: also the star (nawh) of the day */
    val starsNawh: Boolean = false,
    /** Star calendar: a card on the first day of each season */
    val starsCard: Boolean = true,
    /** Layers: official holidays of [country] (the school calendar has its own switch) */
    val holidays: Boolean = true,
    /** Star sky: use the phone's last known place instead of the country's capital */
    val skyMine: Boolean = false,
    val skyLat: Double = 0.0,
    val skyLon: Double = 0.0,
    /** Show the month's number beside its name in titles: «جمادى الآخرة (٦) ١٤٤٨» */
    val monthNumber: Boolean = true,
)

// ---------------------------------------------------------------- Hijri engine (ICU)

object HijriEngine {
    @Volatile var method: HijriMethod = HijriMethod.UMM_AL_QURA
    @Volatile var adjust: Int = 0

    private var cal: IslamicCalendar? = null
    private var calMethod: HijriMethod? = null

    private fun c(): IslamicCalendar {
        val existing = cal
        if (existing != null && calMethod == method) return existing
        val k = IslamicCalendar(ULocale("en_US"))
        k.timeZone = TimeZone.getTimeZone("UTC")
        k.setCalculationType(
            when (method) {
                HijriMethod.UMM_AL_QURA -> IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                HijriMethod.CIVIL -> IslamicCalendar.CalculationType.ISLAMIC_CIVIL
                HijriMethod.ASTRONOMICAL -> IslamicCalendar.CalculationType.ISLAMIC
            }
        )
        cal = k
        calMethod = method
        return k
    }

    @Synchronized
    fun toHijri(d: LocalDate): HijriDate {
        val k = c()
        k.timeInMillis = d.plusDays(adjust.toLong()).toEpochDay() * 86_400_000L + 43_200_000L
        return HijriDate(k.get(ICal.YEAR), k.get(ICal.MONTH) + 1, k.get(ICal.DAY_OF_MONTH))
    }

    @Synchronized
    fun toGregorian(y: Int, m: Int, d: Int): LocalDate {
        val k = c()
        k.clear()
        k.set(ICal.YEAR, y)
        k.set(ICal.MONTH, m - 1)
        k.set(ICal.DAY_OF_MONTH, d)
        val ms = k.timeInMillis
        return LocalDate.ofEpochDay(Math.floorDiv(ms, 86_400_000L)).minusDays(adjust.toLong())
    }

    @Synchronized
    fun monthLength(y: Int, m: Int): Int {
        val k = c()
        k.clear()
        k.set(ICal.YEAR, y)
        k.set(ICal.MONTH, m - 1)
        k.set(ICal.DAY_OF_MONTH, 1)
        return k.getActualMaximum(ICal.DAY_OF_MONTH)
    }
}

// ---------------------------------------------------------------- occasions

enum class Occasion(val ar: String, val en: String, val major: Boolean) {
    NEW_YEAR("رأس السنة الهجرية", "Islamic New Year", false),
    ASHURA("عاشوراء", "Day of Ashura", false),
    MAWLID("المولد النبوي", "Mawlid", false),
    RAMADAN("أول رمضان", "First of Ramadan", false),
    QADR("ليلة القدر", "Laylat al-Qadr", false),
    EID_FITR("عيد الفطر", "Eid al-Fitr", true),
    ARAFAH("يوم عرفة", "Day of Arafah", false),
    EID_ADHA("عيد الأضحى", "Eid al-Adha", true);
}

fun Settings.occasionOf(h: HijriDate): Occasion? {
    if (!occasions) return null
    return when {
        h.month == 1 && h.day == 1 -> Occasion.NEW_YEAR
        h.month == 1 && h.day == 10 -> Occasion.ASHURA
        h.month == 3 && h.day == 12 && mawlid -> Occasion.MAWLID
        h.month == 9 && h.day == 1 -> Occasion.RAMADAN
        h.month == 9 && h.day == 27 -> Occasion.QADR
        h.month == 10 && h.day == 1 -> Occasion.EID_FITR
        h.month == 12 && h.day == 9 -> Occasion.ARAFAH
        h.month == 12 && h.day == 10 -> Occasion.EID_ADHA
        else -> null
    }
}

fun Occasion.label(s: Settings) = if (s.arabic) ar else en

// ---------------------------------------------------------------- text helpers

private val H_AR = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
)
private val H_EN = listOf(
    "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
    "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"
)

/**
 * Short names for the four long ones («ربيع ١», «ربيع ٢», «جمادى ١», «جمادى ٢»; «Rabi' I» … «Jumada II»), for a
 * title that has no room even at its smallest size. The others are returned whole. The space before the
 * number does not break, so the number never goes to a line of its own.
 */
fun Settings.hijriMonthShort(m: Int): String = when (m) {
    3, 4 -> if (arabic) "ربيع " + num(m - 2) else if (m == 3) "Rabi' I" else "Rabi' II"
    5, 6 -> if (arabic) "جمادى " + num(m - 4) else if (m == 5) "Jumada I" else "Jumada II"
    else -> hijriMonthName(m)
}

fun Settings.t(en: String, ar: String) = if (arabic) ar else en

val Settings.loc: Locale get() = if (arabic) Locale("ar") else Locale.ENGLISH

fun Settings.num(n: Int): String {
    val s = n.toString()
    val useArabic = digits == 2 || (digits == 0 && arabic)
    if (!useArabic) return s
    return s.map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
}

fun Settings.pad2(n: Int) = num(n / 10) + num(n % 10)

/**
 * A count with its noun in Arabic grammar: one and two are words («دقيقة», «دقيقتين»), 3–10 take the plural
 * («٥ دقائق»), 11–99 the singular in the accusative («١٥ يومًا»), and 100, 101, 102, 200… the plain singular («١٠٠ يوم»).
 */
fun Settings.arCount(n: Int, one: String, two: String, few: String, many: String, other: String = many): String {
    val r = n % 100
    return when {
        n == 1 -> one
        n == 2 -> two
        r in 3..10 -> "${num(n)} $few"
        r in 11..99 -> "${num(n)} $many"
        else -> "${num(n)} $other"
    }
}

/** English count: «1 event», «5 events». */
fun Settings.enCount(n: Int, one: String, other: String) = "${num(n)} ${if (n == 1) one else other}"

/** «5 events» / «٥ أحداث», «حدث واحد», «حدثين», «١٥ حدثًا». */
fun Settings.eventCount(n: Int) =
    t(enCount(n, "event", "events"), arCount(n, "حدث واحد", "حدثين", "أحداث", "حدثًا", "حدث"))

fun Settings.hijriMonthName(m: Int) = (if (arabic) H_AR else H_EN)[(m - 1).coerceIn(0, 11)]
fun Settings.gregMonthName(m: Int) = Month.of(m).getDisplayName(JTextStyle.FULL, loc)
fun Settings.dowName(d: DayOfWeek, narrow: Boolean = false) =
    d.getDisplayName(if (narrow) JTextStyle.NARROW else JTextStyle.FULL, loc)

/** Weekday name without the article («أحد», «اثنين») or the English three letters, for narrow headers. */
fun Settings.dowShort(d: DayOfWeek): String =
    if (arabic) listOf("اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت", "أحد")[d.value - 1]
    else d.getDisplayName(JTextStyle.SHORT, loc)

/** One letter per weekday that tells them apart («ح ن ث ر خ ج س»; the first letters would repeat «أ»). */
fun Settings.dowLetter(d: DayOfWeek): String =
    if (arabic) listOf("ن", "ث", "ر", "خ", "ج", "س", "ح")[d.value - 1]
    else d.getDisplayName(JTextStyle.NARROW, loc)

fun Settings.hijriText(h: HijriDate) = "${num(h.day)} ${hijriMonthName(h.month)} ${num(h.year)}"
fun Settings.gregText(d: LocalDate) = "${num(d.dayOfMonth)} ${gregMonthName(d.monthValue)} ${num(d.year)}"

val Settings.hijriPrimary get() = mode != CalMode.GREGORIAN_PRIMARY

fun Settings.primaryText(d: LocalDate) =
    if (hijriPrimary) hijriText(HijriEngine.toHijri(d)) else gregText(d)

fun Settings.secondaryText(d: LocalDate): String? = when (mode) {
    CalMode.HIJRI_PRIMARY -> if (showSecondary) gregText(d) else null
    CalMode.HIJRI_ONLY -> null
    CalMode.GREGORIAN_PRIMARY -> hijriText(HijriEngine.toHijri(d))
}

fun Settings.fullDate(d: LocalDate) = dowName(d.dayOfWeek) + "، " + primaryText(d)

fun Settings.timeText(min: Int): String {
    val h = min / 60
    val m = min % 60
    if (hour24) return "${pad2(h)}:${pad2(m)}"
    val h12 = if (h % 12 == 0) 12 else h % 12
    val suffix = if (h < 12) t("AM", "ص") else t("PM", "م")
    return "${num(h12)}:${pad2(m)} $suffix"
}

fun Settings.isWeekend(d: DayOfWeek) = when (weekend) {
    0 -> d == DayOfWeek.FRIDAY || d == DayOfWeek.SATURDAY
    1 -> d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY
    2 -> d == DayOfWeek.FRIDAY
    else -> d == DayOfWeek.THURSDAY || d == DayOfWeek.FRIDAY
}

// ---------------------------------------------------------------- month / year models

data class MonthModel(
    val name: String,
    val title: String,
    val first: LocalDate,
    val len: Int,
    val number: Int,
    /** Hijri year when the primary calendar is Hijri, otherwise 0 */
    val hy: Int,
)

data class Cell(val date: LocalDate, val primary: Int, val secondary: Int?, val hijri: HijriDate)

/** The month's name, with its number in brackets when that setting is on: «جمادى الآخرة (٦)». */
fun Settings.hijriMonthLabel(m: Int): String = hijriMonthName(m) + if (monthNumber) " (${num(m)})" else ""
fun Settings.gregMonthLabel(m: Int): String = gregMonthName(m) + if (monthNumber) " (${num(m)})" else ""

fun Settings.hijriMonth(y: Int, m: Int): MonthModel {
    val name = hijriMonthName(m)
    return MonthModel(name, "${hijriMonthLabel(m)} ${num(y)}", HijriEngine.toGregorian(y, m, 1), HijriEngine.monthLength(y, m), m, y)
}

fun Settings.gregMonth(y: Int, m: Int): MonthModel {
    val f = LocalDate.of(y, m, 1)
    val name = gregMonthName(m)
    return MonthModel(name, "${gregMonthLabel(m)} ${num(y)}", f, f.lengthOfMonth(), m, 0)
}

fun Settings.monthOf(anchor: LocalDate): MonthModel =
    if (hijriPrimary) HijriEngine.toHijri(anchor).let { hijriMonth(it.year, it.month) }
    else gregMonth(anchor.year, anchor.monthValue)

fun Settings.monthsOfYear(anchor: LocalDate): List<MonthModel> =
    if (hijriPrimary) {
        val y = HijriEngine.toHijri(anchor).year
        (1..12).map { hijriMonth(y, it) }
    } else {
        (1..12).map { gregMonth(anchor.year, it) }
    }

/** First day of the year (in the primary calendar) that contains [anchor]. */
fun Settings.yearStart(anchor: LocalDate): LocalDate =
    if (hijriPrimary) HijriEngine.toGregorian(HijriEngine.toHijri(anchor).year, 1, 1)
    else LocalDate.of(anchor.year, 1, 1)

fun Settings.yearTitle(anchor: LocalDate): String =
    if (hijriPrimary) num(HijriEngine.toHijri(anchor).year) + " " + t("AH", "هـ")
    else num(anchor.year)

fun Settings.yearSubtitle(anchor: LocalDate): String? {
    if (mode != CalMode.HIJRI_PRIMARY || !titleSub) return null
    val ms = monthsOfYear(anchor)
    val a = ms.first().first
    val b = ms.last().first.plusDays(ms.last().len - 1L)
    return if (a.year == b.year) num(a.year) else "${num(a.year)} – ${num(b.year)}"
}

fun Settings.cells(m: MonthModel): List<Cell> = (0 until m.len).map { i ->
    val d = m.first.plusDays(i.toLong())
    val h = if (hijriPrimary) HijriDate(m.hy, m.number, i + 1) else HijriEngine.toHijri(d)
    val secondary = when {
        !showSecondary || mode == CalMode.HIJRI_ONLY -> null
        hijriPrimary -> d.dayOfMonth
        else -> h.day
    }
    Cell(d, i + 1, secondary, h)
}

fun Settings.offset(first: LocalDate) = (first.dayOfWeek.value - weekStart + 7) % 7

fun Settings.weekdayOrder(): List<DayOfWeek> = (0..6).map { DayOfWeek.of((weekStart - 1 + it) % 7 + 1) }

/** Moves the anchor one period (year or month) forward or back in the primary calendar. */
fun Settings.shift(anchor: LocalDate, view: AppView, dir: Int): LocalDate = shiftBy(anchor, view, dir)

/** Moves the anchor [n] periods (days, months or years) in the primary calendar. */
fun Settings.shiftBy(anchor: LocalDate, view: AppView, n: Int): LocalDate {
    if (n == 0) return anchor
    if (view == AppView.DAY) return anchor.plusDays(n.toLong())
    if (!hijriPrimary) {
        return if (view == AppView.YEAR) anchor.plusYears(n.toLong()) else anchor.plusMonths(n.toLong())
    }
    val h = HijriEngine.toHijri(anchor)
    val months = if (view == AppView.YEAR) h.year * 12 + (h.month - 1) + n * 12 else h.year * 12 + (h.month - 1) + n
    val y = Math.floorDiv(months, 12)
    val m = Math.floorMod(months, 12) + 1
    return HijriEngine.toGregorian(y, m, minOf(h.day, 29))
}

/** Small line under the month title: the other calendar's month(s) and year. */
fun Settings.monthSubtitle(m: MonthModel): String? {
    if (!titleSub || mode == CalMode.HIJRI_ONLY) return null
    val last = m.first.plusDays(m.len - 1L)
    return if (hijriPrimary) {
        val a = m.first
        when {
            a.year == last.year && a.month == last.month -> "${gregMonthLabel(a.monthValue)} ${num(a.year)}"
            a.year == last.year -> "${gregMonthLabel(a.monthValue)} – ${gregMonthLabel(last.monthValue)} ${num(a.year)}"
            else -> "${gregMonthLabel(a.monthValue)} ${num(a.year)} – ${gregMonthLabel(last.monthValue)} ${num(last.year)}"
        }
    } else {
        val a = HijriEngine.toHijri(m.first)
        val b = HijriEngine.toHijri(last)
        when {
            a.year == b.year && a.month == b.month -> "${hijriMonthLabel(a.month)} ${num(a.year)}"
            a.year == b.year -> "${hijriMonthLabel(a.month)} – ${hijriMonthLabel(b.month)} ${num(a.year)}"
            else -> "${hijriMonthLabel(a.month)} ${num(a.year)} – ${hijriMonthLabel(b.month)} ${num(b.year)}"
        }
    }
}

// ---------------------------------------------------------------- colors

val EVENT_COLORS = longArrayOf(
    0xFFC62828, 0xFFD6457F, 0xFF8E5BD0, 0xFF5E35B1, 0xFF3949AB, 0xFF3F7CE0,
    0xFF0E98A8, 0xFF00796B, 0xFF2E9E5B, 0xFF8A5A00, 0xFFDB7424, 0xFF6D4C41,
)

/** The six colours the editor offers (design tokens: blue, orange, green, purple, pink, teal), as indexes above. */
val EVENT_CHOICES = listOf(5, 10, 8, 2, 1, 6)

/** The name a screen reader says for an event colour (the dots themselves have no text). */
fun Settings.eventColorName(i: Int): String = when (i.coerceIn(0, EVENT_COLORS.lastIndex)) {
    0 -> t("Red", "أحمر")
    1 -> t("Pink", "وردي")
    2 -> t("Purple", "بنفسجي")
    3 -> t("Deep purple", "بنفسجي داكن")
    4 -> t("Indigo", "نيلي")
    5 -> t("Blue", "أزرق")
    6 -> t("Teal", "فيروزي")
    7 -> t("Dark teal", "فيروزي داكن")
    8 -> t("Green", "أخضر")
    9 -> t("Amber", "كهرماني")
    10 -> t("Orange", "برتقالي")
    else -> t("Brown", "بني")
}


/** Absolute month number in the primary calendar (used as the page index of the month pager). */
fun Settings.monthIndex(d: LocalDate): Int =
    if (hijriPrimary) HijriEngine.toHijri(d).let { it.year * 12 + it.month - 1 } else d.year * 12 + d.monthValue - 1

/** First day of the month with the given [monthIndex]. */
fun Settings.monthStartOf(index: Int): LocalDate {
    val y = Math.floorDiv(index, 12)
    val m = Math.floorMod(index, 12) + 1
    return if (hijriPrimary) HijriEngine.toGregorian(y, m, 1) else LocalDate.of(y, m, 1)
}
