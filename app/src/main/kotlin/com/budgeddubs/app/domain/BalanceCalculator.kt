package com.budgeddubs.app.domain

import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType

object BalanceCalculator {

    /**
     * Returns IDs of parent transactions that have been split into partial payment installment rows.
     * Those parents do not directly alter account balance because each paid installment row already does.
     */
    fun parentIdsWithInstallments(transactions: List<TransactionEntity>): Set<Long> =
        transactions.mapNotNull { it.parentTransactionId }.toSet()

    /**
     * Effective paid transactions that impact actual balances (no double counting).
     */
    fun effectivePaidTransactions(transactions: List<TransactionEntity>): List<TransactionEntity> {
        val parentIds = parentIdsWithInstallments(transactions)
        return transactions.filter { it.status == TransactionStatus.PAID && it.id !in parentIds }
    }

    /**
     * Computes actual balance (in the account's own currency, in cents) for each account.
     * Optionally capped at [asOfEpochDay] (inclusive) using actualPaymentDateEpochDay ?: dateEpochDay.
     */
    fun computeAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        rates: List<ExchangeRateEntity>,
        baseCurrency: String = "MXN",
        asOfEpochDay: Long? = null,
    ): Map<Long, Long> {
        val accountMap = accounts.associateBy { it.id }
        val balances = accounts.associate { it.id to it.initialBalanceCents }.toMutableMap()

        val paidTxs = effectivePaidTransactions(transactions)
        for (tx in paidTxs) {
            val effectiveDay = tx.actualPaymentDateEpochDay ?: tx.dateEpochDay
            if (asOfEpochDay != null && effectiveDay > asOfEpochDay) continue

            val amount = tx.paidAmountCents
            val sourceAccount = accountMap[tx.accountId]
            if (sourceAccount != null) {
                val amountInSourceCurrency = CurrencyConverter.convertCents(
                    amountCents = amount,
                    fromCurrency = tx.currency,
                    toCurrency = sourceAccount.currency,
                    rates = rates,
                    baseCurrency = baseCurrency,
                )
                when (tx.type) {
                    TransactionType.INCOME -> {
                        balances[sourceAccount.id] = (balances[sourceAccount.id] ?: 0L) + amountInSourceCurrency
                    }
                    TransactionType.EXPENSE -> {
                        balances[sourceAccount.id] = (balances[sourceAccount.id] ?: 0L) - amountInSourceCurrency
                    }
                    TransactionType.TRANSFER -> {
                        balances[sourceAccount.id] = (balances[sourceAccount.id] ?: 0L) - amountInSourceCurrency
                        val targetAccount = tx.transferToAccountId?.let { accountMap[it] }
                        if (targetAccount != null) {
                            val amountInTargetCurrency = CurrencyConverter.convertCents(
                                amountCents = amount,
                                fromCurrency = tx.currency,
                                toCurrency = targetAccount.currency,
                                rates = rates,
                                baseCurrency = baseCurrency,
                            )
                            balances[targetAccount.id] = (balances[targetAccount.id] ?: 0L) + amountInTargetCurrency
                        }
                    }
                }
            }
        }
        return balances
    }

    fun remainingUnpaidCents(tx: TransactionEntity): Long {
        if (tx.status == TransactionStatus.PAID) return 0L
        return (tx.amountCents - tx.paidAmountCents).coerceAtLeast(0L)
    }
}
