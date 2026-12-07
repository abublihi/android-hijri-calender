@file:OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import kotlinx.coroutines.coroutineScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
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
private fun buildScheme(dark: Boolean, accent: Color, amoled: Boolean): ColorScheme {
    // The default green uses the exact tokens of docs/design/tokens.json; other accents are derived.
    val green = accent == ACCENTS[0]
    return if (!dark) lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = if (green) Color(0xFFD3EEE4) else lerp(accent, Color.White, 0.82f),
        onPrimaryContainer = if (green) Color(0xFF05382D) else lerp(accent, Color.Black, 0.55f),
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
        primary = if (green) Color(0xFF5FD0B4) else lerp(accent, Color.White, 0.45f),
        onPrimary = Color(0xFF04281F),
        primaryContainer = if (green) Color(0xFF174D40) else lerp(accent, Color.Black, 0.55f),
        onPrimaryContainer = if (green) Color(0xFFC4F3E4) else lerp(accent, Color.White, 0.8f),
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
}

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

/** How a screen change was started; it picks the transition (docs/design: الانتقالات). */
private enum class How { TAB, DEEPER, CARD, CARD_BACK, ZOOM }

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
    // The agenda opened from the month's day card: which day it opens on, and Back returns to the month.
    var agendaFocus by rememberSaveable { mutableStateOf<Long?>(null) }
    // How the last screen change happened, so it gets the matching transition.
    var how by remember { mutableStateOf(How.TAB) }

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
        how = How.DEEPER
        showSel = true
        anchorDay = d.toEpochDay()
        if (view != AppView.DAY) dayReturn = view
        view = AppView.DAY
    }
    LaunchedEffect(openReq) {
        // From a widget: the month with that day selected; its card's timeline button opens the day view.
        openReq?.let {
            how = How.TAB; agendaFocus = null; showSel = true
            anchorDay = it; view = AppView.MONTH
            vm.openDayRequest.value = null
        }
    }
    fun periodOf(v: AppView, a: LocalDate): Long = when (v) {
        AppView.YEAR -> s.yearStart(a).toEpochDay()
        AppView.MONTH, AppView.AGENDA -> s.monthOf(a).first.toEpochDay()
        AppView.DAY -> a.toEpochDay()
        AppView.SETTINGS, AppView.STARS, AppView.NAWH -> 0L
    }

    val isSub = isPage(view)
    fun goBack() {
        if (view == AppView.DAY) how = How.DEEPER
        view = when (view) {
            AppView.DAY -> dayReturn
            AppView.NAWH -> AppView.STARS
            else -> settingsReturn
        }
    }
    BackHandler(enabled = view == AppView.DAY || isSub) { goBack() }
    BackHandler(enabled = view == AppView.AGENDA && agendaFocus != null) {
        how = How.CARD_BACK; agendaFocus = null; view = AppView.MONTH
    }
    fun pickTab(v: AppView) { how = How.TAB; agendaFocus = null; view = v }
    fun openAgendaOn(d: LocalDate) { how = How.CARD; anchorDay = d.toEpochDay(); agendaFocus = d.toEpochDay(); view = AppView.AGENDA }

    val sH = rememberUpdatedState(s)
    val eventsH = rememberUpdatedState(events)
    val anchorH = rememberUpdatedState(anchor)
    val screen = Screen(view, periodOf(view, anchor), anchorDay)
    val titleBlock: Pair<String, String?> = when (view) {
        AppView.YEAR -> s.yearTitle(today) to s.yearSubtitle(today)
        AppView.MONTH, AppView.AGENDA -> s.monthOf(anchor).let { it.title to s.monthSubtitle(it) }
        // The day shows its own large title inside the page (it moves with the swipe).
        AppView.DAY -> "" to null
        AppView.SETTINGS -> s.t("Settings", "الإعدادات") to null
        AppView.STARS -> s.t("Stars", "النجوم") to s.t("The traditional star calendar", "التقويم التراثي · السنة السهيلية")
        AppView.NAWH -> NAWHS[nawhIdx].name(s) to SEASONS[NAWHS[nawhIdx].season].name(s)
    }

    val rootView = androidx.compose.ui.platform.LocalView.current
    val rootW = rootView.width.toFloat().coerceAtLeast(1f)
    val rootH = rootView.height.toFloat().coerceAtLeast(1f)
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    // The pill and + float over the content (design: floating nav); screens add [LocalBarInset] at their end.
    val barVisible = !isSub && !wide
    var barH by remember { mutableStateOf(0.dp) }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The app's own background under everything, so no strip of the window's (light grey) background shows
    // beside the rail, under the status bar or by the camera cut-out on a phone on its side.
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).recordTaps()) {
    // The content keeps clear of a camera cut-out at the side (phone on its side); the background goes under it.
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout.only(androidx.compose.foundation.layout.WindowInsetsSides.Horizontal))) {
    if (wide && view != AppView.DAY && !isSub) {
        // The rail runs the full height, beside the app bar too (as in Material's layout), so the add button
        // and all four tabs fit on a phone on its side. Low screens also get a smaller button and only the
        // chosen tab's label; the rail scrolls if it still does not fit, so no tab is ever out of reach.
        val lowRail = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 500
        androidx.compose.material3.NavigationRail(
            // The background reaches under the status bar and the navigation bar too.
            modifier = Modifier.fillMaxHeight().background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding(),
            containerColor = MaterialTheme.colorScheme.background,
            // The add button heads the rail, beside the tabs, as on phones it sits beside the pill.
            header = {
                Box(Modifier.padding(top = 4.dp, bottom = if (lowRail) 4.dp else 12.dp)) {
                    AddButton(s, size = if (lowRail) 48.dp else 56.dp) { editing = newEvent(anchor) }
                }
            },
        ) {
            listOf(
                Triple(AppView.MONTH, s.t("Month", "الشهر"), Ic.cal),
                Triple(AppView.YEAR, s.t("Year", "السنة"), null),
                Triple(AppView.AGENDA, s.t("Agenda", "الأجندة"), Ic.agenda),
                Triple(AppView.STARS, s.t("Stars", "النجوم"), Ic.star),
            ).forEach { (v, label, icon) ->
                androidx.compose.material3.NavigationRailItem(
                    selected = view == v,
                    onClick = { pickTab(v) },
                    icon = { if (icon != null) Icon(icon, contentDescription = null) else YearIcon() },
                    label = { Text(label) },
                    alwaysShowLabel = !lowRail,
                )
            }
        }
    }
    Scaffold(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // The star page draws its own night header with the back button.
            // Design app bar: title and subtitle on the start side, 44 dp tiles on the end (padding 16/16/6).
            if (view != AppView.NAWH) Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(start = if (view == AppView.DAY || isSub) 4.dp else 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (view == AppView.DAY || isSub) {
                    IconButton(onClick = { goBack() }) {
                        Icon(Ic.back, contentDescription = s.t("Back", "رجوع"))
                    }
                }
                Box(Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = titleBlock,
                        transitionSpec = { fadeIn(tween(160, delayMillis = 100)) togetherWith fadeOut(tween(90)) },
                        label = "title",
                    ) { t -> TitleBlock(t.first, t.second) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (view == AppView.DAY) {
                            BarTile(s.t("Previous day", "اليوم السابق"), onClick = { anchorDay = s.shift(anchor, view, -1).toEpochDay() }) {
                                Icon(Ic.chevBack, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                            BarTile(s.t("Next day", "اليوم التالي"), onClick = { anchorDay = s.shift(anchor, view, 1).toEpochDay() }) {
                                Icon(Ic.chevForward, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                        }
                        if (view == AppView.MONTH || view == AppView.YEAR || view == AppView.AGENDA) {
                            BarTile(s.t("Layers", "الطبقات"), onClick = { showLayers = true }) {
                                Icon(Ic.layers, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                        }
                        if (!isSub && view != AppView.STARS && view != AppView.DAY) {
                            val todayNum = if (s.hijriPrimary) HijriEngine.toHijri(today).day else today.dayOfMonth
                            BarTile(s.t("Today", "اليوم"), outlined = true, onClick = {
                                showSel = true
                                jumpTick++
                                anchorDay = today.toEpochDay()
                                // From the year overview, Today opens the month of today.
                                if (view == AppView.YEAR) { how = How.TAB; view = AppView.MONTH }
                                if (view == AppView.AGENDA) agendaFocus = null
                            }) { Text(s.num(todayNum), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                        }
                        if (!isSub && view != AppView.DAY) {
                            BarTile(s.t("Settings", "الإعدادات"), onClick = { how = How.TAB; settingsReturn = view; view = AppView.SETTINGS }) {
                                Icon(Ic.gear, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                        }
                }
            }
        },
        // Wide screens: the add button sits at the top of the navigation rail (see below); the day view has
        // no rail, so there it floats.
        floatingActionButton = {
            if (wide && view == AppView.DAY && !isSub) AddButton(s) { editing = newEvent(anchor) }
        },
    ) { pad ->
      Row(
          Modifier
              .padding(top = if (view == AppView.NAWH) 0.dp else pad.calculateTopPadding(), bottom = if (barVisible) 0.dp else navBottom)
              .fillMaxSize(),
      ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxSize()
        ) {
          androidx.compose.runtime.CompositionLocalProvider(LocalBarInset provides if (barVisible) barH else 0.dp) {
            AnimatedContent(
                targetState = screen,
                contentKey = { it.view to 0L },
                transitionSpec = {
                    val from = initialState
                    val to = targetState
                    val ease = FastOutSlowInEasing
                    if (from.view == to.view) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else if (isPage(from.view) || isPage(to.view)) {
                        // Settings slides over the calendar like a page; the calendar stays still underneath.
                        val opening = isPage(to.view)
                        val dir = (if (opening) 1 else -1) * (if (rtl) -1 else 1)
                        ContentTransform(
                            targetContentEnter = if (opening) slideInHorizontally(tween(300, easing = ease)) { it * dir }
                            else fadeIn(tween(300)),
                            initialContentExit = if (opening) fadeOut(tween(300, delayMillis = 100))
                            else slideOutHorizontally(tween(300, easing = ease)) { -it * dir },
                            targetContentZIndex = if (opening) 1f else 0f,
                            sizeTransform = null,
                        )
                    } else if (how == How.CARD && to.view == AppView.AGENDA) {
                        // The day card grows upward into the agenda; the month shrinks a little and fades under it.
                        ContentTransform(
                            targetContentEnter = slideInVertically(tween(380, easing = ease)) { it * 45 / 100 } + fadeIn(tween(220)),
                            initialContentExit = scaleOut(tween(380, easing = ease), targetScale = 0.96f, transformOrigin = TransformOrigin(0.5f, 0f)) + fadeOut(tween(300)),
                            targetContentZIndex = 1f,
                            sizeTransform = null,
                        )
                    } else if (how == How.CARD_BACK && to.view == AppView.MONTH) {
                        ContentTransform(
                            targetContentEnter = scaleIn(tween(380, easing = ease), initialScale = 0.96f, transformOrigin = TransformOrigin(0.5f, 0f)) + fadeIn(tween(300)),
                            initialContentExit = slideOutVertically(tween(340, easing = ease)) { it * 45 / 100 } + fadeOut(tween(260)),
                            targetContentZIndex = 0f,
                            sizeTransform = null,
                        )
                    } else if (how == How.ZOOM && from.view == AppView.YEAR && to.view == AppView.MONTH) {
                        // The month card of the year grows from where it was tapped into the month.
                        val origin = TransformOrigin((TapOrigin.x / rootW).coerceIn(0f, 1f), (TapOrigin.y / rootH).coerceIn(0f, 1f))
                        ContentTransform(
                            targetContentEnter = scaleIn(tween(400, easing = ease), initialScale = 0.3f, transformOrigin = origin) + fadeIn(tween(250)),
                            initialContentExit = scaleOut(tween(400, easing = ease), targetScale = 1.04f) + fadeOut(tween(250)),
                            targetContentZIndex = 1f,
                            sizeTransform = null,
                        )
                    } else if (how == How.DEEPER || (from.view == AppView.DAY)) {
                        if (depth(to.view) > depth(from.view)) {
                            (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.92f)) togetherWith
                                (fadeOut(tween(200)) + scaleOut(tween(260), targetScale = 1.06f))
                        } else {
                            (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 1.06f)) togetherWith
                                (fadeOut(tween(200)) + scaleOut(tween(260), targetScale = 0.92f))
                        }
                    } else {
                        // Tabs: fade through, the new screen rising 8 dp (out 90 ms, in 210 ms).
                        ContentTransform(
                            targetContentEnter = fadeIn(tween(210, delayMillis = 90)) + slideInVertically(tween(300, easing = ease)) { (8 * density).toInt() },
                            initialContentExit = fadeOut(tween(90)),
                            sizeTransform = null,
                        )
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
                        onDay = { how = How.ZOOM; showSel = true; anchorDay = it.toEpochDay(); view = AppView.MONTH },
                        onMonth = { how = How.ZOOM; showSel = true; anchorDay = it.toEpochDay(); view = AppView.MONTH },
                    )
                    AppView.MONTH -> androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Foldables: the month keeps most of the width (about 60 %), so weekday names and both
                    // day numbers have room; the day pane takes the rest, within 260–380 dp.
                    val dayPaneW = (maxWidth * 0.4f).coerceIn(260.dp, 380.dp)
                    // Short screens (a phone on its side, a small phone with large text): the grid and the day
                    // card scroll together instead of the grid being cut at the bottom and the card squeezed away.
                    val fullGrid = 28.dp * gridScale() + (monthCell() + 2.dp) * 6
                    val short = if (wide) maxHeight < fullGrid else maxHeight < fullGrid + 200.dp
                    Row(Modifier.fillMaxSize()) {
                      Column(
                          Modifier.weight(1f).then(if (short) Modifier.fillMaxHeight().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()),
                      ) {
                        val base = remember(s.mode, s.method, s.adjust) { s.monthIndex(today) - 1800 }
                        // The grid keeps its natural height (68 dp days); the day card fills the rest below it.
                        val first = s.monthOf(anchor).first
                        val rowsShown = (s.offset(first) + s.monthOf(anchor).len + 6) / 7
                        val cellH = monthCell()
                        val gridH by androidx.compose.animation.core.animateDpAsState(
                            28.dp * gridScale() + (cellH + 2.dp) * rowsShown, tween(220), label = "gridH",
                        )
                        Box(Modifier.fillMaxWidth().height(gridH)) {
                            AbsPager(
                                resetKey = Triple(s.mode, s.method, s.adjust),
                                count = 3600,
                                targetPage = s.monthIndex(anchor) - base,
                                onPage = { p ->
                                    val first = s.monthStartOf(base + p)
                                    // A month always has a chosen day: today in this month, otherwise the 1st.
                                    showSel = true
                                    anchorDay = (if (s.monthIndex(today) == base + p) today else first).toEpochDay()
                                },
                            ) { p ->
                                MonthScreen(
                                    s, s.monthStartOf(base + p), today, events, selectedDay = if (showSel) anchor else null,
                                    onDay = { d -> if (showSel && d == anchor) openDay(d) else { showSel = true; anchorDay = d.toEpochDay() } },
                                )
                            }
                        }
                        if (!wide) {
                            DaySheet(
                                s, anchor, today, events,
                                onAgenda = { openAgendaOn(anchor) },
                                onEvent = { viewing = it },
                                modifier = if (short) Modifier.padding(top = 4.dp) else Modifier.weight(1f).padding(top = 4.dp),
                                scroll = !short,
                                onToday = { jumpTick++; anchorDay = today.toEpochDay() },
                                onTimeline = { openDay(anchor) },
                            )
                        }
                      }
                      // Foldables and tablets: the day sits in a pane beside the month.
                      if (wide) {
                          DaySheet(
                              s, anchor, today, events,
                              onAgenda = { openAgendaOn(anchor) },
                              onEvent = { viewing = it },
                              modifier = Modifier.width(dayPaneW).fillMaxHeight(),
                              onToday = { jumpTick++; anchorDay = today.toEpochDay() },
                              onTimeline = { openDay(anchor) },
                          )
                      }
                    }
                    }
                    AppView.AGENDA -> AgendaScreen(
                        s, today, events, jumpTick,
                        onVisibleDay = { d -> if (s.monthIndex(d) != s.monthIndex(anchorH.value)) anchorDay = d.toEpochDay() },
                        onOpenDay = { openDay(it) },
                        onEvent = { viewing = it },
                        focusDay = agendaFocus?.let { LocalDate.ofEpochDay(it) },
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
                        onOpenNawh = { how = How.TAB; nawhIdx = it; view = AppView.NAWH },
                        onOpenSettings = { how = How.TAB; settingsReturn = AppView.STARS; view = AppView.SETTINGS },
                    )
                    AppView.NAWH -> NawhScreen(s, today, nawhIdx, onBack = { goBack() }, onOpen = { nawhIdx = it })
                }
                }
            }
          }
        }
      }
    }
    }
    AnimatedVisibility(
        visible = barVisible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160)),
    ) {
        val bg = MaterialTheme.colorScheme.background
        val dens = androidx.compose.ui.platform.LocalDensity.current
        // A soft fade under the bar, so text passing beneath it gives way instead of clashing with the icons.
        Box(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { barH = with(dens) { it.size.height.toDp() } }
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(bg.copy(alpha = 0f), bg.copy(alpha = 0.55f), bg.copy(alpha = 0.8f))))
                .padding(top = 20.dp),
        ) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PillNav(
                        if (view == AppView.DAY) dayReturn else view,
                        listOf(
                            Triple(AppView.MONTH, s.t("Month", "الشهر")) { Icon(Ic.cal, contentDescription = null, modifier = Modifier.size(24.dp)) },
                            Triple(AppView.YEAR, s.t("Year", "السنة")) { YearIcon() },
                            Triple(AppView.AGENDA, s.t("Agenda", "الأجندة")) { Icon(Ic.agenda, contentDescription = null, modifier = Modifier.size(24.dp)) },
                            Triple(AppView.STARS, s.t("Stars", "النجوم")) { Icon(Ic.star, contentDescription = null, modifier = Modifier.size(24.dp)) },
                        ),
                        Modifier.weight(1f),
                    ) { pickTab(it) }
                    // The add button sits beside the pill on every tab, so the pill never changes width.
                    AddButton(s) { editing = newEvent(anchor) }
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
            title = { Text(if (list.isEmpty()) s.t("Nothing to import", "لا شيء للاستيراد") else s.t("Import ${s.eventCount(list.size)}?", "استيراد ${s.eventCount(list.size)}؟")) },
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
    if (title.isEmpty()) return
    // Long month names shrink to fit beside the buttons instead of being cut ("جمادى الآخرة ١٤٤٨").
    var size by remember(title) { mutableStateOf(30f) }
    var ready by remember(title) { mutableStateOf(false) }
    Column {
        // A fixed line box: a long name drawn smaller must not make the bar shorter, or the month grid below
        // moves up and down while swiping between months.
        Box(Modifier.height(42.dp), contentAlignment = Alignment.CenterStart) {
            Text(
                title, fontFamily = Amiri, fontSize = size.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false, style = Tight,
                // The fixed box keeps the bar's height; Amiri's long tails («م», «ى», «إ») draw past it, not cut.
                overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
                modifier = Modifier.drawWithContent { if (ready) drawContent() },
                onTextLayout = { r -> if (r.didOverflowWidth && size > 12f) size -= 1.5f else ready = true },
            )
        }
        if (subtitle != null) {
            // The subtitle also shrinks rather than losing its year off the end («فبراير (٢) – مارس (٣) ٢٠٢٧»).
            var subSize by remember(subtitle) { mutableStateOf(12.5f) }
            var subReady by remember(subtitle) { mutableStateOf(false) }
            Text(
                subtitle, fontSize = subSize.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, softWrap = false,
                modifier = Modifier.drawWithContent { if (subReady) drawContent() },
                onTextLayout = { r -> if (r.didOverflowWidth && subSize > 7f) subSize -= 0.5f else subReady = true },
            )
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

/** The 64 dp add button: an accent circle with a soft shadow, beside the pill on every tab. */
@Composable
private fun AddButton(s: Settings, size: androidx.compose.ui.unit.Dp = 64.dp, onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(6.dp, 6.dp, 8.dp, 8.dp),
        shape = CircleShape,
        modifier = Modifier.size(size),
    ) {
        Icon(Ic.plus, contentDescription = s.t("New event", "حدث جديد"), modifier = Modifier.size(28.dp))
    }
}

/**
 * Floating pill navigation: 64 dp tall, white with a thin border. The mint capsule behind the chosen tab
 * slides to the new tab (300 ms), its leading edge a little ahead so it stretches on the way.
 */
@Composable
private fun PillNav(
    current: AppView,
    items: List<Triple<AppView, String, @Composable () -> Unit>>,
    modifier: Modifier = Modifier,
    onPick: (AppView) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Left and right of every tab, in pixels from the pill's left edge.
    val bounds = remember { mutableStateMapOf<AppView, Pair<Float, Float>>() }
    val left = remember { androidx.compose.animation.core.Animatable(-1f) }
    val right = remember { androidx.compose.animation.core.Animatable(-1f) }
    val target = bounds[current]
    LaunchedEffect(target) {
        val t = target ?: return@LaunchedEffect
        if (left.value < 0f) { left.snapTo(t.first); right.snapTo(t.second); return@LaunchedEffect }
        val movingLeft = t.first < left.value
        coroutineScope {
            launch { left.animateTo(t.first, tween(300, delayMillis = if (movingLeft) 0 else 60, easing = FastOutSlowInEasing)) }
            launch { right.animateTo(t.second, tween(300, delayMillis = if (movingLeft) 60 else 0, easing = FastOutSlowInEasing)) }
        }
    }
    Box(
        modifier
            .height(64.dp)
            .shadow(10.dp, RoundedCornerShape(32.dp), ambientColor = Color(0x2917201C), spotColor = Color(0x2917201C))
            .clip(RoundedCornerShape(32.dp))
            .background(cs.surfaceContainerLowest.copy(alpha = 0.96f))
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(32.dp)),
    ) {
        if (left.value >= 0f) {
            Box(
                Modifier
                    .align(androidx.compose.ui.AbsoluteAlignment.CenterLeft)
                    .absoluteOffset(x = with(density) { left.value.toDp() })
                    .width(with(density) { (right.value - left.value).coerceAtLeast(0f).toDp() })
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.primaryContainer),
            )
        }
        Row(
            Modifier.fillMaxSize().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { (v, label, icon) ->
                val sel = v == current
                val tint by androidx.compose.animation.animateColorAsState(if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant, tween(250), label = "navTint")
                Row(
                    Modifier
                        .then(if (sel) Modifier else Modifier.weight(1f))
                        .height(48.dp)
                        .onGloballyPositioned { c ->
                            val x = c.positionInParent().x + with(density) { 8.dp.toPx() }
                            bounds[v] = x to x + c.size.width
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClickLabel = label) { onPick(v) }
                        // A tab, and which one is chosen: the label alone says nothing about where you are.
                        .semantics(mergeDescendants = true) { contentDescription = label; role = Role.Tab; selected = sel }
                        .padding(horizontal = if (sel) 16.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    CompositionLocalProvider(LocalContentColor provides tint) {
                        icon()
                        AnimatedVisibility(sel, enter = fadeIn(tween(200, delayMillis = 120)), exit = fadeOut(tween(80))) {
                            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** What to draw on the calendar: the layers of general events and stars (design: Layers). */
@Composable
private fun LayersSheet(vm: AppViewModel, s: Settings, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val tn = tones()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val state = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    @Composable
    fun Tag(text: String, bg: Color, fg: Color) {
        Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) {
            // Smaller rather than cut at large text sizes («البيض», «رمضان»).
            FitText(
                text, Modifier.clip(RoundedCornerShape(9.dp)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp),
                fontSize = 11.sp, minSize = 7.sp, fontWeight = FontWeight.Bold, color = fg,
            )
        }
    }
    @Composable
    fun Dot(c: Color) {
        Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(12.dp).clip(CircleShape).background(c)) }
    }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = cs.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
        ) {
            // The note goes under the title when both do not fit on one line (small screens, large text).
            androidx.compose.foundation.layout.FlowRow(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    s.t("Calendar layers", "طبقات التقويم"), Modifier.weight(1f).align(Alignment.CenterVertically),
                    fontFamily = Amiri, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = cs.primary,
                )
                Text(s.t("Month, year and agenda", "تنطبق على الشهر والسنة والأجندة"), Modifier.align(Alignment.CenterVertically), fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
            SectionLabel(s.t("General", "عامة"))
            DCard(color = cs.surfaceVariant) {
                if (s.country != 0) DSwitchRow(
                    null, s.t("Official holidays", "العطل الرسمية"),
                    COUNTRIES[s.country].let { s.t(it.second, it.first) } + s.t(" · Eids and national days", " · أعياد ومناسبات وطنية"),
                    s.holidays, leading = { Tag(s.t("Eid", "العيد"), tn.goldC, tn.gold) },
                ) { vm.put(K.holidays, it) }
                if (s.country == 1) DSwitchRow(
                    null, s.t("School calendar", "التقويم الدراسي"), s.t("Breaks of the school year", "إجازات العام الدراسي"),
                    s.schoolCalendar, leading = { Tag(s.t("Break", "إجازة"), tn.tealC, tn.teal) },
                ) { vm.put(K.school, it) }
                DSwitchRow(
                    null, s.t("Ramadan and occasions", "رمضان والمناسبات"), s.t("Islamic occasions and month starts", "المناسبات الإسلامية ودخول الأشهر"),
                    s.occasions, leading = { Tag(s.t("Ramadan", "رمضان"), cs.primaryContainer, cs.onPrimaryContainer) },
                ) { vm.put(K.occasions, it) }
                DSwitchRow(
                    null, s.t("White days", "الأيام البيض"), s.t("13th, 14th and 15th of each month", "١٣ و١٤ و١٥ من كل شهر"),
                    s.whiteDays, leading = { Tag(s.t("13–15", "البيض"), cs.surfaceContainerHighest, cs.onSurfaceVariant) },
                ) { vm.put(K.whiteDays, it) }
            }
            Spacer(Modifier.height(14.dp))
            SectionLabel(s.t("Stars", "النجوم"))
            DCard(color = cs.surfaceVariant) {
                DSwitchRow(null, s.t("The season", "الموسم"), s.t("A star mark where each season begins", "نقطة نجمية في بدايات المواسم"), s.starsSeason, leading = { Dot(tn.sea) }) { vm.put(K.starsSeason, it) }
                DSwitchRow(null, s.t("The star", "النوء"), s.t("The star of the day under the day", "سطر النوء تحت اليوم"), s.starsNawh, leading = { Dot(tn.st) }) { vm.put(K.starsNawh, it) }
            }
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.Button(
                onClick = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp),
            ) { Text(s.t("Done", "تم"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}
