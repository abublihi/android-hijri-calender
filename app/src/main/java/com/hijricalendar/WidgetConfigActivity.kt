package com.hijricalendar

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

private val ACCENT_CHOICES = listOf(Color(0xFF0E7C66), Color(0xFF1E6FEB), Color(0xFFD35400), Color(0xFFC2185B))
private val BG_CHOICES = listOf(0xFFFFFFFF, 0xFF1B2622, 0xFF000000, 0xFF14213D).map { Color(it) }

/** Shown when a widget is added (and when it is reconfigured): each widget type offers only the options that apply to it. */
@OptIn(ExperimentalLayoutApi::class)
class WidgetConfigActivity : ComponentActivity() {
    private var wid = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wid = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid) ?: wid
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid))
        if (wid == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val cls = AppWidgetManager.getInstance(this).getAppWidgetInfo(wid)?.provider?.className.orEmpty()
        val kind = when {
            cls.endsWith("StripReceiver") -> "strip"
            cls.endsWith("TodayReceiver") -> "today"
            cls.endsWith("NextReceiver") -> "next"
            cls.endsWith("AgendaReceiver") -> "agenda"
            cls.endsWith("MoonReceiver") -> "moon"
            cls.endsWith("SeasonReceiver") -> "season"
            else -> "month"
        }
        val defaultAction = when (kind) { "agenda", "month" -> 1; "next", "season" -> 0; else -> 2 }
        lifecycleScope.launch {
            val s = loadSettings(applicationContext)
            setContent {
                var c by remember { mutableStateOf(WidgetCfg.load(this@WidgetConfigActivity, wid).let { if (it.action < 0) it.copy(action = defaultAction) else it }) }
                val showLabel = kind in listOf("strip", "today", "month", "moon")
                val showEvents = kind in listOf("today", "next", "agenda", "month")
                val showAction = kind != "moon"
                AppTheme(s) {
                    Surface(color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
                        Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                when (kind) {
                                    "strip" -> s.t("Date strip", "شريط التاريخ")
                                    "today" -> s.t("Today", "اليوم")
                                    "next" -> s.t("Next event", "الحدث القادم")
                                    "agenda" -> s.t("Agenda", "الأجندة")
                                    "moon" -> s.t("Moon phase", "أطوار القمر")
                                    "season" -> s.t("Season", "الموسم")
                                    else -> s.t("Month", "الشهر")
                                },
                                style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Text(
                                s.t(
                                    "Holidays, school, occasions, the other calendar, the season and the star follow the app's settings.",
                                    "العطل والدراسة والمناسبات والتقويم الثاني والموسم والنوء تتبع إعدادات التطبيق.",
                                ),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            if (showLabel || showEvents) Group {
                                if (showLabel) PickRow(
                                    null,
                                    if (kind == "strip") s.t("Date format", "شكل التاريخ") else s.t("Month label", "عرض الشهر"),
                                    if (kind == "strip") listOf(s.t("Day, month name and number", "اليوم واسم الشهر ورقمه"), s.t("Numbers only (20/6/1448)", "أرقام فقط (٢٠/٦/١٤٤٨)"), s.t("Day and month name", "اليوم واسم الشهر"))
                                    else listOf(s.t("Number and name", "رقم مع اسم الشهر"), s.t("Number only", "رقم فقط"), s.t("Name only", "اسم الشهر فقط")),
                                    c.label, s,
                                ) { c = c.copy(label = it) }
                                if (showEvents) SwitchRow(null, s.t("My events", "أحداثي"), null, c.events) { c = c.copy(events = it) }
                                // What the date strip shows beside the date (design: StripSettings). Auto first: it is the default.
                                if (kind == "strip") PickRow(
                                    null, s.t("Beside the date", "يسار الشريط"),
                                    listOf(
                                        s.t("Auto: next event today, else the next occasion", "تلقائي: الحدث التالي اليوم، وإلا أقرب مناسبة"),
                                        s.t("The season", "الموسم"),
                                        s.t("Countdown to the next occasion", "العد التنازلي لأقرب مناسبة"),
                                        s.t("Nothing", "بدون"),
                                    ),
                                    c.side.coerceIn(0, 3), s,
                                ) { c = c.copy(side = it) }
                            }
                            if (showAction) Group {
                                PickRow(
                                    null, s.t("Corner button", "الزر في الزاوية"),
                                    listOf(s.t("None", "بدون"), s.t("+ New event", "+ حدث جديد"), s.t("🌙 Moon phase", "🌙 طور القمر")),
                                    c.action.coerceIn(0, 2), s,
                                ) { c = c.copy(action = it) }
                            }
                            val sysOk = android.os.Build.VERSION.SDK_INT >= 31
                            var pick by remember { mutableStateOf<String?>(null) }
                            val dark = tones().dark
                            val appBg = if (dark) Color(0xFF161C19) else Color.White
                            val appAccent = MaterialTheme.colorScheme.primary
                            // Colours on one row each, small dots at the end (like the app's «اللون»).
                            Group {
                                DRow(null, s.t("Background", "الخلفية"), trailing = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Dot(appBg, c.bg == 0, Ic.moon, appAccent) { c = c.copy(bg = 0) }
                                        if (sysOk) Dot(null, c.bg == 1, null, null, gradient = true) { c = c.copy(bg = 1) }
                                        BG_CHOICES.forEach { col -> Dot(col, c.bg == col.toArgb(), null, null) { c = c.copy(bg = col.toArgb()) } }
                                        val customBg = c.bg != 0 && c.bg != 1 && BG_CHOICES.none { it.toArgb() == c.bg }
                                        Dot(if (customBg) Color(c.bg) else null, customBg, if (customBg) null else Ic.plus, null) { pick = "bg" }
                                    }
                                })
                                DRow(null, if (showAction) s.t("Accent and button", "التمييز والزر") else s.t("Accent", "التمييز"), trailing = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Dot(appAccent, c.accent == 0, Ic.moon, Color.White) { c = c.copy(accent = 0) }
                                        if (sysOk) Dot(null, c.accent == 1, null, null, gradient = true) { c = c.copy(accent = 1) }
                                        ACCENT_CHOICES.forEach { col -> Dot(col, c.accent == col.toArgb(), null, null) { c = c.copy(accent = col.toArgb()) } }
                                        val customAcc = c.accent != 0 && c.accent != 1 && ACCENT_CHOICES.none { it.toArgb() == c.accent }
                                        Dot(if (customAcc) Color(c.accent) else null, customAcc, if (customAcc) null else Ic.plus, null) { pick = "accent" }
                                    }
                                })
                                DRow(null, s.t("Background opacity", "شفافية الخلفية"), value = s.num(c.opacity) + s.t("%", "٪"))
                                Slider(
                                    c.opacity.toFloat(), { c = c.copy(opacity = it.toInt()) }, valueRange = 20f..100f,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                                )
                            }
                            Text(
                                s.t(
                                    "The crescent is the app's colours, the gradient follows your phone (Android 12 and up), and + picks any colour.",
                                    "الهلال ألوان التطبيق، والمتدرّج ألوان هاتفك (أندرويد ١٢ فما فوق)، و+ لون من اختيارك.",
                                ),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            pick?.let { which ->
                                val cur = if (which == "bg") c.bg else c.accent
                                ColorDialog(
                                    s, if (cur != 0 && cur != 1) Color(cur) else Color(0xFF0E7C66),
                                    onPick = { col -> c = if (which == "bg") c.copy(bg = col.toArgb()) else c.copy(accent = col.toArgb()); pick = null },
                                    onDismiss = { pick = null },
                                )
                            }
                            Button(
                                onClick = {
                                    WidgetCfg.save(this@WidgetConfigActivity, wid, c)
                                    lifecycleScope.launch {
                                        WidgetUpdater.refreshKind(applicationContext, wid)
                                        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid))
                                        finish()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            ) { Text(s.t("Done", "تم")) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A small colour choice (26 dp). [icon] marks the special ones: the crescent for the app's colours, + for a
 * colour of your own; [gradient] is the phone's colours. The chosen one gets a ring.
 */
@Composable
private fun Dot(
    color: Color?, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector?, iconTint: Color?,
    gradient: Boolean = false, onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(26.dp).clip(CircleShape)
            .border(BorderStroke(2.dp, if (selected) cs.primary else Color.Transparent), CircleShape)
            .padding(if (selected) 3.dp else 0.dp).clip(CircleShape)
            .then(
                if (gradient) Modifier.background(androidx.compose.ui.graphics.Brush.sweepGradient(listOf(ACCENTS[0], ACCENTS[1], ACCENTS[2], ACCENTS[4], ACCENTS[3], ACCENTS[0])))
                else Modifier.background(color ?: cs.surfaceVariant),
            )
            .border(BorderStroke(1.dp, cs.outlineVariant), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = iconTint ?: cs.onSurfaceVariant, modifier = Modifier.size(13.dp))
        else if (selected && !gradient) Icon(Ic.check, contentDescription = null, tint = if ((color ?: Color.Black).luminanceOk()) Color.Black else Color.White, modifier = Modifier.size(13.dp))
    }
}

private fun Color.luminanceOk() = this.luminance() > 0.5f

/** Pick any color: hue, saturation and brightness. */
@Composable
private fun ColorDialog(s: Settings, initial: Color, onPick: (Color) -> Unit, onDismiss: () -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toArgb(), it) } }
    var h by remember { mutableStateOf(hsv[0]) }
    var sat by remember { mutableStateOf(hsv[1]) }
    var v by remember { mutableStateOf(hsv[2]) }
    val col = Color.hsv(h, sat, v)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.t("Custom color", "لون مخصص")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.fillMaxWidth().height(48.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(col))
                Text(s.t("Color", "اللون"))
                Slider(h, { h = it }, valueRange = 0f..360f)
                Text(s.t("Saturation", "التشبع"))
                Slider(sat, { sat = it })
                Text(s.t("Brightness", "السطوع"))
                Slider(v, { v = it })
            }
        },
        confirmButton = { TextButton(onClick = { onPick(col) }) { Text(s.t("OK", "موافق")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.t("Cancel", "إلغاء")) } },
    )
}
