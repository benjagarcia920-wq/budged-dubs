package com.budgeddubs.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.model.CardStyle
import com.budgeddubs.app.data.model.ChartStyleOption
import com.budgeddubs.app.data.model.DensityMode
import com.budgeddubs.app.data.model.FontStyleOption
import com.budgeddubs.app.data.model.ThemeMode
import com.budgeddubs.app.data.model.ThemePalette

@Immutable
data class SemanticColors(
    val positive: Color,
    val positiveContainer: Color,
    val onPositiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val hairline: Color,
    val chartTrack: Color,
)

@Immutable
data class TallerVisualStyle(
    val palette: ThemePalette = ThemePalette.JADE_MINERAL,
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val cardStyle: CardStyle = CardStyle.EDITORIAL,
    val fontStyle: FontStyleOption = FontStyleOption.EDITORIAL,
    val chartStyle: ChartStyleOption = ChartStyleOption.CLASSIC_CURVE,
    val density: DensityMode = DensityMode.BALANCED,
    val cardCornerRadius: Dp = 20.dp,
    val cardShape: Shape = RoundedCornerShape(20.dp),
    val cardBorderWidth: Dp = 1.dp,
    val cardPadding: Dp = 16.dp,
    val sectionSpacing: Dp = 12.dp,
    val showDecimals: Boolean = true,
    val isDark: Boolean = false,
    val semantic: SemanticColors = LightSemanticColors,
)

val LightSemanticColors = SemanticColors(
    positive = Color(0xFF147A53),
    positiveContainer = Color(0xFFD8F3E7),
    onPositiveContainer = Color(0xFF0A4730),
    warning = Color(0xFFB86E08),
    warningContainer = Color(0xFFFEEDD0),
    onWarningContainer = Color(0xFF663B00),
    danger = Color(0xFFC43832),
    dangerContainer = Color(0xFFFDE0DD),
    onDangerContainer = Color(0xFF6B1512),
    info = Color(0xFF216194),
    infoContainer = Color(0xFFDCECF9),
    onInfoContainer = Color(0xFF0F3859),
    hairline = Color(0x1F201D18),
    chartTrack = Color(0x18201D18),
)

val DarkSemanticColors = SemanticColors(
    positive = Color(0xFF5CE0A8),
    positiveContainer = Color(0xFF123C2C),
    onPositiveContainer = Color(0xFFC2F7DF),
    warning = Color(0xFFF5BC57),
    warningContainer = Color(0xFF3E2D0F),
    onWarningContainer = Color(0xFFFFE5B8),
    danger = Color(0xFFFF867D),
    dangerContainer = Color(0xFF471A18),
    onDangerContainer = Color(0xFFFFD8D5),
    info = Color(0xFF81C2FA),
    infoContainer = Color(0xFF15324B),
    onInfoContainer = Color(0xFFD3EBFD),
    hairline = Color(0x28F2EEE6),
    chartTrack = Color(0x24F2EEE6),
)

val LocalTallerStyle = staticCompositionLocalOf { TallerVisualStyle() }
