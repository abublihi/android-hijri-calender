@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.content.ContextCompat

private const val STEPS = 5

/** Widest the wizard's steps get on large screens. */
private val MAX_W = 560.dp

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

    val tn = tones()
    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = cs.background, contentColor = cs.onSurface) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        // ---- night sky with the crescent; Skip sits on it
        // Shorter on low screens (a foldable or tablet held sideways), so the choices stay in view.
        val low = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 600
        val heroH by androidx.compose.animation.core.animateDpAsState(
            if (low) (if (step == 1) 110.dp else 140.dp) else if (step == 1) 150.dp else 210.dp, label = "hero",
        )
        Box(Modifier.fillMaxWidth().height(heroH)) {
            NightHero(Modifier.fillMaxSize())
            Text(
                s.t("Skip", "تخطي"),
                Modifier
                    .statusBarsPadding()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .clickable { finish() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
        }

        // Foldables and tablets: the steps keep a phone-like width in the middle instead of stretching
        // across the screen; the night sky above still spans the full width.
        Column(
            Modifier.weight(1f).align(Alignment.CenterHorizontally).widthIn(max = MAX_W).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (step) {
                0 -> {
                    Header(s.t("Welcome to Ahilla", "مرحبًا بك في أهلّة"), s.t("Hijri first. Two quick choices to start.", "تقويم هجري أولًا. اختياران سريعان للبداية."))
                    Column {
                        SectionLabel(s.t("Language", "اللغة"), Modifier.padding(top = 0.dp))
                        Seg(listOf("العربية", "English"), if (s.arabic) 0 else 1) { vm.put(K.arabic, it == 0) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel(s.t("Primary calendar", "التقويم الأساسي"))
                        listOf(
                            s.t("Hijri first", "هجري أولًا") to s.t("Gregorian small beside it", "والميلادي صغير بجانبه"),
                            s.t("Hijri only", "هجري فقط") to s.t("Without the Gregorian calendar", "بدون التقويم الميلادي"),
                            s.t("Gregorian first", "ميلادي أولًا") to s.t("Hijri small beside it", "والهجري صغير بجانبه"),
                        ).forEachIndexed { i, (t, sub) ->
                            val on = CalMode.entries.indexOf(s.mode) == i
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (on) cs.primaryContainer else cs.surfaceContainerLowest)
                                    .border(if (on) 2.dp else 1.dp, if (on) cs.primary else cs.outlineVariant, RoundedCornerShape(22.dp))
                                    .clickable { vm.put(K.mode, CalMode.entries[i].name) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Radio(on)
                                Column(Modifier.weight(1f)) {
                                    Text(t, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (on) cs.onPrimaryContainer else cs.onSurface)
                                    Text(sub, fontSize = 12.5.sp, color = (if (on) cs.onPrimaryContainer else cs.onSurface).copy(alpha = 0.8f))
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Design: OnboardingCountry2. Country, what shows in the calendar (the general layers), and the week.
                    Header(s.t("Your country and calendar", "بلدك وتقويمك"), s.t("The holidays and occasions you see, and where your week starts.", "العطل والمناسبات التي تظهر لك، وبداية أسبوعك."))
                    Column {
                        LabelRow(s.t("Country", "البلد"), s.t("for its official holidays", "لعطله الرسمية"))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (COUNTRIES.indices.drop(1) + 0).forEach { i ->
                                Pill(if (i == 0) s.t("None", "بدون") else s.t(COUNTRIES[i].second, COUNTRIES[i].first), s.country == i, height = 40.dp) { vm.put(K.country, i) }
                            }
                        }
                    }
                    Column {
                        LabelRow(s.t("What shows in your calendar", "ما يظهر في تقويمك"), s.t("month, year and agenda", "الشهر والسنة والأجندة"))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (s.country != 0) LayerPill(s.t("Official holidays", "العطل الرسمية"), s.holidays, bandAccent(BandKind.HOLIDAY, tn)) { vm.put(K.holidays, !s.holidays) }
                            if (s.country == 1) LayerPill(s.t("School calendar", "التقويم الدراسي"), s.schoolCalendar, bandAccent(BandKind.SCHOOL, tn)) { vm.put(K.school, !s.schoolCalendar) }
                            LayerPill(s.t("Ramadan and occasions", "رمضان والمناسبات"), s.occasions, cs.primary) { vm.put(K.occasions, !s.occasions) }
                            LayerPill(s.t("White days", "الأيام البيض"), s.whiteDays, tn.gold) { vm.put(K.whiteDays, !s.whiteDays) }
                        }
                        Hint(s.t("Seasons and stars come in the stars step; change all of these later from the layers button.", "المواسم والأنواء في خطوة النجوم، وتغيّرها كلها لاحقًا من زر الطبقات."))
                    }
                    Column {
                        LabelRow(s.t("Week starts on", "بداية الأسبوع"), "")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(6 to s.t("Saturday", "السبت"), 7 to s.t("Sunday", "الأحد"), 1 to s.t("Monday", "الاثنين")).forEach { (v, t) ->
                                Pill(t, s.weekStart == v, Modifier.weight(1f), height = 40.dp) { vm.put(K.weekStart, v) }
                            }
                        }
                    }
                }
                2 -> {
                    Header(s.t("Reminders", "التذكيرات"), s.t("When should new events remind you?", "متى تذكّرك الأحداث الجديدة؟"))
                    val values = listOf("", "0", "10", "30", "60", "1440")
                    val labels = listOf(
                        s.t("None", "بدون"), s.t("At the time", "في وقت الحدث"), s.t("10 min before", "قبل ١٠ دقائق"),
                        s.t("30 min before", "قبل ٣٠ دقيقة"), s.t("1 hour before", "قبل ساعة"), s.t("1 day before", "قبل يوم"),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        values.forEachIndexed { i, v -> Pill(labels[i], s.defaultReminders == v) { vm.put(K.defaultReminders, v) } }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(cs.surfaceContainerLowest)
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(26.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        IconTile(Ic.bell, size = 44.dp, iconSize = 22.dp)
                        Column(Modifier.weight(1f)) {
                            Text(s.t("Allow notifications", "السماح بالإشعارات"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(s.t("Needed for reminders to appear", "مطلوب لظهور التذكيرات"), fontSize = 12.5.sp, color = cs.onSurfaceVariant)
                        }
                        Button(
                            onClick = { if (Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            shape = RoundedCornerShape(20.dp), modifier = Modifier.height(40.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        ) { Text(s.t("Allow", "سماح"), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                3 -> {
                    Header(s.t("Star calendar", "تقويم النجوم"), s.t("Seasons and stars of the Arabian year, from the Umm al-Qura reference.", "مواسم وأنواء السنة العربية، من مرجع أم القرى."))
                    // Preview of a day in the agenda, following the switches below.
                    val today = java.time.LocalDate.now()
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.surfaceVariant).padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text(s.t("How a day looks in the agenda", "هكذا يظهر اليوم في الأجندة"), fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.widthIn(min = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(s.num(if (s.hijriPrimary) HijriEngine.toHijri(today).day else today.dayOfMonth), fontFamily = Amiri, fontSize = 30.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = cs.primary)
                                Text(s.dowName(today.dayOfWeek), fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1, softWrap = false)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                s.starLine(today)?.let { Text(it, fontSize = 12.5.sp, color = tn.sea, fontWeight = FontWeight.Medium) }
                                Text(
                                    s.t("Team meeting", "اجتماع الفريق"),
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerLowest).padding(horizontal = 12.dp, vertical = 10.dp),
                                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                )
                                if (s.starsCard) Text(
                                    s.t("Al-Murabbaniyya begins · 40 days", "دخول المربعانية · ٤٠ يومًا"),
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tn.seaC).padding(horizontal = 12.dp, vertical = 10.dp),
                                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tn.sea,
                                )
                            }
                        }
                    }
                    DCard {
                        DSwitchRow(null, s.t("Show the season", "إظهار الموسم"), s.t("A line under the day", "سطر تحت اليوم"), s.starsSeason) { vm.put(K.starsSeason, it) }
                        DSwitchRow(null, s.t("Show the star", "إظهار النوء"), s.t("Adds the star of the day", "يضيف نوء اليوم"), s.starsNawh) { vm.put(K.starsNawh, it) }
                        DSwitchRow(null, s.t("Season start card", "بطاقة دخول الموسم"), s.t("On the first day of each season", "في أول يوم من كل موسم"), s.starsCard) { vm.put(K.starsCard, it) }
                    }
                    Hint(s.t("The Stars tab is always there. You can change this later in Settings.", "تبويب النجوم موجود دائمًا، ويمكنك تغيير هذا لاحقًا من الإعدادات."))
                }
                else -> {
                    Header(s.t("Keep your events safe", "احفظ أحداثك"), s.t("Optional. You can do this later in Settings.", "اختياري. يمكنك فعله لاحقًا من الإعدادات."))
                    DCard {
                        if (file == null) {
                            DRow(
                                Ic.plus, s.t("Create a new backup file", "إنشاء ملف نسخ جديد"),
                                s.t("Pick Google Drive or any folder; it updates itself", "اختر Google Drive أو أي مجلد، ويتحدث تلقائيًا"),
                                chevron = true, onClick = { creator.launch("ahilla-backup.json") },
                            )
                            DRow(
                                Ic.repeat, s.t("Use an existing backup", "استخدام نسخة موجودة"),
                                s.t("Tip: type “ahilla” in the search box", "نصيحة: اكتب «ahilla» في خانة البحث"),
                                chevron = true, neutralTile = true, onClick = { restorer.launch(arrayOf("application/json")) },
                            )
                            DRow(
                                null, s.t("Can't see your file? Show all files", "لا يظهر ملفك؟ إظهار كل الملفات"),
                                onClick = { restorer.launch(arrayOf("*/*")) },
                            )
                        } else {
                            DRow(Ic.cloud, file?.first ?: "", s.t("Linked. It updates itself.", "تم الربط. يتحدث تلقائيًا."))
                        }
                    }
                    restored?.let { n ->
                        Hint(
                            if (n >= 0) s.t("Restored ${s.eventCount(n)}. Linked for automatic backup.", "تم استرجاع ${s.eventCount(n)}، والملف مربوط للنسخ التلقائي.")
                            else s.t("Could not read that file. Pick a backup made by this app.", "تعذّرت قراءة الملف. اختر نسخة احتياطية من هذا التطبيق.")
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(cs.surfaceVariant).padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        androidx.compose.material3.Icon(Ic.lock, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text(s.t("Nothing leaves your phone unless you pick a file.", "لا يغادر شيء هاتفك إلا إذا اخترت ملفًا."), fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                }
            }
        }

        // ---- step dots, Back, Next / Start
        Row(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = MAX_W).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // The buttons are measured first and keep their words whole; the dots take what is left (on a very
            // small screen with large text they may be clipped, the buttons never are).
            Row(
                Modifier.weight(1f).clipToBounds(),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(STEPS) { i ->
                    Box(
                        Modifier.height(8.dp).width(if (i == step) 22.dp else 8.dp).clip(RoundedCornerShape(4.dp))
                            .background(if (i <= step) cs.primary else cs.surfaceContainerHighest),
                    )
                }
            }
            if (step > 0) {
                androidx.compose.material3.FilledTonalButton(
                    onClick = { step-- }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(24.dp),
                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(containerColor = cs.surfaceVariant, contentColor = cs.onSurface),
                ) { Text(s.t("Back", "رجوع"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
            }
            Button(
                onClick = { if (step < STEPS - 1) step++ else finish() },
                modifier = Modifier.height(48.dp), shape = RoundedCornerShape(24.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp),
            ) { Text(if (step < STEPS - 1) s.t("Next", "التالي") else s.t("Start", "ابدأ"), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
        }
    }
}
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column {
        Text(title, fontFamily = Amiri, fontSize = 38.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
}

/** Small bold label in the accent with a grey note beside it. */
@Composable
private fun LabelRow(label: String, note: String) {
    Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        if (note.isNotEmpty()) Text(note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A layer you can switch: mint with a check when shown, white when hidden; the dot is the layer's colour. */
@Composable
private fun LayerPill(text: String, on: Boolean, dot: Color, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .height(40.dp)
            .clip(shape)
            .background(if (on) cs.primaryContainer else cs.surfaceContainerLowest)
            .border(if (on) 1.5.dp else 1.dp, if (on) cs.primary else cs.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (on) androidx.compose.material3.Icon(Ic.check, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(15.dp))
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) cs.onPrimaryContainer else cs.onSurface, maxLines = 1)
    }
}

/** Radio circle of the design: thick accent ring when chosen, thin grey ring otherwise. */
@Composable
private fun Radio(on: Boolean) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(22.dp).clip(CircleShape).background(Color.White)
            .border(if (on) 7.dp else 2.dp, if (on) cs.primary else cs.outline, CircleShape),
    )
}

/** Rounded choice button: accent when chosen, white with a thin border otherwise. */
@Composable
private fun Pill(text: String, on: Boolean, modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 44.dp, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(if (on) cs.primary else cs.surfaceContainerLowest)
            .then(if (on) Modifier else Modifier.border(1.dp, cs.outlineVariant, RoundedCornerShape(height / 2)))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, color = if (on) cs.onPrimary else cs.onSurface, maxLines = 1)
    }
}

/** The night sky of the first screen: gradient, scattered stars, the crescent, a star and the dunes. */
@Composable
internal fun NightHero(modifier: Modifier = Modifier) {
    val stars = androidx.compose.runtime.remember {
        val r = java.util.Random(2)
        List(40) { Triple(r.nextFloat(), r.nextFloat() * 0.8f, 0.6f + r.nextFloat() * 1.2f) }
    }
    androidx.compose.foundation.Canvas(
        modifier.clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)),
    ) {
        val w = size.width; val h = size.height
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF0B1A33), Color(0xFF143055), Color(0xFF1E4A6E))))
        stars.forEach { (x, y, r) -> drawCircle(Color.White.copy(alpha = 0.75f), radius = r * density, center = androidx.compose.ui.geometry.Offset(x * w, y * h)) }
        val u = h / 210f
        val cx = w / 2f
        drawCircle(Color(0xFFFFE9B8), radius = 46f * u, center = androidx.compose.ui.geometry.Offset(cx, 108f * u))
        drawCircle(Color(0xFF143055), radius = 40f * u, center = androidx.compose.ui.geometry.Offset(cx + 20f * u, 98f * u))
        // small star to the side of the crescent
        val sx = cx + 67f * u; val sy = 78f * u
        val star = androidx.compose.ui.graphics.Path().apply {
            for (i in 0 until 10) {
                val rr = (if (i % 2 == 0) 9f else 4f) * u
                val a = Math.toRadians((-90 + i * 36).toDouble())
                val px = sx + (rr * Math.cos(a)).toFloat(); val py = sy + (rr * Math.sin(a)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(star, Color(0xFFFFE9B8))
        val dunes = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, 190f * u)
            quadraticBezierTo(w * 60f / 390f, 168f * u, w * 120f / 390f, 184f * u)
            quadraticBezierTo(w * 185f / 390f, 200f * u, w * 250f / 390f, 180f * u)
            quadraticBezierTo(w * 320f / 390f, 172f * u, w, 186f * u)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(dunes, Color(0xFF0A1118))
    }
}
