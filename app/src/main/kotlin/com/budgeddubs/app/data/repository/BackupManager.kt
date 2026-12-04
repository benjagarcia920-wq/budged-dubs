package com.budgeddubs.app.data.repository

import androidx.room.withTransaction
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.AppSettingsEntity
import com.budgeddubs.app.data.db.BankImportRuleEntity
import com.budgeddubs.app.data.db.BudgedDubsDatabase
import com.budgeddubs.app.data.db.BudgetEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.CreditCardEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.LoanEntity
import com.budgeddubs.app.data.db.ScheduleEntity
import com.budgeddubs.app.data.db.ScheduleOccurrenceEntity
import com.budgeddubs.app.data.db.TransactionEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.Locale

enum class ImportMode {
    REPLACE,
    MERGE,
}

@Serializable
data class FullBackupPayload(
    val schemaVersion: Int = 1,
    val appName: String = "Budged dubs",
    val exportedAtEpochMillis: Long = System.currentTimeMillis(),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val schedules: List<ScheduleEntity> = emptyList(),
    val occurrences: List<ScheduleOccurrenceEntity> = emptyList(),
    val creditCards: List<CreditCardEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val exchangeRates: List<ExchangeRateEntity> = emptyList(),
    val bankImportRules: List<BankImportRuleEntity> = emptyList(),
    val settings: AppSettingsEntity = AppSettingsEntity(),
)

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: FullBackupPayload): String = json.encodeToString(payload)

    fun decode(rawJson: String): FullBackupPayload = json.decodeFromString(rawJson)

    fun buildTransactionsCsv(
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
    ): String {
        val accMap = accounts.associateBy { it.id }
        val catMap = categories.associateBy { it.id }
        val sb = StringBuilder()
        // UTF-8 BOM for clean accent display in Excel
        sb.append('\uFEFF')
        sb.appendLine("Fecha,Concepto,Tipo,Monto,Pagado,Moneda,Cuenta,Categoria,Estado,FechaPagoReal,Nota")
        for (tx in transactions.sortedByDescending { it.dateEpochDay }) {
            val cols = listOf(
                LocalDate.ofEpochDay(tx.dateEpochDay).toString(),
                tx.title,
                tx.type.labelEs,
                String.format(Locale.US, "%.2f", tx.amountCents / 100.0),
                String.format(Locale.US, "%.2f", tx.paidAmountCents / 100.0),
                tx.currency,
                accMap[tx.accountId]?.name ?: "",
                tx.categoryId?.let { catMap[it]?.name } ?: "",
                tx.status.labelEs,
                tx.actualPaymentDateEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: "",
                tx.note,
            )
            sb.appendLine(cols.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}

class BackupManager(private val db: BudgedDubsDatabase) {

    suspend fun exportJsonSnapshot(nowMillis: Long = System.currentTimeMillis()): String {
        val payload = db.withTransaction {
            val currentSettings = (db.appSettingsDao().getSettings() ?: AppSettingsEntity())
                .copy(lastBackupEpochMillis = nowMillis)
            db.appSettingsDao().upsert(currentSettings)

            FullBackupPayload(
                schemaVersion = 1,
                exportedAtEpochMillis = nowMillis,
                accounts = db.accountDao().getAll(),
                categories = db.categoryDao().getAll(),
                transactions = db.transactionDao().getAll(),
                schedules = db.scheduleDao().getAll(),
                occurrences = db.scheduleOccurrenceDao().getAll(),
                creditCards = db.creditCardDao().getAll(),
                loans = db.loanDao().getAll(),
                budgets = db.budgetDao().getAll(),
                exchangeRates = db.exchangeRateDao().getAll(),
                bankImportRules = db.bankImportRuleDao().getAll(),
                settings = currentSettings,
            )
        }
        return BackupSerializer.encode(payload)
    }

    suspend fun exportTransactionsCsv(): String = db.withTransaction {
        BackupSerializer.buildTransactionsCsv(
            transactions = db.transactionDao().getAll(),
            accounts = db.accountDao().getAll(),
            categories = db.categoryDao().getAll(),
        )
    }

    suspend fun importJsonSnapshot(rawJson: String, mode: ImportMode): Result<FullBackupPayload> = runCatching {
        val payload = BackupSerializer.decode(rawJson)
        db.withTransaction {
            if (mode == ImportMode.REPLACE) {
                // Delete children before parents to honor foreign keys cleanly
                db.scheduleOccurrenceDao().deleteAll()
                db.transactionDao().deleteAll()
                db.creditCardDao().deleteAll()
                db.loanDao().deleteAll()
                db.budgetDao().deleteAll()
                db.scheduleDao().deleteAll()
                db.exchangeRateDao().deleteAll()
                db.bankImportRuleDao().deleteAll()
                db.categoryDao().deleteAll()
                db.accountDao().deleteAll()

                db.accountDao().upsertAll(payload.accounts)
                db.categoryDao().upsertAll(payload.categories)
                db.scheduleDao().upsertAll(payload.schedules)
                db.scheduleOccurrenceDao().upsertAll(payload.occurrences)
                db.transactionDao().upsertAll(payload.transactions)
                db.creditCardDao().upsertAll(payload.creditCards)
                db.loanDao().upsertAll(payload.loans)
                db.budgetDao().upsertAll(payload.budgets)
                db.exchangeRateDao().upsertAll(payload.exchangeRates)
                db.bankImportRuleDao().upsertAll(payload.bankImportRules)
                db.appSettingsDao().upsert(payload.settings.copy(id = 1))
            } else {
                // MERGE: preserve existing data and insert/update incoming rows cleanly
                db.accountDao().upsertAll(payload.accounts)
                db.categoryDao().upsertAll(payload.categories)
                db.scheduleDao().upsertAll(payload.schedules)
                db.scheduleOccurrenceDao().upsertAll(payload.occurrences)
                db.transactionDao().upsertAll(payload.transactions)
                db.creditCardDao().upsertAll(payload.creditCards)
                db.loanDao().upsertAll(payload.loans)
                db.budgetDao().upsertAll(payload.budgets)
                db.exchangeRateDao().upsertAll(payload.exchangeRates)
                db.bankImportRuleDao().upsertAll(payload.bankImportRules)
            }
        }
        payload
    }
}
