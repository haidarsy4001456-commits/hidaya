package com.hidaya.app.ui.counter

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hidaya.app.data.prefs.BeadMaterial
import com.hidaya.app.data.prefs.CounterDisplayMode
import com.hidaya.app.data.prefs.HapticStrength
import com.hidaya.app.data.prefs.formatNumeral
import com.hidaya.app.ui.theme.CompactFontScale

/**
 * Full HIDAYA CounterScreen with refined professional typography and the new
 * emerald/gold MechanicalCounterCanvas («خاتم التسبيح») mounted directly inside
 * the main counter slot.
 */
@Composable
fun CounterScreen(
    viewModel: CounterViewModel,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val dhikr by viewModel.activeDhikr.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showModeDialog by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_SYSTEM, 22) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { toneGenerator?.release() }
    }

    val target = (dhikr?.targetCount ?: 33).coerceAtLeast(1)
    val completedCycles = prefs.sessionCount / target
    val inCycle = if (prefs.sessionCount > 0 && prefs.sessionCount % target == 0) target else prefs.sessionCount % target

    val onTap = {
        if (!locked) {
            if (prefs.hapticEnabled && prefs.hapticStrength != HapticStrength.OFF) {
                val (durationMs, amplitude) = when (prefs.hapticStrength) {
                    HapticStrength.LIGHT -> 14L to 70
                    HapticStrength.MEDIUM -> 22L to 145
                    HapticStrength.STRONG -> 34L to 235
                    HapticStrength.OFF -> 0L to 0
                }
                if (durationMs > 0L) {
                    runCatching {
                        vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                    }
                }
            }
            if (prefs.soundEnabled) {
                runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 18) }
            }
            viewModel.increment()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active Dhikr Card (Refined natural sizes)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = dhikr?.text ?: "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dhikr?.source ?: "صحيح مسلم",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${formatNumeral(inCycle, prefs.numeralStyle)} / ${formatNumeral(target, prefs.numeralStyle)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 5 Counter Display Modes (Misbaha first as default)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CounterDisplayMode.entries) { mode ->
                val label = when (mode) {
                    CounterDisplayMode.BEADS -> "المسبحة"
                    CounterDisplayMode.MECHANICAL -> "خاتم التسبيح"
                    CounterDisplayMode.RING -> "الحلقة"
                    CounterDisplayMode.DIGITAL -> "الرقمي"
                    CounterDisplayMode.ZEN -> "التركيز"
                }
                FilterChip(
                    selected = prefs.counterDisplayMode == mode,
                    onClick = { viewModel.setDisplayMode(mode) },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                )
            }
        }

        // Main Counter Stage — New Mechanical Ring sits directly in the old counter slot
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (prefs.counterDisplayMode != CounterDisplayMode.MECHANICAL &&
                        prefs.counterDisplayMode != CounterDisplayMode.DIGITAL &&
                        prefs.counterDisplayMode != CounterDisplayMode.RING
                    ) {
                        Modifier.clickable(onClick = onTap)
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            when (prefs.counterDisplayMode) {
                CounterDisplayMode.MECHANICAL -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MechanicalCounterCanvas(
                            count = prefs.sessionCount,
                            locked = locked,
                            onIncrement = onTap,
                            onRequestReset = { showResetConfirm = true },
                            onSideModePress = { showModeDialog = true }
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${formatNumeral(prefs.sessionCount, prefs.numeralStyle)} / ${formatNumeral(target, prefs.numeralStyle)}  ·  ${formatNumeral(completedCycles, prefs.numeralStyle)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                CounterDisplayMode.RING -> {
                    RingCounter(
                        displayInCycle = inCycle,
                        target = target,
                        completedCycles = completedCycles,
                        numeralStyle = prefs.numeralStyle,
                        onIncrement = onTap
                    )
                }

                CounterDisplayMode.BEADS -> {
                    val beadColor = beadColor(prefs.beadMaterial)
                    CompactFontScale {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formatNumeral(inCycle, prefs.numeralStyle),
                                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(7) { idx ->
                                    val isCenter = idx == 3
                                    val beadSize = if (isCenter) 44.dp else if (idx == 2 || idx == 4) 32.dp else 24.dp
                                    Surface(
                                        modifier = Modifier.size(beadSize),
                                        shape = CircleShape,
                                        color = beadColor.copy(alpha = if (idx <= 3) 1f else 0.55f),
                                        border = if (isCenter) {
                                            androidx.compose.foundation.BorderStroke(
                                                1.8.dp,
                                                Color(0xFFE9D28A)
                                            )
                                        } else {
                                            androidx.compose.foundation.BorderStroke(
                                                0.6.dp,
                                                Color(0x44FFF8DF)
                                            )
                                        },
                                        shadowElevation = if (isCenter) 8.dp else 3.dp
                                    ) {}
                                }
                            }
                            Text(
                                text = "المس المسبحة للتسبيح",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                CounterDisplayMode.DIGITAL -> {
                    DigitalCounterCircle(
                        dhikrTitle = dhikr?.text ?: "سبحان الله",
                        displayInCycle = inCycle,
                        target = target,
                        numeralStyle = prefs.numeralStyle,
                        onIncrement = onTap
                    )
                }

                CounterDisplayMode.ZEN -> {
                    CompactFontScale {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formatNumeral(prefs.sessionCount.toString().padStart(3, '0'), prefs.numeralStyle),
                                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                    maxLines = 1
                                )
                                Text(
                                    text = "${formatNumeral(inCycle, prefs.numeralStyle)} / ${formatNumeral(target, prefs.numeralStyle)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bead Material Picker for Beads Mode
        if (prefs.counterDisplayMode == CounterDisplayMode.BEADS) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BeadMaterial.entries) { mat ->
                    FilterChip(
                        selected = prefs.beadMaterial == mat,
                        onClick = { viewModel.setBeadMaterial(mat) },
                        label = {
                            Text(
                                when (mat) {
                                    BeadMaterial.PEARL -> "عاجي"
                                    BeadMaterial.AMBER -> "كهرمان"
                                    BeadMaterial.EMERALD -> "زمردي"
                                    BeadMaterial.AQEEQ -> "عقيق"
                                    BeadMaterial.OBSIDIAN -> "سبج"
                                    BeadMaterial.WOOD -> "عود"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.decrement() },
                modifier = Modifier.weight(1f)
            ) {
                Text("تراجع -1", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier.weight(1f)
            ) {
                Text("تصفير الجلسة", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("تصفير عداد الجلسة؟", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "سيتم تصفير عداد الشاشة الحالية مع بقاء جميع الإحصائيات محفوظة.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetSession()
                    showResetConfirm = false
                }) { Text("نعم، صفّر") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false },
            title = { Text("القفل والوضع", style = MaterialTheme.typography.titleMedium) },
            text = {
                TextButton(onClick = {
                    locked = !locked
                    showModeDialog = false
                }) {
                    Text(if (locked) "فتح قفل اللمس" else "قفل اللمس العرضي")
                }
            },
            confirmButton = {
                TextButton(onClick = { showModeDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

private fun beadColor(material: BeadMaterial): Color = when (material) {
    BeadMaterial.PEARL -> Color(0xFFE6DEC8)
    BeadMaterial.AMBER -> Color(0xFFC98A2E)
    BeadMaterial.EMERALD -> Color(0xFF1B6B56)
    BeadMaterial.AQEEQ -> Color(0xFF7E241E)
    BeadMaterial.OBSIDIAN -> Color(0xFF2C3438)
    BeadMaterial.WOOD -> Color(0xFF7B4F32)
}
