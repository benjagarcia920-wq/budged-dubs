package com.budgeddubs.app.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.budgeddubs.app.data.model.FontStyleOption

fun buildTallerTypography(option: FontStyleOption): Typography {
    val condensed = runCatching { FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL)) }
        .getOrDefault(FontFamily.SansSerif)
    val casual = runCatching { FontFamily(Typeface.create("casual", Typeface.NORMAL)) }
        .getOrDefault(FontFamily.SansSerif)

    val (displayFamily, bodyFamily, trackingDelta) = when (option) {
        FontStyleOption.EDITORIAL -> Triple(FontFamily.Serif, FontFamily.SansSerif, 0f)
        FontStyleOption.MODERN_SANS -> Triple(FontFamily.SansSerif, FontFamily.SansSerif, -0.2f)
        FontStyleOption.CLASSIC_SERIF -> Triple(FontFamily.Serif, FontFamily.Serif, 0.1f)
        FontStyleOption.SWISS_CONDENSED -> Triple(condensed, condensed, -0.15f)
        FontStyleOption.TECH_MONO -> Triple(FontFamily.Monospace, FontFamily.SansSerif, -0.3f)
        FontStyleOption.CASUAL_FRIENDLY -> Triple(casual, FontFamily.SansSerif, 0.25f)
    }

    val numericFamily = if (option == FontStyleOption.TECH_MONO) FontFamily.Monospace else displayFamily

    return Typography(
        displayLarge = TextStyle(
            fontFamily = numericFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 37.sp,
            lineHeight = 43.sp,
            letterSpacing = (-0.5 + trackingDelta).sp,
            fontFeatureSettings = "tnum",
        ),
        displayMedium = TextStyle(
            fontFamily = numericFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 29.sp,
            lineHeight = 35.sp,
            letterSpacing = (-0.3 + trackingDelta).sp,
            fontFeatureSettings = "tnum",
        ),
        displaySmall = TextStyle(
            fontFamily = numericFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 23.sp,
            lineHeight = 29.sp,
            fontFeatureSettings = "tnum",
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = trackingDelta.sp,
            fontFeatureSettings = "tnum",
        ),
        headlineSmall = TextStyle(
            fontFamily = numericFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 25.sp,
            fontFeatureSettings = "tnum",
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontFeatureSettings = "tnum",
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            fontFeatureSettings = "tnum",
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontFeatureSettings = "tnum",
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontFeatureSettings = "tnum",
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            fontFeatureSettings = "tnum",
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontFeatureSettings = "tnum",
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontFeatureSettings = "tnum",
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.3.sp,
            fontFeatureSettings = "tnum",
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.4.sp,
            fontFeatureSettings = "tnum",
        ),
    )
}
