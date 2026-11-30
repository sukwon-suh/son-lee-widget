package com.sukwon.sonleewidget.data

import org.json.JSONObject
import java.time.Instant

/** ESPN 공개 일정 API(site.api.espn.com) 파서. */
object EspnClient {

    private const val BASE = "https://site.api.espn.com/apis/site/v2/sports/soccer"

    fun fetchPlayer(spec: PlayerSpec): PlayerFeed {
        val team = JSONObject(Http.get("$BASE/${spec.leagueSlug}/teams/${spec.teamId}")).optJSONObject("team")
            ?: throw IllegalStateException("ESPN team 응답을 읽을 수 없습니다")

        val teamName = KoreanNames.of(team.optString("displayName"))
        val standing = standingText(team.optString("standingSummary"), spec.leagueLabel)

        val next = team.optJSONArray("nextEvent")
            ?.optJSONObject(0)
            ?.let { toMatch(it, spec) }
            ?.takeIf { !it.finished }

        val last = runCatching { lastMatch(spec) }.getOrNull()
        val news = runCatching { NewsClient.fetch(spec.newsQuery, 3) }.getOrElse { emptyList() }

        return PlayerFeed(
            key = spec.key,
            name = spec.name,
            teamName = teamName,
            leagueLabel = spec.leagueLabel,
            standing = standing,
            nextMatch = next,
            lastMatch = last,
            news = news
        )
    }

    /** 팀 일정에서 가장 최근에 끝난 경기를 찾는다. (응답은 최신순) */
    private fun lastMatch(spec: PlayerSpec): MatchInfo? {
        val events = JSONObject(Http.get("$BASE/${spec.leagueSlug}/teams/${spec.teamId}/schedule"))
            .optJSONArray("events") ?: return null
        var best: MatchInfo? = null
        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            val match = toMatch(event, spec)
            if (!match.finished) continue
            if (best == null || match.epochMillis > best.epochMillis) best = match
        }
        return best
    }

    private fun toMatch(event: JSONObject, spec: PlayerSpec): MatchInfo {
        val competition = event.getJSONArray("competitions").getJSONObject(0)
        var opponent = "상대 미정"
        var isHome = false
        var myScore = -1
        var opponentScore = -1

        val competitors = competition.getJSONArray("competitors")
        for (i in 0 until competitors.length()) {
            val c = competitors.getJSONObject(i)
            val team = c.optJSONObject("team") ?: continue
            val score = c.optJSONObject("score")?.optInt("value", -1) ?: -1
            if (team.optString("id") == spec.teamId) {
                isHome = c.optString("homeAway") == "home"
                myScore = score
            } else {
                opponent = KoreanNames.of(team.optString("displayName"))
                opponentScore = score
            }
        }

        val state = competition.optJSONObject("status")
            ?.optJSONObject("type")
            ?.optString("state") ?: "pre"
        val finished = state == "post"
        val scoreText = if (finished && myScore >= 0 && opponentScore >= 0) {
            val result = when {
                myScore > opponentScore -> "승"
                myScore < opponentScore -> "패"
                else -> "무"
            }
            "$myScore-$opponentScore $result"
        } else {
            null
        }

        val epoch = runCatching { Instant.parse(event.getString("date")).toEpochMilli() }
            .getOrElse { System.currentTimeMillis() }

        return MatchInfo(
            epochMillis = epoch,
            opponent = opponent,
            isHome = isHome,
            scoreText = scoreText,
            finished = finished
        )
    }

    /** "2nd in Spanish LALIGA" -> "라리가 2위" */
    private fun standingText(summary: String, leagueLabel: String): String? {
        if (summary.isBlank()) return null
        val found = Regex("(\\d+)(?:st|nd|rd|th)\\s+in\\s+(.+)").find(summary) ?: return summary
        return "$leagueLabel ${found.groupValues[1]}위"
    }
}
