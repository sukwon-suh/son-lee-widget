package com.sukwon.sonleewidget

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.sukwon.sonleewidget.data.Display
import com.sukwon.sonleewidget.data.Feed
import com.sukwon.sonleewidget.data.FeedCache
import com.sukwon.sonleewidget.data.FeedRepository
import com.sukwon.sonleewidget.data.NewsItem
import com.sukwon.sonleewidget.data.PlayerFeed
import com.sukwon.sonleewidget.widget.SonLeeGlanceWidget
import com.sukwon.sonleewidget.work.RefreshScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var playersContainer: LinearLayout
    private lateinit var tvUpdated: TextView
    private lateinit var btnRefresh: Button
    private var loading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        playersContainer = findViewById(R.id.playersContainer)
        tvUpdated = findViewById(R.id.tvUpdated)
        btnRefresh = findViewById(R.id.btnRefresh)
        btnRefresh.setOnClickListener { refresh(manual = true) }

        RefreshScheduler.ensurePeriodic(this)
        render(FeedCache.read(this))
        refresh(manual = intent?.getBooleanExtra(EXTRA_FORCE_REFRESH, false) == true)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_FORCE_REFRESH, false)) refresh(manual = true)
    }

    override fun onResume() {
        super.onResume()
        if (!loading) {
            FeedCache.read(this)?.let { render(it) }
        }
    }

    private fun refresh(manual: Boolean) {
        if (loading) return
        val cached = FeedCache.read(this)
        if (!manual && cached != null && System.currentTimeMillis() - cached.updatedAt < FRESH_WINDOW_MS) {
            render(cached)
            return
        }

        loading = true
        btnRefresh.isEnabled = false
        if (cached == null) tvUpdated.text = "불러오는 중…"

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { FeedRepository.refreshAndStore(this@MainActivity) }
            }
            loading = false
            btnRefresh.isEnabled = true

            result.onSuccess { feed ->
                render(feed)
                withContext(Dispatchers.IO) { runCatching { SonLeeGlanceWidget().updateAll(this@MainActivity) } }
            }.onFailure {
                val fallback = FeedCache.read(this@MainActivity)
                if (fallback != null) {
                    render(fallback)
                    tvUpdated.text = "업데이트 실패 · ${Display.shortDateTime(fallback.updatedAt)} 정보"
                } else {
                    tvUpdated.text = "불러오지 못했어요. 네트워크를 확인하고 다시 시도해 주세요."
                }
            }
        }
    }

    private fun render(feed: Feed?) {
        playersContainer.removeAllViews()
        if (feed == null) {
            tvUpdated.text = "아직 데이터가 없어요"
            return
        }
        tvUpdated.text = "업데이트 ${Display.shortDateTime(feed.updatedAt)}"
        val inflater = LayoutInflater.from(this)
        for (player in feed.players) {
            playersContainer.addView(buildPlayerCard(inflater, player))
        }
    }

    private fun buildPlayerCard(inflater: LayoutInflater, player: PlayerFeed): View {
        val card = inflater.inflate(R.layout.item_player, playersContainer, false)

        card.findViewById<TextView>(R.id.tvPlayerName).text = player.name
        card.findViewById<TextView>(R.id.tvPlayerTeam).text =
            listOfNotNull(player.teamName, player.standing)
                .filter { it.isNotBlank() }
                .joinToString(" · ")

        card.findViewById<TextView>(R.id.tvNext).text = matchLines(player)

        val newsBox = card.findViewById<LinearLayout>(R.id.newsContainer)
        if (player.news.isEmpty()) {
            newsBox.addView(label("최신 뉴스를 불러오지 못했어요", R.color.text_dim))
        } else {
            player.news.forEach { newsBox.addView(newsRow(it)) }
        }
        return card
    }

    private fun matchLines(player: PlayerFeed): String {
        val lines = mutableListOf<String>()
        player.nextMatch?.let { match ->
            val place = if (match.isHome) "홈" else "원정"
            lines.add("다음 경기 · ${Display.matchDateTime(match.epochMillis)} vs ${match.opponent} ($place)")
        }
        player.lastMatch?.let { match ->
            val place = if (match.isHome) "홈" else "원정"
            val score = match.scoreText ?: "결과 없음"
            lines.add("최근 경기 · ${Display.dateWithDow(match.epochMillis)} ${match.opponent} $score ($place)")
        }
        if (lines.isEmpty()) lines.add("예정된 경기가 없습니다")
        return lines.joinToString("\n")
    }

    private fun newsRow(item: NewsItem): View {
        val tv = label("• ${item.title}", R.color.text)
        tv.maxLines = 3
        tv.setPadding(0, dp(6), 0, dp(6))
        if (item.link.isNotBlank()) {
            tv.setOnClickListener {
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link))) }
            }
        }
        return tv
    }

    private fun label(text: String, colorRes: Int): TextView = TextView(this).apply {
        this.text = text
        setTextColor(getColor(colorRes))
        textSize = 13f
        setLineSpacing(0f, 1.15f)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        /** 위젯 탭으로 열렸을 때 즉시 갱신하도록 알리는 extra. */
        const val EXTRA_FORCE_REFRESH = "com.sukwon.sonleewidget.extra.FORCE_REFRESH"
        private const val FRESH_WINDOW_MS = 20L * 60L * 1000L
    }
}
