package com.rrgindia.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.rrgindia.app.data.Quadrant
import com.rrgindia.app.data.RrgSectorResult
import com.rrgindia.app.ui.theme.LocalRrgPalette
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * TradingView-inspired interactive 4-quadrant Relative Rotation Graph Canvas.
 * Supports pinch-to-zoom, pan, tapered historical tails (5-8 periods),
 * directional arrows, collision-free clean labels (never containing "Nifty"),
 * and tap-to-select hit testing.
 */
@Composable
fun RrgChartCanvas(
    results: List<RrgSectorResult>,
    quadrantFilter: Quadrant?,
    selectedSectorId: String,
    showLabels: Boolean,
    zoom: Float,
    panX: Float,
    panY: Float,
    onTransform: (newZoom: Float, newPanX: Float, newPanY: Float) -> Unit,
    onSelectSector: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRrgPalette.current
    var hitTargets by remember { mutableStateOf<List<Pair<String, Offset>>>(emptyList()) }
    var lastHalfSpan by remember { mutableFloatStateOf(3.6f) }

    val visible = remember(results, quadrantFilter) {
        results.filter { quadrantFilter == null || it.quadrant == quadrantFilter }
    }

    val labelPaint = remember(palette.textPrimary) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }
    val focusedLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val cornerPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val tickPaint = remember(palette.textMuted) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textMuted.toArgb()
            textSize = 23f
            typeface = Typeface.MONOSPACE
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .pointerInput(zoom, panX, panY, lastHalfSpan) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val nextZoom = (zoom * gestureZoom).coerceIn(0.6f, 4.0f)
                    val dxData = -(pan.x / size.width.coerceAtLeast(1)) * (lastHalfSpan * 2f)
                    val dyData = (pan.y / size.height.coerceAtLeast(1)) * (lastHalfSpan * 2f)
                    onTransform(nextZoom, panX + dxData, panY + dyData)
                }
            }
            .pointerInput(hitTargets) {
                detectTapGestures { offset ->
                    val nearest = hitTargets.minByOrNull { hypot(it.second.x - offset.x, it.second.y - offset.y) }
                    if (nearest != null && hypot(nearest.second.x - offset.x, nearest.second.y - offset.y) <= 52f) {
                        onSelectSector(nearest.first)
                    }
                }
            }
    ) {
        val padL = 74f
        val padR = 24f
        val padT = 26f
        val padB = 56f
        val pw = (size.width - padL - padR).coerceAtLeast(10f)
        val ph = (size.height - padT - padB).coerceAtLeast(10f)

        var maxAbs = 3.2
        results.forEach { s ->
            s.tail.forEach { pt ->
                maxAbs = max(maxAbs, max(abs(pt.rsRatio - 100.0), abs(pt.rsMomentum - 100.0)))
            }
        }
        val half = ((maxAbs * 1.18) / zoom).toFloat()
        lastHalfSpan = half
        val minX = 100f - half + panX
        val maxX = 100f + half + panX
        val minY = 100f - half + panY
        val maxY = 100f + half + panY

        fun toX(v: Double): Float = padL + (((v.toFloat() - minX) / (maxX - minX)) * pw)
        fun toY(v: Double): Float = padT + ph - (((v.toFloat() - minY) / (maxY - minY)) * ph)

        val cx = toX(100.0).coerceIn(padL, padL + pw)
        val cy = toY(100.0).coerceIn(padT, padT + ph)

        // Subtle quadrant tints
        drawRect(palette.tintFor(Quadrant.IMPROVING), Offset(padL, padT), Size(cx - padL, cy - padT))
        drawRect(palette.tintFor(Quadrant.LEADING), Offset(cx, padT), Size(padL + pw - cx, cy - padT))
        drawRect(palette.tintFor(Quadrant.LAGGING), Offset(padL, cy), Size(cx - padL, padT + ph - cy))
        drawRect(palette.tintFor(Quadrant.WEAKENING), Offset(cx, cy), Size(padL + pw - cx, padT + ph - cy))

        val span = maxX - minX
        val step = when {
            span > 12f -> 2f
            span > 5f -> 1f
            else -> 0.5f
        }

        clipRect(padL, padT, padL + pw, padT + ph) {
            var v = floor(minX / step) * step
            while (v <= maxX) {
                val px = toX(v.toDouble())
                drawLine(palette.gridLine, Offset(px, padT), Offset(px, padT + ph), strokeWidth = 1.5f)
                v += step
            }
            v = floor(minY / step) * step
            while (v <= maxY) {
                val py = toY(v.toDouble())
                drawLine(palette.gridLine, Offset(padL, py), Offset(padL + pw, py), strokeWidth = 1.5f)
                v += step
            }

            // Center axes at (100, 100)
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            drawLine(palette.axisLine, Offset(cx, padT), Offset(cx, padT + ph), strokeWidth = 2.5f, pathEffect = dash)
            drawLine(palette.axisLine, Offset(padL, cy), Offset(padL + pw, cy), strokeWidth = 2.5f, pathEffect = dash)

            // Quadrant labels
            val nc = drawContext.canvas.nativeCanvas
            cornerPaint.textAlign = Paint.Align.LEFT
            cornerPaint.color = palette.improving.toArgb()
            nc.drawText("IMPROVING", padL + 14f, padT + 30f, cornerPaint)
            cornerPaint.textAlign = Paint.Align.RIGHT
            cornerPaint.color = palette.leading.toArgb()
            nc.drawText("LEADING", padL + pw - 14f, padT + 30f, cornerPaint)
            cornerPaint.textAlign = Paint.Align.LEFT
            cornerPaint.color = palette.lagging.toArgb()
            nc.drawText("LAGGING", padL + 14f, padT + ph - 14f, cornerPaint)
            cornerPaint.textAlign = Paint.Align.RIGHT
            cornerPaint.color = palette.weakening.toArgb()
            nc.drawText("WEAKENING", padL + pw - 14f, padT + ph - 14f, cornerPaint)

            // Order so selected sector draws last on top
            val ordered = visible.sortedBy { if (it.sector.id == selectedSectorId) 1 else 0 }
            val nextHits = mutableListOf<Pair<String, Offset>>()
            val placedBoxes = mutableListOf<FloatArray>()
            val hasSelectedVisible = visible.any { it.sector.id == selectedSectorId }

            ordered.forEach { item ->
                val isSelected = item.sector.id == selectedSectorId
                val dimmed = hasSelectedVisible && !isSelected
                val baseColor = palette.colorFor(item.quadrant)
                val alphaMul = if (dimmed) 0.28f else 0.95f

                val pts = item.tail.map { Offset(toX(it.rsRatio), toY(it.rsMomentum)) }
                for (i in 0 until pts.size - 1) {
                    val frac = (i + 1f) / (pts.size - 1f)
                    drawLine(
                        color = baseColor.copy(alpha = alphaMul * (0.25f + 0.75f * frac)),
                        start = pts[i],
                        end = pts[i + 1],
                        strokeWidth = (if (isSelected) 7f else 4f) * (0.45f + 0.55f * frac),
                        cap = StrokeCap.Round
                    )
                    if (i > 0) {
                        drawCircle(
                            color = baseColor.copy(alpha = alphaMul * 0.85f),
                            radius = if (isSelected) 5.5f else 3.2f,
                            center = pts[i]
                        )
                    }
                }

                val head = pts.last()
                val headRadius = if (isSelected) 13f else 9f
                if (isSelected) {
                    drawCircle(baseColor.copy(alpha = 0.24f), radius = headRadius + 9f, center = head)
                }
                drawCircle(baseColor.copy(alpha = if (dimmed) 0.4f else 1f), radius = headRadius, center = head)
                drawCircle(palette.surface, radius = headRadius - 3.2f, center = head)
                drawCircle(baseColor.copy(alpha = if (dimmed) 0.4f else 1f), radius = headRadius - 5f, center = head)

                // Arrowhead showing rotation direction
                if (pts.size >= 2) {
                    val prev = pts[pts.size - 2]
                    val dx = head.x - prev.x
                    val dy = head.y - prev.y
                    if (hypot(dx, dy) > 8f) {
                        val ang = atan2(dy, dx)
                        val tipX = head.x - cos(ang) * (headRadius + 2f)
                        val tipY = head.y - sin(ang) * (headRadius + 2f)
                        val sz = if (isSelected) 12f else 8f
                        val arrow = Path().apply {
                            moveTo(tipX, tipY)
                            lineTo(tipX - cos(ang - 0.55f) * sz, tipY - sin(ang - 0.55f) * sz)
                            lineTo(tipX - cos(ang + 0.55f) * sz, tipY - sin(ang + 0.55f) * sz)
                            close()
                        }
                        drawPath(arrow, color = baseColor.copy(alpha = alphaMul))
                    }
                }

                nextHits.add(item.sector.id to head)

                if (showLabels || isSelected) {
                    val paint = if (isSelected) focusedLabelPaint else labelPaint
                    val name = item.sector.displayName
                    val tw = paint.measureText(name)
                    var lx = head.x + headRadius + 9f
                    var ly = head.y + 9f
                    if (lx + tw > padL + pw - 6f) lx = head.x - headRadius - 9f - tw
                    if (ly > padT + ph - 8f) ly = head.y - 12f
                    if (ly - 26f < padT + 4f) ly = head.y + 28f

                    val box = floatArrayOf(lx - 4f, ly - 24f, lx + tw + 4f, ly + 4f)
                    val overlaps = !isSelected && placedBoxes.any { p ->
                        !(box[2] < p[0] || box[0] > p[2] || box[3] < p[1] || box[1] > p[3])
                    }
                    if (!overlaps) {
                        placedBoxes.add(box)
                        paint.color = (if (isSelected) baseColor else palette.textPrimary)
                            .copy(alpha = if (dimmed) 0.38f else 1f)
                            .toArgb()
                        nc.drawText(name, lx, ly, paint)
                    }
                }
            }
            hitTargets = nextHits
        }

        // Frame border
        drawRect(palette.border, Offset(padL, padT), Size(pw, ph), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))

        // Axis ticks
        val nc = drawContext.canvas.nativeCanvas
        tickPaint.textAlign = Paint.Align.CENTER
        var tx = ceil(minX / step) * step
        while (tx <= maxX) {
            val px = toX(tx.toDouble())
            if (px in (padL + 22f)..(padL + pw - 22f)) {
                nc.drawText(if (span < 5f) "%.1f".format(tx) else "%.0f".format(tx), px, padT + ph + 28f, tickPaint)
            }
            tx += step
        }
        tickPaint.textAlign = Paint.Align.RIGHT
        var ty = ceil(minY / step) * step
        while (ty <= maxY) {
            val py = toY(ty.toDouble())
            if (py in (padT + 18f)..(padT + ph - 18f)) {
                nc.drawText(if (span < 5f) "%.1f".format(ty) else "%.0f".format(ty), padL - 10f, py + 8f, tickPaint)
            }
            ty += step
        }

        tickPaint.textAlign = Paint.Align.CENTER
        nc.drawText("RS-Ratio →", padL + pw / 2f, size.height - 6f, tickPaint)
    }
}
