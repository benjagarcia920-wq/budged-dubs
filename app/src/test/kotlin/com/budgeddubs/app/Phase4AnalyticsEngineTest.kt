package com.budgeddubs.app

import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.BudgetEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.BudgetPeriod
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.AnalyticsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase4AnalyticsEngineTest {

    @Test
    fun analyticsEngine_computesCategoryDeltaNarrativeBudgetsAndSavingsRate() {
        val today = LocalDate.of(2026, 8, 15)
        val checking = AccountEntity(id = 1, name = "Cheques", type = AccountType.CHECKING, currency = "MXN")
        val food = CategoryEntity(id = 1, name = "Comida", iconName = "restaurant", colorHex = 0xFFC85A32, type = CategoryType.EXPENSE)
        val salary = CategoryEntity(id = 2, name = "Nómina", iconName = "work", colorHex = 0xFF1F7A5A, type = CategoryType.INCOME)

        val txs = listOf(
            // Previous month (July): food = $1,000
            TransactionEntity(id = 1, amountCents = 100_000L, paidAmountCents = 100_000L, type = TransactionType.EXPENSE, dateEpochDay = LocalDate.of(2026, 7, 10).toEpochDay(), accountId = 1, categoryId = 1, status = TransactionStatus.PAID),
            // Current month (August): food = $1,180 (+18% vs July!)
            TransactionEntity(id = 2, amountCents = 118_000L, paidAmountCents = 118_000L, type = TransactionType.EXPENSE, dateEpochDay = LocalDate.of(2026, 8, 5).toEpochDay(), accountId = 1, categoryId = 1, status = TransactionStatus.PAID),
            // Current month income: $5,000
            TransactionEntity(id = 3, amountCents = 500_000L, paidAmountCents = 500_000L, type = TransactionType.INCOME, dateEpochDay = LocalDate.of(2026, 8, 1).toEpochDay(), accountId = 1, categoryId = 2, status = TransactionStatus.PAID),
        )

        val budgets = listOf(
            BudgetEntity(id = 1, categoryId = 1, period = BudgetPeriod.MONTHLY, limitAmountCents = 100_000L, currency = "MXN"),
        )

        val analytics = AnalyticsEngine.compute(
            period = PeriodFilter.THIS_MONTH,
            accounts = listOf(checking),
            categories = listOf(food, salary),
            transactions = txs,
            budgets = budgets,
            rates = emptyList(),
            baseCurrency = "MXN",
            today = today,
        )

        assertEquals(500_000L, analytics.totalIncomeBaseCents)
        assertEquals(118_000L, analytics.totalExpenseBaseCents)
        assertEquals(1, analytics.categoryBreakdown.size)
        assertEquals(18, analytics.categoryBreakdown.first().deltaPercent)
        assertTrue(analytics.categoryNarrativeEs.contains("18%"))
        assertTrue(analytics.categoryNarrativeEs.contains("Comida"))

        // Budget exceeded: 118,000 / 100,000 = 118%
        assertEquals(118, analytics.budgetProgress.first().usedPercent)
        assertEquals(-18_000L, analytics.budgetProgress.first().remainingCents)

        // Savings rate = (5000 - 1180) / 5000 = 76.4%
        assertEquals(382_000L, analytics.savingsAmountBaseCents)
        assertTrue(analytics.savingsRatePercent in 76.3f..76.5f)
    }
}
