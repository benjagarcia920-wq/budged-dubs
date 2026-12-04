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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.db.BudgetEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.model.BudgetPeriod
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.domain.BudgetProgressItem
import com.budgeddubs.app.ui.components.BudgetProgressBarRow
import com.budgeddubs.app.ui.components.EmptyTallerState
import com.budgeddubs.app.ui.components.HelpInfoButton
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import java.util.Locale

@Composable
fun BudgetsScreen(
    budgetItems: List<BudgetProgressItem>,
    narrativeEs: String,
    categories: List<CategoryEntity>,
    baseCurrency: String,
    onSaveBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit,
    onDrillDownCategory: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    var showEditor by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Presupuestos", style = MaterialTheme.typography.headlineMedium)
                    HelpInfoButton(
                        title = "Presupuestos",
                        message = narrativeEs.ifBlank { "Define límites mensuales o anuales por categoría y toca cualquiera para ver sus movimientos." },
                    )
                }
                OutlinedButton(
                    onClick = {
                        editingBudget = null
                        showEditor = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Nuevo")
                }
            }
        }

        if (budgetItems.isEmpty()) {
            item {
                EmptyTallerState(
                    icon = Icons.Rounded.PieChart,
                    title = "Sin presupuestos configurados",
                    description = "Define límites mensuales o anuales por categoría para ver barras de progreso con semáforo.",
                )
            }
        } else {
            items(budgetItems, key = { it.budget.id }) { item ->
                TallerCard(onClick = { onDrillDownCategory(item.budget.categoryId) }) {
                    BudgetProgressBarRow(item = item)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${item.budget.period.labelEs} · " + if (item.remainingCents >= 0L) {
                                "Restan ${MoneyFormatters.formatMoney(item.remainingCents, item.budget.currency, style.showDecimals)}"
                            } else {
                                "Excedido por ${MoneyFormatters.formatMoney(-item.remainingCents, item.budget.currency, style.showDecimals)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.remainingCents < 0L) style.semantic.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            IconButton(onClick = {
                                editingBudget = item.budget
                                showEditor = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteBudget(item.budget) }) {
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

    if (showEditor) {
        BudgetEditorDialog(
            existing = editingBudget,
            categories = categories.filter { it.type == CategoryType.EXPENSE },
            baseCurrency = baseCurrency,
            onDismiss = { showEditor = false },
            onSave = {
                onSaveBudget(it)
                showEditor = false
            },
        )
    }
}

@Composable
private fun BudgetEditorDialog(
    existing: BudgetEntity?,
    categories: List<CategoryEntity>,
    baseCurrency: String,
    onDismiss: () -> Unit,
    onSave: (BudgetEntity) -> Unit,
) {
    var selectedCategoryId by remember {
        mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id ?: 0L)
    }
    var period by remember { mutableStateOf(existing?.period ?: BudgetPeriod.MONTHLY) }
    var amountText by remember {
        mutableStateOf(existing?.let { String.format(Locale.US, "%.2f", it.limitAmountCents / 100.0) } ?: "")
    }
    val parsed = MoneyFormatters.parseAmountToCents(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo presupuesto" else "Editar presupuesto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Categoría de gasto", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = cat.id == selectedCategoryId,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                        )
                    }
                }

                Text("Periodo", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BudgetPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.labelEs) },
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = input
                    },
                    label = { Text("Límite ($baseCurrency)") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedCategoryId > 0L && parsed != null && parsed > 0L,
                onClick = {
                    val cents = parsed ?: return@TextButton
                    onSave(
                        (existing ?: BudgetEntity(
                            categoryId = selectedCategoryId,
                            period = period,
                            limitAmountCents = cents,
                            currency = baseCurrency,
                        )).copy(
                            categoryId = selectedCategoryId,
                            period = period,
                            limitAmountCents = cents,
                            currency = baseCurrency,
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
