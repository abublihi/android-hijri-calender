package com.hijricalendar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * The day card's title («الاثنين ٢٧ جمادى الآخرة») for every day of a whole year, so a long weekday with a
 * long month name is caught on any day, not only on the day the walk happens to run.
 *
 * Draws the real day card ([DaySheet]) at the narrowest width it gets on this screen (the side pane's 260 dp
 * on wide screens, the whole width on phones) with this device's font size, for each calendar mode and
 * language, at the app's own text size 100 % and 160 % (its largest). Each title is checked with
 * [LayoutCheck]; a cut found from the layout is confirmed on a picture of that day alone.
 *
 * Run by .github/e2e/run.sh after [E2eTour], for each screen and font size. Results go to `e2e/<label>/days`:
 * report.txt, a picture of the longest title in each setting, and a picture of every day that failed.
 */
@RunWith(AndroidJUnit4::class)
class DayHeaderCheck {
    @get:Rule val rule = createComposeRule()

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val label = InstrumentationRegistry.getArguments().getString("label") ?: "local"
    private val out by lazy { File(ctx.getExternalFilesDir(null), "e2e/$label/days").apply { deleteRecursively(); mkdirs() } }

    private class Config(val name: String, val s: Settings)

    private var settings by mutableStateOf(Settings())
    private var days by mutableStateOf(listOf<LocalDate>())

    @Test
    fun everyDay() {
        val t0 = System.currentTimeMillis()
        val screenW = ctx.resources.configuration.screenWidthDp
        val paneW = if (screenW >= 600) 260 else screenW
        val first = LocalDate.now()
        // 366 days hold every day of every Hijri month and every Gregorian month at least once.
        val all = (0L until 366L).map { first.plusDays(it) }
        val configs = buildList {
            for (scale in listOf(1f, 1.6f)) {
                val pct = (scale * 100).toInt()
                add(Config("ar-hijri-$pct", Settings(theme = 1, fontScale = scale)))
                add(Config("ar-gregorian-$pct", Settings(theme = 1, fontScale = scale, mode = CalMode.GREGORIAN_PRIMARY)))
                add(Config("en-hijri-$pct", Settings(theme = 1, fontScale = scale, arabic = false)))
                add(Config("en-gregorian-$pct", Settings(theme = 1, fontScale = scale, arabic = false, mode = CalMode.GREGORIAN_PRIMARY)))
            }
        }
        val report = StringBuilder()
        report.append("Every day · $label · pane ${paneW} dp · font ${ctx.resources.configuration.fontScale} · ${all.first()} to ${all.last()}\n\n")
        val problems = ArrayList<String>()

        rule.setContent {
            AppTheme(settings) {
                // Scrolls, so every card gets its full height even when they do not all fit on the screen.
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    for (d in days) Box(Modifier.width(paneW.dp)) {
                        DaySheet(settings, d, d, emptyList(), onAgenda = {}, onEvent = {}, scroll = false)
                    }
                }
            }
        }

        for (c in configs) {
            var checked = 0
            var twoLines = 0
            var shortNames = 0
            var widest: Pair<LocalDate, Float>? = null
            val failed = ArrayList<Pair<LocalDate, LayoutCheck.Issue>>()
            // A handful of days at a time: all of them are laid out (a plain column), so each title can be read.
            for (chunk in all.chunked(8)) {
                rule.runOnIdle { settings = c.s; days = chunk }
                rule.waitForIdle()
                val found = titles()
                for (d in chunk) {
                    val title = c.s.dayHeader(d)
                    val shown = title.forms.firstOrNull { it in found }
                    val t = shown?.let { found[it] }
                    if (t == null) { problems += "${c.name} · $d · title not found «${title.line}»"; continue }
                    checked++
                    if (t.first.lineCount > 1) twoLines++
                    if (shown != title.line && title.short != title.date) shortNames++
                    val w = t.first.size.width.toFloat() * t.first.lineCount
                    if (widest == null || w > widest.second) widest = d to w
                    LayoutCheck.textIssues(t.first, t.first.layoutInput.text.text, t.second, resolver)
                        // A title shortened with «…» has lost part of the date: that fails here too.
                        .filter { it.fails || it.kind == "shortened" }
                        .forEach { failed += d to it }
                }
            }
            // A cut found from the layout counts only when the picture of that day shows the letters cut.
            for ((d, issue) in failed.distinctBy { it.first to it.second.kind }) {
                val confirmed = if (issue.kind == "cut-horizontal" || issue.kind == "cut-vertical") {
                    val (pic, rect) = alone(c, d) ?: (null to null)
                    val cut = pic != null && rect != null && issue.sides.any { LayoutCheck.inkAtEdge(pic, rect, it) }
                    if (cut && pic != null && rect != null) save("fail-${c.name}-$d", pic, rect)
                    cut
                } else true
                if (confirmed) problems += "${c.name} · $d · $issue"
            }
            widest?.let { (d, _) -> alone(c, d)?.let { (pic, rect) -> save("longest-${c.name}", pic, rect, red = false) } }
            report.append("${c.name}: $checked days, $shortNames with the short month name, $twoLines on more lines, longest on ${widest?.first}\n")
        }

        report.append("\nProblems: ${problems.size}\n")
        problems.forEach { report.append("  ✗ ").append(it).append('\n') }
        report.append("\nTook ${(System.currentTimeMillis() - t0) / 1000} s\n")
        File(out, "report.txt").writeText(report.toString())
        if (problems.isNotEmpty()) fail("$label every day: ${problems.size} problems.\n" + problems.take(15).joinToString("\n"))
    }

    private val resolver by lazy { androidx.compose.ui.text.font.createFontFamilyResolver(ctx) }

    /** Every text on screen with its layout and its box (in the root's coordinates). */
    private fun titles(): Map<String, Pair<TextLayoutResult, RectF>> {
        val nodes = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
        val map = HashMap<String, Pair<TextLayoutResult, RectF>>()
        rule.runOnIdle {
            for (n in nodes) {
                val list = ArrayList<TextLayoutResult>()
                runCatching { n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(list) }
                val r = list.firstOrNull() ?: continue
                val b = n.boundsInRoot
                map[r.layoutInput.text.text] = r to RectF(b.left, b.top, b.right, b.bottom)
            }
        }
        return map
    }

    /** One day's card drawn alone: its picture and where its title is. */
    private fun alone(c: Config, d: LocalDate): Pair<Bitmap, RectF>? {
        rule.runOnIdle { settings = c.s; days = listOf(d) }
        rule.waitForIdle()
        val found = titles()
        val rect = c.s.dayHeader(d).forms.firstNotNullOfOrNull { found[it] }?.second ?: return null
        val pic = runCatching { rule.onRoot().captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false) }.getOrNull() ?: return null
        return pic to rect
    }

    private fun save(name: String, pic: Bitmap, rect: RectF, red: Boolean = true) {
        val copy = pic.copy(Bitmap.Config.ARGB_8888, true)
        val paint = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = if (red) 0xFFE53935.toInt() else 0xFF1E88E5.toInt() }
        Canvas(copy).drawRect(rect, paint)
        File(out, "$name.png").outputStream().use { copy.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
}
