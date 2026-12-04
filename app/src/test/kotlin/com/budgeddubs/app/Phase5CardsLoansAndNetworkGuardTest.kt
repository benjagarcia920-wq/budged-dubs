package com.budgeddubs.app

import com.budgeddubs.app.data.model.RateSource
import com.budgeddubs.app.data.network.ExchangeRateNetworkClient
import com.budgeddubs.app.domain.LoanCalculator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase5CardsLoansAndNetworkGuardTest {

    @Test
    fun loanCalculator_computesZeroInterestAndAmortizedInterestPayments() {
        // $12,000 over 12 months with no interest = $1,000/month (100,000 cents)
        assertEquals(100_000L, LoanCalculator.calculateMonthlyPaymentCents(1_200_000L, null, 12))
        assertEquals(100_000L, LoanCalculator.calculateMonthlyPaymentCents(1_200_000L, 0.0, 12))

        // $100,000 MXN at 12% annual over 12 months -> ~$8,884.88/month (888,488 cents)
        val amortized = LoanCalculator.calculateMonthlyPaymentCents(10_000_000L, 12.0, 12)
        assertTrue("Expected ~888488 cents, got $amortized", amortized in 888_400L..888_600L)
    }

    @Test
    fun nextMonthlyDate_clampsSafelyInShortMonths() {
        val from = LocalDate.of(2025, 2, 10)
        // Day 31 in Feb 2025 -> Feb 28
        assertEquals(LocalDate.of(2025, 2, 28), LoanCalculator.nextMonthlyDate(31, from))
        // Day 5 when already Feb 10 -> Mar 5
        assertEquals(LocalDate.of(2025, 3, 5), LoanCalculator.nextMonthlyDate(5, from))
    }

    @Test
    fun exchangeRateNetworkClient_strictlyRefusesNetworkWhenDisabled() = runTest {
        val result = ExchangeRateNetworkClient.fetchRatesForBase(
            baseCurrency = "MXN",
            targetCurrencies = setOf("USD", "EUR"),
            onlineRatesEnabled = false,
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("desactivada", ignoreCase = true) == true)
    }

    @Test
    fun exchangeRateNetworkClient_parsesOpenErApiJsonToForeignPerBaseRates() {
        // 1 MXN = 0.05 USD -> 1 USD = 20.0 MXN
        val sampleJson = """{"result":"success","base_code":"MXN","rates":{"MXN":1.0,"USD":0.05,"EUR":0.04}}"""
        val parsed = ExchangeRateNetworkClient.parseRatesJson(
            jsonBody = sampleJson,
            baseCurrency = "MXN",
            targetCurrencies = setOf("USD", "EUR"),
            nowMillis = 1_700_000_000_000L,
        )
        assertEquals(2, parsed.size)
        val usd = parsed.first { it.fromCurrency == "USD" }
        val eur = parsed.first { it.fromCurrency == "EUR" }
        assertEquals("MXN", usd.toCurrency)
        assertEquals(20.0, usd.rate, 0.0001)
        assertEquals(25.0, eur.rate, 0.0001)
        assertEquals(RateSource.INTERNET, usd.source)
    }
}
