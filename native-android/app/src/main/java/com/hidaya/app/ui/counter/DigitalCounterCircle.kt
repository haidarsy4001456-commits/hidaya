package com.hidaya.app.ui.counter

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.formatNumeral
import com.hidaya.app.ui.theme.CompactFontScale
import com.hidaya.app.ui.theme.DarkEmeraldForeground
import com.hidaya.app.ui.theme.GoldAccent
import com.hidaya.app.ui.theme.GoldDeep
import com.hidaya.app.ui.theme.GoldHighlight
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modern, luxurious 3D circular emerald & matte-gold digital counter
 * built with Jetpack Compose Material Design 3.
 * Uses drawWithCache + lightweight graphicsLayer pulses for locked 60–120fps rapid tapping.
 */
@Composable
fun DigitalCounterCircle(
    dhikrTitle: String,
    displayInCycle: Int,
    target: Int,
    numeralStyle: NumeralStyle,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTarget = target.coerceAtLeast(1)
    val rawProgress = (displayInCycle.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "counter_progress"
    )

    val dialInteraction = remember { MutableInteractionSource() }
    val dialPressed by dialInteraction.collectIsPressedAsState()
    val dialScale by animateFloatAsState(
        targetValue = if (dialPressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dial_scale"
    )

    val buttonInteraction = remember { MutableInteractionSource() }
    val buttonPressed by buttonInteraction.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (buttonPressed) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn_scale"
    )

    val countPulse = remember { Animatable(1f) }
    var hasRenderedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(displayInCycle) {
        if (!hasRenderedOnce) {
            hasRenderedOnce = true
            return@LaunchedEffect
        }
        countPulse.snapTo(1.07f)
        countPulse.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val shortTitle = remember(dhikrTitle) {
        if (dhikrTitle.length > 34) dhikrTitle.take(32) + "…" else dhikrTitle
    }
    val formattedCount = remember(displayInCycle, numeralStyle) {
        formatNumeral(displayInCycle, numeralStyle)
    }
    val formattedRatio = remember(displayInCycle, safeTarget, numeralStyle) {
        "${formatNumeral(displayInCycle, numeralStyle)} / ${formatNumeral(safeTarget, numeralStyle)}"
    }

    val leftDividerBrush = remember {
        Brush.horizontalGradient(listOf(Color.Transparent, GoldAccent.copy(alpha = 0.65f)))
    }
    val rightDividerBrush = remember {
        Brush.horizontalGradient(listOf(GoldAccent.copy(alpha = 0.65f), Color.Transparent))
    }
    val leftOrnamentBrush = remember {
        Brush.horizontalGradient(listOf(Color.Transparent, GoldAccent.copy(alpha = 0.7f)))
    }
    val rightOrnamentBrush = remember {
        Brush.horizontalGradient(listOf(GoldAccent.copy(alpha = 0.7f), Color.Transparent))
    }
    val goldBorderBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFFFCE9A8), GoldAccent, GoldDeep))
    }
    val pillBodyBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFF114232), Color(0xFF0B2D22), Color(0xFF061A14)))
    }
    val trackColor = remember { Color(0xFF1A4436).copy(alpha = 0.72f) }
    val bloomColor = remember { Color(0xFF35E694).copy(alpha = 0.24f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Dhikr Capsule above the Circular Counter
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFF0A241C),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .shadow(6.dp, RoundedCornerShape(50), ambientColor = Color.Black, spotColor = Color.Black)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(leftDividerBrush)
                )
                Text(
                    text = shortTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DarkEmeraldForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(rightDividerBrush)
                )
            }
        }

        // Large 3D Circular Emerald Dial with Luminous Progress Arc
        Box(
            modifier = Modifier
                .size(252.dp)
                .graphicsLayer {
                    scaleX = dialScale
                    scaleY = dialScale
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = dialInteraction,
                    indication = null,
                    onClick = onIncrement
                ),
            contentAlignment = Alignment.Center
        ) {
            // Cached 3D Recessed Dial & Glowing Progress Ring (strictly LTR clockwise arc)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val w = size.width
                            val h = size.height
                            val center = Offset(w / 2f, h / 2f)
                            val halfMin = size.minDimension / 2f
                            val outerRadius = halfMin - 4.dp.toPx()
                            val arcInset = 12.dp.toPx()
                            val arcSize = Size(w - arcInset * 2f, h - arcInset * 2f)
                            val topLeft = Offset(arcInset, arcInset)
                            val strokeWidth = 9.dp.toPx()

                            val outerGlowBrush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF35E694).copy(alpha = 0.14f),
                                    GoldAccent.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = halfMin
                            )
                            val dialFaceBrush = Brush.radialGradient(
                                colors = listOf(Color(0xFF194A39), Color(0xFF0B281E), Color(0xFF051510)),
                                center = Offset(center.x, center.y - outerRadius * 0.25f),
                                radius = outerRadius * 1.15f
                            )
                            val bezelBrush = Brush.verticalGradient(
                                listOf(GoldHighlight, GoldAccent.copy(alpha = 0.45f), GoldDeep)
                            )
                            val arcBrush = Brush.sweepGradient(
                                colors = listOf(Color(0xFF9AFBD0), Color(0xFF35E694), GoldHighlight, Color(0xFF9AFBD0)),
                                center = center
                            )
                            val bezelStroke = Stroke(width = 1.5.dp.toPx())
                            val trackStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            val bloomStroke = Stroke(width = strokeWidth + 7.dp.toPx(), cap = StrokeCap.Round)
                            val faceRadius = outerRadius - 6.dp.toPx()
                            val bezelRadius = outerRadius - 1.dp.toPx()

                            onDrawBehind {
                                drawCircle(
                                    brush = outerGlowBrush,
                                    radius = halfMin,
                                    center = center
                                )
                                drawCircle(
                                    brush = dialFaceBrush,
                                    radius = faceRadius,
                                    center = center
                                )
                                drawCircle(
                                    brush = bezelBrush,
                                    radius = bezelRadius,
                                    center = center,
                                    style = bezelStroke
                                )
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = trackStroke
                                )

                                val sweep = 360f * animatedProgress
                                if (sweep > 0.5f) {
                                    drawArc(
                                        color = bloomColor,
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = bloomStroke
                                    )
                                    drawArc(
                                        brush = arcBrush,
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = trackStroke
                                    )
                                }
                            }
                        }
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Delicate Gold Rosary / Tasbih Beads Emblem
                TasbihBeadsEmblemCanvas(modifier = Modifier.size(width = 62.dp, height = 34.dp))

                // Smooth lightweight pulsed Central Numeral
                CompactFontScale {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = formattedCount,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8F3E6),
                            maxLines = 1,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 32.sp,
                                lineHeight = 38.sp,
                                letterSpacing = 0.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.graphicsLayer {
                                val s = countPulse.value
                                scaleX = s
                                scaleY = s
                            }
                        )
                    }
                }

                // Gold Diamond Ornament
                Row(
                    modifier = Modifier.width(116.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(leftOrnamentBrush)
                    )
                    Spacer(
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .size(9.dp)
                            .drawWithCache {
                                val diamondPath = Path().apply {
                                    moveTo(size.width / 2f, 0f)
                                    lineTo(size.width, size.height / 2f)
                                    lineTo(size.width / 2f, size.height)
                                    lineTo(0f, size.height / 2f)
                                    close()
                                }
                                val fillColor = Color(0xFF164234)
                                val outlineStroke = Stroke(width = 1.2.dp.toPx())
                                onDrawBehind {
                                    drawPath(diamondPath, color = fillColor)
                                    drawPath(diamondPath, color = GoldHighlight, style = outlineStroke)
                                }
                            }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(rightOrnamentBrush)
                    )
                }

                // Strictly LTR cycle target label
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedRatio,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color(0xFFDFCE9B),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        // Tactile 3D Gold-Rimmed «تسبيح» Pill Tap Button
        Box(
            modifier = Modifier
                .width(248.dp)
                .heightIn(min = 58.dp)
                .graphicsLayer {
                    scaleX = buttonScale
                    scaleY = buttonScale
                }
                .shadow(8.dp, RoundedCornerShape(50), ambientColor = Color.Black, spotColor = GoldAccent)
                .clip(RoundedCornerShape(50))
                .background(goldBorderBrush)
                .padding(2.dp)
                .clip(RoundedCornerShape(50))
                .background(pillBodyBrush)
                .border(0.6.dp, Color(0x44FFF4CC), RoundedCornerShape(50))
                .clickable(
                    interactionSource = buttonInteraction,
                    indication = null,
                    onClick = onIncrement
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "تسبيح",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFFAF5E8),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(GoldAccent.copy(alpha = 0.55f))
                )
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = "تسبيح",
                    tint = Color(0xFFF5E6B8),
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

@Composable
private fun TasbihBeadsEmblemCanvas(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.34f
            val ry = size.height * 0.34f
            val tilt = Math.toRadians(-14.0)
            val cosTilt = cos(tilt)
            val sinTilt = sin(tilt)
            val count = 12
            val centers = Array(count) { i ->
                val t = (i.toDouble() / count) * Math.PI * 2.0
                val x0 = cos(t) * rx
                val y0 = sin(t) * ry
                Offset(
                    cx + (x0 * cosTilt - y0 * sinTilt).toFloat(),
                    cy + (x0 * sinTilt + y0 * cosTilt).toFloat()
                )
            }
            val leadRadius = 3.2.dp.toPx()
            val beadRadius = 2.2.dp.toPx()
            val leadColor = Color(0xFFFCE9A8)
            val beadColor = Color(0xFF0E2E24)
            val stroke = Stroke(width = 1.2.dp.toPx())

            onDrawBehind {
                for (i in 0 until count) {
                    val r = if (i == 0) leadRadius else beadRadius
                    val c = centers[i]
                    drawCircle(
                        color = if (i == 0) leadColor else beadColor,
                        radius = r,
                        center = c
                    )
                    drawCircle(
                        color = GoldHighlight,
                        radius = r,
                        center = c,
                        style = stroke
                    )
                }
            }
        }
    )
}
