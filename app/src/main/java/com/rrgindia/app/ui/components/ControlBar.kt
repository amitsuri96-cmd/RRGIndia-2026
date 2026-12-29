package com.rrgindia.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rrgindia.app.data.BenchmarkInfo
import com.rrgindia.app.data.IndexCatalog
import com.rrgindia.app.data.Quadrant
import com.rrgindia.app.data.RrgSectorResult
import com.rrgindia.app.data.Timeframe
import com.rrgindia.app.ui.theme.LocalRrgPalette

@Composable
fun RrgControlStrip(
    selectedBenchmark: BenchmarkInfo,
    selectedTimeframe: Timeframe,
    tailLength: Int,
    onBenchmarkSelected: (BenchmarkInfo) -> Unit,
    onTimeframeSelected: (Timeframe) -> Unit,
    onTailSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRrgPalette.current
    var showBmMenu by remember { mutableStateOf(false) }
    var showTailMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Benchmark picker (7 official benchmarks, Nifty 50 default)
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceVariant)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .clickable { showBmMenu = true }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("vs ", color = palette.textMuted, fontSize = 12.sp)
                Text(
                    selectedBenchmark.displayName,
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    Icons.Rounded.ArrowDropDown,
                    contentDescription = "Choose benchmark",
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(expanded = showBmMenu, onDismissRequest = { showBmMenu = false }) {
                IndexCatalog.benchmarks.forEach { bm ->
                    DropdownMenuItem(
                        text = { Text(bm.displayName) },
                        onClick = {
                            showBmMenu = false
                            onBenchmarkSelected(bm)
                        }
                    )
                }
            }
        }

        // Timeframe toggle: Weekly (default) / Daily
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceVariant)
                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                .padding(2.dp)
        ) {
            Timeframe.entries.forEach { tf ->
                val active = tf == selectedTimeframe
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) palette.improving else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { onTimeframeSelected(tf) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = tf.label,
                        color = if (active) androidx.compose.ui.graphics.Color.White else palette.textMuted,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        // Tail length picker (5 - 8 periods)
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceVariant)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .clickable { showTailMenu = true }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tail $tailLength", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Tail length", tint = palette.textMuted, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = showTailMenu, onDismissRequest = { showTailMenu = false }) {
                (5..8).forEach { len ->
                    DropdownMenuItem(
                        text = { Text("$len periods") },
                        onClick = {
                            showTailMenu = false
                            onTailSelected(len)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun QuadrantFilterRow(
    results: List<RrgSectorResult>,
    selectedQuadrant: Quadrant?,
    onSelect: (Quadrant?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRrgPalette.current
    val counts = remember(results) {
        Quadrant.entries.associateWith { q -> results.count { it.quadrant == q } }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterPill(
            label = "All ${results.size}",
            dotColor = null,
            active = selectedQuadrant == null,
            onClick = { onSelect(null) }
        )
        listOf(Quadrant.LEADING, Quadrant.IMPROVING, Quadrant.WEAKENING, Quadrant.LAGGING).forEach { q ->
            FilterPill(
                label = "${q.label} ${counts[q] ?: 0}",
                dotColor = palette.colorFor(q),
                active = selectedQuadrant == q,
                onClick = { onSelect(q) }
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    dotColor: androidx.compose.ui.graphics.Color?,
    active: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalRrgPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) palette.textPrimary else palette.surface)
            .border(1.dp, if (active) palette.textPrimary else palette.border, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dotColor != null) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        }
        Text(
            text = label,
            color = if (active) palette.background else palette.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
