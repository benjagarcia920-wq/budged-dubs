package com.budgeddubs.app.domain

import com.budgeddubs.app.data.db.BankImportRuleEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToLong

data class ParsedBankCsvRow(
    val dateEpochDay: Long,
    val description: String,
    val amountCents: Long,
    val type: TransactionType,
    val matchedCategoryId: Long?,
    val matchedRuleKeyword: String?,
)

/**
 * Fase 7 opcional: Importador de CSV bancario 100% local mediante reglas de palabras clave
 * (sin IA en la nube y sin acceso a internet).
 * Soporta formatos comunes de bancos mexicanos (BBVA, Nu, Santander, Banamex, Banorte, genérico):
 * - Separador coma (,) o punto y coma (;)
 * - Columna única de monto (+/-) o columnas separadas Cargo / Abono
 * - Fechas YYYY-MM-DD, DD/MM/YYYY, DD-MM-YYYY
 */
object BankCsvImporter {

    private val dateFormats = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("yyyy/MM/dd"),
    )

    fun parseCsv(
        rawCsv: String,
        rules: List<BankImportRuleEntity>,
        defaultExpenseCategoryId: Long?,
        defaultIncomeCategoryId: Long?,
    ): List<ParsedBankCsvRow> {
        val cleanText = rawCsv.removePrefix("\uFEFF")
        val lines = cleanText.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        if (lines.size < 2) return emptyList()

        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        val headers = splitCsvLine(lines.first(), delimiter).map { it.lowercase().trim() }

        val dateIdx = headers.indexOfFirst { it.contains("fecha") || it.contains("date") }.takeIf { it >= 0 } ?: 0
        val descIdx = headers.indexOfFirst {
            it.contains("concepto") || it.contains("descrip") || it.contains("comercio") || it.contains("detalle") || it.contains("memo")
        }.takeIf { it >= 0 } ?: 1
        val cargoIdx = headers.indexOfFirst { it.contains("cargo") || it.contains("retiro") || it.contains("debito") || it.contains("débito") }
        val abonoIdx = headers.indexOfFirst { it.contains("abono") || it.contains("deposito") || it.contains("depósito") || it.contains("credito") || it.contains("crédito") }
        val amountIdx = headers.indexOfFirst {
            it.contains("monto") || it.contains("importe") || it.contains("amount") || it.contains("valor")
        }.takeIf { it >= 0 } ?: 2

        val activeRules = rules.filter { it.enabled && it.keyword.isNotBlank() }
        val results = mutableListOf<ParsedBankCsvRow>()

        for (line in lines.drop(1)) {
            val cols = splitCsvLine(line, delimiter)
            if (cols.size <= maxOf(dateIdx, descIdx)) continue

            val parsedDate = parseDate(cols[dateIdx]) ?: continue
            val desc = cols[descIdx].trim().ifBlank { "Movimiento bancario" }

            val (amountCents, inferredType) = if (cargoIdx >= 0 && abonoIdx >= 0 && cols.size > maxOf(cargoIdx, abonoIdx)) {
                val cargo = parseMoneyValue(cols[cargoIdx])
                val abono = parseMoneyValue(cols[abonoIdx])
                when {
                    cargo != null && abs(cargo) > 0.0 -> (abs(cargo) * 100.0).roundToLong() to TransactionType.EXPENSE
                    abono != null && abs(abono) > 0.0 -> (abs(abono) * 100.0).roundToLong() to TransactionType.INCOME
                    else -> continue
                }
            } else {
                if (cols.size <= amountIdx) continue
                val value = parseMoneyValue(cols[amountIdx]) ?: continue
                if (value == 0.0) continue
                val type = if (value < 0.0) TransactionType.EXPENSE else TransactionType.INCOME
                (abs(value) * 100.0).roundToLong() to type
            }

            val matchedRule = activeRules.firstOrNull { rule ->
                desc.contains(rule.keyword, ignoreCase = true)
            }
            val finalType = matchedRule?.transactionType ?: inferredType
            val catId = matchedRule?.categoryId ?: when (finalType) {
                TransactionType.INCOME -> defaultIncomeCategoryId
                else -> defaultExpenseCategoryId
            }

            results += ParsedBankCsvRow(
                dateEpochDay = parsedDate.toEpochDay(),
                description = desc,
                amountCents = amountCents,
                type = finalType,
                matchedCategoryId = catId,
                matchedRuleKeyword = matchedRule?.keyword,
            )
        }
        return results
    }

    fun toTransactions(
        rows: List<ParsedBankCsvRow>,
        accountId: Long,
        currency: String,
    ): List<TransactionEntity> = rows.map { row ->
        TransactionEntity(
            title = row.description,
            amountCents = row.amountCents,
            paidAmountCents = row.amountCents,
            currency = currency,
            type = row.type,
            dateEpochDay = row.dateEpochDay,
            accountId = accountId,
            categoryId = row.matchedCategoryId,
            note = row.matchedRuleKeyword?.let { "Importado CSV · regla: $it" } ?: "Importado CSV local",
            status = TransactionStatus.PAID,
            actualPaymentDateEpochDay = row.dateEpochDay,
        )
    }

    private fun parseDate(raw: String): LocalDate? {
        val cleaned = raw.trim().take(10)
        for (fmt in dateFormats) {
            runCatching { return LocalDate.parse(cleaned, fmt) }
        }
        return null
    }

    private fun parseMoneyValue(raw: String): Double? {
        val cleaned = raw.trim()
            .replace("$", "")
            .replace("MXN", "", ignoreCase = true)
            .replace("USD", "", ignoreCase = true)
            .replace(" ", "")
            .replace(",", "")
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()
    }

    internal fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    result += current.toString().trim()
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result += current.toString().trim()
        return result
    }
}
