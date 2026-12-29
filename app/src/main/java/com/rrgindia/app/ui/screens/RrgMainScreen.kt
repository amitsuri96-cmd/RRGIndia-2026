package com.rrgindia.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rrgindia.app.data.AutoRefreshInterval
import com.rrgindia.app.data.WidgetSectorItem
import com.rrgindia.app.data.WidgetSnapshot
import com.rrgindia.app.data.WidgetStateStore
import com.rrgindia.app.ui.AppTab
import com.rrgindia.app.ui.RrgUiState
import com.rrgindia.app.ui.RrgViewModel
import com.rrgindia.app.ui.components.QuadrantFilterRow
import com.rrgindia.app.ui.components.RrgChartCanvas
import com.rrgindia.app.ui.components.RrgControlStrip
import com.rrgindia.app.ui.components.SectorInspectorCard
import com.rrgindia.app.ui.theme.LocalRrgPalette
import com.rrgindia.app.widget.WidgetBitmapRenderer

/**
 * Adaptive layout built specifically for both:
 * - Samsung Galaxy S21 FE (< 840dp): crisp single-column tabbed mobile experience
 * - Samsung Galaxy Tab S9 (>= 840dp): TradingView-style dual split-pane workspace
 */
@Composable
fun RrgMainScreen(viewModel: RrgViewModel) {
    val state by viewModel.uiState.collectAsState()
    val palette = LocalRrgPalette.current

    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var showSettings by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val isTabletExpanded = maxWidth >= 840.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header with Live Market Status & Auto-Refresh Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "RRG India",
                            color = palette.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val sessionDotColor = if (state.marketSession.isOpen) palette.leading else palette.weakening
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(sessionDotColor.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(sessionDotColor))
                            Text(
                                text = state.marketSession.label,
                                color = sessionDotColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (state.autoRefreshInterval != AutoRefreshInterval.OFF) {
                            Text(
                                text = "Auto ${state.autoRefreshInterval.label}",
                                color = palette.improving,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.improving.copy(alpha = 0.12f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${state.sourceLabel} • ${state.asOfDate} • ${state.lastSyncedIst}",
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.syncLive() }) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.improving)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Live Refresh", tint = palette.textPrimary)
                        }
                    }
                    IconButton(onClick = { viewModel.toggleDarkMode() }) {
                        Icon(
                            if (state.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.textPrimary)
                    }
                }
            }

            // Control strip: Benchmark (7), Timeframe (1W/1D), Tail (5-8)
            RrgControlStrip(
                selectedBenchmark = state.benchmark,
                selectedTimeframe = state.timeframe,
                tailLength = state.tailLength,
                onBenchmarkSelected = viewModel::setBenchmark,
                onTimeframeSelected = viewModel::setTimeframe,
                onTailSelected = viewModel::setTailLength
            )

            // Sync Status Banner
            state.statusMessage?.let { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceVariant)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .clickable { viewModel.dismissStatusMessage() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = palette.textPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    Text("Dismiss", color = palette.improving, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (isTabletExpanded) {
                // --- GALAXY TAB S9 SPLIT-PANE LAYOUT ---
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left 62%: Full RRG Chart + Playback Bar
                    Column(
                        modifier = Modifier.weight(0.62f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuadrantFilterRow(
                            results = state.results,
                            selectedQuadrant = state.quadrantFilter,
                            onSelect = viewModel::setQuadrantFilter
                        )

                        ChartBoxWithOverlay(
                            state = state,
                            zoom = zoom,
                            panX = panX,
                            panY = panY,
                            onTransform = { z, px, py -> zoom = z; panX = px; panY = py },
                            onResetZoom = { zoom = 1f; panX = 0f; panY = 0f },
                            onToggleLabels = viewModel::toggleLabels,
                            onSelectSector = { viewModel.selectSector(it) },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )

                        PlaybackBar(state = state, viewModel = viewModel)
                    }

                    // Right 38%: Persistent Live Side Panel (Inspector + Signals / Table / Widgets)
                    Column(
                        modifier = Modifier.weight(0.38f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sideTabs = listOf(AppTab.SIGNALS, AppTab.TABLE, AppTab.WIDGETS)
                        val activeSideTab = if (state.selectedTab == AppTab.CHART) AppTab.SIGNALS else state.selectedTab
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sideTabs.forEach { tab ->
                                val active = activeSideTab == tab
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) palette.improving else palette.surface)
                                        .border(1.dp, if (active) palette.improving else palette.border, RoundedCornerShape(10.dp))
                                        .clickable { viewModel.setTab(tab) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.label,
                                        color = if (active) Color.White else palette.textMuted,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Compact Selected Sector Inspector always visible on Tab S9
                        val selected = state.results.firstOrNull { it.sector.id == state.selectedSectorId }
                            ?: state.results.firstOrNull()
                        if (selected != null && activeSideTab == AppTab.SIGNALS) {
                            SectorInspectorCard(
                                item = selected,
                                benchmarkName = state.benchmark.displayName,
                                timeframeCode = state.timeframe.code
                            )
                        }

                        when (activeSideTab) {
                            AppTab.SIGNALS, AppTab.CHART -> SignalsScreen(
                                results = state.results,
                                benchmarkName = state.benchmark.displayName,
                                timeframeCode = state.timeframe.code,
                                onSelectSector = { viewModel.selectSector(it) },
                                modifier = Modifier.weight(1f)
                            )
                            AppTab.TABLE -> SectorTableScreen(
                                results = state.results,
                                quadrantFilter = state.quadrantFilter,
                                onSelectSector = { viewModel.selectSector(it) },
                                modifier = Modifier.weight(1f)
                            )
                            AppTab.WIDGETS -> WidgetPreviewTab(
                                snapshot = WidgetStateStore.buildSnapshot(
                                    state.benchmark.displayName, state.timeframe.code,
                                    state.asOfDate, state.isLiveData, state.results
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                // --- GALAXY S21 FE PHONE COMPACT LAYOUT ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AppTab.entries.forEach { tab ->
                        val active = state.selectedTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.improving else palette.surface)
                                .border(1.dp, if (active) palette.improving else palette.border, RoundedCornerShape(10.dp))
                                .clickable { viewModel.setTab(tab) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                color = if (active) Color.White else palette.textMuted,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                when (state.selectedTab) {
                    AppTab.CHART -> {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuadrantFilterRow(
                                results = state.results,
                                selectedQuadrant = state.quadrantFilter,
                                onSelect = viewModel::setQuadrantFilter
                            )
                            ChartBoxWithOverlay(
                                state = state,
                                zoom = zoom,
                                panX = panX,
                                panY = panY,
                                onTransform = { z, px, py -> zoom = z; panX = px; panY = py },
                                onResetZoom = { zoom = 1f; panX = 0f; panY = 0f },
                                onToggleLabels = viewModel::toggleLabels,
                                onSelectSector = { viewModel.selectSector(it) },
                                modifier = Modifier.fillMaxWidth().aspectRatio(1.04f)
                            )
                            PlaybackBar(state = state, viewModel = viewModel)
                            val selected = state.results.firstOrNull { it.sector.id == state.selectedSectorId }
                                ?: state.results.firstOrNull()
                            if (selected != null) {
                                SectorInspectorCard(
                                    item = selected,
                                    benchmarkName = state.benchmark.displayName,
                                    timeframeCode = state.timeframe.code
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    AppTab.SIGNALS -> SignalsScreen(
                        results = state.results,
                        benchmarkName = state.benchmark.displayName,
                        timeframeCode = state.timeframe.code,
                        onSelectSector = { viewModel.selectSector(it, jumpToChart = true) },
                        modifier = Modifier.weight(1f)
                    )
                    AppTab.TABLE -> {
                        QuadrantFilterRow(
                            results = state.results,
                            selectedQuadrant = state.quadrantFilter,
                            onSelect = viewModel::setQuadrantFilter
                        )
                        SectorTableScreen(
                            results = state.results,
                            quadrantFilter = state.quadrantFilter,
                            onSelectSector = { viewModel.selectSector(it, jumpToChart = true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    AppTab.WIDGETS -> WidgetPreviewTab(
                        snapshot = remember(state.results, state.benchmark, state.timeframe, state.asOfDate) {
                            WidgetStateStore.buildSnapshot(
                                state.benchmark.displayName, state.timeframe.code,
                                state.asOfDate, state.isLiveData, state.results
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            darkMode = state.darkMode,
            autoRefreshInterval = state.autoRefreshInterval,
            marketHoursOnly = state.marketHoursOnly,
            customFeedUrl = state.customFeedUrl,
            sourceLabel = state.sourceLabel,
            onToggleDarkMode = viewModel::toggleDarkMode,
            onSelectAutoRefresh = viewModel::setAutoRefreshInterval,
            onToggleMarketHoursOnly = viewModel::setMarketHoursOnly,
            onSaveFeedUrl = viewModel::updateCustomFeedUrl,
            onSyncNow = { viewModel.syncLive(silent = false) },
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun ChartBoxWithOverlay(
    state: RrgUiState,
    zoom: Float,
    panX: Float,
    panY: Float,
    onTransform: (Float, Float, Float) -> Unit,
    onResetZoom: () -> Unit,
    onToggleLabels: () -> Unit,
    onSelectSector: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRrgPalette.current
    Box(modifier = modifier) {
        RrgChartCanvas(
            results = state.results,
            quadrantFilter = state.quadrantFilter,
            selectedSectorId = state.selectedSectorId,
            showLabels = state.showLabels,
            zoom = zoom,
            panX = panX,
            panY = panY,
            onTransform = onTransform,
            onSelectSector = onSelectSector
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.surface.copy(alpha = 0.85f))
                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onToggleLabels, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Rounded.Label,
                    contentDescription = "Toggle labels",
                    tint = if (state.showLabels) palette.improving else palette.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = onResetZoom, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Reset zoom",
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun PlaybackBar(state: RrgUiState, viewModel: RrgViewModel) {
    val palette = LocalRrgPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.improving)
                .clickable { viewModel.togglePlayback() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Play rotation",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Slider(
            value = (15 - state.offsetBack).toFloat(),
            onValueChange = { viewModel.setOffsetBack(15 - it.toInt()) },
            valueRange = 0f..15f,
            steps = 14,
            colors = SliderDefaults.colors(
                thumbColor = palette.improving,
                activeTrackColor = palette.improving
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (state.offsetBack == 0) "Now" else "-${state.offsetBack}${state.timeframe.code.last()}",
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun WidgetPreviewTab(snapshot: WidgetSnapshot, modifier: Modifier = Modifier) {
    val palette = LocalRrgPalette.current
    val miniBitmap = remember(snapshot) {
        WidgetBitmapRenderer.renderMiniRrg(snapshot, widthPx = 640, heightPx = 640)
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Long-press home screen on S21 FE or Tab S9 → Widgets → RRG India:",
            color = palette.textMuted,
            fontSize = 12.sp
        )
        WidgetPreviewListCard("LEADING SECTORS", palette.leading, "vs ${snapshot.benchmarkName} • ${snapshot.timeframeCode}", snapshot.leading)
        WidgetPreviewListCard("IMPROVING SECTORS", palette.improving, "vs ${snapshot.benchmarkName} • ${snapshot.timeframeCode}", snapshot.improving)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MINI RRG VIEW", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("vs ${snapshot.benchmarkName} • ${snapshot.timeframeCode}", color = palette.textMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Image(
                bitmap = miniBitmap.asImageBitmap(),
                contentDescription = "Mini RRG widget preview",
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp))
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun WidgetPreviewListCard(
    title: String,
    dotColor: Color,
    meta: String,
    items: List<WidgetSectorItem>
) {
    val palette = LocalRrgPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(dotColor))
                Text(title, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Text(meta, color = palette.textMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceVariant)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.displayName, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "%.1f / %.1f %s".format(item.rsRatio, item.rsMomentum, item.headingArrow),
                    color = dotColor,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
