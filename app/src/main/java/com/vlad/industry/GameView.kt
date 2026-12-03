package com.vlad.industry

import android.annotation.SuppressLint
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class Tool(val icon: String, val label: String) {
    INFO("🔍", "Инфо"), ROAD("🛣", "Дорога"), RAIL("🛤", "Рельсы"), BUILD("🏗", "Строить"),
    ROUTE("🚚", "Маршрут"), BULLDOZE("💥", "Снос"), UNDO("↶", "Отмена"), MENU("📊", "Компания"), SPEED("⏯", "Скорость")
}

@SuppressLint("ViewConstructor")
class GameView(private val act: MainActivity) : View(act) {
    init { Sprites.init(act) }
    var world: World = act.world
    private val TW = 64f
    private val TH = 32f
    private var camX = 0f
    private var camY = 0f
    private var zoom = 1f
    var tool = Tool.INFO
    var placeType: BType? = null
    var routeFrom: Building? = null
    val routeStops = ArrayList<Building>()
    var speedIdx = 1
    private val speeds = intArrayOf(0, 1, 2, 4)
    private val dens = resources.displayMetrics.density
    private val topH = 34 * dens
    private val barH = 58 * dens
    private var lastFrame = 0L
    private var cursor = -1

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val path = Path()

    init { centerOn(N / 2f, N / 2f) }

    fun centerOn(x: Float, y: Float) {
        post {
            camX = width / 2f - (x - y) * TW / 2 * zoom
            camY = height / 2f - (x + y) * TH / 2 * zoom
        }
    }

    private fun isoX(x: Float, y: Float) = (x - y) * TW / 2
    private fun isoY(x: Float, y: Float) = (x + y) * TH / 2

    private fun screenToTile(sx: Float, sy: Float): Int {
        val wx = (sx - camX) / zoom; val wy = (sy - camY) / zoom
        val a = wx / (TW / 2); val b = wy / (TH / 2)
        val x = floor((a + b) / 2).toInt(); val y = floor((b - a) / 2).toInt()
        return if (world.inMap(x, y)) world.idx(x, y) else -1
    }

    // ------------------------------------------------------------ drawing
    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        val dt = if (lastFrame == 0L) 0.0 else min(0.1, (now - lastFrame) / 1e9)
        lastFrame = now
        world.update(dt * speeds[speedIdx])
        canvas.drawColor(Color.rgb(38, 44, 52))
        canvas.save()
        canvas.translate(camX, camY)
        canvas.scale(zoom, zoom)
        drawTerrain(canvas)
        drawObjects(canvas)
        drawVehicles(canvas)
        drawGhost(canvas)
        drawFloaters(canvas)
        drawTutorialTarget(canvas)
        canvas.restore()
        drawTutorial(canvas)
        drawHud(canvas)
        drawMinimap(canvas)
        if (world.gameOver) act.onGameOver()
        postInvalidateOnAnimation()
    }

    private fun visible(x: Int, y: Int): Boolean {
        val sx = isoX(x + 0.5f, y + 0.5f) * zoom + camX
        val sy = isoY(x + 0.5f, y + 0.5f) * zoom + camY
        val m = 80 * zoom
        return sx > -m && sx < width + m && sy > -m && sy < height + m
    }

    private fun diamond(x: Float, y: Float, w: Float = 1f, h: Float = 1f) {
        path.reset()
        path.moveTo(isoX(x, y), isoY(x, y))
        path.lineTo(isoX(x + w, y), isoY(x + w, y))
        path.lineTo(isoX(x + w, y + h), isoY(x + w, y + h))
        path.lineTo(isoX(x, y + h), isoY(x, y + h))
        path.close()
    }

    private fun drawTerrain(c: Canvas) {
        val w = world
        for (y in 0 until N) for (x in 0 until N) {
            if (!visible(x, y)) continue
            val i = w.idx(x, y)
            val hsh = ((x * 73856093) xor (y * 19349663)).let { (it ushr 3) % 9 } - 4
            fill.color = when (w.terrain[i]) {
                T_WATER -> { val shore = (x > 0 && w.terrain[i - 1] != T_WATER) || (y > 0 && w.terrain[i - N] != T_WATER)
                    if (shore) Color.rgb(96, 168, 168) else if ((x * 3 + y + w.day / 3) % 11 == 0) Color.rgb(70, 140, 150) else Color.rgb(52, 118, 136) }
                T_FOREST -> Color.rgb(74 + hsh, 104 + hsh, 52)
                else -> if (w.house[i] != -1) Color.rgb(176 + hsh, 168 + hsh, 150 + hsh) else { // painted look: fertile land is lush, poor land is dry and ochre
                    val f = ((w.rich[i] - 50) / 110f).coerceIn(0f, 1f)
                    Color.rgb((196 - 70 * f).toInt() + hsh * 2, (178 - 12 * f).toInt() + hsh * 2, (104 - 40 * f).toInt() + hsh)
                }
            }
            diamond(x.toFloat(), y.toFloat()); c.drawPath(path, fill)
            if (w.deposit[i] != D_NONE && w.bld[i] == -1) {
                fill.color = when (w.deposit[i]) {
                    D_ORE -> Color.rgb(170, 90, 60); D_COAL -> Color.rgb(40, 40, 40)
                    D_SAND -> Color.rgb(240, 220, 130); else -> Color.rgb(110, 40, 130)
                }
                val cx = isoX(x + 0.5f, y + 0.5f); val cy = isoY(x + 0.5f, y + 0.5f)
                c.drawCircle(cx - 8, cy, 4f, fill); c.drawCircle(cx + 6, cy - 3, 3f, fill); c.drawCircle(cx + 2, cy + 5, 3.5f, fill)
            }
            if (w.field[i] != -1) drawField(c, x, y, w.field[i])
            if (w.net[i] != 0) drawNet(c, x, y, i)
            if (i == cursor) {
                stroke.color = Color.YELLOW; stroke.strokeWidth = 2f
                diamond(x.toFloat(), y.toFloat()); c.drawPath(path, stroke)
            }
        }
    }

    private fun drawField(c: Canvas, x: Int, y: Int, farmId: Int) {
        val farm = world.bById[farmId] ?: return
        val m = (world.day % 360) / 30
        val t = farm.type
        if (t == BType.ORCHARD) {
            for ((dx, dy) in arrayOf(0.3f to 0.3f, 0.7f to 0.35f, 0.35f to 0.72f, 0.72f to 0.7f)) {
                val tx = isoX(x + dx, y + dy); val ty = isoY(x + dx, y + dy)
                fill.color = Color.rgb(90, 60, 30); c.drawRect(tx - 1, ty - 6, tx + 1, ty, fill)
                fill.color = if (m in 11..12 || m <= 1) Color.rgb(120, 110, 80) else Color.rgb(46, 125, 50); c.drawCircle(tx, ty - 8, 5f, fill)
                if (m == 8 || m == 9) { fill.color = Color.rgb(229, 57, 53); c.drawCircle(tx + 2, ty - 8, 1.8f, fill); c.drawCircle(tx - 2, ty - 6, 1.8f, fill) }
            }
            return
        }
        if (!t.isCrop) { // pasture with animals
            fill.color = Color.argb(70, 220, 255, 200); diamond(x + 0.05f, y + 0.05f, 0.9f, 0.9f); c.drawPath(path, fill)
            val col = when (t) { BType.CHICKEN_FARM -> Color.rgb(250, 250, 240); BType.PIG_FARM -> Color.rgb(244, 170, 180); else -> Color.rgb(90, 70, 60) }
            val ph = ((world.day / 3 + x * 7 + y * 3) % 5) / 10f
            fill.color = col
            c.drawCircle(isoX(x + 0.3f + ph, y + 0.5f), isoY(x + 0.3f + ph, y + 0.5f), if (t == BType.CHICKEN_FARM) 2f else 3.5f, fill)
            c.drawCircle(isoX(x + 0.6f, y + 0.25f + ph), isoY(x + 0.6f, y + 0.25f + ph), if (t == BType.CHICKEN_FARM) 2f else 3.5f, fill)
            return
        }
        val col = when (m) {
            in 2..4 -> Color.rgb(139, 195, 74)
            5 -> Color.rgb(104, 159, 56)
            in 6..8 -> if (t == BType.COTTON_FARM) Color.rgb(245, 245, 245) else Color.rgb(240, 200, 70)
            else -> Color.rgb(141, 110, 75)
        }
        fill.color = shade(col, 0.8f); diamond(x + 0.04f, y + 0.04f, 0.92f, 0.92f); c.drawPath(path, fill)
        stroke.color = col; stroke.strokeWidth = 3f
        for (k in 1..4) {
            val f = k / 5f
            c.drawLine(isoX(x + f, y + 0.1f), isoY(x + f, y + 0.1f), isoX(x + f, y + 0.9f), isoY(x + f, y + 0.9f), stroke)
        }
    }

    private fun connects(x: Int, y: Int, bit: Int): Boolean {
        if (!world.inMap(x, y)) return false
        val i = world.idx(x, y)
        return world.net[i] and bit != 0 || world.bld[i] != -1
    }

    private fun drawNet(c: Canvas, x: Int, y: Int, i: Int) {
        val cx = isoX(x + 0.5f, y + 0.5f); val cy = isoY(x + 0.5f, y + 0.5f)
        val dirs = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        for (bit in intArrayOf(ROAD, RAIL)) {
            if (world.net[i] and bit == 0) continue
            stroke.strokeCap = Paint.Cap.ROUND
            var any = false
            for (d in dirs) {
                if (!connects(x + d[0], y + d[1], bit)) continue
                any = true
                val ex = isoX(x + 0.5f + d[0] * 0.5f, y + 0.5f + d[1] * 0.5f)
                val ey = isoY(x + 0.5f + d[0] * 0.5f, y + 0.5f + d[1] * 0.5f)
                if (bit == ROAD) {
                    stroke.color = Color.rgb(95, 95, 100); stroke.strokeWidth = 11f; c.drawLine(cx, cy, ex, ey, stroke)
                    stroke.color = Color.rgb(230, 230, 200); stroke.strokeWidth = 1f; c.drawLine(cx, cy, ex, ey, stroke)
                } else {
                    stroke.color = Color.rgb(110, 75, 45); stroke.strokeWidth = 8f; c.drawLine(cx, cy, ex, ey, stroke)
                    stroke.color = Color.rgb(200, 200, 210); stroke.strokeWidth = 1.5f
                    c.drawLine(cx, cy - 2, ex, ey - 2, stroke); c.drawLine(cx, cy + 2, ex, ey + 2, stroke)
                }
            }
            if (!any) {
                fill.color = if (bit == ROAD) Color.rgb(95, 95, 100) else Color.rgb(110, 75, 45)
                c.drawCircle(cx, cy, 6f, fill)
            }
        }
    }

    private fun shade(col: Int, f: Float) = Color.rgb(
        min(255, (Color.red(col) * f).toInt()), min(255, (Color.green(col) * f).toInt()), min(255, (Color.blue(col) * f).toInt())
    )

    private fun box(c: Canvas, x: Int, y: Int, k: Float, h: Float, top: Int, wall: Int) = boxAt(c, x + 0.5f, y + 0.5f, k, h, top, wall)

    private fun boxAt(c: Canvas, fx: Float, fy: Float, k: Float, h: Float, top: Int, wall: Int) {
        val cx = isoX(fx, fy); val cy = isoY(fx, fy)
        val hw = TW / 2 * k; val hh = TH / 2 * k
        path.reset(); path.moveTo(cx - hw, cy); path.lineTo(cx, cy + hh); path.lineTo(cx, cy + hh - h); path.lineTo(cx - hw, cy - h); path.close()
        fill.color = shade(wall, 0.85f); c.drawPath(path, fill)
        path.reset(); path.moveTo(cx, cy + hh); path.lineTo(cx + hw, cy); path.lineTo(cx + hw, cy - h); path.lineTo(cx, cy + hh - h); path.close()
        fill.color = shade(wall, 0.65f); c.drawPath(path, fill)
        path.reset(); path.moveTo(cx, cy - hh - h); path.lineTo(cx + hw, cy - h); path.lineTo(cx, cy + hh - h); path.lineTo(cx - hw, cy - h); path.close()
        fill.color = top; c.drawPath(path, fill)
    }

    private val walls = intArrayOf(Color.rgb(232, 214, 176), Color.rgb(214, 170, 120), Color.rgb(196, 196, 186), Color.rgb(222, 190, 160), Color.rgb(176, 120, 96))
    private val roofs = intArrayOf(Color.rgb(120, 78, 60), Color.rgb(84, 92, 104), Color.rgb(150, 96, 52), Color.rgb(96, 70, 80))

    /** City buildings: tall blocks in the centre (taller as the city grows and time passes), cottages at the edge. */
    private fun drawHouse(c: Canvas, x: Int, y: Int, city: City) {
        val hv = (x * 7919 + y * 104729) and 0x7fffffff
        val d = max(abs(x - city.cx), abs(y - city.cy))
        val year = world.year()
        val core = world.coreR(city)
        val wall = walls[hv % walls.size]
        val cx0 = isoX(x + 0.5f, y + 0.5f); val cy0 = isoY(x + 0.5f, y + 0.5f)
        if (x == city.cx + 1 && y == city.cy + 1) { // square with a fountain
            fill.color = Color.rgb(205, 196, 176); diamond(x + 0.08f, y + 0.08f, 0.84f, 0.84f); c.drawPath(path, fill)
            fill.color = Color.rgb(120, 170, 200); c.drawOval(RectF(cx0 - 8, cy0 - 4, cx0 + 8, cy0 + 4), fill)
            fill.color = Color.rgb(230, 240, 250); c.drawCircle(cx0, cy0 - 5, 2.5f, fill)
            return
        }
        if (x == city.cx - 1 && y == city.cy - 1) { // church
            box(c, x, y, 0.6f, 18f, Color.rgb(150, 70, 60), Color.rgb(240, 232, 214))
            box(c, x, y, 0.26f, 40f, Color.rgb(200, 170, 60), Color.rgb(240, 232, 214))
            fill.color = Color.rgb(200, 170, 60); c.drawRect(cx0 - 1, cy0 - 54, cx0 + 1, cy0 - 44, fill); c.drawRect(cx0 - 4, cy0 - 51, cx0 + 4, cy0 - 49, fill)
            return
        }
        if (hv % 13 == 0 && d > 1) { // small park
            fill.color = Color.rgb(110, 160, 80); diamond(x + 0.06f, y + 0.06f, 0.88f, 0.88f); c.drawPath(path, fill)
            for ((dx, dy) in arrayOf(-8f to -1f, 7f to 2f)) {
                fill.color = Color.rgb(90, 60, 30); c.drawRect(cx0 + dx - 1, cy0 + dy - 6, cx0 + dx + 1, cy0 + dy, fill)
                fill.color = Color.rgb(56, 120, 50); c.drawCircle(cx0 + dx, cy0 + dy - 9, 6f, fill)
            }
            return
        }
        if (x == city.cx && y == city.cy) { // town hall
            box(c, x, y, 0.78f, 34f, Color.rgb(70, 110, 90), Color.rgb(236, 228, 210))
            val cx = isoX(x + 0.5f, y + 0.5f); val cy = isoY(x + 0.5f, y + 0.5f)
            fill.color = Color.rgb(70, 110, 90); c.drawCircle(cx, cy - 40, 7f, fill)
            return
        }
        if (d <= core) {
            // era: pre-1930 brick houses up to 4 floors, then concrete blocks, glass towers after 1975
            val floors = (2 + (core - d) + hv % 3 + (if (year >= 1950) 3 else 0) + (if (year >= 1975) 4 else 0)).coerceAtMost(if (year < 1930) 4 else if (year < 1960) 7 else 16)
            val h = floors * 6f
            val modern = (year >= 1950 && hv % 3 == 0) || (year >= 1975 && hv % 3 != 2)
            val wc = if (modern) Color.rgb(170, 186, 196) else wall
            box(c, x, y, 0.72f, h, shade(wc, 0.75f), wc)
            // windows
            val cx = isoX(x + 0.5f, y + 0.5f); val cy = isoY(x + 0.5f, y + 0.5f)
            fill.color = if (modern) Color.rgb(90, 130, 160) else Color.rgb(250, 230, 150)
            for (f in 0 until floors) { val wy = cy - 4 - f * 6f
                c.drawRect(cx - 17, wy - 3, cx - 14, wy, fill); c.drawRect(cx - 9, wy, cx - 6, wy + 3, fill)
                c.drawRect(cx + 6, wy, cx + 9, wy + 3, fill); c.drawRect(cx + 14, wy - 3, cx + 17, wy, fill) }
        } else if (year >= 1960 && hv % 2 == 0) {
            // post-war flat-roof housing block
            box(c, x, y, 0.7f, 16f + hv % 2 * 6, Color.rgb(150, 150, 146), Color.rgb(206, 202, 192))
            val cx = isoX(x + 0.5f, y + 0.5f); val cy = isoY(x + 0.5f, y + 0.5f)
            fill.color = Color.rgb(120, 150, 175)
            for (f in 0..1) { val wy = cy - 6 - f * 8f; c.drawRect(cx - 14, wy - 2, cx - 9, wy + 1, fill); c.drawRect(cx + 9, wy - 2, cx + 14, wy + 1, fill) }
        } else {
            // cottage with a pitched roof
            val h = 8f + hv % 3 * 2
            val k = 0.5f + (hv % 4) * 0.04f
            box(c, x, y, k, h, wall, wall)
            val cx = isoX(x + 0.5f, y + 0.5f); val cy = isoY(x + 0.5f, y + 0.5f)
            val hw = TW / 2 * k; val hh = TH / 2 * k
            fill.color = roofs[hv % roofs.size]
            path.reset(); path.moveTo(cx - hw, cy - h); path.lineTo(cx, cy + hh - h); path.lineTo(cx, cy - h - 10); path.lineTo(cx - hw / 2, cy - h - 10 - hh / 2); path.close(); c.drawPath(path, fill)
            fill.color = shade(roofs[hv % roofs.size], 0.7f)
            path.reset(); path.moveTo(cx, cy + hh - h); path.lineTo(cx + hw, cy - h); path.lineTo(cx + hw / 2, cy - h - 10 - hh / 2); path.lineTo(cx, cy - h - 10); path.close(); c.drawPath(path, fill)
        }
    }

    private fun drawObjects(c: Canvas) {
        val w = world
        for (s in 0..2 * N - 2) {
            for (x in max(0, s - N + 1)..min(s, N - 1)) {
                val y = s - x
                if (!visible(x, y)) continue
                val i = w.idx(x, y)
                val cx = isoX(x + 0.5f, y + 0.5f); val cy = isoY(x + 0.5f, y + 0.5f)
                if (w.terrain[i] == T_FOREST && w.net[i] == 0) {
                    for ((dx, dy) in arrayOf(-9f to -2f, 8f to -4f, 0f to 5f)) {
                        fill.color = Color.rgb(90, 60, 30); c.drawRect(cx + dx - 1.5f, cy + dy - 4, cx + dx + 1.5f, cy + dy + 2, fill)
                        fill.color = Color.rgb(34, 100, 34)
                        path.reset(); path.moveTo(cx + dx, cy + dy - 20); path.lineTo(cx + dx + 7, cy + dy - 3); path.lineTo(cx + dx - 7, cy + dy - 3); path.close()
                        c.drawPath(path, fill)
                    }
                }
                val hc = w.house[i]
                if (hc != -1) {
                    val city = w.cities[hc]
                    drawHouse(c, x, y, city)
                }
                val bid = w.bld[i]
                if (bid != -1) {
                    val b = w.bById[bid] ?: continue
                    // draw multi-tile building once, at its front-most tile
                    if (x != b.x + b.size - 1 || y != b.y + b.size - 1) continue
                    val s2 = b.size.toFloat()
                    val fx = b.x + s2 / 2; val fy = b.y + s2 / 2
                    val bx = isoX(fx, fy); val by = isoY(fx, fy)
                    if (b.size > 1) { fill.color = Color.rgb(150, 140, 120); diamond(b.x + 0.1f, b.y + 0.1f, s2 - 0.2f, s2 - 0.2f); c.drawPath(path, fill) }
                    val h = when (b.type.kind) { Kind.RAW -> 12f; Kind.FACTORY -> 26f + 8f * (b.level - 1); Kind.SHOP -> 16f; Kind.WAREHOUSE -> 14f; Kind.STATION -> 7f; Kind.PORT -> 9f; Kind.AIRPORT -> 6f }
                    val top = if (b.owner > 0) w.companies[b.owner - 1].color else b.type.color
                    val k = if (b.size > 1) 1.45f else if (b.type.kind == Kind.STATION) 0.9f else 0.82f
                    boxAt(c, fx, fy, k, h, top, if (b.owner > 0) Color.rgb(200, 200, 200) else Color.rgb(220, 210, 190))
                    if (b.type.kind == Kind.FACTORY) { // chimney
                        fill.color = Color.rgb(120, 60, 50); c.drawRect(bx + 14, by - h - 26, bx + 20, by - h + 2, fill)
                        if (b.idleReason.isEmpty() && w.day % 2 == 0) { fill.color = Color.argb(120, 220, 220, 220); c.drawCircle(bx + 18, by - h - 32, 5f, fill) }
                    }
                    text.textSize = if (b.size > 1) 26f else 18f; text.textAlign = Paint.Align.CENTER
                    if (!Sprites.draw(c, Sprites.keyOf(b.type), bx, by - h - 2, if (b.size > 1) 36f else 26f)) c.drawText(b.type.icon, bx, by - h + 6, text)
                    if (b.level > 1) { text.textSize = 11f; c.drawText("★".repeat(b.level - 1), bx, by - h + 20, text) }
                    if (b.owner == 0 && b.type.output != null) {
                        val badge = when {
                            b.idleReason.startsWith("не х") -> "❗"
                            b.idleReason == "не сезон" -> "💤"
                            b.idleReason.startsWith("склад") -> "📦"
                            w.vehicles.none { it.from === b } -> "❓"
                            else -> null
                        }
                        if (badge != null) {
                            fill.color = Color.argb(200, 255, 255, 255); c.drawCircle(bx - 20, by - h - 12, 10f, fill)
                            text.textSize = 13f; c.drawText(badge, bx - 20, by - h - 7, text)
                        }
                    }
                    if (b === routeFrom || b in routeStops) {
                        stroke.color = Color.YELLOW; stroke.strokeWidth = 3f
                        diamond(b.x.toFloat(), b.y.toFloat(), s2, s2); c.drawPath(path, stroke)
                        val n = routeStops.indexOf(b)
                        if (n >= 0) {
                            fill.color = Color.rgb(255, 213, 79); c.drawCircle(bx, by - h - 30, 11f, fill)
                            text.color = Color.BLACK; text.textSize = 14f; c.drawText("${n + 1}", bx, by - h - 25, text); text.color = Color.WHITE
                        }
                    }
                }
            }
        }
        // city labels
        text.textAlign = Paint.Align.CENTER
        for (city in w.cities) {
            val cx = isoX(city.cx + 0.5f, city.cy + 0.5f); val cy = isoY(city.cx + 0.5f, city.cy + 0.5f) - 50
            text.textSize = 15f
            val label = "${city.name} (${fmt(city.pop)})"
            val tw = text.measureText(label)
            fill.color = Color.argb(150, 0, 0, 0)
            c.drawRoundRect(RectF(cx - tw / 2 - 5, cy - 15, cx + tw / 2 + 5, cy + 5), 6f, 6f, fill)
            c.drawText(label, cx, cy, text)
        }
    }

    private fun drawVehicles(c: Canvas) {
        for (v in world.vehicles) {
            if (v.path.isEmpty()) continue
            val a = min(v.path.size - 1, floor(v.p).toInt())
            val b = min(v.path.size - 1, a + 1)
            val f = (v.p - a).toFloat()
            val ax = v.path[a] % N + 0.5f; val ay = v.path[a] / N + 0.5f
            val bx = v.path[b] % N + 0.5f; val by = v.path[b] / N + 0.5f
            val tx = ax + (bx - ax) * f; val ty = ay + (by - ay) * f
            val off = if (v.type.net != ROAD) 0f else if (v.state == VState.BACK) -0.12f else 0.12f
            val sx = isoX(tx + off, ty - off); val sy = isoY(tx + off, ty - off)
            if (v.type.net == WATER || v.type.net == AIR) {
                val lift = if (v.type.net == AIR && (v.state == VState.GO || v.state == VState.BACK)) 40f else 0f
                if (lift > 0) { fill.color = Color.argb(70, 0, 0, 0); c.drawOval(RectF(sx - 8, sy - 3, sx + 8, sy + 3), fill) }
                text.textSize = if (v.type.net == AIR) 20f else 22f; text.textAlign = Paint.Align.CENTER
                if (!Sprites.draw(c, Sprites.keyOf(v.type), sx, sy - lift - 8, 24f, (bx - ax) - (by - ay) < 0)) c.drawText(v.type.icon, sx, sy - lift, text)
                continue
            }
            val r = if (v.type.net == RAIL) 8f else 5f
            val flip = (bx - ax) - (by - ay) < 0 // sprites face right on screen; flip when moving left
            if (!Sprites.draw(c, Sprites.keyOf(v.type), sx, sy - 8, if (v.type.net == RAIL) 22f else 16f, flip)) {
                fill.color = v.type.color
                c.drawRoundRect(RectF(sx - r, sy - r - 6, sx + r, sy - 1), 3f, 3f, fill)
            }
            if (v.cargo > 0) { fill.color = Color.rgb(255, 200, 60); c.drawRect(sx - r + 2, sy - r - 13, sx + r - 2, sy - r - 10, fill) }
            if (v.stuck) { text.textSize = 12f; text.textAlign = Paint.Align.CENTER; c.drawText("⚠", sx, sy - 18, text) }
        }
    }

    private fun drawHud(c: Canvas) {
        val w = world
        fill.color = Color.argb(200, 20, 20, 30)
        c.drawRect(0f, 0f, width.toFloat(), topH, fill)
        text.textAlign = Paint.Align.LEFT; text.textSize = 15 * dens
        text.color = if (w.money < 0) Color.rgb(255, 110, 110) else Color.WHITE
        val sp = if (speeds[speedIdx] == 0) "⏸ пауза" else "▶×${speeds[speedIdx]}"
        c.drawText("💰 ${fmt(w.money)} \$", 10 * dens, topH - 10 * dens, text)
        text.color = Color.WHITE
        val mx = 10 * dens + text.measureText("💰 ${fmt(w.money)} \$") + 24 * dens
        var line = "📅 ${w.dateStr()}   $sp"
        for (part in listOf("   🏦 ${fmt(w.loan)}", "   📈 ${fmt(w.companyValue())}")) {
            if (mx + text.measureText(line + part) < width - 10 * dens) line += part
        }
        c.drawText(line, mx, topH - 10 * dens, text)

        // messages
        val now = System.currentTimeMillis()
        text.textSize = 13 * dens
        val tutOn = w.tutStep in Tutorial.steps.indices
        var yy = topH + 20 * dens + (if (tutOn) tutH else 0f)
        for ((m, t) in w.messages.filter { now - it.second <= 9000 }.takeLast(3)) {
            val tw = text.measureText(m)
            fill.color = Color.argb(160, 0, 0, 0)
            c.drawRoundRect(RectF(8 * dens, yy - 15 * dens, 16 * dens + tw, yy + 5 * dens), 8f, 8f, fill)
            c.drawText(m, 12 * dens, yy, text)
            yy += 22 * dens
        }

        // hint
        val hint = when (tool) {
            Tool.INFO -> "Нажмите на здание или город для информации. Двигайте карту пальцем, масштаб — щипком."
            Tool.ROAD -> "Ведите пальцем, чтобы прокладывать дорогу (${ROAD_COST} \$/клетка). Двумя пальцами — двигать карту."
            Tool.RAIL -> "Ведите пальцем, чтобы прокладывать рельсы (${RAIL_COST} \$/клетка). Двумя пальцами — двигать карту."
            Tool.BUILD -> placeType?.let { "Нажмите на клетку — появится предпросмотр ${it.icon} ${it.title}; нажмите ещё раз, чтобы построить" } ?: "Выберите здание"
            Tool.ROUTE -> if (routeStops.isNotEmpty()) "Остановки: " + routeStops.joinToString(" → ") { it.type.icon } + ". Нажмите следующее здание или первую остановку, чтобы завершить" else if (routeFrom == null) "Маршрут: нажмите на здание-ОТПРАВИТЕЛЬ" else "Маршрут: нажмите на здание-ПОЛУЧАТЕЛЬ" + (routeFrom!!.type.output?.let { " для «${it.title}»" } ?: "")
            Tool.BULLDOZE -> "Снос: дорога, рельсы, лес, своё здание или городской дом (платно, освобождает участок)"
            else -> ""
        }
        text.textSize = 12 * dens
        fill.color = Color.argb(150, 0, 0, 0)
        c.drawRect(0f, height - barH - 22 * dens, width.toFloat(), height - barH, fill)
        c.drawText(hint, 10 * dens, height - barH - 7 * dens, text)

        // toolbar
        val tools = Tool.entries
        val bw = width.toFloat() / tools.size
        for ((k, t) in tools.withIndex()) {
            val l = k * bw
            fill.color = if (t == tool) Color.rgb(60, 110, 170) else Color.rgb(40, 40, 52)
            c.drawRect(l + 1, height - barH, l + bw - 1, height.toFloat(), fill)
            text.textAlign = Paint.Align.CENTER
            text.textSize = 22 * dens
            val ic = if (t == Tool.SPEED) (if (speeds[speedIdx] == 0) "⏸" else "⏩") else t.icon
            c.drawText(ic, l + bw / 2, height - barH + 27 * dens, text)
            text.textSize = minOf(11 * dens, bw / 7.5f)
            val lab = if (t == Tool.SPEED) (if (speeds[speedIdx] == 0) "Пауза" else "×${speeds[speedIdx]}") else t.label
            c.drawText(lab, l + bw / 2, height - 8 * dens, text)
        }
        text.textAlign = Paint.Align.LEFT
    }

    // ------------------------------------------------------------ floaters & tutorial
    private fun drawFloaters(c: Canvas) {
        val now = System.currentTimeMillis()
        world.floaters.removeAll { now - it.t0 > 1800 }
        text.textAlign = Paint.Align.CENTER; text.textSize = 15f; text.isFakeBoldText = true
        for (f in world.floaters) {
            val age = (now - f.t0) / 1800f
            val sx = isoX(f.x, f.y); val sy = isoY(f.x, f.y) - 40 - age * 45
            text.color = Color.argb((255 * (1 - age)).toInt(), 0, 0, 0)
            c.drawText(f.text, sx + 1, sy + 1, text)
            text.color = Color.argb((255 * (1 - age)).toInt(), 120, 255, 120)
            c.drawText(f.text, sx, sy, text)
        }
        text.color = Color.WHITE; text.isFakeBoldText = false
    }

    private val tutRect = RectF()
    private var tutTapped = false
    private var tutH = 0f
    private val pulse get() = ((System.currentTimeMillis() % 1000) / 1000f).let { if (it < 0.5f) it * 2 else 2 - it * 2 }

    private fun curStep(): TutStep? = world.tutStep.takeIf { it >= 0 }?.let { Tutorial.steps.getOrNull(it) }

    private fun drawTutorialTarget(c: Canvas) {
        val s = curStep() ?: return
        val (i, sz) = s.target(world) ?: return
        stroke.color = Color.argb((120 + 135 * pulse).toInt(), 255, 235, 59); stroke.strokeWidth = 4f
        diamond((i % N).toFloat(), (i / N).toFloat(), sz.toFloat(), sz.toFloat()); c.drawPath(path, stroke)
        val cx = isoX(i % N + sz / 2f, i / N + sz / 2f); val cy = isoY(i % N + sz / 2f, i / N + sz / 2f)
        text.textSize = 26f; text.textAlign = Paint.Align.CENTER
        c.drawText("👇", cx, cy - 40 - pulse * 12, text)
    }

    private fun drawTutorial(c: Canvas) {
        val s = curStep()
        if (s == null) { tutH = 0f; tutRect.setEmpty(); return }
        if (!s.tap && s.done(world)) { world.tutStep++; return }
        // highlight toolbar button
        s.tool?.let { tl ->
            val bw = width.toFloat() / Tool.entries.size
            val l = tl.ordinal * bw
            stroke.color = Color.argb((150 + 105 * pulse).toInt(), 255, 235, 59); stroke.strokeWidth = 3 * dens
            c.drawRect(l + 3, height - barH + 3, l + bw - 3, height - 3f, stroke)
        }
        val maxW = minOf(560 * dens, width - 160 * dens)
        text.textSize = 13 * dens; text.textAlign = Paint.Align.LEFT
        val lines = ArrayList<String>()
        for (para in s.text.split("\n")) {
            var cur = ""
            for (word in para.split(" ")) {
                val tryL = if (cur.isEmpty()) word else "$cur $word"
                if (text.measureText(tryL) > maxW - 24 * dens && cur.isNotEmpty()) { lines.add(cur); cur = word } else cur = tryL
            }
            lines.add(cur)
        }
        val lh = 17 * dens
        val boxH = lines.size * lh + 16 * dens + (if (s.tap) lh else 0f)
        val left = 8 * dens; val top = topH + 6 * dens
        tutRect.set(left, top, left + maxW, top + boxH)
        tutH = boxH + 6 * dens
        fill.color = Color.argb(235, 25, 35, 60); c.drawRoundRect(tutRect, 12 * dens, 12 * dens, fill)
        stroke.color = Color.rgb(255, 213, 79); stroke.strokeWidth = 2 * dens; c.drawRoundRect(tutRect, 12 * dens, 12 * dens, stroke)
        var y = top + 8 * dens + 13 * dens
        for (ln in lines) { c.drawText(ln, left + 12 * dens, y, text); y += lh }
        if (s.tap) { text.color = Color.rgb(255, 213, 79); c.drawText("Нажмите здесь ▶", left + 12 * dens, y, text); text.color = Color.WHITE }
    }

    private fun tutorialTap() {
        val s = curStep() ?: return
        if (s.tap) {
            world.tutStep++
            if (world.tutStep >= Tutorial.steps.size) { world.tutStep = -1; msg("🎓 Обучение завершено. Удачи, промышленник!") }
        }
    }

    // ------------------------------------------------------------ placement preview
    var ghost = -1

    private fun drawGhost(c: Canvas) {
        val t = placeType ?: return
        if (tool != Tool.BUILD || ghost < 0) return
        val x = ghost % N; val y = ghost / N
        val price = world.costAt(t, x, y)
        val err = world.canPlace(t, x, y) ?: if (world.money < price) "Недостаточно денег" else null
        fill.color = if (err == null) Color.argb(130, 60, 220, 60) else Color.argb(130, 230, 50, 50)
        diamond(x.toFloat(), y.toFloat(), t.size.toFloat(), t.size.toFloat()); c.drawPath(path, fill)
        if (t.kind == Kind.SHOP) { // catchment area
            stroke.color = Color.argb(200, 255, 235, 120); stroke.strokeWidth = 2f
            diamond((x - SHOP_R).toFloat(), (y - SHOP_R).toFloat(), 2f * SHOP_R + 1, 2f * SHOP_R + 1); c.drawPath(path, stroke)
            fill.color = Color.argb(40, 255, 235, 120); c.drawPath(path, fill)
        }
        val cx = isoX(x + t.size / 2f, y + t.size / 2f); val cy = isoY(x + t.size / 2f, y + t.size / 2f) - 30
        val label = err ?: "${t.icon} ${fmt(price)} \$" + world.siteNote(t, x, y) + " — нажмите ещё раз"
        text.textSize = 14f; text.textAlign = Paint.Align.CENTER
        val tw = text.measureText(label)
        fill.color = Color.argb(190, 0, 0, 0)
        c.drawRoundRect(RectF(cx - tw / 2 - 6, cy - 15, cx + tw / 2 + 6, cy + 5), 6f, 6f, fill)
        c.drawText(label, cx, cy, text)
    }

    // ------------------------------------------------------------ minimap
    private var mini: android.graphics.Bitmap? = null
    private var miniFrame = 0
    private val miniW get() = 130 * dens
    private val miniCx get() = width - miniW / 2 - 8 * dens
    private val miniCy get() = topH + miniW / 4 + 10 * dens
    private val miniScale get() = miniW / (N * 1.4142f)

    private fun drawMinimap(c: Canvas) {
        val w = world
        if (mini == null || mini!!.width != N || miniFrame++ % 30 == 0) {
            val bm = mini?.takeIf { it.width == N } ?: android.graphics.Bitmap.createBitmap(N, N, android.graphics.Bitmap.Config.ARGB_8888)
            for (y in 0 until N) for (x in 0 until N) {
                val i = w.idx(x, y)
                val b = w.bById[w.bld[i]]
                bm.setPixel(x, y, when {
                    b != null -> if (b.owner > 0) w.companies[b.owner - 1].color else Color.rgb(255, 235, 59)
                    w.house[i] != -1 -> Color.rgb(230, 120, 90)
                    w.net[i] and RAIL != 0 -> Color.rgb(120, 80, 50)
                    w.net[i] and ROAD != 0 -> Color.rgb(150, 150, 150)
                    w.terrain[i] == T_WATER -> Color.rgb(52, 118, 136)
                    w.terrain[i] == T_FOREST -> Color.rgb(74, 104, 52)
                    else -> { val f = ((w.rich[i] - 50) / 110f).coerceIn(0f, 1f); Color.rgb((196 - 70 * f).toInt(), (178 - 12 * f).toInt(), (104 - 40 * f).toInt()) }
                })
            }
            mini = bm
        }
        c.save()
        c.translate(miniCx, miniCy); c.scale(1f, 0.5f); c.rotate(45f)
        val half = N * miniScale / 2
        fill.color = Color.argb(200, 0, 0, 0)
        c.drawRect(-half - 3, -half - 3, half + 3, half + 3, fill)
        c.drawBitmap(mini!!, null, RectF(-half, -half, half, half), null)
        // viewport centre marker
        val ct = screenToTileF(width / 2f, height / 2f)
        fill.color = Color.WHITE
        c.drawCircle((ct.first - N / 2f) * miniScale, (ct.second - N / 2f) * miniScale, 3 * dens, fill)
        c.restore()
    }

    private fun screenToTileF(sx: Float, sy: Float): Pair<Float, Float> {
        val a = (sx - camX) / zoom / (TW / 2); val b = (sy - camY) / zoom / (TH / 2)
        return (a + b) / 2 to (b - a) / 2
    }

    private fun miniHit(sx: Float, sy: Float): Pair<Float, Float>? {
        val dx = sx - miniCx; val dy2 = (sy - miniCy) * 2
        val x = (dx + dy2) / (1.4142f * miniScale) + N / 2f
        val y = (dy2 - dx) / (1.4142f * miniScale) + N / 2f
        return if (x in 0f..N.toFloat() && y in 0f..N.toFloat()) x to y else null
    }

    private fun centerNow(x: Float, y: Float) {
        camX = width / 2f - (x - y) * TW / 2 * zoom
        camY = height / 2f - (x + y) * TH / 2 * zoom
    }

    // ------------------------------------------------------------ input
    private var downX = 0f; private var downY = 0f; private var lastX = 0f; private var lastY = 0f
    private var dragging = false; private var multi = false; private var uiDown = false
    private var lastFx = 0f; private var lastFy = 0f; private var focusReset = true
    private var lastBuild = -1
    private val slop = 10 * dens

    private val scaleDet = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            val nz = (zoom * d.scaleFactor).coerceIn(0.35f, 3f)
            camX = d.focusX - (d.focusX - camX) * nz / zoom
            camY = d.focusY - (d.focusY - camY) * nz / zoom
            zoom = nz
            return true
        }
    })

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaleDet.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (tutRect.contains(e.x, e.y)) { tutTapped = true; return true }
                tutTapped = false
                downX = e.x; downY = e.y; lastX = e.x; lastY = e.y
                dragging = false; multi = false; lastBuild = -1
                uiDown = e.y > height - barH || e.y < topH || miniHit(e.x, e.y) != null
                if (tool == Tool.ROAD || tool == Tool.RAIL) world.beginBatch()
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> { multi = true; focusReset = true }
            MotionEvent.ACTION_MOVE -> {
                if (uiDown) return true
                if (e.pointerCount > 1) {
                    var fx = 0f; var fy = 0f
                    for (k in 0 until e.pointerCount) { fx += e.getX(k); fy += e.getY(k) }
                    fx /= e.pointerCount; fy /= e.pointerCount
                    if (!focusReset) { camX += fx - lastFx; camY += fy - lastFy }
                    focusReset = false; lastFx = fx; lastFy = fy
                } else if (!multi) {
                    if (!dragging && hypot(e.x - downX, e.y - downY) > slop) dragging = true
                    if (dragging) {
                        if (tool == Tool.ROAD || tool == Tool.RAIL) buildAlong(e.x, e.y)
                        else { camX += e.x - lastX; camY += e.y - lastY }
                    }
                    lastX = e.x; lastY = e.y
                }
            }
            MotionEvent.ACTION_UP -> {
                if (tutTapped) { tutTapped = false; tutorialTap(); return true }
                if (tool == Tool.ROAD || tool == Tool.RAIL) world.endBatch(if (tool == Tool.ROAD) "дорога" else "рельсы")
                if (uiDown) { if (e.y > height - barH) toolbarTap(e.x) else miniHit(e.x, e.y)?.let { centerNow(it.first, it.second) } }
                else if (!dragging && !multi) tap(e.x, e.y)
            }
        }
        return true
    }

    private fun buildAlong(sx: Float, sy: Float) {
        val bit = if (tool == Tool.ROAD) ROAD else RAIL
        val t = screenToTile(sx, sy)
        if (t < 0) return
        if (lastBuild < 0) {
            val d = screenToTile(downX, downY)
            if (d < 0) return
            netAt(d, bit); lastBuild = d
        }
        var cx = lastBuild % N; var cy = lastBuild / N
        val tx = t % N; val ty = t / N
        while (cx != tx || cy != ty) {
            if (cx != tx) { cx += if (tx > cx) 1 else -1 } else { cy += if (ty > cy) 1 else -1 }
            if (!netAt(world.idx(cx, cy), bit)) { lastBuild = world.idx(cx, cy); return }
        }
        lastBuild = t
    }

    private fun netAt(i: Int, bit: Int): Boolean {
        cursor = i
        val err = world.buildNet(i % N, i / N, bit)
        if (err != null && err != "Клетка занята") { msg(err); return false }
        return true
    }

    private var lastMsg = ""
    private var lastMsgT = 0L
    fun msg(s: String) {
        val now = System.currentTimeMillis()
        if (s == lastMsg && now - lastMsgT < 2000) return
        lastMsg = s; lastMsgT = now
        world.notify(s)
    }

    private fun toolbarTap(x: Float) {
        val t = Tool.entries[(x / (width.toFloat() / Tool.entries.size)).toInt().coerceIn(0, Tool.entries.size - 1)]
        when (t) {
            Tool.SPEED -> speedIdx = (speedIdx + 1) % speeds.size
            Tool.UNDO -> msg(world.undoLast()?.let { "↶ Отменено: $it (деньги возвращены)" } ?: "Нечего отменять (отмена доступна до конца месяца)")
            Tool.MENU -> act.companyMenu()
            Tool.BUILD -> act.buildMenu()
            else -> { tool = t; routeFrom = null; placeType = null; routeStops.clear() }
        }
    }

    private fun tap(sx: Float, sy: Float) {
        val i = screenToTile(sx, sy)
        if (i < 0) return
        cursor = i
        val x = i % N; val y = i / N
        val w = world
        val b = w.bById[w.bld[i]]
        when (tool) {
            Tool.INFO -> when {
                b != null -> act.buildingDialog(b)
                w.house[i] != -1 -> act.cityDialog(w.cities[w.house[i]])
                else -> {
                    val ci = w.cityNear(x, y)
                    val t = when (w.terrain[i]) { T_WATER -> "Вода"; T_FOREST -> "Лес"; else -> "Луг" }
                    val d = when (w.deposit[i]) { D_ORE -> ", месторождение руды"; D_COAL -> ", месторождение угля"; D_SAND -> ", месторождение песка"; D_OIL -> ", месторождение нефти"; else -> "" }
                    val n = (if (w.net[i] and ROAD != 0) ", дорога" else "") + (if (w.net[i] and RAIL != 0) ", рельсы" else "")
                    msg("($x,$y) $t$d$n" + if (ci >= 0) " — г. ${w.cities[ci].name}" else "")
                }
            }
            Tool.ROAD -> netAt(i, ROAD)
            Tool.RAIL -> netAt(i, RAIL)
            Tool.BUILD -> {
                val t = placeType ?: return
                if (ghost != i) { ghost = i; return }
                val err = w.canPlace(t, x, y)
                when {
                    err != null -> msg("❌ $err")
                    w.money < w.costAt(t, x, y) -> msg("❌ Недостаточно денег")
                    else -> {
                        w.place(t, x, y); msg("✅ Построено: ${t.icon} ${t.title}")
                        tool = Tool.INFO; placeType = null; ghost = -1
                    }
                }
            }
            Tool.ROUTE -> {
                if (b == null || b.owner != 0) { msg("Выберите своё здание"); return }
                if (routeStops.isNotEmpty()) {
                    when {
                        b === routeStops[0] -> act.configureStops(routeStops.toList())
                        b === routeStops.last() -> msg("Это здание уже последняя остановка")
                        routeStops.size >= 8 -> msg("Не больше 8 остановок")
                        else -> routeStops.add(b)
                    }
                    return
                }
                val from = routeFrom
                if (from == null) {
                    if (b.type.output == null && b.type.kind != Kind.WAREHOUSE) { msg("Отправителем может быть производство или склад"); return }
                    routeFrom = b
                } else if (b === from) {
                    routeFrom = null
                } else {
                    val g = from.type.output
                    if (g == null) { act.pickGood(from, b); return }
                    if (!w.accepts(b, g)) { msg("❌ ${b.type.title} не принимает ${g.title}"); return }
                    act.vehicleDialog(from, b, g)
                }
            }
            Tool.BULLDOZE -> {
                if (b != null) { if (b.owner == 0) act.demolishDialog(b) else msg("Это здание конкурента") }
                else w.bulldoze(x, y)?.let { msg(it) }
            }
            else -> {}
        }
    }
}
