package com.rrgindia.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import com.rrgindia.app.data.Quadrant
import com.rrgindia.app.data.WidgetSnapshot
import kotlin.math.abs
import kotlin.math.max

/**
 * Renders a crisp high-DPI TradingView-dark Mini RRG Bitmap for the Android Home Screen Widget
 * and the in-app Widgets preview tab.
 */
object WidgetBitmapRenderer {

    private const val BG = 0xFF1E222D.toInt()
    private const val AXIS = 0x66D1D4DC
    private const val BORDER = 0xFF2A2E39.toInt()
    private const val TEXT_LIGHT = 0xFFD1D4DC.toInt()

    private const val LEAD = 0xFF26A69A.toInt()
    private const val WEAK = 0xFFF59E0B.toInt()
    private const val LAG = 0xFFEF5350.toInt()
    private const val IMP = 0xFF2962FF.toInt()

    fun renderMiniRrg(snapshot: WidgetSnapshot, widthPx: Int = 520, heightPx: Int = 520): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(BG)

        val pad = widthPx * 0.05f
        val pw = widthPx - pad * 2f
        val ph = heightPx - pad * 2f

        var maxAbs = 3.0
        snapshot.miniPoints.forEach { s ->
            s.tail.forEach { p ->
                maxAbs = max(maxAbs, max(abs(p.rsRatio - 100.0), abs(p.rsMomentum - 100.0)))
            }
        }
        val half = maxAbs * 1.22
        val minX = 100.0 - half
        val maxX = 100.0 + half
        val minY = 100.0 - half
        val maxY = 100.0 + half

        fun toX(v: Double): Float = pad + (((v - minX) / (maxX - minX)) * pw).toFloat()
        fun toY(v: Double): Float = pad + ph - (((v - minY) / (maxY - minY)) * ph).toFloat()

        val cx = toX(100.0)
        val cy = toY(100.0)

        // Subtle quadrant tints
        val fill = Paint()
        fill.color = withAlpha(IMP, 28); canvas.drawRect(pad, pad, cx, cy, fill)
        fill.color = withAlpha(LEAD, 28); canvas.drawRect(cx, pad, pad + pw, cy, fill)
        fill.color = withAlpha(LAG, 28); canvas.drawRect(pad, cy, cx, pad + ph, fill)
        fill.color = withAlpha(WEAK, 28); canvas.drawRect(cx, cy, pad + pw, pad + ph, fill)

        // Dashed axes
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AXIS
            strokeWidth = 2f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
        }
        canvas.drawLine(cx, pad, cx, pad + ph, axisPaint)
        canvas.drawLine(pad, cy, pad + pw, cy, axisPaint)

        // Frame
        val borderPaint = Paint().apply {
            color = BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRect(pad, pad, pad + pw, pad + ph, borderPaint)

        // Corner labels
        val qLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = widthPx * 0.036f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        qLabel.color = IMP; qLabel.textAlign = Paint.Align.LEFT
        canvas.drawText("IMP", pad + 10f, pad + qLabel.textSize + 6f, qLabel)
        qLabel.color = LEAD; qLabel.textAlign = Paint.Align.RIGHT
        canvas.drawText("LEAD", pad + pw - 10f, pad + qLabel.textSize + 6f, qLabel)
        qLabel.color = LAG; qLabel.textAlign = Paint.Align.LEFT
        canvas.drawText("LAG", pad + 10f, pad + ph - 10f, qLabel)
        qLabel.color = WEAK; qLabel.textAlign = Paint.Align.RIGHT
        canvas.drawText("WEAK", pad + pw - 10f, pad + ph - 10f, qLabel)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_LIGHT
            textSize = widthPx * 0.034f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        snapshot.miniPoints.forEachIndexed { idx, sector ->
            val col = colorFor(sector.quadrant)
            val tail = sector.tail
            for (i in 0 until tail.size - 1) {
                val frac = (i + 1f) / (tail.size - 1f).coerceAtLeast(1f)
                linePaint.color = withAlpha(col, (75 + frac * 170).toInt())
                linePaint.strokeWidth = 1.6f + frac * 3.0f
                canvas.drawLine(
                    toX(tail[i].rsRatio), toY(tail[i].rsMomentum),
                    toX(tail[i + 1].rsRatio), toY(tail[i + 1].rsMomentum),
                    linePaint
                )
            }
            if (tail.isNotEmpty()) {
                val hx = toX(tail.last().rsRatio)
                val hy = toY(tail.last().rsMomentum)
                dotPaint.color = col
                canvas.drawCircle(hx, hy, widthPx * 0.015f, dotPaint)
                dotPaint.color = BG
                canvas.drawCircle(hx, hy, widthPx * 0.006f, dotPaint)

                if (idx < 6) {
                    val label = sector.displayName
                    val tw = textPaint.measureText(label)
                    val lx = if (hx + 10f + tw > pad + pw) hx - 10f - tw else hx + 10f
                    val ly = (hy + textPaint.textSize * 0.35f).coerceIn(pad + 24f, pad + ph - 20f)
                    canvas.drawText(label, lx, ly, textPaint)
                }
            }
        }
        return bmp
    }

    private fun colorFor(q: Quadrant): Int = when (q) {
        Quadrant.LEADING -> LEAD
        Quadrant.WEAKENING -> WEAK
        Quadrant.LAGGING -> LAG
        Quadrant.IMPROVING -> IMP
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}
