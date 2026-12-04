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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.BalanceCalculator
import com.budgeddubs.app.ui.components.CategoryAvatar
import com.budgeddubs.app.ui.components.EmptyTallerState
import com.budgeddubs.app.ui.components.FlexiblePaymentDialog
import com.budgeddubs.app.ui.components.HelpInfoButton
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.SemanticBadge
import com.budgeddubs.app.ui.components.SemanticTone
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import java.time.LocalDate

data class TransactionFilters(
    val accountId: Long? = null,
    val categoryId: Long? = null,
    val status: TransactionStatus? = null,
    val period: PeriodFilter = PeriodFilter.ALL_TIME,
    val query: String = "",
)

@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    baseCurrency: String,
    filters: TransactionFilters,
    onFiltersChange: (TransactionFilters) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onPayTransaction: (txId: Long, paidCents: Long, dateEpochDay: Long, isPartial: Boolean, settleCustom: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    val today = remember { LocalDate.now().toEpochDay() }
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var payingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val filtered = remember(transactions, filters, today) {
        val now = LocalDate.ofEpochDay(today)
        val (startDay, endDay) = when (filters.period) {
            PeriodFilter.THIS_MONTH -> now.withDayOfMonth(1).toEpochDay() to now.withDayOfMonth(now.lengthOfMonth()).toEpochDay()
            PeriodFilter.LAST_MONTH -> {
                val prev = now.minusMonths(1)
                prev.withDayOfMonth(1).toEpochDay() to prev.withDayOfMonth(prev.lengthOfMonth()).toEpochDay()
            }
            PeriodFilter.LAST_90_DAYS -> now.minusDays(90).toEpochDay() to now.plusDays(365).toEpochDay()
            PeriodFilter.THIS_YEAR -> now.withDayOfYear(1).toEpochDay() to now.withDayOfYear(now.lengthOfYear()).toEpochDay()
            PeriodFilter.ALL_TIME -> Long.MIN_VALUE to Long.MAX_VALUE
        }
        transactions.filter { tx ->
            (filters.accountId == null || tx.accountId == filters.accountId || tx.transferToAccountId == filters.accountId) &&
                (filters.categoryId == null || tx.categoryId == filters.categoryId) &&
                (filters.status == null || tx.status == filters.status) &&
                (tx.dateEpochDay in startDay..endDay) &&
                (filters.query.isBlank() ||
                    tx.title.contains(filters.query, ignoreCase = true) ||
                    tx.note.contains(filters.query, ignoreCase = true) ||
                    (categoryMap[tx.categoryId]?.name?.contains(filters.query, ignoreCase = true) == true))
        }
    }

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
                Text("Movimientos (${filtered.size})", style = MaterialTheme.typography.headlineMedium)
                HelpInfoButton(
                    title = "Historial general",
                    message = "Consulta, busca y filtra todos tus gastos, ingresos y traspasos por cuenta, tarjeta, categoría, periodo o estado. Al editar o eliminar un registro, los saldos y proyecciones se recalculan al instante.",
                )
            }
        }

        // Search box
        item {
            OutlinedTextField(
                value = filters.query,
                onValueChange = { onFiltersChange(filters.copy(query = it)) },
                placeholder = { Text("Buscar por concepto, nota o categoría...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Filters row 1: Period & Status
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PeriodFilter.entries.forEach { period ->
                        FilterChip(
                            selected = filters.period == period,
                            onClick = { onFiltersChange(filters.copy(period = period)) },
                            label = { Text(period.labelEs) },
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = filters.status == null,
                        onClick = { onFiltersChange(filters.copy(status = null)) },
                        label = { Text("Todos los estados") },
                    )
                    TransactionStatus.entries.forEach { st ->
                        FilterChip(
                            selected = filters.status == st,
                            onClick = { onFiltersChange(filters.copy(status = if (filters.status == st) null else st)) },
                            label = { Text(st.labelEs) },
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = filters.accountId == null,
                        onClick = { onFiltersChange(filters.copy(accountId = null)) },
                        label = { Text("Todas las cuentas") },
                    )
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = filters.accountId == acc.id,
                            onClick = {
                                onFiltersChange(filters.copy(accountId = if (filters.accountId == acc.id) null else acc.id))
                            },
                            label = { Text(acc.name) },
                        )
                    }
                }
                if (filters.categoryId != null) {
                    val activeCat = categoryMap[filters.categoryId]
                    if (activeCat != null) {
                        FilterChip(
                            selected = true,
                            onClick = { onFiltersChange(filters.copy(categoryId = null)) },
                            label = { Text("Categoría: ${activeCat.name} ×") },
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyTallerState(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "Sin movimientos con estos filtros",
                    description = "Usa el botón + para registrar un gasto o ingreso en máximo 3 toques.",
                )
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                val account = accountMap[tx.accountId]
                val category = tx.categoryId?.let { categoryMap[it] }
                val isOverdue = tx.status != TransactionStatus.PAID && tx.dateEpochDay < today
                val daysLate = (today - tx.dateEpochDay).coerceAtLeast(0L)
                val remaining = BalanceCalculator.remainingUnpaidCents(tx)

                TallerCard(
                    onClick = { onEditTransaction(tx) },
                    containerColor = if (isOverdue) {
                        style.semantic.dangerContainer.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (category != null) {
                            CategoryAvatar(iconName = category.iconName, colorHex = category.colorHex, sizeDp = 40)
                        } else {
                            CategoryAvatar(
                                iconName = if (tx.type == TransactionType.TRANSFER) "account_balance" else "category",
                                colorHex = account?.colorHex ?: 0xFF2F6F8F,
                                sizeDp = 40,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title.ifBlank { category?.name ?: tx.type.labelEs },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = buildString {
                                    append(account?.name ?: "Cuenta")
                                    if (tx.type == TransactionType.TRANSFER) {
                                        val dest = accountMap[tx.transferToAccountId]?.name
                                        if (dest != null) append(" → $dest")
                                    } else if (category != null) {
                                        append(" · ${category.name}")
                                    }
                                    append(" · ${MoneyFormatters.formatMediumDate(tx.dateEpochDay)}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (tx.note.isNotBlank()) {
                                Text(
                                    text = tx.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            val displayCents = when (tx.type) {
                                TransactionType.EXPENSE -> -(if (tx.status == TransactionStatus.PAID) tx.paidAmountCents else tx.amountCents)
                                TransactionType.INCOME -> if (tx.status == TransactionStatus.PAID) tx.paidAmountCents else tx.amountCents
                                TransactionType.TRANSFER -> tx.paidAmountCents
                            }
                            Text(
                                text = MoneyFormatters.formatMoney(
                                    cents = displayCents,
                                    currencyCode = tx.currency,
                                    showDecimals = style.showDecimals,
                                    showCodeWhenForeign = baseCurrency,
                                    showPlusSign = tx.type == TransactionType.INCOME,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = when (tx.type) {
                                    TransactionType.INCOME -> style.semantic.positive
                                    TransactionType.EXPENSE -> MaterialTheme.colorScheme.onSurface
                                    TransactionType.TRANSFER -> style.semantic.info
                                },
                            )
                            if (tx.status == TransactionStatus.PARTIAL) {
                                Text(
                                    text = "Falta ${MoneyFormatters.formatMoney(remaining, tx.currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.semantic.warning,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            when {
                                isOverdue -> SemanticBadge(
                                    text = "Vencido hace $daysLate d",
                                    tone = SemanticTone.DANGER,
                                    icon = Icons.Rounded.ErrorOutline,
                                )
                                tx.status == TransactionStatus.PAID -> SemanticBadge(
                                    text = tx.actualPaymentDateEpochDay?.takeIf { it != tx.dateEpochDay }?.let {
                                        "Pagado el ${MoneyFormatters.formatShortDate(it)}"
                                    } ?: "Pagado",
                                    tone = SemanticTone.POSITIVE,
                                    icon = Icons.Rounded.CheckCircle,
                                )
                                tx.status == TransactionStatus.PARTIAL -> SemanticBadge(
                                    text = "Pago parcial",
                                    tone = SemanticTone.WARNING,
                                    icon = Icons.Rounded.Payments,
                                )
                                else -> SemanticBadge(
                                    text = "Pendiente",
                                    tone = SemanticTone.INFO,
                                    icon = Icons.Rounded.Schedule,
                                )
                            }
                            if (tx.type == TransactionType.TRANSFER) {
                                SemanticBadge(
                                    text = "Traspaso",
                                    tone = SemanticTone.NEUTRAL,
                                    icon = Icons.Rounded.SwapHoriz,
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (tx.status != TransactionStatus.PAID) {
                                TextButton(onClick = { payingTx = tx }) {
                                    Text("Pagar")
                                }
                            }
                            IconButton(onClick = { onEditTransaction(tx) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deletingTx = tx }) {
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

        item { Spacer(Modifier.height(84.dp)) }
    }

    payingTx?.let { tx ->
        val remaining = BalanceCalculator.remainingUnpaidCents(tx)
        FlexiblePaymentDialog(
            title = tx.title.ifBlank { tx.type.labelEs },
            expectedRemainingCents = remaining,
            currency = tx.currency,
            onDismiss = { payingTx = null },
            onConfirm = { paidCents, dateEpochDay, isPartial, settleCustom ->
                onPayTransaction(tx.id, paidCents, dateEpochDay, isPartial, settleCustom)
                payingTx = null
            },
        )
    }

    deletingTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { deletingTx = null },
            title = { Text("Eliminar movimiento") },
            text = { Text("¿Eliminar \"${tx.title.ifBlank { tx.type.labelEs }}\"? Se recalcularán todos los saldos y proyecciones.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTransaction(tx.id)
                    deletingTx = null
                }) {
                    Text("Eliminar", color = style.semantic.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTx = null }) { Text("Cancelar") }
            },
        )
    }
}
