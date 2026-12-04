package com.budgeddubs.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.budgeddubs.app.data.db.CreditCardEntity
import com.budgeddubs.app.data.db.LoanEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.AccountFlowSummary
import com.budgeddubs.app.domain.LoanCalculator
import com.budgeddubs.app.ui.components.DateSelectorRow
import com.budgeddubs.app.ui.components.EmptyTallerState
import com.budgeddubs.app.ui.components.HelpInfoButton
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.SemanticBadge
import com.budgeddubs.app.ui.components.SemanticTone
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CardsLoansScreen(
    creditCards: List<CreditCardEntity>,
    loans: List<LoanEntity>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity> = emptyList(),
    accountBalances: Map<Long, Long>,
    accountFlows: Map<Long, AccountFlowSummary> = emptyMap(),
    baseCurrency: String,
    onSaveCard: (
        existingAccount: AccountEntity?,
        existingCard: CreditCardEntity?,
        name: String,
        currency: String,
        initialUsedCents: Long,
        creditLimitCents: Long,
        cutoffDay: Int,
        paymentDueDay: Int,
        manualMinimumPaymentCents: Long,
        cardLastFour: String,
        networkLabel: String,
        colorHex: Long,
        iconName: String,
    ) -> Unit,
    onDeleteCard: (CreditCardEntity) -> Unit,
    onPayCard: (fromAccountId: Long, cardAccountId: Long, amountCents: Long, currency: String, dateEpochDay: Long, note: String) -> Unit,
    onSaveLoan: (loan: LoanEntity, createOrUpdateSchedule: Boolean, reminderEnabled: Boolean, reminderDaysBefore: Int) -> Unit,
    onRecordLoanPayment: (loan: LoanEntity, amountCents: Long, dateEpochDay: Long, accountId: Long, note: String) -> Unit,
    onDeleteLoan: (LoanEntity) -> Unit,
    onDrillDownAccount: (Long) -> Unit,
    onOpenGeneralHistory: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val paymentAccounts = remember(accounts) { accounts.filter { it.type != AccountType.CREDIT_CARD && !it.archived } }
    var expandedCardIds by remember { mutableStateOf(emptySet<Long>()) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Tarjetas, 1 = Préstamos
    var showCardEditor by remember { mutableStateOf(false) }
    var editingCardPair by remember { mutableStateOf<Pair<CreditCardEntity, AccountEntity?>?>(null) }
    var payingCardPair by remember { mutableStateOf<Pair<CreditCardEntity, AccountEntity>?>(null) }

    var showLoanEditor by remember { mutableStateOf(false) }
    var editingLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var payingLoan by remember { mutableStateOf<LoanEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Tarjetas y préstamos", style = MaterialTheme.typography.headlineMedium)
                        HelpInfoButton(
                            title = "Tarjetas y préstamos",
                            message = "Puedes agregar tantas tarjetas como necesites, asignarles su color y símbolo propio, ver su historial desplegable individual o consultar el historial general de todos tus movimientos.",
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (selectedTab == 0) {
                                editingCardPair = null
                                showCardEditor = true
                            } else {
                                editingLoan = null
                                showLoanEditor = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (selectedTab == 0) "Tarjeta" else "Préstamo")
                    }
                    OutlinedButton(
                        onClick = onOpenGeneralHistory,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Historial general")
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp)) },
                ) {
                    Text("Tarjetas (${creditCards.size})")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp)) },
                ) {
                    Text("Préstamos (${loans.size})")
                }
            }
        }

        if (selectedTab == 0) {
            if (creditCards.isEmpty()) {
                item {
                    EmptyTallerState(
                        icon = Icons.Rounded.CreditCard,
                        title = "Sin tarjetas registradas",
                        description = "Agrega tu límite, día de corte, día de pago y pago mínimo manual. Las compras acumularán saldo y los pagos saldrán de tu cuenta.",
                    )
                }
            } else {
                items(creditCards, key = { it.id }) { card ->
                    val acc = accountMap[card.accountId]
                    val usedCents = (-(accountBalances[card.accountId] ?: acc?.initialBalanceCents ?: 0L)).coerceAtLeast(0L)
                    val availableCents = (card.creditLimitCents - usedCents).coerceAtLeast(0L)
                    val ratio = if (card.creditLimitCents > 0L) (usedCents.toFloat() / card.creditLimitCents.toFloat()) else 0f
                    val pct = (ratio * 100f).roundToInt()
                    val currency = acc?.currency ?: baseCurrency
                    val nextCutoff = LoanCalculator.nextMonthlyDate(card.cutoffDay)
                    val nextDue = LoanCalculator.nextMonthlyDate(card.paymentDueDay)

                    val (tone, barColor, statusIcon) = when {
                        ratio >= 0.8f -> Triple(SemanticTone.DANGER, style.semantic.danger, Icons.Rounded.ErrorOutline)
                        ratio >= 0.5f -> Triple(SemanticTone.WARNING, style.semantic.warning, Icons.Rounded.WarningAmber)
                        else -> Triple(SemanticTone.POSITIVE, style.semantic.positive, Icons.Rounded.CheckCircle)
                    }

                    TallerCard(onClick = { acc?.let { onDrillDownAccount(it.id) } }) {
                        // Tactile card accent header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(acc?.colorHex ?: 0xFF22428F)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        MoneyFormatters.iconForName(acc?.iconName ?: "credit_card"),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column {
                                    Text(acc?.name ?: "Tarjeta", style = MaterialTheme.typography.titleMedium)
                                    val sub = listOfNotNull(
                                        card.networkLabel.takeIf { it.isNotBlank() },
                                        card.cardLastFour.takeIf { it.isNotBlank() }?.let { "•••• $it" },
                                        currency,
                                    ).joinToString(" · ")
                                    Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            SemanticBadge(text = "Uso $pct%", tone = tone, icon = statusIcon)
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Saldo usado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatters.formatMoney(usedCents, currency, style.showDecimals),
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Disponible", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatters.formatMoney(availableCents, currency, style.showDecimals),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = style.semantic.positive,
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(style.semantic.chartTrack)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(barColor)
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "Corte: ${MoneyFormatters.formatShortDate(nextCutoff.toEpochDay())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Pago: ${MoneyFormatters.formatShortDate(nextDue.toEpochDay())}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "Mín: ${MoneyFormatters.formatMoney(card.manualMinimumPaymentCents, currency, false)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        accountFlows[card.accountId]?.let { flow ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Flujo del periodo: cargos ${MoneyFormatters.formatMoney(flow.outflowCents, currency, false)} · pagos ${MoneyFormatters.formatMoney(flow.inflowCents, currency, false)} (${flow.transactionCount} movs)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        val cardHistory = remember(transactions, card.accountId) {
                            transactions.filter { it.accountId == card.accountId || it.transferToAccountId == card.accountId }
                        }
                        val isExpanded = card.id in expandedCardIds

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    enabled = acc != null && paymentAccounts.isNotEmpty(),
                                    onClick = { acc?.let { payingCardPair = card to it } },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Pagar")
                                }
                                TextButton(
                                    onClick = {
                                        expandedCardIds = if (isExpanded) expandedCardIds - card.id else expandedCardIds + card.id
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text("Historial (${cardHistory.size})")
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingCardPair = card to acc
                                    showCardEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteCard(card) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar",
                                        tint = style.semantic.danger,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (cardHistory.isEmpty()) {
                                    Text(
                                        "Sin movimientos en esta tarjeta todavía.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    cardHistory.take(6).forEach { tx ->
                                        val isPaymentToCard = tx.type == TransactionType.TRANSFER && tx.transferToAccountId == card.accountId
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tx.title.ifBlank { tx.type.labelEs }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                                Text(
                                                    MoneyFormatters.formatMediumDate(tx.dateEpochDay),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = MoneyFormatters.formatMoney(
                                                    cents = if (isPaymentToCard) tx.paidAmountCents else -tx.amountCents,
                                                    currencyCode = tx.currency,
                                                    showDecimals = style.showDecimals,
                                                    showPlusSign = isPaymentToCard,
                                                ),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPaymentToCard) style.semantic.positive else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { acc?.let { onDrillDownAccount(it.id) } }) {
                                            Text("Ver historial completo →")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (loans.isEmpty()) {
                item {
                    EmptyTallerState(
                        icon = Icons.Rounded.AccountBalance,
                        title = "Sin préstamos registrados",
                        description = "Registra monto, tasa opcional, plazo y saldo restante. Budged dubs crea su calendario de pagos como programación.",
                    )
                }
            } else {
                items(loans, key = { it.id }) { loan ->
                    val paidCents = (loan.principalCents - loan.remainingBalanceCents).coerceAtLeast(0L)
                    val ratio = if (loan.principalCents > 0L) (paidCents.toFloat() / loan.principalCents.toFloat()).coerceIn(0f, 1f) else 0f
                    val pct = (ratio * 100f).roundToInt()

                    TallerCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(loan.name, style = MaterialTheme.typography.titleMedium)
                                val rateText = loan.annualInterestRatePercent?.let { " · ${String.format(Locale.US, "%.1f", it)}% anual" } ?: ""
                                Text(
                                    "${loan.lender.ifBlank { "Préstamo personal" }} · ${loan.termMonths} meses$rateText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            SemanticBadge(
                                text = "$pct% pagado",
                                tone = if (loan.remainingBalanceCents == 0L) SemanticTone.POSITIVE else SemanticTone.INFO,
                                icon = Icons.Rounded.CheckCircle,
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Saldo restante", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatters.formatMoney(loan.remainingBalanceCents, loan.currency, style.showDecimals),
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Cuota mensual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatters.formatMoney(loan.monthlyPaymentCents, loan.currency, style.showDecimals),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(style.semantic.chartTrack)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                enabled = loan.remainingBalanceCents > 0L && paymentAccounts.isNotEmpty(),
                                onClick = { payingLoan = loan },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Registrar abono")
                            }
                            Row {
                                IconButton(onClick = {
                                    editingLoan = loan
                                    showLoanEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteLoan(loan) }) {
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

        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showCardEditor) {
        CreditCardEditorDialog(
            existingCard = editingCardPair?.first,
            existingAccount = editingCardPair?.second,
            baseCurrency = baseCurrency,
            onDismiss = { showCardEditor = false },
            onSave = { name, curr, used, limit, cut, due, minPay, last4, net, color, iconName ->
                onSaveCard(editingCardPair?.second, editingCardPair?.first, name, curr, used, limit, cut, due, minPay, last4, net, color, iconName)
                showCardEditor = false
            },
        )
    }

    payingCardPair?.let { (card, cardAcc) ->
        val used = (-(accountBalances[card.accountId] ?: cardAcc.initialBalanceCents)).coerceAtLeast(0L)
        PayCardDialog(
            cardName = cardAcc.name,
            usedCents = used,
            currency = cardAcc.currency,
            paymentAccounts = paymentAccounts,
            onDismiss = { payingCardPair = null },
            onConfirm = { fromAccId, amountCents, dateEpochDay, note ->
                onPayCard(fromAccId, cardAcc.id, amountCents, cardAcc.currency, dateEpochDay, note)
                payingCardPair = null
            },
        )
    }

    if (showLoanEditor) {
        LoanEditorDialog(
            existing = editingLoan,
            paymentAccounts = paymentAccounts,
            categories = categories.filter { it.type == CategoryType.EXPENSE },
            baseCurrency = baseCurrency,
            onDismiss = { showLoanEditor = false },
            onSave = { loan, createSched, remEnabled, remDays ->
                onSaveLoan(loan, createSched, remEnabled, remDays)
                showLoanEditor = false
            },
        )
    }

    payingLoan?.let { loan ->
        PayLoanDialog(
            loan = loan,
            paymentAccounts = paymentAccounts,
            onDismiss = { payingLoan = null },
            onConfirm = { amountCents, dateEpochDay, accId, note ->
                onRecordLoanPayment(loan, amountCents, dateEpochDay, accId, note)
                payingLoan = null
            },
        )
    }
}

@Composable
private fun CreditCardEditorDialog(
    existingCard: CreditCardEntity?,
    existingAccount: AccountEntity?,
    baseCurrency: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        currency: String,
        initialUsedCents: Long,
        creditLimitCents: Long,
        cutoffDay: Int,
        paymentDueDay: Int,
        manualMinimumPaymentCents: Long,
        cardLastFour: String,
        networkLabel: String,
        colorHex: Long,
        iconName: String,
    ) -> Unit,
) {
    var name by remember { mutableStateOf(existingAccount?.name ?: "") }
    var currency by remember { mutableStateOf(existingAccount?.currency ?: baseCurrency) }
    var limitText by remember {
        mutableStateOf(existingCard?.let { String.format(Locale.US, "%.2f", it.creditLimitCents / 100.0) } ?: "")
    }
    var usedText by remember {
        mutableStateOf(existingAccount?.let { String.format(Locale.US, "%.2f", (-it.initialBalanceCents).coerceAtLeast(0L) / 100.0) } ?: "0.00")
    }
    var cutoffText by remember { mutableStateOf((existingCard?.cutoffDay ?: 15).toString()) }
    var dueText by remember { mutableStateOf((existingCard?.paymentDueDay ?: 5).toString()) }
    var minPayText by remember {
        mutableStateOf(existingCard?.let { String.format(Locale.US, "%.2f", it.manualMinimumPaymentCents / 100.0) } ?: "0.00")
    }
    var lastFour by remember { mutableStateOf(existingCard?.cardLastFour ?: "") }
    var network by remember { mutableStateOf(existingCard?.networkLabel ?: "Visa") }
    var colorHex by remember { mutableLongStateOf(existingAccount?.colorHex ?: 0xFF22428F) }
    var iconName by remember { mutableStateOf(existingAccount?.iconName ?: "credit_card") }

    val parsedLimit = MoneyFormatters.parseAmountToCents(limitText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingCard == null) "Nueva tarjeta" else "Editar tarjeta") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (ej. Nu, BBVA Azul)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) limitText = it },
                    label = { Text("Límite de crédito ($currency)") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (existingCard == null) {
                    OutlinedTextField(
                        value = usedText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) usedText = it },
                        label = { Text("Saldo usado inicial ($currency)") },
                        prefix = { Text("$ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cutoffText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) cutoffText = it },
                        label = { Text("Día corte (1-31)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = dueText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) dueText = it },
                        label = { Text("Día pago (1-31)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = minPayText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) minPayText = it },
                    label = { Text("Pago mínimo manual ($currency)") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = network,
                        onValueChange = { network = it },
                        label = { Text("Red (Visa/MC)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lastFour,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) lastFour = it },
                        label = { Text("Últimos 4") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("Moneda", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MoneyFormatters.supportedCurrencies.take(5).forEach { (code, _) ->
                        FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
                    }
                }
                Text("Símbolo de tarjeta", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MoneyFormatters.cardAndAccountSymbols.forEach { (iconKey, _) ->
                        val selected = iconName == iconKey
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) Color(colorHex)
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .clickable { iconName = iconKey },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                MoneyFormatters.iconForName(iconKey),
                                contentDescription = null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Text("Color de tarjeta", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MoneyFormatters.swatchColors.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (swatch == colorHex) 2.dp else 0.dp,
                                    color = if (swatch == colorHex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { colorHex = swatch }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && parsedLimit != null && parsedLimit > 0L,
                onClick = {
                    onSave(
                        name.trim(),
                        currency,
                        MoneyFormatters.parseAmountToCents(usedText) ?: 0L,
                        parsedLimit ?: 0L,
                        (cutoffText.toIntOrNull() ?: 15).coerceIn(1, 31),
                        (dueText.toIntOrNull() ?: 5).coerceIn(1, 31),
                        MoneyFormatters.parseAmountToCents(minPayText) ?: 0L,
                        lastFour,
                        network.trim(),
                        colorHex,
                        iconName,
                    )
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun PayCardDialog(
    cardName: String,
    usedCents: Long,
    currency: String,
    paymentAccounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (fromAccountId: Long, amountCents: Long, dateEpochDay: Long, note: String) -> Unit,
) {
    var fromAccId by remember { mutableLongStateOf(paymentAccounts.firstOrNull()?.id ?: 0L) }
    var amountText by remember { mutableStateOf(String.format(Locale.US, "%.2f", usedCents / 100.0)) }
    var dateEpochDay by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var note by remember { mutableStateOf("Pago a $cardName") }
    val parsed = MoneyFormatters.parseAmountToCents(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pagar $cardName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Cuenta desde la que sale el pago", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    paymentAccounts.forEach { acc ->
                        FilterChip(
                            selected = acc.id == fromAccId,
                            onClick = { fromAccId = acc.id },
                            label = { Text(acc.name) },
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it },
                    label = { Text("Monto a pagar ($currency)") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                DateSelectorRow(label = "Fecha del pago", epochDay = dateEpochDay, onDateSelected = { dateEpochDay = it })
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = fromAccId > 0L && parsed != null && parsed > 0L,
                onClick = { onConfirm(fromAccId, parsed ?: 0L, dateEpochDay, note.trim()) },
            ) { Text("Registrar pago") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun LoanEditorDialog(
    existing: LoanEntity?,
    paymentAccounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    baseCurrency: String,
    onDismiss: () -> Unit,
    onSave: (loan: LoanEntity, createOrUpdateSchedule: Boolean, reminderEnabled: Boolean, reminderDaysBefore: Int) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var lender by remember { mutableStateOf(existing?.lender ?: "") }
    var principalText by remember {
        mutableStateOf(existing?.let { String.format(Locale.US, "%.2f", it.principalCents / 100.0) } ?: "")
    }
    var remainingText by remember {
        mutableStateOf(existing?.let { String.format(Locale.US, "%.2f", it.remainingBalanceCents / 100.0) } ?: "")
    }
    var rateText by remember { mutableStateOf(existing?.annualInterestRatePercent?.toString() ?: "") }
    var termText by remember { mutableStateOf((existing?.termMonths ?: 12).toString()) }
    var monthlyText by remember {
        mutableStateOf(existing?.let { String.format(Locale.US, "%.2f", it.monthlyPaymentCents / 100.0) } ?: "")
    }
    var accountId by remember { mutableLongStateOf(existing?.paymentAccountId ?: paymentAccounts.firstOrNull()?.id ?: 0L) }
    val defaultDebtCat = remember(categories) {
        categories.firstOrNull { it.name.contains("Deuda", ignoreCase = true) || it.name.contains("Préstamo", ignoreCase = true) }?.id
            ?: categories.firstOrNull()?.id
    }
    var categoryId by remember { mutableStateOf(existing?.categoryId ?: defaultDebtCat) }
    var startDate by remember { mutableLongStateOf(existing?.startDateEpochDay ?: LocalDate.now().toEpochDay()) }
    var createSchedule by remember { mutableStateOf(true) }
    var reminderEnabled by remember { mutableStateOf(true) }

    val parsedPrincipal = MoneyFormatters.parseAmountToCents(principalText)
    val parsedTerm = termText.toIntOrNull()?.coerceAtLeast(1) ?: 12
    val suggestedMonthly = remember(parsedPrincipal, rateText, parsedTerm) {
        LoanCalculator.calculateMonthlyPaymentCents(
            principalCents = parsedPrincipal ?: 0L,
            annualInterestRatePercent = rateText.toDoubleOrNull(),
            termMonths = parsedTerm,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo préstamo" else "Editar préstamo") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (ej. Auto, Hipoteca, Personal)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = lender,
                    onValueChange = { lender = it },
                    label = { Text("Acreedor / banco (opcional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) principalText = it },
                    label = { Text("Monto total del préstamo ($baseCurrency)") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) rateText = it },
                        label = { Text("Tasa % anual (opc)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = termText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) termText = it },
                        label = { Text("Plazo (meses)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = monthlyText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) monthlyText = it },
                    label = {
                        Text(
                            if (suggestedMonthly > 0L) "Cuota mensual (sugerida: ${MoneyFormatters.formatMoney(suggestedMonthly, baseCurrency)})"
                            else "Cuota mensual"
                        )
                    },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (existing != null) {
                    OutlinedTextField(
                        value = remainingText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) remainingText = it },
                        label = { Text("Saldo restante ($baseCurrency)") },
                        prefix = { Text("$ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                DateSelectorRow(label = "Primer pago", epochDay = startDate, onDateSelected = { startDate = it })
                Text("Cuenta de pago", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    paymentAccounts.forEach { acc ->
                        FilterChip(selected = acc.id == accountId, onClick = { accountId = acc.id }, label = { Text(acc.name) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Generar calendario en Programados", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = createSchedule, onCheckedChange = { createSchedule = it })
                }
                if (createSchedule) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Recordatorio 2 días antes", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && parsedPrincipal != null && parsedPrincipal > 0L && accountId > 0L,
                onClick = {
                    val principal = parsedPrincipal ?: return@TextButton
                    val monthly = MoneyFormatters.parseAmountToCents(monthlyText)?.takeIf { it > 0L } ?: suggestedMonthly
                    val remaining = if (existing != null) {
                        MoneyFormatters.parseAmountToCents(remainingText) ?: existing.remainingBalanceCents
                    } else {
                        principal
                    }
                    val accCurrency = paymentAccounts.firstOrNull { it.id == accountId }?.currency ?: baseCurrency
                    val entity = (existing ?: LoanEntity(
                        name = name.trim(),
                        principalCents = principal,
                        termMonths = parsedTerm,
                        remainingBalanceCents = remaining,
                        monthlyPaymentCents = monthly,
                        currency = accCurrency,
                        startDateEpochDay = startDate,
                        paymentAccountId = accountId,
                    )).copy(
                        name = name.trim(),
                        lender = lender.trim(),
                        principalCents = principal,
                        annualInterestRatePercent = rateText.toDoubleOrNull(),
                        termMonths = parsedTerm,
                        remainingBalanceCents = remaining,
                        monthlyPaymentCents = monthly,
                        currency = accCurrency,
                        startDateEpochDay = startDate,
                        paymentAccountId = accountId,
                        categoryId = categoryId,
                    )
                    onSave(entity, createSchedule, reminderEnabled, 2)
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun PayLoanDialog(
    loan: LoanEntity,
    paymentAccounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (amountCents: Long, dateEpochDay: Long, accountId: Long, note: String) -> Unit,
) {
    var accId by remember { mutableLongStateOf(loan.paymentAccountId) }
    var amountText by remember {
        mutableStateOf(String.format(Locale.US, "%.2f", minOf(loan.monthlyPaymentCents, loan.remainingBalanceCents) / 100.0))
    }
    var dateEpochDay by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var note by remember { mutableStateOf("Abono a ${loan.name}") }
    val parsed = MoneyFormatters.parseAmountToCents(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar abono: ${loan.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Cuenta de pago", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    paymentAccounts.forEach { acc ->
                        FilterChip(selected = acc.id == accId, onClick = { accId = acc.id }, label = { Text(acc.name) })
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it },
                    label = { Text("Monto del abono (${loan.currency})") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                DateSelectorRow(label = "Fecha de pago", epochDay = dateEpochDay, onDateSelected = { dateEpochDay = it })
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = accId > 0L && parsed != null && parsed > 0L,
                onClick = { onConfirm(parsed ?: 0L, dateEpochDay, accId, note.trim()) },
            ) { Text("Registrar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
