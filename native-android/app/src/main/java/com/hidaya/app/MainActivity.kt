package com.hidaya.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.hidaya.app.data.prefs.AppThemeMode
import com.hidaya.app.data.prefs.PrayerSourceMode
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.OnlinePrayerSyncService
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import com.hidaya.app.domain.prayer.withCoordinatesOverride
import com.hidaya.app.reminders.ReminderScheduler
import com.hidaya.app.ui.athkar.AthkarScreen
import com.hidaya.app.ui.counter.CounterScreen
import com.hidaya.app.ui.counter.CounterViewModel
import com.hidaya.app.ui.home.HomeScreen
import com.hidaya.app.ui.navigation.AdaptiveScaffold
import com.hidaya.app.ui.navigation.BeadedRingIcon
import com.hidaya.app.ui.navigation.HidayaRoute
import com.hidaya.app.ui.reminders.RemindersScreen
import com.hidaya.app.ui.settings.SettingsBackupScreen
import com.hidaya.app.ui.stats.StatsScreen
import com.hidaya.app.ui.theme.DarkEmeraldBackground
import com.hidaya.app.ui.theme.DarkEmeraldForeground
import com.hidaya.app.ui.theme.DarkEmeraldMuted
import com.hidaya.app.ui.theme.DarkEmeraldSurface
import com.hidaya.app.ui.theme.GoldAccent
import com.hidaya.app.ui.theme.GoldHighlight
import com.hidaya.app.ui.theme.HidayaTheme
import com.hidaya.app.ui.theme.InkForeground
import com.hidaya.app.ui.theme.IvoryBackground
import com.hidaya.app.ui.theme.IvoryBorder
import com.hidaya.app.ui.theme.IvorySurface
import com.hidaya.app.ui.theme.MutedSlate
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var reminderScheduler: ReminderScheduler
    @Inject lateinit var preferencesDataStore: PreferencesDataStore

    private val counterViewModel: CounterViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ensureBackgroundSchedules()
        }
    }

    private val pendingRouteFromIntent = mutableStateOf<HidayaRoute?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractRouteFromIntent(intent)?.let { pendingRouteFromIntent.value = it }
    }

    private fun extractRouteFromIntent(intent: android.content.Intent?): HidayaRoute? {
        return when (intent?.getStringExtra(EXTRA_OPEN_ROUTE)) {
            "reminders" -> HidayaRoute.REMINDERS
            "athkar" -> HidayaRoute.ATHKAR
            "home" -> HidayaRoute.HOME
            else -> null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRouteFromIntent.value = extractRouteFromIntent(intent)
        requestNotificationPermissionIfNeeded()
        ensureBackgroundSchedules()

        setContent {
            val prefs by counterViewModel.preferences.collectAsStateWithLifecycle()
            var currentRoute by rememberSaveable { mutableStateOf(HidayaRoute.HOME) }
            val intentRoute by pendingRouteFromIntent
            LaunchedEffect(intentRoute) {
                intentRoute?.let { route ->
                    currentRoute = route
                    pendingRouteFromIntent.value = null
                }
            }
            var openQiblaSignal by rememberSaveable { mutableIntStateOf(0) }
            var showSplash by rememberSaveable { mutableStateOf(true) }
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            val isDark = prefs.themeMode == AppThemeMode.DARK_EMERALD

            LaunchedEffect(Unit) {
                delay(1550L)
                showSplash = false
            }

            val navigateFromTab: (HidayaRoute) -> Unit = { target ->
                when (target) {
                    HidayaRoute.QIBLA -> {
                        currentRoute = HidayaRoute.HOME
                        openQiblaSignal++
                    }
                    else -> currentRoute = target
                }
            }

            // Force Arabic RTL layout direction across the entire Compose hierarchy,
            // while anchoring the side drawer on the visual LEFT edge matching the menu icon.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                HidayaTheme(themeMode = prefs.themeMode) {
                    Box(modifier = Modifier.fillMaxSize()) {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                HidayaSideDrawerSheet(
                                    isDark = isDark,
                                    currentRoute = currentRoute,
                                    onClose = { scope.launch { drawerState.close() } },
                                    onNavigate = { target ->
                                        scope.launch { drawerState.close() }
                                        navigateFromTab(target)
                                    },
                                    onToggleTheme = {
                                        lifecycleScope.launch {
                                            preferencesDataStore.update { cur ->
                                                cur.copy(
                                                    themeMode = if (cur.themeMode == AppThemeMode.DARK_EMERALD) {
                                                        AppThemeMode.IVORY_LIGHT
                                                    } else {
                                                        AppThemeMode.DARK_EMERALD
                                                    }
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            AdaptiveScaffold(
                                currentRoute = currentRoute,
                                activeBottomTab = currentRoute,
                                onNavigate = navigateFromTab
                            ) { modifier ->
                            when (currentRoute) {
                                HidayaRoute.HOME, HidayaRoute.QIBLA -> HomeScreen(
                                    modifier = modifier,
                                    openQiblaSignal = openQiblaSignal,
                                    onOpenMenu = { scope.launch { drawerState.open() } },
                                    onOpenCounter = { currentRoute = HidayaRoute.COUNTER },
                                    onOpenAthkar = { currentRoute = HidayaRoute.ATHKAR },
                                    onOpenReminders = { currentRoute = HidayaRoute.REMINDERS },
                                    onOpenStats = { currentRoute = HidayaRoute.STATS },
                                    onOpenSettings = { currentRoute = HidayaRoute.SETTINGS }
                                )
                                HidayaRoute.COUNTER -> CounterScreen(
                                    viewModel = counterViewModel,
                                    modifier = modifier
                                )
                                HidayaRoute.ATHKAR -> AthkarScreen(
                                    modifier = modifier,
                                    onOpenCounter = { currentRoute = HidayaRoute.COUNTER }
                                )
                                HidayaRoute.REMINDERS -> RemindersScreen(modifier = modifier)
                                HidayaRoute.STATS -> StatsScreen(modifier = modifier)
                                HidayaRoute.SETTINGS -> SettingsBackupScreen(
                                    modifier = modifier,
                                    onOpenReminders = { currentRoute = HidayaRoute.REMINDERS },
                                    onOpenStats = { currentRoute = HidayaRoute.STATS }
                                )
                            }
                        }
                        }
                    }

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(durationMillis = 400))
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            HidayaSplashOverlay(isDark = isDark)
                        }
                    }
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val prefs = counterViewModel.preferences.value
        if (prefs.volumeKeysEnabled) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    counterViewModel.increment()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    counterViewModel.decrement()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun ensureBackgroundSchedules() {
        lifecycleScope.launch(Dispatchers.IO) {
            val prefs = preferencesDataStore.preferencesFlow.first()
            reminderScheduler.scheduleSalawat(prefs.salawatSchedule, prefs.quietHours)
            reminderScheduler.scheduleFridaySalawat(prefs.fridaySalawatEnabled)
            val city = IslamicCitiesCatalog.findById(prefs.prayerSettings.cityId)
                .withCoordinatesOverride(
                    prefs.prayerSettings.customLat,
                    prefs.prayerSettings.customLng,
                    prefs.prayerSettings.customLocationLabel
                )
            val today = LocalDate.now()
            val cachedOnline = if (prefs.prayerSettings.sourceMode == PrayerSourceMode.ONLINE) {
                OnlinePrayerSyncService.loadCached(this@MainActivity, city, today, prefs.prayerSettings.asrHanafi)
            } else {
                null
            }
            val daily = cachedOnline ?: PrayerTimesEngine.calculateDaily(
                city = city,
                date = today,
                asrHanafi = prefs.prayerSettings.asrHanafi
            )
            reminderScheduler.scheduleDailyPrayers(daily, prefs.prayerSettings)
        }
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
    }
}

@Composable
private fun HidayaSideDrawerSheet(
    isDark: Boolean,
    currentRoute: HidayaRoute,
    onClose: () -> Unit,
    onNavigate: (HidayaRoute) -> Unit,
    onToggleTheme: () -> Unit
) {
    val bgColor = if (isDark) DarkEmeraldBackground else IvoryBackground
    val cardColor = if (isDark) DarkEmeraldSurface else IvorySurface
    val borderColor = if (isDark) GoldHighlight.copy(alpha = 0.22f) else IvoryBorder
    val goldColor = if (isDark) GoldHighlight else GoldAccent
    val titleColor = if (isDark) DarkEmeraldForeground else InkForeground
    val subColor = if (isDark) DarkEmeraldMuted else MutedSlate

    ModalDrawerSheet(
        modifier = Modifier.width(280.dp),
        drawerContainerColor = bgColor,
        drawerContentColor = titleColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .background(bgColor)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "هُدَايَة",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = if (isDark) GoldHighlight else InkForeground
                    )
                    Text(
                        text = "أذكار ومواقيت الصلاة",
                        style = MaterialTheme.typography.labelSmall,
                        color = subColor
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق القائمة", tint = goldColor)
                }
            }

            HorizontalDivider(color = borderColor)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DrawerMenuItem("الرئيسية", Icons.Rounded.Home, currentRoute == HidayaRoute.HOME, isDark, goldColor, titleColor, subColor) {
                    onNavigate(HidayaRoute.HOME)
                }
                DrawerMenuItem("المسبحة الرقمية", null, currentRoute == HidayaRoute.COUNTER, isDark, goldColor, titleColor, subColor, customIcon = {
                    BeadedRingIcon(tint = goldColor, modifier = Modifier.size(19.dp))
                }) {
                    onNavigate(HidayaRoute.COUNTER)
                }
                DrawerMenuItem("الأذكار وحصن المسلم", Icons.Rounded.NightsStay, currentRoute == HidayaRoute.ATHKAR, isDark, goldColor, titleColor, subColor) {
                    onNavigate(HidayaRoute.ATHKAR)
                }
                DrawerMenuItem("مواقيت الصلاة والقبلة", Icons.Rounded.Explore, false, isDark, goldColor, titleColor, subColor) {
                    onNavigate(HidayaRoute.QIBLA)
                }
                DrawerMenuItem("التنبيهات والصلاة على النبي ﷺ", Icons.Rounded.Notifications, currentRoute == HidayaRoute.REMINDERS, isDark, goldColor, titleColor, subColor) {
                    onNavigate(HidayaRoute.REMINDERS)
                }
                DrawerMenuItem("الإحصائيات اليومية", Icons.Rounded.BarChart, currentRoute == HidayaRoute.STATS, isDark, goldColor, titleColor, subColor) {
                    onNavigate(HidayaRoute.STATS)
                }
                DrawerMenuItem("الإعدادات", Icons.Rounded.Settings, currentRoute == HidayaRoute.SETTINGS, isDark, goldColor, titleColor, subColor) {
                    onNavigate(HidayaRoute.SETTINGS)
                }
            }

            HorizontalDivider(color = borderColor)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .clickable(onClick = onToggleTheme)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = goldColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = if (isDark) "الوضع النهاري" else "الوضع الليلي",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = titleColor
                        )
                    }
                    Text(
                        text = "تبديل",
                        style = MaterialTheme.typography.labelSmall,
                        color = subColor
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuItem(
    label: String,
    icon: ImageVector?,
    active: Boolean,
    isDark: Boolean,
    goldColor: Color,
    titleColor: Color,
    subColor: Color,
    customIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) goldColor.copy(alpha = if (isDark) 0.14f else 0.11f) else Color.Transparent,
        border = if (active) BorderStroke(1.dp, goldColor.copy(alpha = 0.45f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (customIcon != null) {
                customIcon()
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = goldColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (active) titleColor else subColor.copy(alpha = 0.95f)
            )
        }
    }
}

@Composable
private fun HidayaSplashOverlay(isDark: Boolean) {
    val bgColor = if (isDark) DarkEmeraldBackground else IvoryBackground
    val borderColor = if (isDark) GoldHighlight.copy(alpha = 0.45f) else GoldAccent.copy(alpha = 0.40f)
    val subtitleColor = if (isDark) GoldHighlight.copy(alpha = 0.85f) else MutedSlate

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(164.dp)
                    .shadow(
                        elevation = if (isDark) 10.dp else 14.dp,
                        shape = RoundedCornerShape(32.dp),
                        ambientColor = Color(0xFF0D2E23),
                        spotColor = Color(0xFF0D2E23)
                    ),
                shape = RoundedCornerShape(32.dp),
                color = Color(0xFF0D2E23),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hidaya_logo),
                    contentDescription = "شعار تطبيق هداية",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = "هداية — رفيق كل مسلم",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = subtitleColor
            )
        }
    }
}
