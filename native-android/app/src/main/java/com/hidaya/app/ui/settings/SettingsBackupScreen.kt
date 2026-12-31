package com.hidaya.app.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hidaya.app.data.prefs.AppThemeMode
import com.hidaya.app.data.prefs.HapticStrength
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.RingFinish
import com.hidaya.app.data.prefs.formatNumeral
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
import com.hidaya.app.ui.theme.MutedSlate
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsBackupScreen(
    modifier: Modifier = Modifier,
    onOpenReminders: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    viewModel: SettingsBackupViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()
    val validationResult by viewModel.validationResult.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var dhikrGoalText by remember(prefs.dailyDhikrGoal) { mutableStateOf(prefs.dailyDhikrGoal.toString()) }
    var salawatGoalText by remember(prefs.dailySalawatGoal) { mutableStateOf(prefs.dailySalawatGoal.toString()) }
    var extraExpanded by remember { mutableStateOf(false) }

    val fridayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setFridaySalawatEnabled(true)
        } else {
            Toast.makeText(context, "يرجى السماح بصلاحية الإشعارات لتصلك رسالة الجمعة.", Toast.LENGTH_SHORT).show()
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = exportedJson
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "تم تصدير النسخة الاحتياطية بنجاح.", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "تعذّر حفظ الملف.", Toast.LENGTH_SHORT).show()
            }
        }
        viewModel.clearExportBuffer()
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (!raw.isNullOrBlank()) {
                viewModel.validateBackupJson(raw)
            } else {
                Toast.makeText(context, "تعذّرت قراءة ملف JSON.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(exportedJson) {
        if (exportedJson != null) {
            exportFileLauncher.launch("hidaya-backup-v2-${LocalDate.now()}.json")
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearStatus()
        }
    }

    val isDark = prefs.themeMode == AppThemeMode.DARK_EMERALD
    val numeralStyle = prefs.numeralStyle
    val pageBg = if (isDark) DarkEmeraldBackground else IvoryBackground
    val cardBorder = if (isDark) GoldHighlight.copy(alpha = 0.22f) else IvoryBorder
    val goldColor = if (isDark) GoldHighlight else GoldAccent
    val goldBorder = if (isDark) GoldHighlight.copy(alpha = 0.50f) else GoldBorderLight
    val titleColor = if (isDark) DarkEmeraldForeground else InkForeground
    val subColor = if (isDark) DarkEmeraldMuted else MutedSlate
    val cardBrush = if (isDark) {
        Brush.verticalGradient(listOf(DarkEmeraldSurface, DarkEmeraldGradientEnd))
    } else {
        Brush.verticalGradient(listOf(IvorySurface, IvorySurface))
    }

    val athkarAlertsEnabled = reminders.any {
        (it.id == "rem-morning" ||
            it.id == "rem-evening" ||
            it.title.contains("أذكار الصباح") ||
            it.title.contains("أذكار المساء")) && it.enabled
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        CompactFontScale {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)) {
                        Text(
                            text = "الإعدادات",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            color = titleColor
                        )
                        Text(
                            text = "تخصيص المظهر والتنبيهات والنسخ الاحتياطي",
                            style = MaterialTheme.typography.bodySmall,
                            color = subColor
                        )
                    }
                }

                // 1. Appearance & Display Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cardBrush)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeader(Icons.Rounded.Palette, "المظهر والعرض", goldColor, titleColor)

                            Text(
                                text = "نمط الألوان",
                                style = MaterialTheme.typography.labelMedium,
                                color = subColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SelectableOptionButton(
                                    label = "الوضع النهاري",
                                    icon = Icons.Rounded.LightMode,
                                    selected = !isDark,
                                    isDark = isDark,
                                    cardBorder = cardBorder,
                                    titleColor = titleColor,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setThemeMode(AppThemeMode.IVORY_LIGHT) }
                                )
                                SelectableOptionButton(
                                    label = "الوضع الليلي",
                                    icon = Icons.Rounded.DarkMode,
                                    selected = isDark,
                                    isDark = isDark,
                                    cardBorder = cardBorder,
                                    titleColor = titleColor,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setThemeMode(AppThemeMode.DARK_EMERALD) }
                                )
                            }

                            Text(
                                text = "صيغة الأرقام",
                                style = MaterialTheme.typography.labelMedium,
                                color = subColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SelectableOptionButton(
                                    label = "الأرقام العربية (١٢٣)",
                                    icon = null,
                                    selected = numeralStyle == NumeralStyle.HINDI,
                                    isDark = isDark,
                                    cardBorder = cardBorder,
                                    titleColor = titleColor,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setNumeralStyle(NumeralStyle.HINDI) }
                                )
                                SelectableOptionButton(
                                    label = "الأرقام الإنجليزية (123)",
                                    icon = null,
                                    selected = numeralStyle == NumeralStyle.WESTERN,
                                    isDark = isDark,
                                    cardBorder = cardBorder,
                                    titleColor = titleColor,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.setNumeralStyle(NumeralStyle.WESTERN) }
                                )
                            }
                        }
                    }
                }

                // 2. Notifications & Alerts Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cardBrush)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                SectionHeader(Icons.Rounded.Notifications, "الإشعارات والتنبيهات", goldColor, titleColor)
                            }
                            HorizontalDivider(color = cardBorder)
                            ToggleSettingRow(
                                title = "تنبيهات الأذان ومواقيت الصلاة",
                                subtitle = "تفعيل أو إيقاف إشعارات الصلوات الخمس",
                                checked = prefs.prayerSettings.alertsEnabled,
                                isDark = isDark,
                                titleColor = titleColor,
                                subColor = subColor,
                                goldColor = goldColor,
                                onCheckedChange = viewModel::setPrayerAlertsEnabled
                            )
                            HorizontalDivider(color = cardBorder)
                            ToggleSettingRow(
                                title = "تذكير أذكار الصباح والمساء",
                                subtitle = "إشعارات الأذكار اليومية بعد الفجر والعصر",
                                checked = athkarAlertsEnabled,
                                isDark = isDark,
                                titleColor = titleColor,
                                subColor = subColor,
                                goldColor = goldColor,
                                onCheckedChange = viewModel::setAthkarAlertsEnabled
                            )
                            HorizontalDivider(color = cardBorder)
                            ToggleSettingRow(
                                title = "تذكير الصلاة على النبي يوم الجمعة",
                                subtitle = "إشعار أسبوعي عند دخول يوم الجمعة",
                                checked = prefs.fridaySalawatEnabled,
                                isDark = isDark,
                                titleColor = titleColor,
                                subColor = subColor,
                                goldColor = goldColor,
                                onCheckedChange = { enabled ->
                                    if (!enabled) {
                                        viewModel.setFridaySalawatEnabled(false)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.setFridaySalawatEnabled(true)
                                        } else {
                                            fridayPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        // Android 12 and below: never request POST_NOTIFICATIONS; verify via NotificationManagerCompat
                                        viewModel.setFridaySalawatEnabled(true)
                                        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                                            Toast.makeText(
                                                context,
                                                "تم تفعيل التذكير؛ يرجى السماح بإشعارات التطبيق من إعدادات الجهاز لتصلك رسالة الجمعة.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            )
                            HorizontalDivider(color = cardBorder)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenReminders)
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تخصيص أوقات السكينة والصلاة على النبي ﷺ",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = goldColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = null,
                                    tint = subColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Data & JSON Backup Card (uses existing BackupManager / BackupValidator unchanged)
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cardBrush)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeader(Icons.Rounded.Storage, "البيانات والنسخ الاحتياطي", goldColor, titleColor)
                            Text(
                                text = "صدّر بياناتك أو استورد نسخة احتياطية بصيغة JSON محلياً على جهازك.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = viewModel::prepareExport,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDark) GoldHighlight else InkForeground,
                                        contentColor = if (isDark) DarkEmeraldBackground else IvoryBackground
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تصدير JSON", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { importFileLauncher.launch(arrayOf("application/json", "text/plain")) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, goldBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = goldColor),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("استيراد JSON", maxLines = 1)
                                }
                            }

                            validationResult?.let { res ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) DarkEmeraldBackground else Color(0xFFFCF9F0),
                                    border = BorderStroke(
                                        1.dp,
                                        if (res.valid) goldBorder else Color(0xFFB42318)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (res.valid && res.payload != null) {
                                            Text(
                                                text = "الملف جاهز (${formatNumeral(res.payload.athkar.size, numeralStyle)} ذكر · ${formatNumeral(res.payload.reminders.size, numeralStyle)} تذكير)",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = titleColor
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { viewModel.applyValidatedBackup(replaceAll = false) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (isDark) GoldHighlight else InkForeground,
                                                        contentColor = if (isDark) DarkEmeraldBackground else IvoryBackground
                                                    ),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("دمج البيانات", maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.applyValidatedBackup(replaceAll = true) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, goldBorder),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = goldColor),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("استبدال الكل", maxLines = 1)
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = res.errors.firstOrNull() ?: "ملف النسخة الاحتياطية غير صالح.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDark) Color(0xFFF5B7B1) else Color(0xFFB42318)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Collapsible Extra Preferences Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cardBrush)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { extraExpanded = !extraExpanded }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeader(Icons.Rounded.Tune, "تخصيص إضافي للمسبحة والأهداف", goldColor, titleColor)
                                Icon(
                                    imageVector = if (extraExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = subColor
                                )
                            }

                            if (extraExpanded) {
                                HorizontalDivider(color = cardBorder)
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("طلاء خاتم التسبيح", style = MaterialTheme.typography.labelMedium, color = subColor)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            RingFinish.EMERALD to "زمردي",
                                            RingFinish.OBSIDIAN to "سبج فاخر",
                                            RingFinish.IVORY to "عاجي ملكي"
                                        ).forEach { (finish, label) ->
                                            SelectableOptionButton(
                                                label = label,
                                                icon = null,
                                                selected = prefs.ringFinish == finish,
                                                isDark = isDark,
                                                cardBorder = cardBorder,
                                                titleColor = titleColor,
                                                onClick = { viewModel.setRingFinish(finish) }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            OutlinedTextField(
                                                value = dhikrGoalText,
                                                onValueChange = { dhikrGoalText = it.filter(Char::isDigit) },
                                                label = { Text("هدف الأذكار") },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = goldColor,
                                                    unfocusedBorderColor = cardBorder,
                                                    focusedTextColor = titleColor,
                                                    unfocusedTextColor = titleColor
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = salawatGoalText,
                                                onValueChange = { salawatGoalText = it.filter(Char::isDigit) },
                                                label = { Text("هدف الصلاة ﷺ") },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = goldColor,
                                                    unfocusedBorderColor = cardBorder,
                                                    focusedTextColor = titleColor,
                                                    unfocusedTextColor = titleColor
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            viewModel.updateDailyGoals(
                                                dhikrGoalText.toIntOrNull() ?: 300,
                                                salawatGoalText.toIntOrNull() ?: 100
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isDark) GoldHighlight else InkForeground,
                                            contentColor = if (isDark) DarkEmeraldBackground else IvoryBackground
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("حفظ الأهداف اليومية")
                                    }

                                    HorizontalDivider(color = cardBorder)
                                    ToggleSettingRow("صوت النقر الميكانيكي", null, prefs.soundEnabled, isDark, titleColor, subColor, goldColor, viewModel::setSoundEnabled)
                                    ToggleSettingRow("عدّ بأزرار الصوت الجانبية", null, prefs.volumeKeysEnabled, isDark, titleColor, subColor, goldColor, viewModel::setVolumeKeysEnabled)
                                    ToggleSettingRow("الانتقال التلقائي في الأذكار", null, prefs.autoAdvanceWird, isDark, titleColor, subColor, goldColor, viewModel::setAutoAdvanceWird)

                                    Text("شدة الاهتزاز", style = MaterialTheme.typography.labelMedium, color = subColor)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            HapticStrength.OFF to "إيقاف",
                                            HapticStrength.LIGHT to "خفيف",
                                            HapticStrength.MEDIUM to "متوسط",
                                            HapticStrength.STRONG to "قوي"
                                        ).forEach { (lvl, label) ->
                                            SelectableOptionButton(
                                                label = label,
                                                icon = null,
                                                selected = prefs.hapticStrength == lvl,
                                                isDark = isDark,
                                                cardBorder = cardBorder,
                                                titleColor = titleColor,
                                                onClick = { viewModel.setHapticStrength(lvl) }
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = onOpenStats,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, goldBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = goldColor),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("الإحصائيات اليومية")
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. About App Card — Exact requested text only
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cardBrush)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionHeader(Icons.Rounded.Info, "حول التطبيق", goldColor, titleColor)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "هداية - أذكار ومواقيت الصلاة",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = titleColor
                                )
                                Text(
                                    text = "تطبيق مجاني للمسلمين، يعمل أوفلاين وأونلاين.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                    color = subColor
                                )
                                Text(
                                    text = "جميع الحقوق محفوظة؛ يُمنع منعاً باتاً نسخ التطبيق أو تعديله أو إعادة نشره دون إذن.",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                    color = subColor
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    goldColor: Color,
    titleColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = goldColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = titleColor
        )
    }
}

@Composable
private fun SelectableOptionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    selected: Boolean,
    isDark: Boolean,
    cardBorder: Color,
    titleColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            selected && isDark -> GoldHighlight
            selected -> InkForeground
            isDark -> DarkEmeraldBackground
            else -> IvoryBackground
        },
        border = BorderStroke(1.dp, if (selected) Color.Transparent else cardBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        selected && isDark -> DarkEmeraldBackground
                        selected -> IvoryBackground
                        else -> titleColor
                    },
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = when {
                    selected && isDark -> DarkEmeraldBackground
                    selected -> IvoryBackground
                    else -> titleColor
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    isDark: Boolean,
    titleColor: Color,
    subColor: Color,
    goldColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (isDark) DarkEmeraldBackground else IvorySurface,
                checkedTrackColor = if (isDark) GoldHighlight else InkForeground,
                uncheckedThumbColor = subColor,
                uncheckedTrackColor = if (isDark) DarkEmeraldBackground else IvoryBackground,
                uncheckedBorderColor = goldColor.copy(alpha = 0.45f)
            )
        )
    }
}
