package com.hijricalendar

import java.time.LocalDate
import java.util.Locale

/** Official holidays, national days and the school calendar, shown on the day they fall. */
enum class SpecialKind { HOLIDAY, SCHOOL }

data class Special(val ar: String, val en: String, val kind: SpecialKind) {
    fun label(s: Settings) = if (s.arabic) ar else en
}

/** Country choices, in the order of the settings list. Index 0 = none. */
val COUNTRIES = listOf(
    "بدون" to "None",
    "السعودية" to "Saudi Arabia",
    "الإمارات" to "United Arab Emirates",
    "الكويت" to "Kuwait",
    "قطر" to "Qatar",
    "البحرين" to "Bahrain",
    "عُمان" to "Oman",
    "مصر" to "Egypt",
    "الأردن" to "Jordan",
)

fun defaultCountry(): Int = when (Locale.getDefault().country) {
    "AE" -> 2; "KW" -> 3; "QA" -> 4; "BH" -> 5; "OM" -> 6; "EG" -> 7; "JO" -> 8
    else -> 1
}

private class Fixed(val month: Int, val day: Int, val ar: String, val en: String)

private val NATIONAL: Map<Int, List<Fixed>> = mapOf(
    1 to listOf(
        Fixed(2, 22, "يوم التأسيس", "Founding Day"),
        Fixed(9, 23, "اليوم الوطني", "National Day"),
    ),
    2 to listOf(Fixed(12, 2, "اليوم الوطني", "National Day"), Fixed(12, 3, "اليوم الوطني", "National Day")),
    3 to listOf(Fixed(2, 25, "اليوم الوطني", "National Day"), Fixed(2, 26, "يوم التحرير", "Liberation Day")),
    4 to listOf(Fixed(12, 18, "اليوم الوطني", "National Day")),
    5 to listOf(Fixed(12, 16, "اليوم الوطني", "National Day"), Fixed(12, 17, "يوم الجلوس", "Accession Day")),
    6 to listOf(Fixed(11, 18, "اليوم الوطني", "National Day")),
    7 to listOf(
        Fixed(1, 25, "عيد الشرطة", "Police Day"),
        Fixed(4, 25, "عيد تحرير سيناء", "Sinai Liberation Day"),
        Fixed(5, 1, "عيد العمال", "Labour Day"),
        Fixed(7, 23, "ثورة 23 يوليو", "Revolution Day"),
        Fixed(10, 6, "عيد القوات المسلحة", "Armed Forces Day"),
    ),
    8 to listOf(Fixed(5, 1, "عيد العمال", "Labour Day"), Fixed(5, 25, "عيد الاستقلال", "Independence Day")),
)

private fun hk(y: Int, m: Int, d: Int) = y * 10000 + m * 100 + d

private class School(val ar: String, val en: String, val from: Int, val to: Int)

/**
 * Saudi school calendar 1448-1449, in Hijri dates. Taken from published summaries of the Ministry of
 * Education calendar; holiday dates can change with the official announcement and the moon sighting.
 */
private val SCHOOL_SA = listOf(
    School("عودة المعلمين", "Teachers return", hk(1448, 3, 3), hk(1448, 3, 3)),
    School("بداية الدراسة للطلاب", "Students' first day", hk(1448, 3, 10), hk(1448, 3, 10)),
    School("إجازة الخريف (مدارس)", "Autumn break (schools)", hk(1448, 6, 10), hk(1448, 6, 18)),
    School("إجازة منتصف العام (مدارس)", "Mid-year break (schools)", hk(1448, 7, 29), hk(1448, 8, 8)),
    School("بداية الفصل الدراسي الثاني", "Second term begins", hk(1448, 8, 9), hk(1448, 8, 9)),
    School("إجازة يوم التأسيس (مدارس)", "Founding Day break (schools)", hk(1448, 9, 12), hk(1448, 9, 15)),
    School("إجازة عيد الفطر (مدارس)", "Eid al-Fitr break (schools)", hk(1448, 9, 19), hk(1448, 10, 5)),
    School("إجازة عيد الأضحى (مدارس)", "Eid al-Adha break (schools)", hk(1448, 12, 1), hk(1448, 12, 16)),
    School("بداية إجازة نهاية العام (مدارس)", "Year-end break begins (schools)", hk(1449, 1, 19), hk(1449, 1, 19)),
)

fun Settings.specialsOn(d: LocalDate, h: HijriDate): List<Special> {
    if (country == 0) return emptyList()
    val out = ArrayList<Special>(2)
    if (holidays) NATIONAL[country]?.forEach {
        if (d.monthValue == it.month && d.dayOfMonth == it.day) out += Special(it.ar, it.en, SpecialKind.HOLIDAY)
    }
    if (country == 1) {
        // Public-sector Eid holidays: the last day of Ramadan to the 3rd of Shawwal, and the 9th to the 12th of Dhul Hijjah.
        val fitr = (h.month == 10 && h.day <= 3) ||
            (h.month == 9 && h.day >= 29 && HijriEngine.toHijri(d.plusDays(1)).day == 1)
        if (fitr && holidays) out += Special("إجازة عيد الفطر", "Eid al-Fitr holiday", SpecialKind.HOLIDAY)
        if (holidays && h.month == 12 && h.day in 9..12) out += Special("إجازة عيد الأضحى", "Eid al-Adha holiday", SpecialKind.HOLIDAY)
        if (schoolCalendar) {
            val k = hk(h.year, h.month, h.day)
            SCHOOL_SA.forEach { if (k in it.from..it.to) out += Special(it.ar, it.en, SpecialKind.SCHOOL) }
        }
    }
    return out
}
