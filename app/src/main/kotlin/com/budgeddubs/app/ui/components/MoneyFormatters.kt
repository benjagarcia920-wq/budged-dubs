package com.budgeddubs.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object MoneyFormatters {
    val localeEsMx: Locale = Locale.forLanguageTag("es-MX")

    val supportedCurrencies: List<Pair<String, String>> = listOf(
        "MXN" to "Peso mexicano (MXN)",
        "USD" to "Dólar estadounidense (USD)",
        "EUR" to "Euro (EUR)",
        "CAD" to "Dólar canadiense (CAD)",
        "GBP" to "Libra esterlina (GBP)",
        "COP" to "Peso colombiano (COP)",
        "CLP" to "Peso chileno (CLP)",
        "ARS" to "Peso argentino (ARS)",
        "BRL" to "Real brasileño (BRL)",
        "JPY" to "Yen japonés (JPY)",
    )

    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd/MM", localeEsMx)
    private val mediumDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", localeEsMx)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", localeEsMx)
    private val dayMonthShortFormatter = DateTimeFormatter.ofPattern("dd MMM", localeEsMx)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", localeEsMx)

    fun formatMoney(
        cents: Long,
        currencyCode: String = "MXN",
        showDecimals: Boolean = true,
        showCodeWhenForeign: String? = null,
        showPlusSign: Boolean = false,
    ): String {
        val amount = cents / 100.0
        val nf = NumberFormat.getCurrencyInstance(localeEsMx)
        runCatching {
            nf.currency = Currency.getInstance(currencyCode.uppercase())
        }
        if (showDecimals) {
            nf.minimumFractionDigits = 2
            nf.maximumFractionDigits = 2
        } else {
            nf.minimumFractionDigits = 0
            nf.maximumFractionDigits = 0
        }
        val formatted = nf.format(abs(amount))
        val prefix = when {
            cents < 0 -> "-"
            showPlusSign && cents > 0 -> "+"
            else -> ""
        }
        val suffix = if (showCodeWhenForeign != null && !currencyCode.equals(showCodeWhenForeign, ignoreCase = true)) {
            " ${currencyCode.uppercase()}"
        } else {
            ""
        }
        return "$prefix$formatted$suffix"
    }

    fun parseAmountToCents(raw: String): Long? {
        val cleaned = raw.trim()
            .replace("$", "")
            .replace(",", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value < 0) return null
        return (value * 100.0).roundToLong()
    }

    fun formatShortDate(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(shortDateFormatter)

    fun formatMediumDate(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(mediumDateFormatter)

    fun formatDayMonth(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(dayMonthShortFormatter)

    fun formatMonthYear(date: LocalDate): String =
        date.format(monthYearFormatter).replaceFirstChar { it.titlecase(localeEsMx) }

    fun formatTimestamp(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(dateTimeFormatter)

    fun iconForName(name: String): ImageVector = when (name) {
        "restaurant" -> Icons.Rounded.Restaurant
        "directions_bus" -> Icons.Rounded.DirectionsBus
        "home" -> Icons.Rounded.Home
        "bolt" -> Icons.Rounded.Bolt
        "medical_services" -> Icons.Rounded.MedicalServices
        "movie" -> Icons.Rounded.Movie
        "shopping_bag" -> Icons.Rounded.ShoppingBag
        "school" -> Icons.Rounded.School
        "subscriptions" -> Icons.Rounded.Subscriptions
        "credit_score" -> Icons.Rounded.CreditScore
        "pets" -> Icons.Rounded.Pets
        "work" -> Icons.Rounded.Work
        "storefront" -> Icons.Rounded.Storefront
        "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
        "redeem" -> Icons.Rounded.Redeem
        "add_card" -> Icons.Rounded.AddCard
        "payments" -> Icons.Rounded.Payments
        "account_balance" -> Icons.Rounded.AccountBalance
        "savings" -> Icons.Rounded.Savings
        "credit_card" -> Icons.Rounded.CreditCard
        "account_balance_wallet" -> Icons.Rounded.AccountBalanceWallet
        "star" -> Icons.Rounded.Star
        "diamond" -> Icons.Rounded.Diamond
        "flight" -> Icons.Rounded.Flight
        "directions_car" -> Icons.Rounded.DirectionsCar
        "favorite" -> Icons.Rounded.Favorite
        "shield" -> Icons.Rounded.Shield
        "workspace_premium" -> Icons.Rounded.WorkspacePremium
        "local_cafe" -> Icons.Rounded.LocalCafe
        else -> Icons.Rounded.Category
    }

    val cardAndAccountSymbols: List<Pair<String, String>> = listOf(
        "credit_card" to "Tarjeta",
        "star" to "Estrella",
        "diamond" to "Diamante",
        "workspace_premium" to "Premium",
        "flight" to "Viajes",
        "shopping_bag" to "Compras",
        "bolt" to "Rayo",
        "directions_car" to "Auto",
        "local_cafe" to "Diario",
        "favorite" to "Favorita",
        "shield" to "Respaldo",
        "home" to "Casa",
        "payments" to "Efectivo",
        "account_balance" to "Banco",
        "savings" to "Ahorro",
        "account_balance_wallet" to "Cartera",
    )

    val availableIcons: List<Pair<String, String>> = listOf(
        "restaurant" to "Comida",
        "directions_bus" to "Transporte",
        "home" to "Casa",
        "bolt" to "Servicios",
        "medical_services" to "Salud",
        "movie" to "Ocio",
        "shopping_bag" to "Compras",
        "school" to "Educación",
        "subscriptions" to "Suscripciones",
        "credit_score" to "Deudas",
        "pets" to "Mascotas",
        "work" to "Nómina",
        "storefront" to "Negocio",
        "trending_up" to "Inversión",
        "redeem" to "Regalo",
        "payments" to "Efectivo",
        "account_balance" to "Banco",
        "savings" to "Ahorro",
        "credit_card" to "Tarjeta",
        "account_balance_wallet" to "Cartera",
        "category" to "General",
    )

    val swatchColors: List<Long> = listOf(
        0xFF1B6B5A,
        0xFFC85A32,
        0xFF22428F,
        0xFF76325C,
        0xFFD18F26,
        0xFFBF3B4B,
        0xFF007687,
        0xFF5B4987,
        0xFF2B2926,
        0xFF6B3E26,
        0xFF1E5239,
        0xFF2F6F8F,
        0xFFA24B6B,
        0xFF6E8B3D,
        0xFFD14D3F,
        0xFF637074,
    )
}
