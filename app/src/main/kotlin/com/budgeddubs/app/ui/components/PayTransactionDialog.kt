package com.budgeddubs.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale

/**
 * Dialog for paying any pending transaction or scheduled occurrence:
 * - Choose ANY actual payment date (different from scheduled)
 * - Choose ANY real paid amount (different from expected)
 * - Support partial payments ("Pago parcial") or full settlement with custom real amount!
 */
@Composable
fun FlexiblePaymentDialog(
    title: String,
    expectedRemainingCents: Long,
    currency: String,
    defaultDateEpochDay: Long = LocalDate.now().toEpochDay(),
    onDismiss: () -> Unit,
    onConfirm: (paidAmountCents: Long, paymentDateEpochDay: Long, isPartial: Boolean, settleWithCustomAmount: Boolean) -> Unit,
) {
    var amountText by remember {
        mutableStateOf(String.format(Locale.US, "%.2f", expectedRemainingCents / 100.0))
    }
    var paymentDate by remember { mutableLongStateOf(defaultDateEpochDay) }
    var isPartial by remember { mutableStateOf(false) }

    val parsedCents = MoneyFormatters.parseAmountToCents(amountText)
    val autoPartial = parsedCents != null && parsedCents > 0L && parsedCents < expectedRemainingCents

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar pago") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "$title · Restante esperado: ${MoneyFormatters.formatMoney(expectedRemainingCents, currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountText = input
                        }
                    },
                    label = { Text("Monto real pagado ($currency)") },
                    prefix = { Text("$ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                DateSelectorRow(
                    label = "Fecha real de pago",
                    epochDay = paymentDate,
                    onDateSelected = { paymentDate = it },
                )

                if (autoPartial) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = isPartial,
                            onCheckedChange = { isPartial = it },
                        )
                        Column {
                            Text("Mantener diferencia como pago parcial", style = MaterialTheme.typography.bodyMedium)
                            val diff = (expectedRemainingCents - parsedCents).coerceAtLeast(0L)
                            Text(
                                text = if (isPartial) {
                                    "Quedarán ${MoneyFormatters.formatMoney(diff, currency)} pendientes"
                                } else {
                                    "Se liquidará completo por este monto real"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsedCents != null && parsedCents > 0L,
                onClick = {
                    val cents = parsedCents ?: return@TextButton
                    onConfirm(cents, paymentDate, autoPartial && isPartial, !(autoPartial && isPartial))
                },
            ) {
                Text(if (autoPartial && isPartial) "Registrar abono" else "Marcar pagado")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
