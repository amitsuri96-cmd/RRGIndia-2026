package com.rrgindia.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rrgindia.app.data.RrgSectorResult
import com.rrgindia.app.data.TradeSignal
import com.rrgindia.app.ui.theme.LocalRrgPalette

/**
 * Displays clean sector details ONLY (no "Nifty" anywhere in sector title or card).
 * Includes objective swing/positional rotation signal, crossover badge, RS sparkline,
 * and top liquid NSE constituent stocks for research.
 */
@Composable
fun SectorInspectorCard(
    item: RrgSectorResult,
    benchmarkName: String,
    timeframeCode: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalRrgPalette.current
    val qColor = palette.colorFor(item.quadrant)
    val sigColor = when (item.signal) {
        TradeSignal.POSITIONAL_BUY -> palette.leading
        TradeSignal.SWING_ENTRY -> palette.improving
        TradeSignal.HOLD_TRAIL -> palette.weakening
        TradeSignal.TRIM_BOOK -> palette.lagging
        TradeSignal.AVOID -> palette.textMuted
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.sector.displayName,
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(qColor.copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(item.quadrant.label, color = qColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(sigColor.copy(alpha = 0.16f))
                            .border(1.dp, sigColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(item.signal.shortBadge, color = sigColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    item.crossoverBadge?.let { badge ->
                        Text(
                            text = badge,
                            color = qColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("$timeframeCode Chg", color = palette.textMuted, fontSize = 11.sp)
                val chgColor = if (item.periodChangePct >= 0) palette.leading else palette.lagging
                Text(
                    text = "%+.2f%%".format(item.periodChangePct),
                    color = chgColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Trade posture hint
        Text(
            text = "${item.signal.title} (${item.signal.horizon}) • ${item.signal.actionHint}",
            color = palette.textMuted,
            fontSize = 11.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricTile(
                label = "RS-Ratio",
                value = "%.2f".format(item.currentRatio),
                delta = item.deltaRatio,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "RS-Momentum",
                value = "%.2f".format(item.currentMomentum),
                delta = item.deltaMomentum,
                modifier = Modifier.weight(1f)
            )
        }

        if (item.rsLineRecent.size >= 2) {
            Text(
                text = "Relative Strength vs $benchmarkName (24 $timeframeCode)",
                color = palette.textMuted,
                fontSize = 11.sp
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceVariant)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                    .padding(6.dp)
            ) {
                val minV = item.rsLineRecent.minOrNull() ?: 0.0
                val maxV = item.rsLineRecent.maxOrNull() ?: 1.0
                val range = (maxV - minV).takeIf { it > 1e-6 } ?: 1.0
                val path = Path()
                item.rsLineRecent.forEachIndexed { idx, v ->
                    val x = (idx.toFloat() / (item.rsLineRecent.size - 1)) * size.width
                    val y = size.height - (((v - minV) / range).toFloat() * size.height)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = qColor,
                    style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        // Top constituent stocks watchlist chips
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Top Liquid Stocks to Research",
                color = palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item.sector.topStocks.forEach { sym ->
                    Text(
                        text = sym,
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.surfaceVariant)
                            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    delta: Double,
    modifier: Modifier = Modifier
) {
    val palette = LocalRrgPalette.current
    val deltaColor = if (delta >= 0) palette.leading else palette.lagging
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceVariant)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = palette.textMuted, fontSize = 11.sp)
        Spacer(Modifier.height(2.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                color = palette.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "(%+.2f)".format(delta),
                color = deltaColor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
