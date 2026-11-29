@file:OptIn(ExperimentalMaterial3Api::class)

package com.hijricalendar

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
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
    else -> FontFamily.Default
}

private fun Typography.withFont(f: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f), headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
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

@Composable
fun AppTheme(s: Settings, content: @Composable () -> Unit) {
    val dark = when (s.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val ctx = LocalContext.current
    val accent = ACCENTS[s.accent.coerceIn(0, ACCENTS.lastIndex)]
    val dynamic = s.accent == 5 && Build.VERSION.SDK_INT >= 31
    var scheme = when {
        dynamic && dark -> dynamicDarkColorScheme(ctx)
        dynamic -> dynamicLightColorScheme(ctx)
        dark -> darkColorScheme(primary = accent)
        else -> lightColorScheme(primary = accent)
    }
    if (dark && s.amoled) scheme = scheme.copy(background = Color.Black, surface = Color.Black)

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
    AppTheme(s) {
        val dir = if (s.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides dir) {
            Root(vm, s, events)
        }
    }
}

@Composable
private fun Root(vm: AppViewModel, s: Settings, events: List<EventEntity>) {
    var view by rememberSaveable {
        mutableStateOf(
            when (s.landing) { 0 -> AppView.YEAR; 2 -> AppView.AGENDA; else -> AppView.MONTH }
        )
    }
    var dayReturn by rememberSaveable { mutableStateOf(AppView.MONTH) }
    var anchorDay by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    val anchor = LocalDate.ofEpochDay(anchorDay)
    var viewing by remember { mutableStateOf<EventEntity?>(null) }
    var editing by remember { mutableStateOf<EventEntity?>(null) }

    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val today = LocalDate.now()

    fun newEvent(day: LocalDate) = EventEntity(title = "", startDay = day.toEpochDay(), endDay = day.toEpochDay())
    fun openDay(d: LocalDate) {
        anchorDay = d.toEpochDay()
        if (view != AppView.DAY) dayReturn = view
        view = AppView.DAY
    }

    BackHandler(enabled = view == AppView.DAY || view == AppView.SETTINGS) {
        view = if (view == AppView.DAY) dayReturn else AppView.MONTH
    }

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Text(s.t("Hijri Calendar", "التقويم الهجري"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(24.dp))
                listOf(
                    AppView.MONTH to s.t("Month", "الشهر"),
                    AppView.YEAR to s.t("Year", "السنة"),
                    AppView.AGENDA to s.t("Agenda", "جدول الأعمال"),
                    AppView.SETTINGS to s.t("Settings", "الإعدادات"),
                ).forEach { (v, label) ->
                    NavigationDrawerItem(
                        label = { Text(label) },
                        selected = view == v,
                        onClick = { view = v; scope.launch { drawer.close() } },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        when (view) {
                            AppView.YEAR -> TitleBlock(s.yearTitle(anchor), s.yearSubtitle(anchor))
                            AppView.MONTH, AppView.AGENDA -> s.monthOf(anchor).let { TitleBlock(it.title, s.monthSubtitle(it)) }
                            AppView.DAY -> TitleBlock(s.primaryText(anchor), s.dowName(anchor.dayOfWeek) + (s.secondaryText(anchor)?.let { " · $it" } ?: ""))
                            AppView.SETTINGS -> TitleBlock(s.t("Settings", "الإعدادات"), null)
                        }
                    },
                    navigationIcon = {
                        if (view == AppView.DAY) {
                            IconButton(onClick = { view = dayReturn }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.t("Back", "رجوع"))
                            }
                        } else {
                            IconButton(onClick = { scope.launch { drawer.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = s.t("Menu", "القائمة"))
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
                        if (view != AppView.SETTINGS) {
                            TextButton(onClick = { anchorDay = today.toEpochDay() }) {
                                Text(s.t("Today", "اليوم"))
                            }
                        }
                        if (view == AppView.MONTH) {
                            TextButton(onClick = { view = AppView.YEAR }) { Text(s.t("Year", "السنة")) }
                        }
                    },
                )
            },
            floatingActionButton = {
                if (view != AppView.SETTINGS) {
                    FloatingActionButton(onClick = { editing = newEvent(anchor) }) {
                        Icon(Icons.Default.Add, contentDescription = s.t("New event", "حدث جديد"))
                    }
                }
            },
        ) { pad ->
            Box(
                Modifier
                    .padding(pad)
                    .fillMaxSize()
                    .pointerInput(anchorDay, view, rtl, s) {
                        if (view == AppView.SETTINGS) return@pointerInput
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                if (abs(total) > 120f) {
                                    var dir = if (total > 0) -1 else 1
                                    if (rtl) dir = -dir
                                    anchorDay = s.shift(anchor, view, dir).toEpochDay()
                                }
                            },
                        ) { _, delta -> total += delta }
                    },
            ) {
                when (view) {
                    AppView.YEAR -> YearScreen(
                        s, anchor, today, events,
                        onDay = { openDay(it) },
                        onMonth = { anchorDay = it.toEpochDay(); view = AppView.MONTH },
                    )
                    AppView.MONTH -> MonthScreen(s, anchor, today, events, onDay = { openDay(it) })
                    AppView.AGENDA -> AgendaScreen(
                        s, anchor, today, events,
                        onSelect = { anchorDay = it.toEpochDay() },
                        onOpenDay = { openDay(it) },
                        onEvent = { viewing = it },
                    )
                    AppView.DAY -> DayScreen(s, anchor, today, events, onEvent = { viewing = it })
                    AppView.SETTINGS -> SettingsScreen(vm, s)
                }
            }
        }
    }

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
}

@Composable
private fun TitleBlock(title: String, subtitle: String?) {
    androidx.compose.foundation.layout.Column {
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
