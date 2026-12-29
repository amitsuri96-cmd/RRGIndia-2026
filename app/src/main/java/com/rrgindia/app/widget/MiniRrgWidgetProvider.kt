package com.rrgindia.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.rrgindia.app.R
import com.rrgindia.app.data.WidgetStateStore

class MiniRrgWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val snapshot = WidgetStateStore.load(context)
        val bitmap = WidgetBitmapRenderer.renderMiniRrg(snapshot, widthPx = 560, heightPx = 560)

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_mini_rrg)
            views.setTextViewText(R.id.miniTitle, "MINI RRG")
            views.setTextViewText(R.id.miniMeta, "${snapshot.benchmarkName} • ${snapshot.timeframeCode}")
            views.setImageViewBitmap(R.id.miniRrgImage, bitmap)
            views.setOnClickPendingIntent(R.id.miniRoot, RrgWidgetUpdater.launchAppIntent(context))
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
