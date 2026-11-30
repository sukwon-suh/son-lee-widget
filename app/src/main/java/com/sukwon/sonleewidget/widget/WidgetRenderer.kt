package com.sukwon.sonleewidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.sukwon.sonleewidget.MainActivity
import com.sukwon.sonleewidget.R
import com.sukwon.sonleewidget.data.Display
import com.sukwon.sonleewidget.data.Feed
import com.sukwon.sonleewidget.data.PlayerFeed

object WidgetRenderer {

    private class Ids(val name: Int, val team: Int, val match: Int, val news: Int)

    private val SON_IDS = Ids(R.id.p1Name, R.id.p1Team, R.id.p1Match, R.id.p1News)
    private val LEE_IDS = Ids(R.id.p2Name, R.id.p2Team, R.id.p2Match, R.id.p2News)

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun updateAll(context: Context, feed: Feed?) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, SonLeeWidgetProvider::class.java))
        for (id in ids) update(context, manager, id, feed)
    }

    fun update(context: Context, manager: AppWidgetManager, widgetId: Int, feed: Feed?) {
        val views = RemoteViews(context.packageName, R.layout.widget_sonlee)

        views.setTextViewText(
            R.id.tvUpdated,
            feed?.let { "갱신 ${Display.shortDateTime(it.updatedAt)}" } ?: "데이터 없음"
        )

        bind(views, SON_IDS, feed?.player("son"))
        bind(views, LEE_IDS, feed?.player("lee"))

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(context, 10, openIntent, FLAGS)
        views.setOnClickPendingIntent(R.id.widgetHeader, openPending)
        views.setOnClickPendingIntent(R.id.row1, openPending)
        views.setOnClickPendingIntent(R.id.row2, openPending)

        val refreshIntent = Intent(context, SonLeeWidgetProvider::class.java)
            .setAction(SonLeeWidgetProvider.ACTION_REFRESH)
        val refreshPending = PendingIntent.getBroadcast(context, 11, refreshIntent, FLAGS)
        views.setOnClickPendingIntent(R.id.btnRefresh, refreshPending)

        manager.updateAppWidget(widgetId, views)
    }

    private fun bind(views: RemoteViews, ids: Ids, player: PlayerFeed?) {
        if (player == null) {
            views.setTextViewText(ids.name, "불러오는 중")
            views.setTextViewText(ids.team, "")
            views.setTextViewText(ids.match, "새로고침 버튼을 눌러 주세요")
            views.setTextViewText(ids.news, "")
            return
        }
        views.setTextViewText(ids.name, player.name)
        views.setTextViewText(
            ids.team,
            listOfNotNull(player.teamName, player.standing)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
        )
        views.setTextViewText(ids.match, Display.widgetMatchLine(player))
        views.setTextViewText(ids.news, player.news.firstOrNull()?.title ?: "새 뉴스 없음")
    }
}
