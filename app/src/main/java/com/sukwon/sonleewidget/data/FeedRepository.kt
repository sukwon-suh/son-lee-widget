package com.sukwon.sonleewidget.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

object FeedRepository {

    /** 두 선수를 동시에 받아 온다. 한쪽이 실패하면 직전 캐시로 채운다. */
    suspend fun fetchAll(context: Context): Feed = coroutineScope {
        val previous = FeedCache.read(context)?.players?.associateBy { it.key }.orEmpty()
        val players = PlayerRegistry.PLAYERS.map { spec ->
            async(Dispatchers.IO) {
                runCatching { EspnClient.fetchPlayer(spec) }.getOrElse {
                    previous[spec.key] ?: PlayerFeed(
                        key = spec.key,
                        name = spec.name,
                        teamName = "확인 중",
                        leagueLabel = spec.leagueLabel,
                        standing = null,
                        nextMatch = null,
                        lastMatch = null,
                        news = emptyList()
                    )
                }
            }
        }.awaitAll()
        Feed(updatedAt = System.currentTimeMillis(), players = players)
    }

    suspend fun refreshAndStore(context: Context): Feed {
        val feed = fetchAll(context)
        FeedCache.write(context, feed)
        return feed
    }
}
