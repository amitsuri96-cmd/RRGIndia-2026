package com.rrgindia.app.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Deterministic offline seed dataset generator so the app launches instantly
 * with realistic cyclical sector rotation even before the first live NSE sync.
 * Clearly labeled as DEMO DATA in the UI.
 */
object SeedDataGenerator {

    private const val BAR_COUNT = 114
    private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM")

    fun generate(timeframe: Timeframe): MarketDataset {
        val stepScale = if (timeframe == Timeframe.WEEKLY) 1.0 else 0.48
        val baseRng = Random(42)
        val baseCurve = List(BAR_COUNT) { i ->
            val wave = 0.04 * sin(i * 0.08 * stepScale) + 0.012 * (baseRng.nextDouble() - 0.5)
            1000.0 * exp(0.0014 * i * stepScale + wave)
        }

        val benchmarks = IndexCatalog.benchmarks.mapIndexed { idx, bm ->
            val rng = Random(100 + idx * 17)
            bm.id to baseCurve.mapIndexed { i, v ->
                val extra = bm.seedAmplitude * sin(i * 0.13 * stepScale + bm.seedPhase) +
                    (bm.seedDrift - 0.0012) * i * stepScale
                val noise = 0.005 * (rng.nextDouble() - 0.5)
                v * exp(extra + noise)
            }
        }.toMap()

        val sectors = IndexCatalog.sectors.mapIndexed { idx, sector ->
            val rng = Random(500 + idx * 31)
            var noiseAcc = 0.0
            sector.id to baseCurve.mapIndexed { i, v ->
                noiseAcc = noiseAcc * 0.72 + (rng.nextDouble() - 0.5) * 0.011
                val cyc = sector.seedAmplitude * sin(i * sector.seedSpeed * stepScale + sector.seedPhase)
                val drift = (sector.seedDrift - 0.0012) * min(i, 60) * 0.35 * stepScale
                v * exp(cyc + drift + noiseAcc)
            }
        }.toMap()

        val endDate = LocalDate.of(2026, 12, 25)
        val dates = (BAR_COUNT - 1 downTo 0).map { back ->
            val d = if (timeframe == Timeframe.WEEKLY) {
                endDate.minusWeeks(back.toLong())
            } else {
                endDate.minusDays((back * 1.4).toLong())
            }
            d.format(dateFmt)
        }

        return MarketDataset(
            timeframe = timeframe,
            sourceLabel = "DEMO EOD",
            isLiveData = false,
            dates = dates,
            benchmarks = benchmarks,
            sectors = sectors
        )
    }
}
