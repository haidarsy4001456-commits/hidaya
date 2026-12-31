package com.hidaya.app.ui.counter

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.formatNumeral
import com.hidaya.app.ui.theme.CompactFontScale
import com.hidaya.app.ui.theme.GoldAccent
import kotlin.math.roundToInt

/**
 * Refined, ultra-smooth minimalist luxury Ring Counter for Jetpack Compose.
 * Uses drawWithCache + lightweight graphicsLayer pulses instead of AnimatedContent
 * or per-frame Brush allocations so rapid tapping stays locked at 60–120fps.
 */
@Composable
fun RingCounter(
    displayInCycle: Int,
    target: Int,
    completedCycles: Int,
    numeralStyle: NumeralStyle,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTarget = target.coerceAtLeast(1)
    val rawRatio = (displayInCycle.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )
    val percent = (rawRatio * 100f).roundToInt()

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ring_scale"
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

    val dividerBrush = remember {
        Brush.horizontalGradient(
            listOf(Color.Transparent, GoldAccent.copy(alpha = 0.65f), Color.Transparent)
        )
    }
    val trackColor = remember { Color(0xFF163C30).copy(alpha = 0.8f) }
    val haloColor = remember { Color(0xFFE5C464).copy(alpha = 0.2f) }
    val outerRimColor = remember { GoldAccent.copy(alpha = 0.24f) }
    val dialBorderColor = remember { GoldAccent.copy(alpha = 0.42f) }
    val innerRimColor = remember { Color(0xFFF8E5A5).copy(alpha = 0.14f) }

    val formattedCount = remember(displayInCycle, numeralStyle) {
        formatNumeral(displayInCycle, numeralStyle)
    }
    val formattedRatio = remember(displayInCycle, safeTarget, numeralStyle) {
        "${formatNumeral(displayInCycle, numeralStyle)} / ${formatNumeral(safeTarget, numeralStyle)}"
    }
    val formattedMeta = remember(percent, completedCycles, numeralStyle) {
        val base = "${formatNumeral(percent, numeralStyle)}%"
        if (completedCycles > 0) {
            "$base · الدورة ${formatNumeral(completedCycles + 1, numeralStyle)}"
        } else {
            base
        }
    }

    Box(
        modifier = modifier
            .size(252.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onIncrement
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val fullRadius = size.minDimension / 2f
                        val scale = size.minDimension / 240f
                        val arcRadius = 104f * scale
                        val arcStrokeWidth = 10f * scale
                        val haloStrokeWidth = 16f * scale
                        val outerRimWidth = 1f * scale
                        val dialRadius = fullRadius - 6f * scale
                        val innerRimRadius = dialRadius - 1f * scale
                        val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                        val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)

                        val dialBrush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to Color(0xFF174637),
                                0.58f to Color(0xFF0B261E),
                                1f to Color(0xFF061611)
                            ),
                            center = Offset(center.x, size.height * 0.22f),
                            radius = fullRadius * 1.1f
                        )
                        val goldArcBrush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to Color(0xFFF6E2A2),
                                0.52f to Color(0xFFD4AF37),
                                1f to Color(0xFFA98220)
                            ),
                            start = Offset(center.x, center.y - arcRadius),
                            end = Offset(center.x, center.y + arcRadius)
                        )
                        val outerRimStroke = Stroke(width = outerRimWidth)
                        val dialBorderStroke = Stroke(width = 1.dp.toPx())
                        val trackStroke = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round)
                        val haloStroke = Stroke(width = haloStrokeWidth, cap = StrokeCap.Round)

                        onDrawBehind {
                            // Sculpted dark emerald dial
                            drawCircle(
                                brush = dialBrush,
                                radius = dialRadius,
                                center = center
                            )
                            drawCircle(
                                color = dialBorderColor,
                                radius = dialRadius,
                                center = center,
                                style = dialBorderStroke
                            )
                            drawCircle(
                                color = innerRimColor,
                                radius = innerRimRadius,
                                center = center,
                                style = outerRimStroke
                            )

                            // Fine outer metallic rim
                            drawCircle(
                                color = outerRimColor,
                                radius = 116f * scale,
                                center = center,
                                style = outerRimStroke
                            )

                            // Calm recessed track
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = trackStroke
                            )

                            // Soft halo & crisp matte-gold progress arc
                            val sweep = 360f * animatedRatio
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = haloColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = haloStroke
                                )
                                drawArc(
                                    brush = goldArcBrush,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = trackStroke
                                )
                            }
                        }
                    }
            )
        }

        // Calm, centered typography
        CompactFontScale {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedCount,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF7F2E4),
                        maxLines = 1,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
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

                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(1.dp)
                        .background(dividerBrush)
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedRatio,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 0.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE5CF8B),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Text(
                    text = formattedMeta,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        letterSpacing = 0.sp,
                        color = Color(0xFF9FB4AC),
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}
