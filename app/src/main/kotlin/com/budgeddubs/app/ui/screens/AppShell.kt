package com.budgeddubs.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budgeddubs.app.data.db.TransactionEntity
import com.budgeddubs.app.ui.components.QuickEntrySheet
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.state.AppViewModel
import java.time.LocalDate

enum class AppDestination(val labelEs: String) {
    HOME("Inicio"),
    CALENDAR("Calendario"),
    TRANSACTIONS("Movimientos"),
    ACCOUNTS("Cuentas"),
    SCHEDULED("Programados"),
    BUDGETS("Presupuestos"),
    CARDS_LOANS("Tarjetas y préstamos"),
    REPORTS("Reportes"),
    SETTINGS("Ajustes"),
    MORE("Más"),
}

@Composable
fun AppShell(
    viewModel: AppViewModel,
    launchQuickEntryType: com.budgeddubs.app.data.model.TransactionType? = null,
    onConsumeLaunchQuickEntry: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDest by remember { mutableStateOf(AppDestination.HOME) }
    var txFilters by remember { mutableStateOf(TransactionFilters()) }
    var showQuickEntry by remember { mutableStateOf(false) }
    var quickEntryDate by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var quickEntryInitialType by remember { mutableStateOf(com.budgeddubs.app.data.model.TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    androidx.compose.runtime.LaunchedEffect(launchQuickEntryType) {
        if (launchQuickEntryType != null) {
            editingTransaction = null
            quickEntryDate = LocalDate.now().toEpochDay()
            quickEntryInitialType = launchQuickEntryType
            showQuickEntry = true
            onConsumeLaunchQuickEntry()
        }
    }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTransaction = null
                    quickEntryDate = LocalDate.now().toEpochDay()
                    showQuickEntry = true
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Registro rápido")
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentDest == AppDestination.HOME,
                    onClick = { currentDest = AppDestination.HOME },
                    icon = { Icon(Icons.Rounded.Dashboard, contentDescription = null) },
                    label = { Text("Inicio") },
                )
                NavigationBarItem(
                    selected = currentDest == AppDestination.CALENDAR,
                    onClick = { currentDest = AppDestination.CALENDAR },
                    icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                    label = { Text("Calendario") },
                )
                NavigationBarItem(
                    selected = currentDest == AppDestination.TRANSACTIONS,
                    onClick = { currentDest = AppDestination.TRANSACTIONS },
                    icon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null) },
                    label = { Text("Movimientos") },
                )
                NavigationBarItem(
                    selected = currentDest == AppDestination.ACCOUNTS,
                    onClick = { currentDest = AppDestination.ACCOUNTS },
                    icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                    label = { Text("Cuentas") },
                )
                NavigationBarItem(
                    selected = currentDest in listOf(
                        AppDestination.MORE,
                        AppDestination.SCHEDULED,
                        AppDestination.BUDGETS,
                        AppDestination.CARDS_LOANS,
                        AppDestination.REPORTS,
                        AppDestination.SETTINGS,
                    ),
                    onClick = { currentDest = AppDestination.MORE },
                    icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                    label = { Text("Más") },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentDest) {
                AppDestination.HOME -> HomeScreen(
                    uiState = uiState,
                    selectedPeriod = uiState.selectedPeriod,
                    onPeriodSelected = viewModel::selectPeriod,
                    onUpdateSettings = viewModel::updateSettings,
                    onOpenCalendar = { currentDest = AppDestination.CALENDAR },
                    onOpenAccounts = { currentDest = AppDestination.ACCOUNTS },
                    onOpenTransactions = { filters ->
                        txFilters = filters
                        currentDest = AppDestination.TRANSACTIONS
                    },
                    onOpenScheduled = { currentDest = AppDestination.SCHEDULED },
                    onOpenBudgets = { currentDest = AppDestination.BUDGETS },
                    onOpenCardsLoans = { currentDest = AppDestination.CARDS_LOANS },
                    onOpenReports = { currentDest = AppDestination.REPORTS },
                )
                AppDestination.BUDGETS -> BudgetsScreen(
                    budgetItems = uiState.analytics?.budgetProgress.orEmpty(),
                    narrativeEs = uiState.analytics?.budgetNarrativeEs ?: "",
                    categories = uiState.categories,
                    baseCurrency = uiState.settings.baseCurrency,
                    onSaveBudget = viewModel::saveBudget,
                    onDeleteBudget = viewModel::deleteBudget,
                    onDrillDownCategory = { catId ->
                        txFilters = TransactionFilters(categoryId = catId, period = uiState.selectedPeriod)
                        currentDest = AppDestination.TRANSACTIONS
                    },
                )
                AppDestination.CARDS_LOANS -> CardsLoansScreen(
                    creditCards = uiState.creditCards,
                    loans = uiState.loans,
                    accounts = uiState.accounts,
                    categories = uiState.categories,
                    transactions = uiState.transactions,
                    accountBalances = uiState.accountBalances,
                    accountFlows = uiState.analytics?.accountFlows?.associateBy { it.account.id }.orEmpty(),
                    baseCurrency = uiState.settings.baseCurrency,
                    onSaveCard = viewModel::saveCreditCardWithAccount,
                    onDeleteCard = viewModel::deleteCreditCard,
                    onPayCard = viewModel::payCreditCard,
                    onSaveLoan = viewModel::saveLoanWithSchedule,
                    onRecordLoanPayment = viewModel::recordLoanPayment,
                    onDeleteLoan = viewModel::deleteLoan,
                    onDrillDownAccount = { accId ->
                        txFilters = TransactionFilters(accountId = accId)
                        currentDest = AppDestination.TRANSACTIONS
                    },
                    onOpenGeneralHistory = {
                        txFilters = TransactionFilters()
                        currentDest = AppDestination.TRANSACTIONS
                    },
                )
                AppDestination.REPORTS -> if (uiState.analytics != null) {
                    ReportsScreen(
                        analytics = uiState.analytics!!,
                        baseCurrency = uiState.settings.baseCurrency,
                        selectedPeriod = uiState.selectedPeriod,
                        onPeriodSelected = viewModel::selectPeriod,
                        onDrillDownCategory = { catId ->
                            txFilters = TransactionFilters(categoryId = catId, period = uiState.selectedPeriod)
                            currentDest = AppDestination.TRANSACTIONS
                        },
                        onDrillDownAccount = { accId ->
                            txFilters = TransactionFilters(accountId = accId, period = uiState.selectedPeriod)
                            currentDest = AppDestination.TRANSACTIONS
                        },
                    )
                }
                AppDestination.SETTINGS -> SettingsScreen(
                    settings = uiState.settings,
                    accounts = uiState.accounts,
                    categories = uiState.categories,
                    exchangeRates = uiState.exchangeRates,
                    bankImportRules = uiState.bankImportRules,
                    statusMessage = uiState.statusMessage,
                    onClearStatusMessage = viewModel::clearStatusMessage,
                    onUpdateSettings = viewModel::updateSettings,
                    onSaveExchangeRate = viewModel::saveExchangeRate,
                    onDeleteExchangeRate = viewModel::deleteExchangeRate,
                    onRefreshOnlineRates = viewModel::refreshOnlineRates,
                    onExportJsonToText = viewModel::exportJsonToText,
                    onExportCsvToText = viewModel::exportCsvToText,
                    onImportJsonFromText = viewModel::importJsonFromText,
                    onSaveBankRule = viewModel::saveBankImportRule,
                    onDeleteBankRule = viewModel::deleteBankImportRule,
                    onImportBankCsvRows = viewModel::importBankCsvRows,
                )
                AppDestination.CALENDAR -> CalendarScreen(
                    transactions = uiState.transactions,
                    occurrences = uiState.occurrences,
                    creditCards = uiState.creditCards,
                    accountBalances = uiState.accountBalances,
                    dailyProjectedBalances = uiState.dailyProjectedBalances,
                    accounts = uiState.accounts,
                    categories = uiState.categories,
                    baseCurrency = uiState.settings.baseCurrency,
                    onAddForDate = { day, type ->
                        editingTransaction = null
                        quickEntryDate = day
                        quickEntryInitialType = type
                        showQuickEntry = true
                    },
                    onOpenCardsLoans = { currentDest = AppDestination.CARDS_LOANS },
                    onEditTransaction = {
                        editingTransaction = it
                        showQuickEntry = true
                    },
                    onPayTransaction = viewModel::payStandaloneTransaction,
                    onPayOccurrence = viewModel::payOccurrence,
                    onSkipOccurrence = viewModel::skipOccurrence,
                )
                AppDestination.TRANSACTIONS -> TransactionsScreen(
                    transactions = uiState.transactions,
                    accounts = uiState.accounts,
                    categories = uiState.categories,
                    baseCurrency = uiState.settings.baseCurrency,
                    filters = txFilters,
                    onFiltersChange = { txFilters = it },
                    onEditTransaction = {
                        editingTransaction = it
                        showQuickEntry = true
                    },
                    onDeleteTransaction = viewModel::deleteTransaction,
                    onPayTransaction = viewModel::payStandaloneTransaction,
                )
                AppDestination.ACCOUNTS -> AccountsScreen(
                    accounts = uiState.accounts,
                    accountBalances = uiState.accountBalances,
                    projectedAccountBalances = uiState.projectedAccountBalances,
                    totalSpendableBaseCents = uiState.totalSpendableBaseCents,
                    totalNetWorthBaseCents = uiState.totalNetWorthBaseCents,
                    baseCurrency = uiState.settings.baseCurrency,
                    categories = uiState.categories,
                    onSaveAccount = viewModel::saveAccount,
                    onDeleteAccount = viewModel::deleteAccount,
                    onSaveCategory = viewModel::saveCategory,
                    onDeleteCategory = viewModel::deleteCategory,
                    onAccountClick = { accId ->
                        txFilters = TransactionFilters(accountId = accId)
                        currentDest = AppDestination.TRANSACTIONS
                    },
                    onStartTransfer = {
                        editingTransaction = null
                        quickEntryDate = LocalDate.now().toEpochDay()
                        quickEntryInitialType = com.budgeddubs.app.data.model.TransactionType.TRANSFER
                        showQuickEntry = true
                    },
                )
                AppDestination.SCHEDULED -> ScheduledScreen(
                    schedules = uiState.schedules,
                    upcomingOccurrences = uiState.occurrences,
                    accounts = uiState.accounts,
                    categories = uiState.categories,
                    exchangeRates = uiState.exchangeRates,
                    baseCurrency = uiState.settings.baseCurrency,
                    onSaveSchedule = viewModel::saveSchedule,
                    onSaveBatchTransactions = viewModel::saveBatchTransactions,
                    onDeleteSchedule = viewModel::deleteSchedule,
                    onPayOccurrence = viewModel::payOccurrence,
                    onSkipOccurrence = viewModel::skipOccurrence,
                    onMoveOccurrence = viewModel::moveOccurrence,
                    onEditOccurrenceWithScope = viewModel::editOccurrenceWithScope,
                )
                else -> MoreHubScreen(onNavigate = { currentDest = it })
            }
        }
    }

    if (showQuickEntry) {
        QuickEntrySheet(
            accounts = uiState.accounts,
            categories = uiState.categories,
            baseCurrency = uiState.settings.baseCurrency,
            initialDateEpochDay = quickEntryDate,
            initialType = quickEntryInitialType,
            editingTransaction = editingTransaction,
            onDismiss = {
                showQuickEntry = false
                editingTransaction = null
            },
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                showQuickEntry = false
                editingTransaction = null
            },
        )
    }
}

@Composable
private fun MoreHubScreen(
    onNavigate: (AppDestination) -> Unit,
) {
    val items = listOf(
        Triple(AppDestination.SCHEDULED, Icons.Rounded.EventRepeat, "Pagos e ingresos recurrentes, excepciones y recordatorios"),
        Triple(AppDestination.BUDGETS, Icons.Rounded.PieChart, "Presupuestos mensuales y anuales por categoría"),
        Triple(AppDestination.CARDS_LOANS, Icons.Rounded.CreditCard, "Tarjetas de crédito, corte, límite y préstamos"),
        Triple(AppDestination.REPORTS, Icons.Rounded.BarChart, "Reportes por periodo, categoría y cuenta"),
        Triple(AppDestination.SETTINGS, Icons.Rounded.Settings, "Diseño personalizable, moneda, bloqueo y respaldo JSON/CSV"),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("Explorar módulos", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Todas tus herramientas 100% locales en un solo lugar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items.forEach { (dest, icon, subtitle) ->
            item(key = dest.name) {
                HubEntryCard(
                    icon = icon,
                    title = dest.labelEs,
                    subtitle = subtitle,
                    onClick = { onNavigate(dest) },
                )
            }
        }
        item { Spacer(Modifier.height(84.dp)) }
    }
}

@Composable
private fun HubEntryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    TallerCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
