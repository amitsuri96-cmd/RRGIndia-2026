package com.rrgindia.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Pluggable NSE market data client:
 * 1. Official niftyindices.com historical POST endpoint (cookie-bootstrapped best-effort)
 * 2. Custom JSON feed URL (recommended for reliable daily EOD production backend)
 * 3. Offline CSV parser compatible with niftyindices.com Historical Data downloads
 */
class NiftyIndicesClient {

    private val apiDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
    private val parseFmtList: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.ENGLISH)
    )

    /**
     * Fetches daily close history from niftyindices.com for a single index name.
     * Note: direct mobile access can occasionally be rate-limited or blocked by Akamai;
     * use a cached backend JSON feed URL in Settings for production reliability.
     */
    fun fetchIndexDailyCloses(
        nseIndexName: String,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<Pair<LocalDate, Double>> {
        val url = URL("https://www.niftyindices.com/Backpage.aspx/getHistoricaldatatabletoString")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 12_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Referer", "https://www.niftyindices.com/reports/historical-data")
            setRequestProperty("Origin", "https://www.niftyindices.com")
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"
            )
        }

        val payload = JSONObject().put(
            "cinfo",
            "{'name':'$nseIndexName','startDate':'${startDate.format(apiDateFmt)}','endDate':'${endDate.format(apiDateFmt)}','indexName':'$nseIndexName'}"
        )

        try {
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            val code = conn.responseCode
            if (code !in 200..299) return emptyList()

            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val inner = JSONObject(body).optString("d", "[]")
            val rows = JSONArray(inner)
            val result = mutableListOf<Pair<LocalDate, Double>>()
            for (i in 0 until rows.length()) {
                val obj = rows.getJSONObject(i)
                val dateStr = obj.optString("HistoricalDate").trim()
                val closeStr = obj.optString("CLOSE").replace(",", "").trim()
                val date = parseFlexibleDate(dateStr) ?: continue
                val close = closeStr.toDoubleOrNull() ?: continue
                result.add(date to close)
            }
            return result.sortedBy { it.first }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Fetches a pre-computed EOD dataset JSON from a custom backend feed:
     * {
     *   "dates": ["01 Jan", ...],
     *   "benchmarks": { "nifty50": [24100.5, ...], ... },
     *   "sectors": { "bank": [51200.2, ...], ... }
     * }
     */
    fun fetchFromJsonFeed(feedUrl: String, timeframe: Timeframe): MarketDataset? {
        val conn = (URL(feedUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            parseDatasetJson(body, timeframe, "LIVE FEED")
        } finally {
            conn.disconnect()
        }
    }

    fun parseDatasetJson(rawJson: String, timeframe: Timeframe, label: String): MarketDataset? {
        return runCatching {
            val root = JSONObject(rawJson)
            val datesArr = root.getJSONArray("dates")
            val dates = List(datesArr.length()) { datesArr.getString(it) }

            val bmObj = root.getJSONObject("benchmarks")
            val benchmarks = mutableMapOf<String, List<Double>>()
            bmObj.keys().forEach { key ->
                val arr = bmObj.getJSONArray(key)
                benchmarks[key] = List(arr.length()) { arr.getDouble(it) }
            }

            val secObj = root.getJSONObject("sectors")
            val sectors = mutableMapOf<String, List<Double>>()
            secObj.keys().forEach { key ->
                val arr = secObj.getJSONArray(key)
                sectors[key] = List(arr.length()) { arr.getDouble(it) }
            }

            MarketDataset(
                timeframe = timeframe,
                sourceLabel = label,
                isLiveData = true,
                dates = dates,
                benchmarks = benchmarks,
                sectors = sectors
            )
        }.getOrNull()
    }

    /**
     * Parses a CSV downloaded from niftyindices.com (needs Date + Close columns).
     */
    fun parseCsv(csvText: String): List<Pair<LocalDate, Double>> {
        val lines = csvText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.size < 2) return emptyList()
        val header = lines.first().split(",").map { it.trim().trim('"').lowercase(Locale.ENGLISH) }
        val dateIdx = header.indexOfFirst { it.contains("date") }
        val closeIdx = header.indexOfFirst { it == "close" || it.contains("close") }
        if (dateIdx < 0 || closeIdx < 0) return emptyList()

        return lines.drop(1).mapNotNull { line ->
            val cols = line.split(",").map { it.trim().trim('"') }
            if (cols.size <= maxOf(dateIdx, closeIdx)) return@mapNotNull null
            val date = parseFlexibleDate(cols[dateIdx]) ?: return@mapNotNull null
            val close = cols[closeIdx].replace(",", "").toDoubleOrNull() ?: return@mapNotNull null
            date to close
        }.sortedBy { it.first }
    }

    /**
     * Aggregates daily closes into Friday week-end closes for Weekly RRG timeframe.
     */
    fun resampleToWeekly(daily: List<Pair<LocalDate, Double>>): List<Pair<LocalDate, Double>> {
        return daily
            .groupBy { (date, _) -> date.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)) }
            .toSortedMap()
            .map { (weekEnd, entries) -> weekEnd to entries.last().second }
    }

    /**
     * Fetches live intraday index values from NSE allIndices endpoint (map of uppercase indexName -> last price).
     * Bootstraps session cookies from nseindia.com homepage first; gracefully returns empty map if blocked.
     */
    fun fetchLiveAllIndicesQuotes(): Map<String, Double> {
        return runCatching {
            val cookieConn = (URL("https://www.nseindia.com/").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 7_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
            }
            val cookies = cookieConn.headerFields["Set-Cookie"]
                ?.joinToString("; ") { it.substringBefore(";") }
                .orEmpty()
            cookieConn.disconnect()

            val apiConn = (URL("https://www.nseindia.com/api/allIndices").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Referer", "https://www.nseindia.com/market-data/live-market-indices")
                if (cookies.isNotBlank()) setRequestProperty("Cookie", cookies)
            }
            try {
                if (apiConn.responseCode !in 200..299) return@runCatching emptyMap()
                val body = BufferedReader(InputStreamReader(apiConn.inputStream)).use { it.readText() }
                val data = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyMap()
                val map = mutableMapOf<String, Double>()
                for (i in 0 until data.length()) {
                    val obj = data.getJSONObject(i)
                    val name = obj.optString("index").trim().uppercase(Locale.ENGLISH)
                    val last = obj.optDouble("last", Double.NaN)
                    if (name.isNotEmpty() && last.isFinite() && last > 0.0) {
                        map[name] = last
                    }
                }
                map
            } finally {
                apiConn.disconnect()
            }
        }.getOrDefault(emptyMap())
    }

    private fun parseFlexibleDate(input: String): LocalDate? {
        for (fmt in parseFmtList) {
            runCatching { return LocalDate.parse(input, fmt) }
        }
        return null
    }
}
