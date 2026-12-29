package com.rrgindia.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rrgindia.app.data.AutoRefreshInterval
import com.rrgindia.app.data.BenchmarkInfo
import com.rrgindia.app.data.IndexCatalog
import com.rrgindia.app.data.MarketClock
import com.rrgindia.app.data.MarketDataRepository
import com.rrgindia.app.data.MarketDataset
import com.rrgindia.app.data.MarketSession
import com.rrgindia.app.data.Quadrant
import com.rrgindia.app.data.RrgCalculator
import com.rrgindia.app.data.RrgSectorResult
import com.rrgindia.app.data.Timeframe
import com.rrgindia.app.data.WidgetStateStore
import com.rrgindia.app.widget.RrgWidgetUpdater
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    CHART("RRG Chart"),
    SIGNALS("Signals"),
    TABLE("Table"),
    WIDGETS("Widgets")
}

data class RrgUiState(
    val darkMode: Boolean = true,
    val timeframe: Timeframe = Timeframe.WEEKLY,
    val benchmark: BenchmarkInfo = IndexCatalog.defaultBenchmark,
    val tailLength: Int = 6,
    val selectedTab: AppTab = AppTab.CHART,
    val quadrantFilter: Quadrant? = null,
    val selectedSectorId: String = "defence",
    val showLabels: Boolean = true,
    val offsetBack: Int = 0,
    val isPlaying: Boolean = false,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val sourceLabel: String = "DEMO EOD",
    val isLiveData: Boolean = false,
    val asOfDate: String = "",
    val marketSession: MarketSession = MarketClock.currentSession(),
    val lastSyncedIst: String = "",
    val autoRefreshInterval: AutoRefreshInterval = AutoRefreshInterval.MIN_5,
    val marketHoursOnly: Boolean = true,
    val results: List<RrgSectorResult> = emptyList(),
    val customFeedUrl: String = ""
)

class RrgViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MarketDataRepository(application)
    private var weeklyDataset: MarketDataset = repo.loadDataset(Timeframe.WEEKLY)
    private var dailyDataset: MarketDataset = repo.loadDataset(Timeframe.DAILY)
    private var playbackJob: Job? = null
    private var autoRefreshJob: Job? = null

    private val _uiState = MutableStateFlow(
        RrgUiState(
            darkMode = repo.darkModeEnabled,
            timeframe = repo.selectedTimeframe,
            benchmark = IndexCatalog.findBenchmark(repo.selectedBenchmarkId),
            tailLength = repo.tailLength,
            autoRefreshInterval = repo.autoRefreshInterval,
            marketHoursOnly = repo.marketHoursOnly,
            customFeedUrl = repo.customFeedUrl,
            marketSession = MarketClock.currentSession(),
            lastSyncedIst = MarketClock.formattedIstTime()
        )
    )
    val uiState: StateFlow<RrgUiState> = _uiState.asStateFlow()

    init {
        recompute(pushWidgets = true)
        restartAutoRefreshLoop()
    }

    private fun currentDataset(tf: Timeframe): MarketDataset =
        if (tf == Timeframe.WEEKLY) weeklyDataset else dailyDataset

    fun setBenchmark(benchmark: BenchmarkInfo) {
        repo.selectedBenchmarkId = benchmark.id
        _uiState.update { it.copy(benchmark = benchmark) }
        recompute(pushWidgets = true)
    }

    fun setTimeframe(timeframe: Timeframe) {
        repo.selectedTimeframe = timeframe
        _uiState.update { it.copy(timeframe = timeframe, offsetBack = 0) }
        recompute(pushWidgets = true)
    }

    fun setTailLength(length: Int) {
        val clamped = length.coerceIn(5, 8)
        repo.tailLength = clamped
        _uiState.update { it.copy(tailLength = clamped) }
        recompute(pushWidgets = true)
    }

    fun setQuadrantFilter(quadrant: Quadrant?) {
        _uiState.update { it.copy(quadrantFilter = if (it.quadrantFilter == quadrant) null else quadrant) }
    }

    fun selectSector(sectorId: String, jumpToChart: Boolean = false) {
        _uiState.update {
            it.copy(
                selectedSectorId = sectorId,
                selectedTab = if (jumpToChart) AppTab.CHART else it.selectedTab
            )
        }
    }

    fun setTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleLabels() {
        _uiState.update { it.copy(showLabels = !it.showLabels) }
    }

    fun toggleDarkMode() {
        val next = !_uiState.value.darkMode
        repo.darkModeEnabled = next
        _uiState.update { it.copy(darkMode = next) }
    }

    fun setAutoRefreshInterval(interval: AutoRefreshInterval) {
        repo.autoRefreshInterval = interval
        _uiState.update { it.copy(autoRefreshInterval = interval) }
        restartAutoRefreshLoop()
    }

    fun setMarketHoursOnly(onlyMarketHours: Boolean) {
        repo.marketHoursOnly = onlyMarketHours
        _uiState.update { it.copy(marketHoursOnly = onlyMarketHours) }
    }

    fun setOffsetBack(offset: Int) {
        _uiState.update { it.copy(offsetBack = offset.coerceIn(0, 15)) }
        recompute(pushWidgets = false)
    }

    fun togglePlayback() {
        if (_uiState.value.isPlaying) {
            playbackJob?.cancel()
            _uiState.update { it.copy(isPlaying = false) }
            return
        }
        if (_uiState.value.offsetBack == 0) {
            _uiState.update { it.copy(offsetBack = 15) }
        }
        _uiState.update { it.copy(isPlaying = true) }
        playbackJob = viewModelScope.launch {
            while (true) {
                delay(550)
                val nextOffset = if (_uiState.value.offsetBack > 0) _uiState.value.offsetBack - 1 else 15
                _uiState.update { it.copy(offsetBack = nextOffset) }
                recompute(pushWidgets = false)
            }
        }
    }

    fun updateCustomFeedUrl(url: String) {
        repo.customFeedUrl = url
        _uiState.update { it.copy(customFeedUrl = url.trim()) }
    }

    /** Full sync: refreshes historical bars + latest quotes */
    fun syncLive(silent: Boolean = false) {
        if (_uiState.value.isSyncing) return
        val tf = _uiState.value.timeframe
        _uiState.update {
            it.copy(
                isSyncing = true,
                statusMessage = if (silent) it.statusMessage else "Syncing live NSE indices..."
            )
        }
        viewModelScope.launch {
            val dsNow = currentDataset(tf)
            // Fast intraday quote overlay when already live; otherwise full sync
            val res = if (dsNow.isLiveData) repo.refreshLiveQuotes(dsNow) else repo.syncLiveData(tf)
            res.onSuccess { ds ->
                if (tf == Timeframe.WEEKLY) weeklyDataset = ds else dailyDataset = ds
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        marketSession = MarketClock.currentSession(),
                        lastSyncedIst = MarketClock.formattedIstTime(),
                        statusMessage = if (silent) null else "Live synced (${ds.sourceLabel})",
                        offsetBack = 0
                    )
                }
                recompute(pushWidgets = true)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        marketSession = MarketClock.currentSession(),
                        statusMessage = if (silent) null else (err.message ?: "Live sync unavailable — using offline data")
                    )
                }
            }
        }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun restartAutoRefreshLoop() {
        autoRefreshJob?.cancel()
        val interval = _uiState.value.autoRefreshInterval
        if (interval == AutoRefreshInterval.OFF) return
        autoRefreshJob = viewModelScope.launch {
            while (true) {
                delay(interval.minutes * 60_000L)
                val session = MarketClock.currentSession()
                _uiState.update { it.copy(marketSession = session) }
                if (!_uiState.value.marketHoursOnly || session.isOpen) {
                    syncLive(silent = true)
                }
            }
        }
    }

    private fun recompute(pushWidgets: Boolean) {
        val state = _uiState.value
        val ds = currentDataset(state.timeframe)
        val results = RrgCalculator.compute(
            dataset = ds,
            benchmarkId = state.benchmark.id,
            tailLength = state.tailLength,
            offsetBack = state.offsetBack
        )
        val dateIdx = (ds.dates.size - 1 - state.offsetBack).coerceIn(0, (ds.dates.size - 1).coerceAtLeast(0))
        val asOf = ds.dates.getOrElse(dateIdx) { "" }

        _uiState.update {
            it.copy(
                results = results,
                asOfDate = asOf,
                sourceLabel = ds.sourceLabel,
                isLiveData = ds.isLiveData,
                marketSession = MarketClock.currentSession()
            )
        }

        if (pushWidgets && state.offsetBack == 0 && results.isNotEmpty()) {
            val app = getApplication<Application>()
            val snapshot = WidgetStateStore.buildSnapshot(
                benchmarkName = state.benchmark.displayName,
                timeframeCode = state.timeframe.code,
                asOfDate = asOf,
                isLiveData = ds.isLiveData,
                results = results
            )
            WidgetStateStore.save(app, snapshot)
            RrgWidgetUpdater.updateAll(app)
        }
    }

    override fun onCleared() {
        playbackJob?.cancel()
        autoRefreshJob?.cancel()
        super.onCleared()
    }
}
