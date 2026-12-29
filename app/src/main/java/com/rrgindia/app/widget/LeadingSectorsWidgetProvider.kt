package com.rrgindia.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.rrgindia.app.R
import com.rrgindia.app.data.WidgetSectorItem
import com.rrgindia.app.data.WidgetStateStore

abstract class BaseSectorListWidgetProvider : AppWidgetProvider() {

    protected abstract val title: String
    protected abstract val accentColor: Int
    protected abstract fun selectItems(context: Context): List<WidgetSectorItem>

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val snapshot = WidgetStateStore.load(context)
        val items = selectItems(context)

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_sector_list)
            views.setTextViewText(R.id.widgetTitle, title)
            views.setTextColor(R.id.widgetDot, accentColor)
            views.setTextViewText(
                R.id.widgetMeta,
                "vs ${snapshot.benchmarkName} • ${snapshot.timeframeCode}"
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, RrgWidgetUpdater.launchAppIntent(context))
            views.removeAllViews(R.id.widgetRowsContainer)

            if (items.isEmpty()) {
                val emptyRow = RemoteViews(context.packageName, R.layout.widget_sector_row)
                emptyRow.setTextViewText(R.id.rowSectorName, "No sectors currently")
                emptyRow.setTextViewText(R.id.rowMetrics, "—")
                views.addView(R.id.widgetRowsContainer, emptyRow)
            } else {
                items.take(4).forEach { item ->
                    val row = RemoteViews(context.packageName, R.layout.widget_sector_row)
                    row.setTextViewText(R.id.rowSectorName, item.displayName)
                    row.setTextViewText(
                        R.id.rowMetrics,
                        "%.1f / %.1f %s".format(item.rsRatio, item.rsMomentum, item.headingArrow)
                    )
                    row.setTextColor(R.id.rowMetrics, accentColor)
                    views.addView(R.id.widgetRowsContainer, row)
                }
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}

class LeadingSectorsWidgetProvider : BaseSectorListWidgetProvider() {
    override val title: String = "LEADING SECTORS"
    override val accentColor: Int = 0xFF26A69A.toInt()
    override fun selectItems(context: Context): List<WidgetSectorItem> =
        WidgetStateStore.load(context).leading
}
