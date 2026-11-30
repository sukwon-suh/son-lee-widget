package com.sukwon.sonleewidget.widget

import android.content.Context
import android.content.Intent
import android.appwidget.AppWidgetManager
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextOverflow
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.sukwon.sonleewidget.MainActivity
import com.sukwon.sonleewidget.R
import com.sukwon.sonleewidget.data.Display
import com.sukwon.sonleewidget.data.Feed
import com.sukwon.sonleewidget.data.FeedCache
import com.sukwon.sonleewidget.data.FeedRepository
import com.sukwon.sonleewidget.data.PlayerFeed
import com.sukwon.sonleewidget.work.RefreshScheduler

/** Jetpack Glance 기반 홈 화면 위젯. */
class SonLeeGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val feed = FeedCache.read(context)
        if (feed == null) {
            // 첫 설치 등 아직 데이터가 없으면 백그라운드 갱신을 걸어 둔다.
            RefreshScheduler.enqueueNow(context)
        }
        provideContent { WidgetBody(feed) }
    }

    /**
     * Glance 컴포지션이 깨져도 홈 화면에 "콘텐츠를 표시할 수 없습니다" 대신
     * 안내 문구만 있는 텍스트 전용 RemoteViews를 보여 준다.
     */
    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        runCatching {
            val fallback = RemoteViews(context.packageName, R.layout.widget_loading)
            fallback.setTextViewText(
                R.id.loadingText,
                "⚽ 손흥민 · 이강인\n위젯을 그리지 못했어요. 앱을 열어 새로고침해 주세요."
            )
            AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
        }
    }
}

class SonLeeGlanceReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = SonLeeGlanceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RefreshScheduler.ensurePeriodic(context)
        RefreshScheduler.enqueueNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // 여기서 일회성 작업을 걸지 않는다(위젯 재그리기마다 작업이 쌓이는 것을 막는다).
        // 주기 갱신만 보장하고, 즉시 갱신은 새로고침 버튼·앱·설치 시점이 담당한다.
        RefreshScheduler.ensurePeriodic(context)
    }
}

/** 위젯의 새로고침 버튼: 지금 한 번 받아 와서 다시 그린다. */
class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runCatching { FeedRepository.refreshAndStore(context) }
        SonLeeGlanceWidget().update(context, glanceId)
    }
}

private val CARD_BG = ColorProvider(Color(0xFF171A1F))
private val TEXT = ColorProvider(Color(0xFFF2F5F8))
private val TEXT_DIM = ColorProvider(Color(0xFF9AA3AE))
private val TEXT_FAINT = ColorProvider(Color(0xFF6D7681))
private val ACCENT = ColorProvider(Color(0xFF7FD3FF))
private val ACCENT_GOLD = ColorProvider(Color(0xFFFFD166))
private val DIVIDER = ColorProvider(Color(0xFF2A3038))

@Composable
private fun WidgetBody(feed: Feed?) {
    val context = LocalContext.current

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(CARD_BG)
            .cornerRadius(20.dp)
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "⚽ 손흥민 · 이강인",
                style = TextStyle(color = TEXT, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = feed?.let { "갱신 ${Display.shortDateTime(it.updatedAt)}" } ?: "데이터 없음",
                style = TextStyle(color = TEXT_FAINT, fontSize = 9.sp),
                maxLines = 1
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = "↻",
                style = TextStyle(color = ACCENT, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier
                    .clickable(actionRunCallback<RefreshAction>())
                    .padding(all = 4.dp)
            )
        }

        Spacer(GlanceModifier.fillMaxWidth().height(6.dp))
        Spacer(GlanceModifier.fillMaxWidth().height(1.dp).background(DIVIDER))

        PlayerBlock(
            player = feed?.player("son"),
            fallbackName = "손흥민",
            accent = ACCENT
        )
        PlayerBlock(
            player = feed?.player("lee"),
            fallbackName = "이강인",
            accent = ACCENT_GOLD
        )

        Spacer(GlanceModifier.defaultWeight())
        Text(
            text = "탭하면 앱에서 자세히 보기",
            style = TextStyle(color = TEXT_FAINT, fontSize = 8.sp),
            maxLines = 1,
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(
                    actionStartActivity(
                        Intent(context, MainActivity::class.java)
                            .putExtra(MainActivity.EXTRA_FORCE_REFRESH, true)
                    )
                )
        )
    }
}

@Composable
private fun PlayerBlock(player: PlayerFeed?, fallbackName: String, accent: ColorProvider) {
    Column(modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = player?.name ?: fallbackName,
                style = TextStyle(color = TEXT, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = listOfNotNull(player?.teamName, player?.standing)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                style = TextStyle(color = TEXT_DIM, fontSize = 9.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = player?.let { Display.widgetMatchLine(it) } ?: "불러오는 중…",
            style = TextStyle(color = accent, fontSize = 11.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = GlanceModifier.padding(top = 1.dp)
        )
        Text(
            text = player?.news?.firstOrNull()?.title ?: "새 뉴스 없음",
            style = TextStyle(color = TEXT_DIM, fontSize = 10.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = GlanceModifier.padding(top = 1.dp)
        )
    }
}
