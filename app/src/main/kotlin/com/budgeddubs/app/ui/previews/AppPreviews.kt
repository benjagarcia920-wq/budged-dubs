package com.budgeddubs.app.ui.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.AppSettingsEntity
import com.budgeddubs.app.data.db.BudgetEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.CreditCardEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.db.LoanEntity
import com.budgeddubs.app.data.db.ScheduleEntity
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.BudgetPeriod
import com.budgeddubs.app.data.model.CardStyle
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.data.model.RecurrenceFrequency
import com.budgeddubs.app.data.model.ThemeMode
import com.budgeddubs.app.data.model.ThemePalette
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.AnalyticsEngine
import com.budgeddubs.app.domain.BalanceCalculator
import com.budgeddubs.app.domain.RecurrenceEngine
import com.budgeddubs.app.domain.SafeToSpendEngine
import com.budgeddubs.app.ui.screens.BudgetsScreen
import com.budgeddubs.app.ui.screens.CalendarScreen
import com.budgeddubs.app.ui.screens.CardsLoansScreen
import com.budgeddubs.app.ui.screens.HomeScreen
import com.budgeddubs.app.ui.state.AppUiState
import com.budgeddubs.app.ui.theme.BudgedDubsTheme
import java.time.LocalDate

private object PreviewSampleData {
    private val today = LocalDate.of(2026, 6, 10)
    private val todayEpoch = today.toEpochDay()

    val accounts = listOf(
        AccountEntity(id = 1, name = "Cheques BBVA", type = AccountType.CHECKING, currency = "MXN", initialBalanceCents = 1_450_000L, isSpendable = true, colorHex = 0xFF2B5B84, iconName = "account_balance"),
        AccountEntity(id = 2, name = "Efectivo", type = AccountType.CASH, currency = "MXN", initialBalanceCents = 230_000L, isSpendable = true, colorHex = 0xFF1B6B5A, iconName = "payments"),
        AccountEntity(id = 3, name = "Fondo CETES", type = AccountType.SAVINGS, currency = "MXN", initialBalanceCents = 4_800_000L, isSpendable = false, colorHex = 0xFFB87D2E, iconName = "savings"),
        AccountEntity(id = 4, name = "Tarjeta Nu", type = AccountType.CREDIT_CARD, currency = "MXN", initialBalanceCents = -420_000L, isSpendable = false, colorHex = 0xFF76325C, iconName = "credit_card"),
    )

    val categories = listOf(
        CategoryEntity(id = 1, name = "Comida y despensa", iconName = "restaurant", colorHex = 0xFFC85A32, type = CategoryType.EXPENSE),
        CategoryEntity(id = 2, name = "Transporte", iconName = "directions_bus", colorHex = 0xFF2F6F8F, type = CategoryType.EXPENSE),
        CategoryEntity(id = 3, name = "Vivienda y renta", iconName = "home", colorHex = 0xFF6B4E71, type = CategoryType.EXPENSE),
        CategoryEntity(id = 4, name = "Servicios", iconName = "bolt", colorHex = 0xFFD18F26, type = CategoryType.EXPENSE),
        CategoryEntity(id = 5, name = "Nómina", iconName = "work", colorHex = 0xFF1F7A5A, type = CategoryType.INCOME),
    )

    val transactions = listOf(
        TransactionEntity(id = 1, title = "Quincena", amountCents = 1_650_000L, paidAmountCents = 1_650_000L, type = TransactionType.INCOME, dateEpochDay = todayEpoch - 9, accountId = 1, categoryId = 5, status = TransactionStatus.PAID, actualPaymentDateEpochDay = todayEpoch - 9),
        TransactionEntity(id = 2, title = "Despensa semanal", amountCents = 285_000L, paidAmountCents = 285_000L, type = TransactionType.EXPENSE, dateEpochDay = todayEpoch - 4, accountId = 1, categoryId = 1, status = TransactionStatus.PAID, actualPaymentDateEpochDay = todayEpoch - 4),
        TransactionEntity(id = 3, title = "Gasolina", amountCents = 95_000L, paidAmountCents = 95_000L, type = TransactionType.EXPENSE, dateEpochDay = todayEpoch - 2, accountId = 2, categoryId = 2, status = TransactionStatus.PAID, actualPaymentDateEpochDay = todayEpoch - 2),
        TransactionEntity(id = 4, title = "Despensa mes pasado", amountCents = 240_000L, paidAmountCents = 240_000L, type = TransactionType.EXPENSE, dateEpochDay = todayEpoch - 35, accountId = 1, categoryId = 1, status = TransactionStatus.PAID, actualPaymentDateEpochDay = todayEpoch - 35),
    )

    val schedules = listOf(
        ScheduleEntity(id = 1, title = "Quincena", type = TransactionType.INCOME, baseAmountCents = 1_650_000L, accountId = 1, categoryId = 5, frequency = RecurrenceFrequency.FIXED_DAY_OF_MONTH, fixedDayOfMonth = 15, startDateEpochDay = todayEpoch + 5),
        ScheduleEntity(id = 2, title = "Renta departamento", type = TransactionType.EXPENSE, baseAmountCents = 750_000L, accountId = 1, categoryId = 3, frequency = RecurrenceFrequency.MONTHLY, startDateEpochDay = todayEpoch + 2, reminderEnabled = true, reminderDaysBefore = 2),
        ScheduleEntity(id = 3, title = "Recibo CFE", type = TransactionType.EXPENSE, baseAmountCents = 89_000L, accountId = 1, categoryId = 4, frequency = RecurrenceFrequency.EVERY_N_MONTHS, interval = 2, startDateEpochDay = todayEpoch - 1, reminderEnabled = true),
    )

    val budgets = listOf(
        BudgetEntity(id = 1, categoryId = 1, period = BudgetPeriod.MONTHLY, limitAmountCents = 400_000L),
        BudgetEntity(id = 2, categoryId = 2, period = BudgetPeriod.MONTHLY, limitAmountCents = 120_000L),
    )

    val cards = listOf(
        CreditCardEntity(id = 1, accountId = 4, creditLimitCents = 2_000_000L, cutoffDay = 15, paymentDueDay = 5, manualMinimumPaymentCents = 65_000L, cardLastFour = "4821", networkLabel = "Mastercard"),
    )

    val loans = listOf(
        LoanEntity(id = 1, name = "Auto compacto", lender = "Financiera MX", principalCents = 18_000_000L, annualInterestRatePercent = 12.5, termMonths = 36, remainingBalanceCents = 11_200_000L, monthlyPaymentCents = 602_000L, startDateEpochDay = todayEpoch - 180, paymentAccountId = 1),
    )

    fun uiState(settings: AppSettingsEntity = AppSettingsEntity()): AppUiState {
        val rates = listOf(ExchangeRateEntity(fromCurrency = "USD", toCurrency = "MXN", rate = 18.0))
        val occs = RecurrenceEngine.resolveOccurrences(schedules, emptyList(), todayEpoch - 30, todayEpoch + 60, todayEpoch)
        val balances = BalanceCalculator.computeAccountBalances(accounts, transactions, rates, settings.baseCurrency)
        val projection = SafeToSpendEngine.calculate(accounts, transactions, occs, rates, settings.baseCurrency, todayEpoch)
        val analytics = AnalyticsEngine.compute(PeriodFilter.THIS_MONTH, accounts, categories, transactions, budgets, rates, settings.baseCurrency, today)
        return AppUiState(
            isLoading = false,
            settings = settings,
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            schedules = schedules,
            occurrences = occs,
            budgets = budgets,
            creditCards = cards,
            loans = loans,
            exchangeRates = rates,
            accountBalances = balances,
            projectedAccountBalances = projection.projectedAccountBalances,
            dailyProjectedBalances = projection.dailySpendableBalances,
            projection = projection,
            analytics = analytics,
            totalSpendableBaseCents = projection.safeToSpend.availableBaseCents,
            totalNetWorthBaseCents = balances.values.sum(),
        )
    }
}

@Preview(name = "Inicio - Jade Mineral (Claro)", showBackground = true, showSystemUi = true)
@Composable
fun PreviewInicioJadeClaro() {
    val settings = AppSettingsEntity(themePalette = ThemePalette.JADE_MINERAL, themeMode = ThemeMode.LIGHT)
    BudgedDubsTheme(settings = settings) {
        HomeScreen(
            uiState = PreviewSampleData.uiState(settings),
            selectedPeriod = PeriodFilter.THIS_MONTH,
            onPeriodSelected = {},
            onUpdateSettings = {},
            onOpenCalendar = {},
            onOpenAccounts = {},
            onOpenTransactions = {},
            onOpenScheduled = {},
            onOpenBudgets = {},
            onOpenCardsLoans = {},
            onOpenReports = {},
        )
    }
}

@Preview(name = "Inicio - Terracota Oaxaca (AMOLED)", showBackground = true, showSystemUi = true)
@Composable
fun PreviewInicioTerracotaAmoled() {
    val settings = AppSettingsEntity(
        themePalette = ThemePalette.TERRACOTA_OAXACA,
        themeMode = ThemeMode.AMOLED,
        cardStyle = CardStyle.TECHNICAL,
        customGreeting = "Mi Taller Financiero",
    )
    BudgedDubsTheme(settings = settings) {
        HomeScreen(
            uiState = PreviewSampleData.uiState(settings),
            selectedPeriod = PeriodFilter.THIS_MONTH,
            onPeriodSelected = {},
            onUpdateSettings = {},
            onOpenCalendar = {},
            onOpenAccounts = {},
            onOpenTransactions = {},
            onOpenScheduled = {},
            onOpenBudgets = {},
            onOpenCardsLoans = {},
            onOpenReports = {},
        )
    }
}

@Preview(name = "Calendario Mensual", showBackground = true, showSystemUi = true)
@Composable
fun PreviewCalendario() {
    val settings = AppSettingsEntity(themePalette = ThemePalette.INDIGO_TALAVERA, themeMode = ThemeMode.LIGHT)
    val state = PreviewSampleData.uiState(settings)
    BudgedDubsTheme(settings = settings) {
        CalendarScreen(
            transactions = state.transactions,
            occurrences = state.occurrences,
            creditCards = state.creditCards,
            accountBalances = state.accountBalances,
            dailyProjectedBalances = state.dailyProjectedBalances,
            accounts = state.accounts,
            categories = state.categories,
            baseCurrency = "MXN",
            onAddForDate = { _, _ -> },
            onEditTransaction = {},
            onPayTransaction = { _, _, _, _, _ -> },
            onPayOccurrence = { _, _, _, _, _ -> },
            onSkipOccurrence = { _, _ -> },
        )
    }
}

@Preview(name = "Tarjetas y Préstamos", showBackground = true, showSystemUi = true)
@Composable
fun PreviewTarjetasYPrestamos() {
    val settings = AppSettingsEntity(themePalette = ThemePalette.AMBAR_COPAL, themeMode = ThemeMode.DARK)
    val state = PreviewSampleData.uiState(settings)
    BudgedDubsTheme(settings = settings) {
        CardsLoansScreen(
            creditCards = state.creditCards,
            loans = state.loans,
            accounts = state.accounts,
            categories = state.categories,
            transactions = state.transactions,
            accountBalances = state.accountBalances,
            baseCurrency = "MXN",
            onSaveCard = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onDeleteCard = {},
            onPayCard = { _, _, _, _, _, _ -> },
            onSaveLoan = { _, _, _, _ -> },
            onRecordLoanPayment = { _, _, _, _, _ -> },
            onDeleteLoan = {},
            onDrillDownAccount = {},
        )
    }
}

@Preview(name = "Presupuestos", showBackground = true, showSystemUi = true)
@Composable
fun PreviewPresupuestos() {
    val settings = AppSettingsEntity(themePalette = ThemePalette.BOSQUE_PINO, themeMode = ThemeMode.LIGHT)
    val state = PreviewSampleData.uiState(settings)
    BudgedDubsTheme(settings = settings) {
        BudgetsScreen(
            budgetItems = state.analytics?.budgetProgress.orEmpty(),
            narrativeEs = state.analytics?.budgetNarrativeEs.orEmpty(),
            categories = state.categories,
            baseCurrency = "MXN",
            onSaveBudget = {},
            onDeleteBudget = {},
            onDrillDownCategory = {},
        )
    }
}
