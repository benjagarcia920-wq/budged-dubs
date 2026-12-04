package com.budgeddubs.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.budgeddubs.app.data.model.AccountType
import com.budgeddubs.app.data.model.BudgetPeriod
import com.budgeddubs.app.data.model.CardStyle
import com.budgeddubs.app.data.model.CategoryType
import com.budgeddubs.app.data.model.ChartStyleOption
import com.budgeddubs.app.data.model.DensityMode
import com.budgeddubs.app.data.model.FontStyleOption
import com.budgeddubs.app.data.model.OccurrenceStatus
import com.budgeddubs.app.data.model.PeriodFilter
import com.budgeddubs.app.data.model.RateSource
import com.budgeddubs.app.data.model.RecurrenceFrequency
import com.budgeddubs.app.data.model.ThemeMode
import com.budgeddubs.app.data.model.ThemePalette
import com.budgeddubs.app.data.model.TransactionStatus
import com.budgeddubs.app.data.model.TransactionType

class BudgedTypeConverters {
    @TypeConverter fun fromAccountType(v: AccountType): String = v.name
    @TypeConverter fun toAccountType(v: String): AccountType = AccountType.valueOf(v)

    @TypeConverter fun fromCategoryType(v: CategoryType): String = v.name
    @TypeConverter fun toCategoryType(v: String): CategoryType = CategoryType.valueOf(v)

    @TypeConverter fun fromTransactionType(v: TransactionType): String = v.name
    @TypeConverter fun toTransactionType(v: String): TransactionType = TransactionType.valueOf(v)

    @TypeConverter fun fromTransactionStatus(v: TransactionStatus): String = v.name
    @TypeConverter fun toTransactionStatus(v: String): TransactionStatus = TransactionStatus.valueOf(v)

    @TypeConverter fun fromRecurrenceFrequency(v: RecurrenceFrequency): String = v.name
    @TypeConverter fun toRecurrenceFrequency(v: String): RecurrenceFrequency = RecurrenceFrequency.valueOf(v)

    @TypeConverter fun fromOccurrenceStatus(v: OccurrenceStatus): String = v.name
    @TypeConverter fun toOccurrenceStatus(v: String): OccurrenceStatus = OccurrenceStatus.valueOf(v)

    @TypeConverter fun fromBudgetPeriod(v: BudgetPeriod): String = v.name
    @TypeConverter fun toBudgetPeriod(v: String): BudgetPeriod = BudgetPeriod.valueOf(v)

    @TypeConverter fun fromRateSource(v: RateSource): String = v.name
    @TypeConverter fun toRateSource(v: String): RateSource = RateSource.valueOf(v)

    @TypeConverter fun fromThemePalette(v: ThemePalette): String = v.name
    @TypeConverter fun toThemePalette(v: String): ThemePalette = runCatching { ThemePalette.valueOf(v) }.getOrDefault(ThemePalette.JADE_MINERAL)

    @TypeConverter fun fromThemeMode(v: ThemeMode): String = v.name
    @TypeConverter fun toThemeMode(v: String): ThemeMode = runCatching { ThemeMode.valueOf(v) }.getOrDefault(ThemeMode.SYSTEM)

    @TypeConverter fun fromCardStyle(v: CardStyle): String = v.name
    @TypeConverter fun toCardStyle(v: String): CardStyle = runCatching { CardStyle.valueOf(v) }.getOrDefault(CardStyle.EDITORIAL)

    @TypeConverter fun fromFontStyle(v: FontStyleOption): String = v.name
    @TypeConverter fun toFontStyle(v: String): FontStyleOption = runCatching { FontStyleOption.valueOf(v) }.getOrDefault(FontStyleOption.EDITORIAL)

    @TypeConverter fun fromChartStyle(v: ChartStyleOption): String = v.name
    @TypeConverter fun toChartStyle(v: String): ChartStyleOption = runCatching { ChartStyleOption.valueOf(v) }.getOrDefault(ChartStyleOption.CLASSIC_CURVE)

    @TypeConverter fun fromDensityMode(v: DensityMode): String = v.name
    @TypeConverter fun toDensityMode(v: String): DensityMode = runCatching { DensityMode.valueOf(v) }.getOrDefault(DensityMode.BALANCED)

    @TypeConverter fun fromPeriodFilter(v: PeriodFilter): String = v.name
    @TypeConverter fun toPeriodFilter(v: String): PeriodFilter = runCatching { PeriodFilter.valueOf(v) }.getOrDefault(PeriodFilter.THIS_MONTH)
}

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        ScheduleEntity::class,
        ScheduleOccurrenceEntity::class,
        CreditCardEntity::class,
        LoanEntity::class,
        BudgetEntity::class,
        ExchangeRateEntity::class,
        AppSettingsEntity::class,
        BankImportRuleEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(BudgedTypeConverters::class)
abstract class BudgedDubsDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun scheduleOccurrenceDao(): ScheduleOccurrenceDao
    abstract fun creditCardDao(): CreditCardDao
    abstract fun loanDao(): LoanDao
    abstract fun budgetDao(): BudgetDao
    abstract fun exchangeRateDao(): ExchangeRateDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun bankImportRuleDao(): BankImportRuleDao

    companion object {
        const val DB_NAME = "budged_dubs_local.db"

        /**
         * Non-destructive migration preserving 100% of user local data across updates.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE schedules ADD COLUMN customDaysCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE schedules ADD COLUMN isSubscription INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE schedules ADD COLUMN billingCycleLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE schedules ADD COLUMN subscriptionColorHex INTEGER NOT NULL DEFAULT 4279987034")
                db.execSQL("ALTER TABLE schedules ADD COLUMN subscriptionIconName TEXT NOT NULL DEFAULT 'subscriptions'")
                db.execSQL("ALTER TABLE schedules ADD COLUMN trialEndEpochDay INTEGER DEFAULT NULL")

                db.execSQL("ALTER TABLE app_settings ADD COLUMN fontStyle TEXT NOT NULL DEFAULT 'EDITORIAL'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN chartStyle TEXT NOT NULL DEFAULT 'CLASSIC_CURVE'")
            }
        }

        fun build(context: Context): BudgedDubsDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                BudgedDubsDatabase::class.java,
                DB_NAME,
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
