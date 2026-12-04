package com.budgeddubs.app

import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.AppSettingsEntity
import com.budgeddubs.app.data.db.BankImportRuleEntity
import com.budgeddubs.app.data.db.BudgetEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.CreditCardEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.LoanEntity
import com.budgeddubs.app.data.db.ScheduleEntity
import com.budgeddubs.app.data.db.ScheduleOccurrenceEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.BudgetPeriod
import com.budgeddubs.app.data.model.CardStyle
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.OccurrenceStatus
import com.budgeddubs.app.data.model.RateSource
import com.budgeddubs.app.data.model.RecurrenceFrequency
import com.budgeddubs.app.data.model.ThemeMode
import com.budgeddubs.app.data.model.ThemePalette
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.data.repository.BackupSerializer
import com.budgeddubs.app.data.repository.FullBackupPayload
import com.budgeddubs.app.domain.BankCsvImporter
import com.budgeddubs.app.security.AppLockManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase6BackupSecurityAndBankCsvTest {

    @Test
    fun jsonBackup_roundTripReproducesExactDataAcrossAllEntities() {
        val original = FullBackupPayload(
            schemaVersion = 1,
            exportedAtEpochMillis = 1_750_000_000_000L,
            accounts = listOf(
                AccountEntity(id = 1, name = "Cheques BBVA", type = AccountType.CHECKING, currency = "MXN", initialBalanceCents = 450_000L, isSpendable = true),
                AccountEntity(id = 2, name = "Tarjeta Nu", type = AccountType.CREDIT_CARD, currency = "MXN", initialBalanceCents = -120_000L, isSpendable = false),
            ),
            categories = listOf(
                CategoryEntity(id = 1, name = "Comida", iconName = "restaurant", colorHex = 0xFFC85A32, type = CategoryType.EXPENSE),
                CategoryEntity(id = 2, name = "Nómina", iconName = "work", colorHex = 0xFF1F7A5A, type = CategoryType.INCOME),
            ),
            transactions = listOf(
                TransactionEntity(id = 10, title = "Despensa", amountCents = 85_000L, paidAmountCents = 85_000L, currency = "MXN", type = TransactionType.EXPENSE, dateEpochDay = 20_500L, accountId = 1, categoryId = 1, status = TransactionStatus.PAID, actualPaymentDateEpochDay = 20_500L, createdAtEpochMillis = 1_750_000_000_000L),
            ),
            schedules = listOf(
                ScheduleEntity(id = 5, title = "Renta", type = TransactionType.EXPENSE, baseAmountCents = 900_000L, currency = "MXN", accountId = 1, categoryId = 1, frequency = RecurrenceFrequency.FIXED_DAY_OF_MONTH, fixedDayOfMonth = 1, startDateEpochDay = 20_480L, reminderEnabled = true, reminderDaysBefore = 2, reminderHour = 8, reminderMinute = 30),
            ),
            occurrences = listOf(
                ScheduleOccurrenceEntity(id = 3, scheduleId = 5, originalDateEpochDay = 20_500L, effectiveDateEpochDay = 20_502L, overrideAmountCents = 920_000L, status = OccurrenceStatus.PARTIAL, paidAmountCents = 500_000L),
            ),
            creditCards = listOf(
                CreditCardEntity(id = 1, accountId = 2, creditLimitCents = 3_000_000L, cutoffDay = 15, paymentDueDay = 5, manualMinimumPaymentCents = 45_000L, cardLastFour = "4242", networkLabel = "Mastercard"),
            ),
            loans = listOf(
                LoanEntity(id = 1, name = "Auto", lender = "Banco Local", principalCents = 15_000_000L, annualInterestRatePercent = 11.5, termMonths = 36, remainingBalanceCents = 12_000_000L, monthlyPaymentCents = 495_000L, currency = "MXN", startDateEpochDay = 20_400L, paymentAccountId = 1, scheduleId = 5),
            ),
            budgets = listOf(
                BudgetEntity(id = 1, categoryId = 1, period = BudgetPeriod.MONTHLY, limitAmountCents = 400_000L, currency = "MXN"),
            ),
            exchangeRates = listOf(
                ExchangeRateEntity(id = 1, fromCurrency = "USD", toCurrency = "MXN", rate = 18.25, updatedAtEpochMillis = 1_750_000_000_000L, source = RateSource.MANUAL),
            ),
            bankImportRules = listOf(
                BankImportRuleEntity(id = 1, keyword = "OXXO", categoryId = 1, transactionType = TransactionType.EXPENSE),
            ),
            settings = AppSettingsEntity(
                baseCurrency = "MXN",
                onlineRatesEnabled = false,
                themePalette = ThemePalette.TERRACOTA_OAXACA,
                themeMode = ThemeMode.AMOLED,
                cardStyle = CardStyle.TECHNICAL,
                customGreeting = "Mi Taller",
            ),
        )

        val encoded = BackupSerializer.encode(original)
        val decoded = BackupSerializer.decode(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun csvExport_escapesCommasAndIncludesUtf8Bom() {
        val acc = AccountEntity(id = 1, name = "Cheques", type = AccountType.CHECKING)
        val cat = CategoryEntity(id = 1, name = "Comida, café", iconName = "restaurant", colorHex = 0xFF000000, type = CategoryType.EXPENSE)
        val tx = TransactionEntity(
            id = 1,
            title = "Tacos \"El Güero\", centro",
            amountCents = 15_000L,
            paidAmountCents = 15_000L,
            currency = "MXN",
            type = TransactionType.EXPENSE,
            dateEpochDay = LocalDate.of(2026, 5, 10).toEpochDay(),
            accountId = 1,
            categoryId = 1,
            note = "Con propina",
            status = TransactionStatus.PAID,
            actualPaymentDateEpochDay = LocalDate.of(2026, 5, 10).toEpochDay(),
        )

        val csv = BackupSerializer.buildTransactionsCsv(listOf(tx), listOf(acc), listOf(cat))
        assertTrue(csv.startsWith("\uFEFFFecha,Concepto"))
        assertTrue(csv.contains("\"Tacos \"\"El Güero\"\", centro\""))
        assertTrue(csv.contains("\"Comida, café\""))
        assertTrue(csv.contains("150.00"))
    }

    @Test
    fun appLockPinHash_verifiesCorrectPinAndRejectsWrongPin() {
        val salt = AppLockManager.generateSaltHex()
        val hash = AppLockManager.hashPin("2468", salt)
        assertTrue(AppLockManager.verifyPin("2468", salt, hash))
        assertFalse(AppLockManager.verifyPin("1234", salt, hash))
        assertFalse(AppLockManager.verifyPin("2468", "wrongsalt", hash))
    }

    @Test
    fun bankCsvImporter_parsesMexicanBankFormatsAndAppliesLocalKeywordRules() {
        val rules = listOf(
            BankImportRuleEntity(id = 1, keyword = "OXXO", categoryId = 10, transactionType = TransactionType.EXPENSE),
            BankImportRuleEntity(id = 2, keyword = "CFE", categoryId = 20, transactionType = TransactionType.EXPENSE),
            BankImportRuleEntity(id = 3, keyword = "NOMINA", categoryId = 30, transactionType = TransactionType.INCOME),
        )

        // Format A: Separate Cargo / Abono columns with DD/MM/YYYY
        val csvCargoAbono = """
            Fecha,Concepto,Cargo,Abono
            15/06/2026,"OXXO REFORMA CDMX",145.50,
            16/06/2026,"PAGO NOMINA EMPRESA",,18500.00
            18/06/2026,"RECIBO CFE SUMINISTRO","$890.00",
        """.trimIndent()

        val parsed = BankCsvImporter.parseCsv(csvCargoAbono, rules, defaultExpenseCategoryId = 99, defaultIncomeCategoryId = 88)
        assertEquals(3, parsed.size)

        assertEquals(14_550L, parsed[0].amountCents)
        assertEquals(TransactionType.EXPENSE, parsed[0].type)
        assertEquals(10L, parsed[0].matchedCategoryId)
        assertEquals("OXXO", parsed[0].matchedRuleKeyword)

        assertEquals(1_850_000L, parsed[1].amountCents)
        assertEquals(TransactionType.INCOME, parsed[1].type)
        assertEquals(30L, parsed[1].matchedCategoryId)

        assertEquals(89_000L, parsed[2].amountCents)
        assertEquals(20L, parsed[2].matchedCategoryId)
    }
}
