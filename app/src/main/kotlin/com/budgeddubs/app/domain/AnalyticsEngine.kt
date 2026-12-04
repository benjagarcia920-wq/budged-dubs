package com.budgeddubs.app.domain

import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.BudgetEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.BudgetPeriod
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.ui.components.MoneyFormatters
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

data class MonthlyFlowBar(
    val yearMonth: YearMonth,
    val label: String,
    val incomeBaseCents: Long,
    val expenseBaseCents: Long,
)

data class CategorySpendItem(
    val categoryId: Long?,
    val name: String,
    val iconName: String,
    val colorHex: Long,
    val amountBaseCents: Long,
    val previousAmountBaseCents: Long,
    val sharePercent: Float,
    val deltaPercent: Int?,
)

data class BudgetProgressItem(
    val budget: BudgetEntity,
    val categoryName: String,
    val iconName: String,
    val colorHex: Long,
    val spentCents: Long,
    val limitCents: Long,
    val usedRatio: Float,
    val remainingCents: Long,
) {
    val usedPercent: Int get() = (usedRatio * 100f).roundToInt()
}

data class AccountFlowSummary(
    val account: AccountEntity,
    val inflowCents: Long,
    val outflowCents: Long,
    val netCents: Long,
    val transactionCount: Int,
)

data class DashboardAnalytics(
    val period: PeriodFilter,
    val totalIncomeBaseCents: Long,
    val totalExpenseBaseCents: Long,
    val previousIncomeBaseCents: Long,
    val previousExpenseBaseCents: Long,
    val monthlyBars: List<MonthlyFlowBar>,
    val incomeVsExpenseNarrativeEs: String,
    val categoryBreakdown: List<CategorySpendItem>,
    val categoryNarrativeEs: String,
    val budgetProgress: List<BudgetProgressItem>,
    val budgetNarrativeEs: String,
    val savingsAmountBaseCents: Long,
    val savingsRatePercent: Float,
    val savingsNarrativeEs: String,
    val accountFlows: List<AccountFlowSummary>,
)

object AnalyticsEngine {

    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", MoneyFormatters.localeEsMx)

    fun periodRange(period: PeriodFilter, today: LocalDate): Pair<Long, Long> = when (period) {
        PeriodFilter.THIS_MONTH -> {
            val ym = YearMonth.from(today)
            ym.atDay(1).toEpochDay() to ym.atEndOfMonth().toEpochDay()
        }
        PeriodFilter.LAST_MONTH -> {
            val ym = YearMonth.from(today).minusMonths(1)
            ym.atDay(1).toEpochDay() to ym.atEndOfMonth().toEpochDay()
        }
        PeriodFilter.LAST_90_DAYS -> today.minusDays(89).toEpochDay() to today.toEpochDay()
        PeriodFilter.THIS_YEAR -> today.withDayOfYear(1).toEpochDay() to today.withDayOfYear(today.lengthOfYear()).toEpochDay()
        PeriodFilter.ALL_TIME -> Long.MIN_VALUE to Long.MAX_VALUE
    }

    private fun previousRange(period: PeriodFilter, today: LocalDate): Pair<Long, Long>? = when (period) {
        PeriodFilter.THIS_MONTH -> {
            val prev = YearMonth.from(today).minusMonths(1)
            prev.atDay(1).toEpochDay() to prev.atEndOfMonth().toEpochDay()
        }
        PeriodFilter.LAST_MONTH -> {
            val prev = YearMonth.from(today).minusMonths(2)
            prev.atDay(1).toEpochDay() to prev.atEndOfMonth().toEpochDay()
        }
        PeriodFilter.LAST_90_DAYS -> today.minusDays(179).toEpochDay() to today.minusDays(90).toEpochDay()
        PeriodFilter.THIS_YEAR -> {
            val prevYear = today.minusYears(1)
            prevYear.withDayOfYear(1).toEpochDay() to prevYear.withDayOfYear(prevYear.lengthOfYear()).toEpochDay()
        }
        PeriodFilter.ALL_TIME -> null
    }

    fun compute(
        period: PeriodFilter,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        rates: List<ExchangeRateEntity>,
        baseCurrency: String,
        today: LocalDate = LocalDate.now(),
        showDecimals: Boolean = true,
    ): DashboardAnalytics {
        val paidTxs = BalanceCalculator.effectivePaidTransactions(transactions)
        val (startDay, endDay) = periodRange(period, today)
        val prevRange = previousRange(period, today)
        val catMap = categories.associateBy { it.id }

        fun txDate(tx: TransactionEntity): Long = tx.actualPaymentDateEpochDay ?: tx.dateEpochDay
        fun inBase(tx: TransactionEntity): Long =
            CurrencyConverter.convertCents(tx.paidAmountCents, tx.currency, baseCurrency, rates, baseCurrency)

        val currentTxs = paidTxs.filter { txDate(it) in startDay..endDay }
        val previousTxs = if (prevRange != null) {
            paidTxs.filter { txDate(it) in prevRange.first..prevRange.second }
        } else {
            emptyList()
        }

        val totalIncome = currentTxs.filter { it.type == TransactionType.INCOME }.sumOf(::inBase)
        val totalExpense = currentTxs.filter { it.type == TransactionType.EXPENSE }.sumOf(::inBase)
        val prevIncome = previousTxs.filter { it.type == TransactionType.INCOME }.sumOf(::inBase)
        val prevExpense = previousTxs.filter { it.type == TransactionType.EXPENSE }.sumOf(::inBase)

        // Monthly bars (last 6 months ending at anchor month)
        val anchorYm = if (period == PeriodFilter.LAST_MONTH) YearMonth.from(today).minusMonths(1) else YearMonth.from(today)
        val monthlyBars = (5 downTo 0).map { offset ->
            val ym = anchorYm.minusMonths(offset.toLong())
            val mStart = ym.atDay(1).toEpochDay()
            val mEnd = ym.atEndOfMonth().toEpochDay()
            val mTxs = paidTxs.filter { txDate(it) in mStart..mEnd }
            val inc = mTxs.filter { it.type == TransactionType.INCOME }.sumOf(::inBase)
            val exp = mTxs.filter { it.type == TransactionType.EXPENSE }.sumOf(::inBase)
            MonthlyFlowBar(
                yearMonth = ym,
                label = ym.atDay(1).format(shortMonthFormatter).replaceFirstChar { it.uppercase() }.take(3),
                incomeBaseCents = inc,
                expenseBaseCents = exp,
            )
        }

        val netFlow = totalIncome - totalExpense
        val incomeVsExpenseNarrative = when {
            totalIncome == 0L && totalExpense == 0L ->
                "Sin movimientos pagados en ${period.labelEs.lowercase()}. Registra tu primer gasto o ingreso."
            prevExpense > 0L -> {
                val pctDiff = (((totalExpense - prevExpense).toDouble() / prevExpense.toDouble()) * 100.0).roundToInt()
                val diffPhrase = when {
                    pctDiff > 2 -> "Gastaste $pctDiff% más que en el periodo anterior."
                    pctDiff < -2 -> "Redujiste tus gastos ${abs(pctDiff)}% frente al periodo anterior."
                    else -> "Tus gastos se mantuvieron estables frente al periodo anterior."
                }
                val balancePhrase = if (netFlow >= 0L) {
                    "Balance positivo de ${MoneyFormatters.formatMoney(netFlow, baseCurrency, showDecimals)}."
                } else {
                    "Tus gastos superan tus ingresos por ${MoneyFormatters.formatMoney(abs(netFlow), baseCurrency, showDecimals)}."
                }
                "$diffPhrase $balancePhrase"
            }
            netFlow >= 0L ->
                "Tus ingresos superan a tus gastos por ${MoneyFormatters.formatMoney(netFlow, baseCurrency, showDecimals)}."
            else ->
                "Tus gastos superan a tus ingresos por ${MoneyFormatters.formatMoney(abs(netFlow), baseCurrency, showDecimals)}."
        }

        // Category breakdown + delta vs previous period
        val currentByCat = currentTxs
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf(::inBase) }

        val prevByCat = previousTxs
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf(::inBase) }

        val categoryBreakdown = currentByCat.entries
            .sortedByDescending { it.value }
            .map { (catId, amount) ->
                val cat = catId?.let { catMap[it] }
                val prevAmt = prevByCat[catId] ?: 0L
                val deltaPct = if (prevAmt > 0L) {
                    (((amount - prevAmt).toDouble() / prevAmt.toDouble()) * 100.0).roundToInt()
                } else {
                    null
                }
                val share = if (totalExpense > 0L) amount.toFloat() / totalExpense.toFloat() else 0f
                CategorySpendItem(
                    categoryId = catId,
                    name = cat?.name ?: "Sin categoría",
                    iconName = cat?.iconName ?: "category",
                    colorHex = cat?.colorHex ?: 0xFF637074,
                    amountBaseCents = amount,
                    previousAmountBaseCents = prevAmt,
                    sharePercent = share,
                    deltaPercent = deltaPct,
                )
            }

        val categoryNarrative = buildCategoryNarrative(categoryBreakdown, baseCurrency, showDecimals)

        // Budgets evaluation (monthly uses current month, yearly uses current year)
        val currentMonthStart = YearMonth.from(today).atDay(1).toEpochDay()
        val currentMonthEnd = YearMonth.from(today).atEndOfMonth().toEpochDay()
        val currentYearStart = today.withDayOfYear(1).toEpochDay()
        val currentYearEnd = today.withDayOfYear(today.lengthOfYear()).toEpochDay()

        val budgetProgress = budgets.filter { it.isActive }.map { budget ->
            val cat = catMap[budget.categoryId]
            val (bStart, bEnd) = when (budget.period) {
                BudgetPeriod.MONTHLY -> currentMonthStart to currentMonthEnd
                BudgetPeriod.YEARLY -> currentYearStart to currentYearEnd
            }
            val spent = paidTxs
                .filter { it.type == TransactionType.EXPENSE && it.categoryId == budget.categoryId && txDate(it) in bStart..bEnd }
                .sumOf {
                    CurrencyConverter.convertCents(it.paidAmountCents, it.currency, budget.currency, rates, baseCurrency)
                }
            val ratio = if (budget.limitAmountCents > 0L) spent.toFloat() / budget.limitAmountCents.toFloat() else 0f
            BudgetProgressItem(
                budget = budget,
                categoryName = cat?.name ?: "Categoría",
                iconName = cat?.iconName ?: "category",
                colorHex = cat?.colorHex ?: 0xFF1B6B5A,
                spentCents = spent,
                limitCents = budget.limitAmountCents,
                usedRatio = ratio,
                remainingCents = budget.limitAmountCents - spent,
            )
        }.sortedByDescending { it.usedRatio }

        val exceededCount = budgetProgress.count { it.usedRatio >= 1f }
        val warningCount = budgetProgress.count { it.usedRatio in 0.75f..0.9999f }
        val budgetNarrative = when {
            budgetProgress.isEmpty() -> "Crea presupuestos por categoría para recibir alertas antes de pasarte."
            exceededCount > 0 -> {
                val top = budgetProgress.first()
                "Superaste $exceededCount presupuesto(s): ${top.categoryName} va en ${top.usedPercent}%."
            }
            warningCount > 0 -> {
                val top = budgetProgress.first()
                "$warningCount presupuesto(s) están cerca del límite (${top.categoryName}: ${top.usedPercent}%)."
            }
            else -> "Todos tus presupuestos (${budgetProgress.size}) van dentro de rango saludable."
        }

        // Savings rate (current month or selected period)
        val savingsAmount = totalIncome - totalExpense
        val savingsRate = if (totalIncome > 0L) {
            ((savingsAmount.toFloat() / totalIncome.toFloat()) * 100f)
        } else {
            0f
        }
        val savingsNarrative = when {
            totalIncome <= 0L -> "Registra tus ingresos del periodo para calcular tu tasa de ahorro."
            savingsAmount < 0L -> "Tu tasa de ahorro es negativa (${savingsRate.roundToInt()}%); gastaste más de lo que ingresó."
            savingsRate >= 20f -> "Excelente: ahorraste ${savingsRate.roundToInt()}% (${MoneyFormatters.formatMoney(savingsAmount, baseCurrency, showDecimals)})."
            savingsRate > 0f -> "Ahorraste ${savingsRate.roundToInt()}% (${MoneyFormatters.formatMoney(savingsAmount, baseCurrency, showDecimals)}). Meta sugerida: 20%."
            else -> "Quedaste tablas en este periodo (0% de ahorro)."
        }

        // Account cash-flow summary in period
        val accountFlows = accounts.filter { !it.archived }.map { acc ->
            val accTxs = currentTxs.filter { it.accountId == acc.id || it.transferToAccountId == acc.id }
            var inflow = 0L
            var outflow = 0L
            for (tx in accTxs) {
                val amtInAcc = CurrencyConverter.convertCents(tx.paidAmountCents, tx.currency, acc.currency, rates, baseCurrency)
                when (tx.type) {
                    TransactionType.INCOME -> if (tx.accountId == acc.id) inflow += amtInAcc
                    TransactionType.EXPENSE -> if (tx.accountId == acc.id) outflow += amtInAcc
                    TransactionType.TRANSFER -> {
                        if (tx.accountId == acc.id) outflow += amtInAcc
                        if (tx.transferToAccountId == acc.id) inflow += amtInAcc
                    }
                }
            }
            AccountFlowSummary(
                account = acc,
                inflowCents = inflow,
                outflowCents = outflow,
                netCents = inflow - outflow,
                transactionCount = accTxs.size,
            )
        }

        return DashboardAnalytics(
            period = period,
            totalIncomeBaseCents = totalIncome,
            totalExpenseBaseCents = totalExpense,
            previousIncomeBaseCents = prevIncome,
            previousExpenseBaseCents = prevExpense,
            monthlyBars = monthlyBars,
            incomeVsExpenseNarrativeEs = incomeVsExpenseNarrative,
            categoryBreakdown = categoryBreakdown,
            categoryNarrativeEs = categoryNarrative,
            budgetProgress = budgetProgress,
            budgetNarrativeEs = budgetNarrative,
            savingsAmountBaseCents = savingsAmount,
            savingsRatePercent = savingsRate,
            savingsNarrativeEs = savingsNarrative,
            accountFlows = accountFlows,
        )
    }

    private fun buildCategoryNarrative(
        items: List<CategorySpendItem>,
        baseCurrency: String,
        showDecimals: Boolean,
    ): String {
        val top = items.firstOrNull() ?: return "Aún no hay gastos categorizados en este periodo."
        val delta = top.deltaPercent
        return when {
            delta != null && delta > 3 ->
                "Gastaste $delta% más en ${top.name} que en el periodo pasado (${MoneyFormatters.formatMoney(top.amountBaseCents, baseCurrency, showDecimals)})."
            delta != null && delta < -3 ->
                "Gastaste ${abs(delta)}% menos en ${top.name} que en el periodo pasado (${MoneyFormatters.formatMoney(top.amountBaseCents, baseCurrency, showDecimals)})."
            else -> {
                val pct = (top.sharePercent * 100f).roundToInt()
                "${top.name} concentra el $pct% de tu gasto (${MoneyFormatters.formatMoney(top.amountBaseCents, baseCurrency, showDecimals)})."
            }
        }
    }
}
