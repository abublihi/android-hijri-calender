@file:OptIn(ExperimentalMaterial3Api::class)

package com.hijricalendar

import android.content.Context
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.text.font.FontWeight
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.height
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.abs

val ACCENTS = listOf(
    Color(0xFF0E7C66), Color(0xFF1E6FEB), Color(0xFF8E44AD), Color(0xFFD35400), Color(0xFFC2185B),
)

private fun fontOf(i: Int): FontFamily = when (i) {
    1 -> FontFamily.SansSerif
    2 -> FontFamily.Serif
    3 -> FontFamily.Monospace
    4 -> FontFamily.Cursive
    else -> PlexArabic
}

val PlexArabic = FontFamily(
    Font(R.font.ibmplexsansarabic_regular, FontWeight.Normal),
    Font(R.font.ibmplexsansarabic_medium, FontWeight.Medium),
    Font(R.font.ibmplexsansarabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibmplexsansarabic_bold, FontWeight.Bold),
)

/** Display face for titles and big numbers (month title, day number). */
val Amiri = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold),
)

private fun Typography.withFont(f: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = if (f === PlexArabic) Amiri else f),
    displayMedium = displayMedium.copy(fontFamily = if (f === PlexArabic) Amiri else f),
    displaySmall = displaySmall.copy(fontFamily = if (f === PlexArabic) Amiri else f),
    headlineLarge = headlineLarge.copy(fontFamily = if (f === PlexArabic) Amiri else f),
    headlineMedium = headlineMedium.copy(fontFamily = if (f === PlexArabic) Amiri else f),
    headlineSmall = headlineSmall.copy(fontFamily = if (f === PlexArabic) Amiri else f),
    titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f), bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f),
)

private fun Context.findActivity(): ComponentActivity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is ComponentActivity) return c
        c = c.baseContext
    }
    return null
}

/** A calm green-tinted palette built around the accent color. */
private fun buildScheme(dark: Boolean, accent: Color, amoled: Boolean): ColorScheme =
    if (!dark) lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = lerp(accent, Color.White, 0.82f),
        onPrimaryContainer = lerp(accent, Color.Black, 0.55f),
        secondary = Color(0xFF0F8F9E),
        secondaryContainer = Color(0xFFD2EEF1),
        onSecondaryContainer = Color(0xFF0A5C66),
        outline = Color(0xFF7A847F),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF7F6F1),
        surfaceContainerHighest = Color(0xFFE4E8E0),
        tertiary = Color(0xFF8F6410),
        onTertiary = Color.White,
        background = Color(0xFFF7F6F1),
        onBackground = Color(0xFF17201C),
        surface = Color(0xFFF7F6F1),
        onSurface = Color(0xFF17201C),
        surfaceVariant = Color(0xFFEFF1EA),
        onSurfaceVariant = Color(0xFF58635D),
        outlineVariant = Color(0xFFE2E5DD),
        error = Color(0xFFB3261E),
        surfaceContainer = Color(0xFFEFF1EA),
    ) else darkColorScheme(
        primary = lerp(accent, Color.White, 0.45f),
        onPrimary = Color(0xFF04281F),
        primaryContainer = lerp(accent, Color.Black, 0.55f),
        onPrimaryContainer = lerp(accent, Color.White, 0.8f),
        secondary = Color(0xFF5CC8D6),
        secondaryContainer = Color(0xFF0F3E45),
        onSecondaryContainer = Color(0xFFC4EEF3),
        outline = Color(0xFF8A948F),
        surfaceContainerLowest = if (amoled) Color(0xFF050606) else Color(0xFF161C19),
        surfaceContainerLow = if (amoled) Color(0xFF0A0C0B) else Color(0xFF121816),
        surfaceContainerHighest = Color(0xFF2A3430),
        tertiary = Color(0xFFE9B65A),
        onTertiary = Color(0xFF3A2600),
        background = if (amoled) Color.Black else Color(0xFF0E1311),
        onBackground = Color(0xFFE9EFEB),
        surface = if (amoled) Color.Black else Color(0xFF0E1311),
        onSurface = Color(0xFFE9EFEB),
        surfaceVariant = Color(0xFF1E2622),
        onSurfaceVariant = Color(0xFFA3B0A9),
        outlineVariant = Color(0xFF2A3430),
        error = Color(0xFFF28B82),
        surfaceContainer = if (amoled) Color(0xFF0A0C0B) else Color(0xFF161C19),
    )

@Composable
fun AppTheme(s: Settings, content: @Composable () -> Unit) {
    val dark = when (s.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val ctx = LocalContext.current
    val accent = ACCENTS[s.accent.coerceIn(0, ACCENTS.lastIndex)]
    val dynamic = s.accent == 5 && Build.VERSION.SDK_INT >= 31
    var scheme = when {
        dynamic && dark -> dynamicDarkColorScheme(ctx)
        dynamic -> dynamicLightColorScheme(ctx)
        else -> buildScheme(dark, accent, s.amoled)
    }
    if (dynamic && dark && s.amoled) scheme = scheme.copy(background = Color.Black, surface = Color.Black)

    // Keep the status bar and navigation bar icons readable against the app's own theme
    // (not the phone's), so a light app theme on a dark phone never gets white icons on white.
    SideEffect {
        val transparent = android.graphics.Color.TRANSPARENT
        ctx.findActivity()?.enableEdgeToEdge(
            statusBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
            navigationBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
        )
    }

    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * s.fontScale)) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MaterialTheme.typography.withFont(fontOf(s.fontFamily)),
            content = content,
        )
    }
}

@Composable
fun CalendarApp(vm: AppViewModel) {
    val s = vm.settings.collectAsState().value ?: return
    HijriEngine.method = s.method
    HijriEngine.adjust = s.adjust
    val events by vm.events.collectAsState()
    val onboarded = vm.onboarded.collectAsState().value ?: return
    AppTheme(s) {
        val dir = if (s.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides dir) {
            if (!onboarded) Onboarding(vm, s) else Root(vm, s, events)
        }
    }
}

/** What is on screen. [period] changes when the user moves to another month/year/day. */
private data class Screen(val view: AppView, val period: Long, val anchorDay: Long)

/**
 * A pager whose pages are absolute (month number, day number), so the page on screen is always
 * the page the title shows. Swiping reports the new page; changing [targetPage] scrolls to it.
 */
@Composable
private fun AbsPager(
    resetKey: Any,
    count: Int,
    targetPage: Int,
    onPage: (Int) -> Unit,
    content: @Composable (Int) -> Unit,
) {
    key(resetKey) {
        val state = rememberPagerState(initialPage = targetPage.coerceIn(0, count - 1)) { count }
        val target by rememberUpdatedState(targetPage)
        val report by rememberUpdatedState(onPage)
        // The user swiped to another page.
        LaunchedEffect(state) {
            snapshotFlow { state.settledPage }.collect { if (it != target) report(it) }
        }
        // Today / a date pick moved the target: scroll there.
        LaunchedEffect(targetPage) {
            val t = targetPage.coerceIn(0, count - 1)
            if (state.currentPage != t) {
                if (kotlin.math.abs(state.currentPage - t) > 3) state.scrollToPage(t) else state.animateScrollToPage(t)
            }
        }
        HorizontalPager(state = state, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page -> content(page) }
    }
}

private fun depth(v: AppView) = when (v) {
    AppView.YEAR -> 0
    AppView.MONTH, AppView.AGENDA -> 1
    AppView.DAY -> 2
    AppView.SETTINGS, AppView.STARS, AppView.NAWH -> 0
}

/** Screens that open over the tabs like a page: settings and the star details. */
private fun isPage(v: AppView) = v == AppView.SETTINGS || v == AppView.NAWH

@Composable
private fun Root(vm: AppViewModel, s: Settings, events: List<EventEntity>) {
    var view by rememberSaveable {
        mutableStateOf(
            when (s.landing) { 0 -> AppView.YEAR; 2 -> AppView.AGENDA; else -> AppView.MONTH }
        )
    }
    var dayReturn by rememberSaveable { mutableStateOf(AppView.MONTH) }
    var anchorDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    // The selected-day highlight only shows after the user picked a day (or pressed Today), not after swiping.
    var showSel by remember { mutableStateOf(true) }
    var showLayers by remember { mutableStateOf(false) }
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
    var jumpTick by remember { mutableStateOf(0) }
    val anchor = LocalDate.ofEpochDay(anchorDay)
    var viewing by remember { mutableStateOf<EventEntity?>(null) }
    var editing by remember { mutableStateOf<EventEntity?>(null) }
    var settingsReturn by rememberSaveable { mutableStateOf(AppView.MONTH) }
    var nawhIdx by rememberSaveable { mutableStateOf(0) }

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val today = LocalDate.now()
    val newReq by vm.newEventRequest.collectAsState()

    fun newEvent(day: LocalDate): EventEntity {
        // Starts at the next half hour from now, lasts one hour, and never runs past midnight.
        val n = java.time.LocalTime.now()
        val start = ((n.hour * 60 + n.minute) / 30 + 1) * 30
        val st = start.coerceAtMost(23 * 60)
        val en = (st + 60).coerceAtMost(23 * 60 + 59)
        return EventEntity(title = "", startDay = day.toEpochDay(), endDay = day.toEpochDay(), startMin = st, endMin = en, allDay = false, reminders = s.defaultReminders)
    }
    val openReq by vm.openDayRequest.collectAsState()
    LaunchedEffect(newReq) { if (newReq > 0) editing = newEvent(LocalDate.now()) }
    fun openDay(d: LocalDate) {
        showSel = true
        anchorDay = d.toEpochDay()
        if (view != AppView.DAY) dayReturn = view
        view = AppView.DAY
    }
    LaunchedEffect(openReq) {
        openReq?.let { openDay(LocalDate.ofEpochDay(it)); vm.openDayRequest.value = null }
    }
    fun periodOf(v: AppView, a: LocalDate): Long = when (v) {
        AppView.YEAR -> s.yearStart(a).toEpochDay()
        AppView.MONTH, AppView.AGENDA -> s.monthOf(a).first.toEpochDay()
        AppView.DAY -> a.toEpochDay()
        AppView.SETTINGS, AppView.STARS, AppView.NAWH -> 0L
    }

    val isSub = isPage(view)
    fun goBack() {
        view = when (view) {
            AppView.DAY -> dayReturn
            AppView.NAWH -> AppView.STARS
            else -> settingsReturn
        }
    }
    BackHandler(enabled = view == AppView.DAY || isSub) { goBack() }

    val sH = rememberUpdatedState(s)
    val eventsH = rememberUpdatedState(events)
    val anchorH = rememberUpdatedState(anchor)
    val screen = Screen(view, periodOf(view, anchor), anchorDay)
    val titleBlock: Pair<String, String?> = when (view) {
        AppView.YEAR -> s.yearTitle(today) to s.yearSubtitle(today)
        AppView.MONTH, AppView.AGENDA -> s.monthOf(anchor).let { it.title to s.monthSubtitle(it) }
        AppView.DAY -> s.primaryText(anchor) to (s.dowName(anchor.dayOfWeek) + (s.secondaryText(anchor)?.let { " · $it" } ?: ""))
        AppView.SETTINGS -> s.t("Settings", "الإعدادات") to null
        AppView.STARS -> s.t("Stars", "النجوم") to s.t("The traditional star calendar", "التقويم التراثي · السنة السهيلية")
        AppView.NAWH -> NAWHS[nawhIdx].name(s) to SEASONS[NAWHS[nawhIdx].season].name(s)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    AnimatedContent(
                        targetState = titleBlock,
                        transitionSpec = { fadeIn(tween(160, delayMillis = 100)) togetherWith fadeOut(tween(90)) },
                        label = "title",
                    ) { t -> TitleBlock(t.first, t.second) }
                },
                navigationIcon = {
                    if (view == AppView.DAY || isSub) {
                        IconButton(onClick = { goBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.t("Back", "رجوع"))
                        }
                    }
                },
                actions = {
                    if (view == AppView.DAY) {
                        IconButton(onClick = { anchorDay = s.shift(anchor, view, -1).toEpochDay() }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = s.t("Previous day", "اليوم السابق"))
                        }
                        IconButton(onClick = { anchorDay = s.shift(anchor, view, 1).toEpochDay() }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = s.t("Next day", "اليوم التالي"))
                        }
                    }
                    if (!isSub && view != AppView.STARS) {
                        val todayLabel = s.t("Today", "اليوم")
                        val todayNum = if (s.hijriPrimary) HijriEngine.toHijri(today).day else today.dayOfMonth
                        TodayButton(
                            s.num(todayNum), todayLabel,
                            onClick = {
                                showSel = true
                                jumpTick++
                                anchorDay = today.toEpochDay()
                                // From the year overview, Today opens the month of today.
                                if (view == AppView.YEAR) view = AppView.MONTH
                            },
                        )
                    }
                    if (view == AppView.MONTH || view == AppView.YEAR || view == AppView.AGENDA) {
                        IconButton(onClick = { showLayers = true }) {
                            Icon(Icons.Default.Menu, contentDescription = s.t("Layers", "الطبقات"))
                        }
                    }
                    if (!isSub && view != AppView.DAY) {
                        IconButton(onClick = { settingsReturn = view; view = AppView.SETTINGS }) {
                            Icon(Icons.Default.SettingsIcon, contentDescription = s.t("Settings", "الإعدادات"))
                        }
                    }
                },
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = view != AppView.DAY && !isSub && !wide,
                enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160)),
            ) {
                PillNav(
                    view,
                    listOf(
                        Triple(AppView.MONTH, s.t("Month", "الشهر")) { Icon(Icons.Default.DateRange, contentDescription = null) },
                        Triple(AppView.YEAR, s.t("Year", "السنة")) { YearIcon() },
                        Triple(AppView.AGENDA, s.t("Agenda", "الأجندة")) { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        Triple(AppView.STARS, s.t("Stars", "النجوم")) { Icon(Icons.Default.Star, contentDescription = null) },
                    ),
                ) { view = it }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !isSub && view != AppView.YEAR && view != AppView.STARS,
                enter = scaleIn(tween(220)) + fadeIn(tween(200)),
                exit = scaleOut(tween(160)) + fadeOut(tween(120)),
            ) {
                FloatingActionButton(
                    onClick = { editing = newEvent(anchor) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(6.dp, 6.dp, 8.dp, 8.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = s.t("New event", "حدث جديد"))
                }
            }
        },
    ) { pad ->
      Row(Modifier.padding(pad).fillMaxSize()) {
        if (wide && view != AppView.DAY && !isSub) {
            androidx.compose.material3.NavigationRail(containerColor = MaterialTheme.colorScheme.background) {
                listOf(
                    Triple(AppView.MONTH, s.t("Month", "الشهر"), Icons.Default.DateRange),
                    Triple(AppView.YEAR, s.t("Year", "السنة"), null),
                    Triple(AppView.AGENDA, s.t("Agenda", "الأجندة"), Icons.AutoMirrored.Filled.List),
                    Triple(AppView.STARS, s.t("Stars", "النجوم"), Icons.Default.Star),
                ).forEach { (v, label, icon) ->
                    androidx.compose.material3.NavigationRailItem(
                        selected = view == v,
                        onClick = { view = v },
                        icon = { if (icon != null) Icon(icon, contentDescription = null) else YearIcon() },
                        label = { Text(label) },
                    )
                }
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxSize()
        ) {
            AnimatedContent(
                targetState = screen,
                contentKey = { it.view to 0L },
                transitionSpec = {
                    val from = initialState
                    val to = targetState
                    if (from.view == to.view) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else if (from.view == to.view) {
                        // Same screen, another month / year / day: slide sideways.
                        var dir = if (to.period >= from.period) 1 else -1
                        if (rtl) dir = -dir
                        ContentTransform(
                            targetContentEnter = slideInHorizontally(tween(300)) { it * dir } + fadeIn(tween(300)),
                            initialContentExit = slideOutHorizontally(tween(300)) { -it * dir } + fadeOut(tween(200)),
                        )
                    } else if (isPage(from.view) || isPage(to.view)) {
                        // Settings slides over the calendar like a page; the calendar stays still underneath.
                        val opening = isPage(to.view)
                        val dir = (if (opening) 1 else -1) * (if (rtl) -1 else 1)
                        ContentTransform(
                            targetContentEnter = if (opening) slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it * dir }
                            else fadeIn(tween(300)),
                            initialContentExit = if (opening) fadeOut(tween(300, delayMillis = 100))
                            else slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it * dir },
                            targetContentZIndex = if (opening) 1f else 0f,
                            sizeTransform = null,
                        )
                    } else if (depth(to.view) > depth(from.view)) {
                        // Going deeper (year > month > day): zoom in.
                        (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.92f)) togetherWith
                            (fadeOut(tween(200)) + scaleOut(tween(260), targetScale = 1.06f))
                    } else {
                        // Coming back: zoom out.
                        (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 1.06f)) togetherWith
                            (fadeOut(tween(200)) + scaleOut(tween(260), targetScale = 0.92f))
                    }
                },
                label = "screen",
            ) { sc ->
                // This lambda can outlive the composition that created it, so read the latest values.
                val s = sH.value
                val events = eventsH.value
                val anchor = anchorH.value
                val a = LocalDate.ofEpochDay(sc.anchorDay)
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                when (sc.view) {
                    AppView.YEAR -> YearScreen(
                        s, today, today, events,
                        // The year overview always shows the current year. Tapping a day or month opens that month.
                        onDay = { showSel = true; anchorDay = it.toEpochDay(); view = AppView.MONTH },
                        onMonth = { showSel = false; anchorDay = it.toEpochDay(); view = AppView.MONTH },
                    )
                    AppView.MONTH -> Row(Modifier.fillMaxSize()) {
                      androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxSize()) {
                        val base = remember(s.mode, s.method, s.adjust) { s.monthIndex(today) - 1800 }
                        AbsPager(
                            resetKey = Triple(s.mode, s.method, s.adjust),
                            count = 3600,
                            targetPage = s.monthIndex(anchor) - base,
                            onPage = { p ->
                                val first = s.monthStartOf(base + p)
                                showSel = false
                                anchorDay = (if (s.monthIndex(today) == base + p) today else first).toEpochDay()
                            },
                        ) { p ->
                            MonthScreen(
                                s, s.monthStartOf(base + p), today, events, selectedDay = if (showSel) anchor else null,
                                onDay = { d -> if (showSel && d == anchor) openDay(d) else { showSel = true; anchorDay = d.toEpochDay() } },
                            )
                        }
                        if (showSel && !wide) {
                            DaySheet(
                                s, anchor, today, events,
                                onOpen = { openDay(anchor) },
                                onEvent = { viewing = it },
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                      }
                      // Foldables and tablets: the day sits in a pane beside the month.
                      if (wide && showSel) {
                          DaySheet(
                              s, anchor, today, events,
                              onOpen = { openDay(anchor) },
                              onEvent = { viewing = it },
                              modifier = Modifier.width(360.dp),
                          )
                      }
                    }
                    AppView.AGENDA -> AgendaScreen(
                        s, today, events, jumpTick,
                        onVisibleDay = { d -> if (s.monthIndex(d) != s.monthIndex(anchorH.value)) anchorDay = d.toEpochDay() },
                        onOpenDay = { openDay(it) },
                        onEvent = { viewing = it },
                    )
                    AppView.DAY -> {
                        val dayBase = today.toEpochDay() - 10_000L
                        AbsPager(
                            resetKey = AppView.DAY,
                            count = 20_001,
                            targetPage = (anchor.toEpochDay() - dayBase).toInt(),
                            onPage = { p -> anchorDay = dayBase + p },
                        ) { p ->
                            DayScreen(s, LocalDate.ofEpochDay(dayBase + p), today, events, onEvent = { viewing = it })
                        }
                    }
                    AppView.SETTINGS -> SettingsScreen(vm, s)
                    AppView.STARS -> StarsScreen(
                        s, today,
                        onOpenNawh = { nawhIdx = it; view = AppView.NAWH },
                        onOpenSettings = { settingsReturn = AppView.STARS; view = AppView.SETTINGS },
                    )
                    AppView.NAWH -> NawhScreen(s, today, nawhIdx)
                }
                }
            }
        }
      }
    }

    if (showLayers) LayersSheet(vm, s) { showLayers = false }

    viewing?.let { e ->
        EventDetails(
            s, e,
            onEdit = { viewing = null; editing = e },
            onDelete = { vm.delete(e); viewing = null },
            onDismiss = { viewing = null },
        )
    }

    editing?.let { e ->
        EventEditor(
            s, e,
            onSave = { vm.save(it); editing = null },
            onDismiss = { editing = null },
        )
    }

    SyncDialogs(vm, s)
}

/** Dialogs that can appear on top of any screen: events shared as .ics. */
@Composable
private fun SyncDialogs(vm: AppViewModel, s: Settings) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pending by vm.pendingImport.collectAsState()
    val file by vm.syncFile.collectAsState()

    pending?.let { list ->
        AlertDialog(
            onDismissRequest = { vm.cancelImport() },
            title = { Text(if (list.isEmpty()) s.t("Nothing to import", "لا شيء للاستيراد") else s.t("Import ${list.size} events?", "استيراد ${s.num(list.size)} حدث؟")) },
            text = {
                if (list.isEmpty()) {
                    Text(s.t("No new events were found in this file.", "لم يُعثر على أحداث جديدة في هذا الملف."))
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        list.take(8).forEach { e ->
                            val d = LocalDate.ofEpochDay(e.startDay)
                            Text("• ${e.title}", fontWeight = FontWeight.SemiBold)
                            Text(
                                s.primaryText(d) + if (e.allDay) "" else " · " + s.timeText(e.startMin),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        if (list.size > 8) Text(s.t("and ${list.size - 8} more", "و${s.num(list.size - 8)} أخرى"))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { if (list.isEmpty()) vm.cancelImport() else vm.confirmImport() }) {
                    Text(if (list.isEmpty()) s.t("OK", "موافق") else s.t("Import", "استيراد"))
                }
            },
            dismissButton = if (list.isEmpty()) null else ({ TextButton(onClick = { vm.cancelImport() }) { Text(s.t("Cancel", "إلغاء")) } }),
        )
    }
}

@Composable
private fun TitleBlock(title: String, subtitle: String?) {
    Column {
        Text(title, fontFamily = Amiri, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** Four outlined rounded squares in a 2 x 2 grid, as in the design. */
@Composable
private fun YearIcon() {
    val c = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        val side = 7f * u
        val line = Stroke(width = 1.8f * u)
        for (r in 0 until 2) for (col in 0 until 2) {
            drawRoundRect(
                color = c,
                topLeft = Offset((3f + col * 11f) * u, (3f + r * 11f) * u),
                size = Size(side, side),
                cornerRadius = CornerRadius(1.5f * u),
                style = line,
            )
        }
    }
}

/** Today shortcut: a little calendar page showing today's number. */
@Composable
private fun TodayButton(number: String, description: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .padding(horizontal = 6.dp)
            .size(40.dp)
            .semantics { contentDescription = description }
            .clip(RoundedCornerShape(10.dp))
            .border(2.dp, cs.primary, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().height(10.dp).background(cs.primary))
        Text(
            number,
            modifier = Modifier.align(Alignment.Center).padding(top = 8.dp),
            color = cs.primary, fontWeight = FontWeight.Bold, fontSize = 15.sp,
        )
    }
}

/** Floating pill navigation: the selected item shows its label inside a tinted capsule. */
@Composable
private fun PillNav(
    current: AppView,
    items: List<Triple<AppView, String, @Composable () -> Unit>>,
    onPick: (AppView) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 88.dp, bottom = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(32.dp),
            color = cs.surfaceContainer,
            shadowElevation = 8.dp,
            tonalElevation = 0.dp,
        ) {
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                items.forEach { (v, label, icon) ->
                    val sel = v == current
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(26.dp))
                            .background(if (sel) cs.primaryContainer else Color.Transparent)
                            .clickable { onPick(v) }
                            .padding(horizontal = if (sel) 14.dp else 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.material3.LocalContentColor provides (if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant),
                        ) {
                            icon()
                            if (sel) Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onPrimaryContainer, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** What to draw on the calendar: the layers of general events and stars. */
@Composable
private fun LayersSheet(vm: AppViewModel, s: Settings, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    @Composable
    fun Row2(title: String, on: Boolean, set: (Boolean) -> Unit) {
        Row(
            Modifier.fillMaxWidth().clickable { set(!on) }.padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f), fontSize = 16.sp, color = cs.onSurface)
            androidx.compose.material3.Switch(checked = on, onCheckedChange = set)
        }
    }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                s.t("Layers", "الطبقات"), Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                fontFamily = Amiri, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = cs.primary,
            )
            Row2(s.t("Islamic occasions", "المناسبات الإسلامية"), s.occasions) { vm.put(K.occasions, it) }
            Row2(s.t("White days", "الأيام البيض"), s.whiteDays) { vm.put(K.whiteDays, it) }
            Row2(s.t("Season line", "سطر الموسم"), s.starsSeason) { vm.put(K.starsSeason, it) }
            Row2(s.t("Star of the day", "نجم اليوم"), s.starsNawh) { vm.put(K.starsNawh, it) }
        }
    }
}
