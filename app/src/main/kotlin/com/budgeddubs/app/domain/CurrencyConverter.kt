package com.budgeddubs.app.domain

import com.budgeddubs.app.data.db.ExchangeRateEntity
import kotlin.math.roundToLong

object CurrencyConverter {
    /**
     * Converts [amountCents] from [fromCurrency] to [toCurrency] using stored [rates].
     * Resolution order:
     * 1. Same currency -> 1.0
     * 2. Direct stored rate (from -> to)
     * 3. Inverse stored rate (to -> from)
     * 4. Pivot through [baseCurrency] (or USD/MXN) if both legs exist
     * 5. Fallback 1.0 if no rate exists yet
     */
    fun findRate(
        fromCurrency: String,
        toCurrency: String,
        rates: List<ExchangeRateEntity>,
        baseCurrency: String = "MXN",
    ): Double? {
        val from = fromCurrency.uppercase()
        val to = toCurrency.uppercase()
        if (from == to) return 1.0

        rates.firstOrNull {
            it.fromCurrency.equals(from, ignoreCase = true) &&
                it.toCurrency.equals(to, ignoreCase = true) &&
                it.rate > 0.0
        }?.let { return it.rate }

        rates.firstOrNull {
            it.fromCurrency.equals(to, ignoreCase = true) &&
                it.toCurrency.equals(from, ignoreCase = true) &&
                it.rate > 0.0
        }?.let { return 1.0 / it.rate }

        val pivots = listOf(baseCurrency.uppercase(), "USD", "MXN", "EUR").distinct()
        for (pivot in pivots) {
            if (pivot == from || pivot == to) continue
            val toPivot = directOrInverse(from, pivot, rates) ?: continue
            val pivotToTarget = directOrInverse(pivot, to, rates) ?: continue
            return toPivot * pivotToTarget
        }
        return null
    }

    private fun directOrInverse(
        from: String,
        to: String,
        rates: List<ExchangeRateEntity>,
    ): Double? {
        rates.firstOrNull {
            it.fromCurrency.equals(from, ignoreCase = true) &&
                it.toCurrency.equals(to, ignoreCase = true) &&
                it.rate > 0.0
        }?.let { return it.rate }

        rates.firstOrNull {
            it.fromCurrency.equals(to, ignoreCase = true) &&
                it.toCurrency.equals(from, ignoreCase = true) &&
                it.rate > 0.0
        }?.let { return 1.0 / it.rate }

        return null
    }

    fun convertCents(
        amountCents: Long,
        fromCurrency: String,
        toCurrency: String,
        rates: List<ExchangeRateEntity>,
        baseCurrency: String = "MXN",
    ): Long {
        if (amountCents == 0L || fromCurrency.equals(toCurrency, ignoreCase = true)) {
            return amountCents
        }
        val rate = findRate(fromCurrency, toCurrency, rates, baseCurrency) ?: return amountCents
        return (amountCents.toDouble() * rate).roundToLong()
    }
}
