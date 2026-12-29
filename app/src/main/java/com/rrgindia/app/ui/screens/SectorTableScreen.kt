package com.rrgindia.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rrgindia.app.data.Quadrant
import com.rrgindia.app.data.RrgSectorResult
import com.rrgindia.app.ui.theme.LocalRrgPalette

private enum class SortColumn { NAME, RATIO, MOM, CHG }

@Composable
fun SectorTableScreen(
    results: List<RrgSectorResult>,
    quadrantFilter: Quadrant?,
    onSelectSector: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRrgPalette.current
    var sortCol by remember { mutableStateOf(SortColumn.RATIO) }
    var ascending by remember { mutableStateOf(false) }

    val rows = remember(results, quadrantFilter, sortCol, ascending) {
        val filtered = results.filter { quadrantFilter == null || it.quadrant == quadrantFilter }
        val sorted = when (sortCol) {
            SortColumn.NAME -> filtered.sortedBy { it.sector.displayName }
            SortColumn.RATIO -> filtered.sortedBy { it.currentRatio }
            SortColumn.MOM -> filtered.sortedBy { it.currentMomentum }
            SortColumn.CHG -> filtered.sortedBy { it.periodChangePct }
        }
        if (ascending) sorted else sorted.reversed()
    }

    fun toggleSort(col: SortColumn) {
        if (sortCol == col) ascending = !ascending
        else {
            sortCol = col
            ascending = col == SortColumn.NAME
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Sector",
                color = palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1.7f).clickable { toggleSort(SortColumn.NAME) }
            )
            Text(
                "Quad",
                color = palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(0.9f)
            )
            Text(
                "RS-R",
                color = palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.85f).clickable { toggleSort(SortColumn.RATIO) }
            )
            Text(
                "RS-M",
                color = palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.85f).clickable { toggleSort(SortColumn.MOM) }
            )
            Text(
                "Chg %",
                color = palette.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.9f).clickable { toggleSort(SortColumn.CHG) }
            )
        }
        HorizontalDivider(color = palette.border)

        LazyColumn {
            items(rows, key = { it.sector.id }) { item ->
                val qColor = palette.colorFor(item.quadrant)
                val chgColor = if (item.periodChangePct >= 0) palette.leading else palette.lagging
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSector(item.sector.id) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.sector.displayName,
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.7f)
                    )
                    Box(modifier = Modifier.weight(0.9f)) {
                        Text(
                            text = item.quadrant.shortLabel,
                            color = qColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(qColor.copy(alpha = 0.16f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "%.1f".format(item.currentRatio),
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.85f)
                    )
                    Text(
                        text = "%.1f".format(item.currentMomentum),
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.85f)
                    )
                    Text(
                        text = "%+.1f%%".format(item.periodChangePct),
                        color = chgColor,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
            }
        }
    }
}
