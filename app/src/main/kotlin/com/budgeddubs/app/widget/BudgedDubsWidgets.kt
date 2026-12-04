package com.budgeddubs.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.budgeddubs.app.BudgedDubsApplication
import com.budgeddubs.app.MainActivity
import com.budgeddubs.app.R
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.ProjectionSnapshot
import com.budgeddubs.app.domain.RecurrenceEngine
import com.budgeddubs.app.domain.SafeToSpendEngine
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.theme.TallerPalettes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object WidgetIntentContract {
    const val EXTRA_QUICK_ENTRY_TYPE = "com.budgeddubs.app.EXTRA_QUICK_ENTRY_TYPE"
    const val TYPE_EXPENSE = "EXPENSE"
    const val TYPE_INCOME = "INCOME"

    fun openAppPendingIntent(context: Context, requestCode: Int, quickEntryType: String? = null): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (quickEntryType != null) {
                putExtra(EXTRA_QUICK_ENTRY_TYPE, quickEntryType)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

object WidgetUpdater {
    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val quickIds = manager.getAppWidgetIds(ComponentName(appContext, QuickAddAppWidgetProvider::class.java))
        if (quickIds.isNotEmpty()) {
            val intent = Intent(appContext, QuickAddAppWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, quickIds)
            }
            appContext.sendBroadcast(intent)
        }
        val dashIds = manager.getAppWidgetIds(ComponentName(appContext, DashboardSummaryAppWidgetProvider::class.java))
        if (dashIds.isNotEmpty()) {
            val intent = Intent(appContext, DashboardSummaryAppWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, dashIds)
            }
            appContext.sendBroadcast(intent)
        }
    }
}

class QuickAddAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? BudgedDubsApplication ?: return@launch
                app.repository.ensureInitialized()
                val db = app.database
                val settings = db.appSettingsDao().getSettings()
                val baseCurrency = settings?.baseCurrency ?: "MXN"
                val today = LocalDate.now().toEpochDay()
                val accounts = db.accountDao().getAll()
                val transactions = db.transactionDao().getAll()
                val schedules = db.scheduleDao().getAll()
                val overrides = db.scheduleOccurrenceDao().getAll()
                val rates = db.exchangeRateDao().getAll()
                val occs = RecurrenceEngine.resolveOccurrences(schedules, overrides, today - 30, today + 60, today)
                val snapshot = SafeToSpendEngine.calculate(accounts, transactions, occs, rates, baseCurrency, today)
                val safe = snapshot.safeToSpend

                val safeLabel = if (safe.isNegative) {
                    "Faltan: ${MoneyFormatters.formatMoney(safe.deficitBaseCents, baseCurrency, false)}"
                } else {
                    "Seguro hoy: ${MoneyFormatters.formatMoney(safe.safeToSpendBaseCents, baseCurrency, false)}"
                }
                val safeColor = if (safe.isNegative) Color.parseColor("#C43832") else Color.parseColor("#147A53")

                for (id in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_quick_add)
                    views.setTextViewText(R.id.widget_quick_title, settings?.customGreeting?.ifBlank { "Budged dubs" } ?: "Budged dubs")
                    views.setTextViewText(R.id.widget_quick_safe, safeLabel)
                    views.setTextColor(R.id.widget_quick_safe, safeColor)
                    views.setOnClickPendingIntent(
                        R.id.widget_quick_root,
                        WidgetIntentContract.openAppPendingIntent(context, 100 + id, null),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_expense,
                        WidgetIntentContract.openAppPendingIntent(context, 200 + id, WidgetIntentContract.TYPE_EXPENSE),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_btn_income,
                        WidgetIntentContract.openAppPendingIntent(context, 300 + id, WidgetIntentContract.TYPE_INCOME),
                    )
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class DashboardSummaryAppWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? BudgedDubsApplication ?: return@launch
                app.repository.ensureInitialized()
                val db = app.database
                val settings = db.appSettingsDao().getSettings()
                val baseCurrency = settings?.baseCurrency ?: "MXN"
                val today = LocalDate.now().toEpochDay()
                val accounts = db.accountDao().getAll()
                val transactions = db.transactionDao().getAll()
                val schedules = db.scheduleDao().getAll()
                val overrides = db.scheduleOccurrenceDao().getAll()
                val rates = db.exchangeRateDao().getAll()

                val occs = RecurrenceEngine.resolveOccurrences(schedules, overrides, today - 30, today + 60, today)
                val snapshot = SafeToSpendEngine.calculate(accounts, transactions, occs, rates, baseCurrency, today)
                val nextPay = occs.firstOrNull { it.isActionablePending && it.type == TransactionType.EXPENSE }

                val paletteAccent = settings?.themePalette?.let { TallerPalettes.preview(it).primary.toArgb() }
                    ?: Color.parseColor("#165E4F")
                val chartBitmap = renderWidgetChartBitmap(snapshot, baseCurrency, paletteAccent)

                val footerText = if (nextPay != null) {
                    val diff = nextPay.effectiveDateEpochDay - today
                    val whenStr = when {
                        diff < 0 -> "vencido hace ${-diff}d"
                        diff == 0L -> "vence hoy"
                        else -> "en ${diff}d"
                    }
                    "Próximo pago: ${nextPay.title} (${MoneyFormatters.formatMoney(nextPay.remainingAmountCents, nextPay.currency, false)} · $whenStr)"
                } else {
                    "Sin pagos programados pendientes · 100% local"
                }

                for (id in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_dashboard_summary)
                    views.setTextViewText(R.id.widget_dash_title, settings?.customGreeting?.ifBlank { "Budged dubs" } ?: "Budged dubs")
                    views.setTextViewText(
                        R.id.widget_dash_subtitle,
                        if (snapshot.safeToSpend.isNegative) {
                            "Faltan ${MoneyFormatters.formatMoney(snapshot.safeToSpend.deficitBaseCents, baseCurrency, false)}"
                        } else {
                            "${MoneyFormatters.formatMoney(snapshot.safeToSpend.perDayBaseCents, baseCurrency, false)} / día hasta el ${MoneyFormatters.formatShortDate(snapshot.safeToSpend.horizonEpochDay)}"
                        },
                    )
                    views.setImageViewBitmap(R.id.widget_dash_chart_image, chartBitmap)
                    views.setTextViewText(R.id.widget_dash_footer, footerText)
                    views.setOnClickPendingIntent(
                        R.id.widget_dash_root,
                        WidgetIntentContract.openAppPendingIntent(context, 400 + id, null),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_dash_add_btn,
                        WidgetIntentContract.openAppPendingIntent(context, 500 + id, WidgetIntentContract.TYPE_EXPENSE),
                    )
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun renderWidgetChartBitmap(
        snapshot: ProjectionSnapshot,
        baseCurrency: String,
        primaryColor: Int,
    ): Bitmap {
        val width = 760
        val height = 270
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safe = snapshot.safeToSpend
        val positiveColor = Color.parseColor("#147A53")
        val dangerColor = Color.parseColor("#C43832")
        val trackColor = Color.parseColor("#1E1B1D1B")
        val mutedText = Color.parseColor("#555754")
        val gaugeColor = if (safe.isNegative) dangerColor else positiveColor

        // Left side: Safe-to-Spend Circular Gauge
        val gaugeRect = RectF(24f, 24f, 244f, 244f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
        }
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gaugeColor
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
        }
        val ratio = when {
            safe.isNegative -> 1f
            safe.availableBaseCents <= 0L -> 0.08f
            else -> (safe.safeToSpendBaseCents.toFloat() / safe.availableBaseCents.toFloat()).coerceIn(0.08f, 1f)
        }
        canvas.drawArc(gaugeRect, 140f, 260f, false, trackPaint)
        canvas.drawArc(gaugeRect, 140f, 260f * ratio, false, arcPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gaugeColor
            textSize = 34f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(if (safe.isNegative) "FALTANTE" else "SEGURO HOY", 134f, 114f, labelPaint)
        val mainStr = MoneyFormatters.formatMoney(
            cents = if (safe.isNegative) -safe.deficitBaseCents else safe.safeToSpendBaseCents,
            currencyCode = baseCurrency,
            showDecimals = false,
        )
        canvas.drawText(mainStr, 134f, 156f, valuePaint)

        // Right side: 30-day Projected Balance Sparkline
        val chartLeft = 290f
        val chartRight = 736f
        val chartTop = 44f
        val chartBottom = 220f
        val chartW = chartRight - chartLeft
        val chartH = chartBottom - chartTop

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("Proyección 30 días", chartLeft, 28f, headerPaint)

        val pts = snapshot.timelinePoints
        if (pts.size >= 2) {
            val minV = min(0L, pts.minOf { it.balanceBaseCents })
            val maxV = max(10_000L, pts.maxOf { it.balanceBaseCents })
            val span = (maxV - minV).coerceAtLeast(1L).toFloat()

            fun xAt(i: Int) = chartLeft + (i.toFloat() / (pts.size - 1).toFloat()) * chartW
            fun yAt(v: Long) = chartTop + chartH - ((v - minV).toFloat() / span) * chartH

            val zeroY = yAt(0L).coerceIn(chartTop, chartBottom)
            if (minV < 0L) {
                val riskPaint = Paint().apply { color = Color.argb(36, 196, 56, 50) }
                canvas.drawRect(chartLeft, zeroY, chartRight, chartBottom, riskPaint)
            }

            val zeroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (minV < 0L) dangerColor else trackColor
                strokeWidth = 2f
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
            }
            canvas.drawLine(chartLeft, zeroY, chartRight, zeroY, zeroPaint)

            val path = Path()
            pts.forEachIndexed { idx, p ->
                val x = xAt(idx)
                val y = yAt(p.balanceBaseCents)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                strokeWidth = 6f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, linePaint)

            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            pts.forEachIndexed { idx, p ->
                val cx = xAt(idx)
                val cy = yAt(p.balanceBaseCents)
                when {
                    p.isRiskZone -> {
                        dotPaint.color = dangerColor
                        canvas.drawCircle(cx, cy, 7f, dotPaint)
                    }
                    p.hasIncomeMarker -> {
                        dotPaint.color = positiveColor
                        canvas.drawCircle(cx, cy, 7f, dotPaint)
                    }
                }
            }

            val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 20f
            }
            val endVal = MoneyFormatters.formatMoney(pts.last().balanceBaseCents, baseCurrency, false)
            canvas.drawText("Hoy", chartLeft, 250f, footPaint)
            footPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Cierre 30d: $endVal", chartRight, 250f, footPaint)
        }

        return bitmap
    }
}
