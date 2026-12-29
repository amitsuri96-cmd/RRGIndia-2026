package com.rrgindia.app

import com.rrgindia.app.data.IndexCatalog
import com.rrgindia.app.data.Quadrant
import com.rrgindia.app.data.RrgCalculator
import com.rrgindia.app.data.RrgPoint
import com.rrgindia.app.data.SeedDataGenerator
import com.rrgindia.app.data.Timeframe
import com.rrgindia.app.data.TradeSignal
import com.rrgindia.app.data.TradeSignalsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RrgCalculatorTest {

    @Test
    fun sectorsCountNoNiftyAndHaveTopStocks() {
        assertEquals(25, IndexCatalog.sectors.size)
        IndexCatalog.sectors.forEach { sector ->
            assertFalse(
                "Sector displayName must never contain Nifty: ${sector.displayName}",
                sector.displayName.contains("nifty", ignoreCase = true)
            )
            assertTrue(
                "Sector ${sector.displayName} should include top liquid NSE stocks",
                sector.topStocks.size >= 4
            )
        }
    }

    @Test
    fun benchmarksCountAndDefault() {
        assertEquals(7, IndexCatalog.benchmarks.size)
        assertEquals("Nifty 50", IndexCatalog.defaultBenchmark.displayName)
    }

    @Test
    fun quadrantClassificationMatchesStandardRrg() {
        assertEquals(Quadrant.LEADING, RrgCalculator.classify(101.5, 100.8))
        assertEquals(Quadrant.WEAKENING, RrgCalculator.classify(101.5, 99.2))
        assertEquals(Quadrant.LAGGING, RrgCalculator.classify(98.5, 99.2))
        assertEquals(Quadrant.IMPROVING, RrgCalculator.classify(98.5, 100.8))
    }

    @Test
    fun signalsAndCrossoverDetectionWork() {
        val (sigLead, _) = TradeSignalsEngine.classify(Quadrant.LEADING, 102.0, 101.5, 0.25, 0.15)
        assertEquals(TradeSignal.POSITIONAL_BUY, sigLead)

        val (sigImp, _) = TradeSignalsEngine.classify(Quadrant.IMPROVING, 99.1, 101.2, 0.20, 0.35)
        assertEquals(TradeSignal.SWING_ENTRY, sigImp)

        val (sigLag, _) = TradeSignalsEngine.classify(Quadrant.LAGGING, 97.5, 98.2, -0.2, -0.3)
        assertEquals(TradeSignal.AVOID, sigLag)

        val crossTail = listOf(
            RrgPoint(98.9, 100.5),
            RrgPoint(99.6, 100.8),
            RrgPoint(100.4, 101.1)
        )
        assertEquals("NEW → LEAD", TradeSignalsEngine.detectCrossover(crossTail))
        assertNotNull(TradeSignalsEngine.detectCrossover(crossTail))
    }

    @Test
    fun computeProducesValidTailsAndFiniteCoordinates() {
        val ds = SeedDataGenerator.generate(Timeframe.WEEKLY)
        val results = RrgCalculator.compute(ds, IndexCatalog.defaultBenchmark.id, tailLength = 6)
        assertEquals(25, results.size)
        results.forEach { r ->
            assertEquals(6, r.tail.size)
            assertTrue(r.currentRatio.isFinite())
            assertTrue(r.currentMomentum.isFinite())
        }
    }

    @Test
    fun tailLengthClampsToFiveThroughEight() {
        val ds = SeedDataGenerator.generate(Timeframe.DAILY)
        val shortTail = RrgCalculator.compute(ds, "nifty50", tailLength = 2)
        val longTail = RrgCalculator.compute(ds, "nifty50", tailLength = 12)
        assertEquals(5, shortTail.first().tail.size)
        assertEquals(8, longTail.first().tail.size)
    }
}
