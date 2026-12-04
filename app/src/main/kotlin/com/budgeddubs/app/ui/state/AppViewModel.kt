package com.budgeddubs.app.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.AppSettingsEntity
import com.budgeddubs.app.data.db.BankImportRuleEntity
import com.budgeddubs.app.data.db.BudgetEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.CreditCardEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.LoanEntity
import com.budgeddubs.app.data.db.ScheduleEntity
import com.budgeddubs.app.data.db.ScheduleOccurrenceEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.OccurrenceEditScope
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.data.network.ExchangeRateNetworkClient
import com.budgeddubs.app.data.repository.BackupManager
import com.budgeddubs.app.data.repository.FinanceRepository
import com.budgeddubs.app.data.repository.ImportMode
import com.budgeddubs.app.domain.AnalyticsEngine
import com.budgeddubs.app.domain.BalanceCalculator
import com.budgeddubs.app.domain.BankCsvImporter
import com.budgeddubs.app.domain.CurrencyConverter
import com.budgeddubs.app.domain.DashboardAnalytics
import com.budgeddubs.app.domain.ParsedBankCsvRow
import com.budgeddubs.app.domain.ProjectionSnapshot
import com.budgeddubs.app.domain.RecurrenceEngine
import com.budgeddubs.app.domain.ResolvedOccurrence
import com.budgeddubs.app.domain.SafeToSpendEngine
import com.budgeddubs.app.notifications.ReminderScheduler
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AppUiState(
    val isLoading: Boolean = true,
    val selectedPeriod: PeriodFilter = PeriodFilter.THIS_MONTH,
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val schedules: List<ScheduleEntity> = emptyList(),
    val occurrences: List<ResolvedOccurrence> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val creditCards: List<CreditCardEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val exchangeRates: List<ExchangeRateEntity> = emptyList(),
    val bankImportRules: List<BankImportRuleEntity> = emptyList(),
    val accountBalances: Map<Long, Long> = emptyMap(),
    val projectedAccountBalances: Map<Long, Long> = emptyMap(),
    val dailyProjectedBalances: Map<Long, Long> = emptyMap(),
    val projection: ProjectionSnapshot? = null,
    val analytics: DashboardAnalytics? = null,
    val totalSpendableBaseCents: Long = 0L,
    val totalNetWorthBaseCents: Long = 0L,
    val statusMessage: String? = null,
)

private data class CoreRecords(
    val settings: AppSettingsEntity,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val rates: List<ExchangeRateEntity>,
)

private data class SecondaryRecords(
    val schedules: List<ScheduleEntity>,
    val overrides: List<ScheduleOccurrenceEntity>,
    val budgets: List<BudgetEntity>,
    val creditCards: List<CreditCardEntity>,
    val loans: List<LoanEntity>,
)

class AppViewModel(
    val repository: FinanceRepository,
    private val appContext: Context,
) : ViewModel() {

    private val selectedPeriodFlow = MutableStateFlow(PeriodFilter.THIS_MONTH)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val backupManager = BackupManager(repository.db)

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    private val coreFlow = combine(
        repository.settings,
        repository.accounts,
        repository.categories,
        repository.transactions,
        repository.exchangeRates,
    ) { settings, accounts, categories, transactions, rates ->
        CoreRecords(settings, accounts, categories, transactions, rates)
    }

    private val secondaryFlow = combine(
        repository.schedules,
        repository.occurrences,
        repository.budgets,
        repository.creditCards,
        repository.loans,
    ) { schedules, overrides, budgets, cards, loans ->
        SecondaryRecords(schedules, overrides, budgets, cards, loans)
    }

    val uiState: StateFlow<AppUiState> = combine(
        coreFlow,
        secondaryFlow,
        repository.bankImportRules,
        selectedPeriodFlow,
        statusMessageFlow,
    ) { core, secondary, rules, period, statusMsg ->
        val todayDate = LocalDate.now()
        val today = todayDate.toEpochDay()
        val resolvedOccurrences = RecurrenceEngine.resolveOccurrences(
            schedules = secondary.schedules,
            overrides = secondary.overrides,
            rangeStartEpochDay = today - 90L,
            rangeEndEpochDay = today + 180L,
            todayEpochDay = today,
            includeSkipped = true,
        )

        val balances = BalanceCalculator.computeAccountBalances(
            accounts = core.accounts,
            transactions = core.transactions,
            rates = core.rates,
            baseCurrency = core.settings.baseCurrency,
        )
        val projection = SafeToSpendEngine.calculate(
            accounts = core.accounts,
            transactions = core.transactions,
            occurrences = resolvedOccurrences,
            rates = core.rates,
            baseCurrency = core.settings.baseCurrency,
            todayEpochDay = today,
            showDecimals = core.settings.showDecimals,
        )
        val analytics = AnalyticsEngine.compute(
            period = period,
            accounts = core.accounts,
            categories = core.categories,
            transactions = core.transactions,
            budgets = secondary.budgets,
            rates = core.rates,
            baseCurrency = core.settings.baseCurrency,
            today = todayDate,
            showDecimals = core.settings.showDecimals,
        )
        val totalSpendable = projection.safeToSpend.availableBaseCents
        val totalNetWorth = core.accounts
            .filter { !it.archived }
            .sumOf { acc ->
                CurrencyConverter.convertCents(
                    amountCents = balances[acc.id] ?: acc.initialBalanceCents,
                    fromCurrency = acc.currency,
                    toCurrency = core.settings.baseCurrency,
                    rates = core.rates,
                    baseCurrency = core.settings.baseCurrency,
                )
            }

        AppUiState(
            isLoading = false,
            selectedPeriod = period,
            settings = core.settings,
            accounts = core.accounts,
            categories = core.categories,
            transactions = core.transactions,
            schedules = secondary.schedules,
            occurrences = resolvedOccurrences,
            budgets = secondary.budgets,
            creditCards = secondary.creditCards,
            loans = secondary.loans,
            exchangeRates = core.rates,
            bankImportRules = rules,
            accountBalances = balances,
            projectedAccountBalances = projection.projectedAccountBalances,
            dailyProjectedBalances = projection.dailySpendableBalances,
            projection = projection,
            analytics = analytics,
            totalSpendableBaseCents = totalSpendable,
            totalNetWorthBaseCents = totalNetWorth,
            statusMessage = statusMsg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState(),
    )

    fun selectPeriod(period: PeriodFilter) {
        selectedPeriodFlow.value = period
    }

    fun saveAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.saveAccount(account)
            WidgetUpdater.refreshAll(appContext)
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            WidgetUpdater.refreshAll(appContext)
        }
    }

    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch { repository.saveCategory(category) }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch { repository.deleteCategory(category) }
    }

    fun saveTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.saveTransaction(transaction)
            WidgetUpdater.refreshAll(appContext)
        }
    }

    fun saveBatchTransactions(transactions: List<TransactionEntity>) {
        viewModelScope.launch {
            transactions.forEach { repository.saveTransaction(it) }
            statusMessageFlow.value = "Se programaron ${transactions.size} movimientos en tu calendario."
            WidgetUpdater.refreshAll(appContext)
        }
    }

    fun deleteTransaction(transactionId: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(transactionId)
            WidgetUpdater.refreshAll(appContext)
        }
    }

    fun payStandaloneTransaction(
        txId: Long,
        paidCents: Long,
        dateEpochDay: Long,
        isPartial: Boolean,
        settleCustom: Boolean,
    ) {
        viewModelScope.launch {
            repository.payStandaloneTransaction(txId, paidCents, dateEpochDay, isPartial, settleCustom)
            WidgetUpdater.refreshAll(appContext)
        }
    }

    fun saveSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            val id = repository.saveSchedule(schedule)
            WidgetUpdater.refreshAll(appContext)
            if (schedule.reminderEnabled) {
                val today = LocalDate.now().toEpochDay()
                val nextDate = RecurrenceEngine.generateOccurrenceDates(
                    schedule.copy(id = id),
                    today + 90L,
                ).firstOrNull { it >= today }
                if (nextDate != null) {
                    ReminderScheduler.scheduleNextSpecificReminder(
                        context = appContext,
                        scheduleId = id,
                        dueDateEpochDay = nextDate,
                        daysBefore = schedule.reminderDaysBefore,
                        hour = schedule.reminderHour,
                        minute = schedule.reminderMinute,
                    )
                }
            }
        }
    }

    fun deleteSchedule(scheduleId: Long) {
        viewModelScope.launch { repository.deleteSchedule(scheduleId) }
    }

    fun payOccurrence(
        occ: ResolvedOccurrence,
        paidCents: Long,
        paymentDate: Long,
        isPartial: Boolean,
        settleCustom: Boolean,
    ) {
        viewModelScope.launch {
            repository.payOccurrence(
                schedule = occ.schedule,
                originalDateEpochDay = occ.originalDateEpochDay,
                effectiveDateEpochDay = occ.effectiveDateEpochDay,
                targetAmountCents = occ.targetAmountCents,
                paidAmountCents = paidCents,
                paymentDateEpochDay = paymentDate,
                accountId = occ.accountId,
                categoryId = occ.categoryId,
                title = occ.title,
                note = occ.note,
                isPartial = isPartial,
                settleWithCustomAmount = settleCustom,
            )
        }
    }

    fun skipOccurrence(scheduleId: Long, originalDate: Long) {
        viewModelScope.launch { repository.skipOccurrence(scheduleId, originalDate) }
    }

    fun moveOccurrence(scheduleId: Long, originalDate: Long, newDate: Long) {
        viewModelScope.launch { repository.moveOccurrence(scheduleId, originalDate, newDate) }
    }

    fun editOccurrenceWithScope(
        occ: ResolvedOccurrence,
        scope: OccurrenceEditScope,
        newTitle: String,
        newAmountCents: Long,
        newDate: Long,
        newAccountId: Long,
        newCategoryId: Long?,
        newNote: String,
    ) {
        viewModelScope.launch {
            repository.editOccurrenceWithScope(
                schedule = occ.schedule,
                originalDateEpochDay = occ.originalDateEpochDay,
                scope = scope,
                newTitle = newTitle,
                newAmountCents = newAmountCents,
                newEffectiveDateEpochDay = newDate,
                newAccountId = newAccountId,
                newCategoryId = newCategoryId,
                newNote = newNote,
            )
        }
    }

    fun saveBudget(budget: BudgetEntity) {
        viewModelScope.launch { repository.saveBudget(budget) }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch { repository.deleteBudget(budget) }
    }

    fun saveCreditCardWithAccount(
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
        iconName: String = "credit_card",
    ) {
        viewModelScope.launch {
            repository.saveCreditCardWithAccount(
                existingAccount = existingAccount,
                existingCard = existingCard,
                name = name,
                currency = currency,
                initialUsedCents = initialUsedCents,
                creditLimitCents = creditLimitCents,
                cutoffDay = cutoffDay,
                paymentDueDay = paymentDueDay,
                manualMinimumPaymentCents = manualMinimumPaymentCents,
                cardLastFour = cardLastFour,
                networkLabel = networkLabel,
                colorHex = colorHex,
                iconName = iconName,
            )
            WidgetUpdater.refreshAll(appContext)
        }
    }

    fun deleteCreditCard(card: CreditCardEntity) {
        viewModelScope.launch { repository.deleteCreditCard(card) }
    }

    fun payCreditCard(
        fromAccountId: Long,
        cardAccountId: Long,
        amountCents: Long,
        currency: String,
        paymentDateEpochDay: Long,
        note: String,
    ) {
        viewModelScope.launch {
            repository.payCreditCard(fromAccountId, cardAccountId, amountCents, currency, paymentDateEpochDay, note)
        }
    }

    fun saveLoanWithSchedule(
        loan: LoanEntity,
        createOrUpdateSchedule: Boolean,
        reminderEnabled: Boolean,
        reminderDaysBefore: Int,
    ) {
        viewModelScope.launch {
            repository.saveLoanWithSchedule(loan, createOrUpdateSchedule, reminderEnabled, reminderDaysBefore)
        }
    }

    fun recordLoanPayment(
        loan: LoanEntity,
        amountCents: Long,
        paymentDateEpochDay: Long,
        accountId: Long,
        note: String,
    ) {
        viewModelScope.launch {
            repository.recordLoanPayment(loan, amountCents, paymentDateEpochDay, accountId, note)
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch { repository.deleteLoan(loan) }
    }

    fun saveExchangeRate(rate: ExchangeRateEntity) {
        viewModelScope.launch { repository.saveExchangeRate(rate) }
    }

    fun deleteExchangeRate(rate: ExchangeRateEntity) {
        viewModelScope.launch { repository.deleteExchangeRate(rate) }
    }

    fun saveBankImportRule(rule: BankImportRuleEntity) {
        viewModelScope.launch { repository.saveBankImportRule(rule) }
    }

    fun deleteBankImportRule(rule: BankImportRuleEntity) {
        viewModelScope.launch { repository.deleteBankImportRule(rule) }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun refreshOnlineRates() {
        viewModelScope.launch {
            val current = uiState.value
            val settings = current.settings
            if (!settings.onlineRatesEnabled) {
                statusMessageFlow.value = "Activa primero la opción de tipos de cambio por internet."
                return@launch
            }
            val wantedCurrencies = (
                MoneyFormatters.supportedCurrencies.map { it.first } +
                    current.accounts.map { it.currency }
                ).toSet()
            val now = System.currentTimeMillis()
            val result = ExchangeRateNetworkClient.fetchRatesForBase(
                baseCurrency = settings.baseCurrency,
                targetCurrencies = wantedCurrencies,
                onlineRatesEnabled = settings.onlineRatesEnabled,
                nowMillis = now,
            )
            result.onSuccess { rates ->
                repository.saveExchangeRates(rates)
                repository.updateSettings { it.copy(lastRatesFetchEpochMillis = now) }
                statusMessageFlow.value = "Tipos de cambio actualizados (${rates.size} divisas frente a ${settings.baseCurrency})."
            }.onFailure { err ->
                statusMessageFlow.value = "No se pudieron actualizar (se conservan las tasas guardadas): ${err.message ?: "sin conexión"}"
            }
        }
    }

    fun exportJsonToText(onReady: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { backupManager.exportJsonSnapshot() }
                .onSuccess { text ->
                    onReady(text)
                    statusMessageFlow.value = "Respaldo JSON exportado correctamente."
                }
                .onFailure { err ->
                    statusMessageFlow.value = "Error al exportar JSON: ${err.message}"
                }
        }
    }

    fun exportCsvToText(onReady: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { backupManager.exportTransactionsCsv() }
                .onSuccess { text ->
                    onReady(text)
                    statusMessageFlow.value = "Movimientos exportados a CSV correctamente."
                }
                .onFailure { err ->
                    statusMessageFlow.value = "Error al exportar CSV: ${err.message}"
                }
        }
    }

    fun importJsonFromText(rawJson: String, mode: ImportMode) {
        viewModelScope.launch {
            backupManager.importJsonSnapshot(rawJson, mode)
                .onSuccess { payload ->
                    val modeLabel = if (mode == ImportMode.REPLACE) "reemplazados" else "combinados"
                    statusMessageFlow.value = "Datos $modeLabel: ${payload.accounts.size} cuentas y ${payload.transactions.size} movimientos."
                }
                .onFailure { err ->
                    statusMessageFlow.value = "Archivo JSON inválido: ${err.message}"
                }
        }
    }

    fun importBankCsvRows(rows: List<ParsedBankCsvRow>, accountId: Long, currency: String) {
        viewModelScope.launch {
            val txs = BankCsvImporter.toTransactions(rows, accountId, currency)
            txs.forEach { repository.saveTransaction(it) }
            statusMessageFlow.value = "Se importaron ${txs.size} movimientos desde el CSV bancario con reglas locales."
        }
    }

    fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        viewModelScope.launch {
            repository.updateSettings(transform)
            WidgetUpdater.refreshAll(appContext)
            val updated = repository.db.appSettingsDao().getSettings()
            if (updated != null && updated.remindersEnabled) {
                ReminderScheduler.scheduleDailyCheck(
                    context = appContext,
                    hour = updated.defaultReminderHour,
                    minute = updated.defaultReminderMinute,
                )
            }
        }
    }

    companion object {
        fun factory(repository: FinanceRepository, appContext: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AppViewModel(repository, appContext.applicationContext) as T
            }
    }
}
