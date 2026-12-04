package com.budgeddubs.app.data.network

import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.model.RateSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

/**
 * MÓDULO ÚNICO DE RED DE BUDGED DUBS.
 *
 * Política de privacidad estricta (sección 7):
 * - Desactivado por defecto ([onlineRatesEnabled] == false).
 * - Si está desactivado, jamás abre una conexión ni genera tráfico de red.
 * - Usa únicamente HttpURLConnection estándar de Android (cero SDKs de red de terceros).
 * - Solo envía el código de moneda base (ej. "MXN") a una API pública sin clave.
 * - Nunca envía datos del usuario, saldos ni identificadores.
 */
object ExchangeRateNetworkClient {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchRatesForBase(
        baseCurrency: String,
        targetCurrencies: Set<String>,
        onlineRatesEnabled: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ): Result<List<ExchangeRateEntity>> {
        if (!onlineRatesEnabled) {
            return Result.failure(
                IllegalStateException("La actualización por internet está desactivada en Ajustes. No se realizó ninguna conexión.")
            )
        }

        val normalizedBase = baseCurrency.uppercase().filter { it.isLetter() }.take(3)
        if (normalizedBase.length != 3) {
            return Result.failure(IllegalArgumentException("Código de moneda base inválido."))
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://open.er-api.com/v6/latest/$normalizedBase")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/json")
                    useCaches = false
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("Servicio de tipos de cambio respondió código $code")
                    }
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseRatesJson(
                        jsonBody = body,
                        baseCurrency = normalizedBase,
                        targetCurrencies = targetCurrencies,
                        nowMillis = nowMillis,
                    )
                } finally {
                    conn.disconnect()
                }
            }
        }
    }

    /**
     * Parses a public open.er-api JSON response where rates are 1 BASE -> X TARGET,
     * storing entries as (from = FOREIGN, to = BASE, rate = 1 / X) so users see directly
     * "1 USD = 18.00 MXN" cleanly.
     */
    internal fun parseRatesJson(
        jsonBody: String,
        baseCurrency: String,
        targetCurrencies: Set<String>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<ExchangeRateEntity> {
        val root = json.parseToJsonElement(jsonBody).jsonObject
        val ratesObj = root["rates"]?.jsonObject
            ?: throw IllegalStateException("Respuesta sin campo 'rates'")

        val wanted = targetCurrencies.map { it.uppercase() }.filter { it != baseCurrency.uppercase() }.toSet()
        val result = mutableListOf<ExchangeRateEntity>()
        for (code in wanted) {
            val baseToForeign = ratesObj[code]?.jsonPrimitive?.doubleOrNull ?: continue
            if (baseToForeign <= 0.0) continue
            val foreignToBase = 1.0 / baseToForeign
            result += ExchangeRateEntity(
                fromCurrency = code,
                toCurrency = baseCurrency.uppercase(),
                rate = foreignToBase,
                updatedAtEpochMillis = nowMillis,
                source = RateSource.INTERNET,
            )
        }
        return result
    }
}
