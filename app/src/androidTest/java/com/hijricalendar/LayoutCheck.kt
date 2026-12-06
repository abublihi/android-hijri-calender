package com.hijricalendar

import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import kotlin.math.max
import kotlin.math.min

/**
 * Finds text that a person would see cut or covered, on any screen of the app (Compose) or in a widget
 * (the views a launcher builds from RemoteViews).
 *
 * Problems that fail a run:
 * - `cut-vertical`: the line is taller than its box, so the top or bottom of the letters is cut
 *   (the Gregorian numbers under the day numbers, band labels).
 * - `cut-horizontal`: the text is wider than its box and was cut with no «…».
 * - `text-dropped`: lines that did not fit were dropped with no «…».
 * - `word-split`: a line break inside a word (the sky card that showed «يغيب في» one letter per line).
 * - `overlap`: two texts drawn over each other.
 *
 * `shortened` (cut with «…») is listed in the report but does not fail: some labels shorten on purpose.
 */
object LayoutCheck {
    data class Issue(val kind: String, val text: String, val rect: RectF, val detail: String = "") {
        val fails get() = kind != "shortened"
        override fun toString() = "$kind: «${text.take(60)}» ${detail.ifEmpty { "" }} at [${rect.left.toInt()},${rect.top.toInt()} ${rect.width().toInt()}×${rect.height().toInt()}]".trim()
    }

    // ---------------------------------------------------------------- Compose

    /** Checks every text in every window of the Compose UI that is on screen now. */
    fun compose(rule: ComposeTestRule, screenW: Float, screenH: Float): List<Issue> {
        val roots = runCatching { rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes() }.getOrDefault(emptyList())
        val issues = ArrayList<Issue>()
        for (root in roots) {
            val texts = ArrayList<SemanticsNode>()
            collectTexts(root, texts)
            val visible = texts.filter { n ->
                val b = n.boundsInWindow
                b.width >= 1f && b.height >= 1f && b.right > 0f && b.bottom > 0f && b.left < screenW && b.top < screenH
            }
            // Text layout results are read on the UI thread.
            val layouts = HashMap<Int, TextLayoutResult>()
            rule.runOnIdle {
                for (n in visible) {
                    val out = ArrayList<TextLayoutResult>()
                    runCatching { n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out) }
                    out.firstOrNull()?.let { layouts[n.id] = it }
                }
            }
            val placed = ArrayList<Pair<String, RectF>>()
            for (n in visible) {
                val r = layouts[n.id] ?: continue
                val text = r.layoutInput.text.text
                if (text.isBlank()) continue
                val b = n.boundsInWindow
                val rect = RectF(b.left, b.top, b.right, b.bottom)
                issues += textIssues(r, text, rect)
                placed += text to rect
            }
            issues += overlaps(placed)
        }
        return issues
    }

    private fun collectTexts(n: SemanticsNode, out: MutableList<SemanticsNode>) {
        if (n.config.getOrNull(SemanticsProperties.Text) != null && n.config.getOrNull(SemanticsActions.GetTextLayoutResult) != null) out += n
        n.children.forEach { collectTexts(it, out) }
    }

    private fun textIssues(r: TextLayoutResult, text: String, rect: RectF): List<Issue> {
        val out = ArrayList<Issue>()
        val density = r.layoutInput.density
        val fs = r.layoutInput.style.fontSize
        val fontPx = with(density) { (if (fs == TextUnit.Unspecified) 14f else fs.value) * fontScale * this.density }
        val lines = r.lineCount
        val ellipsized = (0 until lines).any { r.isLineEllipsized(it) }
        if (ellipsized) out += Issue("shortened", text, rect)

        // Taller than the box by more than a quarter of the font size: letters are cut, not only empty line space.
        val overH = r.multiParagraph.height - r.size.height
        if (overH > max(2f, fontPx * 0.25f)) out += Issue("cut-vertical", text, rect, "needs ${overH.toInt()}px more height")

        val widest = (0 until lines).maxOfOrNull { r.getLineRight(it) - r.getLineLeft(it) } ?: 0f
        if (!ellipsized && widest - r.size.width > 1.5f) out += Issue("cut-horizontal", text, rect, "needs ${(widest - r.size.width).toInt()}px more width")

        if (!ellipsized && r.multiParagraph.didExceedMaxLines) out += Issue("text-dropped", text, rect, "more lines than allowed")

        out += splitWords(text, (0 until lines - 1).map { r.getLineEnd(it) }, rect)
        return out
    }

    private fun splitWords(text: String, lineEnds: List<Int>, rect: RectF): List<Issue> {
        val e = lineEnds.firstOrNull { it in 1 until text.length && text[it - 1].isLetterOrDigit() && text[it].isLetterOrDigit() }
            ?: return emptyList()
        return listOf(Issue("word-split", text, rect, "line breaks inside «${text.substring(max(0, e - 6), min(text.length, e + 6))}»"))
    }

    /** Two texts overlap when they share more than a third of the smaller one's area. */
    private fun overlaps(placed: List<Pair<String, RectF>>): List<Issue> {
        val out = ArrayList<Issue>()
        for (i in placed.indices) for (j in i + 1 until placed.size) {
            val (ta, a) = placed[i]
            val (tb, b) = placed[j]
            val x = RectF()
            if (!x.setIntersect(a, b)) continue
            val smaller = min(a.width() * a.height(), b.width() * b.height())
            if (smaller > 0f && x.width() * x.height() > smaller / 3f) {
                out += Issue("overlap", "$ta ⟷ $tb", x)
            }
        }
        return out
    }

    // ---------------------------------------------------------------- Views (widgets)

    /** Checks every TextView under [root], which must be measured and laid out. */
    fun views(root: View): List<Issue> {
        val issues = ArrayList<Issue>()
        val placed = ArrayList<Pair<String, RectF>>()
        walk(root, root, issues, placed)
        issues += overlaps(placed)
        return issues
    }

    private fun walk(v: View, root: View, issues: MutableList<Issue>, placed: MutableList<Pair<String, RectF>>) {
        if (v.visibility != View.VISIBLE || v.width <= 0 || v.height <= 0) return
        if (v is TextView) checkTextView(v, root, issues, placed)
        if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i), root, issues, placed)
    }

    private fun checkTextView(tv: TextView, root: View, issues: MutableList<Issue>, placed: MutableList<Pair<String, RectF>>) {
        val layout = tv.layout ?: return
        val text = tv.text?.toString().orEmpty()
        if (text.isBlank()) return

        // The TextView's place in the root, and the part of it its parents leave visible.
        var ox = 0f; var oy = 0f
        val visible = RectF(0f, 0f, tv.width.toFloat(), tv.height.toFloat())
        var cur: View = tv
        while (cur !== root) {
            ox += cur.left - cur.scrollX; oy += cur.top - cur.scrollY
            val p = cur.parent as? View ?: break
            visible.offset((cur.left - cur.scrollX).toFloat(), (cur.top - cur.scrollY).toFloat())
            if (!visible.intersect(0f, 0f, p.width.toFloat(), p.height.toFloat())) { visible.setEmpty(); break }
            cur = p
        }
        if (visible.isEmpty) return
        val box = RectF(ox, oy, ox + tv.width, oy + tv.height)

        val ellipsized = (0 until layout.lineCount).any { layout.getEllipsisCount(it) > 0 }
        if (ellipsized) issues += Issue("shortened", text, box)

        // The ink of each line (not the font's line box), in root coordinates.
        val ink = RectF()
        val bounds = Rect()
        val lt = layout.text
        for (i in 0 until layout.lineCount) {
            val s = layout.getLineStart(i)
            val e = layout.getLineVisibleEnd(i)
            if (e <= s) continue
            tv.paint.getTextBounds(lt, s, e, bounds)
            if (bounds.isEmpty) continue
            val base = oy + tv.totalPaddingTop + layout.getLineBaseline(i)
            val left = ox + tv.totalPaddingLeft + layout.getLineLeft(i)
            val right = ox + tv.totalPaddingLeft + layout.getLineRight(i)
            val line = RectF(left, base + bounds.top, right, base + bounds.bottom)
            if (ink.isEmpty) ink.set(line) else ink.union(line)
        }
        if (ink.isEmpty) return
        val tol = 1.5f
        if (ink.top < visible.top - tol || ink.bottom > visible.bottom + tol) {
            issues += Issue("cut-vertical", text, box, "letters reach ${(max(visible.top - ink.top, ink.bottom - visible.bottom)).toInt()}px outside")
        }
        if (!ellipsized && (ink.left < visible.left - tol || ink.right > visible.right + tol)) {
            issues += Issue("cut-horizontal", text, box, "letters reach ${(max(visible.left - ink.left, ink.right - visible.right)).toInt()}px outside")
        }
        issues += splitWords(text, (0 until layout.lineCount - 1).map { layout.getLineEnd(it) }, box)
        placed += text to RectF(ink).apply { intersect(visible) }
    }
}
