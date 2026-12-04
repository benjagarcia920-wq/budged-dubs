package com.budgeddubs.app

import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.ScheduleEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.RecurrenceFrequency
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.RecurrenceEngine
import com.budgeddubs.app.domain.SafeToSpendEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase3SafeToSpendTest {

    @Test
    fun safeToSpend_subtractsCommittedAndOverdueFromSpendableOnlyAndDividesByDaysUntilNextIncome() {
        val today = LocalDate.of(2026, 6, 10).toEpochDay()
        val nextPayday = LocalDate.of(2026, 6, 15).toEpochDay() // 5 days away

        val checking = AccountEntity(id = 1, name = "Cheques", type = AccountType.CHECKING, currency = "MXN", initialBalanceCents = 1_000_000L, isSpendable = true) // $10,000
        val savings = AccountEntity(id = 2, name = "Ahorro", type = AccountType.SAVINGS, currency = "MXN", initialBalanceCents = 5_000_000L, isSpendable = false) // $50,000 excluded
        val usdCash = AccountEntity(id = 3, name = "USD", type = AccountType.CASH, currency = "USD", initialBalanceCents = 10_000L, isSpendable = true) // $100 USD = $2,000 MXN

        val rates = listOf(ExchangeRateEntity(fromCurrency = "USD", toCurrency = "MXN", rate = 20.0))

        // Available spendable = $10,000 + $2,000 = $12,000 MXN (1,200,000 cents)
        val schedules = listOf(
            // Next income on June 15 (+$15,000)
            ScheduleEntity(id = 10, title = "Quincena", type = TransactionType.INCOME, baseAmountCents = 1_500_000L, currency = "MXN", accountId = 1, frequency = RecurrenceFrequency.ONCE, startDateEpochDay = nextPayday),
            // Overdue expense on June 8 ($1,500) -> INCLUDED
            ScheduleEntity(id = 11, title = "Luz", type = TransactionType.EXPENSE, baseAmountCents = 150_000L, currency = "MXN", accountId = 1, frequency = RecurrenceFrequency.ONCE, startDateEpochDay = today - 2),
            // Upcoming expense on June 13 ($2,500) -> INCLUDED
            ScheduleEntity(id = 12, title = "Internet", type = TransactionType.EXPENSE, baseAmountCents = 250_000L, currency = "MXN", accountId = 1, frequency = RecurrenceFrequency.ONCE, startDateEpochDay = today + 3),
            // Expense AFTER next income on June 20 ($4,000) -> EXCLUDED from today's committed window
            ScheduleEntity(id = 13, title = "Renta", type = TransactionType.EXPENSE, baseAmountCents = 400_000L, currency = "MXN", accountId = 1, frequency = RecurrenceFrequency.ONCE, startDateEpochDay = nextPayday + 5),
        )

        val occurrences = RecurrenceEngine.resolveOccurrences(
            schedules = schedules,
            overrides = emptyList(),
            rangeStartEpochDay = today - 30,
            rangeEndEpochDay = today + 60,
            todayEpochDay = today,
        )

        val snapshot = SafeToSpendEngine.calculate(
            accounts = listOf(checking, savings, usdCash),
            transactions = emptyList(),
            occurrences = occurrences,
            rates = rates,
            baseCurrency = "MXN",
            todayEpochDay = today,
        )

        val s = snapshot.safeToSpend
        assertEquals(1_200_000L, s.availableBaseCents) // $12,000
        assertEquals(400_000L, s.committedBaseCents) // $1,500 + $2,500 = $4,000
        assertEquals(150_000L, s.overdueBaseCents) // $1,500 overdue
        assertEquals(800_000L, s.safeToSpendBaseCents) // $8,000 safe
        assertEquals(5, s.daysUntilHorizon)
        assertEquals(160_000L, s.perDayBaseCents) // $1,600/day
        assertTrue(s.hasNextIncome)
        assertFalse(s.isNegative)
        assertEquals(1, s.overdueCount)
        assertTrue(s.narrativeEs.contains("15/06"))
    }

    @Test
    fun safeToSpend_fallsBackToEndOfMonthWhenNoIncomeAndDetectsNegativeRiskZone() {
        val today = LocalDate.of(2026, 4, 20).toEpochDay() // April has 30 days -> 10 days left
        val checking = AccountEntity(id = 1, name = "Cheques", type = AccountType.CHECKING, currency = "MXN", initialBalanceCents = 200_000L, isSpendable = true) // $2,000

        // Pending standalone expense of $3,500 on April 25 -> creates -$1,500 deficit!
        val pendingTx = TransactionEntity(
            id = 1,
            title = "Colegiatura",
            amountCents = 350_000L,
            paidAmountCents = 0L,
            currency = "MXN",
            type = TransactionType.EXPENSE,
            dateEpochDay = LocalDate.of(2026, 4, 25).toEpochDay(),
            accountId = 1,
            status = TransactionStatus.PENDING,
        )

        val snapshot = SafeToSpendEngine.calculate(
            accounts = listOf(checking),
            transactions = listOf(pendingTx),
            occurrences = emptyList(),
            rates = emptyList(),
            baseCurrency = "MXN",
            todayEpochDay = today,
        )

        val s = snapshot.safeToSpend
        assertFalse(s.hasNextIncome)
        assertEquals(LocalDate.of(2026, 4, 30).toEpochDay(), s.horizonEpochDay)
        assertEquals(10, s.daysUntilHorizon)
        assertTrue(s.isNegative)
        assertEquals(-150_000L, s.safeToSpendBaseCents)
        assertEquals(150_000L, s.deficitBaseCents)
        assertEquals(0L, s.perDayBaseCents)
        assertTrue(snapshot.riskDaysCount > 0)
        assertEquals(-150_000L, snapshot.lowestProjectedBalanceCents)
        assertEquals(LocalDate.of(2026, 4, 25).toEpochDay(), snapshot.lowestBalanceEpochDay)
        // Account projection also reflects -$1,500
        assertEquals(-150_000L, snapshot.projectedAccountBalances[1])
    }
}
