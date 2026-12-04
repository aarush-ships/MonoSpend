package com.aarush.monospend.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.aarush.monospend.MainActivity
import com.aarush.monospend.MonoSpendApp
import com.aarush.monospend.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

/**
 * Active home-screen spend widget — gives instant daily/monthly burn visibility
 * and keeps the app exempt from Android's Restricted Standby Bucket.
 */
class SpendSummaryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                updateWidgets(context, manager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SpendSummaryWidgetProvider::class.java))
            if (ids.isEmpty()) return
            widgetScope.launch {
                updateWidgets(context, manager, ids)
            }
        }

        private suspend fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val app = context.applicationContext as? MonoSpendApp ?: return
            val cal = Calendar.getInstance()
            val now = cal.timeInMillis

            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startOfToday = cal.timeInMillis

            cal.set(Calendar.DAY_OF_MONTH, 1)
            val startOfMonth = cal.timeInMillis

            val monthPaise = app.repository.sumSpendInRange(startOfMonth, now)
            val todayPaise = app.repository.sumSpendInRange(startOfToday, now)

            val fmt = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply { maximumFractionDigits = 0 }
            val monthStr = fmt.format(monthPaise / 100.0)
            val todayStr = fmt.format(todayPaise / 100.0)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 0, launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_spend_summary).apply {
                    setTextViewText(R.id.widget_month_total, monthStr)
                    setTextViewText(R.id.widget_today_line, "Today $todayStr, offline")
                    setOnClickPendingIntent(R.id.widget_root, pi)
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
