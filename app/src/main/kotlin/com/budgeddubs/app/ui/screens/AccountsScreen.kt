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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.ui.components.CategoryAvatar
import com.budgeddubs.app.ui.components.EmptyTallerState
import com.budgeddubs.app.ui.components.HelpInfoButton
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.SectionHeader
import com.budgeddubs.app.ui.components.SemanticBadge
import com.budgeddubs.app.ui.components.SemanticTone
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import java.util.Locale

@Composable
fun AccountsScreen(
    accounts: List<AccountEntity>,
    accountBalances: Map<Long, Long>,
    projectedAccountBalances: Map<Long, Long>,
    totalSpendableBaseCents: Long,
    totalNetWorthBaseCents: Long,
    baseCurrency: String,
    categories: List<CategoryEntity>,
    onSaveAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onAccountClick: (Long) -> Unit,
    onStartTransfer: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val style = LocalTallerStyle.current
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showCategoryManager by remember { mutableStateOf(false) }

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
                    Text("Cuentas", style = MaterialTheme.typography.headlineMedium)
                    HelpInfoButton(
                        title = "Cuentas y traspasos",
                        message = "Administra tus cuentas de Efectivo, Débito, Ahorro o Crédito, realiza traspasos entre ellas y marca cuáles cuentan como gastables para \"Seguro para gastar hoy\".",
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            editingAccount = null
                            showAccountDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Nueva")
                    }
                    OutlinedButton(
                        onClick = onStartTransfer,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Traspaso")
                    }
                    OutlinedButton(
                        onClick = { showCategoryManager = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Categorías")
                    }
                }
            }
        }

        // Summary hero card
        item {
            TallerCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                Text(
                    text = "Disponible gastable ($baseCurrency)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = MoneyFormatters.formatMoney(totalSpendableBaseCents, baseCurrency, style.showDecimals),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Patrimonio neto total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = MoneyFormatters.formatMoney(totalNetWorthBaseCents, baseCurrency, style.showDecimals),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (accounts.isEmpty()) {
            item {
                EmptyTallerState(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Sin cuentas registradas",
                    description = "Agrega tu efectivo, cuenta de cheques, ahorro o tarjeta para comenzar.",
                )
            }
        } else {
            items(accounts, key = { it.id }) { account ->
                val actualCents = accountBalances[account.id] ?: account.initialBalanceCents
                val projectedCents = projectedAccountBalances[account.id] ?: actualCents
                val delta = projectedCents - actualCents

                TallerCard(onClick = { onAccountClick(account.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            CategoryAvatar(iconName = account.iconName, colorHex = account.colorHex, sizeDp = 42)
                            Column {
                                Text(account.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${account.type.labelEs} · ${account.currency}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                editingAccount = account
                                showAccountDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar cuenta", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column {
                            Text(
                                text = "Saldo actual",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = MoneyFormatters.formatMoney(actualCents, account.currency, style.showDecimals),
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (actualCents < 0) style.semantic.danger else MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Proyectado (fin de periodo)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = MoneyFormatters.formatMoney(projectedCents, account.currency, style.showDecimals),
                                style = MaterialTheme.typography.titleMedium,
                                color = when {
                                    projectedCents < 0 -> style.semantic.danger
                                    delta >= 0 -> style.semantic.positive
                                    else -> style.semantic.warning
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SemanticBadge(
                            text = if (account.isSpendable) "Gastable" else "Excluida de gastable",
                            tone = if (account.isSpendable) SemanticTone.POSITIVE else SemanticTone.NEUTRAL,
                            icon = if (account.isSpendable) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        )
                        if (delta != 0L) {
                            SemanticBadge(
                                text = "Flujo ${MoneyFormatters.formatMoney(delta, account.currency, false, showPlusSign = true)}",
                                tone = if (delta > 0) SemanticTone.INFO else SemanticTone.WARNING,
                                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            existing = editingAccount,
            defaultCurrency = baseCurrency,
            onDismiss = { showAccountDialog = false },
            onSave = {
                onSaveAccount(it)
                showAccountDialog = false
            },
            onDelete = editingAccount?.let { acc ->
                {
                    onDeleteAccount(acc)
                    showAccountDialog = false
                }
            },
        )
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            categories = categories,
            onDismiss = { showCategoryManager = false },
            onSave = onSaveCategory,
            onDelete = onDeleteCategory,
        )
    }
}

@Composable
private fun AccountEditorDialog(
    existing: AccountEntity?,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (AccountEntity) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: AccountType.CHECKING) }
    var currency by remember { mutableStateOf(existing?.currency ?: defaultCurrency) }
    var initialText by remember {
        mutableStateOf(
            existing?.let { String.format(Locale.US, "%.2f", it.initialBalanceCents / 100.0) } ?: "0.00"
        )
    }
    var isSpendable by remember { mutableStateOf(existing?.isSpendable ?: type.defaultSpendable) }
    var colorHex by remember { mutableLongStateOf(existing?.colorHex ?: 0xFF1B6B5A) }
    var iconName by remember { mutableStateOf(existing?.iconName ?: "account_balance_wallet") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nueva cuenta" else "Editar cuenta") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Tipo de cuenta", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AccountType.entries.forEach { accType ->
                        FilterChip(
                            selected = type == accType,
                            onClick = {
                                type = accType
                                if (existing == null) {
                                    isSpendable = accType.defaultSpendable
                                    iconName = when (accType) {
                                        AccountType.CASH -> "payments"
                                        AccountType.CHECKING -> "account_balance"
                                        AccountType.SAVINGS -> "savings"
                                        AccountType.CREDIT_CARD -> "credit_card"
                                        AccountType.OTHER -> "account_balance_wallet"
                                    }
                                }
                            },
                            label = { Text(accType.labelEs) },
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la cuenta") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Moneda", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MoneyFormatters.supportedCurrencies.forEach { (code, _) ->
                        FilterChip(
                            selected = currency == code,
                            onClick = { currency = code },
                            label = { Text(code) },
                        )
                    }
                }

                OutlinedTextField(
                    value = initialText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) {
                            initialText = input
                        }
                    },
                    label = {
                        Text(
                            if (type == AccountType.CREDIT_CARD) "Saldo inicial (negativo si hay deuda)"
                            else "Saldo inicial ($currency)"
                        )
                    },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cuenta gastable", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Incluir su saldo en \"Seguro para gastar hoy\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = isSpendable, onCheckedChange = { isSpendable = it })
                }

                Text("Símbolo", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MoneyFormatters.cardAndAccountSymbols.forEach { (iconKey, _) ->
                        val selected = iconName == iconKey
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color(colorHex).copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) Color(colorHex) else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { iconName = iconKey },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MoneyFormatters.iconForName(iconKey),
                                contentDescription = null,
                                tint = if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Text("Color identificador", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MoneyFormatters.swatchColors.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (swatch == colorHex) 2.5.dp else 0.dp,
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
                enabled = name.isNotBlank(),
                onClick = {
                    val amountVal = initialText.toDoubleOrNull() ?: 0.0
                    val cents = kotlin.math.round(amountVal * 100.0).toLong()
                    onSave(
                        (existing ?: AccountEntity(name = name.trim(), type = type)).copy(
                            name = name.trim(),
                            type = type,
                            currency = currency,
                            initialBalanceCents = cents,
                            isSpendable = isSpendable,
                            colorHex = colorHex,
                            iconName = iconName,
                        )
                    )
                },
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Eliminar", color = LocalTallerStyle.current.semantic.danger)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}

@Composable
private fun CategoryManagerDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (CategoryEntity) -> Unit,
    onDelete: (CategoryEntity) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(CategoryType.EXPENSE) }
    var selectedIcon by remember { mutableStateOf("category") }
    var selectedColor by remember { mutableLongStateOf(0xFF1B6B5A) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Categorías locales") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader(title = "Agregar nueva")
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de categoría") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryType.entries.forEach { catType ->
                        FilterChip(
                            selected = type == catType,
                            onClick = { type = catType },
                            label = { Text(catType.labelEs) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MoneyFormatters.availableIcons.forEach { (iconKey, _) ->
                        val selected = selectedIcon == iconKey
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .clickable { selectedIcon = iconKey },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MoneyFormatters.iconForName(iconKey),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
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
                                    width = if (swatch == selectedColor) 2.dp else 0.dp,
                                    color = if (swatch == selectedColor) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { selectedColor = swatch }
                        )
                    }
                }
                OutlinedButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSave(
                            CategoryEntity(
                                name = name.trim(),
                                iconName = selectedIcon,
                                colorHex = selectedColor,
                                type = type,
                            )
                        )
                        name = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Añadir categoría")
                }

                Spacer(Modifier.height(4.dp))
                SectionHeader(title = "Existentes (${categories.size})")
                categories.forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            CategoryAvatar(iconName = cat.iconName, colorHex = cat.colorHex, sizeDp = 32)
                            Column {
                                Text(cat.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(cat.type.labelEs, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDelete(cat) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Listo") }
        },
    )
}
