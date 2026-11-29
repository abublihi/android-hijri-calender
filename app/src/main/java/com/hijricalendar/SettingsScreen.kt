@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hijricalendar

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Surface
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 22.dp, bottom = 8.dp),
    )
}

/** Rounded container that groups the rows of one section. */
@Composable
private fun Group(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { content() }
    }
}

@Composable
private fun Choice(label: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { i, o ->
                FilterChip(selected = i == selected, onClick = { onSelect(i) }, label = { Text(o) })
            }
        }
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel, s: Settings) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val n = vm.exportTo(uri)
            val msg = if (n >= 0) s.t("Backed up $n events", "تم حفظ ${s.num(n)} حدث") else s.t("Backup failed", "فشل النسخ الاحتياطي")
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = vm.importFrom(uri)
            val msg = if (n >= 0) s.t("Restored $n events", "تمت استعادة ${s.num(n)} حدث") else s.t("Restore failed", "فشلت الاستعادة")
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // ---- live preview
        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Column(Modifier.padding(16.dp)) {
                val today = LocalDate.now()
                Text(s.t("Preview", "معاينة"), style = MaterialTheme.typography.labelSmall)
                Text(s.fullDate(today), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                s.secondaryText(today)?.let { Text(it) }
                Text(s.num(1234567890))
            }
        }

        Section(s.t("Calendar", "التقويم"))
        Group {
        Choice(
            s.t("Calendar mode", "نمط التقويم"),
            listOf(s.t("Hijri primary", "هجري أساسي"), s.t("Hijri only", "هجري فقط"), s.t("Gregorian primary", "ميلادي أساسي")),
            s.mode.ordinal,
        ) { vm.put(K.mode, CalMode.entries[it].name) }
        Toggle(s.t("Show secondary date", "إظهار التاريخ الثانوي"), s.showSecondary) { vm.put(K.showSecondary, it) }
        Choice(
            s.t("Hijri method", "طريقة الحساب الهجري"),
            listOf(s.t("Umm al-Qura", "أم القرى"), s.t("Tabular", "الحسابي"), s.t("Astronomical", "الفلكي")),
            s.method.ordinal,
        ) { vm.put(K.method, HijriMethod.entries[it].name) }
        Choice(
            s.t("Hijri day adjustment", "تعديل اليوم الهجري"),
            (-2..2).map { if (it > 0) "+${s.num(it)}" else if (it < 0) "−${s.num(-it)}" else s.num(0) },
            s.adjust + 2,
        ) { vm.put(K.adjust, it - 2) }
        Choice(
            s.t("Week starts on", "بداية الأسبوع"),
            listOf(s.t("Saturday", "السبت"), s.t("Sunday", "الأحد"), s.t("Monday", "الاثنين")),
            when (s.weekStart) { 6 -> 0; 7 -> 1; else -> 2 },
        ) { vm.put(K.weekStart, intArrayOf(6, 7, 1)[it]) }
        Choice(
            s.t("Weekend", "عطلة نهاية الأسبوع"),
            listOf(s.t("Fri–Sat", "الجمعة–السبت"), s.t("Sat–Sun", "السبت–الأحد")),
            s.weekend,
        ) { vm.put(K.weekend, it) }
        Toggle(s.t("Islamic occasions", "المناسبات الإسلامية"), s.occasions) { vm.put(K.occasions, it) }
        Toggle(s.t("Mawlid", "المولد النبوي"), s.mawlid) { vm.put(K.mawlid, it) }
        Toggle(s.t("White days (13–15)", "الأيام البيض (١٣–١٥)"), s.whiteDays) { vm.put(K.whiteDays, it) }
        Choice(
            s.t("Opens on", "شاشة البداية"),
            listOf(s.t("Year overview", "نظرة على السنة"), s.t("Month", "الشهر"), s.t("Agenda", "جدول الأعمال")),
            s.landing,
        ) { vm.put(K.landing, it) }
        Toggle(
            s.t("Show other calendar under the title", "إظهار التقويم الآخر تحت العنوان"),
            s.titleSub,
        ) { vm.put(K.titleSub, it) }
        Choice(
            s.t("Year overview markers", "علامات نظرة السنة"),
            listOf(s.t("Dots", "نقاط"), s.t("Heat map", "خريطة حرارية"), s.t("None", "بدون")),
            s.markers,
        ) { vm.put(K.markers, it) }
        }
        Section(s.t("Appearance", "المظهر"))
        Group {
        Choice(
            s.t("Language", "اللغة"),
            listOf("العربية", "English"),
            if (s.arabic) 0 else 1,
        ) { vm.put(K.arabic, it == 0) }
        Choice(
            s.t("Theme", "السمة"),
            listOf(s.t("System", "النظام"), s.t("Light", "فاتح"), s.t("Dark", "داكن")),
            s.theme,
        ) { vm.put(K.theme, it) }
        Toggle(s.t("Pure black dark mode", "الوضع الداكن الأسود"), s.amoled) { vm.put(K.amoled, it) }
        Choice(
            s.t("Accent color", "اللون الرئيسي"),
            listOf(
                s.t("Green", "أخضر"), s.t("Blue", "أزرق"), s.t("Purple", "بنفسجي"),
                s.t("Orange", "برتقالي"), s.t("Pink", "وردي"), s.t("Dynamic (Android 12+)", "ديناميكي (أندرويد ١٢+)"),
            ),
            s.accent,
        ) { vm.put(K.accent, it) }
        Choice(
            s.t("Font", "الخط"),
            listOf(s.t("Default", "الافتراضي"), "Sans", "Serif", "Mono", "Cursive"),
            s.fontFamily,
        ) { vm.put(K.fontFamily, it) }
        Column(Modifier.padding(vertical = 4.dp)) {
            Text(s.t("Text size", "حجم النص") + ": " + s.num((s.fontScale * 100).toInt()) + "%")
            Slider(
                value = s.fontScale,
                onValueChange = { vm.put(K.fontScale, (Math.round(it * 10f) / 10f)) },
                valueRange = 0.8f..1.6f,
                steps = 7,
            )
        }
        Choice(
            s.t("Digits", "الأرقام"),
            listOf(s.t("Auto", "تلقائي"), "1 2 3", "١ ٢ ٣"),
            s.digits,
        ) { vm.put(K.digits, it) }
        }
        Section(s.t("Reminders", "التذكيرات"))
        Group {
            var pick by remember { mutableStateOf(false) }
            val defaults = s.defaultReminders.split(',').mapNotNull { it.toIntOrNull() }.sorted()
            Text(s.t("Default reminders", "التذكيرات الافتراضية"))
            Text(
                s.t("Added to every new event. Choose as many as you like.", "تُضاف إلى كل حدث جديد. اختر ما تشاء."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                defaults.forEach { m -> FilterChip(selected = true, onClick = { pick = true }, label = { Text(s.reminderLabel(m, false)) }) }
                AssistChip(onClick = { pick = true }, label = { Text(if (defaults.isEmpty()) s.t("None — tap to add", "بدون — اضغط للإضافة") else s.t("Edit", "تعديل")) })
            }
            if (pick) {
                ReminderPicker(
                    s, false, defaults,
                    onDone = { vm.put(K.defaultReminders, it.toReminderString()); pick = false },
                    onCancel = { pick = false },
                )
            }
        }

        Section(s.t("Backup and restore", "النسخ الاحتياطي والاستعادة"))
        Group {
        Text(
            s.t(
                "Saves all your events to a file you choose (for example in Google Drive or on the phone). Restoring replaces the events on this device.",
                "يحفظ كل أحداثك في ملف تختاره (مثلاً في Google Drive أو على الهاتف). الاستعادة تستبدل الأحداث الموجودة على هذا الجهاز."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { exporter.launch("hijri-calendar-backup.json") }) { Text(s.t("Back up now", "نسخ احتياطي الآن")) }
            OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "text/*", "*/*")) }) {
                Text(s.t("Restore", "استعادة"))
            }
        }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text(
            s.t("Hijri Calendar 0.1.0", "التقويم الهجري 0.1.0"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
