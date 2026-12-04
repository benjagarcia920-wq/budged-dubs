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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.ScheduleEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.OccurrenceEditScope
import com.budgeddubs.app.data.model.OccurrenceStatus
import com.budgeddubs.app.data.model.RecurrenceFrequency
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.CurrencyConverter
import com.budgeddubs.app.domain.RecurrenceEngine
import com.budgeddubs.app.domain.ResolvedOccurrence
import com.budgeddubs.app.ui.components.CategoryAvatar
import com.budgeddubs.app.ui.components.DateSelectorRow
import com.budgeddubs.app.ui.components.EmptyTallerState
import com.budgeddubs.app.ui.components.FlexiblePaymentDialog
import com.budgeddubs.app.ui.components.HelpInfoButton
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.SectionHeader
import com.budgeddubs.app.ui.components.SemanticBadge
import com.budgeddubs.app.ui.components.SemanticTone
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import java.time.LocalDate
import java.util.Locale

@Composable
fun ScheduledScreen(
    schedules: List<ScheduleEntity>,
    upcomingOccurrences: List<ResolvedOccurrence>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    exchangeRates: List<com.budgeddubs.app.data.db.ExchangeRateEntity>,
    baseCurrency: String,
    onSaveSchedule: (ScheduleEntity) -> Unit,
    onSaveBatchTransactions: (List<TransactionEntity>) -> Unit,
    onDeleteSchedule: (Long) -> Unit,
    onPayOccurrence: (
        occ: ResolvedOccurrence,
        paidCents: Long,
        paymentDate: Long,
        isPartial: Boolean,
        settleCustom: Boolean,
    ) -> Unit,
    onSkipOccurrence: (scheduleId: Long, originalDate: Long) -> Unit,
    onMoveOccurrence: (scheduleId: Long, originalDate: Long, newDate: Long) -> Unit,
    onEditOccurrenceWithScope: (
        occ: ResolvedOccurrence,
        scope: OccurrenceEditScope,
        newTitle: String,
        newAmountCents: Long,
        newDate: Long,
        newAccountId: Long,
        newCategoryId: Long?,
        newNote: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val today = remember { LocalDate.now().toEpochDay() }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var showScheduleEditor by remember { mutableStateOf(false) }
    var editorDefaultSubscription by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var payingOccurrence by remember { mutableStateOf<ResolvedOccurrence?>(null) }
    var movingOccurrence by remember { mutableStateOf<ResolvedOccurrence?>(null) }
    var editingOccurrence by remember { mutableStateOf<ResolvedOccurrence?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Próximos, 1 = Suscripciones, 2 = Todas las reglas

    val actionableOccurrences = remember(upcomingOccurrences) {
        upcomingOccurrences.filter { it.status != OccurrenceStatus.PAID }
    }
    val subscriptions = remember(schedules) {
        schedules.filter { it.isSubscription && it.isActive }
    }
    val totalMonthlySubsBaseCents = remember(subscriptions, exchangeRates, baseCurrency) {
        subscriptions.sumOf { sub ->
            val monthly = RecurrenceEngine.monthlyEquivalentCents(sub)
            CurrencyConverter.convertCents(monthly, sub.currency, baseCurrency, exchangeRates, baseCurrency)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Programados", style = MaterialTheme.typography.headlineMedium)
                    HelpInfoButton(
                        title = "Programados, suscripciones y lotes",
                        message = "Administra pagos e ingresos recurrentes (diarios, cada N días, días múltiples del mes como 15 y 30, o días de la semana), suscripciones con alertas de prueba gratis, y usa 'Varios en N días' para programar varios movimientos de golpe.",
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            editingSchedule = null
                            editorDefaultSubscription = selectedTab == 1
                            showScheduleEditor = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (selectedTab == 1) "Nueva suscripción" else "Programar")
                    }
                    OutlinedButton(
                        onClick = { showBatchDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesomeMotion, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Varios en N días")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Próximos (${actionableOccurrences.size})") },
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Suscripciones (${subscriptions.size})") },
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Reglas (${schedules.size})") },
                )
            }
        }

        if (selectedTab == 0) {
            if (actionableOccurrences.isEmpty()) {
                item {
                    EmptyTallerState(
                        icon = Icons.Rounded.EventRepeat,
                        title = "Sin pagos programados pendientes",
                        description = "Crea tu nómina, renta, suscripciones o programa varios movimientos en N días.",
                    )
                }
            } else {
                items(
                    actionableOccurrences,
                    key = { "${it.schedule.id}_${it.originalDateEpochDay}" },
                ) { occ ->
                    val cat = occ.categoryId?.let { categoryMap[it] }
                    val acc = accountMap[occ.accountId]
                    val daysDiff = occ.effectiveDateEpochDay - today

                    TallerCard(
                        containerColor = if (occ.isOverdue) {
                            style.semantic.dangerContainer.copy(alpha = 0.24f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CategoryAvatar(
                                iconName = if (occ.schedule.isSubscription) occ.schedule.subscriptionIconName else (cat?.iconName ?: acc?.iconName ?: "category"),
                                colorHex = if (occ.schedule.isSubscription) occ.schedule.subscriptionColorHex else (cat?.colorHex ?: acc?.colorHex ?: 0xFF1B6B5A),
                                sizeDp = 40,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(occ.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${acc?.name ?: "Cuenta"} · ${MoneyFormatters.formatMediumDate(occ.effectiveDateEpochDay)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = MoneyFormatters.formatMoney(
                                        cents = if (occ.type == TransactionType.EXPENSE) -occ.targetAmountCents else occ.targetAmountCents,
                                        currencyCode = occ.currency,
                                        showDecimals = style.showDecimals,
                                        showCodeWhenForeign = baseCurrency,
                                        showPlusSign = occ.type == TransactionType.INCOME,
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (occ.type == TransactionType.INCOME) style.semantic.positive else MaterialTheme.colorScheme.onSurface,
                                )
                                if (occ.status == OccurrenceStatus.PARTIAL) {
                                    Text(
                                        "Falta ${MoneyFormatters.formatMoney(occ.remainingAmountCents, occ.currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.semantic.warning,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            when {
                                occ.status == OccurrenceStatus.SKIPPED -> SemanticBadge(
                                    text = "Saltada",
                                    tone = SemanticTone.NEUTRAL,
                                    icon = Icons.Rounded.SkipNext,
                                )
                                occ.isOverdue -> SemanticBadge(
                                    text = "Vencido hace ${-daysDiff} d",
                                    tone = SemanticTone.DANGER,
                                    icon = Icons.Rounded.ErrorOutline,
                                )
                                occ.status == OccurrenceStatus.PARTIAL -> SemanticBadge(
                                    text = "Pago parcial",
                                    tone = SemanticTone.WARNING,
                                    icon = Icons.Rounded.Payments,
                                )
                                daysDiff == 0L -> SemanticBadge(
                                    text = "Hoy",
                                    tone = SemanticTone.WARNING,
                                    icon = Icons.Rounded.Schedule,
                                )
                                else -> SemanticBadge(
                                    text = "En $daysDiff días",
                                    tone = SemanticTone.INFO,
                                    icon = Icons.Rounded.Schedule,
                                )
                            }
                            if (occ.schedule.isSubscription) {
                                SemanticBadge(
                                    text = occ.schedule.billingCycleLabel.ifBlank { "Suscripción" },
                                    tone = SemanticTone.NEUTRAL,
                                    icon = Icons.Rounded.Subscriptions,
                                )
                            }
                            if (occ.isMoved) {
                                SemanticBadge(
                                    text = "Movida",
                                    tone = SemanticTone.NEUTRAL,
                                    icon = Icons.Rounded.SwapHoriz,
                                )
                            }
                            if (occ.schedule.reminderEnabled) {
                                SemanticBadge(
                                    text = String.format(Locale.US, "%02d:%02d", occ.schedule.reminderHour, occ.schedule.reminderMinute),
                                    tone = SemanticTone.POSITIVE,
                                    icon = Icons.Rounded.NotificationsActive,
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (occ.isActionablePending) {
                                TextButton(onClick = { payingOccurrence = occ }) { Text("Pagar") }
                                TextButton(onClick = { movingOccurrence = occ }) { Text("Mover fecha") }
                                TextButton(onClick = { onSkipOccurrence(occ.schedule.id, occ.originalDateEpochDay) }) { Text("Saltar") }
                            }
                            TextButton(onClick = { editingOccurrence = occ }) { Text("Editar") }
                        }
                    }
                }
            }
        } else if (selectedTab == 1) {
            // Subscriptions dedicated manager
            item {
                TallerCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                    Text(
                        "Costo mensual estimado en suscripciones ($baseCurrency)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        MoneyFormatters.formatMoney(totalMonthlySubsBaseCents, baseCurrency, style.showDecimals),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Equivalente anual: ${MoneyFormatters.formatMoney(totalMonthlySubsBaseCents * 12L, baseCurrency, style.showDecimals)} en ${subscriptions.size} suscripción(es) activa(s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }

            if (subscriptions.isEmpty()) {
                item {
                    EmptyTallerState(
                        icon = Icons.Rounded.Subscriptions,
                        title = "Sin suscripciones registradas",
                        description = "Agrega Spotify, Netflix, gimnasio, nube o membresías con su ciclo, día de cobro, tarjeta y alerta de prueba gratis.",
                    )
                }
            } else {
                items(subscriptions, key = { "sub_${it.id}" }) { sub ->
                    val acc = accountMap[sub.accountId]
                    val monthlyEq = RecurrenceEngine.monthlyEquivalentCents(sub)
                    val trialDaysLeft = sub.trialEndEpochDay?.let { it - today }
                    TallerCard(
                        onClick = {
                            editingSchedule = sub
                            editorDefaultSubscription = true
                            showScheduleEditor = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CategoryAvatar(iconName = sub.subscriptionIconName, colorHex = sub.subscriptionColorHex, sizeDp = 42)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    RecurrenceEngine.describeRecurrenceEs(sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "${acc?.name ?: "Cuenta"}" + (sub.billingCycleLabel.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    MoneyFormatters.formatMoney(sub.baseAmountCents, sub.currency, style.showDecimals),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "${MoneyFormatters.formatMoney(monthlyEq, sub.currency, false)}/mes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (trialDaysLeft != null && trialDaysLeft >= 0L) {
                            Spacer(Modifier.height(8.dp))
                            SemanticBadge(
                                text = "Prueba gratis termina en $trialDaysLeft día(s)",
                                tone = if (trialDaysLeft <= 3L) SemanticTone.DANGER else SemanticTone.WARNING,
                                icon = Icons.Rounded.WarningAmber,
                            )
                        }
                    }
                }
            }
        } else {
            if (schedules.isEmpty()) {
                item {
                    EmptyTallerState(
                        icon = Icons.Rounded.EventRepeat,
                        title = "Aún no tienes reglas",
                        description = "Pulsa \"Programar\" para crear pagos o ingresos únicos o recurrentes.",
                    )
                }
            } else {
                items(schedules, key = { it.id }) { sched ->
                    val cat = sched.categoryId?.let { categoryMap[it] }
                    val acc = accountMap[sched.accountId]
                    TallerCard(
                        onClick = {
                            editingSchedule = sched
                            editorDefaultSubscription = sched.isSubscription
                            showScheduleEditor = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CategoryAvatar(
                                iconName = if (sched.isSubscription) sched.subscriptionIconName else (cat?.iconName ?: acc?.iconName ?: "category"),
                                colorHex = if (sched.isSubscription) sched.subscriptionColorHex else (cat?.colorHex ?: acc?.colorHex ?: 0xFF2F6F8F),
                                sizeDp = 40,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sched.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    RecurrenceEngine.describeRecurrenceEs(sched),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "${acc?.name ?: "Cuenta"} · Inicio: ${MoneyFormatters.formatMediumDate(sched.startDateEpochDay)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    MoneyFormatters.formatMoney(
                                        cents = if (sched.type == TransactionType.EXPENSE) -sched.baseAmountCents else sched.baseAmountCents,
                                        currencyCode = sched.currency,
                                        showDecimals = style.showDecimals,
                                        showCodeWhenForeign = baseCurrency,
                                        showPlusSign = sched.type == TransactionType.INCOME,
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sched.type == TransactionType.INCOME) style.semantic.positive else MaterialTheme.colorScheme.onSurface,
                                )
                                Row {
                                    IconButton(onClick = {
                                        editingSchedule = sched
                                        editorDefaultSubscription = sched.isSubscription
                                        showScheduleEditor = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteSchedule(sched.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar",
                                            tint = style.semantic.danger,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showScheduleEditor) {
        ScheduleEditorDialog(
            existing = editingSchedule,
            defaultSubscription = editorDefaultSubscription,
            accounts = accounts,
            categories = categories,
            baseCurrency = baseCurrency,
            onDismiss = { showScheduleEditor = false },
            onSave = {
                onSaveSchedule(it)
                showScheduleEditor = false
            },
        )
    }

    if (showBatchDialog) {
        BatchMovementsInNDaysDialog(
            accounts = accounts,
            categories = categories,
            baseCurrency = baseCurrency,
            onDismiss = { showBatchDialog = false },
            onSaveBatch = { txs ->
                onSaveBatchTransactions(txs)
                showBatchDialog = false
            },
        )
    }

    payingOccurrence?.let { occ ->
        FlexiblePaymentDialog(
            title = occ.title,
            expectedRemainingCents = occ.remainingAmountCents,
            currency = occ.currency,
            onDismiss = { payingOccurrence = null },
            onConfirm = { paidCents, dateEpochDay, isPartial, settleCustom ->
                onPayOccurrence(occ, paidCents, dateEpochDay, isPartial, settleCustom)
                payingOccurrence = null
            },
        )
    }

    movingOccurrence?.let { occ ->
        var newDate by remember(occ) { mutableLongStateOf(occ.effectiveDateEpochDay) }
        AlertDialog(
            onDismissRequest = { movingOccurrence = null },
            title = { Text("Mover fecha de ocurrencia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(occ.title, style = MaterialTheme.typography.titleSmall)
                    DateSelectorRow(
                        label = "Nueva fecha",
                        epochDay = newDate,
                        onDateSelected = { newDate = it },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onMoveOccurrence(occ.schedule.id, occ.originalDateEpochDay, newDate)
                    movingOccurrence = null
                }) { Text("Mover") }
            },
            dismissButton = {
                TextButton(onClick = { movingOccurrence = null }) { Text("Cancelar") }
            },
        )
    }

    editingOccurrence?.let { occ ->
        OccurrenceScopedEditDialog(
            occurrence = occ,
            accounts = accounts,
            categories = categories,
            onDismiss = { editingOccurrence = null },
            onConfirm = { scope, newTitle, newAmount, newDate, newAccId, newCatId, newNote ->
                onEditOccurrenceWithScope(occ, scope, newTitle, newAmount, newDate, newAccId, newCatId, newNote)
                editingOccurrence = null
            },
        )
    }
}

/**
 * Asistente para programar varios movimientos que se efectuarán en N días:
 * - Modo A: Serie repetida (ej. 6 pagos cada 14 días, o 4 cobros cada 7 días)
 * - Modo B: Lista múltiple personalizada (varios conceptos distintos en +N días)
 */
@Composable
private fun BatchMovementsInNDaysDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    baseCurrency: String,
    onDismiss: () -> Unit,
    onSaveBatch: (List<TransactionEntity>) -> Unit,
) {
    val activeAccounts = remember(accounts) { accounts.filter { !it.archived }.ifEmpty { accounts } }
    var mode by remember { mutableIntStateOf(0) } // 0 = Serie cada N días, 1 = Lista variada en +N días
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var accountId by remember { mutableLongStateOf(activeAccounts.firstOrNull()?.id ?: 0L) }
    val filteredCats = remember(categories, type) {
        categories.filter { if (type == TransactionType.INCOME) it.type == CategoryType.INCOME else it.type == CategoryType.EXPENSE }
    }
    var categoryId by remember(type) { mutableStateOf(filteredCats.firstOrNull()?.id) }

    // Mode 0 fields
    var seriesTitle by remember { mutableStateOf("") }
    var seriesAmount by remember { mutableStateOf("") }
    var seriesCount by remember { mutableStateOf("4") }
    var seriesEveryNDays by remember { mutableStateOf("15") }
    var seriesStartDate by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }

    // Mode 1 fields (custom multi-item list)
    data class DraftRow(val title: String, val amountCents: Long, val daysFromToday: Int)
    val customRows = remember { mutableStateListOf<DraftRow>() }
    var itemTitle by remember { mutableStateOf("") }
    var itemAmount by remember { mutableStateOf("") }
    var itemInDays by remember { mutableStateOf("5") }

    val selectedAccount = activeAccounts.firstOrNull { it.id == accountId } ?: activeAccounts.firstOrNull()
    val today = remember { LocalDate.now().toEpochDay() }

    val previewSeriesDates = remember(seriesStartDate, seriesCount, seriesEveryNDays) {
        val c = seriesCount.toIntOrNull()?.coerceIn(1, 36) ?: 0
        val n = seriesEveryNDays.toIntOrNull()?.coerceAtLeast(1) ?: 1
        if (c > 0) RecurrenceEngine.generateBatchDates(seriesStartDate, c, n) else emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Programar varios en N días") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("Serie cada N días") })
                    FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Lista múltiple") })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = type == TransactionType.EXPENSE, onClick = { type = TransactionType.EXPENSE }, label = { Text("Gastos") })
                    FilterChip(selected = type == TransactionType.INCOME, onClick = { type = TransactionType.INCOME }, label = { Text("Ingresos") })
                }

                Text("Cuenta o tarjeta", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeAccounts.forEach { acc ->
                        FilterChip(selected = acc.id == accountId, onClick = { accountId = acc.id }, label = { Text(acc.name) })
                    }
                }

                Text("Categoría", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filteredCats.forEach { cat ->
                        FilterChip(selected = cat.id == categoryId, onClick = { categoryId = cat.id }, label = { Text(cat.name) })
                    }
                }

                if (mode == 0) {
                    OutlinedTextField(
                        value = seriesTitle,
                        onValueChange = { seriesTitle = it },
                        label = { Text("Concepto (ej. Pago diferido, Abono)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = seriesAmount,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) seriesAmount = it },
                        label = { Text("Monto de cada movimiento (${selectedAccount?.currency ?: baseCurrency})") },
                        prefix = { Text("$ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = seriesCount,
                            onValueChange = { if (it.all { c -> c.isDigit() }) seriesCount = it },
                            label = { Text("Cantidad") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = seriesEveryNDays,
                            onValueChange = { if (it.all { c -> c.isDigit() }) seriesEveryNDays = it },
                            label = { Text("Cada N días") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    DateSelectorRow(label = "Primer movimiento", epochDay = seriesStartDate, onDateSelected = { seriesStartDate = it })

                    if (previewSeriesDates.isNotEmpty()) {
                        Text(
                            text = "Fechas: " + previewSeriesDates.take(6).joinToString(", ") { MoneyFormatters.formatShortDate(it) } +
                                if (previewSeriesDates.size > 6) "… (+${previewSeriesDates.size - 6})" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = itemTitle,
                        onValueChange = { itemTitle = it },
                        label = { Text("Concepto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = itemAmount,
                            onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) itemAmount = it },
                            label = { Text("Monto") },
                            prefix = { Text("$ ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = itemInDays,
                            onValueChange = { if (it.all { c -> c.isDigit() }) itemInDays = it },
                            label = { Text("En +N días") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                    OutlinedButton(
                        enabled = itemTitle.isNotBlank() && (MoneyFormatters.parseAmountToCents(itemAmount) ?: 0L) > 0L,
                        onClick = {
                            val cents = MoneyFormatters.parseAmountToCents(itemAmount) ?: return@OutlinedButton
                            val d = itemInDays.toIntOrNull() ?: 0
                            customRows += DraftRow(itemTitle.trim(), cents, d)
                            itemTitle = ""
                            itemAmount = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Añadir a la lista (${customRows.size})")
                    }

                    customRows.forEachIndexed { idx, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${row.title} · ${MoneyFormatters.formatMoney(row.amountCents, selectedAccount?.currency ?: baseCurrency)} · en +${row.daysFromToday}d (${MoneyFormatters.formatShortDate(today + row.daysFromToday)})",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { customRows.removeAt(idx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val canConfirm = selectedAccount != null && if (mode == 0) {
                seriesTitle.isNotBlank() && (MoneyFormatters.parseAmountToCents(seriesAmount) ?: 0L) > 0L && previewSeriesDates.isNotEmpty()
            } else {
                customRows.isNotEmpty()
            }
            TextButton(
                enabled = canConfirm,
                onClick = {
                    val acc = selectedAccount ?: return@TextButton
                    val txs = if (mode == 0) {
                        val cents = MoneyFormatters.parseAmountToCents(seriesAmount) ?: return@TextButton
                        previewSeriesDates.mapIndexed { idx, day ->
                            TransactionEntity(
                                title = "${seriesTitle.trim()} (${idx + 1}/${previewSeriesDates.size})",
                                amountCents = cents,
                                paidAmountCents = 0L,
                                currency = acc.currency,
                                type = type,
                                dateEpochDay = day,
                                accountId = acc.id,
                                categoryId = categoryId,
                                note = "Lote programado cada $seriesEveryNDays días",
                                status = TransactionStatus.PENDING,
                            )
                        }
                    } else {
                        customRows.map { row ->
                            TransactionEntity(
                                title = row.title,
                                amountCents = row.amountCents,
                                paidAmountCents = 0L,
                                currency = acc.currency,
                                type = type,
                                dateEpochDay = today + row.daysFromToday,
                                accountId = acc.id,
                                categoryId = categoryId,
                                note = "Programado en +${row.daysFromToday} días",
                                status = TransactionStatus.PENDING,
                            )
                        }
                    }
                    onSaveBatch(txs)
                },
            ) { Text("Guardar lote") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun ScheduleEditorDialog(
    existing: ScheduleEntity?,
    defaultSubscription: Boolean = false,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    baseCurrency: String,
    initialDateEpochDay: Long = LocalDate.now().toEpochDay(),
    onDismiss: () -> Unit,
    onSave: (ScheduleEntity) -> Unit,
) {
    val activeAccounts = remember(accounts) { accounts.filter { !it.archived }.ifEmpty { accounts } }
    var isSubscription by remember { mutableStateOf(existing?.isSubscription ?: defaultSubscription) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var billingCycleLabel by remember { mutableStateOf(existing?.billingCycleLabel ?: "") }
    var subColorHex by remember { mutableLongStateOf(existing?.subscriptionColorHex ?: 0xFFA24B6B) }
    var subIconName by remember { mutableStateOf(existing?.subscriptionIconName ?: "subscriptions") }
    var hasTrialEnd by remember { mutableStateOf(existing?.trialEndEpochDay != null) }
    var trialEndDate by remember { mutableLongStateOf(existing?.trialEndEpochDay ?: (initialDateEpochDay + 14L)) }

    var type by remember { mutableStateOf(if (isSubscription) TransactionType.EXPENSE else (existing?.type ?: TransactionType.EXPENSE)) }
    var amountText by remember {
        mutableStateOf(existing?.let { String.format(Locale.US, "%.2f", it.baseAmountCents / 100.0) } ?: "")
    }
    var accountId by remember { mutableLongStateOf(existing?.accountId ?: activeAccounts.firstOrNull()?.id ?: 0L) }
    val filteredCats = remember(categories, type) {
        categories.filter {
            if (type == TransactionType.INCOME) it.type == CategoryType.INCOME else it.type == CategoryType.EXPENSE
        }
    }
    var categoryId by remember(type) {
        mutableStateOf(
            if (existing != null && existing.type == type) existing.categoryId
            else if (isSubscription) filteredCats.firstOrNull { it.name.contains("Suscrip", ignoreCase = true) }?.id ?: filteredCats.firstOrNull()?.id
            else filteredCats.firstOrNull()?.id
        )
    }
    var frequency by remember { mutableStateOf(existing?.frequency ?: RecurrenceFrequency.MONTHLY) }
    var intervalText by remember { mutableStateOf((existing?.interval ?: 1).toString()) }
    var fixedDayText by remember {
        mutableStateOf((existing?.fixedDayOfMonth ?: LocalDate.ofEpochDay(initialDateEpochDay).dayOfMonth).toString())
    }
    var customDaysText by remember {
        mutableStateOf(existing?.customDaysCsv?.ifBlank { "15,30" } ?: "15,30")
    }
    var selectedWeekdays by remember {
        mutableStateOf(
            RecurrenceEngine.parseIntCsv(existing?.customDaysCsv.orEmpty(), 1, 7).ifEmpty { listOf(1, 3, 5) }.toSet()
        )
    }
    var startDate by remember { mutableLongStateOf(existing?.startDateEpochDay ?: initialDateEpochDay) }
    var hasEndDate by remember { mutableStateOf(existing?.endDateEpochDay != null) }
    var endDate by remember { mutableLongStateOf(existing?.endDateEpochDay ?: (startDate + 365L)) }
    var maxOccText by remember { mutableStateOf(existing?.maxOccurrences?.toString() ?: "") }
    var reminderEnabled by remember { mutableStateOf(existing?.reminderEnabled ?: isSubscription) }
    var reminderDaysBeforeText by remember { mutableStateOf((existing?.reminderDaysBefore ?: if (isSubscription) 2 else 0).toString()) }
    var reminderHourText by remember { mutableStateOf((existing?.reminderHour ?: 9).toString()) }
    var reminderMinuteText by remember { mutableStateOf((existing?.reminderMinute ?: 0).toString()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }

    val selectedAccount = activeAccounts.firstOrNull { it.id == accountId } ?: activeAccounts.firstOrNull()
    val parsedAmount = MoneyFormatters.parseAmountToCents(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    existing != null && isSubscription -> "Editar suscripción"
                    existing != null -> "Editar programación"
                    isSubscription -> "Nueva suscripción"
                    else -> "Nueva programación"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Marcar como suscripción / membresía", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isSubscription,
                        onCheckedChange = {
                            isSubscription = it
                            if (it) type = TransactionType.EXPENSE
                        },
                    )
                }

                if (!isSubscription) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == TransactionType.EXPENSE,
                            onClick = { type = TransactionType.EXPENSE },
                            label = { Text("Pago / Gasto") },
                        )
                        FilterChip(
                            selected = type == TransactionType.INCOME,
                            onClick = { type = TransactionType.INCOME },
                            label = { Text("Ingreso") },
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isSubscription) "Servicio (ej. Netflix, Spotify, Gym)" else "Concepto (ej. Renta, Nómina, CFE)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (isSubscription) {
                    OutlinedTextField(
                        value = billingCycleLabel,
                        onValueChange = { billingCycleLabel = it },
                        label = { Text("Plan / etiqueta (ej. Plan Familiar, Anual)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = input
                    },
                    label = { Text("Monto (${selectedAccount?.currency ?: baseCurrency})") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Periodo de pago / recurrencia", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RecurrenceFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.labelEs) },
                        )
                    }
                }

                if (frequency in listOf(
                        RecurrenceFrequency.EVERY_N_DAYS,
                        RecurrenceFrequency.EVERY_N_WEEKS,
                        RecurrenceFrequency.EVERY_N_MONTHS,
                    )
                ) {
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) intervalText = it },
                        label = { Text("Cada cuánto (N)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (frequency == RecurrenceFrequency.FIXED_DAY_OF_MONTH) {
                    OutlinedTextField(
                        value = fixedDayText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) fixedDayText = it },
                        label = { Text("Día fijo de pago del mes (1-31)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (frequency == RecurrenceFrequency.MULTI_DAYS_OF_MONTH) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("15,30" to "15 y 30", "1,15" to "1 y 15", "5,20" to "5 y 20", "1,10,20" to "1, 10 y 20").forEach { (csv, lbl) ->
                            FilterChip(selected = customDaysText == csv, onClick = { customDaysText = csv }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() || ch == ',' || ch == ' ' }) customDaysText = it },
                        label = { Text("Días del mes separados por coma (ej. 15,30)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (frequency == RecurrenceFrequency.CUSTOM_WEEKDAYS) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(1 to "L", 2 to "M", 3 to "Mi", 4 to "J", 5 to "V", 6 to "S", 7 to "D").forEach { (iso, lbl) ->
                            val active = iso in selectedWeekdays
                            FilterChip(
                                selected = active,
                                onClick = {
                                    selectedWeekdays = if (active && selectedWeekdays.size > 1) selectedWeekdays - iso else selectedWeekdays + iso
                                },
                                label = { Text(lbl) },
                            )
                        }
                    }
                }

                DateSelectorRow(
                    label = "Fecha de inicio / primer cobro",
                    epochDay = startDate,
                    onDateSelected = { startDate = it },
                )

                Text("Cuenta o tarjeta de cargo", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeAccounts.forEach { acc ->
                        FilterChip(
                            selected = acc.id == accountId,
                            onClick = { accountId = acc.id },
                            label = { Text(acc.name) },
                        )
                    }
                }

                Text("Categoría", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filteredCats.forEach { cat ->
                        FilterChip(
                            selected = cat.id == categoryId,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) },
                        )
                    }
                }

                if (isSubscription) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Tiene periodo de prueba gratis", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = hasTrialEnd, onCheckedChange = { hasTrialEnd = it })
                    }
                    if (hasTrialEnd) {
                        DateSelectorRow(label = "Fin de prueba gratis", epochDay = trialEndDate, onDateSelected = { trialEndDate = it })
                    }
                    Text("Color e icono de suscripción", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MoneyFormatters.swatchColors.forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(swatch))
                                    .border(
                                        width = if (swatch == subColorHex) 2.dp else 0.dp,
                                        color = if (swatch == subColorHex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable { subColorHex = swatch }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("subscriptions", "movie", "bolt", "medical_services", "school", "home", "shopping_bag", "pets").forEach { iconKey ->
                            val selected = subIconName == iconKey
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable { subIconName = iconKey },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(MoneyFormatters.iconForName(iconKey), contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Fecha de fin opcional", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = hasEndDate, onCheckedChange = { hasEndDate = it })
                }
                if (hasEndDate) {
                    DateSelectorRow(label = "Termina el", epochDay = endDate, onDateSelected = { endDate = it })
                }

                OutlinedTextField(
                    value = maxOccText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() }) maxOccText = it },
                    label = { Text("Máximo de repeticiones (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Recordatorio local", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
                if (reminderEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = reminderDaysBeforeText,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) reminderDaysBeforeText = it },
                            label = { Text("Días antes") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = reminderHourText,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) reminderHourText = it },
                            label = { Text("Hora") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f),
                        )
                        OutlinedTextField(
                            value = reminderMinuteText,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) reminderMinuteText = it },
                            label = { Text("Min") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f),
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota (opcional)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && parsedAmount != null && parsedAmount > 0L && selectedAccount != null,
                onClick = {
                    val acc = selectedAccount ?: return@TextButton
                    val cents = parsedAmount ?: return@TextButton
                    val resolvedCustomDays = when (frequency) {
                        RecurrenceFrequency.MULTI_DAYS_OF_MONTH -> customDaysText
                        RecurrenceFrequency.CUSTOM_WEEKDAYS -> selectedWeekdays.sorted().joinToString(",")
                        else -> ""
                    }
                    onSave(
                        (existing ?: ScheduleEntity(
                            title = title.trim(),
                            type = type,
                            baseAmountCents = cents,
                            accountId = acc.id,
                            startDateEpochDay = startDate,
                        )).copy(
                            title = title.trim(),
                            type = type,
                            baseAmountCents = cents,
                            currency = acc.currency,
                            accountId = acc.id,
                            categoryId = categoryId,
                            note = note.trim(),
                            frequency = frequency,
                            interval = (intervalText.toIntOrNull() ?: 1).coerceAtLeast(1),
                            fixedDayOfMonth = if (frequency == RecurrenceFrequency.FIXED_DAY_OF_MONTH) {
                                (fixedDayText.toIntOrNull() ?: 1).coerceIn(1, 31)
                            } else {
                                null
                            },
                            customDaysCsv = resolvedCustomDays,
                            startDateEpochDay = startDate,
                            endDateEpochDay = if (hasEndDate) endDate else null,
                            maxOccurrences = maxOccText.toIntOrNull()?.takeIf { it > 0 },
                            reminderEnabled = reminderEnabled,
                            reminderDaysBefore = (reminderDaysBeforeText.toIntOrNull() ?: 0).coerceAtLeast(0),
                            reminderHour = (reminderHourText.toIntOrNull() ?: 9).coerceIn(0, 23),
                            reminderMinute = (reminderMinuteText.toIntOrNull() ?: 0).coerceIn(0, 59),
                            isSubscription = isSubscription,
                            billingCycleLabel = billingCycleLabel.trim(),
                            subscriptionColorHex = subColorHex,
                            subscriptionIconName = subIconName,
                            trialEndEpochDay = if (isSubscription && hasTrialEnd) trialEndDate else null,
                        )
                    )
                },
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun OccurrenceScopedEditDialog(
    occurrence: ResolvedOccurrence,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (
        scope: OccurrenceEditScope,
        newTitle: String,
        newAmountCents: Long,
        newDate: Long,
        newAccountId: Long,
        newCategoryId: Long?,
        newNote: String,
    ) -> Unit,
) {
    var scope by remember { mutableStateOf(OccurrenceEditScope.THIS_ONLY) }
    var title by remember { mutableStateOf(occurrence.title) }
    var amountText by remember {
        mutableStateOf(String.format(Locale.US, "%.2f", occurrence.targetAmountCents / 100.0))
    }
    var date by remember { mutableLongStateOf(occurrence.effectiveDateEpochDay) }
    var accountId by remember { mutableLongStateOf(occurrence.accountId) }
    val filteredCats = remember(categories, occurrence.type) {
        categories.filter {
            if (occurrence.type == TransactionType.INCOME) it.type == CategoryType.INCOME else it.type == CategoryType.EXPENSE
        }
    }
    var categoryId by remember { mutableStateOf(occurrence.categoryId) }
    var note by remember { mutableStateOf(occurrence.note) }
    val parsedAmount = MoneyFormatters.parseAmountToCents(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar ocurrencia") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader(title = "Alcance del cambio")
                OccurrenceEditScope.entries.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        RadioButton(selected = scope == option, onClick = { scope = option })
                        Text(option.labelEs, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Concepto") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = input
                    },
                    label = { Text("Monto (${occurrence.currency})") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (scope != OccurrenceEditScope.ALL) {
                    DateSelectorRow(
                        label = "Fecha",
                        epochDay = date,
                        onDateSelected = { date = it },
                    )
                }

                Text("Cuenta", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = acc.id == accountId,
                            onClick = { accountId = acc.id },
                            label = { Text(acc.name) },
                        )
                    }
                }

                Text("Categoría", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filteredCats.forEach { cat ->
                        FilterChip(
                            selected = cat.id == categoryId,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) },
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && parsedAmount != null && parsedAmount > 0L,
                onClick = {
                    val cents = parsedAmount ?: return@TextButton
                    onConfirm(scope, title.trim(), cents, date, accountId, categoryId, note.trim())
                },
            ) { Text("Aplicar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
