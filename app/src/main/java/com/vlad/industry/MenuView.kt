package com.vlad.industry

import android.annotation.SuppressLint
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import kotlin.math.sin

/** Main menu: animated industrial skyline + big buttons. */
@SuppressLint("ViewConstructor")
class MenuView(private val act: MainActivity, private val canContinue: Boolean) : View(act) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER }
    private val start = System.nanoTime()
    private class Btn(val label: String, val sub: String, val enabled: Boolean, val action: () -> Unit) { val r = RectF() }
    private val buttons = listOf(
        Btn("▶  Продолжить", "вернуться к сохранённой игре", canContinue) { act.continueGame() },
        Btn("🆕  Новая игра", "сценарии и своя карта", true) { act.newGameDialog() },
        Btn("🎓  Обучение", "пошагово: первая цепочка и первые продажи", true) { act.startTutorial() },
        Btn("❓  Как играть", "краткая справка", true) { act.helpDialog() },
    )
    private var pressed: Btn? = null

    override fun onDraw(c: Canvas) {
        val time = (System.nanoTime() - start) / 1e9f
        val w = width.toFloat(); val h = height.toFloat()
        p.shader = LinearGradient(0f, 0f, 0f, h, Color.rgb(255, 170, 90), Color.rgb(60, 40, 90), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p); p.shader = null
        // sun
        p.color = Color.argb(200, 255, 230, 150); c.drawCircle(w * 0.78f, h * 0.38f, 60 * d, p)
        // skyline: factories with chimneys and smoke
        val base = h * 0.82f
        var x = -20 * d
        var k = 0
        while (x < w + 40 * d) {
            val bw = (50 + (k * 37) % 60) * d
            val bh = (40 + (k * 53) % 90) * d
            p.color = Color.rgb(45 + k % 3 * 8, 35, 60)
            c.drawRect(x, base - bh, x + bw, base, p)
            if (k % 2 == 0) { // saw-tooth factory roof
                var rx = x
                while (rx < x + bw - 1) {
                    val path = android.graphics.Path(); path.moveTo(rx, base - bh); path.lineTo(rx + 12 * d, base - bh - 12 * d); path.lineTo(rx + 12 * d, base - bh); path.close()
                    c.drawPath(path, p); rx += 12 * d
                }
            }
            if (k % 3 != 1) {
                val cx = x + bw * 0.7f
                c.drawRect(cx, base - bh - 45 * d, cx + 9 * d, base - bh, p)
                for (s in 0 until 5) {
                    val ph = (time * 0.35f + s * 0.2f + k * 0.13f) % 1f
                    p.color = Color.argb((140 * (1 - ph)).toInt(), 230, 230, 235)
                    c.drawCircle(cx + 4 * d + ph * 30 * d + sin(ph * 6 + k) * 4 * d, base - bh - 50 * d - ph * 80 * d, (6 + ph * 14) * d, p)
                }
            }
            // windows
            p.color = Color.argb(200, 255, 210, 90)
            var wy = base - bh + 10 * d
            while (wy < base - 10 * d) { var wx = x + 6 * d; while (wx < x + bw - 10 * d) { if (((wx + wy).toInt() / 7 + k) % 3 != 0) c.drawRect(wx, wy, wx + 5 * d, wy + 7 * d, p); wx += 12 * d }; wy += 16 * d }
            x += bw + 6 * d; k++
        }
        p.color = Color.rgb(30, 25, 40); c.drawRect(0f, base, w, h, p)
        // train
        val tx = ((time * 60 * d) % (w + 300 * d)) - 150 * d
        p.color = Color.rgb(20, 20, 25)
        c.drawRect(0f, base + 18 * d, w, base + 21 * d, p)
        for (wg in 0 until 5) c.drawRoundRect(RectF(tx - wg * 34 * d, base + 2 * d, tx - wg * 34 * d + 30 * d, base + 17 * d), 3 * d, 3 * d, p)

        // title
        t.textSize = 46 * d; t.isFakeBoldText = true
        t.setShadowLayer(8 * d, 0f, 3 * d, Color.argb(160, 0, 0, 0))
        val ty = h * 0.08f + 40 * d
        c.drawText("ИНДУСТРИЯ", w / 2, ty, t)
        t.isFakeBoldText = false; t.textSize = 15 * d
        c.drawText("экономическая стратегия · 1900–2000", w / 2, ty + 24 * d, t)
        t.clearShadowLayer()

        // buttons
        var by = ty + 40 * d
        val gap = 8 * d
        val bw = minOf(360 * d, w * 0.8f); val bh = minOf(52 * d, (h - 12 * d - by - gap * 3) / 4)
        for (b in buttons) {
            b.r.set(w / 2 - bw / 2, by, w / 2 + bw / 2, by + bh)
            p.color = when { !b.enabled -> Color.argb(110, 40, 40, 50); b === pressed -> Color.argb(240, 70, 130, 200); else -> Color.argb(215, 30, 30, 45) }
            c.drawRoundRect(b.r, 14 * d, 14 * d, p)
            t.color = if (b.enabled) Color.WHITE else Color.GRAY
            t.textSize = minOf(18 * d, bh * 0.36f); c.drawText(b.label, w / 2, by + bh * 0.47f, t)
            t.textSize = minOf(11 * d, bh * 0.22f); t.color = if (b.enabled) Color.rgb(200, 200, 210) else Color.GRAY
            c.drawText(b.sub, w / 2, by + bh * 0.8f, t)
            by += bh + gap
        }
        t.color = Color.WHITE
        postInvalidateOnAnimation()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val hit = buttons.firstOrNull { it.enabled && it.r.contains(e.x, e.y) }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> pressed = hit
            MotionEvent.ACTION_UP -> { pressed = null; hit?.action?.invoke() }
            MotionEvent.ACTION_CANCEL -> pressed = null
        }
        return true
    }
}
