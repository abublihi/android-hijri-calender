@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hijricalendar

import android.widget.Toast
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.PaddingValues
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
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 6.dp),
    )
}

/** Rounded card holding the rows of one section; rows are separated by a thin gap like the design. */
@Composable
internal fun Group(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(26.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) { content() }
}

@Composable
internal fun Row56(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .background(cs.surfaceContainerLowest)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
internal fun SwitchRow(icon: ImageVector?, title: String, subtitle: String?, value: Boolean, onChange: (Boolean) -> Unit) {
    Row56(icon, title, subtitle, onClick = { onChange(!value) }) { Switch(checked = value, onCheckedChange = onChange) }
}

/** Shows the current value; tapping opens a list with radio buttons. */
@Composable
internal fun PickRow(icon: ImageVector?, title: String, options: List<String>, selected: Int, s: Settings, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row56(icon, title, options.getOrNull(selected), onClick = { open = true }) {
        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column {
                    options.forEachIndexed { i, o ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSelect(i); open = false },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = i == selected, onClick = { onSelect(i); open = false })
                            Text(o)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text(s.t("Close", "إغلاق")) } },
        )
    }
}

/** Short choices (2-3) shown as a segmented control on the row. */
@Composable
private fun SegRow(icon: ImageVector?, title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (icon != null) Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge)
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            options.forEachIndexed { i, o ->
                SegmentedButton(
                    selected = i == selected,
                    onClick = { onSelect(i) },
                    shape = SegmentedButtonDefaults.itemShape(i, options.size),
                ) { Text(o, maxLines = 1) }
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel, s: Settings) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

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

    val creator = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.linkFile(uri, writeNow = true)
    }
    val linker = rememberLauncherForActivityResult(PersistableOpenDocument()) { uri ->
        if (uri != null) vm.linkAndRestore(uri) { n ->
            android.widget.Toast.makeText(
                ctx, if (n >= 0) s.t("Restored $n events", "تمت استعادة ${s.num(n)} حدث") else s.t("Could not read that file", "تعذّرت قراءة الملف"),
                android.widget.Toast.LENGTH_LONG,
            ).show()
        }
    }
    val icsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.readIcs(uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(cs.surfaceContainer)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        // ---- live preview
        Column(
            Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(cs.surfaceContainerLowest)
                .padding(16.dp)
        ) {
            val today = LocalDate.now()
            Text(s.t("Preview", "معاينة"), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Text(s.fullDate(today), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, color = cs.primary)
            s.secondaryText(today)?.let { Text(it, color = cs.onSurfaceVariant) }
        }

        Section(s.t("Calendar", "التقويم"))
        Group {
            SegRow(
                Icons.Default.Home, s.t("Calendar mode", "نمط التقويم"),
                listOf(s.t("Hijri", "هجري"), s.t("Hijri only", "هجري فقط"), s.t("Gregorian", "ميلادي")),
                s.mode.ordinal,
            ) { vm.put(K.mode, CalMode.entries[it].name) }
            PickRow(
                Icons.Default.Settings, s.t("Hijri method", "طريقة الحساب الهجري"),
                listOf(s.t("Umm al-Qura", "أم القرى"), s.t("Tabular", "الحسابي"), s.t("Astronomical", "الفلكي")),
                s.method.ordinal, s,
            ) { vm.put(K.method, HijriMethod.entries[it].name) }
            Row56(Icons.Default.Add, s.t("Hijri day adjustment", "تعديل اليوم الهجري"), s.t("Shift all Hijri dates", "تحريك كل التواريخ الهجرية")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { if (s.adjust > -2) vm.put(K.adjust, s.adjust - 1) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp), shape = CircleShape) { Text("−") }
                    Text(
                        if (s.adjust > 0) "+${s.num(s.adjust)}" else if (s.adjust < 0) "−${s.num(-s.adjust)}" else s.num(0),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(36.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    OutlinedButton(onClick = { if (s.adjust < 2) vm.put(K.adjust, s.adjust + 1) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(40.dp), shape = CircleShape) { Text("+") }
                }
            }
            PickRow(
                Icons.Default.DateRange, s.t("Week starts on", "بداية الأسبوع"),
                listOf(s.t("Saturday", "السبت"), s.t("Sunday", "الأحد"), s.t("Monday", "الاثنين")),
                when (s.weekStart) { 6 -> 0; 7 -> 1; else -> 2 }, s,
            ) { vm.put(K.weekStart, intArrayOf(6, 7, 1)[it]) }
            PickRow(
                Icons.Default.DateRange, s.t("Weekend", "عطلة نهاية الأسبوع"),
                listOf(s.t("Fri–Sat", "الجمعة–السبت"), s.t("Sat–Sun", "السبت–الأحد"), s.t("Friday only", "الجمعة فقط"), s.t("Thu–Fri", "الخميس–الجمعة")),
                s.weekend, s,
            ) { vm.put(K.weekend, it) }
            SwitchRow(Icons.Default.DateRange, s.t("24-hour time", "نظام ٢٤ ساعة"), s.t("Off: 9:00 AM style", "عند الإيقاف: ٩:٠٠ ص"), s.hour24) { vm.put(K.hour24, it) }
            SwitchRow(Icons.Default.Info, s.t("Show secondary date", "إظهار التاريخ الثانوي"), s.t("The other calendar's day number", "رقم اليوم في التقويم الآخر"), s.showSecondary) { vm.put(K.showSecondary, it) }
            SwitchRow(Icons.Default.List, s.t("Show other calendar under the title", "إظهار التقويم الآخر تحت العنوان"), s.t("Small, beneath the month", "صغير تحت اسم الشهر"), s.titleSub) { vm.put(K.titleSub, it) }
            PickRow(
                Icons.Default.Home, s.t("Opens on", "شاشة البداية"),
                listOf(s.t("Year overview", "نظرة على السنة"), s.t("Month", "الشهر"), s.t("Agenda", "جدول الأعمال")),
                s.landing, s,
            ) { vm.put(K.landing, it) }
            PickRow(
                Icons.Default.Star, s.t("Year overview markers", "علامات نظرة السنة"),
                listOf(s.t("Dots", "نقاط"), s.t("Heat map", "خريطة حرارية"), s.t("None", "بدون")),
                s.markers, s,
            ) { vm.put(K.markers, it) }
            SwitchRow(Icons.Default.Star, s.t("Islamic occasions", "المناسبات الإسلامية"), null, s.occasions) { vm.put(K.occasions, it) }
            PickRow(
                Icons.Default.Star, s.t("Official holidays of", "العطل الرسمية لدولة"),
                COUNTRIES.map { s.t(it.second, it.first) },
                s.country, s,
            ) { vm.put(K.country, it) }
            if (s.country == 1) {
                SwitchRow(
                    Icons.Default.DateRange, s.t("School calendar", "التقويم الدراسي"),
                    s.t("Saudi school year 1448–1449. Dates may change by official announcement.", "العام الدراسي ١٤٤٨–١٤٤٩ في السعودية. قد تتغير المواعيد بإعلان رسمي."),
                    s.schoolCalendar,
                ) { vm.put(K.school, it) }
            }
            SwitchRow(Icons.Default.Star, s.t("White days (13–15)", "الأيام البيض (١٣–١٥)"), null, s.whiteDays) { vm.put(K.whiteDays, it) }
        }

        Section(s.t("Star calendar", "تقويم النجوم"))
        Group {
            Row56(
                Icons.Default.Star, s.t("Source: Umm al-Qura calendar", "المرجع: تقويم أم القرى"),
                s.t("28 stars and 12 seasons, from the official annual reference.", "٢٨ نوءًا و١٢ موسمًا، من المرجع السنوي الرسمي."),
            )
            SwitchRow(Icons.Default.Star, s.t("Show the season", "إظهار الموسم"), s.t("A small line under the day, like “Al-Wasm · 50 of 52”.", "سطر صغير تحت اليوم، مثل «الوسم · ٥٠ من ٥٢»."), s.starsSeason) { vm.put(K.starsSeason, it) }
            SwitchRow(Icons.Default.Star, s.t("Show the star", "إظهار النوء"), s.t("Adds the star of the day to that line.", "يضيف نوء اليوم إلى السطر نفسه."), s.starsNawh) { vm.put(K.starsNawh, it) }
            SwitchRow(Icons.Default.Star, s.t("Season start card", "بطاقة دخول الموسم"), s.t("Shown on the first day of each season.", "تظهر في أول يوم من كل موسم."), s.starsCard) { vm.put(K.starsCard, it) }
        }

        Section(s.t("Appearance", "المظهر"))
        Group {
            SegRow(
                Icons.Default.Settings, s.t("Theme", "السمة"),
                listOf(s.t("System", "النظام"), s.t("Light", "فاتح"), s.t("Dark", "داكن")),
                s.theme,
            ) { vm.put(K.theme, it) }
            SwitchRow(Icons.Default.Settings, s.t("Pure black dark mode", "الوضع الداكن الأسود"), null, s.amoled) { vm.put(K.amoled, it) }
            PickRow(
                Icons.Default.Favorite, s.t("Accent color", "اللون الرئيسي"),
                listOf(
                    s.t("Green", "أخضر"), s.t("Blue", "أزرق"), s.t("Purple", "بنفسجي"),
                    s.t("Orange", "برتقالي"), s.t("Pink", "وردي"), s.t("Dynamic (Android 12+)", "ديناميكي (أندرويد ١٢+)"),
                ),
                s.accent, s,
            ) { vm.put(K.accent, it) }
            Column(Modifier.fillMaxWidth().background(cs.surfaceContainerLowest).padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(Icons.Default.Create, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(24.dp))
                    Text(s.t("Text size", "حجم النص") + ": " + s.num((s.fontScale * 100).toInt()) + "%", style = MaterialTheme.typography.bodyLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("A", fontSize = 12.sp)
                    Slider(
                        value = s.fontScale,
                        onValueChange = { vm.put(K.fontScale, (Math.round(it * 10f) / 10f)) },
                        valueRange = 0.8f..1.6f,
                        steps = 7,
                        modifier = Modifier.weight(1f),
                    )
                    Text("A", fontSize = 22.sp)
                }
            }
            PickRow(
                Icons.Default.Create, s.t("Font", "الخط"),
                listOf(s.t("Default", "الافتراضي"), "Sans", "Serif", "Mono", "Cursive"),
                s.fontFamily, s,
            ) { vm.put(K.fontFamily, it) }
            PickRow(
                Icons.Default.Info, s.t("Digits", "الأرقام"),
                listOf(s.t("Auto", "تلقائي"), "1 2 3", "١ ٢ ٣"),
                s.digits, s,
            ) { vm.put(K.digits, it) }
            SegRow(
                Icons.Default.Face, s.t("Language", "اللغة"),
                listOf("العربية", "English"),
                if (s.arabic) 0 else 1,
            ) { vm.put(K.arabic, it == 0) }
        }

        Section(s.t("Reminders", "التذكيرات"))
        Group {
            var pick by remember { mutableStateOf(false) }
            val defaults = s.defaultReminders.split(',').mapNotNull { it.toIntOrNull() }.sorted()
            Column(Modifier.fillMaxWidth().background(cs.surfaceContainerLowest).padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(24.dp))
                    Column {
                        Text(s.t("Default reminders", "التذكيرات الافتراضية"), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            s.t("Added to every new event. Choose as many as you like.", "تُضاف إلى كل حدث جديد. اختر ما تشاء."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 10.dp, start = 40.dp),
                ) {
                    defaults.forEach { m -> FilterChip(selected = true, onClick = { pick = true }, label = { Text(s.reminderLabel(m, false)) }) }
                    androidx.compose.material3.AssistChip(
                        onClick = { pick = true },
                        label = { Text(if (defaults.isEmpty()) s.t("None — tap to add", "بدون — اضغط للإضافة") else s.t("Edit", "تعديل")) },
                    )
                }
            }
            if (pick) {
                ReminderPicker(
                    s, false, defaults,
                    onDone = { vm.put(K.defaultReminders, it.toReminderString()); pick = false },
                    onCancel = { pick = false },
                )
            }
        }

        Section(s.t("Backup & sync", "النسخ الاحتياطي والمزامنة"))
        val file by vm.syncFile.collectAsState()
        val failed by vm.syncFailed.collectAsState()
        var guide by remember { mutableStateOf(false) }
        Group {
            if (file == null) {
                Row56(Icons.Default.Add, s.t("Create a backup file", "إنشاء ملف نسخ احتياطي"), s.t("Choose Google Drive or any folder; it updates itself", "اختر Google Drive أو أي مجلد، ويتحدث تلقائيًا"), onClick = { creator.launch("ahilla-backup.json") }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                }
                Row56(Icons.Default.Refresh, s.t("Use an existing file", "استخدام ملف موجود"), s.t("Tip: type “ahilla” in the picker's search box", "نصيحة: اكتب «ahilla» في خانة البحث داخل نافذة الاختيار"), onClick = { linker.launch(arrayOf("application/json")) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                }
                Row56(null, s.t("Can't see your file? Show all files", "لا يظهر ملفك؟ إظهار كل الملفات"), null, onClick = { linker.launch(arrayOf("*/*")) }) {}
            } else {
                val last = file!!.second
                val lastText = if (last > 0) java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(last)) else "—"
                Row56(Icons.Default.Share, file!!.first, if (failed) s.t("Could not save to the file. Open the app again to retry.", "تعذّر الحفظ في الملف. افتح التطبيق مجددًا لإعادة المحاولة.") else s.t("Updates by itself · last saved $lastText", "يتحدث تلقائيًا · آخر حفظ $lastText"), onClick = null) {}
                Row56(Icons.Default.Refresh, s.t("Back up now", "نسخ احتياطي الآن"), null, onClick = {
                    scope.launch {
                        val ok = vm.writeLinked()
                        Toast.makeText(ctx, if (ok) s.t("Saved", "تم الحفظ") else s.t("Could not save to the file", "تعذّر الحفظ في الملف"), Toast.LENGTH_LONG).show()
                    }
                }) {}
                Row56(Icons.Default.Close, s.t("Load from the file", "تحميل من الملف"), s.t("Replaces the events here. Tip: search “ahilla” in the picker", "يستبدل الأحداث هنا. نصيحة: ابحث عن «ahilla» في نافذة الاختيار"), onClick = {
                    scope.launch {
                        val n = vm.loadLinked()
                        Toast.makeText(ctx, if (n >= 0) s.t("Loaded $n events", "تم تحميل ${s.num(n)} حدث") else s.t("Could not read the file", "تعذّرت قراءة الملف"), Toast.LENGTH_LONG).show()
                    }
                }) {}
                Row56(Icons.Default.Close, s.t("Stop using this file", "إيقاف استخدام هذا الملف"), null, onClick = { vm.unlinkFile() }) {}
            }
            Row56(Icons.Default.Refresh, s.t("Run the setup guide again", "إعادة معالج البداية"), null, onClick = { vm.put(K.onboarded, false) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
            }
            Row56(Icons.Default.Info, s.t("How backup and sync work", "كيف يعمل النسخ والمزامنة"), null, onClick = { guide = true }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
            }
        }
        if (guide) SyncGuide(s) { guide = false }

        Section(s.t("Data", "البيانات"))
        Group {
            Row56(Icons.Default.Share, s.t("Save a copy to a file", "حفظ نسخة في ملف"), s.t("One-time JSON copy, you choose where", "نسخة JSON لمرة واحدة، تختار مكانها"), onClick = { exporter.launch("hijri-calendar-backup.json") }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
            }
            Row56(Icons.Default.Refresh, s.t("Restore from a file", "استعادة من ملف"), s.t("Replaces the events here. Tip: search “ahilla” in the picker", "يستبدل الأحداث هنا. نصيحة: ابحث عن «ahilla» في نافذة الاختيار"), onClick = { importer.launch(arrayOf("application/json")) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
            }
            Row56(null, s.t("Can't see your file? Show all files", "لا يظهر ملفك؟ إظهار كل الملفات"), null, onClick = { importer.launch(arrayOf("*/*")) }) {}
            Row56(Icons.Default.Add, s.t("Import calendar events (.ics)", "استيراد أحداث تقويم (.ics)"), s.t("Events someone shared with you", "أحداث شاركها معك أحد"), onClick = { icsPicker.launch(arrayOf("text/calendar", "application/ics", "text/x-vcalendar")) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
            }
        }
        Text(
            s.t("Hijri Calendar 0.1.0", "التقويم الهجري 0.1.0"),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 16.dp),
        )
    }
}

/** Like OpenDocument, but asks for a permission that lasts, so the app can keep writing to the file. */
internal class PersistableOpenDocument : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: android.content.Context, input: Array<String>) =
        super.createIntent(context, input).addFlags(
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
        )
}

@Composable
private fun SyncGuide(s: Settings, onClose: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onClose,
        title = { Text(s.t("Backup and sync guide", "دليل النسخ والمزامنة")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                Text(s.t("Back up on this phone", "النسخ الاحتياطي على هذا الهاتف"), fontWeight = FontWeight.Bold)
                Text(s.t(
                    "1. Tap \"Create a backup file\".\n2. In the file picker, open the menu and choose Google Drive (or any folder), then tap Save.\n3. Done. The app now updates that file a few seconds after every change.",
                    "١. اضغط «إنشاء ملف نسخ احتياطي».\n٢. في نافذة الملفات افتح القائمة واختر Google Drive (أو أي مجلد) ثم اضغط حفظ.\n٣. انتهى. سيحدّث التطبيق هذا الملف بعد ثوانٍ من كل تغيير.",
                ))
                Text(s.t("Use two phones", "استخدام هاتفين"), fontWeight = FontWeight.Bold)
                Text(s.t(
                    "1. On the first phone, create the backup file in Google Drive.\n2. On the second phone, install the app, tap \"Use an existing file\" and pick the same file from Google Drive.\n3. Each phone saves its changes to the file by itself. If two phones change events at the same time, the last one to save wins.",
                    "١. على الهاتف الأول أنشئ ملف النسخ في Google Drive.\n٢. على الهاتف الثاني ثبّت التطبيق واضغط «استخدام ملف موجود» واختر الملف نفسه من Google Drive.\n٣. كل هاتف يحفظ تغييراته في الملف تلقائيًا. إذا عدّل هاتفان في الوقت نفسه فآخر حفظ هو الذي يبقى.",
                ))
                Text(s.t("Good to know", "مهم أن تعرف"), fontWeight = FontWeight.Bold)
                Text(s.t(
                    "• Google Drive uploads the file in the background, so another phone may need a minute or more to see a change.\n• Loading the file replaces the events on that phone. If two phones were edited at the same time, the one saved last wins.\n• The app never connects to the internet itself. The Drive app on your phone does the uploading.\n• Once in a while, also use \"Save a copy to a file\" to keep an extra copy.",
                    "• يرفع تطبيق Drive الملف في الخلفية، لذلك قد يحتاج الهاتف الآخر دقيقة أو أكثر ليرى التغيير.\n• تحميل الملف يستبدل الأحداث على ذلك الهاتف. وإن عُدّل هاتفان في وقت واحد فالأخير حفظًا هو الذي يبقى.\n• التطبيق لا يتصل بالإنترنت بنفسه، وتطبيق Drive في هاتفك هو الذي يرفع الملف.\n• احتفظ بنسخة إضافية أحيانًا عبر «حفظ نسخة في ملف».",
                ))
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(s.t("Got it", "فهمت")) } },
    )
}
