package com.budgeddubs.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.budgeddubs.app.BudgedDubsApplication
import com.budgeddubs.app.MainActivity
import com.budgeddubs.app.R
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.RecurrenceEngine
import com.budgeddubs.app.ui.components.MoneyFormatters
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val CHANNEL_PAYMENTS = "budged_dubs_payments"
    const val CHANNEL_BACKUP = "budged_dubs_backup"
    private const val PERIODIC_WORK_NAME = "budged_dubs_daily_reminders"
    private const val IMMEDIATE_WORK_NAME = "budged_dubs_sync_reminders"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val paymentsChannel = NotificationChannel(
            CHANNEL_PAYMENTS,
            "Recordatorios de pagos",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Avisos locales de pagos e ingresos programados"
        }
        val backupChannel = NotificationChannel(
            CHANNEL_BACKUP,
            "Aviso de respaldo local",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Recordatorio periódico para exportar tu respaldo JSON local"
        }
        manager.createNotificationChannel(paymentsChannel)
        manager.createNotificationChannel(backupChannel)
    }

    fun scheduleDailyCheck(context: Context, hour: Int = 9, minute: Int = 0) {
        createChannels(context)
        val now = LocalDateTime.now()
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (target.isBefore(now)) {
            target = target.plusDays(1)
        }
        val initialDelayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1L)

        val request = PeriodicWorkRequestBuilder<PaymentReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun scheduleNextSpecificReminder(
        context: Context,
        scheduleId: Long,
        dueDateEpochDay: Long,
        daysBefore: Int,
        hour: Int,
        minute: Int,
    ) {
        createChannels(context)
        val notifyDate = LocalDate.ofEpochDay(dueDateEpochDay - daysBefore.coerceAtLeast(0))
        val targetDateTime = LocalDateTime.of(notifyDate, LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        val now = LocalDateTime.now()
        val delayMillis = Duration.between(now, targetDateTime).toMillis()
        if (delayMillis <= 0L) return

        val request = OneTimeWorkRequestBuilder<PaymentReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "${IMMEDIATE_WORK_NAME}_$scheduleId",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}

class PaymentReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? BudgedDubsApplication ?: return Result.success()
        val db = app.database
        val settings = db.appSettingsDao().getSettings() ?: return Result.success()
        if (!settings.remindersEnabled) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ReminderScheduler.createChannels(applicationContext)
        val today = LocalDate.now().toEpochDay()
        val schedules = db.scheduleDao().getAll().filter { it.isActive && it.reminderEnabled }
        val overrides = db.scheduleOccurrenceDao().getAll()

        val upcoming = RecurrenceEngine.resolveOccurrences(
            schedules = schedules,
            overrides = overrides,
            rangeStartEpochDay = today - 30L,
            rangeEndEpochDay = today + 30L,
            todayEpochDay = today,
            includeSkipped = false,
        ).filter { it.isActionablePending }

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val nm = NotificationManagerCompat.from(applicationContext)
        upcoming.forEach { occ ->
            val notifyDay = occ.effectiveDateEpochDay - occ.schedule.reminderDaysBefore.coerceAtLeast(0)
            if (notifyDay == today || occ.isOverdue) {
                val amountStr = MoneyFormatters.formatMoney(occ.remainingAmountCents, occ.currency)
                val kind = if (occ.type == TransactionType.INCOME) "Ingreso esperado" else "Pago programado"
                val timing = when {
                    occ.isOverdue -> "Vencido desde el ${MoneyFormatters.formatShortDate(occ.effectiveDateEpochDay)}"
                    occ.effectiveDateEpochDay == today -> "Vence hoy"
                    else -> "Vence en ${occ.effectiveDateEpochDay - today} días (${MoneyFormatters.formatShortDate(occ.effectiveDateEpochDay)})"
                }
                val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_PAYMENTS)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("$kind: ${occ.title}")
                    .setContentText("$amountStr · $timing")
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()

                val notifId = ((occ.schedule.id * 31L + occ.originalDateEpochDay) % Int.MAX_VALUE).toInt()
                nm.notify(notifId, notification)
            }
        }

        // Optional local backup reminder if N days passed without export
        val reminderDays = settings.backupReminderDays
        if (reminderDays > 0) {
            val lastBackup = settings.lastBackupEpochMillis
            val daysSinceBackup = if (lastBackup == null) {
                reminderDays.toLong()
            } else {
                TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - lastBackup)
            }
            if (daysSinceBackup >= reminderDays) {
                val backupNotif = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_BACKUP)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Respalda tus datos de Budged dubs")
                    .setContentText("Llevas $daysSinceBackup días sin exportar tu archivo JSON local.")
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()
                nm.notify(900_001, backupNotif)
            }
        }

        return Result.success()
    }
}
