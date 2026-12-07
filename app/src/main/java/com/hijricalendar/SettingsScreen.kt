@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hijricalendar

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
    SectionLabel(title, Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp))
}

/** Card holding the rows of one section (white, thin border, 26 dp corners). */
@Composable
internal fun Group(content: @Composable () -> Unit) {
    DCard(Modifier.padding(horizontal = 16.dp)) { content() }
}

@Composable
internal fun Row56(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    DRow(icon, title, subtitle, onClick = onClick) { trailing() }
}

@Composable
internal fun SwitchRow(icon: ImageVector?, title: String, subtitle: String?, value: Boolean, onChange: (Boolean) -> Unit) {
    DSwitchRow(icon, title, subtitle, value, onChange = onChange)
}

/** Shows the current value with a chevron; tapping opens a sheet with the choices. */
@Composable
internal fun PickRow(icon: ImageVector?, title: String, options: List<String>, selected: Int, s: Settings, subtitle: String? = null, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    DRow(icon, title, subtitle, value = options.getOrNull(selected), chevron = true, onClick = { open = true })
    if (open) PickSheet(title, options, selected, onDismiss = { open = false }) { onSelect(it); open = false }
}

/** Bottom sheet listing choices; the chosen one has a check mark. */
@Composable
internal fun PickSheet(title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text(
                title, Modifier.padding(horizontal = 8.dp).padding(bottom = 12.dp),
                fontFamily = Amiri, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = cs.primary,
            )
            DCard(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                options.forEachIndexed { i, o ->
                    DRow(null, o, onClick = { onSelect(i) }) {
                        if (i == selected) Icon(Ic.check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

/** The name a screen reader says for an accent dot, in the order of [ACCENTS], then the wallpaper colour. */
private fun accentName(s: Settings, i: Int): String = when (i) {
    0 -> s.t("Emerald", "زمردي")
    1 -> s.t("Blue", "أزرق")
    2 -> s.t("Purple", "بنفسجي")
    3 -> s.t("Orange", "برتقالي")
    4 -> s.t("Raspberry", "توتي")
    else -> s.t("Wallpaper colours", "ألوان الخلفية")
}

/** Accent colour dots; the chosen one carries a check. The last, many-coloured dot is the wallpaper colour. */
@Composable
private fun AccentDots(s: Settings, onPick: (Int) -> Unit) {
    val dynamicOk = android.os.Build.VERSION.SDK_INT >= 31
    // Small enough to sit at the end of the row, so the setting takes one line (design: Settings2).
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        ACCENTS.forEachIndexed { i, c ->
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(c)
                    .selectable(selected = s.accent == i, role = Role.RadioButton) { onPick(i) }
                    .semantics { contentDescription = accentName(s, i) },
                contentAlignment = Alignment.Center,
            ) { if (s.accent == i) Icon(Ic.check, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(13.dp)) }
        }
        if (dynamicOk) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        androidx.compose.ui.graphics.Brush.sweepGradient(
                            listOf(ACCENTS[0], ACCENTS[1], ACCENTS[2], ACCENTS[4], ACCENTS[3], ACCENTS[0]),
                        ),
                    )
                    .selectable(selected = s.accent == 5, role = Role.RadioButton) { onPick(5) }
                    .semantics { contentDescription = accentName(s, 5) },
                contentAlignment = Alignment.Center,
            ) { if (s.accent == 5) Icon(Ic.check, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(13.dp)) }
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
            val msg = if (n >= 0) s.t("Backed up ${s.eventCount(n)}", "تم حفظ ${s.eventCount(n)}") else s.t("Backup failed", "فشل النسخ الاحتياطي")
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = vm.importFrom(uri)
            val msg = if (n >= 0) s.t("Restored ${s.eventCount(n)}", "تمت استعادة ${s.eventCount(n)}") else s.t("Restore failed", "فشلت الاستعادة")
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }
    val creator = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.linkFile(uri, writeNow = true)
    }
    val linker = rememberLauncherForActivityResult(PersistableOpenDocument()) { uri ->
        if (uri != null) vm.linkAndRestore(uri) { n ->
            Toast.makeText(
                ctx, if (n >= 0) s.t("Restored ${s.eventCount(n)}", "تمت استعادة ${s.eventCount(n)}") else s.t("Could not read that file", "تعذّرت قراءة الملف"),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    val icsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.readIcs(uri)
    }
    // "My location" for the star sky: asks once for the rough location, then keeps the place.
    val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) fetchPlace(ctx, onFail = {
            Toast.makeText(ctx, s.t("Turn on location, then try again", "شغّل الموقع ثم حاول مجددًا"), Toast.LENGTH_LONG).show()
        }) { lat, lon ->
            vm.put(K.skyLat, lat.toFloat()); vm.put(K.skyLon, lon.toFloat()); vm.put(K.skyMine, true)
        } else Toast.makeText(ctx, s.t("Location not allowed; using the capital", "لم يُسمح بالموقع، ستُستخدم العاصمة"), Toast.LENGTH_LONG).show()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(cs.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
        // ---- Calendar
        Section(s.t("Calendar", "التقويم"))
        Group {
            var lang by remember { mutableStateOf(false) }
            DRow(Ic.globe, s.t("Language", "اللغة"), value = if (s.arabic) "العربية" else "English", chevron = true, onClick = { lang = true })
            if (lang) PickSheet(s.t("Language", "اللغة"), listOf("العربية", "English"), if (s.arabic) 0 else 1, { lang = false }) {
                vm.put(K.arabic, it == 0); lang = false
            }
            val modes = listOf(
                s.t("Hijri, Gregorian small", "هجري، والميلادي صغير"),
                s.t("Hijri only", "هجري فقط"),
                s.t("Gregorian, Hijri small", "ميلادي، والهجري صغير"),
            )
            var mode by remember { mutableStateOf(false) }
            DRow(Ic.cal, s.t("Primary calendar", "التقويم الأساسي"), modes[s.mode.ordinal], chevron = true, onClick = { mode = true })
            if (mode) PickSheet(s.t("Primary calendar", "التقويم الأساسي"), modes, s.mode.ordinal, { mode = false }) {
                vm.put(K.mode, CalMode.entries[it].name); mode = false
            }
            val adj = listOf(-2, -1, 0, 1, 2)
            fun adjText(a: Int) = when {
                a == 0 -> s.t("0 days", "٠ أيام")
                a > 0 -> s.t("+$a ${if (a == 1) "day" else "days"}", "+${s.num(a)} ${if (a == 1) "يوم" else "يومان"}")
                else -> s.t("−${-a} ${if (a == -1) "day" else "days"}", "−${s.num(-a)} ${if (a == -1) "يوم" else "يومان"}")
            }
            PickRow(
                Ic.moon, s.t("Hijri date adjustment", "تعديل التاريخ الهجري"), adj.map { adjText(it) }, adj.indexOf(s.adjust).coerceAtLeast(0), s,
                subtitle = s.t("To match the moon sighting in your country", "لمطابقة رؤية الهلال في بلدك"),
            ) { vm.put(K.adjust, adj[it]) }
            PickRow(
                Ic.info, s.t("Calculation method", "طريقة الحساب"),
                listOf(s.t("Umm al-Qura", "أم القرى"), s.t("Tabular", "الحسابي"), s.t("Astronomical", "الفلكي")),
                s.method.ordinal, s,
            ) { vm.put(K.method, HijriMethod.entries[it].name) }
        }

        // ---- Country and week
        Section(s.t("Country and week", "البلد والأسبوع"))
        Group {
            PickRow(
                Ic.flag, s.t("Official holidays", "العطل الرسمية"),
                COUNTRIES.map { s.t(it.second, it.first) }, s.country, s,
            ) { vm.put(K.country, it) }
            if (s.country == 1) {
                DSwitchRow(
                    Ic.school, s.t("School calendar", "التقويم الدراسي"),
                    s.t("School year dates in Saudi Arabia", "مواعيد العام الدراسي في السعودية"), s.schoolCalendar,
                ) { vm.put(K.school, it) }
            }
            PickRow(
                Ic.week, s.t("Week starts on", "بداية الأسبوع"),
                listOf(s.t("Saturday", "السبت"), s.t("Sunday", "الأحد"), s.t("Monday", "الاثنين")),
                when (s.weekStart) { 6 -> 0; 7 -> 1; else -> 2 }, s,
            ) { vm.put(K.weekStart, intArrayOf(6, 7, 1)[it]) }
            PickRow(
                Ic.cal, s.t("Weekend", "عطلة نهاية الأسبوع"),
                listOf(s.t("Fri – Sat", "الجمعة – السبت"), s.t("Sat – Sun", "السبت – الأحد"), s.t("Friday only", "الجمعة فقط"), s.t("Thu – Fri", "الخميس – الجمعة")),
                s.weekend, s,
            ) { vm.put(K.weekend, it) }
        }

        // ---- Star calendar
        Section(s.t("Star calendar", "تقويم النجوم"))
        Group {
            DRow(
                Ic.star, s.t("Source", "المرجع"),
                s.t("Umm al-Qura calendar · 28 stars and 12 seasons", "تقويم أم القرى · ٢٨ نوءًا و١٢ موسمًا"),
            )
            DSwitchRow(Ic.sparkle, s.t("Show the season", "إظهار الموسم"), s.t("In the month, the agenda and the day", "في الشهر والأجندة واليوم"), s.starsSeason) { vm.put(K.starsSeason, it) }
            DSwitchRow(Ic.moon, s.t("Show the star", "إظهار النوء"), s.t("Adds the star of the day to the line", "يضيف نوء اليوم إلى السطر"), s.starsNawh) { vm.put(K.starsNawh, it) }
            DSwitchRow(Ic.star, s.t("Season start card", "بطاقة دخول الموسم"), s.t("Shown on the first day of each season", "تظهر في أول يوم من كل موسم"), s.starsCard) { vm.put(K.starsCard, it) }
            val capital = Sky.capitalFor(s).name(s)
            PickRow(
                Ic.loc, s.t("Sky location", "موقع السماء"),
                listOf(capital, s.t("My location", "موقعي")), if (s.skyMine) 1 else 0, s,
                subtitle = s.t("Your country's capital, or where you are", "عاصمة الدولة، أو موقعك الحالي"),
            ) {
                if (it == 0) vm.put(K.skyMine, false)
                else locPerm.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }

        // ---- Appearance
        Section(s.t("Appearance", "المظهر"))
        Group {
            Box(Modifier.padding(16.dp)) {
                Seg(listOf(s.t("System", "النظام"), s.t("Light", "فاتح"), s.t("Dark", "داكن")), s.theme) { vm.put(K.theme, it) }
            }
            DSwitchRow(Ic.theme, s.t("Pure black dark mode", "الوضع الداكن الأسود"), null, s.amoled) { vm.put(K.amoled, it) }
            DRow(Ic.sun, s.t("Colour", "اللون"), trailing = { AccentDots(s) { vm.put(K.accent, it) } })
            var font by remember { mutableStateOf(false) }
            val fonts = listOf(s.t("Default", "الافتراضي"), "Sans", "Serif", "Mono", "Cursive")
            DRow(
                Ic.type, s.t("Font and size", "الخط وحجمه"),
                value = fonts.getOrElse(s.fontFamily) { fonts[0] } + if (s.fontScale != 1f) " · " + s.num((s.fontScale * 100).toInt()) + "%" else "",
                chevron = true, onClick = { font = true },
            )
            if (font) FontSheet(vm, s, fonts) { font = false }
        }

        // ---- Display
        Section(s.t("Display", "العرض"))
        Group {
            PickRow(
                Ic.cal, s.t("Opens on", "شاشة البداية"),
                listOf(s.t("Year", "السنة"), s.t("Month", "الشهر"), s.t("Agenda", "الأجندة")), s.landing, s,
            ) { vm.put(K.landing, it) }
            PickRow(
                Ic.info, s.t("Digits", "الأرقام"), listOf(s.t("Auto", "تلقائي"), "1 2 3", "١ ٢ ٣"), s.digits, s,
            ) { vm.put(K.digits, it) }
            DSwitchRow(Ic.clock, s.t("24-hour time", "نظام ٢٤ ساعة"), s.t("Off: 9:00 AM style", "عند الإيقاف: ٩:٠٠ ص"), s.hour24) { vm.put(K.hour24, it) }
            DSwitchRow(Ic.cal, s.t("Second date in each day", "التاريخ الثاني في كل يوم"), s.t("The other calendar's day number", "رقم اليوم في التقويم الآخر"), s.showSecondary) { vm.put(K.showSecondary, it) }
            DSwitchRow(Ic.agenda, s.t("Other calendar under the title", "التقويم الآخر تحت العنوان"), s.t("Small, beneath the month", "صغير تحت اسم الشهر"), s.titleSub) { vm.put(K.titleSub, it) }
            DSwitchRow(Ic.info, s.t("Month number", "رقم الشهر"), s.t("Beside its name, like Jumada II (6)", "بجانب اسمه، مثل جمادى الآخرة (٦)"), s.monthNumber) { vm.put(K.monthNumber, it) }
            PickRow(
                Ic.sparkle, s.t("Year markers", "علامات السنة"),
                listOf(s.t("Dots", "نقاط"), s.t("Heat map", "خريطة حرارية"), s.t("None", "بدون")), s.markers, s,
            ) { vm.put(K.markers, it) }
        }

        // ---- Reminders
        Section(s.t("Reminders", "التذكيرات"))
        Group {
            var pick by remember { mutableStateOf(false) }
            val defaults = s.defaultReminders.split(',').mapNotNull { it.toIntOrNull() }.sorted()
            DRow(
                Ic.bell, s.t("Default reminder", "التذكير الافتراضي"), s.t("For new events", "للأحداث الجديدة"),
                value = if (defaults.isEmpty()) s.t("None", "بدون") else defaults.joinToString(s.t(", ", "، ")) { s.reminderLabel(it, false) },
                chevron = true, onClick = { pick = true },
            )
            if (pick) {
                ReminderPicker(
                    s, false, defaults,
                    onDone = { vm.put(K.defaultReminders, it.toReminderString()); pick = false },
                    onCancel = { pick = false },
                )
            }
            val allowed = remember { androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled() }
            DRow(
                Ic.check, s.t("Notifications", "الإشعارات"),
                if (allowed) s.t("Allowed", "مسموح بها") else s.t("Not allowed: tap to allow", "غير مسموح بها: اضغط للسماح"),
                chevron = true,
                onClick = {
                    runCatching {
                        ctx.startActivity(
                            android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
            )
        }

        // ---- Backup
        Section(s.t("Backup", "النسخ الاحتياطي"))
        val file by vm.syncFile.collectAsState()
        val failed by vm.syncFailed.collectAsState()
        var guide by remember { mutableStateOf(false) }
        var fileMenu by remember { mutableStateOf(false) }
        Group {
            if (file == null) {
                DRow(Ic.cloud, s.t("Create a backup file", "إنشاء ملف نسخ احتياطي"), s.t("Google Drive or any folder; it updates itself", "في Google Drive أو أي مجلد، ويتحدث تلقائيًا"), chevron = true, onClick = { creator.launch("ahilla-backup.json") })
                DRow(Ic.file, s.t("Use an existing file", "استخدام ملف موجود"), s.t("Tip: type “ahilla” in the picker's search", "نصيحة: اكتب «ahilla» في بحث نافذة الاختيار"), chevron = true, onClick = { linker.launch(arrayOf("application/json")) })
            } else {
                val last = file!!.second
                val lastText = if (last > 0) java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(last)) else "—"
                DRow(
                    Ic.cloud, file!!.first,
                    if (failed) s.t("Could not save to the file. Open the app again to retry.", "تعذّر الحفظ في الملف. افتح التطبيق مجددًا لإعادة المحاولة.")
                    else s.t("Linked · last update $lastText", "مربوط · آخر تحديث $lastText"),
                    chevron = true, onClick = { fileMenu = true },
                )
            }
            DRow(Ic.swap, s.t("Restore from a file", "استرجاع من ملف"), chevron = true, onClick = { importer.launch(arrayOf("application/json")) })
            DRow(Ic.file, s.t("Save a copy to a file", "حفظ نسخة في ملف"), chevron = true, onClick = { exporter.launch("hijri-calendar-backup.json") })
            DRow(Ic.plus, s.t("Import calendar events (.ics)", "استيراد أحداث تقويم (.ics)"), chevron = true, onClick = { icsPicker.launch(arrayOf("text/calendar", "application/ics", "text/x-vcalendar")) })
            DRow(Ic.info, s.t("How backup and sync work", "كيف يعمل النسخ والمزامنة"), chevron = true, onClick = { guide = true })
            DRow(Ic.info, s.t("Run the setup guide again", "إعادة معالج البداية"), chevron = true, onClick = { vm.put(K.onboarded, false) })
        }
        if (guide) SyncGuide(s) { guide = false }
        if (fileMenu) {
            val items = listOf(s.t("Back up now", "نسخ احتياطي الآن"), s.t("Load from the file", "تحميل من الملف"), s.t("Stop using this file", "إيقاف استخدام هذا الملف"))
            PickSheet(file?.first ?: "", items, -1, { fileMenu = false }) { i ->
                fileMenu = false
                when (i) {
                    0 -> scope.launch {
                        val ok = vm.writeLinked()
                        Toast.makeText(ctx, if (ok) s.t("Saved", "تم الحفظ") else s.t("Could not save to the file", "تعذّر الحفظ في الملف"), Toast.LENGTH_LONG).show()
                    }
                    1 -> scope.launch {
                        val n = vm.loadLinked()
                        Toast.makeText(ctx, if (n >= 0) s.t("Loaded ${s.eventCount(n)}", "تم تحميل ${s.eventCount(n)}") else s.t("Could not read the file", "تعذّرت قراءة الملف"), Toast.LENGTH_LONG).show()
                    }
                    else -> vm.unlinkFile()
                }
            }
        }
        Text(
            s.t("Ahilla 0.1.0", "أهلّة 0.1.0"),
            fontSize = 12.sp, color = cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp, top = 16.dp),
        )
    }
}

/** Font family and text size, in one sheet. */
@Composable
private fun FontSheet(vm: AppViewModel, s: Settings, fonts: List<String>, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                s.t("Font and size", "الخط وحجمه"), Modifier.padding(horizontal = 8.dp),
                fontFamily = Amiri, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = cs.primary,
            )
            DCard {
                Column(Modifier.padding(16.dp)) {
                    Text(s.t("Text size", "حجم النص") + " · " + s.num((s.fontScale * 100).toInt()) + "%", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
            }
            DCard {
                fonts.forEachIndexed { i, f ->
                    DRow(null, f, onClick = { vm.put(K.fontFamily, i) }) {
                        if (i == s.fontFamily) Icon(Ic.check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

/** Reads the phone's last known rough place (or waits for one fix) and hands back latitude and longitude. */
@android.annotation.SuppressLint("MissingPermission")
private fun fetchPlace(ctx: android.content.Context, onFail: () -> Unit, onPlace: (Double, Double) -> Unit) {
    val lm = ctx.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager ?: return
    val providers = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
    val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
    if (last != null) { onPlace(last.latitude, last.longitude); return }
    val provider = providers.firstOrNull { it == android.location.LocationManager.NETWORK_PROVIDER }
        ?: providers.firstOrNull { it != android.location.LocationManager.PASSIVE_PROVIDER }
        ?: run { onFail(); return }
    val listener = object : android.location.LocationListener {
        override fun onLocationChanged(l: android.location.Location) {
            lm.removeUpdates(this)
            onPlace(l.latitude, l.longitude)
        }
        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(p: String?, status: Int, extras: android.os.Bundle?) {}
        override fun onProviderEnabled(p: String) {}
        override fun onProviderDisabled(p: String) {}
    }
    runCatching { lm.requestLocationUpdates(provider, 0L, 0f, listener, android.os.Looper.getMainLooper()) }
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
