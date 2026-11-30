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
            else -> "month"
        }
        val defaultAction = if (kind == "strip" || kind == "agenda") 1 else 0
        lifecycleScope.launch {
            val s = loadSettings(applicationContext)
            setContent {
                var c by remember { mutableStateOf(WidgetCfg.load(this@WidgetConfigActivity, wid).let { if (it.action < 0) it.copy(action = defaultAction) else it }) }
                val showLabel = kind in listOf("strip", "today", "month")
                val showGreg = kind in listOf("strip", "today", "month")
                val showHolidays = kind in listOf("today", "agenda", "month")
                val showEvents = kind in listOf("today", "next", "agenda", "month")
                val showAction = kind != "month"
                AppTheme(s) {
                    Surface(color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
                        Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                when (kind) {
                                    "strip" -> s.t("Date strip", "شريط التاريخ")
                                    "today" -> s.t("Today", "اليوم")
                                    "next" -> s.t("Next event", "الحدث القادم")
                                    "agenda" -> s.t("Agenda", "الأجندة")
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
                                    listOf(s.t("None", "بدون"), s.t("+ New event", "+ حدث جديد"), s.t("📅 Open the calendar", "📅 فتح التقويم")),
                                    c.action.coerceIn(0, 2), s,
                                ) { c = c.copy(action = it) }
                            }
                            Group {
                                PickRow(null, s.t("Text size", "حجم الخط"), listOf(s.t("Small", "صغير"), s.t("Normal", "عادي"), s.t("Large", "كبير")), c.textSize, s) { c = c.copy(textSize = it) }
                                if (c.bg == 0) PickRow(null, s.t("Theme", "المظهر"), listOf(s.t("System", "النظام"), s.t("Light", "فاتح"), s.t("Dark", "داكن")), c.theme, s) { c = c.copy(theme = it) }
                            }
                            Text(s.t("Background color", "لون الخلفية"), Modifier.padding(horizontal = 20.dp))
                            FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Swatch(null, c.bg == 0, s.t("Auto", "تلقائي")) { c = c.copy(bg = 0) }
                                BG_CHOICES.forEach { col -> Swatch(col, c.bg == col.toArgb(), null) { c = c.copy(bg = col.toArgb()) } }
                            }
                            Text(s.t("Accent color", "لون التمييز") + if (showAction) s.t(" and button", " والزر") else "", Modifier.padding(horizontal = 20.dp))
                            FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ACCENT_CHOICES.forEach { col -> Swatch(col, c.accent == col.toArgb(), null) { c = c.copy(accent = col.toArgb()) } }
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
        Modifier.size(40.dp).clip(CircleShape)
            .background(color ?: MaterialTheme.colorScheme.surfaceVariant)
            .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else ring), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (label != null) Text(label, style = MaterialTheme.typography.labelSmall)
        else if (selected) Text("✓", color = if ((color ?: Color.Black).luminanceOk()) Color.Black else Color.White)
    }
}

private fun Color.luminanceOk() = this.luminance() > 0.5f
