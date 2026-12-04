package com.budgeddubs.app

import android.app.Application
import com.budgeddubs.app.data.db.BudgedDubsDatabase
import com.budgeddubs.app.data.repository.FinanceRepository
import com.budgeddubs.app.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BudgedDubsApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: BudgedDubsDatabase by lazy {
        BudgedDubsDatabase.build(this)
    }

    val repository: FinanceRepository by lazy {
        FinanceRepository(database)
    }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.createChannels(this)
        applicationScope.launch {
            repository.ensureInitialized()
            val settings = database.appSettingsDao().getSettings()
            if (settings == null || settings.remindersEnabled) {
                ReminderScheduler.scheduleDailyCheck(
                    context = this@BudgedDubsApplication,
                    hour = settings?.defaultReminderHour ?: 9,
                    minute = settings?.defaultReminderMinute ?: 0,
                )
            }
        }
    }
}
