package com.hidaya.app.ui.reminders

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hidaya.app.data.local.ReminderAlertMode
import com.hidaya.app.data.local.ReminderEntity
import com.hidaya.app.reminders.DeviceReliabilityHelper
import com.hidaya.app.data.prefs.AppThemeMode
import com.hidaya.app.data.prefs.PrayerSettingsConfig
import com.hidaya.app.data.prefs.PrayerSourceMode
import com.hidaya.app.data.prefs.SalawatScheduleConfig
import com.hidaya.app.data.prefs.SalawatScheduleMode
import com.hidaya.app.data.prefs.formatNumeral
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.OnlinePrayerSyncService
import com.hidaya.app.domain.prayer.PrayerKey
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import com.hidaya.app.domain.prayer.withCoordinatesOverride
import com.hidaya.app.reminders.ReminderWorker
import com.hidaya.app.ui.theme.DarkEmeraldBackground
import com.hidaya.app.ui.theme.DarkEmeraldBorder
import com.hidaya.app.ui.theme.DarkEmeraldForeground
import com.hidaya.app.ui.theme.DarkEmeraldMuted
import com.hidaya.app.ui.theme.DarkEmeraldSurface
import com.hidaya.app.ui.theme.DarkEmeraldSurfaceMuted
import com.hidaya.app.ui.theme.EmeraldPrimary
import com.hidaya.app.ui.theme.GoldAccent
import com.hidaya.app.ui.theme.GoldHighlight
import com.hidaya.app.ui.theme.InkForeground
import com.hidaya.app.ui.theme.IvoryBackground
import com.hidaya.app.ui.theme.IvoryBorder
import com.hidaya.app.ui.theme.IvorySurface
import com.hidaya.app.ui.theme.IvorySurfaceMuted
import com.hidaya.app.ui.theme.MutedSlate
import com.hidaya.app.ui.theme.StatusActiveGreen
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

private data class AthkarPreset(
    val title: String,
    val spokenText: String,
    val timeHHMM: String,
    val alertMode: ReminderAlertMode
)

private val ATHKAR_PRESETS = listOf(
    AthkarPreset("أذكار الصباح", "حان وقت أذكار الصباح، أصبحنا وأصبح الملك لله.", "05:30", ReminderAlertMode.TTS),
    AthkarPreset("أذكار المساء", "حان وقت أذكار المساء، أمسينا وأمسى الملك لله.", "16:30", ReminderAlertMode.TTS),
    AthkarPreset("أذكار النوم", "باسمك اللهم أموت وأحيا.", "22:30", ReminderAlertMode.CHIME),
    AthkarPreset("أذكار الاستيقاظ", "الحمد لله الذي أحيانا بعد ما أماتنا وإليه النشور.", "06:00", ReminderAlertMode.CHIME)
)

private val QUIET_HOUR_PRESETS = listOf(
    "23:00" to "05:00",
    "22:00" to "06:00",
    "00:00" to "07:00"
)

private val DAYS_AR = listOf(
    0 to "ح",
    1 to "ن",
    2 to "ث",
    3 to "ر",
    4 to "خ",
    5 to "ج",
    6 to "س"
)

private val DAYS_FULL_AR = mapOf(
    0 to "الأحد",
    1 to "الإثنين",
    2 to "الثلاثاء",
    3 to "الأربعاء",
    4 to "الخميس",
    5 to "الجمعة",
    6 to "السبت"
)

private fun alertModeLabelAr(mode: ReminderAlertMode): String = when (mode) {
    ReminderAlertMode.TTS -> "قراءة صوتية"
    ReminderAlertMode.CHIME -> "نغمة لطيفة"
    ReminderAlertMode.SILENT -> "صامت"
}

private fun prayerAlertModeLabelAr(mode: String): String = when (mode) {
    "CHIME" -> "نغمة لطيفة"
    "SILENT" -> "صامت"
    else -> "أذان"
}

private fun formatPreMinutesHHMM(prayerMinutes: Int, offsetMinutes: Int): String {
    val norm = (((prayerMinutes - offsetMinutes) % 1440) + 1440) % 1440
    return String.format(Locale.US, "%02d:%02d", norm / 60, norm % 60)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    modifier: Modifier = Modifier,
    viewModel: RemindersViewModel = hiltViewModel()
) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sched = prefs.salawatSchedule
    val ps = prefs.prayerSettings
    val qh = prefs.quietHours
    val isDark = prefs.themeMode == AppThemeMode.DARK_EMERALD

    val bgColor = if (isDark) DarkEmeraldBackground else IvoryBackground
    val cardBg = if (isDark) DarkEmeraldSurface else IvorySurface
    val mutedBg = if (isDark) DarkEmeraldSurfaceMuted else IvorySurfaceMuted
    val borderColor = if (isDark) DarkEmeraldBorder else IvoryBorder
    val goldColor = if (isDark) GoldHighlight else GoldAccent
    val inkColor = if (isDark) DarkEmeraldForeground else InkForeground
    val subColor = if (isDark) DarkEmeraldMuted else MutedSlate
    val accentBtnBg = if (isDark) GoldHighlight else EmeraldPrimary
    val accentBtnFg = if (isDark) DarkEmeraldBackground else IvoryBackground

    val city = remember(ps.cityId, ps.customLat, ps.customLng, ps.customLocationLabel) {
        IslamicCitiesCatalog.findById(ps.cityId).withCoordinatesOverride(
            ps.customLat,
            ps.customLng,
            ps.customLocationLabel
        )
    }
    val today = remember { LocalDate.now() }
    val dailyPrayers = remember(city.id, today, ps.asrHanafi, ps.sourceMode) {
        val cached = if (ps.sourceMode == PrayerSourceMode.ONLINE) {
            OnlinePrayerSyncService.loadCached(context, city, today, ps.asrHanafi)
        } else {
            null
        }
        cached ?: PrayerTimesEngine.calculateDaily(
            city = city,
            date = today,
            asrHanafi = ps.asrHanafi
        )
    }

    val nowHHMM = remember {
        val now = LocalTime.now()
        String.format(Locale.US, "%02d:%02d", now.hour, now.minute)
    }
    val quietActiveNow = qh.contains(nowHHMM)

    var showAddTimeDialog by remember { mutableStateOf(false) }
    var editingQuietTarget by remember { mutableStateOf<String?>(null) } // "start" or "end"
    var showReminderEditor by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var draftPreset by remember { mutableStateOf<AthkarPreset?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "custom_salawat.mp3"
            viewModel.updateSalawatSchedule {
                it.copy(customAudioName = displayName, customAudioUri = uri.toString())
            }
        }
    }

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
            viewModel.updateCustomAdhan(displayName, uri.toString())
            Toast.makeText(context, "تم حفظ نغمة الأذان المخصصة", Toast.LENGTH_SHORT).show()
        }
    }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = if (isDark) DarkEmeraldBackground else Color.White,
        checkedTrackColor = goldColor,
        uncheckedThumbColor = subColor,
        uncheckedTrackColor = mutedBg,
        uncheckedBorderColor = borderColor
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "التنبيهات وأوقات السكينة",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) GoldHighlight else InkForeground
                    )
                    Text(
                        text = "تخصيص تنبيهات مواقيت الصلاة والأذكار وضبط أوقات السكينة",
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor
                    )
                }
                Button(
                    onClick = {
                        editingReminder = null
                        draftPreset = null
                        showReminderEditor = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentBtnBg,
                        contentColor = accentBtnFg
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ تذكير", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // 1. Custom Prayer Time Alerts Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تنبيهات مواقيت الصلاة المخصصة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = inkColor
                            )
                            Text(
                                text = "${city.nameAr} · اختر الصلوات وموعد التنبيه قبل الأذان",
                                style = MaterialTheme.typography.bodySmall,
                                color = subColor
                            )
                        }
                        Switch(
                            checked = ps.alertsEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.updatePrayerSettings { it.copy(alertsEnabled = enabled) }
                            },
                            colors = switchColors
                        )
                    }

                    // Per-prayer toggles with live times
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dailyPrayers.prayers.forEach { prayer ->
                            val enabled = when (prayer.key) {
                                PrayerKey.FAJR -> ps.fajrAlert
                                PrayerKey.DHUHR -> ps.dhuhrAlert
                                PrayerKey.ASR -> ps.asrAlert
                                PrayerKey.MAGHRIB -> ps.maghribAlert
                                PrayerKey.ISHA -> ps.ishaAlert
                            }
                            val preText = if (ps.preAlertMinutes > 0 && enabled) {
                                formatPreMinutesHHMM(prayer.minutesSinceMidnight, ps.preAlertMinutes)
                            } else {
                                null
                            }
                            Surface(
                                modifier = Modifier
                                    .width(96.dp)
                                    .clickable {
                                        viewModel.updatePrayerSettings { cfg ->
                                            when (prayer.key) {
                                                PrayerKey.FAJR -> cfg.copy(fajrAlert = !cfg.fajrAlert)
                                                PrayerKey.DHUHR -> cfg.copy(dhuhrAlert = !cfg.dhuhrAlert)
                                                PrayerKey.ASR -> cfg.copy(asrAlert = !cfg.asrAlert)
                                                PrayerKey.MAGHRIB -> cfg.copy(maghribAlert = !cfg.maghribAlert)
                                                PrayerKey.ISHA -> cfg.copy(ishaAlert = !cfg.ishaAlert)
                                            }
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (enabled) mutedBg else bgColor,
                                border = BorderStroke(
                                    width = if (enabled) 1.2.dp else 1.dp,
                                    color = if (enabled) goldColor else borderColor
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = prayer.labelAr,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (enabled) inkColor else subColor,
                                        maxLines = 1
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = formatNumeral(prayer.time24, prefs.numeralStyle),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (enabled) goldColor else subColor,
                                            maxLines = 1
                                        )
                                        if (preText != null) {
                                            Text(
                                                text = "-${formatNumeral(ps.preAlertMinutes, prefs.numeralStyle)}د (${formatNumeral(preText, prefs.numeralStyle)})",
                                                fontSize = 9.sp,
                                                color = subColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = borderColor)

                    // Pre-prayer offset chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "تنبيه قبل الأذان",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = inkColor
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PrayerSettingsConfig.ALLOWED_PRE_ALERT_MINUTES.forEach { mins ->
                                val selected = ps.preAlertMinutes == mins
                                val label = if (mins == 0) {
                                    "عند الأذان فقط"
                                } else {
                                    "قبل ${formatNumeral(mins, prefs.numeralStyle)} د"
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        viewModel.updatePrayerSettings { it.copy(preAlertMinutes = mins) }
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accentBtnBg,
                                        selectedLabelColor = accentBtnFg
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = borderColor)

                    // Alert mode + custom adhan + test
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "نمط صوت تنبيه الصلاة",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = inkColor
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PrayerSettingsConfig.ALLOWED_ALERT_MODES.forEach { mode ->
                                FilterChip(
                                    selected = ps.prayerAlertMode == mode,
                                    onClick = {
                                        viewModel.updatePrayerSettings { it.copy(prayerAlertMode = mode) }
                                    },
                                    label = {
                                        Text(
                                            prayerAlertModeLabelAr(mode),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accentBtnBg,
                                        selectedLabelColor = accentBtnFg
                                    )
                                )
                            }
                        }
                        Text(
                            text = "نغمة الأذان: ${ps.customAdhanName ?: "النغمة الافتراضية للنظام"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = subColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    adhanPickerLauncher.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/x-m4a", "audio/*"))
                                },
                                border = BorderStroke(1.dp, goldColor.copy(alpha = 0.6f))
                            ) {
                                Text("اختيار أذان / نغمة", color = inkColor, maxLines = 1)
                            }
                            if (ps.customAdhanUri != null) {
                                TextButton(onClick = { viewModel.updateCustomAdhan(null, null) }) {
                                    Text("استعادة الافتراضي", color = goldColor, maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = { viewModel.testPrayerAdhan() },
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Text("تجربة الأذان", color = inkColor, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val sent = ReminderWorker.postTestNotification(
                                        context = context,
                                        title = "إشعار تجريبي — هداية",
                                        body = "تنبيهات مواقيت الصلاة والأذكار وأوقات السكينة تعمل بنجاح خارج التطبيق.",
                                        isPrayer = true
                                    )
                                    Toast.makeText(
                                        context,
                                        if (sent) "تم إرسال الإشعار التجريبي بنجاح" else "يرجى تفعيل صلاحية الإشعارات من إعدادات الجهاز",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentBtnBg,
                                    contentColor = accentBtnFg
                                )
                            ) {
                                Text("إرسال إشعار تجريبي", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 2. Quiet Hours / أوقات السكينة Card (FULLY EDITABLE!)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "أوقات السكينة",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = inkColor
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        !qh.enabled -> mutedBg
                                        quietActiveNow -> goldColor.copy(alpha = 0.16f)
                                        else -> StatusActiveGreen.copy(alpha = 0.14f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            !qh.enabled -> borderColor
                                            quietActiveNow -> goldColor
                                            else -> StatusActiveGreen.copy(alpha = 0.45f)
                                        }
                                    )
                                ) {
                                    Text(
                                        text = when {
                                            !qh.enabled -> "متوقف"
                                            quietActiveNow -> "مفعّل الآن"
                                            else -> "خارج وقت السكينة"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            !qh.enabled -> subColor
                                            quietActiveNow -> goldColor
                                            else -> StatusActiveGreen
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "كتم الصوت والقراءة الصوتية أثناء النوم أو الراحة (يدعم الفترات الليلية)",
                                style = MaterialTheme.typography.bodySmall,
                                color = subColor
                            )
                        }
                        Switch(
                            checked = qh.enabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateQuietHours(qh.copy(enabled = enabled))
                            },
                            colors = switchColors
                        )
                    }

                    // Editable Start & End Time Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = qh.enabled) { editingQuietTarget = "start" },
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("من الساعة", style = MaterialTheme.typography.labelSmall, color = subColor)
                                Spacer(Modifier.height(2.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = formatNumeral(qh.startHHMM, prefs.numeralStyle),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (qh.enabled) goldColor else subColor
                                    )
                                }
                                Text("اضغط للتعديل", style = MaterialTheme.typography.labelSmall, color = subColor)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = qh.enabled) { editingQuietTarget = "end" },
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("إلى الساعة", style = MaterialTheme.typography.labelSmall, color = subColor)
                                Spacer(Modifier.height(2.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = formatNumeral(qh.endHHMM, prefs.numeralStyle),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (qh.enabled) goldColor else subColor
                                    )
                                }
                                Text("اضغط للتعديل", style = MaterialTheme.typography.labelSmall, color = subColor)
                            }
                        }
                    }

                    // Quick Presets
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QUIET_HOUR_PRESETS.forEach { (start, end) ->
                            val selected = qh.startHHMM == start && qh.endHHMM == end
                            FilterChip(
                                selected = selected,
                                enabled = qh.enabled,
                                onClick = {
                                    viewModel.updateQuietHours(qh.copy(startHHMM = start, endHHMM = end))
                                },
                                label = {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = formatNumeral("$start – $end", prefs.numeralStyle),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentBtnBg,
                                    selectedLabelColor = accentBtnFg
                                )
                            )
                        }
                    }

                    // Exempt prayer times from quiet hours
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "استثناء مواقيت الصلاة من أوقات السكينة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = inkColor
                                )
                                Text(
                                    text = "إبقاء صوت الأذان وتنبيه الفجر مفعّلاً حتى خلال وقت السكينة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subColor
                                )
                            }
                            Checkbox(
                                checked = qh.allowPrayersDuringQuietHours,
                                onCheckedChange = { checked ->
                                    viewModel.updateQuietHours(qh.copy(allowPrayersDuringQuietHours = checked))
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Salawat «كل وقت بوقته» Scheduler Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "الصلاة على النبي ﷺ «كل وقت بوقته»",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = inkColor
                            )
                            Text(
                                "تراجع تلقائي: ملف محلي ← salawat_voice.m4a ← TTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor
                            )
                        }
                        Switch(
                            checked = sched.enabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateSalawatSchedule { it.copy(enabled = enabled) }
                            },
                            colors = switchColors
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            SalawatScheduleMode.INTERVAL to "فواصل زمنية",
                            SalawatScheduleMode.FIXED_TIMES to "مواعيد ثابتة",
                            SalawatScheduleMode.SMART_RANDOM to "عشوائي ذكي"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = sched.mode == mode,
                                onClick = { viewModel.updateSalawatSchedule { it.copy(mode = mode) } },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentBtnBg,
                                    selectedLabelColor = accentBtnFg
                                )
                            )
                        }
                    }

                    when (sched.mode) {
                        SalawatScheduleMode.INTERVAL -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SalawatScheduleConfig.ALLOWED_INTERVALS.forEach { mins ->
                                    val label = when (mins) {
                                        60 -> "ساعة"
                                        120 -> "ساعتين"
                                        180 -> "${formatNumeral(3, prefs.numeralStyle)} ساعات"
                                        240 -> "${formatNumeral(4, prefs.numeralStyle)} ساعات"
                                        else -> "${formatNumeral(mins, prefs.numeralStyle)} د"
                                    }
                                    FilterChip(
                                        selected = sched.intervalMinutes == mins,
                                        onClick = {
                                            viewModel.updateSalawatSchedule { it.copy(intervalMinutes = mins) }
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accentBtnBg,
                                            selectedLabelColor = accentBtnFg
                                        )
                                    )
                                }
                            }
                        }

                        SalawatScheduleMode.FIXED_TIMES -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    sched.fixedTimes.forEach { time ->
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            FilterChip(
                                                selected = true,
                                                onClick = {
                                                    viewModel.updateSalawatSchedule {
                                                        it.copy(fixedTimes = it.fixedTimes.filterNot { x -> x == time })
                                                    }
                                                },
                                                label = { Text(formatNumeral(time, prefs.numeralStyle)) }
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(onClick = { showAddTimeDialog = true }) {
                                    Text("إضافة موعد ثابت (HH:mm)", color = inkColor)
                                }
                            }
                        }

                        SalawatScheduleMode.SMART_RANDOM -> {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "${formatNumeral(sched.randomMinMinutes, prefs.numeralStyle)} – ${formatNumeral(sched.randomMaxMinutes, prefs.numeralStyle)} د",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subColor
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = {
                            audioPickerLauncher.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/x-m4a", "audio/*"))
                        }) {
                            Text("استيراد mp3/m4a", color = inkColor, maxLines = 1)
                        }
                        if (sched.customAudioUri != null) {
                            TextButton(onClick = {
                                viewModel.updateSalawatSchedule {
                                    it.copy(customAudioName = null, customAudioUri = null)
                                }
                            }) {
                                Text("استعادة الافتراضي", color = goldColor, maxLines = 1)
                            }
                        }
                        Button(
                            onClick = { viewModel.testSalawatAudio() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentBtnBg,
                                contentColor = accentBtnFg
                            )
                        ) {
                            Text("تجربة الصوت", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = sched.respectSilentMode,
                            onCheckedChange = { checked ->
                                viewModel.updateSalawatSchedule { it.copy(respectSilentMode = checked) }
                            }
                        )
                        Text(
                            "احترام وضع الصامت / عدم الإزعاج (DND)",
                            style = MaterialTheme.typography.bodySmall,
                            color = subColor
                        )
                    }
                }
            }
        }

        // 4. Battery Optimization & Real-Device Reliability Diagnostics Card
        item {
            val lifecycleOwner = LocalLifecycleOwner.current
            var status by remember { mutableStateOf(DeviceReliabilityHelper.readStatus(context)) }

            DisposableEffect(lifecycleOwner, context) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        status = DeviceReliabilityHelper.readStatus(context)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ضمان وصول الإشعارات خارج التطبيق",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = inkColor
                    )

                    // Live permission & battery status checklist
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReliabilityStatusRow(
                            label = "صلاحية الإشعارات",
                            ok = status.notificationsEnabled,
                            inkColor = inkColor,
                            goldColor = goldColor
                        )
                        ReliabilityStatusRow(
                            label = "المنبّهات الدقيقة (Exact Alarms)",
                            ok = status.exactAlarmsAllowed,
                            inkColor = inkColor,
                            goldColor = goldColor
                        )
                        ReliabilityStatusRow(
                            label = "استثناء تحسين البطارية",
                            ok = status.batteryUnrestricted,
                            inkColor = inkColor,
                            goldColor = goldColor
                        )
                    }

                    Text(
                        text = "بعض الهواتف توقف تنبيهات الصلاة والأذكار تلقائياً لتوفير البطارية:\n" +
                            "• شاومي (MIUI / HyperOS): فعّل التشغيل التلقائي واضبط البطارية على «بلا قيود».\n" +
                            "• هواوي (EMUI): افتح تشغيل التطبيقات ← هداية ← إدارة يدوية.\n" +
                            "• سامسونج (One UI): اضبط البطارية على «غير مقيدة» واستثنِ التطبيق من السكون العميق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { DeviceReliabilityHelper.openBatteryExemption(context) },
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Text("استثناء البطارية", color = inkColor, maxLines = 1)
                        }
                        if (!status.exactAlarmsAllowed) {
                            OutlinedButton(
                                onClick = { DeviceReliabilityHelper.openExactAlarmSettings(context) },
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Text("السماح بالمنبّه الدقيق", color = inkColor, maxLines = 1)
                            }
                        }
                        if (!status.notificationsEnabled) {
                            OutlinedButton(
                                onClick = { DeviceReliabilityHelper.openNotificationSettings(context) },
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Text("تفعيل الإشعارات", color = inkColor, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { DeviceReliabilityHelper.openOemAutostartSettings(context) },
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Text(
                                "التشغيل التلقائي (${status.manufacturerLabelAr})",
                                color = inkColor,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val ok = DeviceReliabilityHelper.scheduleOutsideAppTestInSeconds(context, 10)
                            Toast.makeText(
                                context,
                                if (ok) "أغلق التطبيق أو اقفل الشاشة — سيصل إشعار تجريبي بعد ١٠ ثوانٍ"
                                else "تعذّرت جدولة الاختبار، تأكد من صلاحية الإشعارات والمنبّهات",
                                Toast.LENGTH_LONG
                            ).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = goldColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "اختبار خارج التطبيق (بعد 10 ثوانٍ)",
                            color = Color(0xFF0A1F18),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 5. Custom Athkar Alerts Header & Quick Presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تنبيهات الأذكار المخصصة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = inkColor
                    )
                    TextButton(onClick = {
                        editingReminder = null
                        draftPreset = null
                        showReminderEditor = true
                    }) {
                        Text("+ إضافة تذكير", color = goldColor, fontWeight = FontWeight.Bold)
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ATHKAR_PRESETS.forEach { preset ->
                        Surface(
                            modifier = Modifier.clickable {
                                editingReminder = null
                                draftPreset = preset
                                showReminderEditor = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Text(
                                text = "+ ${preset.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = subColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Reminder Items List
        items(reminders, key = { it.id }) { rem ->
            val overlaps = qh.contains(rem.timeHHMM)
            val daysSummary = if (rem.daysOfWeek.size >= 7) {
                "يومياً"
            } else {
                rem.daysOfWeek.sorted().mapNotNull { DAYS_FULL_AR[it] }.joinToString("، ")
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, borderColor)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        formatNumeral(rem.timeHHMM, prefs.numeralStyle),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = goldColor,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    rem.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = inkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "$daysSummary · ${alertModeLabelAr(rem.alertMode)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor
                            )
                            Text(
                                text = rem.spokenText,
                                style = MaterialTheme.typography.bodySmall,
                                color = inkColor.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = rem.enabled,
                            onCheckedChange = { viewModel.toggleReminder(rem) },
                            colors = switchColors
                        )
                    }
                    if (overlaps && rem.enabled) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(goldColor.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "هذا الوقت يقع ضمن أوقات السكينة (${formatNumeral(qh.startHHMM, prefs.numeralStyle)} – ${formatNumeral(qh.endHHMM, prefs.numeralStyle)}) وسيُكتم تلقائياً.",
                                style = MaterialTheme.typography.labelSmall,
                                color = goldColor
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = {
                            editingReminder = rem
                            draftPreset = null
                            showReminderEditor = true
                        }) {
                            Text("تعديل", color = goldColor)
                        }
                        TextButton(onClick = { viewModel.deleteReminder(rem.id) }) {
                            Text("حذف", color = Color(0xFFD96B59))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    // Quiet Hours Interactive Time Stepper Dialog
    editingQuietTarget?.let { target ->
        val current = if (target == "start") qh.startHHMM else qh.endHHMM
        val parts = current.split(":")
        var hour by remember(target, current) {
            mutableIntStateOf((parts.getOrNull(0)?.toIntOrNull() ?: 23).coerceIn(0, 23))
        }
        var minute by remember(target, current) {
            mutableIntStateOf((parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59))
        }
        val titleText = if (target == "start") "بداية أوقات السكينة" else "نهاية أوقات السكينة"
        AlertDialog(
            onDismissRequest = { editingQuietTarget = null },
            title = { Text(titleText, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = formatNumeral(String.format(Locale.US, "%02d:%02d", hour, minute), prefs.numeralStyle),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = goldColor,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("الساعة", style = MaterialTheme.typography.labelSmall, color = subColor)
                                TextButton(onClick = { hour = (hour + 1) % 24 }) { Text("+", fontSize = 20.sp) }
                                TextButton(onClick = { hour = (hour + 23) % 24 }) { Text("−", fontSize = 20.sp) }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("الدقيقة", style = MaterialTheme.typography.labelSmall, color = subColor)
                                TextButton(onClick = { minute = (minute + 5) % 60 }) { Text("+", fontSize = 20.sp) }
                                TextButton(onClick = { minute = (minute + 55) % 60 }) { Text("−", fontSize = 20.sp) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
                    val updated = if (target == "start") qh.copy(startHHMM = formatted) else qh.copy(endHHMM = formatted)
                    viewModel.updateQuietHours(updated)
                    editingQuietTarget = null
                }) { Text("حفظ", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editingQuietTarget = null }) { Text("إلغاء") }
            }
        )
    }

    // Add Fixed Salawat Time Dialog
    if (showAddTimeDialog) {
        var newTime by remember { mutableStateOf("15:00") }
        AlertDialog(
            onDismissRequest = { showAddTimeDialog = false },
            title = { Text("إضافة موعد ثابت") },
            text = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = newTime,
                        onValueChange = { newTime = it },
                        label = { Text("HH:mm (00:00–23:59)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val regex = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")
                    if (regex.matches(newTime.trim())) {
                        viewModel.updateSalawatSchedule {
                            it.copy(fixedTimes = (it.fixedTimes + newTime.trim()).distinct().sorted())
                        }
                        showAddTimeDialog = false
                    }
                }) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTimeDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // Full Add / Edit Custom Reminder Dialog
    if (showReminderEditor) {
        val target = editingReminder
        val seed = draftPreset
        var title by remember(target?.id, seed?.title) {
            mutableStateOf(target?.title ?: seed?.title ?: "")
        }
        var text by remember(target?.id, seed?.spokenText) {
            mutableStateOf(target?.spokenText ?: seed?.spokenText ?: "")
        }
        var time by remember(target?.id, seed?.timeHHMM) {
            mutableStateOf(target?.timeHHMM ?: seed?.timeHHMM ?: "07:00")
        }
        var days by remember(target?.id, seed?.title) {
            mutableStateOf(target?.daysOfWeek ?: listOf(0, 1, 2, 3, 4, 5, 6))
        }
        var mode by remember(target?.id, seed?.alertMode) {
            mutableStateOf(target?.alertMode ?: seed?.alertMode ?: ReminderAlertMode.TTS)
        }
        var errorMsg by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReminderEditor = false },
            title = {
                Text(
                    if (target != null) "تعديل التذكير" else "إضافة تذكير جديد",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; errorMsg = "" },
                        label = { Text("عنوان التذكير") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = time,
                            onValueChange = { time = it; errorMsg = "" },
                            label = { Text("الوقت (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text("أيام التكرار", style = MaterialTheme.typography.labelMedium, color = subColor)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DAYS_AR.forEach { (dayVal, shortLabel) ->
                            val selected = days.contains(dayVal)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    days = if (selected) days.filterNot { it == dayVal } else (days + dayVal).sorted()
                                },
                                label = { Text(shortLabel, maxLines = 1) }
                            )
                        }
                    }
                    Text("نوع التنبيه", style = MaterialTheme.typography.labelMedium, color = subColor)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(ReminderAlertMode.TTS, ReminderAlertMode.CHIME, ReminderAlertMode.SILENT).forEach { m ->
                            FilterChip(
                                selected = mode == m,
                                onClick = { mode = m },
                                label = { Text(alertModeLabelAr(m), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("نص التذكير الصوتي") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (qh.contains(time.trim())) {
                        Text(
                            text = "ملاحظة: هذا الوقت يقع ضمن أوقات السكينة وسيُكتم صوته.",
                            style = MaterialTheme.typography.labelSmall,
                            color = goldColor
                        )
                    }
                    if (errorMsg.isNotEmpty()) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD96B59)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val regex = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")
                    when {
                        title.trim().isEmpty() -> errorMsg = "يرجى إدخال عنوان التذكير."
                        !regex.matches(time.trim()) -> errorMsg = "صيغة الوقت غير صحيحة (HH:mm)."
                        days.isEmpty() -> errorMsg = "اختر يوماً واحداً على الأقل."
                        target != null -> {
                            viewModel.updateReminder(target, title, text, time.trim(), days, mode)
                            showReminderEditor = false
                        }
                        else -> {
                            viewModel.addReminder(title, text, time.trim(), days, mode)
                            showReminderEditor = false
                        }
                    }
                }) { Text("حفظ", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showReminderEditor = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ReliabilityStatusRow(
    label: String,
    ok: Boolean,
    inkColor: Color,
    goldColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = inkColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = if (ok) goldColor.copy(alpha = 0.16f) else Color(0xFFD96B59).copy(alpha = 0.16f),
            border = BorderStroke(
                0.8.dp,
                if (ok) goldColor.copy(alpha = 0.55f) else Color(0xFFD96B59).copy(alpha = 0.6f)
            )
        ) {
            Text(
                text = if (ok) "مفعّل" else "يحتاج ضبط",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (ok) goldColor else Color(0xFFD96B59),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
            )
        }
    }
}

