package com.hidaya.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.hidaya.app.R

val TajawalFamily: FontFamily = FontFamily(
    Font(resId = R.font.tajawal_regular, weight = FontWeight.Normal),
    Font(resId = R.font.tajawal_medium, weight = FontWeight.Medium),
    Font(resId = R.font.tajawal_bold, weight = FontWeight.SemiBold),
    Font(resId = R.font.tajawal_bold, weight = FontWeight.Bold)
)

private val ArabicLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

/**
 * Complete, calibrated 15-slot Material 3 Arabic Typography scale for «هداية» (com.hidaya.app).
 * - Defines ALL Material 3 roles so no screen or dialog falls back to oversized Latin M3 defaults
 *   (e.g. displayMedium 45sp, displaySmall 36sp, headlineLarge 32sp, titleLarge 22sp, labelSmall 11sp).
 * - Sets letterSpacing = 0.sp across every role to preserve natural Arabic cursive shaping.
 * - Uses balanced lineHeight with Center alignment so diacritics (تشكيل) stay unclipped and centered.
 */
val HidayaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
        lineHeightStyle = ArabicLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
        lineHeightStyle = ArabicLineHeightStyle
    ),
    displaySmall = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
        lineHeightStyle = ArabicLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    headlineSmall = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    titleSmall = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    bodySmall = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.5.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    labelLarge = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = TajawalFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 9.sp,
        lineHeight = 12.5.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = ArabicLineHeightStyle
    )
)
