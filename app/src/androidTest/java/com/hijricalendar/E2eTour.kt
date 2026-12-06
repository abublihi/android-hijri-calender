package com.hijricalendar

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.util.Locale

/**
 * End-to-end walk on a real Android device or emulator: opens the app, goes through every screen, and on
 * each one saves a picture and checks the text with [LayoutCheck]. Then it draws every widget at the sizes
 * a launcher gives it and checks those too.
 *
 * Run by .github/e2e/run.sh for each screen size and font size (instrumentation argument `label`).
 * Results go to the app's external files folder, `e2e/<label>`: one PNG per step (problems boxed in red)
 * and report.txt. The test fails when any step could not run or any problem was found.
 */
@OptIn(androidx.glance.ExperimentalGlanceApi::class)
@RunWith(AndroidJUnit4::class)
class E2eTour {
    @get:Rule val rule = createEmptyComposeRule()

    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx: Context get() = inst.targetContext
    private val label = InstrumentationRegistry.getArguments().getString("label") ?: "local"
    private val out by lazy { File(ctx.getExternalFilesDir(null), "e2e/$label").apply { deleteRecursively(); mkdirs() } }
    private val dm get() = ctx.resources.displayMetrics
    /** The whole screen in pixels, bars included (the app draws under the navigation bar). */
    private val screen: android.graphics.Rect
        get() = ctx.getSystemService(android.view.WindowManager::class.java).maximumWindowMetrics.bounds
    private val report = StringBuilder()
    private val problems = ArrayList<String>()
    private val shortened = ArrayList<String>()
    private val broken = ArrayList<String>()

    // ---------------------------------------------------------------- helpers

    private fun save(name: String, bmp: Bitmap?, issues: List<LayoutCheck.Issue>) {
        if (bmp == null) return
        val copy = bmp.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(copy)
        val red = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = 0xFFE53935.toInt() }
        val amber = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0xFFFFA000.toInt() }
        issues.forEach { c.drawRect(it.rect, if (it.fails) red else amber) }
        File(out, "$name.png").outputStream().use { copy.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    private fun record(name: String, issues: List<LayoutCheck.Issue>) {
        // One line per problem; the same text on the same screen is reported once.
        issues.distinctBy { it.kind + it.text }.forEach {
            val line = "$name · $it"
            if (it.fails) problems += line else shortened += line
        }
    }

    /** Waits for the screen to settle, checks it, and saves the picture with the problems boxed. */
    private fun shot(name: String) {
        rule.waitForIdle()
        Thread.sleep(400)
        rule.waitForIdle()
        val pic = runCatching { inst.uiAutomation.takeScreenshot()?.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
        val issues = LayoutCheck.compose(rule, ctx, screen.width().toFloat(), screen.height().toFloat(), pic)
        record(name, issues)
        save(name, pic, issues)
    }

    private var current = ""

    private fun step(name: String, block: () -> Unit) {
        current = name
        runCatching {
            try { block() } catch (e: IllegalArgumentException) {
                // The test thread and the UI thread now and then meet in Compose's snapshot observer; that is
                // the test, not the app. Wait and try the step once more.
                if (e.message?.contains("multithreaded access") != true) throw e
                Thread.sleep(500); rule.waitForIdle(); block()
            }
            shot(name)
        }
            .onFailure { broken += "$name: ${it::class.simpleName}: ${it.message?.lineSequence()?.firstOrNull()?.take(3000)}" }
    }

    /**
     * Clicks the first match that is on screen (the pagers keep neighbouring pages laid out off screen).
     * When none is on screen, or none yet exists (lists compose their rows only near the screen), the page is
     * scrolled up a little and the search repeated: on short screens part of the page starts below the fold.
     * With [minHeightDp], only matches at least that tall count until the last try (to pick the day card's
     * event row over the tiny label of the same event in the month grid).
     */
    private fun clickVisible(query: () -> SemanticsNodeInteractionCollection, minHeightDp: Float = 0f, avoidBar: Boolean = false) {
        val w = screen.width() + 1f
        // On phones the tab pill floats over the bottom of the page: a tap on a row there would hit a tab.
        val phone = screen.width() / dm.density < 600f
        val h = screen.height() + 1f - if (phone && avoidBar) 120f * dm.density else 0f
        val tries = 8
        val seen = StringBuilder()
        repeat(tries) { attempt ->
            // A new query each try: a collection keeps the nodes it found the first time, so one made before
            // the page was scrolled never sees rows that were composed later.
            val all = query()
            val nodes = all.fetchSemanticsNodes()
            seen.append(" #$attempt:").append(nodes.joinToString(",") { n -> val b = n.boundsInWindow; "[${b.left.toInt()},${b.top.toInt()},${b.right.toInt()},${b.bottom.toInt()}]" })
            val last = attempt == tries - 1
            val minPx = if (last) 0f else minHeightDp * dm.density
            val i = nodes.indexOfFirst {
                val b = it.boundsInWindow
                b.width > 0f && b.height >= maxOf(1f, minPx) && b.left >= 0f && b.right <= w && b.top >= 0f && b.bottom <= h
            }
            if (i >= 0) { all[i].performClick(); rule.waitForIdle(); return }
            // A match that is laid out but hidden under the pill or past the bottom: drag its own list up by just
            // that much, slowly (no fling). The drag starts on the visible top of the match, so it moves the list
            // the match is in (a drag on the month grid would pick another day instead).
            val below = nodes.map { it.boundsInWindow }.filter { it.width > 0f && it.height > 0f && it.bottom > h }.minByOrNull { it.bottom }
            if (below != null && !last) {
                val need = (below.bottom - h + 24f * dm.density).coerceAtMost(screen.height() * 0.3f)
                val y0 = minOf(below.top + 8f * dm.density, h - 8f * dm.density)
                val x0 = (below.left + below.right) / 2f
                root().performTouchInput {
                    swipe(androidx.compose.ui.geometry.Offset(x0, y0), androidx.compose.ui.geometry.Offset(x0, y0 - need), 1500)
                }
                rule.waitForIdle()
                return@repeat
            }
            if (last) {
                // Say where the matches were, and keep a picture, so a failure can be told apart: a button the
                // app put out of reach, or the walk looking in the wrong place.
                val where = nodes.joinToString("; ") { n -> val b = n.boundsInWindow; "[${b.left.toInt()},${b.top.toInt()} ${b.width.toInt()}×${b.height.toInt()}]" }
                runCatching { save("${current}-not-found", inst.uiAutomation.takeScreenshot(), emptyList()) }
                val texts = runCatching {
                    rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true)
                        .fetchSemanticsNodes().mapNotNull { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString("") { it.text } }
                        .take(30).joinToString("|")
                }.getOrDefault("?")
                error("nothing on screen to click (screen ${screen.width()}×${screen.height()};$seen; texts: $texts)")
            }
            // A slow, short drag: no fling, so the page does not shoot past what is being looked for.
            root().performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.45f, durationMillis = 1500) }
            rule.waitForIdle()
        }
    }
    private fun desc(d: String) = clickVisible({ rule.onAllNodesWithContentDescription(d) })
    private fun text(t: String, sub: Boolean = false, minHeightDp: Float = 0f) = clickVisible({ rule.onAllNodesWithText(t, substring = sub) }, minHeightDp)
    /** A row in a page that scrolls under the floating tab pill. */
    private fun row(t: String, sub: Boolean = false) = clickVisible({ rule.onAllNodesWithText(t, substring = sub) }, avoidBar = true)
    /** A tab: a described pill on phones, a labelled rail item on wide screens. */
    private fun tab(name: String) {
        val byDesc = rule.onAllNodesWithContentDescription(name)
        if (byDesc.fetchSemanticsNodes().isNotEmpty()) desc(name) else text(name)
    }
    private fun back() { runCatching { Espresso.pressBackUnconditionally() }; rule.waitForIdle() }
    private fun root() = rule.onAllNodes(isRoot())[0]
    private fun scroll() { root().performTouchInput { swipeUp(startY = height * 0.75f, endY = height * 0.35f, durationMillis = 600) }; rule.waitForIdle() }
    // Drags stay between the app bar and the tab pill: on a cover screen that band is only about half the
    // height, and a drag that starts on the bar does not scroll the page.
    private fun scrollTop() { repeat(10) { root().performTouchInput { swipeDown(startY = height * 0.38f, endY = height * 0.68f, durationMillis = 250) } }; rule.waitForIdle() }
    private fun prefs(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) = runBlocking { ctx.ds.edit { block(it) } }

    // ---------------------------------------------------------------- the walk

    @Test
    fun tour() {
        report.append("E2E $label · ${screen.width()}×${screen.height()}px · ${(screen.width() / dm.density).toInt()}×${(screen.height() / dm.density).toInt()}dp · font ${ctx.resources.configuration.fontScale}\n\n")
        prefs {
            it[K.onboarded] = true
            it[K.arabic] = true
            it[K.theme] = 1
            it[K.school] = true
            it[K.starsNawh] = true
        }
        seedEvents()

        app()
        prefs { p -> p[K.onboarded] = false }
        section("onboarding") {
            step("onboarding-1") {}
            for (i in 2..5) step("onboarding-$i") { text("التالي") }
        }
        runCatching {
            val i = android.content.Intent(ctx, WidgetConfigActivity::class.java).putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, 42)
            ActivityScenario.launch<WidgetConfigActivity>(i).use {
                runCatching { rule.waitUntil(5_000) { rule.onAllNodesWithText("تم").fetchSemanticsNodes().isNotEmpty() } }
                step("widget-settings") {}
                step("widget-settings-2") { scroll() }
                step("widget-settings-3") { scroll() }
            }
        }.onFailure { broken += "widget-settings: ${it::class.simpleName}: ${it.message?.take(200)}" }
        widgets()
        finish()
    }

    private fun seedEvents() {
        val today = LocalDate.now().toEpochDay()
        runBlocking {
            AppDb.get(ctx).dao().upsertAll(
                listOf(
                    EventEntity(title = "اجتماع الفريق", startDay = today, endDay = today, startMin = 540, endMin = 600, allDay = false, color = 5,
                        location = "المكتب · الطابق الثالث", notes = "مراجعة خطة الربع القادم وتوزيع المهام.", repeat = "WEEKLY", reminders = "10,1440"),
                    EventEntity(title = "غداء مع أحمد", startDay = today, endDay = today, startMin = 780, endMin = 840, allDay = false, color = 8),
                    EventEntity(title = "موعد الطبيب", startDay = today, endDay = today, startMin = 1050, endMin = 1110, allDay = false, color = 10),
                    EventEntity(title = "مراجعة التقرير الشهري", startDay = today + 1, endDay = today + 1, startMin = 600, endMin = 660, allDay = false, color = 2),
                    EventEntity(title = "التمرين", startDay = today + 2, endDay = today + 2, startMin = 1080, endMin = 1140, allDay = false, color = 8),
                    EventEntity(title = "رحلة العائلة إلى الطائف", startDay = today + 4, endDay = today + 7, allDay = true, color = 3),
                    EventEntity(title = "تسليم", startDay = today - 5, endDay = today - 5, allDay = true, color = 2),
                ),
            )
        }
    }

    /**
     * Each part of the walk starts from a fresh launch of the app, so one step that goes wrong (a button
     * missing on this screen size, a back that leaves the app) does not stop the parts after it.
     */
    private fun section(name: String, block: () -> Unit) {
        runCatching {
            ActivityScenario.launch(MainActivity::class.java).use {
                rule.waitForIdle()
                block()
            }
        }.onFailure { broken += "$name: ${it::class.simpleName}: ${it.message?.lineSequence()?.firstOrNull()?.take(200)}" }
    }

    private fun app() {
        section("month") {
            runCatching { tab("الشهر") }
            step("01-month") {}
            // Short screens scroll the month: the last weeks must be reachable.
            step("01-month-scrolled") { scroll() }
            runCatching { root().performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.8f, durationMillis = 300) }; rule.waitForIdle() }
            // Neighbouring months, including ones full of bands (school holidays, Ramadan, Eid).
            for (k in 1..4) step("01-month-next-$k") { root().performTouchInput { swipeRight() }; rule.waitForIdle() }
            step("01-month-prev") { repeat(6) { root().performTouchInput { swipeLeft() }; rule.waitForIdle() } }
            step("01-month-today") { desc("اليوم") }
        }
        section("event") {
            runCatching { tab("الشهر") }
            // The event's row in the day card (its time is not in the month grid's small label).
            step("02-event") { row("٩:٠٠ ص – ١٠:٠٠ ص", sub = true) }
            step("03-event-scrolled") { scroll() }
            step("04-editor") { desc("تعديل") }
            step("05-timepick") { text("٩:٠٠ ص") }
            step("06-datepick") { text("إلغاء"); text("يبدأ") }
            step("07-editor-scrolled") { text("تم"); scroll() }
        }
        section("layers") { step("09-layers") { desc("الطبقات") } }
        section("year") {
            step("10-year") { tab("السنة") }
            step("10-year-scrolled") { scroll() }
        }
        section("agenda") {
            step("11-agenda") { tab("الأجندة") }
            step("11-agenda-scrolled") { scroll() }
            step("11-agenda-scrolled-2") { scroll() }
        }
        section("stars") {
            step("12-stars") { tab("النجوم") }
            for (k in 1..6) step("12-stars-$k") { scroll() }
        }
        section("stars-list") {
            tab("النجوم")
            step("13-stars-list") { scrollTop(); row("الأنواء") }
            step("13-stars-list-scrolled") { scroll() }
        }
        section("nawh") {
            tab("النجوم")
            // The stars page keeps where it was scrolled to; start from its top.
            step("14-nawh") { scrollTop(); row("الموسم الحالي") }
            step("15-nawh-scrolled") { scroll() }
            step("16-nawh-scrolled2") { scroll() }
        }
        section("day-card") {
            runCatching { tab("الشهر") }
            step("17-agenda-from-card") { row(" · اليوم", sub = true) }
        }
        section("timeline") {
            runCatching { tab("الشهر") }
            step("17-day-timeline") { desc("الجدول الزمني لليوم") }
            step("17-day-timeline-scrolled") { scroll() }
        }
        section("new-event") {
            step("18-new-event") { desc("حدث جديد") }
            step("18-new-event-scrolled") { scroll() }
        }
        section("settings") {
            step("19-settings") { desc("الإعدادات") }
            for (k in 2..7) step("19-settings-$k") { scroll() }
        }
        section("pick-sheet") {
            desc("الإعدادات")
            step("20-pick-sheet") { text("اللغة") }
        }
    }

    // ---------------------------------------------------------------- widgets

    /**
     * Every widget, drawn from its real RemoteViews in Arabic (right to left) the way a launcher draws it, at
     * the sizes this device's home screen gives: a launcher-like grid (4 columns on phones, 6 on foldables
     * and tablets in portrait, 8 on tablets in landscape) and the usual spans of each widget. With the
     * instrumentation argument `designSizes=true` the design's fixed sizes are drawn too.
     */
    private fun widgets() {
        val args = InstrumentationRegistry.getArguments()
        if (args.getString("widgets") == "false") return
        val ar = Configuration(ctx.resources.configuration).apply { setLocale(Locale("ar")); setLayoutDirection(Locale("ar")) }
        val wctx = ctx.createConfigurationContext(ar)
        val d = dm.density
        val wDp = screen.width() / d
        val hDp = screen.height() / d
        val cols = when {
            wDp < 600f -> 4
            wDp < 1000f -> 6
            else -> 8
        }
        val cellW = (wDp - 83f) / cols
        val cellH = minOf(cellW * 1.11f, 110f)
        val rows = ((hDp - 180f) / cellH).toInt().coerceIn(3, 8)
        report.append("Home-screen grid used for widgets: $cols×$rows cells of ${cellW.toInt()}×${cellH.toInt()} dp\n\n")

        val kinds = listOf<Triple<String, () -> GlanceAppWidget, List<Pair<Int, Int>>>>(
            Triple("moon", { MoonWidget() }, listOf(1 to 1, 2 to 1, 2 to 2)),
            Triple("strip", { StripWidget() }, listOf(2 to 1, 4 to 1, cols to 1)),
            Triple("season", { SeasonWidget() }, listOf(2 to 1, 4 to 1, 2 to 2, 4 to 2)),
            Triple("today", { TodayWidget() }, listOf(2 to 2, 4 to 2, 3 to 3)),
            Triple("next", { NextWidget() }, listOf(2 to 2, 4 to 2)),
            Triple("agenda", { AgendaWidget() }, listOf(4 to 2, 4 to 3, 4 to 4, cols to 4)),
            Triple("month", { MonthWidget() }, listOf(4 to 3, 4 to 4, 4 to 5, 4 to 6, cols to 4, cols to 5, minOf(cols, 6) to rows)),
        )
        val list = ArrayList<Triple<String, GlanceAppWidget, Pair<Int, Int>>>()
        for ((name, make, spans) in kinds) {
            spans.filter { (c, r) -> c <= cols && r <= rows }.distinct().forEach { (c, r) ->
                list += Triple("$name-${c}x$r", make(), (c * cellW).toInt() to (r * cellH).toInt())
            }
        }
        if (args.getString("designSizes") == "true") {
            list += listOf(
                Triple("design-moon-1x1", MoonWidget(), 72 to 72),
                Triple("design-strip-1x4", StripWidget(), 310 to 76),
                Triple("design-season-2x4", SeasonWidget(), 310 to 166),
                Triple("design-today-2x2", TodayWidget(), 150 to 166),
                Triple("design-next-2x2", NextWidget(), 150 to 166),
                Triple("design-agenda-4x4", AgendaWidget(), 310 to 346),
                Triple("design-month-3x4", MonthWidget(), 310 to 256),
                Triple("design-month-4x4", MonthWidget(), 310 to 346),
                Triple("design-month-tall", MonthWidget(), 350 to 512),
                Triple("design-month-full", MonthWidget(), 358 to 700),
                Triple("design-month-6x4", MonthWidget(), 470 to 346),
            )
        }
        for ((name, w, size) in list) {
            runCatching {
                val rv = runBlocking { w.compose(wctx, size = DpSize(size.first.dp, size.second.dp)) }
                var bmp: Bitmap? = null
                var issues: List<LayoutCheck.Issue> = emptyList()
                inst.runOnMainSync {
                    val v = rv.apply(wctx, FrameLayout(wctx))
                    val wpx = (size.first * d).toInt(); val hpx = (size.second * d).toInt()
                    v.measure(View.MeasureSpec.makeMeasureSpec(wpx, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(hpx, View.MeasureSpec.EXACTLY))
                    v.layout(0, 0, wpx, hpx)
                    issues = LayoutCheck.views(v)
                    bmp = Bitmap.createBitmap(wpx, hpx, Bitmap.Config.ARGB_8888).also { b ->
                        val cv = Canvas(b)
                        cv.drawColor(0xFFE8C6A6.toInt())
                        v.draw(cv)
                    }
                }
                record("widget-$name (${size.first}×${size.second}dp)", issues)
                save("widget-$name", bmp, issues)
            }.onFailure { broken += "widget-$name: ${it::class.simpleName}: ${it.message?.take(200)}" }
        }
    }

    // ---------------------------------------------------------------- report

    private fun finish() {
        report.append("Problems: ${problems.size}\n")
        problems.forEach { report.append("  ✗ ").append(it).append('\n') }
        report.append("\nSteps that could not run: ${broken.size}\n")
        broken.forEach { report.append("  ! ").append(it).append('\n') }
        report.append("\nListed, not failing (shortened with «…», or maybe cut inside a dialog): ${shortened.size}\n")
        shortened.forEach { report.append("  · ").append(it).append('\n') }
        File(out, "report.txt").writeText(report.toString())
        if (problems.isNotEmpty() || broken.isNotEmpty()) {
            fail("$label: ${problems.size} problems, ${broken.size} steps could not run.\n" + (problems + broken).take(15).joinToString("\n"))
        }
    }
}
