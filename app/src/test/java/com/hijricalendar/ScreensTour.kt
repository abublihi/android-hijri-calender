package com.hijricalendar

import android.content.Context
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.compose
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * Opens the real app and walks through every screen, light then dark, saving a picture of each to
 * build/screens. Used to compare the app with docs/design; it checks nothing by itself.
 */
@OptIn(ExperimentalRoborazziApi::class, androidx.glance.ExperimentalGlanceApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-w393dp-h851dp-xxhdpi")
class ScreensTour {
    @get:Rule val rule = createEmptyComposeRule()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val out = File("build/screens").apply { mkdirs() }
    private val log = StringBuilder()

    private fun shot(name: String) {
        rule.waitForIdle()
        runCatching { captureScreenRoboImage(File(out, "$name.png").path) }
            .onFailure { log.append("$name: capture failed: ${it.message}\n") }
        // Sheets opened from a dialog can be hidden in the full-screen picture; save the top window too.
        runCatching {
            val roots = rule.onAllNodes(isRoot())
            val n = roots.fetchSemanticsNodes().size
            if (n > 2) roots[n - 1].captureRoboImage(File(out, "$name-top.png").path)
        }
    }

    /** Freezes time after the action and saves the screen [ms] into the transition. */
    private fun mid(name: String, ms: Long, block: () -> Unit) {
        runCatching {
            rule.mainClock.autoAdvance = false
            block()
            rule.mainClock.advanceTimeBy(ms)
            runCatching { captureScreenRoboImage(File(out, "$name.png").path) }
        }.onFailure { log.append("$name: ${it::class.simpleName}: ${it.message?.take(300)}\n") }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    private fun step(name: String, block: () -> Unit) {
        runCatching { block(); shot(name) }.onFailure { log.append("$name: ${it::class.simpleName}: ${it.message?.take(300)}\n") }
    }

    /** Clicks the first match that is on screen (the pagers keep neighbouring pages laid out off screen). */
    private fun clickVisible(all: androidx.compose.ui.test.SemanticsNodeInteractionCollection) {
        val nodes = all.fetchSemanticsNodes()
        val i = nodes.indexOfFirst { val b = it.boundsInWindow; b.width > 0f && b.height > 0f && b.left >= 0f && b.right <= 1179f + 1f && b.top >= 0f && b.bottom <= 2553f + 1f }
        all[if (i >= 0) i else 0].performClick()
    }
    private fun desc(d: String) = clickVisible(rule.onAllNodesWithContentDescription(d))
    private fun text(t: String, sub: Boolean = false) = clickVisible(rule.onAllNodesWithText(t, substring = sub))
    private fun back() { runCatching { Espresso.pressBackUnconditionally() }; rule.waitForIdle() }
    private fun scroll() = rule.onAllNodes(isRoot())[0].performTouchInput { swipeUp(startY = height * 0.75f, endY = height * 0.35f, durationMillis = 600) }
    private fun prefs(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) =
        runBlocking { ctx.ds.edit { block(it) } }

    @Test
    fun tour() {
        prefs {
            it[K.onboarded] = true
            it[K.arabic] = true
            it[K.theme] = 1
            it[K.school] = true
            it[K.starsNawh] = true
        }
        val today = LocalDate.now().toEpochDay()
        val hNow = HijriEngine.toHijri(LocalDate.now())
        val ramadan = HijriEngine.toGregorian(if (hNow.month <= 9) hNow.year else hNow.year + 1, 9, 1).toEpochDay()
        runBlocking {
            val dao = AppDb.get(ctx).dao()
            dao.upsertAll(
                listOf(
                    EventEntity(title = "اجتماع الفريق", startDay = today, endDay = today, startMin = 540, endMin = 600, allDay = false, color = 5,
                        location = "المكتب · الطابق الثالث", notes = "مراجعة خطة الربع القادم وتوزيع المهام.", repeat = "WEEKLY", reminders = "10,1440"),
                    EventEntity(title = "غداء مع أحمد", startDay = today, endDay = today, startMin = 780, endMin = 840, allDay = false, color = 8),
                    EventEntity(title = "موعد الطبيب", startDay = today, endDay = today, startMin = 1050, endMin = 1110, allDay = false, color = 10),
                    EventEntity(title = "مراجعة التقرير الشهري", startDay = today + 1, endDay = today + 1, startMin = 600, endMin = 660, allDay = false, color = 2),
                    EventEntity(title = "التمرين", startDay = today + 2, endDay = today + 2, startMin = 1080, endMin = 1140, allDay = false, color = 8),
                    EventEntity(title = "عشاء", startDay = today - 13, endDay = today - 13, startMin = 1200, endMin = 1260, allDay = false, color = 8),
                    EventEntity(title = "تسليم", startDay = today - 5, endDay = today - 5, allDay = true, color = 2),
                    // Inside the Ramadan band: the user's events come before general events, so these days show
                    // the event's pill and the band breaks around them (step 10b).
                    EventEntity(title = "إفطار العائلة", startDay = ramadan + 9, endDay = ramadan + 9, startMin = 1080, endMin = 1200, allDay = false, color = 8),
                    EventEntity(title = "سفر", startDay = ramadan + 19, endDay = ramadan + 20, allDay = true, color = 2),
                ),
            )
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            rule.waitForIdle()
            tourAll("light")
            widgets("light")
            // The moon follows the Hijri day even when the Gregorian calendar is the main one.
            prefs { p -> p[K.mode] = CalMode.GREGORIAN_PRIMARY.name }
            rule.waitForIdle()
            widgets("light", "greg", setOf("moon-1x1", "moon-1x2", "moon-2x2", "strip-1x2", "strip-1x4", "today-2x2"))
            prefs { p -> p.remove(K.mode) }
            rule.waitForIdle()
            prefs { p -> p[K.theme] = 2 }
            rule.waitForIdle()
            back(); back()
            runCatching { desc("الشهر") }
            tourAll("dark")
            widgets("dark")
            prefs { p -> p[K.onboarded] = false; p[K.theme] = 1 }
            rule.waitForIdle()
            step("onboarding-1") {}
            for (i in 2..5) step("onboarding-$i") { text("التالي") }
        }
        // The widget settings screen (opened when a widget is added or long-pressed).
        runCatching {
            val i = android.content.Intent(ctx, WidgetConfigActivity::class.java).putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, 42)
            ActivityScenario.launch<WidgetConfigActivity>(i).use {
                runCatching { rule.waitUntil(5_000) { rule.onAllNodesWithText("تم").fetchSemanticsNodes().isNotEmpty() } }
                step("widget-settings") {}
                step("widget-settings-2") { scroll() }
            }
        }.onFailure { log.append("widget-settings: ${it::class.simpleName}: ${it.message?.take(300)}\n") }
        File(out, "log.txt").writeText(log.toString().ifEmpty { "all steps ran\n" })
    }

    private fun tourAll(mode: String) {
        step("$mode-01-month") {}
        if (mode == "light") {
            // Transitions, frozen part way (compare with the storyboards in the design).
            mid("motion-1-tabs-140ms", 140) { desc("الأجندة") }
            step("motion-1-tabs-end") {}
            runCatching { desc("الشهر") }; rule.waitForIdle()
            mid("motion-3-card-to-agenda-180ms", 180) { text(" · اليوم", sub = true) }
            runCatching { back() }; rule.waitForIdle()
            mid("motion-4-event-150ms", 150) { text("اجتماع الفريق") }
            runCatching { back() }; rule.waitForIdle()
            mid("motion-6-add-170ms", 170) { desc("حدث جديد") }
            runCatching { desc("إلغاء") }; rule.waitForIdle()
            runCatching { desc("السنة") }; rule.waitForIdle()
            mid("motion-5-year-to-month-200ms", 200) { text("جمادى الآخرة", sub = true) }
            runCatching { desc("اليوم") }; rule.waitForIdle()
        }
        step("$mode-02-event") {
            text("اجتماع الفريق")
            rule.waitForIdle()
            log.append("after event click: roots=${rule.onAllNodes(isRoot()).fetchSemanticsNodes().size}, edit=${rule.onAllNodesWithContentDescription("تعديل").fetchSemanticsNodes().size}\n")
        }
        step("$mode-03-event-scrolled") { scroll() }
        step("$mode-04-editor") { desc("تعديل") }
        step("$mode-05-timepick") {
            text("٩:٠٠ ص")
            rule.waitForIdle()
            log.append("after time click: roots=${rule.onAllNodes(isRoot()).fetchSemanticsNodes().size}, done=${rule.onAllNodesWithText("تم").fetchSemanticsNodes().size}\n")
        }
        step("$mode-06-datepick") { text("إلغاء"); text("يبدأ") }
        step("$mode-07-editor-scrolled") { text("تم"); scroll() }
        step("$mode-08-back-to-month") { desc("إلغاء"); back() }
        step("$mode-09-layers") { desc("الطبقات") }
        step("$mode-10-year") { text("تم"); desc("السنة") }
        step("$mode-10b-ramadan") { text("رمضان (٩)") }
        runCatching { desc("اليوم") }; rule.waitForIdle()
        step("$mode-11-agenda") { desc("الأجندة") }
        step("$mode-11b-agenda-scrolled") { scroll() }
        step("$mode-12-stars") { desc("النجوم") }
        step("$mode-12b-stars-end") { repeat(8) { scroll() } }
        runCatching { repeat(10) { rule.onAllNodes(isRoot())[0].performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.8f, durationMillis = 300) } }; rule.waitForIdle() }
        step("$mode-13-stars-list") { text("الأنواء") }
        step("$mode-14-nawh") { text("المواسم"); text("الموسم الحالي") }
        step("$mode-15-nawh-scrolled") { scroll() }
        step("$mode-16-nawh-scrolled2") { scroll() }
        step("$mode-17-agenda-from-card") { back(); desc("الشهر"); text(" · اليوم", sub = true) }
        step("$mode-17b-day-timeline") { back(); desc("الجدول الزمني لليوم") }
        step("$mode-18-new-event") { back(); desc("حدث جديد") }
        step("$mode-19-settings") { desc("إلغاء"); desc("الإعدادات") }
        step("$mode-20-settings-2") { scroll() }
        step("$mode-21-settings-3") { scroll() }
        step("$mode-22-settings-4") { scroll() }
        step("$mode-23-settings-5") { scroll() }
        step("$mode-24-pick-sheet") { back(); desc("الإعدادات"); text("اللغة") }
        step("$mode-25-after") { back(); back() }
    }
    /** Every widget at the sizes of docs/design (WidgetsAll, MonthWidget), drawn from its real RemoteViews. */
    private fun widgets(mode: String, tag: String = mode, only: Set<String>? = null) {
        if (mode == "dark") org.robolectric.RuntimeEnvironment.setQualifiers("+night")
        val dp = ctx.resources.displayMetrics.density
        val list = listOf(
            Triple("moon-1x1", MoonWidget() as androidx.glance.appwidget.GlanceAppWidget, 72 to 72),
            Triple("moon-1x2", MoonWidget(), 152 to 76),
            Triple("moon-2x2", MoonWidget(), 150 to 166),
            Triple("strip-1x2", StripWidget(), 152 to 76),
            Triple("strip-1x4", StripWidget(), 310 to 76),
            Triple("season-1x2", SeasonWidget(), 152 to 76),
            Triple("season-1x4", SeasonWidget(), 310 to 76),
            Triple("today-2x2", TodayWidget(), 150 to 166),
            Triple("today-2x4", TodayWidget(), 310 to 166),
            Triple("season-2x2", SeasonWidget(), 150 to 166),
            Triple("season-2x4", SeasonWidget(), 310 to 166),
            Triple("next-2x2", NextWidget(), 150 to 166),
            Triple("next-2x4", NextWidget(), 310 to 166),
            Triple("agenda-3x4", AgendaWidget(), 310 to 256),
            Triple("agenda-4x4", AgendaWidget(), 310 to 346),
            Triple("month-3x4", MonthWidget(), 310 to 256),
            Triple("month-4x4", MonthWidget(), 310 to 346),
            Triple("month-full", MonthWidget(), 358 to 700),
            Triple("month-tall", MonthWidget(), 350 to 512),
            Triple("month-tall6", MonthWidget(), 340 to 430),
            Triple("month-6x4", MonthWidget(), 470 to 346),
        )
        for ((name, w, size) in list) {
            if (only != null && name !in only) continue
            runCatching {
                val rv = runBlocking { w.compose(ctx, size = androidx.compose.ui.unit.DpSize(size.first.dp, size.second.dp)) }
                val parent = android.widget.FrameLayout(ctx)
                val v = rv.apply(ctx, parent)
                val wpx = (size.first * dp).toInt(); val hpx = (size.second * dp).toInt()
                v.measure(android.view.View.MeasureSpec.makeMeasureSpec(wpx, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(hpx, android.view.View.MeasureSpec.EXACTLY))
                v.layout(0, 0, wpx, hpx)
                val pad = (16 * dp).toInt()
                val bmp = android.graphics.Bitmap.createBitmap(wpx + 2 * pad, hpx + 2 * pad, android.graphics.Bitmap.Config.ARGB_8888)
                val cv = android.graphics.Canvas(bmp)
                // A wallpaper-like backdrop, as in the design.
                cv.drawColor(if (mode == "dark") 0xFF1B2A3A.toInt() else 0xFFE8C6A6.toInt())
                cv.translate(pad.toFloat(), pad.toFloat())
                v.draw(cv)
                File(out, "widget-$tag-$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }.onFailure { log.append("widget $name: ${it::class.simpleName}: ${it.message?.take(300)}\n") }
        }
        if (only != null) return
        // The widget picker previews (res/layout/preview_*.xml), drawn the same way.
        val previews = listOf(
            Triple("strip", R.layout.preview_strip, 310 to 76), Triple("today", R.layout.preview_today, 150 to 166),
            Triple("next", R.layout.preview_next, 150 to 166), Triple("moon", R.layout.preview_moon, 150 to 166),
            Triple("season", R.layout.preview_season, 150 to 166), Triple("agenda", R.layout.preview_agenda, 310 to 166),
            Triple("month", R.layout.preview_month, 310 to 256),
        )
        for ((name, res, size) in previews) {
            runCatching {
                val v = android.view.LayoutInflater.from(ctx).inflate(res, android.widget.FrameLayout(ctx), false)
                v.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
                val wpx = (size.first * dp).toInt(); val hpx = (size.second * dp).toInt()
                v.measure(android.view.View.MeasureSpec.makeMeasureSpec(wpx, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(hpx, android.view.View.MeasureSpec.EXACTLY))
                v.layout(0, 0, wpx, hpx)
                val pad = (16 * dp).toInt()
                val bmp = android.graphics.Bitmap.createBitmap(wpx + 2 * pad, hpx + 2 * pad, android.graphics.Bitmap.Config.ARGB_8888)
                val cv = android.graphics.Canvas(bmp)
                cv.drawColor(if (mode == "dark") 0xFF1B2A3A.toInt() else 0xFFE8C6A6.toInt())
                cv.translate(pad.toFloat(), pad.toFloat())
                v.draw(cv)
                File(out, "preview-$mode-$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }.onFailure { log.append("preview $name: ${it::class.simpleName}: ${it.message?.take(300)}\n") }
        }
    }

}
