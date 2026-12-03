package com.vlad.industry

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** 16×16 pixel-art icons (assets/px), drawn with nearest-neighbour scaling. */
object Sprites {
    private val cache = HashMap<String, Bitmap?>()
    private var ctx: Context? = null
    private val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    private val r = RectF()

    fun init(c: Context) { ctx = c.applicationContext }

    fun get(key: String): Bitmap? = cache.getOrPut(key) {
        try { ctx?.assets?.open("px/$key.png")?.use { BitmapFactory.decodeStream(it) } } catch (e: Exception) { null }
    }

    fun keyOf(t: BType): String = when (t) {
        BType.SHOP -> "B_SHOP"; BType.FOOD_SHOP -> "B_FOODSHOP"; BType.WAREHOUSE -> "B_WAREHOUSE"
        BType.STATION -> "B_STATION"; BType.PORT -> "B_PORT"; BType.AIRPORT -> "B_AIRPORT"
        BType.CHICKEN_FARM -> "B_CHICKEN"; BType.DAIRY_FARM -> "B_COW"; BType.PIG_FARM -> "B_PIG"
        BType.LUMBER -> "B_LUMBER"; BType.ORE_MINE, BType.COAL_MINE -> "B_MINE"
        else -> t.output?.name ?: t.sells.firstOrNull()?.name ?: "B_SHOP"
    }

    fun keyOf(v: VType): String = when (v.net) {
        RAIL -> "B_STATION"; WATER -> "V_SHIP"; AIR -> "B_AIRPORT"
        else -> if (v == VType.CART) "V_CART" else "V_TRUCK"
    }

    /** Draws the sprite centred at (cx, cy) with the given size; returns false if missing. */
    fun draw(c: Canvas, key: String, cx: Float, cy: Float, size: Float, flip: Boolean = false): Boolean {
        val bm = get(key) ?: return false
        r.set(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2)
        if (flip) { c.save(); c.scale(-1f, 1f, cx, cy); c.drawBitmap(bm, null, r, paint); c.restore() }
        else c.drawBitmap(bm, null, r, paint)
        return true
    }
}
