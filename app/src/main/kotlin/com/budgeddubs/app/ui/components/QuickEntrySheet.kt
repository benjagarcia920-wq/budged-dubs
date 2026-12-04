package com.budgeddubs.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import java.time.LocalDate

/**
 * Registro rápido: monto, categoría y cuenta en máximo 3 toques.
 * Fecha = hoy por defecto (editable a cualquier fecha pasada, hoy o futura).
 * También funciona para editar cualquier movimiento existente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEntrySheet(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    baseCurrency: String,
    initialDateEpochDay: Long = LocalDate.now().toEpochDay(),
    initialType: TransactionType = TransactionType.EXPENSE,
    editingTransaction: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeAccounts = remember(accounts) { accounts.filter { !it.archived }.ifEmpty { accounts } }

    var type by remember { mutableStateOf(editingTransaction?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(
            editingTransaction?.let { String.format(java.util.Locale.US, "%.2f", it.amountCents / 100.0) } ?: ""
        )
    }
    var title by remember { mutableStateOf(editingTransaction?.title ?: "") }
    var note by remember { mutableStateOf(editingTransaction?.note ?: "") }
    var selectedAccountId by remember {
        mutableLongStateOf(
            editingTransaction?.accountId ?: activeAccounts.firstOrNull()?.id ?: 0L
        )
    }
    var transferToAccountId by remember {
        mutableLongStateOf(
            editingTransaction?.transferToAccountId
                ?: activeAccounts.firstOrNull { it.id != selectedAccountId }?.id
                ?: activeAccounts.firstOrNull()?.id
                ?: 0L
        )
    }

    val filteredCategories = remember(categories, type) {
        when (type) {
            TransactionType.EXPENSE -> categories.filter { it.type == CategoryType.EXPENSE }
            TransactionType.INCOME -> categories.filter { it.type == CategoryType.INCOME }
            TransactionType.TRANSFER -> emptyList()
        }
    }

    var selectedCategoryId by remember(type) {
        mutableStateOf(
            if (editingTransaction != null && editingTransaction.type == type) {
                editingTransaction.categoryId ?: filteredCategories.firstOrNull()?.id
            } else {
                filteredCategories.firstOrNull()?.id
            }
        )
    }

    var dateEpochDay by remember { mutableLongStateOf(editingTransaction?.dateEpochDay ?: initialDateEpochDay) }
    var status by remember {
        mutableStateOf(
            editingTransaction?.status
                ?: if (dateEpochDay > LocalDate.now().toEpochDay()) TransactionStatus.PENDING else TransactionStatus.PAID
        )
    }
    var showExtras by remember { mutableStateOf(editingTransaction != null) }

    val selectedAccount = activeAccounts.firstOrNull { it.id == selectedAccountId } ?: activeAccounts.firstOrNull()
    val parsedCents = MoneyFormatters.parseAmountToCents(amountText)
    val canSave = parsedCents != null && parsedCents > 0L && selectedAccount != null &&
        (type != TransactionType.TRANSFER || transferToAccountId != selectedAccount.id)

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
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingTransaction == null) "Registro rápido" else "Editar movimiento",
                    style = MaterialTheme.typography.headlineSmall,
                )
                FilterChip(
                    selected = status == TransactionStatus.PAID,
                    onClick = {
                        status = if (status == TransactionStatus.PAID) TransactionStatus.PENDING else TransactionStatus.PAID
                    },
                    label = { Text(if (status == TransactionStatus.PAID) "Pagado" else "Pendiente") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (status == TransactionStatus.PAID) Icons.Rounded.Check else Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }

            // Type selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    TransactionType.EXPENSE to Pair("Gasto", Icons.Rounded.ArrowUpward),
                    TransactionType.INCOME to Pair("Ingreso", Icons.Rounded.ArrowDownward),
                    TransactionType.TRANSFER to Pair("Traspaso", Icons.Rounded.SwapHoriz),
                )
                options.forEachIndexed { index, (txType, meta) ->
                    SegmentedButton(
                        selected = type == txType,
                        onClick = { type = txType },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        icon = { Icon(meta.second, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    ) {
                        Text(meta.first, maxLines = 1)
                    }
                }
            }

            // Step 1: Monto + quick add pills
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = input
                    }
                },
                label = { Text("1. Monto (${selectedAccount?.currency ?: baseCurrency})") },
                prefix = { Text("$ ", style = MaterialTheme.typography.headlineSmall) },
                textStyle = MaterialTheme.typography.headlineMedium,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(50, 100, 200, 500, 1000).forEach { quick ->
                    Surface(
                        onClick = {
                            val current = amountText.toDoubleOrNull() ?: 0.0
                            amountText = String.format(java.util.Locale.US, "%.2f", current + quick)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = "+$$quick",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Step 2: Categoría (1 tap)
            if (type != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "2. Categoría",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        filteredCategories.forEach { cat ->
                            val selected = cat.id == selectedCategoryId
                            val accent = Color(cat.colorHex)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) accent.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.surfaceContainer
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 0.dp,
                                        color = if (selected) accent else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { selectedCategoryId = cat.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = MoneyFormatters.iconForName(cat.iconName),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }

            // Step 3: Cuenta (1 tap)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (type == TransactionType.TRANSFER) "2. Cuenta origen" else "3. Cuenta",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    activeAccounts.forEach { acc ->
                        val selected = acc.id == selectedAccountId
                        FilterChip(
                            selected = selected,
                            onClick = { selectedAccountId = acc.id },
                            label = { Text("${acc.name} · ${acc.type.labelEs}") },
                            leadingIcon = {
                                Icon(
                                    imageVector = MoneyFormatters.iconForName(acc.iconName),
                                    contentDescription = null,
                                    tint = Color(acc.colorHex),
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
            }

            if (type == TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "3. Cuenta destino",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        activeAccounts.filter { it.id != selectedAccountId }.forEach { acc ->
                            FilterChip(
                                selected = acc.id == transferToAccountId,
                                onClick = { transferToAccountId = acc.id },
                                label = { Text("${acc.name} · ${acc.type.labelEs}") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = MoneyFormatters.iconForName(acc.iconName),
                                        contentDescription = null,
                                        tint = Color(acc.colorHex),
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            // Date (Today default, editable to any past/present/future date)
            DateSelectorRow(
                label = "Fecha",
                epochDay = dateEpochDay,
                onDateSelected = { newDay ->
                    dateEpochDay = newDay
                    if (editingTransaction == null) {
                        status = if (newDay > LocalDate.now().toEpochDay()) TransactionStatus.PENDING else TransactionStatus.PAID
                    }
                },
            )

            // Optional details toggle
            if (!showExtras) {
                Surface(
                    onClick = { showExtras = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = "+ Agregar concepto o nota opcional",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            } else {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Concepto / comercio (opcional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota (opcional)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = {
                    val cents = parsedCents ?: return@Button
                    val account = selectedAccount ?: return@Button
                    val catName = filteredCategories.firstOrNull { it.id == selectedCategoryId }?.name
                    val resolvedTitle = title.trim().ifBlank {
                        when (type) {
                            TransactionType.TRANSFER -> {
                                val target = activeAccounts.firstOrNull { it.id == transferToAccountId }?.name ?: "cuenta"
                                "Traspaso a $target"
                            }
                            else -> catName ?: type.labelEs
                        }
                    }
                    val actualPaidCents = when (status) {
                        TransactionStatus.PAID -> cents
                        TransactionStatus.PARTIAL -> editingTransaction?.paidAmountCents ?: 0L
                        TransactionStatus.PENDING -> 0L
                    }
                    onSave(
                        (editingTransaction ?: TransactionEntity(
                            amountCents = cents,
                            type = type,
                            dateEpochDay = dateEpochDay,
                            accountId = account.id,
                        )).copy(
                            title = resolvedTitle,
                            amountCents = cents,
                            paidAmountCents = actualPaidCents,
                            currency = account.currency,
                            type = type,
                            dateEpochDay = dateEpochDay,
                            accountId = account.id,
                            transferToAccountId = if (type == TransactionType.TRANSFER) transferToAccountId else null,
                            categoryId = if (type == TransactionType.TRANSFER) null else selectedCategoryId,
                            note = note.trim(),
                            status = status,
                            actualPaymentDateEpochDay = if (status == TransactionStatus.PAID) dateEpochDay else null,
                        )
                    )
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = if (editingTransaction == null) "Guardar movimiento" else "Actualizar movimiento",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
