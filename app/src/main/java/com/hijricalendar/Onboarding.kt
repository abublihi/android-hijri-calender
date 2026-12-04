package com.hijricalendar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

private const val STEPS = 5

/** Shown on the first launch: the few choices that matter, with good defaults already selected. */
@Composable
fun Onboarding(vm: AppViewModel, s: Settings) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    var step by remember { mutableStateOf(0) }

    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val creator = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.linkFile(uri, writeNow = true)
    }
    val file by vm.syncFile.collectAsState()
    var restored by remember { mutableStateOf<Int?>(null) }
    val restorer = rememberLauncherForActivityResult(PersistableOpenDocument()) { uri ->
        if (uri != null) vm.linkAndRestore(uri) { restored = it }
    }

    fun finish() {
        vm.put(K.onboarded, true)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = cs.surfaceContainer, contentColor = cs.onSurface) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(STEPS) { i ->
                    Box(Modifier.size(if (i == step) 10.dp else 8.dp).background(if (i <= step) cs.primary else cs.outlineVariant, CircleShape))
                }
            }
            TextButton(onClick = { finish() }) { Text(s.t("Skip", "تخطي")) }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            when (step) {
                0 -> {
                    Header(s.t("Welcome", "مرحبًا بك"), s.t("Two quick choices to start.", "اختيارَان سريعان للبداية."))
                    Group {
                        PickRow(
                            Icons.Default.Star, s.t("Language", "اللغة"),
                            listOf("العربية", "English"), if (s.arabic) 0 else 1, s,
                        ) { vm.put(K.arabic, it == 0) }
                        PickRow(
                            Icons.Default.DateRange, s.t("Main calendar", "التقويم الأساسي"),
                            listOf(s.t("Hijri (Gregorian small)", "هجري (الميلادي صغير)"), s.t("Hijri only", "هجري فقط"), s.t("Gregorian (Hijri small)", "ميلادي (الهجري صغير)")),
                            CalMode.entries.indexOf(s.mode), s,
                        ) { vm.put(K.mode, CalMode.entries[it].name) }
                    }
                }
                1 -> {
                    Header(s.t("Your country", "بلدك"), s.t("Shows official holidays and sets your week.", "لإظهار العطل الرسمية وضبط أسبوعك."))
                    Group {
                        PickRow(
                            Icons.Default.Star, s.t("Official holidays of", "العطل الرسمية لدولة"),
                            COUNTRIES.map { s.t(it.second, it.first) }, s.country, s,
                        ) { vm.put(K.country, it) }
                        if (s.country == 1) {
                            SwitchRow(
                                Icons.Default.DateRange, s.t("School calendar", "التقويم الدراسي"),
                                s.t("Saudi school year dates", "مواعيد العام الدراسي في السعودية"), s.schoolCalendar,
                            ) { vm.put(K.school, it) }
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
                    }
                }
                2 -> {
                    Header(s.t("Reminders", "التذكيرات"), s.t("When should new events remind you?", "متى تذكّرك الأحداث الجديدة؟"))
                    val values = listOf("", "0", "10", "30", "60", "1440")
                    Group {
                        PickRow(
                            Icons.Default.Notifications, s.t("Default reminder", "التذكير الافتراضي"),
                            listOf(
                                s.t("None", "بدون"), s.t("At time of event", "في وقت الحدث"), s.t("10 minutes before", "قبل ١٠ دقائق"),
                                s.t("30 minutes before", "قبل ٣٠ دقيقة"), s.t("1 hour before", "قبل ساعة"), s.t("1 day before", "قبل يوم"),
                            ),
                            values.indexOf(s.defaultReminders).let { if (it < 0) 2 else it }, s,
                        ) { vm.put(K.defaultReminders, values[it]) }
                        Row56(
                            Icons.Default.Notifications, s.t("Allow notifications", "السماح بالإشعارات"),
                            s.t("Needed for reminders to appear", "مطلوب لظهور التذكيرات"),
                            onClick = {
                                if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                        ) {}
                    }
                    Hint(s.t("You can set several reminders per event later.", "يمكنك لاحقًا إضافة عدة تذكيرات لكل حدث."))
                }
                3 -> {
                    Header(s.t("Star calendar", "تقويم النجوم"), s.t("Seasons and stars of the Arabian year, from the Umm al-Qura reference.", "مواسم وأنواء السنة العربية، من مرجع أم القرى."))
                    Group {
                        SwitchRow(Icons.Default.Star, s.t("Show the season", "إظهار الموسم"), s.t("A small line under the day in the agenda and day view, like “Al-Wasm · 50 of 52”.", "سطر صغير تحت اليوم في الأجندة وعرض اليوم، مثل «الوسم · ٥٠ من ٥٢»."), s.starsSeason) { vm.put(K.starsSeason, it) }
                        SwitchRow(Icons.Default.Star, s.t("Show the star", "إظهار النوء"), s.t("Adds the star of the day to that line.", "يضيف نوء اليوم إلى السطر نفسه."), s.starsNawh) { vm.put(K.starsNawh, it) }
                        SwitchRow(Icons.Default.Star, s.t("Season start card", "بطاقة دخول الموسم"), s.t("Shown on the first day of each season.", "تظهر في أول يوم من كل موسم."), s.starsCard) { vm.put(K.starsCard, it) }
                    }
                    Hint(s.t("The Stars tab is always there. You can change this later in Settings.", "تبويب النجوم موجود دائمًا. ويمكنك تغيير هذا لاحقًا من الإعدادات."))
                }
                else -> {
                    Header(s.t("Keep your events safe", "احفظ أحداثك"), s.t("Optional. You can do this later in Settings.", "اختياري. يمكنك فعله لاحقًا من الإعدادات."))
                    Group {
                        if (file == null) {
                            Row56(
                                Icons.Default.Add, s.t("Create a new backup file", "إنشاء ملف نسخ جديد"),
                                s.t("Pick Google Drive or any folder; it updates itself", "اختر Google Drive أو أي مجلد، ويتحدث تلقائيًا"),
                                onClick = { creator.launch("ahilla-backup.json") },
                            ) {}
                            Row56(
                                Icons.Default.Refresh, s.t("Use an existing backup", "استخدام نسخة موجودة"),
                                s.t("Tip: type “ahilla” in the picker's search box", "نصيحة: اكتب «ahilla» في خانة البحث داخل نافذة الاختيار"),
                                onClick = { restorer.launch(arrayOf("application/json")) },
                            ) {}
                            Row56(
                                null, s.t("Can't see your file? Show all files", "لا يظهر ملفك؟ إظهار كل الملفات"), null,
                                onClick = { restorer.launch(arrayOf("*/*")) },
                            ) {}
                        } else {
                            Row56(Icons.Default.Star, file?.first ?: "", s.t("Linked. It updates itself.", "تم الربط. يتحدث تلقائيًا."), onClick = null) {}
                        }
                    }
                    restored?.let { n ->
                        Hint(
                            if (n >= 0) s.t("Restored $n events. Linked for automatic backup.", "تم استرجاع ${s.num(n)} حدث، والملف مربوط للنسخ التلقائي.")
                            else s.t("Could not read that file. Pick a backup made by this app.", "تعذّرت قراءة الملف. اختر نسخة احتياطية من هذا التطبيق.")
                        )
                    }
                    Hint(s.t("Nothing leaves your phone unless you pick a file.", "لا يغادر شيء هاتفك إلا إذا اخترت ملفًا."))
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            if (step > 0) TextButton(onClick = { step-- }) { Text(s.t("Back", "رجوع")) }
            Button(onClick = { if (step < STEPS - 1) step++ else finish() }) {
                Text(if (step < STEPS - 1) s.t("Next", "التالي") else s.t("Start", "ابدأ"))
            }
        }
    }
}
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
}
