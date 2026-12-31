package com.hidaya.app.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hidaya.app.data.prefs.AppThemeMode
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.PrayerSettingsConfig
import com.hidaya.app.data.prefs.PrayerSourceMode
import com.hidaya.app.data.prefs.formatNumeral
import com.hidaya.app.domain.prayer.DailyPrayerTimes
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.NextPrayerInfo
import com.hidaya.app.domain.prayer.PrayerKey
import com.hidaya.app.domain.prayer.PrayerSyncStatus
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import com.hidaya.app.domain.companion.SpiritualReflectionsStore
import com.hidaya.app.domain.prayer.withCoordinatesOverride
import com.hidaya.app.reminders.ReminderWorker
import com.hidaya.app.ui.navigation.BeadedRingIcon
import com.hidaya.app.ui.theme.CompactFontScale
import com.hidaya.app.ui.theme.DarkEmeraldBackground
import com.hidaya.app.ui.theme.DarkEmeraldForeground
import com.hidaya.app.ui.theme.DarkEmeraldGradientEnd
import com.hidaya.app.ui.theme.DarkEmeraldMuted
import com.hidaya.app.ui.theme.DarkEmeraldSurface
import com.hidaya.app.ui.theme.GoldAccent
import com.hidaya.app.ui.theme.GoldBorderLight
import com.hidaya.app.ui.theme.GoldHighlight
import com.hidaya.app.ui.theme.InkForeground
import com.hidaya.app.ui.theme.IvoryBackground
import com.hidaya.app.ui.theme.IvoryBorder
import com.hidaya.app.ui.theme.IvorySurface
import com.hidaya.app.ui.theme.IvorySurfaceMuted
import com.hidaya.app.ui.theme.MutedSlate
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import kotlin.math.roundToInt

// Shared sheet/dial accent tokens preserved for PrayerQiblaSheet
private val CreamWhite = Color(0xFFF5F1E6)
private val SoftMist = Color(0xFFBFD1C9)
private val GoldLight = Color(0xFFF5E09A)
private val GoldSoft = Color(0xFFDFBE6A)
private val GoldMid = Color(0xFFC4A04B)
private val EmeraldDeep = Color(0xFF0A1F18)

private val HIJRI_MONTHS_AR = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
    "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
    "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
)

private val GREGORIAN_MONTHS_AR = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

private fun weekdayArabic(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "الاثنين"
    DayOfWeek.TUESDAY -> "الثلاثاء"
    DayOfWeek.WEDNESDAY -> "الأربعاء"
    DayOfWeek.THURSDAY -> "الخميس"
    DayOfWeek.FRIDAY -> "الجمعة"
    DayOfWeek.SATURDAY -> "السبت"
    DayOfWeek.SUNDAY -> "الأحد"
}

private fun formatOfflineDateLine(date: LocalDate, numeralStyle: NumeralStyle): String {
    val weekday = weekdayArabic(date.dayOfWeek)
    val gregorian = "${date.dayOfMonth} ${GREGORIAN_MONTHS_AR[(date.monthValue - 1).coerceIn(0, 11)]} ${date.year} م"
    val hijri = try {
        val h = HijrahDate.from(date)
        val day = h.get(ChronoField.DAY_OF_MONTH)
        val monthIdx = (h.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
        val year = h.get(ChronoField.YEAR)
        "$day ${HIJRI_MONTHS_AR[monthIdx]} $year هـ"
    } catch (_: Throwable) {
        ""
    }
    val combined = if (hijri.isNotEmpty()) "$weekday $hijri · $gregorian" else "$weekday $gregorian"
    return formatNumeral(combined, numeralStyle)
}

private data class PrayerTileData(
    val key: String,
    val label: String,
    val time12Ar: String,
    val icon: ImageVector,
    val isActive: Boolean
)

/**
 * Approved minimal dual-theme «هداية» Home Screen matching Light (#F7F6F0) and
 * Dark (#0A1F18 / #122E24) reference designs with zero layout shift between themes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    openQiblaSignal: Int = 0,
    onOpenMenu: () -> Unit = {},
    onOpenCounter: () -> Unit,
    onOpenAthkar: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenStats: () -> Unit = {},
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val morningProgress by viewModel.morningProgress.collectAsStateWithLifecycle()
    val eveningProgress by viewModel.eveningProgress.collectAsStateWithLifecycle()
    val onlineDailyPrayers by viewModel.onlineDailyPrayers.collectAsStateWithLifecycle()
    val prayerSyncStatus by viewModel.prayerSyncStatus.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    var todayDate by remember { mutableStateOf(LocalDate.now()) }
    var prayerSheetOpen by remember { mutableStateOf(false) }
    var prayerSheetTab by remember { mutableIntStateOf(0) }
    var companionOpen by remember { mutableStateOf(false) }
    var companionMood by remember { mutableStateOf(SpiritualReflectionsStore.loadLastMood(context)) }
    var reflections by remember { mutableStateOf(SpiritualReflectionsStore.loadReflections(context)) }

    // Open Qibla compass tab directly when requested from bottom bar
    LaunchedEffect(openQiblaSignal) {
        if (openQiblaSignal > 0) {
            prayerSheetTab = 1
            prayerSheetOpen = true
        }
    }

    // Live 1-second tick for exact next-prayer countdown
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowTime = LocalTime.now()
            val curDate = LocalDate.now()
            if (curDate != todayDate) {
                todayDate = curDate
            }
        }
    }

    val isDark = prefs.themeMode == AppThemeMode.DARK_EMERALD
    val numeralStyle = prefs.numeralStyle
    val prayerSettings = prefs.prayerSettings

    val city = remember(
        prayerSettings.cityId,
        prayerSettings.customLat,
        prayerSettings.customLng,
        prayerSettings.customLocationLabel
    ) {
        IslamicCitiesCatalog.findById(prayerSettings.cityId)
            .withCoordinatesOverride(
                prayerSettings.customLat,
                prayerSettings.customLng,
                prayerSettings.customLocationLabel
            )
    }

    val baseDailyPrayers = remember(city.id, todayDate, prayerSettings.asrHanafi) {
        PrayerTimesEngine.calculateDaily(
            city = city,
            date = todayDate,
            asrHanafi = prayerSettings.asrHanafi
        )
    }
    val isUsingOnline = prayerSettings.sourceMode == PrayerSourceMode.ONLINE &&
        onlineDailyPrayers?.city?.id == city.id &&
        onlineDailyPrayers?.dateKey == todayDate.toString()
    val dailyPrayers = if (isUsingOnline) onlineDailyPrayers ?: baseDailyPrayers else baseDailyPrayers
    val nextInfo = remember(dailyPrayers, nowTime) {
        PrayerTimesEngine.computeNextPrayer(dailyPrayers, nowTime)
    }
    val dateLine = remember(todayDate, numeralStyle) {
        formatOfflineDateLine(todayDate, numeralStyle)
    }
    val locationLabel = prayerSettings.customLocationLabel
        ?: "${dailyPrayers.city.nameAr}، ${dailyPrayers.city.countryAr}"

    // Elapsed progress ratio between previous prayer and next prayer
    val nextPrayerFraction = remember(nextInfo, nowTime) {
        val startMin = nextInfo.current.minutesSinceMidnight
        var endMin = nextInfo.next.minutesSinceMidnight
        if (endMin <= startMin) endMin += 1440
        var nowMin = nowTime.hour * 60f + nowTime.minute + nowTime.second / 60f
        if ((nextInfo.isTomorrow || endMin > 1440) && nowMin < startMin) {
            nowMin += 1440f
        }
        val span = (endMin - startMin).coerceAtLeast(1)
        ((nowMin - startMin) / span).coerceIn(0.04f, 0.98f)
    }

    // 6-card prayer grid: الفجر، الشروق، الظهر، العصر، المغرب، العشاء
    val sixPrayers = remember(dailyPrayers, nextInfo.next.key) {
        val byKey = dailyPrayers.prayers.associateBy { it.key }
        val fajr = byKey.getValue(PrayerKey.FAJR)
        val dhuhr = byKey.getValue(PrayerKey.DHUHR)
        val asr = byKey.getValue(PrayerKey.ASR)
        val maghrib = byKey.getValue(PrayerKey.MAGHRIB)
        val isha = byKey.getValue(PrayerKey.ISHA)

        listOf(
            PrayerTileData("fajr", fajr.labelAr, fajr.time12Ar, Icons.Rounded.Mosque, nextInfo.next.key == PrayerKey.FAJR),
            PrayerTileData(
                "sunrise",
                "الشروق",
                PrayerTimesEngine.formatMinutesTo12Ar(dailyPrayers.sunriseMinutes),
                Icons.Rounded.WbTwilight,
                false
            ),
            PrayerTileData("dhuhr", dhuhr.labelAr, dhuhr.time12Ar, Icons.Rounded.WbSunny, nextInfo.next.key == PrayerKey.DHUHR),
            PrayerTileData("asr", asr.labelAr, asr.time12Ar, Icons.Rounded.Schedule, nextInfo.next.key == PrayerKey.ASR),
            PrayerTileData("maghrib", maghrib.labelAr, maghrib.time12Ar, Icons.Rounded.WbTwilight, nextInfo.next.key == PrayerKey.MAGHRIB),
            PrayerTileData("isha", isha.labelAr, isha.time12Ar, Icons.Rounded.NightsStay, nextInfo.next.key == PrayerKey.ISHA)
        )
    }

    // Daily Wird interactive Dhikr & Tasbih goal state
    val dailyGoal = prefs.dailyDhikrGoal.coerceAtLeast(10)
    val wirdPercent = ((stats.todayCount.toFloat() / dailyGoal) * 100f).toInt().coerceIn(0, 100)
    val isWirdDone = stats.todayCount >= dailyGoal

    // Combined Morning + Evening Athkar progress
    val combinedDone = morningProgress.completedItems + eveningProgress.completedItems
    val combinedTotal = (morningProgress.totalItems + eveningProgress.totalItems).coerceAtLeast(1)

    // Strict Theme Tokens
    val pageBg = if (isDark) DarkEmeraldBackground else IvoryBackground
    val cardBorder = if (isDark) GoldHighlight.copy(alpha = 0.22f) else IvoryBorder
    val goldAccentColor = if (isDark) GoldHighlight else GoldAccent
    val goldBorderHero = if (isDark) GoldHighlight else GoldBorderLight
    val titleColor = if (isDark) DarkEmeraldForeground else InkForeground
    val subColor = if (isDark) DarkEmeraldMuted else MutedSlate
    val cardBrush = if (isDark) {
        Brush.verticalGradient(listOf(DarkEmeraldSurface, DarkEmeraldGradientEnd))
    } else {
        Brush.verticalGradient(listOf(IvorySurface, IvorySurface))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Minimal Header: Bell RIGHT (RTL start) | Centered «هداية» + Emblem | Menu LEFT (RTL end)
        CompactFontScale {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.Center) {
                    IconButton(onClick = onOpenReminders) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "التنبيهات والتذكيرات",
                            tint = if (isDark) GoldHighlight else InkForeground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (prayerSettings.alertsEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 11.dp, end = 11.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(goldAccentColor)
                        )
                    }
                }

                HidayaWordmarkEmblem(isDark = isDark)

                IconButton(onClick = onOpenMenu) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "القائمة الجانبية",
                        tint = if (isDark) GoldHighlight else InkForeground,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        // 2. Slim Location & Hijri/Gregorian Date Bar
        CompactFontScale {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) DarkEmeraldSurface.copy(alpha = 0.85f) else IvorySurfaceMuted,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        prayerSheetTab = 2
                        prayerSheetOpen = true
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = goldAccentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = locationLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "  |  ",
                        color = subColor.copy(alpha = 0.55f),
                        fontSize = 11.sp
                    )
                    Text(
                        text = dateLine,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp
                        ),
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
        }

        // 3. Next Prayer Hero Card with Gold Border, Countdown, Progress Bar & Minaret Silhouette
        CompactFontScale {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, goldBorderHero),
                shadowElevation = if (isDark) 6.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        prayerSheetTab = 0
                        prayerSheetOpen = true
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isDark) {
                                Brush.verticalGradient(listOf(Color(0xFF16382C), Color(0xFF0D251C)))
                            } else {
                                Brush.verticalGradient(listOf(IvorySurface, Color(0xFFFCFBF7)))
                            }
                        )
                ) {
                    // Subtle minaret & dome silhouette ornament on visual left side
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .width(104.dp)
                            .height(92.dp)
                            .padding(end = 6.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val silhouetteColor = goldAccentColor.copy(alpha = if (isDark) 0.10f else 0.11f)
                        val domePath = Path().apply {
                            moveTo(w * 0.25f, h)
                            lineTo(w * 0.25f, h * 0.68f)
                            cubicTo(w * 0.25f, h * 0.44f, w * 0.45f, h * 0.34f, w * 0.54f, h * 0.28f)
                            cubicTo(w * 0.63f, h * 0.34f, w * 0.83f, h * 0.44f, w * 0.83f, h * 0.68f)
                            lineTo(w * 0.83f, h)
                            close()
                        }
                        drawPath(domePath, color = silhouetteColor)
                        drawRect(
                            color = silhouetteColor,
                            topLeft = Offset(w * 0.84f, h * 0.24f),
                            size = Size(w * 0.085f, h * 0.76f)
                        )
                        drawRoundRect(
                            color = silhouetteColor,
                            topLeft = Offset(w * 0.81f, h * 0.38f),
                            size = Size(w * 0.145f, h * 0.045f),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                        val spire = Path().apply {
                            moveTo(w * 0.84f, h * 0.24f)
                            lineTo(w * 0.8825f, h * 0.08f)
                            lineTo(w * 0.925f, h * 0.24f)
                            close()
                        }
                        drawPath(spire, color = silhouetteColor)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "الصلاة القادمة: ${nextInfo.next.labelAr}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = titleColor,
                                maxLines = 1
                            )
                            Text(
                                text = "·",
                                color = goldAccentColor.copy(alpha = 0.7f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = if (isUsingOnline) "أونلاين" else "أوفلاين",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = goldAccentColor,
                                maxLines = 1
                            )
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = formatNumeral(nextInfo.remainingFormatted, numeralStyle),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 32.sp,
                                    lineHeight = 38.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isDark) GoldHighlight else InkForeground,
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        // Golden elapsed-time progress bar
                        Column(
                            modifier = Modifier.fillMaxWidth(0.76f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isDark) Color(0xFF081711) else Color(0xFFEBE7DB))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(nextPrayerFraction)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                if (isDark) {
                                                    listOf(Color(0xFFF0D582), GoldAccent)
                                                } else {
                                                    listOf(Color(0xFFD4B059), Color(0xFF9C7934))
                                                }
                                            )
                                        )
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "من ${nextInfo.current.labelAr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = subColor,
                                    maxLines = 1
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = formatNumeral(nextInfo.next.time12Ar, numeralStyle),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = subColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Prayer Times 3×2 Grid (6 cards: الفجر، الشروق، الظهر، العصر، المغرب، العشاء)
        CompactFontScale {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "الصلوات",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = titleColor,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                sixPrayers.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        rowItems.forEach { item ->
                            val active = item.isActive
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    if (active) 1.5.dp else 1.dp,
                                    if (active) goldBorderHero else cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        prayerSheetTab = 0
                                        prayerSheetOpen = true
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .background(
                                            when {
                                                active && isDark -> Brush.verticalGradient(
                                                    listOf(Color(0xFF1A3F32), Color(0xFF112C22))
                                                )
                                                active -> Brush.verticalGradient(
                                                    listOf(Color(0xFFFCF9F0), Color(0xFFF8F3E6))
                                                )
                                                else -> cardBrush
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = if (active) goldAccentColor else if (isDark) Color(0xFFB8CFC6) else Color(0xFF31433D),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = formatNumeral(item.time12Ar, numeralStyle),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (active) goldAccentColor else subColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Daily Wird & Morning/Evening Athkar Section
        CompactFontScale {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    text = "الورد اليومي",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = titleColor,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                // Interactive Daily Wird Card (Dhikr & Tasbih Goal)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCounter)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cardBrush)
                            .padding(horizontal = 13.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BeadedRingIcon(
                                tint = goldAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (isWirdDone) {
                                            if (isDark) GoldHighlight else InkForeground
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .border(
                                        1.2.dp,
                                        if (isWirdDone) {
                                            if (isDark) GoldHighlight else InkForeground
                                        } else {
                                            goldAccentColor.copy(alpha = 0.65f)
                                        },
                                        RoundedCornerShape(5.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isWirdDone) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "مكتمل",
                                        tint = if (isDark) DarkEmeraldBackground else Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "الورد اليومي: ${formatNumeral(wirdPercent, numeralStyle)}%",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isDark) Color(0xFF081711) else Color(0xFFEBE7DB))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((wirdPercent / 100f).coerceIn(0f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                if (isDark) {
                                                    listOf(Color(0xFFF0D582), GoldAccent)
                                                } else {
                                                    listOf(GoldAccent, InkForeground)
                                                }
                                            )
                                        )
                                )
                            }

                            Text(
                                text = "تسبيح اليوم: ${formatNumeral(stats.todayCount, numeralStyle)} من ${formatNumeral(dailyGoal, numeralStyle)} ذكر",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "فتح المسبحة",
                            tint = subColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Morning & Evening Athkar Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAthkar)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cardBrush)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = goldAccentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "أذكار الصباح والمساء",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${formatNumeral(combinedDone, numeralStyle)} / ${formatNumeral(combinedTotal, numeralStyle)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isDark) GoldHighlight else subColor,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Offline Spiritual Companion Entry Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { companionOpen = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cardBrush)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = goldAccentColor,
                                modifier = Modifier.size(19.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الرفيق الروحاني",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (reflections.isNotEmpty()) {
                                        "${companionMood.labelAr} · تأملات محفوظة (${formatNumeral(reflections.size, numeralStyle)})"
                                    } else {
                                        "${companionMood.labelAr} · ذكر ودعاء هادئ حسب حالتك"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = subColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "فتح الرفيق الروحاني",
                            tint = subColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Quick Icons Row beneath Athkar Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        label = "المسبحة",
                        isDark = isDark,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        iconContent = {
                            BeadedRingIcon(tint = goldAccentColor, modifier = Modifier.size(18.dp))
                        },
                        onClick = onOpenCounter
                    )
                    QuickActionTile(
                        label = "التنبيهات",
                        isDark = isDark,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        iconContent = {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = goldAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = onOpenReminders
                    )
                    QuickActionTile(
                        label = "القبلة",
                        isDark = isDark,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        iconContent = {
                            Icon(
                                Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = goldAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            prayerSheetTab = 1
                            prayerSheetOpen = true
                        }
                    )
                    QuickActionTile(
                        label = "الإحصائيات",
                        isDark = isDark,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        iconContent = {
                            Icon(
                                Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = goldAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = onOpenStats
                    )
                    QuickActionTile(
                        label = if (isDark) "نهاري" else "ليلي",
                        isDark = isDark,
                        cardBorder = cardBorder,
                        modifier = Modifier.weight(1f),
                        iconContent = {
                            Icon(
                                if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = goldAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = viewModel::toggleTheme
                    )
                }
            }
        }
    }

    if (prayerSheetOpen) {
        PrayerQiblaSheet(
            initialTab = prayerSheetTab,
            daily = dailyPrayers,
            nextInfo = nextInfo,
            settings = prayerSettings,
            numeralStyle = numeralStyle,
            syncStatus = prayerSyncStatus,
            isUsingOnline = isUsingOnline,
            onDismiss = { prayerSheetOpen = false },
            onSelectCity = { cityId ->
                viewModel.updatePrayerSettings {
                    it.copy(
                        cityId = cityId,
                        customLat = null,
                        customLng = null,
                        customLocationLabel = null
                    )
                }
            },
            onUseCustomLocation = { lat, lng ->
                viewModel.useCustomLocation(lat, lng, "موقعي الحالي")
            },
            onPickCustomAdhan = { name, uri ->
                viewModel.updatePrayerSettings {
                    it.copy(customAdhanName = name, customAdhanUri = uri)
                }
            },
            onTestAdhan = {
                viewModel.testPrayerAdhan()
            },
            onChangeSourceMode = { mode ->
                viewModel.setPrayerSourceMode(mode)
            },
            onSyncNow = {
                viewModel.syncPrayerTimesNow()
            },
            onToggleMasterAlerts = { enabled ->
                viewModel.updatePrayerSettings { it.copy(alertsEnabled = enabled) }
            },
            onTogglePrayerAlert = { key, enabled ->
                viewModel.updatePrayerSettings { cfg ->
                    when (key) {
                        PrayerKey.FAJR -> cfg.copy(fajrAlert = enabled)
                        PrayerKey.DHUHR -> cfg.copy(dhuhrAlert = enabled)
                        PrayerKey.ASR -> cfg.copy(asrAlert = enabled)
                        PrayerKey.MAGHRIB -> cfg.copy(maghribAlert = enabled)
                        PrayerKey.ISHA -> cfg.copy(ishaAlert = enabled)
                    }
                }
            },
            onToggleHanafi = { hanafi ->
                viewModel.updatePrayerSettings { it.copy(asrHanafi = hanafi) }
            }
        )
    }

    if (companionOpen) {
        SpiritualCompanionSheet(
            isDark = isDark,
            numeralStyle = numeralStyle,
            mood = companionMood,
            reflections = reflections,
            onMoodChange = { companionMood = it },
            onReflectionsChange = { reflections = it },
            onDismiss = { companionOpen = false }
        )
    }
}

@Composable
private fun HidayaWordmarkEmblem(isDark: Boolean) {
    val goldColor = if (isDark) GoldHighlight else GoldAccent
    val textColor = if (isDark) Color(0xFFEED078) else InkForeground

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = goldColor,
                radius = w * 0.065f,
                center = Offset(w * 0.5f, h * 0.14f)
            )
            val dome = Path().apply {
                moveTo(w * 0.24f, h * 0.60f)
                cubicTo(w * 0.24f, h * 0.36f, w * 0.42f, h * 0.24f, w * 0.50f, h * 0.21f)
                cubicTo(w * 0.58f, h * 0.24f, w * 0.76f, h * 0.36f, w * 0.76f, h * 0.60f)
            }
            drawPath(
                dome,
                color = goldColor,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
            val book = Path().apply {
                moveTo(w * 0.12f, h * 0.68f)
                quadraticTo(w * 0.32f, h * 0.62f, w * 0.50f, h * 0.74f)
                quadraticTo(w * 0.68f, h * 0.62f, w * 0.88f, h * 0.68f)
                lineTo(w * 0.88f, h * 0.88f)
                quadraticTo(w * 0.68f, h * 0.82f, w * 0.50f, h * 0.92f)
                quadraticTo(w * 0.32f, h * 0.82f, w * 0.12f, h * 0.88f)
                close()
            }
            drawPath(
                book,
                color = goldColor,
                style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
            )
            drawLine(
                color = goldColor,
                start = Offset(w * 0.50f, h * 0.74f),
                end = Offset(w * 0.50f, h * 0.92f),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        Text(
            text = "هُدَايَة",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    isDark: Boolean,
    cardBorder: Color,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDark) DarkEmeraldSurface.copy(alpha = 0.85f) else IvorySurface,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            iconContent()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (isDark) DarkEmeraldForeground else InkForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QiblaCompassMiniDial(bearingDeg: Int, sizeDp: Int = 56) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .border(1.8.dp, GoldMid, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF1C5442), Color(0xFF0B271E), Color(0xFF061812))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "N",
            color = GoldSoft,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
        )
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f
            rotate(degrees = bearingDeg.toFloat(), pivot = c) {
                val redNeedle = Path().apply {
                    moveTo(c.x, c.y - r * 0.92f)
                    lineTo(c.x + r * 0.18f, c.y + r * 0.06f)
                    lineTo(c.x, c.y - r * 0.12f)
                    lineTo(c.x - r * 0.18f, c.y + r * 0.06f)
                    close()
                }
                val silverNeedle = Path().apply {
                    moveTo(c.x, c.y + r * 0.92f)
                    lineTo(c.x + r * 0.18f, c.y - r * 0.06f)
                    lineTo(c.x, c.y + r * 0.12f)
                    lineTo(c.x - r * 0.18f, c.y - r * 0.06f)
                    close()
                }
                drawPath(redNeedle, color = Color(0xFFE5584B))
                drawPath(silverNeedle, color = Color(0xFFDFE8E4))
            }
            drawCircle(color = GoldSoft, radius = 3.2.dp.toPx(), center = c)
            drawCircle(color = EmeraldDeep, radius = 1.4.dp.toPx(), center = c)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrayerQiblaSheet(
    initialTab: Int = 0,
    daily: DailyPrayerTimes,
    nextInfo: NextPrayerInfo,
    settings: PrayerSettingsConfig,
    numeralStyle: NumeralStyle,
    syncStatus: PrayerSyncStatus,
    isUsingOnline: Boolean,
    onDismiss: () -> Unit,
    onSelectCity: (String) -> Unit,
    onUseCustomLocation: (Double, Double) -> Unit,
    onPickCustomAdhan: (name: String?, uri: String?) -> Unit,
    onTestAdhan: () -> Unit,
    onChangeSourceMode: (PrayerSourceMode) -> Unit,
    onSyncNow: () -> Unit,
    onToggleMasterAlerts: (Boolean) -> Unit,
    onTogglePrayerAlert: (PrayerKey, Boolean) -> Unit,
    onToggleHanafi: (Boolean) -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }

    // Live device heading via accelerometer + magnetometer (safe fallback if sensors unavailable)
    val context = LocalContext.current
    var deviceAzimuth by remember { mutableFloatStateOf(0f) }
    var sensorActive by remember { mutableStateOf(false) }
    var sensorLowAccuracy by remember { mutableStateOf(false) }

    val adhanPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "adhan.mp3"
            onPickCustomAdhan(displayName, uri.toString())
            Toast.makeText(context, "تم حفظ نغمة الأذان المخصصة", Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchDeviceLocationNow() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            Toast.makeText(context, "تعذّر الوصول لخدمة الموقع على هذا الجهاز", Toast.LENGTH_SHORT).show()
            return
        }
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) best = loc
        }
        if (best != null) {
            onUseCustomLocation(best.latitude, best.longitude)
            Toast.makeText(context, "تم تحديد موقعك الحالي وتحديث المواقيت", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = when {
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> null
            }
            if (provider != null) {
                runCatching {
                    lm.getCurrentLocation(
                        provider,
                        null,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (loc != null) {
                            onUseCustomLocation(loc.latitude, loc.longitude)
                            Toast.makeText(context, "تم تحديد موقعك الحالي وتحديث المواقيت", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "تعذّر تحديد الموقع — فعّل GPS أو اختر مدينتك", Toast.LENGTH_SHORT).show()
                        }
                    }
                }.onFailure {
                    Toast.makeText(context, "تعذّر تحديد الموقع — اختر مدينتك من القائمة", Toast.LENGTH_SHORT).show()
                }
                return
            }
        }
        Toast.makeText(context, "يرجى تفعيل خدمة الموقع (GPS) أو اختيار مدينتك من القائمة", Toast.LENGTH_SHORT).show()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchDeviceLocationNow()
        } else {
            Toast.makeText(context, "لم تُمنح صلاحية الموقع — يمكنك اختيار المدينة يدوياً", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestGpsLocation() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            fetchDeviceLocationNow()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(activeTab, context, daily.city.lat, daily.city.lng) {
        if (activeTab != 1) return@DisposableEffect onDispose {}
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose {}

        val declinationDeg = runCatching {
            GeomagneticField(
                daily.city.lat.toFloat(),
                daily.city.lng.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)

        val rotationVector = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (rotationVector == null && (accel == null || magnet == null)) {
            return@DisposableEffect onDispose {}
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotation = FloatArray(9)
        val orientation = FloatArray(3)
        var hasG = false
        var hasM = false
        val alpha = 0.15f

        fun updateAzimuth(rawMagneticDeg: Float) {
            val trueNorthDeg = (rawMagneticDeg + declinationDeg + 360f) % 360f
            val delta = ((trueNorthDeg - deviceAzimuth + 540f) % 360f) - 180f
            deviceAzimuth = (deviceAzimuth + delta * 0.25f + 360f) % 360f
            sensorActive = true
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotation, event.values)
                        SensorManager.getOrientation(rotation, orientation)
                        updateAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (!hasG) {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasG = true
                        } else {
                            for (i in 0..2) gravity[i] += alpha * (event.values[i] - gravity[i])
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (!hasM) {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasM = true
                        } else {
                            for (i in 0..2) geomagnetic[i] += alpha * (event.values[i] - geomagnetic[i])
                        }
                    }
                }
                if (rotationVector == null && hasG && hasM &&
                    SensorManager.getRotationMatrix(rotation, null, gravity, geomagnetic)
                ) {
                    SensorManager.getOrientation(rotation, orientation)
                    updateAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    sensorLowAccuracy = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
        }

        if (rotationVector != null) {
            sm.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else {
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm.unregisterListener(listener) }
    }

    val filteredCities = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) IslamicCitiesCatalog.all
        else IslamicCitiesCatalog.all.filter {
            it.nameAr.contains(q) || it.countryAr.contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0C2A20),
        contentColor = CreamWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مواقيت الصلاة والقبلة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = GoldLight
                    )
                    Text(
                        text = "${daily.city.nameAr} · ${daily.city.countryAr} · حساب فلكي أوفلاين",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftMist.copy(alpha = 0.85f)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = SoftMist)
                }
            }

            // 3 Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("المواقيت والتنبيه", "بوصلة القبلة", "اختيار المدينة").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) GoldMid.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                        border = BorderStroke(
                            0.9.dp,
                            if (selected) GoldSoft.copy(alpha = 0.72f) else GoldMid.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = idx }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                letterSpacing = 0.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) GoldLight else SoftMist,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = GoldMid.copy(alpha = 0.18f))

            when (activeTab) {
                0 -> {
                    // Online / Offline Source Mode Switcher
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF133A2E),
                        border = BorderStroke(0.8.dp, GoldMid.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "مصدر مواقيت الصلاة",
                                    color = CreamWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        PrayerSourceMode.OFFLINE to "أوفلاين",
                                        PrayerSourceMode.ONLINE to "أونلاين"
                                    ).forEach { (mode, label) ->
                                        val selected = settings.sourceMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) GoldSoft else Color(0xFF0A241C),
                                            modifier = Modifier.clickable { onChangeSourceMode(mode) }
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) EmeraldDeep else SoftMist,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        syncStatus == PrayerSyncStatus.SYNCING -> "جاري التحديث أونلاين..."
                                        isUsingOnline -> "محدّث أونلاين ومحفوظ محلياً"
                                        syncStatus == PrayerSyncStatus.OFFLINE_FALLBACK -> "لا يوجد اتصال — حساب فلكي أوفلاين"
                                        else -> "حساب فلكي محلي أوفلاين"
                                    },
                                    color = SoftMist.copy(alpha = 0.85f),
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(0.8.dp, GoldMid.copy(alpha = 0.55f)),
                                    modifier = Modifier.clickable { requestGpsLocation() }
                                ) {
                                    Text(
                                        text = "موقعي GPS",
                                        color = GoldLight,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(0.8.dp, GoldMid.copy(alpha = 0.55f)),
                                    modifier = Modifier.clickable(enabled = syncStatus != PrayerSyncStatus.SYNCING) {
                                        onSyncNow()
                                    }
                                ) {
                                    Text(
                                        text = "تحديث الآن",
                                        color = GoldSoft,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Master prayer notification toggle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF133A2E),
                        border = BorderStroke(0.8.dp, GoldMid.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    "تنبيه الأذان في وقت الصلاة",
                                    color = CreamWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isUsingOnline) "إشعار محلي مطابق للمواقيت المحدّثة أونلاين" else "إشعار محلي دقيق أوفلاين بدون إنترنت",
                                    color = SoftMist.copy(alpha = 0.8f),
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = settings.alertsEnabled,
                                onCheckedChange = onToggleMasterAlerts,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EmeraldDeep,
                                    checkedTrackColor = GoldSoft
                                )
                            )
                        }
                    }

                    daily.prayers.forEachIndexed { idx, p ->
                        val isNext = idx == nextInfo.activeIndex
                        val enabled = when (p.key) {
                            PrayerKey.FAJR -> settings.fajrAlert
                            PrayerKey.DHUHR -> settings.dhuhrAlert
                            PrayerKey.ASR -> settings.asrAlert
                            PrayerKey.MAGHRIB -> settings.maghribAlert
                            PrayerKey.ISHA -> settings.ishaAlert
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isNext) GoldMid.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(0.8.dp, if (isNext) GoldSoft.copy(alpha = 0.55f) else Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isNext) "صلاة ${p.labelAr} (القادمة)" else "صلاة ${p.labelAr}",
                                    color = if (isNext) GoldLight else CreamWhite,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = formatNumeral(p.time12Ar, numeralStyle),
                                            color = GoldSoft,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Switch(
                                        checked = settings.alertsEnabled && enabled,
                                        enabled = settings.alertsEnabled,
                                        onCheckedChange = { onTogglePrayerAlert(p.key, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = EmeraldDeep,
                                            checkedTrackColor = GoldSoft
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Shafi / Hanafi Asr toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "حساب العصر وفق المذهب الحنفي",
                            color = SoftMist,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Switch(
                            checked = settings.asrHanafi,
                            onCheckedChange = onToggleHanafi,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EmeraldDeep,
                                checkedTrackColor = GoldSoft
                            )
                        )
                    }

                    // Custom Prayer Adhan / Tone Picker & Immediate Test Notification
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF133A2E),
                        border = BorderStroke(0.8.dp, GoldMid.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "نغمة تنبيه الصلاة: ${settings.customAdhanName ?: "النغمة الافتراضية"}",
                                color = CreamWhite,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(0.8.dp, GoldMid.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            adhanPickerLauncher.launch(
                                                arrayOf("audio/mpeg", "audio/mp4", "audio/x-m4a", "audio/*")
                                            )
                                        }
                                ) {
                                    Text(
                                        text = "اختيار أذان / نغمة",
                                        color = GoldLight,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
                                    )
                                }
                                if (settings.customAdhanUri != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(0.8.dp, SoftMist.copy(alpha = 0.35f)),
                                        modifier = Modifier.clickable { onPickCustomAdhan(null, null) }
                                    ) {
                                        Text(
                                            text = "افتراضي",
                                            color = SoftMist,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GoldSoft,
                                    modifier = Modifier.clickable {
                                        onTestAdhan()
                                        val sent = ReminderWorker.postTestNotification(
                                            context = context,
                                            title = "إشعار تجريبي — مواقيت الصلاة",
                                            body = "تنبيهات الأذان تعمل بنجاح خارج التطبيق (${daily.city.nameAr})",
                                            isPrayer = true
                                        )
                                        Toast.makeText(
                                            context,
                                            if (sent) "تم إرسال إشعار تجريبي" else "يرجى السماح بصلاحية الإشعارات أولاً",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Text(
                                        text = "إشعار تجريبي",
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val needleAngle = if (sensorActive) {
                        (daily.qiblaBearingDeg - deviceAzimuth + 360f) % 360f
                    } else {
                        daily.qiblaBearingDeg.toFloat()
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QiblaCompassMiniDial(
                            bearingDeg = needleAngle.roundToInt(),
                            sizeDp = 168
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${formatNumeral(daily.qiblaBearingDeg, numeralStyle)}°",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = GoldLight
                            )
                        }
                        Text(
                            text = if (sensorActive) {
                                "البوصلة تعمل مباشرة بحساس الجهاز (مع تصحيح الشمال الجغرافي) — وجّه السهم الأحمر نحو الكعبة المشرفة"
                            } else {
                                "زاوية القبلة الدقيقة من الشمال الجغرافي لمدينة ${daily.city.nameAr}"
                            },
                            color = SoftMist,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                        if (sensorActive && sensorLowAccuracy) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldMid.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, GoldSoft.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "دقة البوصلة منخفضة — حرّك الهاتف على شكل ∞ وابتعد عن المعادن للمعايرة",
                                    color = GoldLight,
                                    fontSize = 10.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث عن مدينة في العالم العربي والإسلامي...", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GoldSoft) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldSoft,
                            unfocusedBorderColor = GoldMid.copy(alpha = 0.35f),
                            focusedTextColor = CreamWhite,
                            unfocusedTextColor = CreamWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCities, key = { it.id }) { city ->
                            val selected = city.id == daily.city.id
                            val bearing = remember(city.id) {
                                PrayerTimesEngine.calculateQiblaBearing(city.lat, city.lng)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) GoldMid.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f),
                                border = if (selected) BorderStroke(1.dp, GoldSoft.copy(alpha = 0.65f)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectCity(city.id)
                                        activeTab = 0
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = city.nameAr,
                                            color = if (selected) GoldLight else CreamWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${city.countryAr} · ${city.method.labelAr}",
                                            color = SoftMist.copy(alpha = 0.8f),
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "${formatNumeral(bearing, numeralStyle)}°",
                                                color = GoldSoft,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = GoldLight,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
