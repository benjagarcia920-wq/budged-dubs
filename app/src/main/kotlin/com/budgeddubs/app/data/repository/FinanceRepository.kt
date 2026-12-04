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
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.OccurrenceEditScope
import com.budgeddubs.app.data.model.OccurrenceStatus
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FinanceRepository(
    val db: BudgedDubsDatabase,
) {
    private val accountDao = db.accountDao()
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()
    private val scheduleDao = db.scheduleDao()
    private val occurrenceDao = db.scheduleOccurrenceDao()
    private val creditCardDao = db.creditCardDao()
    private val loanDao = db.loanDao()
    private val budgetDao = db.budgetDao()
    private val exchangeRateDao = db.exchangeRateDao()
    private val settingsDao = db.appSettingsDao()
    private val bankRuleDao = db.bankImportRuleDao()

    val accounts: Flow<List<AccountEntity>> = accountDao.observeAll()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val schedules: Flow<List<ScheduleEntity>> = scheduleDao.observeAll()
    val occurrences: Flow<List<ScheduleOccurrenceEntity>> = occurrenceDao.observeAll()
    val creditCards: Flow<List<CreditCardEntity>> = creditCardDao.observeAll()
    val loans: Flow<List<LoanEntity>> = loanDao.observeAll()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val exchangeRates: Flow<List<ExchangeRateEntity>> = exchangeRateDao.observeAll()
    val bankImportRules: Flow<List<BankImportRuleEntity>> = bankRuleDao.observeAll()
    val settings: Flow<AppSettingsEntity> = settingsDao.observeSettings().map { it ?: AppSettingsEntity() }

    suspend fun ensureInitialized() {
        db.withTransaction {
            if (settingsDao.getSettings() == null) {
                settingsDao.upsert(SeedData.defaultSettings())
            }
            if (accountDao.getAll().isEmpty()) {
                accountDao.upsertAll(SeedData.defaultAccounts())
            }
            if (categoryDao.getAll().isEmpty()) {
                categoryDao.upsertAll(SeedData.defaultCategories())
            }
            if (exchangeRateDao.getAll().isEmpty()) {
                exchangeRateDao.upsertAll(SeedData.defaultManualRates())
            }
            if (bankRuleDao.getAll().isEmpty()) {
                val cats = categoryDao.getAll()
                bankRuleDao.upsertAll(SeedData.defaultBankImportRules(cats))
            }
        }
    }

    // --- Accounts ---
    suspend fun saveAccount(account: AccountEntity): Long = accountDao.upsert(account)

    suspend fun deleteAccount(account: AccountEntity) {
        accountDao.delete(account)
    }

    // --- Categories ---
    suspend fun saveCategory(category: CategoryEntity): Long = categoryDao.upsert(category)

    suspend fun deleteCategory(category: CategoryEntity) {
        categoryDao.delete(category)
    }

    // --- Transactions ---
    suspend fun saveTransaction(transaction: TransactionEntity): Long = db.withTransaction {
        val id = transactionDao.upsert(transaction)
        reconcileLinkedParentAndOccurrence(transaction)
        id
    }

    /**
     * Marks a pending/partial standalone transaction as paid (full or partial, on ANY date and with ANY real amount).
     */
    suspend fun payStandaloneTransaction(
        transactionId: Long,
        paidAmountCents: Long,
        paymentDateEpochDay: Long,
        isPartial: Boolean,
        markSettledWithCustomAmount: Boolean = false,
    ) {
        db.withTransaction {
            val original = transactionDao.getById(transactionId) ?: return@withTransaction
            val existingChildren = transactionDao.getAll().filter { it.parentTransactionId == transactionId }

            if (!isPartial && existingChildren.isEmpty()) {
                // Full settlement in a single payment (possibly different date & different actual amount)
                transactionDao.upsert(
                    original.copy(
                        paidAmountCents = paidAmountCents,
                        status = TransactionStatus.PAID,
                        actualPaymentDateEpochDay = paymentDateEpochDay,
                    )
                )
            } else {
                // Partial installment OR final installment on an already partially paid item
                transactionDao.upsert(
                    TransactionEntity(
                        title = if (original.title.isNotBlank()) "${original.title} (abono)" else "Abono parcial",
                        amountCents = paidAmountCents,
                        paidAmountCents = paidAmountCents,
                        currency = original.currency,
                        type = original.type,
                        dateEpochDay = paymentDateEpochDay,
                        accountId = original.accountId,
                        transferToAccountId = original.transferToAccountId,
                        categoryId = original.categoryId,
                        note = original.note,
                        status = TransactionStatus.PAID,
                        actualPaymentDateEpochDay = paymentDateEpochDay,
                        isPartialInstallment = true,
                        parentTransactionId = original.id,
                    )
                )
                val newTotalPaid = original.paidAmountCents + paidAmountCents
                val newStatus = if (markSettledWithCustomAmount || newTotalPaid >= original.amountCents) {
                    TransactionStatus.PAID
                } else {
                    TransactionStatus.PARTIAL
                }
                transactionDao.upsert(
                    original.copy(
                        paidAmountCents = newTotalPaid,
                        status = newStatus,
                        actualPaymentDateEpochDay = if (newStatus == TransactionStatus.PAID) paymentDateEpochDay else original.actualPaymentDateEpochDay,
                    )
                )
            }
        }
    }

    suspend fun deleteTransaction(transactionId: Long) {
        db.withTransaction {
            val tx = transactionDao.getById(transactionId) ?: return@withTransaction
            transactionDao.deleteById(transactionId)

            // If deleting a parent transaction, also clean up its partial installment children
            val children = transactionDao.getAll().filter { it.parentTransactionId == transactionId }
            children.forEach { transactionDao.deleteById(it.id) }

            reconcileLinkedParentAndOccurrence(tx)

            // If linked to a loan via schedule, recalculate loan remaining balance
            tx.scheduleId?.let { sId ->
                val sched = scheduleDao.getById(sId)
                sched?.loanId?.let { lId -> recalculateLoanRemaining(lId) }
            }
        }
    }

    private suspend fun reconcileLinkedParentAndOccurrence(tx: TransactionEntity) {
        tx.parentTransactionId?.let { parentId ->
            val parent = transactionDao.getById(parentId)
            if (parent != null) {
                val siblings = transactionDao.getAll().filter { it.parentTransactionId == parentId }
                val totalPaid = siblings.sumOf { it.paidAmountCents }
                val newStatus = when {
                    totalPaid <= 0L -> TransactionStatus.PENDING
                    totalPaid >= parent.amountCents -> TransactionStatus.PAID
                    else -> TransactionStatus.PARTIAL
                }
                transactionDao.upsert(
                    parent.copy(
                        paidAmountCents = totalPaid,
                        status = newStatus,
                        actualPaymentDateEpochDay = siblings.maxOfOrNull { it.actualPaymentDateEpochDay ?: it.dateEpochDay },
                    )
                )
            }
        }

        val sId = tx.scheduleId
        val occDate = tx.occurrenceDateEpochDay
        if (sId != null && occDate != null) {
            val schedule = scheduleDao.getById(sId)
            val occ = occurrenceDao.getByKey(sId, occDate)
            if (schedule != null && occ != null) {
                val linkedPaid = transactionDao.getByScheduleOccurrence(sId, occDate)
                    .filter { it.status == TransactionStatus.PAID }
                val totalPaid = linkedPaid.sumOf { it.paidAmountCents }
                val targetAmount = occ.overrideAmountCents ?: schedule.baseAmountCents
                val newStatus = when {
                    occ.status == OccurrenceStatus.SKIPPED && totalPaid == 0L -> OccurrenceStatus.SKIPPED
                    totalPaid <= 0L -> OccurrenceStatus.PENDING
                    totalPaid >= targetAmount -> OccurrenceStatus.PAID
                    else -> OccurrenceStatus.PARTIAL
                }
                occurrenceDao.upsert(
                    occ.copy(
                        paidAmountCents = totalPaid,
                        status = newStatus,
                        actualPaymentDateEpochDay = linkedPaid.maxOfOrNull { it.actualPaymentDateEpochDay ?: it.dateEpochDay },
                    )
                )
            }
        }
    }

    // --- Schedules & Occurrences ---
    suspend fun saveSchedule(schedule: ScheduleEntity): Long = scheduleDao.upsert(schedule)

    suspend fun deleteSchedule(scheduleId: Long) {
        scheduleDao.deleteById(scheduleId)
    }

    /**
     * Pays a scheduled occurrence (full with optional different amount/date, or partial!).
     */
    suspend fun payOccurrence(
        schedule: ScheduleEntity,
        originalDateEpochDay: Long,
        effectiveDateEpochDay: Long,
        targetAmountCents: Long,
        paidAmountCents: Long,
        paymentDateEpochDay: Long,
        accountId: Long,
        categoryId: Long?,
        title: String,
        note: String,
        isPartial: Boolean,
        settleWithCustomAmount: Boolean = false,
    ) {
        db.withTransaction {
            val existing = occurrenceDao.getByKey(schedule.id, originalDateEpochDay)
            val previouslyPaid = existing?.paidAmountCents ?: 0L
            val newPaidTotal = previouslyPaid + paidAmountCents

            val newStatus = when {
                !isPartial || settleWithCustomAmount || newPaidTotal >= targetAmountCents -> OccurrenceStatus.PAID
                else -> OccurrenceStatus.PARTIAL
            }

            occurrenceDao.upsert(
                (existing ?: ScheduleOccurrenceEntity(
                    scheduleId = schedule.id,
                    originalDateEpochDay = originalDateEpochDay,
                    effectiveDateEpochDay = effectiveDateEpochDay,
                )).copy(
                    effectiveDateEpochDay = effectiveDateEpochDay,
                    status = newStatus,
                    paidAmountCents = newPaidTotal,
                    actualPaymentDateEpochDay = paymentDateEpochDay,
                )
            )

            transactionDao.upsert(
                TransactionEntity(
                    title = if (isPartial) "$title (abono)" else title,
                    amountCents = paidAmountCents,
                    paidAmountCents = paidAmountCents,
                    currency = schedule.currency,
                    type = schedule.type,
                    dateEpochDay = paymentDateEpochDay,
                    accountId = accountId,
                    categoryId = categoryId,
                    note = note,
                    status = TransactionStatus.PAID,
                    actualPaymentDateEpochDay = paymentDateEpochDay,
                    scheduleId = schedule.id,
                    occurrenceDateEpochDay = originalDateEpochDay,
                    isPartialInstallment = isPartial,
                )
            )

            schedule.loanId?.let { recalculateLoanRemaining(it) }
        }
    }

    suspend fun skipOccurrence(scheduleId: Long, originalDateEpochDay: Long) {
        db.withTransaction {
            val existing = occurrenceDao.getByKey(scheduleId, originalDateEpochDay)
            occurrenceDao.upsert(
                (existing ?: ScheduleOccurrenceEntity(
                    scheduleId = scheduleId,
                    originalDateEpochDay = originalDateEpochDay,
                    effectiveDateEpochDay = originalDateEpochDay,
                )).copy(status = OccurrenceStatus.SKIPPED)
            )
        }
    }

    suspend fun moveOccurrence(scheduleId: Long, originalDateEpochDay: Long, newDateEpochDay: Long) {
        db.withTransaction {
            val existing = occurrenceDao.getByKey(scheduleId, originalDateEpochDay)
            occurrenceDao.upsert(
                (existing ?: ScheduleOccurrenceEntity(
                    scheduleId = scheduleId,
                    originalDateEpochDay = originalDateEpochDay,
                    effectiveDateEpochDay = newDateEpochDay,
                )).copy(
                    effectiveDateEpochDay = newDateEpochDay,
                    status = if (existing?.status == OccurrenceStatus.SKIPPED) OccurrenceStatus.PENDING else (existing?.status ?: OccurrenceStatus.PENDING),
                )
            )
        }
    }

    /**
     * Edits an occurrence with scope:
     * - THIS_ONLY: writes an exception row in schedule_occurrences
     * - THIS_AND_FOLLOWING: caps the original schedule at originalDate - 1 day and creates a new schedule starting at newEffectiveDate
     * - ALL: updates the base schedule directly
     */
    suspend fun editOccurrenceWithScope(
        schedule: ScheduleEntity,
        originalDateEpochDay: Long,
        scope: OccurrenceEditScope,
        newTitle: String,
        newAmountCents: Long,
        newEffectiveDateEpochDay: Long,
        newAccountId: Long,
        newCategoryId: Long?,
        newNote: String,
    ) {
        db.withTransaction {
            when (scope) {
                OccurrenceEditScope.THIS_ONLY -> {
                    val existing = occurrenceDao.getByKey(schedule.id, originalDateEpochDay)
                    occurrenceDao.upsert(
                        (existing ?: ScheduleOccurrenceEntity(
                            scheduleId = schedule.id,
                            originalDateEpochDay = originalDateEpochDay,
                        )).copy(
                            effectiveDateEpochDay = newEffectiveDateEpochDay,
                            overrideTitle = newTitle,
                            overrideAmountCents = newAmountCents,
                            overrideAccountId = newAccountId,
                            overrideCategoryId = newCategoryId,
                            overrideNote = newNote,
                        )
                    )
                }
                OccurrenceEditScope.THIS_AND_FOLLOWING -> {
                    // End previous schedule one day before this occurrence
                    if (originalDateEpochDay > schedule.startDateEpochDay) {
                        scheduleDao.upsert(
                            schedule.copy(
                                endDateEpochDay = originalDateEpochDay - 1L,
                                maxOccurrences = null,
                            )
                        )
                    } else {
                        scheduleDao.upsert(schedule.copy(isActive = false))
                    }
                    occurrenceDao.deleteFromDate(schedule.id, originalDateEpochDay)
                    // Create split schedule starting from this occurrence
                    scheduleDao.upsert(
                        schedule.copy(
                            id = 0L,
                            title = newTitle,
                            baseAmountCents = newAmountCents,
                            accountId = newAccountId,
                            categoryId = newCategoryId,
                            note = newNote,
                            startDateEpochDay = newEffectiveDateEpochDay,
                            isActive = true,
                        )
                    )
                }
                OccurrenceEditScope.ALL -> {
                    scheduleDao.upsert(
                        schedule.copy(
                            title = newTitle,
                            baseAmountCents = newAmountCents,
                            accountId = newAccountId,
                            categoryId = newCategoryId,
                            note = newNote,
                        )
                    )
                }
            }
        }
    }

    // --- Credit Cards ---
    suspend fun saveCreditCardWithAccount(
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
        db.withTransaction {
            val accountId = accountDao.upsert(
                (existingAccount ?: AccountEntity(
                    name = name,
                    type = AccountType.CREDIT_CARD,
                    currency = currency,
                    initialBalanceCents = -initialUsedCents.coerceAtLeast(0L),
                    isSpendable = false,
                    colorHex = colorHex,
                    iconName = iconName,
                )).copy(
                    name = name,
                    currency = currency,
                    initialBalanceCents = if (existingAccount == null) -initialUsedCents.coerceAtLeast(0L) else existingAccount.initialBalanceCents,
                    colorHex = colorHex,
                    iconName = iconName,
                )
            )
            creditCardDao.upsert(
                (existingCard ?: CreditCardEntity(
                    accountId = accountId,
                    creditLimitCents = creditLimitCents,
                    cutoffDay = cutoffDay,
                    paymentDueDay = paymentDueDay,
                )).copy(
                    accountId = accountId,
                    creditLimitCents = creditLimitCents,
                    cutoffDay = cutoffDay.coerceIn(1, 31),
                    paymentDueDay = paymentDueDay.coerceIn(1, 31),
                    manualMinimumPaymentCents = manualMinimumPaymentCents.coerceAtLeast(0L),
                    cardLastFour = cardLastFour.take(4),
                    networkLabel = networkLabel,
                )
            )
        }
    }

    suspend fun deleteCreditCard(card: CreditCardEntity) {
        db.withTransaction {
            creditCardDao.delete(card)
            accountDao.getById(card.accountId)?.let { accountDao.delete(it) }
        }
    }

    suspend fun payCreditCard(
        fromAccountId: Long,
        cardAccountId: Long,
        amountCents: Long,
        currency: String,
        paymentDateEpochDay: Long,
        note: String,
    ) {
        transactionDao.upsert(
            TransactionEntity(
                title = "Pago de tarjeta",
                amountCents = amountCents,
                paidAmountCents = amountCents,
                currency = currency,
                type = TransactionType.TRANSFER,
                dateEpochDay = paymentDateEpochDay,
                accountId = fromAccountId,
                transferToAccountId = cardAccountId,
                note = note,
                status = TransactionStatus.PAID,
                actualPaymentDateEpochDay = paymentDateEpochDay,
            )
        )
    }

    // --- Loans ---
    suspend fun saveLoanWithSchedule(
        loan: LoanEntity,
        createOrUpdateSchedule: Boolean,
        reminderEnabled: Boolean,
        reminderDaysBefore: Int,
    ): Long = db.withTransaction {
        val loanId = loanDao.upsert(loan)
        if (createOrUpdateSchedule) {
            val existingSchedule = loan.scheduleId?.let { scheduleDao.getById(it) }
            val scheduleId = scheduleDao.upsert(
                (existingSchedule ?: ScheduleEntity(
                    title = "Pago préstamo: ${loan.name}",
                    type = TransactionType.EXPENSE,
                    baseAmountCents = loan.monthlyPaymentCents,
                    currency = loan.currency,
                    accountId = loan.paymentAccountId,
                    categoryId = loan.categoryId,
                    note = loan.lender,
                    startDateEpochDay = loan.startDateEpochDay,
                    maxOccurrences = loan.termMonths,
                    reminderEnabled = reminderEnabled,
                    reminderDaysBefore = reminderDaysBefore,
                    loanId = loanId,
                )).copy(
                    title = "Pago préstamo: ${loan.name}",
                    baseAmountCents = loan.monthlyPaymentCents,
                    currency = loan.currency,
                    accountId = loan.paymentAccountId,
                    categoryId = loan.categoryId,
                    startDateEpochDay = loan.startDateEpochDay,
                    maxOccurrences = loan.termMonths,
                    reminderEnabled = reminderEnabled,
                    reminderDaysBefore = reminderDaysBefore,
                    loanId = loanId,
                )
            )
            loanDao.upsert(loan.copy(id = loanId, scheduleId = scheduleId))
        }
        loanId
    }

    suspend fun recordLoanPayment(
        loan: LoanEntity,
        amountCents: Long,
        paymentDateEpochDay: Long,
        accountId: Long,
        note: String,
    ) {
        db.withTransaction {
            transactionDao.upsert(
                TransactionEntity(
                    title = "Abono préstamo: ${loan.name}",
                    amountCents = amountCents,
                    paidAmountCents = amountCents,
                    currency = loan.currency,
                    type = TransactionType.EXPENSE,
                    dateEpochDay = paymentDateEpochDay,
                    accountId = accountId,
                    categoryId = loan.categoryId,
                    note = note,
                    status = TransactionStatus.PAID,
                    actualPaymentDateEpochDay = paymentDateEpochDay,
                    scheduleId = loan.scheduleId,
                )
            )
            val newRemaining = (loan.remainingBalanceCents - amountCents).coerceAtLeast(0L)
            loanDao.upsert(loan.copy(remainingBalanceCents = newRemaining))
        }
    }

    private suspend fun recalculateLoanRemaining(loanId: Long) {
        val loan = loanDao.getById(loanId) ?: return
        val sId = loan.scheduleId ?: return
        val paidTowardsLoan = transactionDao.getAll()
            .filter { it.scheduleId == sId && it.status == TransactionStatus.PAID }
            .sumOf { it.paidAmountCents }
        val updatedRemaining = (loan.principalCents - paidTowardsLoan).coerceAtLeast(0L)
        loanDao.upsert(loan.copy(remainingBalanceCents = updatedRemaining))
    }

    suspend fun deleteLoan(loan: LoanEntity) {
        db.withTransaction {
            loan.scheduleId?.let { scheduleDao.deleteById(it) }
            loanDao.delete(loan)
        }
    }

    // --- Budgets ---
    suspend fun saveBudget(budget: BudgetEntity): Long = budgetDao.upsert(budget)
    suspend fun deleteBudget(budget: BudgetEntity) = budgetDao.delete(budget)

    // --- Exchange Rates ---
    suspend fun saveExchangeRate(rate: ExchangeRateEntity): Long = exchangeRateDao.upsert(rate)
    suspend fun saveExchangeRates(rates: List<ExchangeRateEntity>) = exchangeRateDao.upsertAll(rates)
    suspend fun deleteExchangeRate(rate: ExchangeRateEntity) = exchangeRateDao.delete(rate)

    // --- Bank Import Rules ---
    suspend fun saveBankImportRule(rule: BankImportRuleEntity): Long = bankRuleDao.upsert(rule)
    suspend fun deleteBankImportRule(rule: BankImportRuleEntity) = bankRuleDao.delete(rule)

    // --- Settings ---
    suspend fun updateSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        db.withTransaction {
            val current = settingsDao.getSettings() ?: AppSettingsEntity()
            settingsDao.upsert(transform(current).copy(id = 1))
        }
    }
}
