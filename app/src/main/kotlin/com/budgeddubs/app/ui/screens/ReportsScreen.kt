package com.budgeddubs.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.domain.DashboardAnalytics
import com.budgeddubs.app.ui.components.CategoryAvatar
import com.budgeddubs.app.ui.components.CategoryDonutChart
import com.budgeddubs.app.ui.components.HelpInfoButton
import com.budgeddubs.app.ui.components.IncomeVsExpenseBarChart
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.SectionHeader
import com.budgeddubs.app.ui.components.SemanticBadge
import com.budgeddubs.app.ui.components.SemanticTone
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import kotlin.math.roundToInt

@Composable
fun ReportsScreen(
    analytics: DashboardAnalytics,
    baseCurrency: String,
    selectedPeriod: PeriodFilter,
    onPeriodSelected: (PeriodFilter) -> Unit,
    onDrillDownCategory: (Long?) -> Unit,
    onDrillDownAccount: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Reportes", style = MaterialTheme.typography.headlineMedium)
                HelpInfoButton(
                    title = "Reportes interactivos",
                    message = "Analiza tus finanzas por periodo, categoría y flujo individual de cada cuenta o tarjeta. Toca cualquier categoría o cuenta para ver sus movimientos.",
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PeriodFilter.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { onPeriodSelected(period) },
                        label = { Text(period.labelEs) },
                    )
                }
            }
        }

        // Income vs Expense summary + chart
        item {
            TallerCard {
                SectionHeader(title = "Ingresos vs Gastos", subtitle = analytics.incomeVsExpenseNarrativeEs)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        SemanticBadge(text = "Ingresos", tone = SemanticTone.POSITIVE, icon = Icons.Rounded.ArrowDownward)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            MoneyFormatters.formatMoney(analytics.totalIncomeBaseCents, baseCurrency, style.showDecimals),
                            style = MaterialTheme.typography.titleLarge,
                            color = style.semantic.positive,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        SemanticBadge(text = "Gastos", tone = SemanticTone.WARNING, icon = Icons.Rounded.ArrowUpward)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            MoneyFormatters.formatMoney(analytics.totalExpenseBaseCents, baseCurrency, style.showDecimals),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                IncomeVsExpenseBarChart(bars = analytics.monthlyBars)
            }
        }

        // Savings rate card
        item {
            val tone = when {
                analytics.savingsRatePercent >= 20f -> SemanticTone.POSITIVE
                analytics.savingsRatePercent > 0f -> SemanticTone.INFO
                else -> SemanticTone.DANGER
            }
            TallerCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tasa de ahorro", style = MaterialTheme.typography.titleMedium)
                        Text(
                            analytics.savingsNarrativeEs,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SemanticBadge(
                        text = "${analytics.savingsRatePercent.roundToInt()}%",
                        tone = tone,
                        icon = if (analytics.savingsRatePercent >= 0f) Icons.Rounded.Savings else Icons.Rounded.WarningAmber,
                    )
                }
            }
        }

        // Category breakdown donut + full interactive list
        item {
            TallerCard {
                SectionHeader(title = "Gasto por categoría", subtitle = analytics.categoryNarrativeEs)
                Spacer(Modifier.height(14.dp))
                CategoryDonutChart(
                    items = analytics.categoryBreakdown,
                    totalExpenseBaseCents = analytics.totalExpenseBaseCents,
                    baseCurrency = baseCurrency,
                )
            }
        }

        if (analytics.categoryBreakdown.isNotEmpty()) {
            item { SectionHeader(title = "Detalle por categoría", subtitle = "Toca una categoría para ver sus movimientos") }
            items(analytics.categoryBreakdown, key = { it.categoryId ?: -1L }) { cat ->
                TallerCard(onClick = { onDrillDownCategory(cat.categoryId) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryAvatar(iconName = cat.iconName, colorHex = cat.colorHex, sizeDp = 38)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${(cat.sharePercent * 100f).roundToInt()}% del gasto total" +
                                    (cat.deltaPercent?.let { " · ${if (it >= 0) "+$it%" else "$it%"} vs periodo anterior" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            MoneyFormatters.formatMoney(cat.amountBaseCents, baseCurrency, style.showDecimals),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Account flow breakdown
        item { SectionHeader(title = "Flujo por cuenta", subtitle = "Toca una cuenta para filtrar sus movimientos") }
        items(analytics.accountFlows, key = { it.account.id }) { flow ->
            TallerCard(onClick = { onDrillDownAccount(flow.account.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CategoryAvatar(iconName = flow.account.iconName, colorHex = flow.account.colorHex, sizeDp = 38)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(flow.account.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${flow.transactionCount} movs · Entradas ${MoneyFormatters.formatMoney(flow.inflowCents, flow.account.currency, false)} · Salidas ${MoneyFormatters.formatMoney(flow.outflowCents, flow.account.currency, false)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SemanticBadge(
                        text = MoneyFormatters.formatMoney(flow.netCents, flow.account.currency, false, showPlusSign = true),
                        tone = if (flow.netCents >= 0L) SemanticTone.POSITIVE else SemanticTone.WARNING,
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }
}
