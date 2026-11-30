package com.sukwon.sonleewidget.data

/** 한 경기의 표시용 정보. 시간은 epoch millis(UTC 기준)로 보관하고 표시할 때 KST로 바꾼다. */
data class MatchInfo(
    val epochMillis: Long,
    val opponent: String,
    val isHome: Boolean,
    val scoreText: String?,
    val finished: Boolean
)

data class NewsItem(
    val title: String,
    val link: String
)

data class PlayerFeed(
    val key: String,
    val name: String,
    val teamName: String,
    val leagueLabel: String,
    val standing: String?,
    val nextMatch: MatchInfo?,
    val lastMatch: MatchInfo?,
    val news: List<NewsItem>
)

data class Feed(
    val updatedAt: Long,
    val players: List<PlayerFeed>
) {
    fun player(key: String): PlayerFeed? = players.firstOrNull { it.key == key }
}
