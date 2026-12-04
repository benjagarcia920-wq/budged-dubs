package com.budgeddubs.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.model.CardStyle
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

enum class SemanticTone {
    POSITIVE,
    WARNING,
    DANGER,
    INFO,
    NEUTRAL,
}

@Composable
fun TallerCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalTallerStyle.current
    val resolvedContainer = when (style.cardStyle) {
        CardStyle.GLASS_TONAL -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
        else -> containerColor
    }
    val borderColor = when (style.cardStyle) {
        CardStyle.BOLD_OUTLINE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        CardStyle.GLASS_TONAL -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        else -> style.semantic.hairline
    }
    val border = if (style.cardBorderWidth > 0.dp) {
        BorderStroke(style.cardBorderWidth, borderColor)
    } else {
        null
    }
    val elevation = when (style.cardStyle) {
        CardStyle.CAPSULE -> 3.dp
        CardStyle.GLASS_TONAL -> 1.dp
        CardStyle.EDITORIAL, CardStyle.TECHNICAL, CardStyle.BOLD_OUTLINE -> 0.dp
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = style.cardShape,
            color = resolvedContainer,
            tonalElevation = elevation,
            border = border,
        ) {
            Column(modifier = Modifier.padding(style.cardPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = style.cardShape,
            color = resolvedContainer,
            tonalElevation = elevation,
            border = border,
        ) {
            Column(modifier = Modifier.padding(style.cardPadding), content = content)
        }
    }
}

/**
 * Semantic badge strictly following rule 6: semantic colors (green, amber, red)
 * are ALWAYS accompanied by an icon AND text, never color alone.
 */
@Composable
fun SemanticBadge(
    text: String,
    tone: SemanticTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val semantic = LocalTallerStyle.current.semantic
    val (bg, fg, defaultIcon) = when (tone) {
        SemanticTone.POSITIVE -> Triple(semantic.positiveContainer, semantic.onPositiveContainer, Icons.Rounded.CheckCircle)
        SemanticTone.WARNING -> Triple(semantic.warningContainer, semantic.onWarningContainer, Icons.Rounded.WarningAmber)
        SemanticTone.DANGER -> Triple(semantic.dangerContainer, semantic.onDangerContainer, Icons.Rounded.ErrorOutline)
        SemanticTone.INFO -> Triple(semantic.infoContainer, semantic.onInfoContainer, Icons.Rounded.Info)
        SemanticTone.NEUTRAL -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.Info,
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon ?: defaultIcon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CategoryAvatar(
    iconName: String,
    colorHex: Long,
    modifier: Modifier = Modifier,
    sizeDp: Int = 40,
) {
    val accent = Color(colorHex)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MoneyFormatters.iconForName(iconName),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size((sizeDp * 0.52f).dp),
        )
    }
}

/**
 * Compact circular "?" button that keeps screens uncluttered while making contextual tips
 * available on tap without occupying permanent vertical space.
 */
@Composable
fun HelpInfoButton(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val semantic = LocalTallerStyle.current.semantic

    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { open = true },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "?",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = semantic.info,
                )
            },
            title = { Text(title) },
            text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Entendido") }
            },
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    helpText: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!helpText.isNullOrBlank()) {
                    HelpInfoButton(title = title, message = helpText)
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun EmptyTallerState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateSelectorRow(
    label: String,
    epochDay: Long,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now().toEpochDay() }
    val formatted = when (epochDay) {
        today -> "Hoy · ${MoneyFormatters.formatMediumDate(epochDay)}"
        today - 1 -> "Ayer · ${MoneyFormatters.formatMediumDate(epochDay)}"
        today + 1 -> "Mañana · ${MoneyFormatters.formatMediumDate(epochDay)}"
        else -> MoneyFormatters.formatMediumDate(epochDay)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { showPicker = true },
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatted, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = "Elegir fecha",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    if (showPicker) {
        val initialMillis = LocalDate.ofEpochDay(epochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onDateSelected(picked.toEpochDay())
                        }
                        showPicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun LabeledDivider(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(LocalTallerStyle.current.semantic.hairline)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(LocalTallerStyle.current.semantic.hairline)
        )
    }
}
