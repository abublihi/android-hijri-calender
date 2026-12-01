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

private val ACCENT_CHOICES = ACCENTS + listOf(Color(0xFF2E7D32), Color(0xFFC62828), Color(0xFF00838F), Color(0xFFF9A825), Color(0xFF455A64))
private val BG_CHOICES = listOf(0xFFFFFFFF, 0xFFEDE7DC, 0xFF1B2622, 0xFF000000, 0xFF0E3B30, 0xFF14213D, 0xFF4A1525, 0xFF3B2A5A).map { Color(it) }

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
            else -> "month"
        }
        val defaultAction = if (kind == "strip" || kind == "agenda") 1 else 0
        lifecycleScope.launch {
            val s = loadSettings(applicationContext)
            setContent {
                var c by remember { mutableStateOf(WidgetCfg.load(this@WidgetConfigActivity, wid).let { if (it.action < 0) it.copy(action = defaultAction) else it }) }
                val showLabel = kind in listOf("strip", "today", "month")
                val showGreg = kind in listOf("strip", "today", "month", "moon")
                val showHolidays = kind in listOf("today", "agenda", "month")
                val showEvents = kind in listOf("today", "next", "agenda", "month")
                val showAction = kind != "month" && kind != "moon"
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
                                    else -> s.t("Month", "الشهر")
                                },
                                style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            if (showLabel || showGreg || showHolidays || showEvents) Group {
                                if (showLabel) PickRow(
                                    null,
                                    if (kind == "strip") s.t("Date format", "شكل التاريخ") else s.t("Month label", "عرض الشهر"),
                                    if (kind == "strip") listOf(s.t("Day, month name and number", "اليوم واسم الشهر ورقمه"), s.t("Numbers only (20/6/1448)", "أرقام فقط (٢٠/٦/١٤٤٨)"), s.t("Day and month name", "اليوم واسم الشهر"))
                                    else listOf(s.t("Number and name", "رقم مع اسم الشهر"), s.t("Number only", "رقم فقط"), s.t("Name only", "اسم الشهر فقط")),
                                    c.label, s,
                                ) { c = c.copy(label = it) }
                                if (showGreg) SwitchRow(null, s.t("Second calendar", "التقويم الثاني"), null, c.greg) { c = c.copy(greg = it) }
                                if (showHolidays) SwitchRow(null, s.t("Occasions and holidays", "المناسبات والعطل"), null, c.holidays) { c = c.copy(holidays = it) }
                                if (showEvents) SwitchRow(null, s.t("My events", "أحداثي"), null, c.events) { c = c.copy(events = it) }
                            }
                            if (showAction) Group {
                                PickRow(
                                    null, s.t("Corner button", "الزر في الزاوية"),
                                    listOf(s.t("None", "بدون"), s.t("+ New event", "+ حدث جديد"), s.t("🌙 Moon phase", "🌙 طور القمر")),
                                    c.action.coerceIn(0, 2), s,
                                ) { c = c.copy(action = it) }
                            }
                            Group {
                                PickRow(null, s.t("Text size", "حجم الخط"), listOf(s.t("Small", "صغير"), s.t("Normal", "عادي"), s.t("Large", "كبير")), c.textSize, s) { c = c.copy(textSize = it) }
                                if (c.bg == 0) PickRow(null, s.t("Theme", "المظهر"), listOf(s.t("System", "النظام"), s.t("Light", "فاتح"), s.t("Dark", "داكن")), c.theme, s) { c = c.copy(theme = it) }
                            }
                            val sysOk = android.os.Build.VERSION.SDK_INT >= 31
                            var pick by remember { mutableStateOf<String?>(null) }
                            Text(s.t("Background color", "لون الخلفية"), Modifier.padding(horizontal = 20.dp))
                            FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Swatch(null, c.bg == 0, s.t("Auto", "تلقائي")) { c = c.copy(bg = 0) }
                                if (sysOk) Swatch(null, c.bg == 1, s.t("System", "النظام")) { c = c.copy(bg = 1) }
                                BG_CHOICES.forEach { col -> Swatch(col, c.bg == col.toArgb(), null) { c = c.copy(bg = col.toArgb()) } }
                                val customBg = c.bg != 0 && c.bg != 1 && BG_CHOICES.none { it.toArgb() == c.bg }
                                Swatch(if (customBg) Color(c.bg) else null, customBg, if (customBg) null else s.t("Custom", "مخصص")) { pick = "bg" }
                            }
                            Text(s.t("Accent color", "لون التمييز") + if (showAction) s.t(" and button", " والزر") else "", Modifier.padding(horizontal = 20.dp))
                            FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Swatch(ACCENTS[s.accent.coerceIn(0, ACCENTS.lastIndex)], c.accent == 0, null) { c = c.copy(accent = 0) }
                                if (sysOk) Swatch(null, c.accent == 1, s.t("System", "النظام")) { c = c.copy(accent = 1) }
                                ACCENT_CHOICES.forEach { col -> Swatch(col, c.accent == col.toArgb(), null) { c = c.copy(accent = col.toArgb()) } }
                                val customAcc = c.accent != 0 && c.accent != 1 && ACCENT_CHOICES.none { it.toArgb() == c.accent }
                                Swatch(if (customAcc) Color(c.accent) else null, customAcc, if (customAcc) null else s.t("Custom", "مخصص")) { pick = "accent" }
                            }
                            Text(
                                s.t("First swatch = the app's color. System = your phone's wallpaper colors (Android 12+).", "أول لون = لون التطبيق. النظام = ألوان خلفية هاتفك (أندرويد ١٢ فما فوق)."),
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
                            Text(s.t("Background opacity: ${c.opacity}%", "شفافية الخلفية: ${s.num(c.opacity)}٪"), Modifier.padding(horizontal = 20.dp))
                            Slider(c.opacity.toFloat(), { c = c.copy(opacity = it.toInt()) }, valueRange = 20f..100f, modifier = Modifier.padding(horizontal = 20.dp))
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

@Composable
private fun Swatch(color: Color?, selected: Boolean, label: String?, onClick: () -> Unit) {
    val ring = MaterialTheme.colorScheme.outline
    Box(
        Modifier.size(46.dp).clip(CircleShape)
            .background(color ?: MaterialTheme.colorScheme.surfaceVariant)
            .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else ring), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (label != null) Text(label, fontSize = 10.sp, maxLines = 1)
        else if (selected) Text("✓", color = if ((color ?: Color.Black).luminanceOk()) Color.Black else Color.White)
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
