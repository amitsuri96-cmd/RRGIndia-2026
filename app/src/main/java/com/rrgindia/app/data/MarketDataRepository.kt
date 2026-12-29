package com.rrgindia.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Coordinates cached EOD data, live sync via custom JSON feed or niftyindices.com,
 * and immediate offline seed fallback.
 */
class MarketDataRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("rrg_india_prefs", Context.MODE_PRIVATE)
    private val client = NiftyIndicesClient()
    private val displayFmt = DateTimeFormatter.ofPattern("dd MMM")

    var customFeedUrl: String
        get() = prefs.getString("custom_feed_url", "") ?: ""
        set(value) = prefs.edit().putString("custom_feed_url", value.trim()).apply()

    var darkModeEnabled: Boolean
        get() = prefs.getBoolean("dark_mode", true)
        set(value) = prefs.edit().putBoolean("dark_mode", value).apply()

    var selectedBenchmarkId: String
        get() = prefs.getString("benchmark_id", IndexCatalog.defaultBenchmark.id)
            ?: IndexCatalog.defaultBenchmark.id
        set(value) = prefs.edit().putString("benchmark_id", value).apply()

    var selectedTimeframe: Timeframe
        get() = Timeframe.entries.firstOrNull {
            it.code == prefs.getString("timeframe", Timeframe.WEEKLY.code)
        } ?: Timeframe.WEEKLY
        set(value) = prefs.edit().putString("timeframe", value.code).apply()

    var tailLength: Int
        get() = prefs.getInt("tail_length", 6).coerceIn(5, 8)
        set(value) = prefs.edit().putInt("tail_length", value.coerceIn(5, 8)).apply()

    var autoRefreshInterval: AutoRefreshInterval
        get() = AutoRefreshInterval.entries.firstOrNull {
            it.minutes == prefs.getInt("auto_refresh_min", AutoRefreshInterval.MIN_5.minutes)
        } ?: AutoRefreshInterval.MIN_5
        set(value) = prefs.edit().putInt("auto_refresh_min", value.minutes).apply()

    var marketHoursOnly: Boolean
        get() = prefs.getBoolean("market_hours_only", true)
        set(value) = prefs.edit().putBoolean("market_hours_only", value).apply()

    fun loadDataset(timeframe: Timeframe): MarketDataset {
        val cached = prefs.getString("cache_${timeframe.code}", null)
        if (!cached.isNullOrBlank()) {
            client.parseDatasetJson(cached, timeframe, "CACHED NSE")?.let { return it }
        }
        return SeedDataGenerator.generate(timeframe)
    }

    /**
     * Attempts live refresh:
     * 1. If a custom EOD JSON feed URL is configured, fetches from it first.
     * 2. Otherwise queries niftyindices.com directly for all 7 benchmarks + 25 sectors.
     * Returns updated dataset or null if network/endpoint is unavailable.
     */
    suspend fun syncLiveData(timeframe: Timeframe): Result<MarketDataset> = withContext(Dispatchers.IO) {
        val feed = customFeedUrl
        if (feed.isNotBlank()) {
            val fromFeed = runCatching { client.fetchFromJsonFeed(feed, timeframe) }.getOrNull()
            if (fromFeed != null && fromFeed.dates.size >= 20) {
                return@withContext Result.success(fromFeed)
            }
        }

        val end = LocalDate.now()
        val start = if (timeframe == Timeframe.WEEKLY) end.minusYears(2) else end.minusMonths(9)

        val defaultBm = client.fetchIndexDailyCloses(IndexCatalog.defaultBenchmark.nseIndexName, start, end)
        if (defaultBm.size < 25) {
            return@withContext Result.failure(
                IllegalStateException("NSE endpoint unreachable or blocked. Using offline dataset.")
            )
        }

        val refSeries = if (timeframe == Timeframe.WEEKLY) client.resampleToWeekly(defaultBm) else defaultBm
        val refDates = refSeries.map { it.first }
        val datesLabels = refDates.map { it.format(displayFmt) }

        val bmMap = mutableMapOf<String, List<Double>>()
        bmMap[IndexCatalog.defaultBenchmark.id] = refSeries.map { it.second }
        IndexCatalog.benchmarks.drop(1).forEach { bm ->
            val raw = runCatching { client.fetchIndexDailyCloses(bm.nseIndexName, start, end) }.getOrDefault(emptyList())
            val aligned = alignToDates(refDates, if (timeframe == Timeframe.WEEKLY) client.resampleToWeekly(raw) else raw)
            if (aligned != null) bmMap[bm.id] = aligned
        }

        val secMap = mutableMapOf<String, List<Double>>()
        IndexCatalog.sectors.forEach { sec ->
            val raw = runCatching { client.fetchIndexDailyCloses(sec.nseIndexName, start, end) }.getOrDefault(emptyList())
            val aligned = alignToDates(refDates, if (timeframe == Timeframe.WEEKLY) client.resampleToWeekly(raw) else raw)
            if (aligned != null) secMap[sec.id] = aligned
        }

        if (secMap.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No sectoral indices returned from NSE."))
        }

        return@withContext Result.success(
            MarketDataset(
                timeframe = timeframe,
                sourceLabel = "LIVE NSE",
                isLiveData = true,
                dates = datesLabels,
                benchmarks = bmMap,
                sectors = secMap
            )
        )
    }

    /**
     * Lightweight live tick refresh: updates the latest bar in-place from NSE live quotes
     * or fetches from the custom EOD/intraday JSON feed URL if configured.
     */
    suspend fun refreshLiveQuotes(current: MarketDataset): Result<MarketDataset> = withContext(Dispatchers.IO) {
        val feed = customFeedUrl
        if (feed.isNotBlank()) {
            val fromFeed = runCatching { client.fetchFromJsonFeed(feed, current.timeframe) }.getOrNull()
            if (fromFeed != null && fromFeed.dates.size >= 20) {
                return@withContext Result.success(fromFeed)
            }
        }
        val quotes = client.fetchLiveAllIndicesQuotes()
        if (quotes.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Live NSE quotes unavailable right now."))
        }

        val updatedBm = current.benchmarks.mapValues { (id, series) ->
            val nseName = IndexCatalog.benchmarks.firstOrNull { it.id == id }?.nseIndexName
            val live = nseName?.let { quotes[it] }
            if (live != null && series.isNotEmpty()) series.dropLast(1) + live else series
        }
        val updatedSec = current.sectors.mapValues { (id, series) ->
            val nseName = IndexCatalog.sectors.firstOrNull { it.id == id }?.nseIndexName
            val live = nseName?.let { quotes[it] }
            if (live != null && series.isNotEmpty()) series.dropLast(1) + live else series
        }
        Result.success(
            current.copy(
                sourceLabel = "LIVE NSE",
                isLiveData = true,
                benchmarks = updatedBm,
                sectors = updatedSec
            )
        )
    }

    private fun alignToDates(
        refDates: List<LocalDate>,
        series: List<Pair<LocalDate, Double>>
    ): List<Double>? {
        if (series.size < refDates.size / 2) return null
        val lookup = series.toMap()
        var lastKnown = series.first().second
        return refDates.map { date ->
            val found = lookup[date]
            if (found != null) {
                lastKnown = found
                found
            } else {
                lastKnown
            }
        }
    }
}
