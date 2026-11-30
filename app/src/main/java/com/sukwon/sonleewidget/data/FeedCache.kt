package com.sukwon.sonleewidget.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** 마지막으로 받아 둔 데이터를 저장해 위젯과 앱이 오프라인에서도 보여 줄 수 있게 한다. */
object FeedCache {

    private const val PREFS = "sonlee_prefs"
    private const val KEY_FEED = "feed_json"

    fun read(context: Context): Feed? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_FEED, null) ?: return null
        return runCatching { decode(JSONObject(raw)) }.getOrNull()
    }

    fun write(context: Context, feed: Feed) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FEED, encode(feed).toString())
            .apply()
    }

    private fun encode(feed: Feed): JSONObject = JSONObject().apply {
        put("updatedAt", feed.updatedAt)
        put("players", JSONArray().apply {
            feed.players.forEach { player -> put(encodePlayer(player)) }
        })
    }

    private fun encodePlayer(player: PlayerFeed): JSONObject = JSONObject().apply {
        put("key", player.key)
        put("name", player.name)
        put("teamName", player.teamName)
        put("leagueLabel", player.leagueLabel)
        put("standing", player.standing ?: JSONObject.NULL)
        put("nextMatch", player.nextMatch?.let { encodeMatch(it) } ?: JSONObject.NULL)
        put("lastMatch", player.lastMatch?.let { encodeMatch(it) } ?: JSONObject.NULL)
        put("news", JSONArray().apply {
            player.news.forEach { item ->
                put(JSONObject().put("title", item.title).put("link", item.link))
            }
        })
    }

    private fun encodeMatch(match: MatchInfo): JSONObject = JSONObject().apply {
        put("epochMillis", match.epochMillis)
        put("opponent", match.opponent)
        put("isHome", match.isHome)
        put("scoreText", match.scoreText ?: JSONObject.NULL)
        put("finished", match.finished)
    }

    private fun decode(root: JSONObject): Feed {
        val array = root.optJSONArray("players") ?: JSONArray()
        val players = (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let { decodePlayer(it) }
        }
        return Feed(updatedAt = root.optLong("updatedAt"), players = players)
    }

    private fun decodePlayer(obj: JSONObject): PlayerFeed {
        val newsArray = obj.optJSONArray("news") ?: JSONArray()
        val news = (0 until newsArray.length()).mapNotNull { index ->
            newsArray.optJSONObject(index)?.let {
                NewsItem(it.optString("title"), it.optString("link"))
            }
        }
        return PlayerFeed(
            key = obj.optString("key"),
            name = obj.optString("name"),
            teamName = obj.optString("teamName"),
            leagueLabel = obj.optString("leagueLabel"),
            standing = obj.optString("standing").ifBlank { null },
            nextMatch = obj.optJSONObject("nextMatch")?.let { decodeMatch(it) },
            lastMatch = obj.optJSONObject("lastMatch")?.let { decodeMatch(it) },
            news = news
        )
    }

    private fun decodeMatch(obj: JSONObject): MatchInfo = MatchInfo(
        epochMillis = obj.optLong("epochMillis"),
        opponent = obj.optString("opponent"),
        isHome = obj.optBoolean("isHome"),
        scoreText = obj.optString("scoreText").ifBlank { null },
        finished = obj.optBoolean("finished")
    )
}
