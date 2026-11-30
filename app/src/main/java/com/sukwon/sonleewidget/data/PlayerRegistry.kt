package com.sukwon.sonleewidget.data

/** 추적할 선수와 ESPN 팀 식별자. 2026-27 시즌 소속팀 기준. */
data class PlayerSpec(
    val key: String,
    val name: String,
    val teamId: String,
    val leagueSlug: String,
    val leagueLabel: String,
    val newsQuery: String
)

object PlayerRegistry {
    const val SON = "son"
    const val LEE = "lee"

    val PLAYERS: List<PlayerSpec> = listOf(
        PlayerSpec(
            key = SON,
            name = "손흥민",
            teamId = "18966",
            leagueSlug = "usa.1",
            leagueLabel = "MLS",
            newsQuery = "손흥민"
        ),
        PlayerSpec(
            key = LEE,
            name = "이강인",
            teamId = "1068",
            leagueSlug = "esp.1",
            leagueLabel = "라리가",
            newsQuery = "이강인"
        )
    )
}
