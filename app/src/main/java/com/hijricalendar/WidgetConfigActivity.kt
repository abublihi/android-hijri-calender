package com.hijricalendar

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/** Shown when a widget is added: lets the user choose how that widget looks. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
class WidgetConfigActivity : ComponentActivity() {
    private var wid = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wid = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid) ?: wid
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid))
        if (wid == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        lifecycleScope.launch {
            val s = loadSettings(applicationContext)
            setContent {
                var c by remember { mutableStateOf(WidgetCfg.load(this@WidgetConfigActivity, wid)) }
                AppTheme(s) {
                    Surface(color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
                        Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(s.t("Widget settings", "إعدادات الودجت"), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = 20.dp))
                            Group {
                                PickRow(null, s.t("Month label", "عرض الشهر"),
                                    listOf(s.t("Number and name", "رقم مع اسم الشهر"), s.t("Number only", "رقم فقط"), s.t("Name only", "اسم الشهر فقط")),
                                    c.label, s) { c = c.copy(label = it) }
                                SwitchRow(null, s.t("Second calendar", "التقويم الثاني"), null, c.greg) { c = c.copy(greg = it) }
                                SwitchRow(null, s.t("Occasions and holidays", "المناسبات والعطل"), null, c.holidays) { c = c.copy(holidays = it) }
                                SwitchRow(null, s.t("My events", "أحداثي"), null, c.events) { c = c.copy(events = it) }
                            }
                            Group {
                                PickRow(null, s.t("Theme", "المظهر"), listOf(s.t("System", "النظام"), s.t("Light", "فاتح"), s.t("Dark", "داكن")), c.theme, s) { c = c.copy(theme = it) }
                                PickRow(null, s.t("Text size", "حجم الخط"), listOf(s.t("Small", "صغير"), s.t("Normal", "عادي"), s.t("Large", "كبير")), c.textSize, s) { c = c.copy(textSize = it) }
                            }
                            Text(s.t("Accent and + button color", "لون التمييز وزر +"), Modifier.padding(horizontal = 20.dp))
                            FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                (ACCENTS + listOf(Color(0xFF2E7D32), Color(0xFFC62828), Color(0xFF00838F), Color(0xFFF9A825), Color(0xFF455A64))).forEach { col ->
                                    val sel = c.accent == col.toArgb()
                                    Box(
                                        Modifier.size(40.dp).clip(CircleShape).background(col)
                                            .clickable { c = c.copy(accent = col.toArgb()) },
                                        contentAlignment = Alignment.Center,
                                    ) { if (sel) Text("✓", color = Color.White) }
                                }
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
