package com.rrgindia.app.data

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Tracks live Indian equity market hours (NSE: 09:15–15:30 IST, Mon–Fri).
 */
object MarketClock {

    private val IST = ZoneId.of("Asia/Kolkata")
    private val PRE_OPEN_START = LocalTime.of(9, 0)
    private val MARKET_OPEN = LocalTime.of(9, 15)
    private val MARKET_CLOSE = LocalTime.of(15, 30)
    private val timeFmt = DateTimeFormatter.ofPattern("hh:mm a")

    fun currentSession(now: ZonedDateTime = ZonedDateTime.now(IST)): MarketSession {
        val day = now.dayOfWeek
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) return MarketSession.CLOSED
        val t = now.toLocalTime()
        return when {
            !t.isBefore(MARKET_OPEN) && !t.isAfter(MARKET_CLOSE) -> MarketSession.LIVE
            !t.isBefore(PRE_OPEN_START) && t.isBefore(MARKET_OPEN) -> MarketSession.PRE_OPEN
            else -> MarketSession.CLOSED
        }
    }

    fun formattedIstTime(now: ZonedDateTime = ZonedDateTime.now(IST)): String =
        "${now.format(timeFmt)} IST"
}
