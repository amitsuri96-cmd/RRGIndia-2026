package com.rrgindia.app.data

/**
 * Display name NEVER contains "Nifty" for sectors.
 * Internal NSE / Yahoo / TradingView identifiers are kept strictly for data fetching.
 */
data class SectorInfo(
    val id: String,
    val displayName: String,
    val nseIndexName: String,
    val yahooTicker: String?,
    val tradingViewSymbol: String?,
    val topStocks: List<String>,
    val seedPhase: Double,
    val seedSpeed: Double,
    val seedAmplitude: Double,
    val seedDrift: Double
)

data class BenchmarkInfo(
    val id: String,
    val displayName: String,
    val nseIndexName: String,
    val yahooTicker: String?,
    val tradingViewSymbol: String?,
    val seedAmplitude: Double,
    val seedPhase: Double,
    val seedDrift: Double
)

enum class Timeframe(val code: String, val label: String, val rrgWindow: Int, val momentumLag: Int) {
    WEEKLY("1W", "Weekly", rrgWindow = 14, momentumLag = 4),
    DAILY("1D", "Daily", rrgWindow = 20, momentumLag = 5)
}

enum class Quadrant(val label: String, val shortLabel: String) {
    LEADING("Leading", "LEAD"),
    WEAKENING("Weakening", "WEAK"),
    LAGGING("Lagging", "LAG"),
    IMPROVING("Improving", "IMP")
}

enum class TradeSignal(
    val title: String,
    val horizon: String,
    val shortBadge: String,
    val actionHint: String
) {
    POSITIONAL_BUY(
        title = "Positional Buy Focus",
        horizon = "3–12 wks",
        shortBadge = "POS BUY",
        actionHint = "Strong leader with accelerating relative momentum"
    ),
    SWING_ENTRY(
        title = "Swing Early Entry",
        horizon = "1–4 wks",
        shortBadge = "SWING",
        actionHint = "Turning up from underperformance — catch early rotation"
    ),
    HOLD_TRAIL(
        title = "Hold / Trail SL",
        horizon = "Manage",
        shortBadge = "HOLD",
        actionHint = "Still outperforming benchmark but momentum cooling"
    ),
    TRIM_BOOK(
        title = "Trim / Book Profit",
        horizon = "Caution",
        shortBadge = "TRIM",
        actionHint = "Momentum dropping fast — tighten stops on longs"
    ),
    AVOID(
        title = "Avoid New Longs",
        horizon = "Wait",
        shortBadge = "AVOID",
        actionHint = "Underperforming with weak momentum — wait for turn"
    )
}

enum class AutoRefreshInterval(val minutes: Int, val label: String) {
    OFF(0, "Off"),
    MIN_1(1, "1m"),
    MIN_5(5, "5m"),
    MIN_15(15, "15m")
}

enum class MarketSession(val label: String, val isOpen: Boolean) {
    LIVE("LIVE • NSE", true),
    PRE_OPEN("PRE-OPEN", false),
    CLOSED("CLOSED", false)
}

data class MarketDataset(
    val timeframe: Timeframe,
    val sourceLabel: String,
    val isLiveData: Boolean,
    val dates: List<String>,
    val benchmarks: Map<String, List<Double>>,
    val sectors: Map<String, List<Double>>
)

data class RrgPoint(
    val rsRatio: Double,
    val rsMomentum: Double
)

data class RrgSectorResult(
    val sector: SectorInfo,
    val currentRatio: Double,
    val currentMomentum: Double,
    val deltaRatio: Double,
    val deltaMomentum: Double,
    val quadrant: Quadrant,
    val tail: List<RrgPoint>,
    val rsLineRecent: List<Double>,
    val periodChangePct: Double,
    val headingArrow: String,
    val distanceFromCenter: Double,
    val signal: TradeSignal = TradeSignal.HOLD_TRAIL,
    val signalScore: Double = 0.0,
    val crossoverBadge: String? = null
)

data class WidgetSnapshot(
    val benchmarkName: String,
    val timeframeCode: String,
    val asOfDate: String,
    val isLiveData: Boolean,
    val leading: List<WidgetSectorItem>,
    val improving: List<WidgetSectorItem>,
    val miniPoints: List<WidgetMiniSector>
)

data class WidgetSectorItem(
    val displayName: String,
    val rsRatio: Double,
    val rsMomentum: Double,
    val headingArrow: String
)

data class WidgetMiniSector(
    val displayName: String,
    val quadrant: Quadrant,
    val tail: List<RrgPoint>
)
