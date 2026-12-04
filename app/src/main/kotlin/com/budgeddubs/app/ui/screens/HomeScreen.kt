package com.budgeddubs.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.db.AppSettingsEntity
import com.budgeddubs.app.data.model.CardStyle
import com.budgeddubs.app.data.model.ChartStyleOption
import com.budgeddubs.app.data.model.DensityMode
import com.budgeddubs.app.data.model.FontStyleOption
import com.budgeddubs.app.data.model.HomeWidgetId
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.data.model.ThemeMode
import com.budgeddubs.app.data.model.ThemePalette
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.ui.components.BudgetProgressBarRow
import com.budgeddubs.app.ui.components.CategoryDonutChart
import com.budgeddubs.app.ui.components.IncomeVsExpenseBarChart
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.ProjectedBalanceLineChart
import com.budgeddubs.app.ui.components.SafeToSpendCircularGauge
import com.budgeddubs.app.ui.components.SectionHeader
import com.budgeddubs.app.ui.components.SemanticBadge
import com.budgeddubs.app.ui.components.SemanticTone
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.state.AppUiState
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import com.budgeddubs.app.ui.theme.TallerPalettes
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: AppUiState,
    selectedPeriod: PeriodFilter,
    onPeriodSelected: (PeriodFilter) -> Unit,
    onUpdateSettings: ((AppSettingsEntity) -> AppSettingsEntity) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenTransactions: (TransactionFilters) -> Unit,
    onOpenScheduled: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCardsLoans: () -> Unit,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val baseCurrency = uiState.settings.baseCurrency
    val today = remember { LocalDate.now().toEpochDay() }
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val orderedWidgets = remember(uiState.settings.homeWidgetsOrderCsv, uiState.settings.hiddenWidgetsCsv) {
        val hidden = HomeWidgetId.parseSet(uiState.settings.hiddenWidgetsCsv)
        HomeWidgetId.parseOrder(uiState.settings.homeWidgetsOrderCsv).filterNot { it in hidden }
    }

    val projection = uiState.projection
    val analytics = uiState.analytics

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing),
    ) {
        // Editorial header + live customization studio trigger
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.settings.customGreeting.ifBlank { "Budged dubs" },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "100% local · ${MoneyFormatters.formatMediumDate(today)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SemanticBadge(
                        text = if (uiState.settings.onlineRatesEnabled) "Divisas" else "Offline",
                        tone = SemanticTone.POSITIVE,
                        icon = Icons.Rounded.Shield,
                    )
                    Surface(
                        onClick = { showCustomizeSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "Personalizar Inicio y estilo",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                "Diseño",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }

        // Period selector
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

        // Dynamic customizable widgets
        items(orderedWidgets, key = { it.name }) { widgetId ->
            when (widgetId) {
                HomeWidgetId.SAFE_TO_SPEND -> if (projection != null) {
                    val safe = projection.safeToSpend
                    TallerCard(
                        onClick = onOpenAccounts,
                        containerColor = if (safe.isNegative) {
                            style.semantic.dangerContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Seguro para gastar hoy", style = MaterialTheme.typography.titleMedium)
                            SemanticBadge(
                                text = when {
                                    safe.isNegative -> "Déficit"
                                    safe.overdueCount > 0 -> "${safe.overdueCount} vencido(s)"
                                    else -> "Saludable"
                                },
                                tone = when {
                                    safe.isNegative -> SemanticTone.DANGER
                                    safe.overdueCount > 0 -> SemanticTone.WARNING
                                    else -> SemanticTone.POSITIVE
                                },
                                icon = when {
                                    safe.isNegative -> Icons.Rounded.ErrorOutline
                                    safe.overdueCount > 0 -> Icons.Rounded.WarningAmber
                                    else -> Icons.Rounded.CheckCircle
                                },
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            SafeToSpendCircularGauge(result = safe, baseCurrency = baseCurrency)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = safe.narrativeEs,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Disponible gastable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatters.formatMoney(safe.availableBaseCents, baseCurrency, style.showDecimals),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Comprometido", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatters.formatMoney(safe.committedBaseCents, baseCurrency, style.showDecimals),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (safe.committedBaseCents > 0L) style.semantic.warning else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                HomeWidgetId.PROJECTED_BALANCE -> if (projection != null) {
                    TallerCard(onClick = onOpenCalendar) {
                        SectionHeader(
                            title = "Saldo proyectado (30 días)",
                            subtitle = projection.projectionNarrativeEs,
                            actionLabel = "Calendario",
                            onActionClick = onOpenCalendar,
                        )
                        Spacer(Modifier.height(10.dp))
                        ProjectedBalanceLineChart(
                            points = projection.timelinePoints,
                            baseCurrency = baseCurrency,
                        )
                    }
                }

                HomeWidgetId.INCOME_VS_EXPENSE -> if (analytics != null) {
                    TallerCard(onClick = onOpenReports) {
                        SectionHeader(
                            title = "Ingresos vs Gastos",
                            subtitle = analytics.incomeVsExpenseNarrativeEs,
                            actionLabel = "Reporte",
                            onActionClick = onOpenReports,
                        )
                        Spacer(Modifier.height(12.dp))
                        IncomeVsExpenseBarChart(bars = analytics.monthlyBars)
                    }
                }

                HomeWidgetId.CATEGORY_DONUT -> if (analytics != null) {
                    TallerCard(
                        onClick = {
                            val topCatId = analytics.categoryBreakdown.firstOrNull()?.categoryId
                            onOpenTransactions(TransactionFilters(categoryId = topCatId, period = selectedPeriod))
                        }
                    ) {
                        SectionHeader(
                            title = "Gasto por categoría",
                            subtitle = analytics.categoryNarrativeEs,
                            actionLabel = "Detalle",
                            onActionClick = onOpenReports,
                        )
                        Spacer(Modifier.height(12.dp))
                        CategoryDonutChart(
                            items = analytics.categoryBreakdown,
                            totalExpenseBaseCents = analytics.totalExpenseBaseCents,
                            baseCurrency = baseCurrency,
                        )
                    }
                }

                HomeWidgetId.BUDGETS -> if (analytics != null) {
                    TallerCard(onClick = onOpenBudgets) {
                        SectionHeader(
                            title = "Presupuestos",
                            subtitle = analytics.budgetNarrativeEs,
                            actionLabel = "Gestionar",
                            onActionClick = onOpenBudgets,
                        )
                        if (analytics.budgetProgress.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                analytics.budgetProgress.take(3).forEach { bp ->
                                    BudgetProgressBarRow(item = bp)
                                }
                            }
                        }
                    }
                }

                HomeWidgetId.UPCOMING_PAYMENTS -> {
                    val upcoming = uiState.occurrences
                        .filter { it.isActionablePending }
                        .take(4)
                    val overdueCount = upcoming.count { it.isOverdue }
                    val subtitle = when {
                        upcoming.isEmpty() -> "No tienes pagos programados próximos."
                        overdueCount > 0 -> "Tienes $overdueCount pago(s) vencido(s) y ${upcoming.size - overdueCount} próximos."
                        else -> "Tu siguiente pago es \"${upcoming.first().title}\" el ${MoneyFormatters.formatShortDate(upcoming.first().effectiveDateEpochDay)}."
                    }
                    TallerCard(onClick = onOpenScheduled) {
                        SectionHeader(
                            title = "Próximos pagos",
                            subtitle = subtitle,
                            actionLabel = "Ver agenda",
                            onActionClick = onOpenScheduled,
                        )
                        if (upcoming.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                upcoming.forEach { occ ->
                                    val daysDiff = occ.effectiveDateEpochDay - today
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(occ.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                MoneyFormatters.formatMediumDate(occ.effectiveDateEpochDay),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            SemanticBadge(
                                                text = when {
                                                    daysDiff < 0 -> "Vencido ${-daysDiff}d"
                                                    daysDiff == 0L -> "Hoy"
                                                    else -> "En ${daysDiff}d"
                                                },
                                                tone = when {
                                                    daysDiff < 0 -> SemanticTone.DANGER
                                                    daysDiff <= 2 -> SemanticTone.WARNING
                                                    else -> SemanticTone.INFO
                                                },
                                                icon = if (daysDiff < 0) Icons.Rounded.ErrorOutline else Icons.Rounded.Schedule,
                                            )
                                            Text(
                                                MoneyFormatters.formatMoney(
                                                    cents = if (occ.type == TransactionType.EXPENSE) -occ.remainingAmountCents else occ.remainingAmountCents,
                                                    currencyCode = occ.currency,
                                                    showDecimals = false,
                                                    showPlusSign = occ.type == TransactionType.INCOME,
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HomeWidgetId.CARDS -> {
                    val cards = uiState.creditCards
                    val accountMap = uiState.accounts.associateBy { it.id }
                    val totalUsed = cards.sumOf { card ->
                        val bal = uiState.accountBalances[card.accountId] ?: 0L
                        (-bal).coerceAtLeast(0L)
                    }
                    val totalLimit = cards.sumOf { it.creditLimitCents }
                    val avgUsage = if (totalLimit > 0L) ((totalUsed.toFloat() / totalLimit.toFloat()) * 100f).roundToInt() else 0
                    val subtitle = if (cards.isEmpty()) {
                        "Agrega tus tarjetas para vigilar límite, corte y fecha de pago."
                    } else {
                        "Usas $avgUsage% de tu crédito total (${MoneyFormatters.formatMoney(totalUsed, baseCurrency, false)})."
                    }
                    TallerCard(onClick = onOpenCardsLoans) {
                        SectionHeader(
                            title = "Tarjetas de crédito",
                            subtitle = subtitle,
                            actionLabel = "Ver tarjetas",
                            onActionClick = onOpenCardsLoans,
                        )
                        if (cards.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                cards.take(3).forEach { card ->
                                    val acc = accountMap[card.accountId]
                                    val used = (-(uiState.accountBalances[card.accountId] ?: 0L)).coerceAtLeast(0L)
                                    val pct = if (card.creditLimitCents > 0L) ((used.toFloat() / card.creditLimitCents.toFloat()) * 100f).roundToInt() else 0
                                    val tone = when {
                                        pct >= 80 -> SemanticTone.DANGER
                                        pct >= 50 -> SemanticTone.WARNING
                                        else -> SemanticTone.POSITIVE
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(acc?.name ?: "Tarjeta", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                "Corte día ${card.cutoffDay} · Pago día ${card.paymentDueDay}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        SemanticBadge(
                                            text = "$pct% · ${MoneyFormatters.formatMoney(used, acc?.currency ?: baseCurrency, false)}",
                                            tone = tone,
                                            icon = Icons.Rounded.CreditCard,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HomeWidgetId.LOANS -> {
                    val loans = uiState.loans
                    val totalRem = loans.sumOf { it.remainingBalanceCents }
                    val subtitle = if (loans.isEmpty()) {
                        "Lleva el control de tus préstamos con calendario de pagos automático."
                    } else {
                        "Saldo pendiente total en ${loans.size} préstamo(s): ${MoneyFormatters.formatMoney(totalRem, baseCurrency, false)}."
                    }
                    TallerCard(onClick = onOpenCardsLoans) {
                        SectionHeader(
                            title = "Préstamos",
                            subtitle = subtitle,
                            actionLabel = "Ver todos",
                            onActionClick = onOpenCardsLoans,
                        )
                        if (loans.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                loans.take(3).forEach { loan ->
                                    val paid = (loan.principalCents - loan.remainingBalanceCents).coerceAtLeast(0L)
                                    val ratio = if (loan.principalCents > 0L) (paid.toFloat() / loan.principalCents.toFloat()).coerceIn(0f, 1f) else 0f
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(loan.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                "Restan ${MoneyFormatters.formatMoney(loan.remainingBalanceCents, loan.currency, false)} (${(ratio * 100f).roundToInt()}% pagado)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(style.semantic.chartTrack)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(ratio)
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HomeWidgetId.SAVINGS_RATE -> if (analytics != null) {
                    val rate = analytics.savingsRatePercent
                    val tone = when {
                        rate >= 20f -> SemanticTone.POSITIVE
                        rate > 0f -> SemanticTone.INFO
                        else -> SemanticTone.DANGER
                    }
                    TallerCard(onClick = onOpenReports) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tasa de ahorro (${selectedPeriod.labelEs.lowercase()})", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    analytics.savingsNarrativeEs,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.size(10.dp))
                            SemanticBadge(
                                text = "${rate.roundToInt()}%",
                                tone = tone,
                                icon = if (rate >= 0f) Icons.Rounded.Savings else Icons.Rounded.WarningAmber,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showCustomizeSheet) {
        HomeCustomizationSheet(
            settings = uiState.settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showCustomizeSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCustomizationSheet(
    settings: AppSettingsEntity,
    onUpdateSettings: ((AppSettingsEntity) -> AppSettingsEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val order = remember(settings.homeWidgetsOrderCsv) { HomeWidgetId.parseOrder(settings.homeWidgetsOrderCsv) }
    val hidden = remember(settings.hiddenWidgetsCsv) { HomeWidgetId.parseSet(settings.hiddenWidgetsCsv) }
    var greetingText by remember(settings.customGreeting) { mutableStateOf(settings.customGreeting) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Estudio visual de Budged dubs", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Personaliza paletas, modo, geometría y widgets en vivo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Custom local title / greeting
            OutlinedTextField(
                value = greetingText,
                onValueChange = {
                    greetingText = it
                    onUpdateSettings { s -> s.copy(customGreeting = it) }
                },
                label = { Text("Título o saludo en Inicio (opcional, local)") },
                placeholder = { Text("Budged dubs") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Artisan Palettes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Paleta artesanal", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemePalette.entries.forEach { palette ->
                        val preview = TallerPalettes.preview(palette)
                        val selected = settings.themePalette == palette
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else LocalTallerStyle.current.semantic.hairline,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable { onUpdateSettings { it.copy(themePalette = palette) } }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(preview.primary))
                                Box(Modifier.size(16.dp).clip(CircleShape).background(preview.secondary))
                                Box(Modifier.size(16.dp).clip(CircleShape).background(preview.accent))
                            }
                            Text(palette.labelEs, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Mode: System / Light / Dark / AMOLED
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Modo de brillo", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.labelEs) },
                        )
                    }
                }
            }

            // Card style (5 styles)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Estilo de tarjetas", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CardStyle.entries.forEach { cs ->
                        FilterChip(
                            selected = settings.cardStyle == cs,
                            onClick = { onUpdateSettings { it.copy(cardStyle = cs) } },
                            label = { Text(cs.labelEs) },
                        )
                    }
                }
            }

            // Font style (6 typography personalities)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tipo de letra (tipografía)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FontStyleOption.entries.forEach { fs ->
                        FilterChip(
                            selected = settings.fontStyle == fs,
                            onClick = { onUpdateSettings { it.copy(fontStyle = fs) } },
                            label = { Text(fs.labelEs) },
                        )
                    }
                }
                Text(
                    text = settings.fontStyle.descriptionEs,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Chart presentation style (4 modes)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Presentación de gráficas", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChartStyleOption.entries.forEach { cs ->
                        FilterChip(
                            selected = settings.chartStyle == cs,
                            onClick = { onUpdateSettings { it.copy(chartStyle = cs) } },
                            label = { Text(cs.labelEs) },
                        )
                    }
                }
                Text(
                    text = settings.chartStyle.descriptionEs,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Density + decimals
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Densidad visual", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DensityMode.entries.forEach { dm ->
                        FilterChip(
                            selected = settings.densityMode == dm,
                            onClick = { onUpdateSettings { it.copy(densityMode = dm) } },
                            label = { Text(dm.labelEs) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Mostrar centavos (.00) en gráficas y tarjetas", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.showDecimals,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(showDecimals = checked) } },
                )
            }

            // Reorder & toggle Home Widgets
            SectionHeader(title = "Widgets del Inicio", subtitle = "Reordena u oculta los bloques a tu gusto")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                order.forEachIndexed { index, widgetId ->
                    val visible = widgetId !in hidden
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(widgetId.labelEs, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(widgetId.subtitleEs, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    enabled = index > 0,
                                    onClick = {
                                        val mutable = order.toMutableList()
                                        val item = mutable.removeAt(index)
                                        mutable.add(index - 1, item)
                                        onUpdateSettings { it.copy(homeWidgetsOrderCsv = mutable.joinToString(",") { w -> w.name }) }
                                    },
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = index < order.lastIndex,
                                    onClick = {
                                        val mutable = order.toMutableList()
                                        val item = mutable.removeAt(index)
                                        mutable.add(index + 1, item)
                                        onUpdateSettings { it.copy(homeWidgetsOrderCsv = mutable.joinToString(",") { w -> w.name }) }
                                    },
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar", modifier = Modifier.size(18.dp))
                                }
                                Switch(
                                    checked = visible,
                                    onCheckedChange = { show ->
                                        val nextHidden = hidden.toMutableSet()
                                        if (show) nextHidden.remove(widgetId) else nextHidden.add(widgetId)
                                        onUpdateSettings { it.copy(hiddenWidgetsCsv = nextHidden.joinToString(",") { w -> w.name }) }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
