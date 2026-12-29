package com.rrgindia.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rrgindia.app.data.RrgSectorResult
import com.rrgindia.app.data.TradeSignal
import com.rrgindia.app.ui.theme.LocalRrgPalette

/**
 * Objective RRG Swing-to-Positional Sector Playbook.
 * Groups all 25 clean sectors by rotation strength and surfaces top liquid NSE leader stocks.
 */
@Composable
fun SignalsScreen(
    results: List<RrgSectorResult>,
    benchmarkName: String,
    timeframeCode: String,
    onSelectSector: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRrgPalette.current

    val groups = remember(results) {
        listOf(
            TradeSignal.POSITIONAL_BUY to results.filter { it.signal == TradeSignal.POSITIONAL_BUY }.sortedByDescending { it.signalScore },
            TradeSignal.SWING_ENTRY to results.filter { it.signal == TradeSignal.SWING_ENTRY }.sortedByDescending { it.signalScore },
            TradeSignal.HOLD_TRAIL to results.filter { it.signal == TradeSignal.HOLD_TRAIL }.sortedByDescending { it.currentRatio },
            TradeSignal.TRIM_BOOK to results.filter { it.signal == TradeSignal.TRIM_BOOK }.sortedBy { it.deltaMomentum },
            TradeSignal.AVOID to results.filter { it.signal == TradeSignal.AVOID }.sortedBy { it.signalScore }
        ).filter { it.second.isNotEmpty() }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Fresh crossover alert strip
        val crossovers = remember(results) { results.filter { it.crossoverBadge != null } }
        if (crossovers.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "FRESH ROTATION CROSSOVERS ($timeframeCode vs $benchmarkName)",
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    crossovers.forEach { item ->
                        val c = palette.colorFor(item.quadrant)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(c.copy(alpha = 0.16f))
                                .border(1.dp, c.copy(alpha = 0.4f), RoundedCornerShape(50))
                                .clickable { onSelectSector(item.sector.id) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.sector.displayName, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(item.crossoverBadge ?: "", color = c, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        groups.forEach { (signal, sectors) ->
            val accent = when (signal) {
                TradeSignal.POSITIONAL_BUY -> palette.leading
                TradeSignal.SWING_ENTRY -> palette.improving
                TradeSignal.HOLD_TRAIL -> palette.weakening
                TradeSignal.TRIM_BOOK -> palette.lagging
                TradeSignal.AVOID -> palette.textMuted
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(signal.title, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(signal.actionHint, color = palette.textMuted, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(signal.horizon, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                sectors.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceVariant)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .clickable { onSelectSector(item.sector.id) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.sector.displayName, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                item.crossoverBadge?.let { badge ->
                                    Text(
                                        badge,
                                        color = accent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(accent.copy(alpha = 0.16f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "%.1f / %.1f %s".format(item.currentRatio, item.currentMomentum, item.headingArrow),
                                color = accent,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (signal == TradeSignal.POSITIONAL_BUY || signal == TradeSignal.SWING_ENTRY || signal == TradeSignal.HOLD_TRAIL) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                item.sector.topStocks.forEach { ticker ->
                                    Text(
                                        text = ticker,
                                        color = palette.textPrimary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(palette.surface)
                                            .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Note: Signals are objective RRG rotation indicators for educational analysis only — not SEBI-registered investment advice. Always check price structure, volume & stop-loss before taking swing or positional trades.",
            color = palette.textMuted,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(8.dp))
    }
}
