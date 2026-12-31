package com.hidaya.app.ui.counter

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val EmeraldOuter = Color(0xFF0A1914)
private val EmeraldBodyTop = Color(0xFF1A4336)
private val EmeraldBodyBottom = Color(0xFF112921)
private val EmeraldStrap = Color(0xFF0C241C)
private val VisorBlack = Color(0xFF060B09)
private val GoldBright = Color(0xFFF4CF6D)
private val GoldMid = Color(0xFFD4AF37)
private val GoldDeep = Color(0xFF8C6B23)
private val LcdGhost = Color(0xFF1A2520)

private val SEGMENT_MAP = mapOf(
    '0' to booleanArrayOf(true, true, true, true, true, true, false),
    '1' to booleanArrayOf(false, true, true, false, false, false, false),
    '2' to booleanArrayOf(true, true, false, true, true, false, true),
    '3' to booleanArrayOf(true, true, true, true, false, false, true),
    '4' to booleanArrayOf(false, true, true, false, false, true, true),
    '5' to booleanArrayOf(true, false, true, true, false, true, true),
    '6' to booleanArrayOf(true, false, true, true, true, true, true),
    '7' to booleanArrayOf(true, true, true, false, false, false, false),
    '8' to booleanArrayOf(true, true, true, true, true, true, true),
    '9' to booleanArrayOf(true, true, true, true, false, true, true)
)

/**
 * Isolated Jetpack Compose Canvas rendering of the matte-emerald (#0A1914 / #112921)
 * and brushed-gold (#D4AF37) mechanical finger tally ring counter without surrounding
 * captions, chrome, or distracting overlays.
 */
@Composable
fun MechanicalCounterCanvas(
    count: Int,
    locked: Boolean,
    onIncrement: () -> Unit,
    onRequestReset: () -> Unit,
    onSideModePress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "mechanicalPress"
    )

    val formattedDigits = (count.coerceAtLeast(0) % 10000).toString().padStart(4, '0')
    val activeStartIndex = formattedDigits.indexOfFirst { it != '0' }.let {
        if (it == -1) formattedDigits.lastIndex else it
    }

    Box(
        modifier = modifier
            .width(280.dp)
            .height(348.dp)
            .semantics {
                contentDescription = "خاتم التسبيح الميكانيكي، العدد الحالي $count"
            }
            .pointerInput(locked) {
                detectTapGestures(
                    onPress = { offset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        // Upper side gold button -> Reset (triggers safe confirm dialog)
                        val inReset = offset.x > w * 0.78f && offset.y in (h * 0.25f)..(h * 0.39f)
                        // Lower side gold button -> Mode / Lock sheet
                        val inMode = offset.x > w * 0.78f && offset.y in (h * 0.40f)..(h * 0.53f)

                        if (inReset) {
                            onRequestReset()
                        } else if (inMode) {
                            onSideModePress()
                        } else if (!locked) {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                            onIncrement()
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.48f

            // 1. Curved silicone finger strap peeking underneath
            drawStrap(cx = cx, w = w, h = h)

            // 2. Side gold Reset button (upper) and Mode/Lock button (lower)
            drawSideButton(x = w * 0.835f, y = h * 0.315f, radius = w * 0.044f)
            drawSideButton(x = w * 0.822f, y = h * 0.450f, radius = w * 0.029f, highlighted = locked)

            // 3. Sculpted matte-emerald casing (#0A1914 / #112921)
            val bodyPath = Path().apply {
                moveTo(w * 0.14f, h * 0.08f)
                cubicTo(w * 0.14f, h * 0.02f, w * 0.82f, h * 0.02f, w * 0.82f, h * 0.08f)
                cubicTo(w * 0.86f, h * 0.20f, w * 0.84f, h * 0.36f, w * 0.78f, h * 0.48f)
                cubicTo(w * 0.75f, h * 0.62f, w * 0.70f, h * 0.74f, cx, h * 0.74f)
                cubicTo(w * 0.26f, h * 0.74f, w * 0.21f, h * 0.62f, w * 0.18f, h * 0.48f)
                cubicTo(w * 0.12f, h * 0.36f, w * 0.10f, h * 0.20f, w * 0.14f, h * 0.08f)
                close()
            }
            drawPath(
                path = bodyPath,
                brush = Brush.verticalGradient(
                    colors = listOf(EmeraldBodyTop, EmeraldBodyBottom, EmeraldOuter),
                    startY = h * 0.03f,
                    endY = h * 0.74f
                )
            )
            drawPath(
                path = bodyPath,
                color = GoldMid.copy(alpha = 0.2f),
                style = Stroke(width = 2.2f)
            )

            // Subtle side filigree accents
            drawFiligreeAccent(w * 0.165f, h * 0.42f, w * 0.185f, h * 0.56f)
            drawFiligreeAccent(w * 0.795f, h * 0.42f, w * 0.775f, h * 0.56f)

            // 4. Recessed glossy black visor
            drawRoundRect(
                color = VisorBlack,
                topLeft = Offset(w * 0.175f, h * 0.095f),
                size = Size(w * 0.61f, h * 0.205f),
                cornerRadius = CornerRadius(24f, 24f)
            )

            // 5. Brushed gold LCD bezel
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(GoldBright, GoldDeep, GoldBright),
                    start = Offset(w * 0.22f, h * 0.115f),
                    end = Offset(w * 0.74f, h * 0.28f)
                ),
                topLeft = Offset(w * 0.22f, h * 0.118f),
                size = Size(w * 0.52f, h * 0.158f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 6.5f)
            )

            // Recessed LCD glass
            drawRoundRect(
                color = Color(0xFF0A120F),
                topLeft = Offset(w * 0.232f, h * 0.130f),
                size = Size(w * 0.496f, h * 0.134f),
                cornerRadius = CornerRadius(10f, 10f)
            )

            // 6. Four 7-segment LED digits (strictly LTR)
            val digitAreaLeft = w * 0.258f
            val digitAreaWidth = w * 0.444f
            val slotW = digitAreaWidth / 4f
            val digitH = h * 0.095f
            val digitTop = h * 0.150f
            for (i in 0 until 4) {
                val ch = formattedDigits[i]
                val isLit = i >= activeStartIndex
                drawSevenSegmentDigit(
                    char = ch,
                    left = digitAreaLeft + i * slotW + slotW * 0.14f,
                    top = digitTop,
                    width = slotW * 0.72f,
                    height = digitH,
                    active = isLit
                )
            }

            // 7. Central raised concentric brushed-gold mechanical click button
            val btnCenter = Offset(cx, h * 0.515f)
            val btnRadius = w * 0.165f * pressScale
            drawCircle(
                color = EmeraldOuter.copy(alpha = 0.78f),
                radius = btnRadius + 10f,
                center = btnCenter
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldBright, GoldMid, GoldDeep),
                    center = Offset(btnCenter.x - btnRadius * 0.28f, btnCenter.y - btnRadius * 0.30f),
                    radius = btnRadius * 1.4f
                ),
                radius = btnRadius,
                center = btnCenter
            )
            drawCircle(
                color = GoldDeep.copy(alpha = 0.55f),
                radius = btnRadius * 0.80f,
                center = btnCenter,
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = GoldBright.copy(alpha = 0.55f),
                radius = btnRadius * 0.62f,
                center = btnCenter,
                style = Stroke(width = 1.4f)
            )
        }
    }
}

private fun DrawScope.drawStrap(cx: Float, w: Float, h: Float) {
    val strapWidth = w * 0.34f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(EmeraldBodyBottom, EmeraldStrap, EmeraldOuter),
            startY = h * 0.66f,
            endY = h * 0.96f
        ),
        topLeft = Offset(cx - strapWidth / 2f, h * 0.66f),
        size = Size(strapWidth, h * 0.30f),
        cornerRadius = CornerRadius(48f, 48f)
    )
    for (fy in listOf(0.79f, 0.855f, 0.91f)) {
        drawCircle(
            color = Color(0xFF040A08),
            radius = w * 0.022f,
            center = Offset(cx, h * fy)
        )
    }
}

private fun DrawScope.drawSideButton(x: Float, y: Float, radius: Float, highlighted: Boolean = false) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (highlighted) listOf(Color(0xFFFFE599), GoldBright, GoldMid)
            else listOf(GoldBright, GoldMid, GoldDeep),
            center = Offset(x - radius * 0.25f, y - radius * 0.25f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = Offset(x, y)
    )
    drawCircle(
        color = EmeraldOuter.copy(alpha = 0.45f),
        radius = radius,
        center = Offset(x, y),
        style = Stroke(width = 1.8f)
    )
}

private fun DrawScope.drawFiligreeAccent(x1: Float, y1: Float, x2: Float, y2: Float) {
    drawLine(
        color = GoldMid.copy(alpha = 0.58f),
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = 2.2f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawSevenSegmentDigit(
    char: Char,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    active: Boolean
) {
    val segs = SEGMENT_MAP[char] ?: return
    val t = width * 0.16f
    val halfH = height / 2f
    val pad = t * 0.45f

    fun segColor(on: Boolean): Color =
        if (on && active) GoldBright else LcdGhost

    drawRoundRect(segColor(segs[0]), Offset(left + pad, top), Size(width - pad * 2, t), CornerRadius(3f, 3f))
    drawRoundRect(segColor(segs[1]), Offset(left + width - t, top + pad), Size(t, halfH - pad * 1.4f), CornerRadius(3f, 3f))
    drawRoundRect(segColor(segs[2]), Offset(left + width - t, top + halfH + pad * 0.4f), Size(t, halfH - pad * 1.4f), CornerRadius(3f, 3f))
    drawRoundRect(segColor(segs[3]), Offset(left + pad, top + height - t), Size(width - pad * 2, t), CornerRadius(3f, 3f))
    drawRoundRect(segColor(segs[4]), Offset(left, top + halfH + pad * 0.4f), Size(t, halfH - pad * 1.4f), CornerRadius(3f, 3f))
    drawRoundRect(segColor(segs[5]), Offset(left, top + pad), Size(t, halfH - pad * 1.4f), CornerRadius(3f, 3f))
    drawRoundRect(segColor(segs[6]), Offset(left + pad, top + halfH - t / 2f), Size(width - pad * 2, t), CornerRadius(3f, 3f))
}
