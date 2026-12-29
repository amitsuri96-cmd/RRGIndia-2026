package com.rrgindia.app.data

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Standard JdK-style Relative Rotation Graph (RRG) engine.
 *
 * 1. Raw RS = 100 * (Sector Close / Benchmark Close)
 * 2. JdK RS-Ratio = 100 + z-score(Raw RS, rollingWindow) * scale, EMA-smoothed
 * 3. ROC = % change of RS-Ratio over momentumLag periods
 * 4. JdK RS-Momentum = 100 + z-score(ROC, rollingWindow) * scale, EMA-smoothed
 *
 * Both axes oscillate around 100.0 (the benchmark origin), producing smooth clockwise tails.
 */
object RrgCalculator {

    private const val SCALE_FACTOR = 1.45
    private const val SMOOTH_SPAN = 3

    fun compute(
        dataset: MarketDataset,
        benchmarkId: String,
        tailLength: Int,
        offsetBack: Int = 0
    ): List<RrgSectorResult> {
        val clampedTail = tailLength.coerceIn(5, 8)
        val benchCloses = dataset.benchmarks[benchmarkId]
            ?: dataset.benchmarks[IndexCatalog.defaultBenchmark.id]
            ?: return emptyList()

        val n = benchCloses.size
        if (n < 5) return emptyList()

        val evalIndex = (n - 1 - offsetBack.coerceAtLeast(0)).coerceIn(1, n - 1)
        val window = dataset.timeframe.rrgWindow
        val momLag = dataset.timeframe.momentumLag

        return IndexCatalog.sectors.mapNotNull { sector ->
            val secCloses = dataset.sectors[sector.id] ?: return@mapNotNull null
            if (secCloses.size < n) return@mapNotNull null

            val rs = DoubleArray(n) { i ->
                val b = benchCloses[i].takeIf { it > 0.0 } ?: 1.0
                100.0 * (secCloses[i] / b)
            }

            val rawRatio = DoubleArray(n) { i ->
                val mean = rollingMean(rs, i, window)
                val sd = rollingStd(rs, i, window, mean).takeIf { it > 1e-6 } ?: 1e-6
                100.0 + ((rs[i] - mean) / sd) * SCALE_FACTOR
            }
            val rsRatio = ema(rawRatio, SMOOTH_SPAN)

            val roc = DoubleArray(n) { i ->
                val prev = if (i >= momLag) rsRatio[i - momLag] else rsRatio[0]
                if (prev != 0.0) ((rsRatio[i] / prev) - 1.0) * 100.0 else 0.0
            }
            val rawMom = DoubleArray(n) { i ->
                val mean = rollingMean(roc, i, window)
                val sd = rollingStd(roc, i, window, mean).takeIf { it > 1e-6 } ?: 1e-6
                100.0 + ((roc[i] - mean) / sd) * SCALE_FACTOR
            }
            val rsMom = ema(rawMom, SMOOTH_SPAN)

            val currentX = rsRatio[evalIndex]
            val currentY = rsMom[evalIndex]
            val prevX = rsRatio[max(0, evalIndex - 1)]
            val prevY = rsMom[max(0, evalIndex - 1)]
            val dx = currentX - prevX
            val dy = currentY - prevY

            val tail = (clampedTail - 1 downTo 0).map { k ->
                val idx = max(0, evalIndex - k)
                RrgPoint(rsRatio[idx], rsMom[idx])
            }

            val recentStart = max(0, evalIndex - 23)
            val rsRecent = (recentStart..evalIndex).map { rs[it] }

            val closeNow = secCloses[evalIndex]
            val closePrev = secCloses[max(0, evalIndex - 1)]
            val pctChg = if (closePrev > 0.0) ((closeNow / closePrev) - 1.0) * 100.0 else 0.0

            val quadrant = classify(currentX, currentY)
            val (signal, score) = TradeSignalsEngine.classify(quadrant, currentX, currentY, dx, dy)
            val crossover = TradeSignalsEngine.detectCrossover(tail)

            RrgSectorResult(
                sector = sector,
                currentRatio = currentX,
                currentMomentum = currentY,
                deltaRatio = dx,
                deltaMomentum = dy,
                quadrant = quadrant,
                tail = tail,
                rsLineRecent = rsRecent,
                periodChangePct = pctChg,
                headingArrow = headingArrow(dx, dy),
                distanceFromCenter = hypot(currentX - 100.0, currentY - 100.0),
                signal = signal,
                signalScore = score,
                crossoverBadge = crossover
            )
        }
    }

    fun classify(rsRatio: Double, rsMomentum: Double): Quadrant = when {
        rsRatio >= 100.0 && rsMomentum >= 100.0 -> Quadrant.LEADING
        rsRatio >= 100.0 && rsMomentum < 100.0 -> Quadrant.WEAKENING
        rsRatio < 100.0 && rsMomentum < 100.0 -> Quadrant.LAGGING
        else -> Quadrant.IMPROVING
    }

    fun headingArrow(dx: Double, dy: Double): String {
        val deg = Math.toDegrees(atan2(dy, dx))
        return when {
            deg >= 22.5 && deg < 67.5 -> "↗"
            deg >= 67.5 && deg < 112.5 -> "↑"
            deg >= 112.5 && deg < 157.5 -> "↖"
            deg >= -67.5 && deg < -22.5 -> "↘"
            deg >= -112.5 && deg < -67.5 -> "↓"
            deg >= -157.5 && deg < -112.5 -> "↙"
            deg >= -22.5 && deg < 22.5 -> "→"
            else -> "←"
        }
    }

    private fun rollingMean(values: DoubleArray, endIdx: Int, window: Int): Double {
        val start = max(0, endIdx - window + 1)
        var sum = 0.0
        for (i in start..endIdx) sum += values[i]
        return sum / (endIdx - start + 1)
    }

    private fun rollingStd(values: DoubleArray, endIdx: Int, window: Int, mean: Double): Double {
        val start = max(0, endIdx - window + 1)
        var sumSq = 0.0
        for (i in start..endIdx) {
            val d = values[i] - mean
            sumSq += d * d
        }
        return sqrt(sumSq / max(1, endIdx - start + 1))
    }

    private fun ema(values: DoubleArray, span: Int): DoubleArray {
        if (values.isEmpty()) return values
        val k = 2.0 / (span + 1.0)
        val out = DoubleArray(values.size)
        out[0] = values[0]
        for (i in 1 until values.size) {
            out[i] = values[i] * k + out[i - 1] * (1.0 - k)
        }
        return out
    }
}
