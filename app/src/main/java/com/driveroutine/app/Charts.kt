package com.driveroutine.app

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.ceil
import kotlin.math.max

/** Status colors (fixed, never reused for anything else) and chart chrome. */
object Charts {
    val GOOD = Color.parseColor("#0AAC23")
    val WARNING = Color.parseColor("#FBB315")
    val CRITICAL = Color.parseColor("#DC3C3D")
    val NEUTRAL = Color.parseColor("#8E8E93")

    fun color(s: RunStatus) = when (s) {
        RunStatus.RUN -> GOOD
        RunStatus.SKIP -> WARNING
        RunStatus.FAIL -> CRITICAL
        RunStatus.RESTORE -> NEUTRAL
    }

    fun night(ctx: Context) =
        (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}

/**
 * Column chart on one baseline. Each column is a stack of segments (e.g. run,
 * skipped, failed) separated by a 2px gap in the surface color; the top end is
 * rounded 4px, the baseline end square. Light horizontal gridlines, one axis.
 */
class ColumnChart(ctx: Context) : View(ctx) {
    class Column(val label: String, val values: List<Int>)

    var columns: List<Column> = emptyList()
        set(v) { field = v; invalidate() }
    var colors: List<Int> = emptyList()
    var surface: Int = Color.WHITE
    /** Show the label under every n-th column so they never collide. */
    var labelEvery = 1

    private val d = resources.displayMetrics.density
    private val night = Charts.night(ctx)
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (night) Color.parseColor("#303030") else Color.parseColor("#E7E7E7"); strokeWidth = d
    }
    private val axis = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (night) Color.parseColor("#474747") else Color.parseColor("#C2C2C2"); strokeWidth = d
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (night) Color.parseColor("#9C9C9C") else Color.parseColor("#666666"); textSize = 11 * d
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(MeasureSpec.getSize(w), (170 * d).toInt())
    }

    override fun onDraw(c: Canvas) {
        val left = 26 * d
        val bottom = height - 20 * d
        val top = 8 * d
        val right = width.toFloat()
        val maxV = max(1, columns.maxOfOrNull { it.values.sum() } ?: 1)
        val step = niceStep(maxV)
        val maxTick = ceil(maxV / step.toFloat()).toInt() * step

        // gridlines + y ticks
        text.textAlign = Paint.Align.RIGHT
        var v = 0
        while (v <= maxTick) {
            val y = bottom - (bottom - top) * v / maxTick
            if (v > 0) c.drawLine(left, y, right, y, grid)
            c.drawText("$v", left - 6 * d, y + 4 * d, text)
            v += step
        }
        c.drawLine(left, bottom, right, bottom, axis)

        if (columns.isEmpty()) return
        val slot = (right - left) / columns.size
        val barW = minOf(24 * d, slot * 0.62f)
        val gap = 2 * d
        text.textAlign = Paint.Align.CENTER
        columns.forEachIndexed { i, col ->
            val cx = left + slot * i + slot / 2
            var y = bottom
            val nonZero = col.values.indices.filter { col.values[it] > 0 }
            nonZero.forEachIndexed { k, idx ->
                val h = (bottom - top) * col.values[idx] / maxTick
                val segTop = y - h
                val segBottom = if (k == 0) y else y - gap
                if (segBottom - segTop > 0.5f) {
                    fill.color = colors[idx]
                    val r = RectF(cx - barW / 2, segTop, cx + barW / 2, segBottom)
                    if (k == nonZero.lastIndex) c.drawPath(topRounded(r, 4 * d), fill) else c.drawRect(r, fill)
                }
                y = segTop
            }
            if (i % labelEvery == 0) c.drawText(col.label, cx, height - 4 * d, text)
        }
    }

    private fun topRounded(r: RectF, rad: Float): Path {
        val rr = minOf(rad, r.width() / 2, r.height())
        return Path().apply {
            addRoundRect(r, floatArrayOf(rr, rr, rr, rr, 0f, 0f, 0f, 0f), Path.Direction.CW)
        }
    }

    private fun niceStep(maxV: Int): Int {
        val raw = maxV / 4.0
        return listOf(1, 2, 5, 10, 20, 25, 50, 100, 200, 500).firstOrNull { it >= raw } ?: 1000
    }
}

/** Thin rounded meter (8px) for a share, e.g. a routine's success rate. */
class Meter(ctx: Context) : View(ctx) {
    var share = 0f
        set(v) { field = v.coerceIn(0f, 1f); invalidate() }
    var color = Charts.GOOD
    private val d = resources.displayMetrics.density
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (Charts.night(ctx)) Color.parseColor("#303030") else Color.parseColor("#E7E7E7")
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(MeasureSpec.getSize(w), (8 * d).toInt())

    override fun onDraw(c: Canvas) {
        val r = height / 2f
        c.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, track)
        if (share > 0) {
            fill.color = color
            c.drawRoundRect(0f, 0f, max(height.toFloat(), width * share), height.toFloat(), r, r, fill)
        }
    }
}
