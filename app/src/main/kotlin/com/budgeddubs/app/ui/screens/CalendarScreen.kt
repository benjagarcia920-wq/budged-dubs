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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.CreditCardEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.OccurrenceStatus
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.BalanceCalculator
import com.budgeddubs.app.domain.ResolvedOccurrence
import com.budgeddubs.app.ui.components.CategoryAvatar
import com.budgeddubs.app.ui.components.EmptyTallerState
import com.budgeddubs.app.ui.components.FlexiblePaymentDialog
import com.budgeddubs.app.ui.components.HelpInfoButton
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.SectionHeader
import com.budgeddubs.app.ui.components.SemanticBadge
import com.budgeddubs.app.ui.components.SemanticTone
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

private data class CardCalendarEvent(
    val card: CreditCardEntity,
    val account: AccountEntity?,
    val isCutoff: Boolean, // true = Corte, false = Fecha límite de pago
    val usedCents: Long,
)

@Composable
fun CalendarScreen(
    transactions: List<TransactionEntity>,
    occurrences: List<ResolvedOccurrence>,
    creditCards: List<CreditCardEntity> = emptyList(),
    accountBalances: Map<Long, Long> = emptyMap(),
    dailyProjectedBalances: Map<Long, Long>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    baseCurrency: String,
    onAddForDate: (epochDay: Long, type: TransactionType) -> Unit,
    onOpenCardsLoans: () -> Unit = {},
    onEditTransaction: (TransactionEntity) -> Unit,
    onPayTransaction: (txId: Long, paidCents: Long, dateEpochDay: Long, isPartial: Boolean, settleCustom: Boolean) -> Unit,
    onPayOccurrence: (occ: ResolvedOccurrence, paidCents: Long, paymentDate: Long, isPartial: Boolean, settleCustom: Boolean) -> Unit,
    onSkipOccurrence: (scheduleId: Long, originalDate: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val today = remember { LocalDate.now() }
    val todayEpoch = today.toEpochDay()
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedEpochDay by remember { mutableLongStateOf(todayEpoch) }
    var payingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var payingOcc by remember { mutableStateOf<ResolvedOccurrence?>(null) }

    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val txByDay = remember(transactions) { transactions.groupBy { it.dateEpochDay } }
    val occByDay = remember(occurrences) {
        occurrences
            .filter { it.status != OccurrenceStatus.SKIPPED && it.status != OccurrenceStatus.PAID }
            .groupBy { it.effectiveDateEpochDay }
    }

    // Map card cutoff and payment due dates within visibleMonth
    val cardEventsByDay = remember(creditCards, visibleMonth, accountMap, accountBalances) {
        val map = mutableMapOf<Long, MutableList<CardCalendarEvent>>()
        val monthLen = visibleMonth.lengthOfMonth()
        creditCards.forEach { card ->
            val acc = accountMap[card.accountId]
            val used = (-(accountBalances[card.accountId] ?: acc?.initialBalanceCents ?: 0L)).coerceAtLeast(0L)
            val cutEpoch = visibleMonth.atDay(card.cutoffDay.coerceIn(1, monthLen)).toEpochDay()
            val dueEpoch = visibleMonth.atDay(card.paymentDueDay.coerceIn(1, monthLen)).toEpochDay()
            map.getOrPut(cutEpoch) { mutableListOf() } += CardCalendarEvent(card, acc, isCutoff = true, usedCents = used)
            map.getOrPut(dueEpoch) { mutableListOf() } += CardCalendarEvent(card, acc, isCutoff = false, usedCents = used)
        }
        map
    }

    val selectedDayTransactions = txByDay[selectedEpochDay].orEmpty()
    val selectedDayOccurrences = occByDay[selectedEpochDay].orEmpty()
    val selectedDayCardEvents = cardEventsByDay[selectedEpochDay].orEmpty()
    val selectedDayBalance = dailyProjectedBalances[selectedEpochDay]

    val firstOfMonth = visibleMonth.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val totalDays = visibleMonth.lengthOfMonth()
    val totalCells = ((leadingBlanks + totalDays + 6) / 7) * 7

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing),
    ) {
        // Prominent centered Month & Year display header
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HelpInfoButton(
                        title = "Calendario financiero",
                        message = "Toca cualquier día para abrir su mini-menú con movimientos, cortes/pagos de tarjetas, saldo proyectado y accesos rápidos para registrar gastos, ingresos o traspasos en esa fecha.",
                    )
                    TextButton(onClick = {
                        visibleMonth = YearMonth.from(today)
                        selectedEpochDay = todayEpoch
                    }) {
                        Text("Ir a hoy")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Mes anterior")
                    }
                    Text(
                        text = MoneyFormatters.formatMonthYear(firstOfMonth),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    IconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Mes siguiente")
                    }
                }
            }
        }

        // Monthly grid card
        item {
            TallerCard {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom").forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                val rows = totalCells / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum !in 1..totalDays) {
                                    Box(modifier = Modifier.weight(1f).height(56.dp))
                                } else {
                                    val dayDate = visibleMonth.atDay(dayNum)
                                    val epochDay = dayDate.toEpochDay()
                                    val isSelected = epochDay == selectedEpochDay
                                    val isToday = epochDay == todayEpoch
                                    val dayTxs = txByDay[epochDay].orEmpty()
                                    val dayOccs = occByDay[epochDay].orEmpty()
                                    val dayCards = cardEventsByDay[epochDay].orEmpty()
                                    val hasIncome = dayTxs.any { it.type == TransactionType.INCOME } ||
                                        dayOccs.any { it.type == TransactionType.INCOME }
                                    val hasExpense = dayTxs.any { it.type == TransactionType.EXPENSE } ||
                                        dayOccs.any { it.type == TransactionType.EXPENSE }
                                    val hasOverdue = dayTxs.any { it.status != TransactionStatus.PAID && epochDay < todayEpoch } ||
                                        dayOccs.any { it.isOverdue }
                                    val projected = dailyProjectedBalances[epochDay]

                                    val cellBg = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        projected != null && projected < 0L -> style.semantic.dangerContainer.copy(alpha = 0.35f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                    val textColor = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellBg)
                                            .border(
                                                width = if (isToday && !isSelected) 1.dp else 0.dp,
                                                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .clickable { selectedEpochDay = epochDay }
                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor,
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (hasIncome) {
                                                Box(
                                                    Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else style.semantic.positive)
                                                )
                                            }
                                            if (hasExpense) {
                                                Box(
                                                    Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.tertiary)
                                                )
                                            }
                                            if (dayCards.isNotEmpty()) {
                                                val cardColor = Color(dayCards.first().account?.colorHex ?: 0xFF22428F)
                                                Box(
                                                    Modifier
                                                        .size(5.dp)
                                                        .clip(RoundedCornerShape(1.5.dp))
                                                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else cardColor)
                                                )
                                            }
                                            if (hasOverdue) {
                                                Box(
                                                    Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(style.semantic.danger)
                                                )
                                            }
                                        }

                                        if (projected != null) {
                                            Text(
                                                text = compactCentsLabel(projected),
                                                fontSize = 9.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                                    projected < 0L -> style.semantic.danger
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        } else {
                                            Spacer(Modifier.height(10.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Selected Date Mini-Menu & Projected Summary Tray
        item {
            TallerCard(
                containerColor = if (selectedDayBalance != null && selectedDayBalance < 0L) {
                    style.semantic.dangerContainer.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = MoneyFormatters.formatMediumDate(selectedEpochDay),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (selectedDayBalance != null) {
                            Text(
                                text = "Proyectado: ${MoneyFormatters.formatMoney(selectedDayBalance, baseCurrency, style.showDecimals)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selectedDayBalance < 0L) style.semantic.danger else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    val totalEvents = selectedDayCardEvents.size + selectedDayOccurrences.size + selectedDayTransactions.size
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Text(
                            text = "$totalEvents evento(s)",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                if (selectedDayBalance != null && selectedDayBalance < 0L) {
                    Spacer(Modifier.height(8.dp))
                    SemanticBadge(
                        text = "Faltante proyectado de ${MoneyFormatters.formatMoney(abs(selectedDayBalance), baseCurrency)}",
                        tone = SemanticTone.DANGER,
                        icon = Icons.Rounded.WarningAmber,
                    )
                }

                // Contextual mini-menu actions for the chosen date
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AssistChip(
                        onClick = { onAddForDate(selectedEpochDay, TransactionType.EXPENSE) },
                        label = { Text("+ Gasto") },
                        leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    AssistChip(
                        onClick = { onAddForDate(selectedEpochDay, TransactionType.INCOME) },
                        label = { Text("+ Ingreso") },
                        leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    AssistChip(
                        onClick = { onAddForDate(selectedEpochDay, TransactionType.TRANSFER) },
                        label = { Text("Traspaso") },
                        leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                    if (selectedDayCardEvents.isNotEmpty()) {
                        AssistChip(
                            onClick = onOpenCardsLoans,
                            label = { Text("Ver tarjetas") },
                            leadingIcon = { Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        )
                    }
                }
            }
        }

        // Card cutoff & payment due events on the selected day
        if (selectedDayCardEvents.isNotEmpty()) {
            item { SectionHeader(title = "Tarjetas en esta fecha") }
            items(selectedDayCardEvents, key = { "card_${it.card.id}_${it.isCutoff}" }) { ev ->
                val accColor = ev.account?.colorHex ?: 0xFF22428F
                val accIcon = ev.account?.iconName ?: "credit_card"
                val currency = ev.account?.currency ?: baseCurrency
                TallerCard(onClick = onOpenCardsLoans) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryAvatar(iconName = accIcon, colorHex = accColor, sizeDp = 38)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (ev.isCutoff) "Corte · ${ev.account?.name ?: "Tarjeta"}" else "Fecha límite de pago · ${ev.account?.name ?: "Tarjeta"}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Saldo actual: ${MoneyFormatters.formatMoney(ev.usedCents, currency, style.showDecimals)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        SemanticBadge(
                            text = if (ev.isCutoff) "Corte" else "Pago",
                            tone = if (ev.isCutoff) SemanticTone.INFO else SemanticTone.WARNING,
                            icon = Icons.Rounded.CreditCard,
                        )
                    }
                }
            }
        }

        if (selectedDayCardEvents.isEmpty() && selectedDayOccurrences.isEmpty() && selectedDayTransactions.isEmpty()) {
            item {
                EmptyTallerState(
                    icon = Icons.Rounded.Event,
                    title = "Día libre",
                    description = "Sin movimientos, pagos ni cortes en esta fecha.",
                )
            }
        }

        if (selectedDayOccurrences.isNotEmpty()) {
            item { SectionHeader(title = "Programados") }
            items(selectedDayOccurrences, key = { "occ_${it.schedule.id}_${it.originalDateEpochDay}" }) { occ ->
                val cat = occ.categoryId?.let { categoryMap[it] }
                val acc = accountMap[occ.accountId]
                TallerCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryAvatar(
                            iconName = cat?.iconName ?: acc?.iconName ?: "category",
                            colorHex = cat?.colorHex ?: acc?.colorHex ?: 0xFF1B6B5A,
                            sizeDp = 38,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(occ.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                acc?.name ?: "Cuenta",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = MoneyFormatters.formatMoney(
                                cents = if (occ.type == TransactionType.EXPENSE) -occ.remainingAmountCents else occ.remainingAmountCents,
                                currencyCode = occ.currency,
                                showDecimals = style.showDecimals,
                                showCodeWhenForeign = baseCurrency,
                                showPlusSign = occ.type == TransactionType.INCOME,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (occ.type == TransactionType.INCOME) style.semantic.positive else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SemanticBadge(
                            text = if (occ.isOverdue) "Vencido" else "Programado",
                            tone = if (occ.isOverdue) SemanticTone.DANGER else SemanticTone.INFO,
                            icon = if (occ.isOverdue) Icons.Rounded.ErrorOutline else Icons.Rounded.Schedule,
                        )
                        Row {
                            TextButton(onClick = { payingOcc = occ }) { Text("Pagar") }
                            TextButton(onClick = { onSkipOccurrence(occ.schedule.id, occ.originalDateEpochDay) }) { Text("Saltar") }
                        }
                    }
                }
            }
        }

        if (selectedDayTransactions.isNotEmpty()) {
            item { SectionHeader(title = "Movimientos") }
            items(selectedDayTransactions, key = { "tx_${it.id}" }) { tx ->
                val cat = tx.categoryId?.let { categoryMap[it] }
                val acc = accountMap[tx.accountId]
                TallerCard(onClick = { onEditTransaction(tx) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CategoryAvatar(
                            iconName = cat?.iconName ?: acc?.iconName ?: "category",
                            colorHex = cat?.colorHex ?: acc?.colorHex ?: 0xFF2F6F8F,
                            sizeDp = 38,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title.ifBlank { cat?.name ?: tx.type.labelEs }, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${acc?.name ?: "Cuenta"} · ${tx.status.labelEs}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = MoneyFormatters.formatMoney(
                                cents = if (tx.type == TransactionType.EXPENSE) -tx.amountCents else tx.amountCents,
                                currencyCode = tx.currency,
                                showDecimals = style.showDecimals,
                                showCodeWhenForeign = baseCurrency,
                                showPlusSign = tx.type == TransactionType.INCOME,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (tx.type == TransactionType.INCOME) style.semantic.positive else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (tx.status != TransactionStatus.PAID) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { payingTx = tx }) { Text("Marcar pagado") }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    payingTx?.let { tx ->
        FlexiblePaymentDialog(
            title = tx.title.ifBlank { tx.type.labelEs },
            expectedRemainingCents = BalanceCalculator.remainingUnpaidCents(tx),
            currency = tx.currency,
            onDismiss = { payingTx = null },
            onConfirm = { paidCents, dateEpochDay, isPartial, settleCustom ->
                onPayTransaction(tx.id, paidCents, dateEpochDay, isPartial, settleCustom)
                payingTx = null
            },
        )
    }

    payingOcc?.let { occ ->
        FlexiblePaymentDialog(
            title = occ.title,
            expectedRemainingCents = occ.remainingAmountCents,
            currency = occ.currency,
            onDismiss = { payingOcc = null },
            onConfirm = { paidCents, dateEpochDay, isPartial, settleCustom ->
                onPayOccurrence(occ, paidCents, dateEpochDay, isPartial, settleCustom)
                payingOcc = null
            },
        )
    }
}

private fun compactCentsLabel(cents: Long): String {
    val units = cents / 100.0
    val absUnits = abs(units)
    val sign = if (cents < 0) "-" else ""
    return when {
        absUnits >= 1_000_000 -> String.format(MoneyFormatters.localeEsMx, "%s%.1fM", sign, absUnits / 1_000_000.0)
        absUnits >= 1_000 -> String.format(MoneyFormatters.localeEsMx, "%s%.1fk", sign, absUnits / 1_000.0)
        else -> String.format(MoneyFormatters.localeEsMx, "%s%.0f", sign, absUnits)
    }
}
