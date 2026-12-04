package com.budgeddubs.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.model.ChartStyleOption
import com.budgeddubs.app.domain.BudgetProgressItem
import com.budgeddubs.app.domain.CategorySpendItem
import com.budgeddubs.app.domain.MonthlyFlowBar
import com.budgeddubs.app.domain.ProjectionDayPoint
import com.budgeddubs.app.domain.SafeToSpendResult
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun SafeToSpendCircularGauge(
    result: SafeToSpendResult,
    baseCurrency: String,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val chartStyle = style.chartStyle
    var played by remember { mutableStateOf(false) }
    LaunchedEffect(result.safeToSpendBaseCents, result.availableBaseCents) { played = true }

    val targetRatio = when {
        result.isNegative -> 1f
        result.availableBaseCents <= 0L -> 0f
        else -> (result.safeToSpendBaseCents.toFloat() / result.availableBaseCents.toFloat()).coerceIn(0.05f, 1f)
    }
    val animatedSweep by animateFloatAsState(
        targetValue = if (played) targetRatio * 260f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "safeGaugeSweep",
    )

    val gaugeColor = when {
        result.isNegative -> style.semantic.danger
        targetRatio < 0.25f -> style.semantic.warning
        else -> style.semantic.positive
    }
    val trackColor = style.semantic.chartTrack

    if (chartStyle == ChartStyleOption.ANALYTICAL_BARS) {
        // Analytical linear meter presentation
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = if (result.isNegative) "FALTANTE HOY" else "SEGURO PARA GASTAR HOY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = MoneyFormatters.formatMoney(
                            cents = if (result.isNegative) -result.deficitBaseCents else result.safeToSpendBaseCents,
                            currencyCode = baseCurrency,
                            showDecimals = style.showDecimals,
                        ),
                        style = MaterialTheme.typography.displaySmall,
                        color = gaugeColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = if (result.isNegative) {
                        "${result.pendingObligationsCount} pendientes"
                    } else {
                        "${MoneyFormatters.formatMoney(result.perDayBaseCents, baseCurrency, style.showDecimals)} / día"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((animatedSweep / 260f).coerceIn(0f, 1f))
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(gaugeColor)
                )
            }
        }
        return
    }

    Box(
        modifier = modifier.size(196.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(196.dp)) {
            val strokeWidth = when (chartStyle) {
                ChartStyleOption.MINIMAL_FINE -> 9.dp.toPx()
                ChartStyleOption.BOLD_BLOCKS -> 22.dp.toPx()
                else -> 16.dp.toPx()
            }
            val cap = if (chartStyle == ChartStyleOption.BOLD_BLOCKS) StrokeCap.Butt else StrokeCap.Round
            val inset = strokeWidth / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = cap),
            )
            drawArc(
                color = gaugeColor,
                startAngle = 140f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = cap),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (result.isNegative) "FALTANTE" else "SEGURO HOY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = MoneyFormatters.formatMoney(
                    cents = if (result.isNegative) -result.deficitBaseCents else result.safeToSpendBaseCents,
                    currencyCode = baseCurrency,
                    showDecimals = style.showDecimals,
                ),
                style = MaterialTheme.typography.displaySmall,
                color = gaugeColor,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (result.isNegative) {
                    "${result.pendingObligationsCount} pagos pendientes"
                } else {
                    "${MoneyFormatters.formatMoney(result.perDayBaseCents, baseCurrency, style.showDecimals)} / día"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ProjectedBalanceLineChart(
    points: List<ProjectionDayPoint>,
    baseCurrency: String,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val chartStyle = style.chartStyle
    val primaryColor = MaterialTheme.colorScheme.primary
    val positiveColor = style.semantic.positive
    val warningColor = style.semantic.warning
    val dangerColor = style.semantic.danger
    val hairlineColor = style.semantic.hairline

    var played by remember { mutableStateOf(false) }
    LaunchedEffect(points.size) { played = true }
    val progress by animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "lineProgress",
    )

    if (points.size < 2) {
        Text(
            text = "Sin suficientes puntos para graficar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    val minVal = min(0L, points.minOf { it.balanceBaseCents })
    val maxVal = max(10_000L, points.maxOf { it.balanceBaseCents })
    val span = (maxVal - minVal).coerceAtLeast(1L).toFloat()

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val padH = 10.dp.toPx()
            val padV = 14.dp.toPx()
            val chartW = size.width - padH * 2
            val chartH = size.height - padV * 2

            fun xFor(index: Int): Float = padH + (index.toFloat() / (points.size - 1).toFloat()) * chartW
            fun yFor(cents: Long): Float = padV + chartH - ((cents - minVal).toFloat() / span) * chartH

            val zeroY = yFor(0L).coerceIn(padV, padV + chartH)

            if (minVal < 0L) {
                drawRect(
                    color = dangerColor.copy(alpha = 0.14f),
                    topLeft = Offset(padH, zeroY),
                    size = Size(chartW, (padV + chartH - zeroY).coerceAtLeast(0f)),
                )
            }

            drawLine(
                color = if (minVal < 0L) dangerColor.copy(alpha = 0.7f) else hairlineColor,
                start = Offset(padH, zeroY),
                end = Offset(padH + chartW, zeroY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )

            val visibleCount = max(2, (points.size * progress).roundToInt().coerceIn(2, points.size))
            val linePath = Path()
            val fillPath = Path()

            for (i in 0 until visibleCount) {
                val x = xFor(i)
                val y = yFor(points[i].balanceBaseCents)
                if (i == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, zeroY)
                    fillPath.lineTo(x, y)
                } else {
                    if (chartStyle == ChartStyleOption.ANALYTICAL_BARS) {
                        val prevY = yFor(points[i - 1].balanceBaseCents)
                        linePath.lineTo(x, prevY)
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, prevY)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
            }
            fillPath.lineTo(xFor(visibleCount - 1), zeroY)
            fillPath.close()

            if (chartStyle != ChartStyleOption.MINIMAL_FINE) {
                val alphaTop = if (chartStyle == ChartStyleOption.BOLD_BLOCKS) 0.38f else 0.22f
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = alphaTop), Color.Transparent),
                        startY = padV,
                        endY = padV + chartH,
                    ),
                )
            }

            val lineStroke = when (chartStyle) {
                ChartStyleOption.MINIMAL_FINE -> 1.8.dp.toPx()
                ChartStyleOption.BOLD_BLOCKS -> 3.6.dp.toPx()
                else -> 2.6.dp.toPx()
            }
            drawPath(
                path = linePath,
                color = primaryColor,
                style = Stroke(width = lineStroke, cap = StrokeCap.Round),
            )

            for (i in 0 until visibleCount) {
                val p = points[i]
                val cx = xFor(i)
                val cy = yFor(p.balanceBaseCents)
                val r = if (chartStyle == ChartStyleOption.BOLD_BLOCKS) 4.8.dp.toPx() else 3.8.dp.toPx()
                when {
                    p.isRiskZone -> drawCircle(color = dangerColor, radius = r, center = Offset(cx, cy))
                    p.hasIncomeMarker -> drawCircle(color = positiveColor, radius = r, center = Offset(cx, cy))
                    p.hasExpenseMarker -> drawCircle(color = warningColor, radius = r * 0.85f, center = Offset(cx, cy))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Hoy (${MoneyFormatters.formatShortDate(points.first().epochDay)})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Min: ${MoneyFormatters.formatMoney(points.minOf { it.balanceBaseCents }, baseCurrency, false)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (minVal < 0L) style.semantic.danger else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = MoneyFormatters.formatShortDate(points.last().epochDay),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun IncomeVsExpenseBarChart(
    bars: List<MonthlyFlowBar>,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val chartStyle = style.chartStyle
    val incomeColor = style.semantic.positive
    val expenseColor = MaterialTheme.colorScheme.tertiary
    val trackColor = style.semantic.chartTrack

    var played by remember { mutableStateOf(false) }
    LaunchedEffect(bars) { played = true }
    val anim by animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "barAnim",
    )

    val maxVal = bars.maxOfOrNull { max(it.incomeBaseCents, it.expenseBaseCents) }?.coerceAtLeast(10_000L) ?: 10_000L

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val groupW = size.width / bars.size.coerceAtLeast(1)
            val widthFactor = when (chartStyle) {
                ChartStyleOption.MINIMAL_FINE -> 0.16f
                ChartStyleOption.BOLD_BLOCKS -> 0.36f
                else -> 0.28f
            }
            val barW = (groupW * widthFactor).coerceAtMost(22.dp.toPx())
            val corner = when (chartStyle) {
                ChartStyleOption.BOLD_BLOCKS -> 3.dp.toPx()
                ChartStyleOption.MINIMAL_FINE -> 99.dp.toPx()
                else -> 6.dp.toPx()
            }
            val gap = 4.dp.toPx()
            val maxH = size.height - 8.dp.toPx()

            bars.forEachIndexed { idx, item ->
                val centerX = groupW * idx + groupW / 2f
                val incH = ((item.incomeBaseCents.toFloat() / maxVal.toFloat()) * maxH * anim).coerceAtLeast(3.dp.toPx())
                val expH = ((item.expenseBaseCents.toFloat() / maxVal.toFloat()) * maxH * anim).coerceAtLeast(3.dp.toPx())

                if (chartStyle != ChartStyleOption.MINIMAL_FINE) {
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(centerX - barW - gap / 2f, 4.dp.toPx()),
                        size = Size(barW, maxH),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(centerX + gap / 2f, 4.dp.toPx()),
                        size = Size(barW, maxH),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                }

                drawRoundRect(
                    color = incomeColor,
                    topLeft = Offset(centerX - barW - gap / 2f, size.height - incH),
                    size = Size(barW, incH),
                    cornerRadius = CornerRadius(corner, corner),
                )
                drawRoundRect(
                    color = expenseColor,
                    topLeft = Offset(centerX + gap / 2f, size.height - expH),
                    size = Size(barW, expH),
                    cornerRadius = CornerRadius(corner, corner),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEach { bar ->
                Text(
                    text = bar.label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SemanticBadge(text = "Ingresos", tone = SemanticTone.POSITIVE, icon = Icons.Rounded.ArrowDownward)
            SemanticBadge(text = "Gastos", tone = SemanticTone.WARNING, icon = Icons.Rounded.ArrowUpward)
        }
    }
}

@Composable
fun CategoryDonutChart(
    items: List<CategorySpendItem>,
    totalExpenseBaseCents: Long,
    baseCurrency: String,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val chartStyle = style.chartStyle
    val trackColor = style.semantic.chartTrack
    var played by remember { mutableStateOf(false) }
    LaunchedEffect(items) { played = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "donutAnim",
    )

    if (chartStyle == ChartStyleOption.ANALYTICAL_BARS) {
        // Horizontal comparative ranked bars presentation
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (items.isEmpty()) {
                Text(
                    "Sin gastos en el periodo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                items.take(4).forEach { cat ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${cat.name} (${(cat.sharePercent * 100f).roundToInt()}%)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = MoneyFormatters.formatMoney(cat.amountBaseCents, baseCurrency, false),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(trackColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((cat.sharePercent * sweepProgress).coerceIn(0.03f, 1f))
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(cat.colorHex))
                            )
                        }
                    }
                }
            }
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.size(126.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(126.dp)) {
                val strokeW = when (chartStyle) {
                    ChartStyleOption.MINIMAL_FINE -> 10.dp.toPx()
                    ChartStyleOption.BOLD_BLOCKS -> 24.dp.toPx()
                    else -> 18.dp.toPx()
                }
                val inset = strokeW / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)

                if (items.isEmpty() || totalExpenseBaseCents <= 0L) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW),
                    )
                } else {
                    var startAngle = -90f
                    items.take(6).forEach { cat ->
                        val sweep = (cat.sharePercent * 360f * sweepProgress).coerceAtLeast(2f)
                        drawArc(
                            color = Color(cat.colorHex),
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt),
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TOTAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = MoneyFormatters.formatMoney(totalExpenseBaseCents, baseCurrency, false),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.take(3).forEach { cat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(cat.colorHex))
                        )
                        Column {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val deltaStr = cat.deltaPercent?.let { d ->
                                if (d >= 0) "↑ +$d% vs ant." else "↓ $d% vs ant."
                            } ?: "${(cat.sharePercent * 100f).roundToInt()}% del total"
                            Text(
                                text = deltaStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    (cat.deltaPercent ?: 0) > 10 -> style.semantic.danger
                                    (cat.deltaPercent ?: 0) < -5 -> style.semantic.positive
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    Text(
                        text = MoneyFormatters.formatMoney(cat.amountBaseCents, baseCurrency, false),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetProgressBarRow(
    item: BudgetProgressItem,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    var played by remember { mutableStateOf(false) }
    LaunchedEffect(item.usedRatio) { played = true }
    val animRatio by animateFloatAsState(
        targetValue = if (played) item.usedRatio.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "budgetBar",
    )

    val (tone, barColor, statusText, statusIcon) = when {
        item.usedRatio >= 1f -> Quad(SemanticTone.DANGER, style.semantic.danger, "Excedido ${item.usedPercent}%", Icons.Rounded.ErrorOutline)
        item.usedRatio >= 0.75f -> Quad(SemanticTone.WARNING, style.semantic.warning, "Alerta ${item.usedPercent}%", Icons.Rounded.WarningAmber)
        else -> Quad(SemanticTone.POSITIVE, style.semantic.positive, "En rango ${item.usedPercent}%", Icons.Rounded.CheckCircle)
    }

    val barHeight = when (style.chartStyle) {
        ChartStyleOption.MINIMAL_FINE -> 6.dp
        ChartStyleOption.BOLD_BLOCKS -> 13.dp
        else -> 9.dp
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                CategoryAvatar(iconName = item.iconName, colorHex = item.colorHex, sizeDp = 30)
                Column {
                    Text(item.categoryName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${MoneyFormatters.formatMoney(item.spentCents, item.budget.currency, style.showDecimals)} de ${MoneyFormatters.formatMoney(item.limitCents, item.budget.currency, style.showDecimals)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SemanticBadge(text = statusText, tone = tone, icon = statusIcon)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(style.semantic.chartTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animRatio)
                    .height(barHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
