package com.budgeddubs.app.domain

import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.ui.components.MoneyFormatters
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

data class SafeToSpendResult(
    val availableBaseCents: Long,
    val committedBaseCents: Long,
    val overdueBaseCents: Long,
    val safeToSpendBaseCents: Long,
    val perDayBaseCents: Long,
    val daysUntilHorizon: Int,
    val horizonEpochDay: Long,
    val hasNextIncome: Boolean,
    val overdueCount: Int,
    val pendingObligationsCount: Int,
    val isNegative: Boolean,
    val narrativeEs: String,
) {
    val deficitBaseCents: Long get() = (-safeToSpendBaseCents).coerceAtLeast(0L)
}

data class ProjectionDayPoint(
    val epochDay: Long,
    val balanceBaseCents: Long,
    val inflowBaseCents: Long,
    val outflowBaseCents: Long,
    val hasIncomeMarker: Boolean,
    val hasExpenseMarker: Boolean,
    val isRiskZone: Boolean,
)

data class ProjectionSnapshot(
    val safeToSpend: SafeToSpendResult,
    val dailySpendableBalances: Map<Long, Long>,
    val timelinePoints: List<ProjectionDayPoint>,
    val projectedAccountBalances: Map<Long, Long>,
    val lowestProjectedBalanceCents: Long,
    val lowestBalanceEpochDay: Long?,
    val riskDaysCount: Int,
    val projectionNarrativeEs: String,
)

object SafeToSpendEngine {

    fun calculate(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        occurrences: List<ResolvedOccurrence>,
        rates: List<ExchangeRateEntity>,
        baseCurrency: String,
        todayEpochDay: Long,
        projectionDaysForward: Int = 60,
        projectionDaysBackward: Int = 30,
        showDecimals: Boolean = true,
    ): ProjectionSnapshot {
        val activeAccounts = accounts.filter { !it.archived }
        val accountMap = activeAccounts.associateBy { it.id }
        val spendableIds = activeAccounts.filter { it.isSpendable }.map { it.id }.toSet()

        // 1. Current actual account balances as of today (and full actual ledger)
        val currentBalances = BalanceCalculator.computeAccountBalances(
            accounts = activeAccounts,
            transactions = transactions,
            rates = rates,
            baseCurrency = baseCurrency,
        )

        val availableBaseCents = activeAccounts
            .filter { it.isSpendable }
            .sumOf { acc ->
                CurrencyConverter.convertCents(
                    amountCents = currentBalances[acc.id] ?: acc.initialBalanceCents,
                    fromCurrency = acc.currency,
                    toCurrency = baseCurrency,
                    rates = rates,
                    baseCurrency = baseCurrency,
                )
            }

        // 2. Find next expected income after today (fallback: end of current month)
        val pendingTransactions = transactions.filter {
            it.status == TransactionStatus.PENDING || it.status == TransactionStatus.PARTIAL
        }
        val actionableOccurrences = occurrences.filter { it.isActionablePending }

        val nextIncomeFromSchedules = actionableOccurrences
            .filter { it.type == TransactionType.INCOME && it.effectiveDateEpochDay > todayEpochDay }
            .minOfOrNull { it.effectiveDateEpochDay }

        val nextIncomeFromTransactions = pendingTransactions
            .filter { it.type == TransactionType.INCOME && it.dateEpochDay > todayEpochDay }
            .minOfOrNull { it.dateEpochDay }

        val nextIncomeDay = listOfNotNull(nextIncomeFromSchedules, nextIncomeFromTransactions).minOrNull()
        val endOfCurrentMonth = YearMonth.from(LocalDate.ofEpochDay(todayEpochDay)).atEndOfMonth().toEpochDay()
        val horizonEpochDay = nextIncomeDay ?: endOfCurrentMonth
        val hasNextIncome = nextIncomeDay != null
        val daysUntilHorizon = (horizonEpochDay - todayEpochDay).coerceAtLeast(1L).toInt()

        // 3. Committed = overdue + pending obligations up to horizonEpochDay
        var committedBaseCents = 0L
        var overdueBaseCents = 0L
        var overdueCount = 0
        var pendingCount = 0

        for (tx in pendingTransactions) {
            val remaining = BalanceCalculator.remainingUnpaidCents(tx)
            if (remaining <= 0L) continue
            val isSpendableOutflow = when (tx.type) {
                TransactionType.EXPENSE -> tx.accountId in spendableIds || accountMap[tx.accountId] == null
                TransactionType.TRANSFER -> tx.accountId in spendableIds && tx.transferToAccountId !in spendableIds
                TransactionType.INCOME -> false
            }
            if (!isSpendableOutflow) continue
            if (tx.dateEpochDay <= horizonEpochDay) {
                val inBase = CurrencyConverter.convertCents(remaining, tx.currency, baseCurrency, rates, baseCurrency)
                committedBaseCents += inBase
                pendingCount++
                if (tx.dateEpochDay < todayEpochDay) {
                    overdueBaseCents += inBase
                    overdueCount++
                }
            }
        }

        for (occ in actionableOccurrences) {
            val remaining = occ.remainingAmountCents
            if (remaining <= 0L) continue
            if (occ.type != TransactionType.EXPENSE) continue
            val isSpendableOutflow = occ.accountId in spendableIds || accountMap[occ.accountId] == null
            if (!isSpendableOutflow) continue
            if (occ.effectiveDateEpochDay <= horizonEpochDay) {
                val inBase = CurrencyConverter.convertCents(remaining, occ.currency, baseCurrency, rates, baseCurrency)
                committedBaseCents += inBase
                pendingCount++
                if (occ.effectiveDateEpochDay < todayEpochDay) {
                    overdueBaseCents += inBase
                    overdueCount++
                }
            }
        }

        val safeCents = availableBaseCents - committedBaseCents
        val isNegative = safeCents < 0L
        val perDayCents = if (safeCents > 0L) safeCents / daysUntilHorizon else 0L

        val horizonStr = MoneyFormatters.formatShortDate(horizonEpochDay)
        val narrativeEs = if (isNegative) {
            val deficitStr = MoneyFormatters.formatMoney(abs(safeCents), baseCurrency, showDecimals)
            if (hasNextIncome) {
                "Te faltan $deficitStr para cubrir tus pagos comprometidos antes de tu próximo ingreso el $horizonStr."
            } else {
                "Te faltan $deficitStr para cubrir tus pagos comprometidos antes de fin de mes ($horizonStr)."
            }
        } else {
            val safeStr = MoneyFormatters.formatMoney(safeCents, baseCurrency, showDecimals)
            val perDayStr = MoneyFormatters.formatMoney(perDayCents, baseCurrency, showDecimals)
            if (hasNextIncome) {
                "Hoy puedes gastar $safeStr; te quedan $perDayStr por día hasta tu próximo ingreso el $horizonStr."
            } else {
                "Hoy puedes gastar $safeStr; te quedan $perDayStr por día hasta fin de mes ($horizonStr)."
            }
        }

        val safeResult = SafeToSpendResult(
            availableBaseCents = availableBaseCents,
            committedBaseCents = committedBaseCents,
            overdueBaseCents = overdueBaseCents,
            safeToSpendBaseCents = safeCents,
            perDayBaseCents = perDayCents,
            daysUntilHorizon = daysUntilHorizon,
            horizonEpochDay = horizonEpochDay,
            hasNextIncome = hasNextIncome,
            overdueCount = overdueCount,
            pendingObligationsCount = pendingCount,
            isNegative = isNegative,
            narrativeEs = narrativeEs,
        )

        // 4. Daily projected balance curve (past 30d historical + forward projectionDaysForward)
        val rangeStart = todayEpochDay - projectionDaysBackward.toLong()
        val rangeEnd = todayEpochDay + projectionDaysForward.toLong()

        val dailyInflows = mutableMapOf<Long, Long>()
        val dailyOutflows = mutableMapOf<Long, Long>()

        // Per-account projected end-of-horizon deltas (up to max(horizon, endOfCurrentMonth))
        val accountProjectionHorizon = maxOf(horizonEpochDay, endOfCurrentMonth)
        val projectedAccountBalances = currentBalances.toMutableMap()

        // Apply pending transactions into daily curve and account projections
        for (tx in pendingTransactions) {
            val remaining = BalanceCalculator.remainingUnpaidCents(tx)
            if (remaining <= 0L) continue
            val effectiveDay = if (tx.dateEpochDay < todayEpochDay) todayEpochDay else tx.dateEpochDay
            val inBase = CurrencyConverter.convertCents(remaining, tx.currency, baseCurrency, rates, baseCurrency)

            if (effectiveDay <= rangeEnd) {
                when (tx.type) {
                    TransactionType.INCOME -> {
                        if (tx.accountId in spendableIds) {
                            dailyInflows[effectiveDay] = (dailyInflows[effectiveDay] ?: 0L) + inBase
                        }
                    }
                    TransactionType.EXPENSE -> {
                        if (tx.accountId in spendableIds || accountMap[tx.accountId] == null) {
                            dailyOutflows[effectiveDay] = (dailyOutflows[effectiveDay] ?: 0L) + inBase
                        }
                    }
                    TransactionType.TRANSFER -> {
                        val fromSpendable = tx.accountId in spendableIds
                        val toSpendable = tx.transferToAccountId in spendableIds
                        if (fromSpendable && !toSpendable) {
                            dailyOutflows[effectiveDay] = (dailyOutflows[effectiveDay] ?: 0L) + inBase
                        } else if (!fromSpendable && toSpendable) {
                            dailyInflows[effectiveDay] = (dailyInflows[effectiveDay] ?: 0L) + inBase
                        }
                    }
                }
            }

            if (effectiveDay <= accountProjectionHorizon) {
                val srcAcc = accountMap[tx.accountId]
                if (srcAcc != null) {
                    val inSrc = CurrencyConverter.convertCents(remaining, tx.currency, srcAcc.currency, rates, baseCurrency)
                    when (tx.type) {
                        TransactionType.INCOME -> projectedAccountBalances[srcAcc.id] = (projectedAccountBalances[srcAcc.id] ?: 0L) + inSrc
                        TransactionType.EXPENSE -> projectedAccountBalances[srcAcc.id] = (projectedAccountBalances[srcAcc.id] ?: 0L) - inSrc
                        TransactionType.TRANSFER -> {
                            projectedAccountBalances[srcAcc.id] = (projectedAccountBalances[srcAcc.id] ?: 0L) - inSrc
                            val dstAcc = tx.transferToAccountId?.let { accountMap[it] }
                            if (dstAcc != null) {
                                val inDst = CurrencyConverter.convertCents(remaining, tx.currency, dstAcc.currency, rates, baseCurrency)
                                projectedAccountBalances[dstAcc.id] = (projectedAccountBalances[dstAcc.id] ?: 0L) + inDst
                            }
                        }
                    }
                }
            }
        }

        // Apply actionable scheduled occurrences into daily curve & per-account projections
        for (occ in actionableOccurrences) {
            val remaining = occ.remainingAmountCents
            if (remaining <= 0L) continue
            val effectiveDay = if (occ.effectiveDateEpochDay < todayEpochDay) todayEpochDay else occ.effectiveDateEpochDay
            val inBase = CurrencyConverter.convertCents(remaining, occ.currency, baseCurrency, rates, baseCurrency)

            if (effectiveDay <= rangeEnd) {
                when (occ.type) {
                    TransactionType.INCOME -> {
                        if (occ.accountId in spendableIds) {
                            dailyInflows[effectiveDay] = (dailyInflows[effectiveDay] ?: 0L) + inBase
                        }
                    }
                    TransactionType.EXPENSE -> {
                        if (occ.accountId in spendableIds || accountMap[occ.accountId] == null) {
                            dailyOutflows[effectiveDay] = (dailyOutflows[effectiveDay] ?: 0L) + inBase
                        }
                    }
                    TransactionType.TRANSFER -> Unit
                }
            }

            if (effectiveDay <= accountProjectionHorizon) {
                val srcAcc = accountMap[occ.accountId]
                if (srcAcc != null) {
                    val inSrc = CurrencyConverter.convertCents(remaining, occ.currency, srcAcc.currency, rates, baseCurrency)
                    when (occ.type) {
                        TransactionType.INCOME -> projectedAccountBalances[srcAcc.id] = (projectedAccountBalances[srcAcc.id] ?: 0L) + inSrc
                        TransactionType.EXPENSE -> projectedAccountBalances[srcAcc.id] = (projectedAccountBalances[srcAcc.id] ?: 0L) - inSrc
                        TransactionType.TRANSFER -> Unit
                    }
                }
            }
        }

        // Build full map of daily spendable balances (past days computed via asOf, future days cumulative from today)
        val dailySpendableMap = linkedMapOf<Long, Long>()
        for (day in rangeStart until todayEpochDay) {
            val dayBalances = BalanceCalculator.computeAccountBalances(
                accounts = activeAccounts,
                transactions = transactions,
                rates = rates,
                baseCurrency = baseCurrency,
                asOfEpochDay = day,
            )
            dailySpendableMap[day] = activeAccounts.filter { it.isSpendable }.sumOf { acc ->
                CurrencyConverter.convertCents(
                    dayBalances[acc.id] ?: acc.initialBalanceCents,
                    acc.currency,
                    baseCurrency,
                    rates,
                    baseCurrency,
                )
            }
        }

        var runningBalance = availableBaseCents
        val timelinePoints = mutableListOf<ProjectionDayPoint>()
        var lowestBalance = Long.MAX_VALUE
        var lowestDay: Long? = null
        var riskDays = 0

        for (day in todayEpochDay..rangeEnd) {
            val inflow = dailyInflows[day] ?: 0L
            val outflow = dailyOutflows[day] ?: 0L
            runningBalance = runningBalance + inflow - outflow
            dailySpendableMap[day] = runningBalance

            if (runningBalance < lowestBalance) {
                lowestBalance = runningBalance
                lowestDay = day
            }
            val isRisk = runningBalance < 0L
            if (isRisk) riskDays++

            // Keep 31-day chart window (today..today+30) for crisp dashboard chart
            if (day <= todayEpochDay + 30L) {
                timelinePoints += ProjectionDayPoint(
                    epochDay = day,
                    balanceBaseCents = runningBalance,
                    inflowBaseCents = inflow,
                    outflowBaseCents = outflow,
                    hasIncomeMarker = inflow > 0L,
                    hasExpenseMarker = outflow > 0L,
                    isRiskZone = isRisk,
                )
            }
        }

        val finalLowest = if (lowestBalance == Long.MAX_VALUE) availableBaseCents else lowestBalance
        val projectionNarrativeEs = when {
            riskDays > 0 && lowestDay != null -> {
                val minStr = MoneyFormatters.formatMoney(finalLowest, baseCurrency, showDecimals)
                "Alerta: tu saldo proyectado entra en zona negativa ($minStr) alrededor del ${MoneyFormatters.formatShortDate(lowestDay)}."
            }
            timelinePoints.isNotEmpty() -> {
                val endPoint = timelinePoints.last()
                val endStr = MoneyFormatters.formatMoney(endPoint.balanceBaseCents, baseCurrency, showDecimals)
                "Tu saldo proyectado se mantiene positivo los próximos 30 días y cerraría en $endStr."
            }
            else -> "Agrega cuentas y pagos programados para visualizar tu proyección."
        }

        return ProjectionSnapshot(
            safeToSpend = safeResult,
            dailySpendableBalances = dailySpendableMap,
            timelinePoints = timelinePoints,
            projectedAccountBalances = projectedAccountBalances,
            lowestProjectedBalanceCents = finalLowest,
            lowestBalanceEpochDay = lowestDay,
            riskDaysCount = riskDays,
            projectionNarrativeEs = projectionNarrativeEs,
        )
    }
}
