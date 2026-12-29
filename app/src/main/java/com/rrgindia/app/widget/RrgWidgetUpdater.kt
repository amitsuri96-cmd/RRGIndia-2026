package com.rrgindia.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.rrgindia.app.MainActivity

object RrgWidgetUpdater {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)

        val leadingIds = manager.getAppWidgetIds(ComponentName(context, LeadingSectorsWidgetProvider::class.java))
        if (leadingIds.isNotEmpty()) LeadingSectorsWidgetProvider().onUpdate(context, manager, leadingIds)

        val improvingIds = manager.getAppWidgetIds(ComponentName(context, ImprovingSectorsWidgetProvider::class.java))
        if (improvingIds.isNotEmpty()) ImprovingSectorsWidgetProvider().onUpdate(context, manager, improvingIds)

        val miniIds = manager.getAppWidgetIds(ComponentName(context, MiniRrgWidgetProvider::class.java))
        if (miniIds.isNotEmpty()) MiniRrgWidgetProvider().onUpdate(context, manager, miniIds)
    }

    fun launchAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
