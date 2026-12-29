package com.rrgindia.app.data

/**
 * Classifies each sector's RRG rotation state into objective swing / positional
 * focus buckets and detects fresh quadrant crossovers over the last 1-3 periods.
 */
object TradeSignalsEngine {

    fun classify(
        quadrant: Quadrant,
        rsRatio: Double,
        rsMomentum: Double,
        deltaRatio: Double,
        deltaMomentum: Double
    ): Pair<TradeSignal, Double> {
        val ratioEdge = rsRatio - 100.0
        val momEdge = rsMomentum - 100.0
        val score = (ratioEdge * 0.55) + (momEdge * 0.45) + (deltaMomentum * 0.8) + (deltaRatio * 0.4)

        val signal = when (quadrant) {
            Quadrant.LEADING -> {
                if (deltaMomentum >= -0.05 || deltaRatio > 0.15) TradeSignal.POSITIONAL_BUY
                else TradeSignal.HOLD_TRAIL
            }
            Quadrant.IMPROVING -> {
                if (deltaMomentum >= 0.0) TradeSignal.SWING_ENTRY
                else TradeSignal.AVOID
            }
            Quadrant.WEAKENING -> {
                if (rsRatio >= 101.2 && deltaMomentum >= -0.25) TradeSignal.HOLD_TRAIL
                else TradeSignal.TRIM_BOOK
            }
            Quadrant.LAGGING -> {
                if (rsMomentum >= 99.2 && deltaMomentum > 0.15) TradeSignal.SWING_ENTRY
                else TradeSignal.AVOID
            }
        }
        return signal to score
    }

    /**
     * Detects if a sector crossed into its current quadrant within the last 1-3 periods.
     */
    fun detectCrossover(tail: List<RrgPoint>): String? {
        if (tail.size < 2) return null
        val current = RrgCalculator.classify(tail.last().rsRatio, tail.last().rsMomentum)
        val lookbackStart = (tail.size - 4).coerceAtLeast(0)
        for (i in (tail.size - 2) downTo lookbackStart) {
            val prevQ = RrgCalculator.classify(tail[i].rsRatio, tail[i].rsMomentum)
            if (prevQ != current) {
                return when (current) {
                    Quadrant.LEADING -> "NEW → LEAD"
                    Quadrant.IMPROVING -> "NEW → IMP"
                    Quadrant.WEAKENING -> "→ WEAK"
                    Quadrant.LAGGING -> "→ LAG"
                }
            }
        }
        return null
    }
}
