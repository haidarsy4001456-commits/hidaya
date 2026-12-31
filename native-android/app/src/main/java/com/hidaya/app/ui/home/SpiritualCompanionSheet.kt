package com.hidaya.app.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.formatNumeral
import com.hidaya.app.domain.companion.CompanionMood
import com.hidaya.app.domain.companion.SpiritualCompanionEngine
import com.hidaya.app.domain.companion.SpiritualReflection
import com.hidaya.app.domain.companion.SpiritualReflectionsStore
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpiritualCompanionSheet(
    isDark: Boolean,
    numeralStyle: NumeralStyle,
    mood: CompanionMood,
    reflections: List<SpiritualReflection>,
    onMoodChange: (CompanionMood) -> Unit,
    onReflectionsChange: (List<SpiritualReflection>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeBucket = remember { SpiritualCompanionEngine.currentTimeBucket() }
    val suggestions = remember(mood, timeBucket) {
        SpiritualCompanionEngine.suggestionsForMood(mood, timeBucket)
    }

    var suggestionIdx by remember { mutableIntStateOf(0) }
    var draftText by remember { mutableStateOf("") }
    var attachSuggestion by remember { mutableStateOf(true) }
    var copiedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(mood) {
        suggestionIdx = 0
    }

    val currentSuggestion = suggestions[suggestionIdx % suggestions.size.coerceAtLeast(1)]

    val sheetBg = if (isDark) DarkEmeraldBackground else IvoryBackground
    val cardBorder = if (isDark) GoldHighlight.copy(alpha = 0.22f) else IvoryBorder
    val goldColor = if (isDark) GoldHighlight else GoldAccent
    val goldBorder = if (isDark) GoldHighlight.copy(alpha = 0.55f) else GoldBorderLight
    val titleColor = if (isDark) DarkEmeraldForeground else InkForeground
    val subColor = if (isDark) DarkEmeraldMuted else MutedSlate
    val cardBrush = if (isDark) {
        Brush.verticalGradient(listOf(DarkEmeraldSurface, DarkEmeraldGradientEnd))
    } else {
        Brush.verticalGradient(listOf(IvorySurface, IvorySurface))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = titleColor
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            CompactFontScale {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 680.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) DarkEmeraldSurface else Color(0xFFFCF9F0),
                                border = BorderStroke(1.dp, goldBorder.copy(alpha = 0.55f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = goldColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "الرفيق الروحاني",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${timeBucket.labelAr} · ${mood.promptAr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق",
                                tint = goldColor
                            )
                        }
                    }

                    HorizontalDivider(color = cardBorder)

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Mood selector chips
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "كيف تشعر اليوم؟ اختر حالتك لاقتراح هادئ:",
                                style = MaterialTheme.typography.labelMedium,
                                color = subColor
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompanionMood.entries.forEach { item ->
                                    val active = item == mood
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = when {
                                            active && isDark -> GoldHighlight
                                            active -> InkForeground
                                            isDark -> DarkEmeraldSurface
                                            else -> IvorySurface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) Color.Transparent else cardBorder
                                        ),
                                        modifier = Modifier.clickable {
                                            onMoodChange(item)
                                            SpiritualReflectionsStore.saveLastMood(context, item)
                                        }
                                    ) {
                                        Text(
                                            text = item.labelAr,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = when {
                                                active && isDark -> DarkEmeraldBackground
                                                active -> IvoryBackground
                                                else -> titleColor
                                            },
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Offline Suggestion Card
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.2.dp, goldBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isDark) {
                                            Brush.verticalGradient(listOf(Color(0xFF15362A), Color(0xFF0D251C)))
                                        } else {
                                            Brush.verticalGradient(listOf(Color(0xFFFCF9F0), IvorySurface))
                                        }
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isDark) DarkEmeraldBackground.copy(alpha = 0.65f) else IvorySurface,
                                        border = BorderStroke(1.dp, goldBorder.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "${currentSuggestion.kindAr} مقترح · ${mood.labelAr}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = goldColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { suggestionIdx++ }
                                            .padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "اقتراح آخر",
                                            tint = goldColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "اقتراح آخر",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = goldColor
                                        )
                                    }
                                }

                                Text(
                                    text = currentSuggestion.textAr,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        lineHeight = 31.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = titleColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )

                                val countSuffix = currentSuggestion.recommendedCount?.let {
                                    " · يُستحب ${formatNumeral(it, numeralStyle)} مرات"
                                } ?: ""
                                Text(
                                    text = currentSuggestion.noteAr + countSuffix,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = subColor,
                                    textAlign = TextAlign.Center
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDark) DarkEmeraldBackground.copy(alpha = 0.7f) else IvorySurface,
                                        border = BorderStroke(1.dp, cardBorder),
                                        modifier = Modifier.clickable {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("hidaya_dhikr", currentSuggestion.textAr))
                                            copiedId = currentSuggestion.id
                                            Toast.makeText(context, "تم نسخ الذكر إلى الحافظة", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (copiedId == currentSuggestion.id) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                tint = titleColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (copiedId == currentSuggestion.id) "تم النسخ" else "نسخ",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = titleColor
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDark) GoldHighlight.copy(alpha = 0.14f) else Color(0xFFF5EEDB),
                                        border = BorderStroke(1.dp, goldBorder.copy(alpha = 0.55f)),
                                        modifier = Modifier.clickable {
                                            if (draftText.isBlank()) {
                                                draftText = "مقصدي اليوم في ${mood.labelAr}: "
                                            }
                                            attachSuggestion = true
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.BookmarkAdd,
                                                contentDescription = null,
                                                tint = goldColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "أضفه لمقصدي",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = goldColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Reflections Composer
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(cardBrush)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "سجل التأملات والمقاصد الروحية",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = titleColor
                                    )
                                    Text(
                                        text = "${formatNumeral(reflections.size, numeralStyle)} محفوظ",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = goldColor
                                    )
                                }

                                OutlinedTextField(
                                    value = draftText,
                                    onValueChange = { if (it.length <= 500) draftText = it },
                                    placeholder = {
                                        Text(
                                            text = "دوّن خاطرة هادئة، أو نية لليوم، أو دعاءً تود تذكّره...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subColor.copy(alpha = 0.8f)
                                        )
                                    },
                                    minLines = 3,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = goldColor,
                                        unfocusedBorderColor = cardBorder,
                                        focusedContainerColor = if (isDark) DarkEmeraldBackground else IvoryBackground,
                                        unfocusedContainerColor = if (isDark) DarkEmeraldBackground else IvoryBackground,
                                        focusedTextColor = titleColor,
                                        unfocusedTextColor = titleColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { attachSuggestion = !attachSuggestion }
                                    ) {
                                        Checkbox(
                                            checked = attachSuggestion,
                                            onCheckedChange = { attachSuggestion = it },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = goldColor,
                                                checkmarkColor = if (isDark) DarkEmeraldBackground else Color.White,
                                                uncheckedColor = subColor
                                            )
                                        )
                                        Text(
                                            text = "إرفاق الذكر المقترح",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = subColor
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDark) GoldHighlight else InkForeground,
                                        modifier = Modifier.clickable {
                                            val cleaned = draftText.trim()
                                            if (cleaned.isEmpty()) {
                                                Toast.makeText(
                                                    context,
                                                    "اكتب تأملاً أو مقصداً روحياً قصيراً قبل الحفظ",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                return@clickable
                                            }
                                            val updated = SpiritualReflectionsStore.addReflection(
                                                context = context,
                                                mood = mood,
                                                text = cleaned,
                                                suggestionText = if (attachSuggestion) currentSuggestion.textAr else null
                                            )
                                            onReflectionsChange(updated)
                                            draftText = ""
                                            Toast.makeText(
                                                context,
                                                "تم حفظ التأمل محلياً على جهازك",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    ) {
                                        Text(
                                            text = "حفظ التأمل",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isDark) DarkEmeraldBackground else IvoryBackground,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Saved History List
                        if (reflections.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Text(
                                    text = "لا توجد تأملات محفوظة بعد. ابدأ بكتابة نية أو خاطرة قصيرة لتبقى معك بهدوء.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 18.dp)
                                )
                            }
                        } else {
                            reflections.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, cardBorder)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(cardBrush)
                                            .padding(13.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (isDark) DarkEmeraldBackground else Color(0xFFFCF9F0),
                                                    border = BorderStroke(1.dp, goldBorder.copy(alpha = 0.45f))
                                                ) {
                                                    Text(
                                                        text = entry.mood.labelAr,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = goldColor,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = formatNumeral(
                                                        SpiritualCompanionEngine.formatTimestampAr(entry.createdAt),
                                                        numeralStyle
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                    color = subColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val updated = SpiritualReflectionsStore.deleteReflection(context, entry.id)
                                                    onReflectionsChange(updated)
                                                    Toast.makeText(context, "تم حذف الإدخال من السجل", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف التأمل",
                                                    tint = subColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = entry.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                            color = titleColor
                                        )

                                        entry.suggestionText?.let { snippet ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.5.dp)
                                                        .height(22.dp)
                                                        .background(goldColor.copy(alpha = 0.55f))
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = snippet,
                                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                                    color = subColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    // Offline privacy footer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isDark) Color(0xFF081A14) else IvorySurfaceMuted)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = goldColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "يُحفظ محلياً على جهازك فقط — يعمل بالكامل دون إنترنت",
                            style = MaterialTheme.typography.labelSmall,
                            color = subColor
                        )
                    }
                }
            }
        }
    }
}
