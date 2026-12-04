package com.budgeddubs.app

import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.BalanceCalculator
import com.budgeddubs.app.domain.CurrencyConverter
import org.junit.Assert.assertEquals
import org.junit.Test

class Phase1BalanceAndCurrencyTest {

    @Test
    fun accountBalances_recalculateAccuratelyAcrossExpensesIncomesTransfersAndPartialPayments() {
        val checking = AccountEntity(id = 1, name = "Cheques", type = AccountType.CHECKING, currency = "MXN", initialBalanceCents = 100_000L)
        val savings = AccountEntity(id = 2, name = "Ahorro", type = AccountType.SAVINGS, currency = "MXN", initialBalanceCents = 50_000L, isSpendable = false)
        val usdAcc = AccountEntity(id = 3, name = "USD", type = AccountType.CASH, currency = "USD", initialBalanceCents = 10_000L)

        val rates = listOf(ExchangeRateEntity(fromCurrency = "USD", toCurrency = "MXN", rate = 20.0))

        val txs = listOf(
            // Paid income +25,000 cents ($250)
            TransactionEntity(id = 10, amountCents = 25_000L, paidAmountCents = 25_000L, currency = "MXN", type = TransactionType.INCOME, dateEpochDay = 100, accountId = 1, status = TransactionStatus.PAID),
            // Paid expense with custom real amount (expected $100, paid $85)
            TransactionEntity(id = 11, amountCents = 10_000L, paidAmountCents = 8_500L, currency = "MXN", type = TransactionType.EXPENSE, dateEpochDay = 101, accountId = 1, status = TransactionStatus.PAID, actualPaymentDateEpochDay = 103),
            // Pending expense ($300) should NOT alter current balance
            TransactionEntity(id = 12, amountCents = 30_000L, paidAmountCents = 0L, currency = "MXN", type = TransactionType.EXPENSE, dateEpochDay = 105, accountId = 1, status = TransactionStatus.PENDING),
            // Partially paid parent ($400 total, $150 paid via child #14) should NOT double count
            TransactionEntity(id = 13, amountCents = 40_000L, paidAmountCents = 15_000L, currency = "MXN", type = TransactionType.EXPENSE, dateEpochDay = 102, accountId = 1, status = TransactionStatus.PARTIAL),
            TransactionEntity(id = 14, amountCents = 15_000L, paidAmountCents = 15_000L, currency = "MXN", type = TransactionType.EXPENSE, dateEpochDay = 102, accountId = 1, status = TransactionStatus.PAID, isPartialInstallment = true, parentTransactionId = 13),
            // Transfer $200 MXN from Checking to Savings
            TransactionEntity(id = 15, amountCents = 20_000L, paidAmountCents = 20_000L, currency = "MXN", type = TransactionType.TRANSFER, dateEpochDay = 104, accountId = 1, transferToAccountId = 2, status = TransactionStatus.PAID),
        )

        val balances = BalanceCalculator.computeAccountBalances(listOf(checking, savings, usdAcc), txs, rates, "MXN")

        // Checking: 100,000 + 25,000 - 8,500 - 15,000 - 20,000 = 81,500
        assertEquals(81_500L, balances[1])
        // Savings: 50,000 + 20,000 = 70,000
        assertEquals(70_000L, balances[2])
        // USD untouched: 10,000
        assertEquals(10_000L, balances[3])

        // Remaining unpaid on partial tx #13 = 40,000 - 15,000 = 25,000
        assertEquals(25_000L, BalanceCalculator.remainingUnpaidCents(txs[3]))
    }

    @Test
    fun currencyConverter_supportsDirectInverseAndPivotConversion() {
        val rates = listOf(
            ExchangeRateEntity(fromCurrency = "USD", toCurrency = "MXN", rate = 20.0),
            ExchangeRateEntity(fromCurrency = "EUR", toCurrency = "MXN", rate = 22.0),
        )
        assertEquals(20_000L, CurrencyConverter.convertCents(1_000L, "USD", "MXN", rates))
        assertEquals(1_000L, CurrencyConverter.convertCents(20_000L, "MXN", "USD", rates))
        // Pivot EUR -> MXN -> USD: 100 EUR = 2200 MXN = 110 USD
        assertEquals(11_000L, CurrencyConverter.convertCents(10_000L, "EUR", "USD", rates, baseCurrency = "MXN"))
    }
}
