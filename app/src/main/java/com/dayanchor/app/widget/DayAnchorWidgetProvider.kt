package com.dayanchor.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.dayanchor.app.MainActivity
import com.dayanchor.app.R
import com.dayanchor.app.data.local.DayAnchorDatabase
import com.dayanchor.app.data.local.LocalStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * I04: Home-screen widget showing today's focused minutes and daily goal progress.
 */
class DayAnchorWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = DayAnchorDatabase.getInstance(context)
                val store = LocalStateStore(context)
                val todaySec = db.focusHistoryDao().getTotalSecondsForDate(LocalDate.now().toString())
                val goalMin = store.dailyGoalMinutes.first()
                val focusedMin = todaySec / 60
                val pct = if (goalMin > 0) ((focusedMin * 100) / goalMin).coerceIn(0, 100) else 0

                val launchIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.dayanchor_widget).apply {
                        setTextViewText(R.id.widget_progress, "$focusedMin / $goalMin min")
                        setTextViewText(
                            R.id.widget_subtitle,
                            if (focusedMin >= goalMin) "Daily goal reached" else "$pct% of daily goal · Tap to focus",
                        )
                        setOnClickPendingIntent(R.id.widget_root, launchIntent)
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DayAnchorWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val intent = Intent(context, DayAnchorWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

