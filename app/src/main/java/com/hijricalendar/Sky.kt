package com.hijricalendar

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** A bright star used to draw the horizon. Right ascension in hours, declination in degrees (J2000). */
class SkyStarDef(val ar: String, val en: String, val raHours: Double, val decDeg: Double)

/** Where a star is for the viewer: altitude above the horizon and azimuth (0 = north, 90 = east). */
class SkyStar(val def: SkyStarDef, val alt: Double, val az: Double)

class Place(val ar: String, val en: String, val lat: Double, val lon: Double)

/**
 * A rough sky for a given day, computed on the device (no network). Good to about a degree, which is
 * enough to say which stars rise and set at dawn or after sunset and to draw them in place.
 */
object Sky {
    val CATALOG = listOf(
        SkyStarDef("الثريا", "Pleiades", 3.79, 24.1),
        SkyStarDef("الدبران", "Aldebaran", 4.60, 16.5),
        SkyStarDef("الجوزاء", "Betelgeuse", 5.92, 7.4),
        SkyStarDef("الشعرى", "Sirius", 6.75, -16.7),
        SkyStarDef("سهيل", "Canopus", 6.40, -52.7),
        SkyStarDef("الشعرى الشامية", "Procyon", 7.65, 5.2),
        SkyStarDef("قلب الأسد", "Regulus", 10.14, 11.97),
        SkyStarDef("السماك", "Spica", 13.42, -11.16),
        SkyStarDef("السماك الرامح", "Arcturus", 14.26, 19.18),
        SkyStarDef("الزبانا", "Zubenelgenubi", 14.85, -16.04),
        SkyStarDef("الإكليل", "Graffias", 16.09, -19.8),
        SkyStarDef("القلب", "Antares", 16.49, -26.43),
        SkyStarDef("الشولة", "Shaula", 17.56, -37.1),
        SkyStarDef("النسر الواقع", "Vega", 18.62, 38.78),
        SkyStarDef("النسر الطائر", "Altair", 19.85, 8.87),
        SkyStarDef("الذنب", "Deneb", 20.69, 45.28),
        SkyStarDef("فم الحوت", "Fomalhaut", 22.96, -29.6),
    )

    /** The capital of each country in [COUNTRIES] (index 0, "none", falls back to Riyadh). */
    private val PLACES = listOf(
        Place("الرياض", "Riyadh", 24.71, 46.68),
        Place("الرياض", "Riyadh", 24.71, 46.68),
        Place("أبوظبي", "Abu Dhabi", 24.45, 54.38),
        Place("مدينة الكويت", "Kuwait City", 29.37, 47.98),
        Place("الدوحة", "Doha", 25.29, 51.53),
        Place("المنامة", "Manama", 26.23, 50.59),
        Place("مسقط", "Muscat", 23.59, 58.41),
        Place("القاهرة", "Cairo", 30.04, 31.24),
        Place("عمّان", "Amman", 31.95, 35.93),
    )

    fun placeFor(s: Settings): Place =
        if (s.skyMine && (s.skyLat != 0.0 || s.skyLon != 0.0)) Place("موقعك", "Your location", s.skyLat, s.skyLon)
        else PLACES.getOrElse(s.country) { PLACES[0] }

    /** Name of the capital used for the sky when the phone's place is not used. */
    fun capitalFor(s: Settings): Place = PLACES.getOrElse(s.country) { PLACES[0] }

    private fun rad(d: Double) = d * PI / 180.0
    private fun deg(r: Double) = r * 180.0 / PI

    /** Julian date of [day] at [hourUt] hours UT. Epoch day 0 (1 Jan 1970) is JD 2440587.5. */
    private fun jd(day: LocalDate, hourUt: Double) = day.toEpochDay() + 2440587.5 + hourUt / 24.0

    private fun gmstDeg(j: Double): Double {
        val g = 280.46061837 + 360.98564736629 * (j - 2451545.0)
        return ((g % 360.0) + 360.0) % 360.0
    }

    /** Low-precision position of the Sun: right ascension and declination in degrees. */
    private fun sunRaDec(j: Double): Pair<Double, Double> {
        val n = j - 2451545.0
        val l = (280.460 + 0.9856474 * n) % 360.0
        val g = rad((357.528 + 0.9856003 * n) % 360.0)
        val lam = rad(l + 1.915 * sin(g) + 0.020 * sin(2 * g))
        val eps = rad(23.439 - 0.0000004 * n)
        val ra = ((deg(atan2(cos(eps) * sin(lam), cos(lam))) % 360.0) + 360.0) % 360.0
        val dec = deg(asin(sin(eps) * sin(lam)))
        return ra to dec
    }

    /** Altitude and azimuth in degrees of a point with the given equatorial coordinates. */
    private fun altAz(raDeg: Double, decDeg: Double, place: Place, j: Double): Pair<Double, Double> {
        val h = rad(((gmstDeg(j) + place.lon - raDeg) % 360.0 + 360.0) % 360.0)
        val la = rad(place.lat)
        val de = rad(decDeg)
        val alt = asin(sin(la) * sin(de) + cos(la) * cos(de) * cos(h))
        val az = atan2(-sin(h) * cos(de), cos(la) * sin(de) - sin(la) * cos(de) * cos(h))
        return deg(alt) to ((deg(az) % 360.0) + 360.0) % 360.0
    }

    private fun sunAlt(day: LocalDate, place: Place, hourUt: Double): Double {
        val j = jd(day, hourUt)
        val (ra, dec) = sunRaDec(j)
        return altAz(ra, dec, place, j).first
    }

    /**
     * The moment, in hours UT, when the sky is dark enough to see stars at dawn (the Sun 18 degrees below the
     * horizon, rising) or just after sunset (12 degrees below, setting). Searches by local solar time.
     */
    private fun momentUt(day: LocalDate, place: Place, dawn: Boolean): Double {
        val shift = place.lon / 15.0
        if (dawn) {
            var t = 2.0
            while (t < 7.0) {
                val ut = t - shift
                if (sunAlt(day, place, ut) >= -18.0) return ut
                t += 1.0 / 60.0
            }
            return 4.5 - shift
        }
        var t = 16.0
        while (t < 23.0) {
            val ut = t - shift
            if (sunAlt(day, place, ut) <= -12.0) return ut
            t += 1.0 / 60.0
        }
        return 19.5 - shift
    }

    /** The catalog stars as seen on [day], at dawn or after sunset. */
    fun view(day: LocalDate, place: Place, dawn: Boolean): List<SkyStar> {
        val j = jd(day, momentUt(day, place, dawn))
        return CATALOG.map { d ->
            val (alt, az) = altAz(d.raHours * 15.0, d.decDeg, place, j)
            SkyStar(d, alt, az)
        }
    }

    /** The stars closest to the horizon in the east (rising) or the west (setting), lowest first. */
    fun nearHorizon(view: List<SkyStar>, east: Boolean, count: Int = 2): List<SkyStar> =
        view.filter { it.alt in 0.0..35.0 && (it.az < 180.0) == east }.sortedBy { it.alt }.take(count)
}

fun SkyStarDef.name(s: Settings) = if (s.arabic) ar else en
fun Place.name(s: Settings) = if (s.arabic) ar else en
