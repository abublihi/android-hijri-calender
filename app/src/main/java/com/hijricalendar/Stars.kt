package com.hijricalendar

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The traditional star calendar (الأنواء والمواسم), following the annual reference of the Umm al-Qura
 * calendar (ummulqura.org.sa, years 1448 and 1449). A year is 28 stars ("nawh"), 13 days each, and the
 * stars are grouped into 12 seasons. Start dates are fixed Gregorian days; the only leap-year change seen
 * in the reference is that Saad al-Suud begins on 7 March instead of 8 March.
 */
class Nawh(
    val ar: String,
    val en: String,
    val season: Int,
    val month: Int,
    val day: Int,
    /** Sun position at the start, as the reference lists it (day, sign index into [SIGNS]). */
    val signDay: Int,
    val sign: Int,
)

class SeasonDef(val ar: String, val en: String, val icon: String, val filled: Boolean = false)

val SIGNS = listOf(
    "الحمل" to "Aries", "الثور" to "Taurus", "الجوزاء" to "Gemini", "السرطان" to "Cancer",
    "الأسد" to "Leo", "السنبلة" to "Virgo", "الميزان" to "Libra", "العقرب" to "Scorpio",
    "القوس" to "Sagittarius", "الجدي" to "Capricorn", "الدلو" to "Aquarius", "الحوت" to "Pisces",
)

/** In the order of the cycle: it starts at the first star of the Thurayya season (12 May). */
val SEASONS = listOf(
    SeasonDef("الثريا", "Al-Thurayya", "M12 5.5v.1M7 9.5v.1M17 9.5v.1M9 14.5v.1M15 14.5v.1M12 11.5v.1M12 18.5v.1", filled = true),
    SeasonDef("التوبيع", "Al-Tuwaibi'", "M3 8h11a3 3 0 1 0-3-3M3 12h15a3 3 0 1 1-3 3M3 16h8"),
    SeasonDef("الجوزاء", "Al-Jawza'", "M12 2v2M5 5l1.5 1.5M19 5l-1.5 1.5M9 9a3 3 0 1 0 6 0a3 3 0 1 0-6 0M3 18c2-2 4 2 6 0s4 2 6 0 4 2 6 0"),
    SeasonDef("المرزم", "Al-Murzim", "M3 9c2-2 4 2 6 0s4 2 6 0 4 2 6 0M3 15c2-2 4 2 6 0s4 2 6 0 4 2 6 0"),
    SeasonDef("الكليبين", "Al-Kulaibain", "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"),
    SeasonDef("سهيل", "Suhail", "M12 2l3 7 7 .5-5.5 4.5 2 7-6.5-4-6.5 4 2-7L2 9.5 9 9z"),
    SeasonDef("الوسم", "Al-Wasm", "M12 3s6 6.5 6 11a6 6 0 0 1-12 0c0-4.5 6-11 6-11z"),
    SeasonDef("المربعانية", "Al-Murabba'aniya", "M12 2v20M4.2 7l15.6 10M4.2 17L19.8 7"),
    SeasonDef("الشبط", "Al-Shubt", "M10 14.5V5a2 2 0 0 1 4 0v9.5a4 4 0 1 1-4 0z"),
    SeasonDef("العقارب", "Al-Aqarib", "M7 18a4 4 0 0 1-.5-8A6 6 0 0 1 18 9.5 4.3 4.3 0 0 1 17.5 18z"),
    SeasonDef("الحميمين", "Al-Humaimain", "M4 18h16M7 18a5 5 0 0 1 10 0M12 7v3M5 11l2 2M19 11l-2 2"),
    SeasonDef("الذراعين", "Al-Dhira'ain", "M12 21v-9M12 12c0-4 3-6 7-6 0 4-3 6-7 6zM12 15c0-3-2-5-6-5 0 3 2 5 6 5z"),
)

/** The 28 stars, in cycle order starting at 12 May. */
val NAWHS = listOf(
    Nawh("الشرطان", "Al-Sharatan", 0, 5, 12, 22, 1),
    Nawh("البطين", "Al-Butain", 0, 5, 25, 4, 2),
    Nawh("الثريا", "Al-Thurayya", 0, 6, 7, 17, 2),
    Nawh("الدبران", "Al-Dabaran", 1, 6, 20, 30, 2),
    Nawh("الهقعة", "Al-Haq'a", 2, 7, 3, 12, 3),
    Nawh("الهنعة", "Al-Han'a", 2, 7, 16, 25, 3),
    Nawh("الذراع", "Al-Dhira'", 3, 7, 29, 7, 4),
    Nawh("النثرة", "Al-Nathra", 4, 8, 11, 20, 4),
    Nawh("الطرفة", "Al-Tarfa", 5, 8, 24, 2, 5),
    Nawh("الجبهة", "Al-Jabha", 5, 9, 6, 15, 5),
    Nawh("الزبرة", "Al-Zubra", 5, 9, 20, 29, 5),
    Nawh("الصرفة", "Al-Sarfa", 5, 10, 3, 11, 6),
    Nawh("العواء", "Al-Awwa", 6, 10, 16, 24, 6),
    Nawh("السماك", "Al-Simak", 6, 10, 29, 7, 7),
    Nawh("الغفر", "Al-Ghafr", 6, 11, 11, 20, 7),
    Nawh("الزبانا", "Al-Zubana", 6, 11, 24, 3, 8),
    Nawh("الإكليل", "Al-Iklil", 7, 12, 7, 16, 8),
    Nawh("القلب", "Al-Qalb", 7, 12, 20, 29, 8),
    Nawh("الشولة", "Al-Shawla", 7, 1, 2, 12, 9),
    Nawh("النعائم", "Al-Na'aim", 8, 1, 15, 25, 9),
    Nawh("البلدة", "Al-Balda", 8, 1, 28, 8, 10),
    Nawh("سعد الذابح", "Sa'd al-Dhabih", 9, 2, 10, 21, 10),
    Nawh("سعد بلع", "Sa'd Bula'", 9, 2, 23, 4, 11),
    Nawh("سعد السعود", "Sa'd al-Su'ud", 9, 3, 8, 17, 11),
    Nawh("سعد الأخبية", "Sa'd al-Akhbiya", 10, 3, 21, 1, 0),
    Nawh("المقدم", "Al-Muqaddam", 10, 4, 3, 14, 0),
    Nawh("المؤخر", "Al-Mu'akhkhar", 11, 4, 16, 27, 0),
    Nawh("الرشا", "Al-Rasha", 11, 4, 29, 9, 1),
)

private const val SAAD_AL_SUUD = 23
private const val CYCLE_START_MONTH = 5
private const val CYCLE_START_DAY = 12

/** Where a date sits in the star calendar. Day numbers start at 1. */
class StarDay(
    val nawh: Int,
    val nawhDay: Int,
    val nawhLen: Int,
    val nawhStart: LocalDate,
    val season: Int,
    val seasonDay: Int,
    val seasonLen: Int,
    val seasonStart: LocalDate,
) {
    val seasonEnd: LocalDate get() = seasonStart.plusDays(seasonLen - 1L)
    val nawhEnd: LocalDate get() = nawhStart.plusDays(nawhLen - 1L)
    val isSeasonStart: Boolean get() = seasonDay == 1
}

object Stars {
    /** The year in which the cycle that contains [d] began (on 12 May). */
    private fun base(d: LocalDate): Int =
        if (d.isBefore(LocalDate.of(d.year, CYCLE_START_MONTH, CYCLE_START_DAY))) d.year - 1 else d.year

    /** First day of star [i] in the cycle that began in year [base]. */
    fun start(i: Int, base: Int): LocalDate {
        val n = NAWHS[i]
        val year = if (n.month >= CYCLE_START_MONTH) base else base + 1
        val day = if (i == SAAD_AL_SUUD && LocalDate.of(year, 1, 1).isLeapYear) n.day - 1 else n.day
        return LocalDate.of(year, n.month, day)
    }

    /** Last day of star [i] (the day before the next star starts). */
    private fun end(i: Int, base: Int): LocalDate =
        (if (i + 1 < NAWHS.size) start(i + 1, base) else start(0, base + 1)).minusDays(1)

    fun at(d: LocalDate): StarDay {
        val b = base(d)
        var i = NAWHS.size - 1
        while (i > 0 && start(i, b).isAfter(d)) i--
        val s0 = start(i, b)
        val e0 = end(i, b)
        val season = NAWHS[i].season
        val first = NAWHS.indexOfFirst { it.season == season }
        val last = NAWHS.indexOfLast { it.season == season }
        val sStart = start(first, b)
        val sEnd = end(last, b)
        return StarDay(
            nawh = i,
            nawhDay = ChronoUnit.DAYS.between(s0, d).toInt() + 1,
            nawhLen = ChronoUnit.DAYS.between(s0, e0).toInt() + 1,
            nawhStart = s0,
            season = season,
            seasonDay = ChronoUnit.DAYS.between(sStart, d).toInt() + 1,
            seasonLen = ChronoUnit.DAYS.between(sStart, sEnd).toInt() + 1,
            seasonStart = sStart,
        )
    }

    /**
     * First and last day of a star as the list shows it: the list starts at Al-Thurayya (7 June) and ends
     * with Al-Sharatan and Al-Butain, so those two belong to May of the following year.
     */
    fun nawhRange(i: Int, around: LocalDate): Pair<LocalDate, LocalDate> {
        val y = if (around.isBefore(LocalDate.of(around.year, 6, 7))) around.year - 1 else around.year
        val b = if (i < 2) y + 1 else y
        return start(i, b) to end(i, b)
    }

    /** First and last day of a season in the cycle that contains [around]. */
    fun seasonRange(season: Int, around: LocalDate): Pair<LocalDate, LocalDate> {
        val b = base(around)
        val first = NAWHS.indexOfFirst { it.season == season }
        val last = NAWHS.indexOfLast { it.season == season }
        return start(first, b) to end(last, b)
    }

    /** Number of stars in a season. */
    fun starsIn(season: Int): Int = NAWHS.count { it.season == season }
}

fun Nawh.name(s: Settings) = if (s.arabic) ar else en
fun SeasonDef.name(s: Settings) = if (s.arabic) ar else en

/** "الوسم · ٥٠ من ٥٢" and, when asked, the star of the day. */
fun Settings.starLine(d: LocalDate): String? {
    if (!starsSeason && !starsNawh) return null
    val k = Stars.at(d)
    val parts = ArrayList<String>(2)
    if (starsSeason) parts += SEASONS[k.season].name(this) + " · " + t("${num(k.seasonDay)} of ${num(k.seasonLen)}", "${num(k.seasonDay)} من ${num(k.seasonLen)}")
    if (starsNawh) parts += t("Star ", "نوء ") + NAWHS[k.nawh].name(this) + " · " + t("${num(k.nawhDay)} of ${num(k.nawhLen)}", "${num(k.nawhDay)} من ${num(k.nawhLen)}")
    return parts.joinToString("  ·  ")
}

/** The first day of a season, when the user wants to see season entries. */
fun Settings.seasonEntry(d: LocalDate): Pair<StarDay, SeasonDef>? {
    if (!starsCard) return null
    val k = Stars.at(d)
    return if (k.isSeasonStart) k to SEASONS[k.season] else null
}
