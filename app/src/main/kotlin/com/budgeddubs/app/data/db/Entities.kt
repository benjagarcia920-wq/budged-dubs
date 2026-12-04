package com.budgeddubs.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.BudgetPeriod
import com.budgeddubs.app.data.model.CardStyle
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.ChartStyleOption
import com.budgeddubs.app.data.model.DensityMode
import com.budgeddubs.app.data.model.FontStyleOption
import com.budgeddubs.app.data.model.HomeWidgetId
import com.budgeddubs.app.data.model.OccurrenceStatus
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.data.model.RateSource
import com.budgeddubs.app.data.model.RecurrenceFrequency
import com.budgeddubs.app.data.model.ThemeMode
import com.budgeddubs.app.data.model.ThemePalette
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: AccountType,
    val currency: String = "MXN",
    val initialBalanceCents: Long = 0L,
    val isSpendable: Boolean = type.defaultSpendable,
    val colorHex: Long = 0xFF1B6B5A,
    val iconName: String = "account_balance_wallet",
    val archived: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconName: String,
    val colorHex: Long,
    val type: CategoryType,
    val sortOrder: Int = 0,
)

@Serializable
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["dateEpochDay"]),
        Index(value = ["scheduleId", "occurrenceDateEpochDay"]),
        Index(value = ["parentTransactionId"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val amountCents: Long,
    val paidAmountCents: Long = amountCents,
    val currency: String = "MXN",
    val type: TransactionType,
    val dateEpochDay: Long,
    val accountId: Long,
    val transferToAccountId: Long? = null,
    val categoryId: Long? = null,
    val note: String = "",
    val status: TransactionStatus = TransactionStatus.PAID,
    val actualPaymentDateEpochDay: Long? = null,
    val scheduleId: Long? = null,
    val occurrenceDateEpochDay: Long? = null,
    val isPartialInstallment: Boolean = false,
    val parentTransactionId: Long? = null,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "schedules",
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["loanId"]),
    ],
)
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val type: TransactionType,
    val baseAmountCents: Long,
    val currency: String = "MXN",
    val accountId: Long,
    val categoryId: Long? = null,
    val note: String = "",
    val frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
    val interval: Int = 1,
    val fixedDayOfMonth: Int? = null,
    val customDaysCsv: String = "",
    val startDateEpochDay: Long,
    val endDateEpochDay: Long? = null,
    val maxOccurrences: Int? = null,
    val reminderEnabled: Boolean = false,
    val reminderDaysBefore: Int = 0,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val isActive: Boolean = true,
    val loanId: Long? = null,
    val isSubscription: Boolean = false,
    val billingCycleLabel: String = "",
    val subscriptionColorHex: Long = 0xFF1B6B5A,
    val subscriptionIconName: String = "subscriptions",
    val trialEndEpochDay: Long? = null,
)

@Serializable
@Entity(
    tableName = "schedule_occurrences",
    indices = [
        Index(value = ["scheduleId", "originalDateEpochDay"], unique = true),
    ],
    foreignKeys = [
        ForeignKey(
            entity = ScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ScheduleOccurrenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scheduleId: Long,
    val originalDateEpochDay: Long,
    val effectiveDateEpochDay: Long = originalDateEpochDay,
    val overrideAmountCents: Long? = null,
    val overrideTitle: String? = null,
    val overrideAccountId: Long? = null,
    val overrideCategoryId: Long? = null,
    val overrideNote: String? = null,
    val status: OccurrenceStatus = OccurrenceStatus.PENDING,
    val paidAmountCents: Long = 0L,
    val actualPaymentDateEpochDay: Long? = null,
)

@Serializable
@Entity(
    tableName = "credit_cards",
    indices = [Index(value = ["accountId"], unique = true)],
)
data class CreditCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long,
    val creditLimitCents: Long,
    val cutoffDay: Int,
    val paymentDueDay: Int,
    val manualMinimumPaymentCents: Long = 0L,
    val cardLastFour: String = "",
    val networkLabel: String = "",
)

@Serializable
@Entity(
    tableName = "loans",
    indices = [Index(value = ["scheduleId"])],
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val lender: String = "",
    val principalCents: Long,
    val annualInterestRatePercent: Double? = null,
    val termMonths: Int,
    val remainingBalanceCents: Long,
    val monthlyPaymentCents: Long,
    val currency: String = "MXN",
    val startDateEpochDay: Long,
    val paymentAccountId: Long,
    val categoryId: Long? = null,
    val scheduleId: Long? = null,
    val note: String = "",
)

@Serializable
@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryId", "period"], unique = true)],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val categoryId: Long,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val limitAmountCents: Long,
    val currency: String = "MXN",
    val isActive: Boolean = true,
)

@Serializable
@Entity(
    tableName = "exchange_rates",
    indices = [Index(value = ["fromCurrency", "toCurrency"], unique = true)],
)
data class ExchangeRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fromCurrency: String,
    val toCurrency: String,
    val rate: Double,
    val updatedAtEpochMillis: Long = System.currentTimeMillis(),
    val source: RateSource = RateSource.MANUAL,
)

@Serializable
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val baseCurrency: String = "MXN",
    val localeTag: String = "es-MX",
    val onlineRatesEnabled: Boolean = false,
    val lastRatesFetchEpochMillis: Long? = null,
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val remindersEnabled: Boolean = true,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val backupReminderDays: Int = 14,
    val lastBackupEpochMillis: Long? = null,
    val themePalette: ThemePalette = ThemePalette.JADE_MINERAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cardStyle: CardStyle = CardStyle.EDITORIAL,
    val fontStyle: FontStyleOption = FontStyleOption.EDITORIAL,
    val chartStyle: ChartStyleOption = ChartStyleOption.CLASSIC_CURVE,
    val densityMode: DensityMode = DensityMode.BALANCED,
    val showDecimals: Boolean = true,
    val customGreeting: String = "",
    val homeWidgetsOrderCsv: String = HomeWidgetId.DEFAULT_ORDER.joinToString(",") { it.name },
    val hiddenWidgetsCsv: String = "",
    val defaultPeriodFilter: PeriodFilter = PeriodFilter.THIS_MONTH,
)

@Serializable
@Entity(tableName = "bank_import_rules")
data class BankImportRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val keyword: String,
    val categoryId: Long,
    val transactionType: TransactionType = TransactionType.EXPENSE,
    val enabled: Boolean = true,
)
