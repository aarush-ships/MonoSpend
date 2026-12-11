package com.aarush.localtally.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.aarush.localtally.MainActivity
import com.aarush.localtally.LocalTallyApp
import com.aarush.localtally.data.AppCurrency
import com.aarush.localtally.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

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
            val app = context.applicationContext as? LocalTallyApp ?: return
            val cal = Calendar.getInstance()
            val now = cal.timeInMillis

            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startOfToday = cal.timeInMillis

            cal.set(Calendar.DAY_OF_MONTH, 1)
            val startOfMonth = cal.timeInMillis

            val monthMinor = app.repository.sumSpendInRange(startOfMonth, now)
            val todayMinor = app.repository.sumSpendInRange(startOfToday, now)

            val monthStr = AppCurrency.format(monthMinor - monthMinor % 100L)
            val todayStr = AppCurrency.format(todayMinor - todayMinor % 100L)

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
