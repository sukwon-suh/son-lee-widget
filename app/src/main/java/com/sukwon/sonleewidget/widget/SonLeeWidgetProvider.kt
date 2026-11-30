package com.sukwon.sonleewidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.sukwon.sonleewidget.data.FeedCache
import com.sukwon.sonleewidget.work.RefreshScheduler

class SonLeeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val feed = FeedCache.read(context)
        for (id in appWidgetIds) {
            WidgetRenderer.update(context, appWidgetManager, id, feed)
        }
        RefreshScheduler.ensurePeriodic(context)
        RefreshScheduler.enqueueNow(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            WidgetRenderer.updateAll(context, FeedCache.read(context))
            RefreshScheduler.enqueueNow(context)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RefreshScheduler.ensurePeriodic(context)
        RefreshScheduler.enqueueNow(context)
    }

    companion object {
        const val ACTION_REFRESH = "com.sukwon.sonleewidget.action.REFRESH"
    }
}
