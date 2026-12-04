package com.budgeddubs.app.data.repository

import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.AppSettingsEntity
import com.budgeddubs.app.data.db.BankImportRuleEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.RateSource
import com.budgeddubs.app.data.model.TransactionType

object SeedData {

    fun defaultSettings(): AppSettingsEntity = AppSettingsEntity()

    fun defaultAccounts(): List<AccountEntity> = listOf(
        AccountEntity(
            name = "Efectivo",
            type = AccountType.CASH,
            currency = "MXN",
            initialBalanceCents = 0L,
            isSpendable = true,
            colorHex = 0xFF1B6B5A,
            iconName = "payments",
            sortOrder = 0,
        ),
        AccountEntity(
            name = "Cuenta bancaria",
            type = AccountType.CHECKING,
            currency = "MXN",
            initialBalanceCents = 0L,
            isSpendable = true,
            colorHex = 0xFF2B5B84,
            iconName = "account_balance",
            sortOrder = 1,
        ),
        AccountEntity(
            name = "Ahorro",
            type = AccountType.SAVINGS,
            currency = "MXN",
            initialBalanceCents = 0L,
            isSpendable = false,
            colorHex = 0xFFB87D2E,
            iconName = "savings",
            sortOrder = 2,
        ),
    )

    fun defaultCategories(): List<CategoryEntity> = listOf(
        // Gastos
        CategoryEntity(name = "Comida y despensa", iconName = "restaurant", colorHex = 0xFFC85A32, type = CategoryType.EXPENSE, sortOrder = 0),
        CategoryEntity(name = "Transporte", iconName = "directions_bus", colorHex = 0xFF2F6F8F, type = CategoryType.EXPENSE, sortOrder = 1),
        CategoryEntity(name = "Vivienda y renta", iconName = "home", colorHex = 0xFF6B4E71, type = CategoryType.EXPENSE, sortOrder = 2),
        CategoryEntity(name = "Servicios (luz, agua, internet)", iconName = "bolt", colorHex = 0xFFD18F26, type = CategoryType.EXPENSE, sortOrder = 3),
        CategoryEntity(name = "Salud", iconName = "medical_services", colorHex = 0xFFBF3B4B, type = CategoryType.EXPENSE, sortOrder = 4),
        CategoryEntity(name = "Entretenimiento", iconName = "movie", colorHex = 0xFF7B5EA7, type = CategoryType.EXPENSE, sortOrder = 5),
        CategoryEntity(name = "Compras", iconName = "shopping_bag", colorHex = 0xFF3E7C67, type = CategoryType.EXPENSE, sortOrder = 6),
        CategoryEntity(name = "Educación", iconName = "school", colorHex = 0xFF3C6E91, type = CategoryType.EXPENSE, sortOrder = 7),
        CategoryEntity(name = "Suscripciones", iconName = "subscriptions", colorHex = 0xFFA24B6B, type = CategoryType.EXPENSE, sortOrder = 8),
        CategoryEntity(name = "Deudas y préstamos", iconName = "credit_score", colorHex = 0xFF8C4A32, type = CategoryType.EXPENSE, sortOrder = 9),
        CategoryEntity(name = "Mascotas", iconName = "pets", colorHex = 0xFF6E8B3D, type = CategoryType.EXPENSE, sortOrder = 10),
        CategoryEntity(name = "Otros gastos", iconName = "category", colorHex = 0xFF637074, type = CategoryType.EXPENSE, sortOrder = 11),
        // Ingresos
        CategoryEntity(name = "Nómina / Sueldo", iconName = "work", colorHex = 0xFF1F7A5A, type = CategoryType.INCOME, sortOrder = 20),
        CategoryEntity(name = "Freelance / Negocio", iconName = "storefront", colorHex = 0xFF2B7A78, type = CategoryType.INCOME, sortOrder = 21),
        CategoryEntity(name = "Rendimientos", iconName = "trending_up", colorHex = 0xFF3A8659, type = CategoryType.INCOME, sortOrder = 22),
        CategoryEntity(name = "Reembolsos", iconName = "redeem", colorHex = 0xFF4D7C8A, type = CategoryType.INCOME, sortOrder = 23),
        CategoryEntity(name = "Otros ingresos", iconName = "add_card", colorHex = 0xFF567D46, type = CategoryType.INCOME, sortOrder = 24),
    )

    fun defaultManualRates(): List<ExchangeRateEntity> = listOf(
        ExchangeRateEntity(fromCurrency = "USD", toCurrency = "MXN", rate = 18.0, source = RateSource.MANUAL),
        ExchangeRateEntity(fromCurrency = "EUR", toCurrency = "MXN", rate = 19.5, source = RateSource.MANUAL),
        ExchangeRateEntity(fromCurrency = "CAD", toCurrency = "MXN", rate = 13.0, source = RateSource.MANUAL),
    )

    fun defaultBankImportRules(categories: List<CategoryEntity>): List<BankImportRuleEntity> {
        fun catId(prefix: String): Long? =
            categories.firstOrNull { it.name.startsWith(prefix, ignoreCase = true) }?.id

        val rules = mutableListOf<BankImportRuleEntity>()
        catId("Comida")?.let { id ->
            listOf("OXXO", "WALMART", "SORIANA", "CHEDRAUI", "HEB", "UBER EATS", "RAPPI", "STARBUCKS", "COSTCO").forEach { kw ->
                rules += BankImportRuleEntity(keyword = kw, categoryId = id, transactionType = TransactionType.EXPENSE)
            }
        }
        catId("Transporte")?.let { id ->
            listOf("UBER TRIP", "DIDI", "PEMEX", "GASOLINERA", "TAG PASE", "METRO").forEach { kw ->
                rules += BankImportRuleEntity(keyword = kw, categoryId = id, transactionType = TransactionType.EXPENSE)
            }
        }
        catId("Servicios")?.let { id ->
            listOf("CFE", "TELMEX", "IZZI", "TOTALPLAY", "TELCEL", "AT&T").forEach { kw ->
                rules += BankImportRuleEntity(keyword = kw, categoryId = id, transactionType = TransactionType.EXPENSE)
            }
        }
        catId("Suscripciones")?.let { id ->
            listOf("NETFLIX", "SPOTIFY", "AMAZON PRIME", "YOUTUBE", "DISNEY", "APPLE.COM").forEach { kw ->
                rules += BankImportRuleEntity(keyword = kw, categoryId = id, transactionType = TransactionType.EXPENSE)
            }
        }
        catId("Nómina")?.let { id ->
            listOf("NOMINA", "DEPOSITO SALARIO", "PAGO QUINCENA").forEach { kw ->
                rules += BankImportRuleEntity(keyword = kw, categoryId = id, transactionType = TransactionType.INCOME)
            }
        }
        return rules
    }
}
