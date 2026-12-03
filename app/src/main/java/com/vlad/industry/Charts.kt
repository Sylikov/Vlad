package com.vlad.industry

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.max
import kotlin.math.min

class Series(val name: String, val color: Int, val values: List<Long>)

/** Line chart (lines=true) or horizontal bar chart of labelled values. */
@SuppressLint("ViewConstructor")
class ChartView(ctx: Context, private val series: List<Series>, private val labels: List<String> = emptyList(), private val bars: Boolean = false) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 220, 220); textSize = 11 * d }

    override fun onMeasure(w: Int, h: Int) {
        val rows = if (bars) max(1, series.first().values.size) else 0
        val hh = if (bars) (rows * 24 * d + 20 * d).toInt() else (240 * d).toInt()
        setMeasuredDimension(MeasureSpec.getSize(w), hh)
    }

    override fun onDraw(c: Canvas) {
        if (bars) drawBars(c) else drawLines(c)
    }

    private fun drawLines(c: Canvas) {
        val all = series.flatMap { it.values }
        if (all.size < 2) { c.drawText("Данные появятся через пару месяцев игры", 16 * d, 40 * d, t); return }
        val lo = min(0L, all.min()); val hi = max(1L, all.max())
        val l = 64 * d; val r = width - 12 * d; val top = 26 * d + (series.size / 4) * 14 * d; val bot = height - 22 * d
        fun y(v: Long) = bot - (v - lo).toFloat() / (hi - lo) * (bot - top)
        p.strokeWidth = 1f; p.color = Color.rgb(80, 80, 90)
        for (k in 0..4) {
            val v = lo + (hi - lo) * k / 4
            c.drawLine(l, y(v), r, y(v), p)
            c.drawText(short(v), 4 * d, y(v) + 4 * d, t)
        }
        if (lo < 0) { p.color = Color.rgb(160, 160, 160); c.drawLine(l, y(0), r, y(0), p) }
        val n = series.maxOf { it.values.size }
        var lx = l
        var ly = 17 * d
        for (s in series) {
            p.color = s.color; p.strokeWidth = 2.5f * d
            for (i in 1 until s.values.size) {
                val x0 = l + (i - 1) * (r - l) / (n - 1); val x1 = l + i * (r - l) / (n - 1)
                c.drawLine(x0, y(s.values[i - 1]), x1, y(s.values[i]), p)
            }
            p.strokeWidth = 1f
            val lw = t.measureText(s.name) + 34 * d
            if (lx + lw > r) { lx = l; ly += 14 * d }
            c.drawRect(lx, ly - 9 * d, lx + 12 * d, ly + 1 * d, p)
            c.drawText(s.name, lx + 16 * d, ly, t)
            lx += lw
        }
        c.drawText("${n} мес.", r - 50 * d, height - 6 * d, t)
    }

    private fun drawBars(c: Canvas) {
        val vals = series.first().values
        val hi = max(1L, vals.maxOrNull() ?: 1L)
        val l = 130 * d; val r = width - 70 * d
        for ((i, v) in vals.withIndex()) {
            val y = 10 * d + i * 24 * d
            c.drawText(labels.getOrElse(i) { "" }, 6 * d, y + 14 * d, t)
            p.color = series.first().color
            c.drawRect(l, y + 2 * d, l + (r - l) * v / hi, y + 18 * d, p)
            c.drawText(fmt(v), l + (r - l) * v / hi + 6 * d, y + 14 * d, t)
        }
    }

    private fun short(v: Long): String = when {
        kotlin.math.abs(v) >= 1_000_000 -> "%.1fM".format(v / 1e6)
        kotlin.math.abs(v) >= 1_000 -> "${v / 1000}k"
        else -> v.toString()
    }
}
