package com.budgeddubs.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.db.AppSettingsEntity
import com.budgeddubs.app.data.model.CardStyle
import com.budgeddubs.app.data.model.DensityMode
import com.budgeddubs.app.data.model.ThemeMode
import com.budgeddubs.app.data.model.ThemePalette

@Composable
fun BudgedDubsTheme(
    settings: AppSettingsEntity = AppSettingsEntity(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val amoled = settings.themeMode == ThemeMode.AMOLED

    val colorScheme = when {
        settings.themePalette == ThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val base = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (amoled) {
                base.copy(
                    background = Color.Black,
                    surface = Color(0xFF0A0A0A),
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF101010),
                    surfaceContainer = Color(0xFF151515),
                    surfaceContainerHigh = Color(0xFF1D1D1D),
                )
            } else {
                base
            }
        }
        isDark -> TallerPalettes.darkScheme(settings.themePalette, amoled = amoled)
        else -> TallerPalettes.lightScheme(settings.themePalette)
    }

    val (cornerRadius, borderWidth) = when (settings.cardStyle) {
        CardStyle.EDITORIAL -> 20.dp to 1.dp
        CardStyle.CAPSULE -> 28.dp to 0.dp
        CardStyle.TECHNICAL -> 10.dp to 1.25.dp
        CardStyle.GLASS_TONAL -> 24.dp to 0.5.dp
        CardStyle.BOLD_OUTLINE -> 16.dp to 2.dp
    }

    val (cardPadding, sectionSpacing) = when (settings.densityMode) {
        DensityMode.SPACIOUS -> 20.dp to 16.dp
        DensityMode.BALANCED -> 16.dp to 12.dp
        DensityMode.COMPACT -> 12.dp to 8.dp
    }

    val typography = remember(settings.fontStyle) {
        buildTallerTypography(settings.fontStyle)
    }

    val visualStyle = TallerVisualStyle(
        palette = settings.themePalette,
        mode = settings.themeMode,
        cardStyle = settings.cardStyle,
        fontStyle = settings.fontStyle,
        chartStyle = settings.chartStyle,
        density = settings.densityMode,
        cardCornerRadius = cornerRadius,
        cardShape = RoundedCornerShape(cornerRadius),
        cardBorderWidth = borderWidth,
        cardPadding = cardPadding,
        sectionSpacing = sectionSpacing,
        showDecimals = settings.showDecimals,
        isDark = isDark,
        semantic = if (isDark) DarkSemanticColors else LightSemanticColors,
    )

    CompositionLocalProvider(LocalTallerStyle provides visualStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
