package com.sukwon.sonleewidget.data

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** 위젯과 앱 화면이 같은 문구를 쓰도록 모아 둔 표시용 포매터. 모든 시간은 Asia/Seoul. */
object Display {

    private val KST: ZoneId = ZoneId.of("Asia/Seoul")
    private val DOW = arrayOf("월", "화", "수", "목", "금", "토", "일")

    /** 12/03 (목) 05:30 */
    fun matchDateTime(epochMillis: Long): String {
        val t = Instant.ofEpochMilli(epochMillis).atZone(KST)
        return String.format(
            Locale.KOREA, "%02d/%02d (%s) %02d:%02d",
            t.monthValue, t.dayOfMonth, DOW[t.dayOfWeek.value - 1], t.hour, t.minute
        )
    }

    /** 12/03 (목) */
    fun dateWithDow(epochMillis: Long): String {
        val t = Instant.ofEpochMilli(epochMillis).atZone(KST)
        return String.format(
            Locale.KOREA, "%02d/%02d (%s)",
            t.monthValue, t.dayOfMonth, DOW[t.dayOfWeek.value - 1]
        )
    }

    /** 11/30 19:05 */
    fun shortDateTime(epochMillis: Long): String {
        val t = Instant.ofEpochMilli(epochMillis).atZone(KST)
        return String.format(Locale.KOREA, "%02d/%02d %02d:%02d", t.monthValue, t.dayOfMonth, t.hour, t.minute)
    }

    /** 위젯 한 줄: "다음 12/03 (목) 10:00 · vs 세인트루이스" 또는 최근 결과 */
    fun widgetMatchLine(p: PlayerFeed): String {
        p.nextMatch?.let { return "다음 ${matchDateTime(it.epochMillis)} · vs ${it.opponent}" }
        p.lastMatch?.let { return "최근 ${dateWithDow(it.epochMillis)} · ${it.opponent} ${it.scoreText ?: ""}".trim() }
        return "예정된 경기 없음"
    }
}
