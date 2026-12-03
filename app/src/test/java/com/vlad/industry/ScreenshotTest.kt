package com.vlad.industry

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w780dp-h360dp-land-xxhdpi")
class ScreenshotTest {
    private val out = File(System.getProperty("shotDir") ?: "build/shots").also { it.mkdirs() }

    private fun shot(v: View, name: String) {
        val w = v.rootView.width.takeIf { it > 0 } ?: 2340; val h = v.rootView.height.takeIf { it > 0 } ?: 1080
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, w, h)
        val bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bm))
        File(out, "$name.png").outputStream().use { bm.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun menu() {
        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shot(act.window.decorView.findViewById<View>(android.R.id.content).let { (it as android.view.ViewGroup).getChildAt(0) }, "01_menu")
    }

    private fun content(act: MainActivity) = (act.window.decorView.findViewById<View>(android.R.id.content) as android.view.ViewGroup).getChildAt(0)

    @Test
    fun game() {
        val act = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        act.startTutorial()
        val v = content(act) as GameView
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        shot(v, "02_tutorial")
        val w = v.world
        w.tutStep = Tutorial.steps.size
        w.money = 3_000_000
        val c = w.cities[0]
        fun put(t: BType, x: Int, y: Int) = w.findSite(t, x, y)?.let { w.place(t, it.first, it.second) }
        val farm = put(BType.FARM, c.cx + 9, c.cy); val mill = put(BType.MILL, c.cx + 6, c.cy + 5)
        val bak = put(BType.BAKERY, c.cx - 6, c.cy + 5); val shop = put(BType.FOOD_SHOP, c.cx + 1, c.cy + 1)
        for ((a, b) in listOf(farm to mill, mill to bak, bak to shop)) if (a != null && b != null) {
            if (w.findPath(a, b, ROAD) == null) w.planRoad(a, b)?.let { w.buildRoadTiles(it.first) }
            repeat(2) { w.addVehicle(VType.CART, a, b) }
        }
        repeat(360 * 10) { w.update(0.1) }
        v.centerOn(c.cx + 2f, c.cy + 2f); org.robolectric.shadows.ShadowLooper.idleMainLooper()
        shot(v, "03_year")
        repeat(360 * 40) { w.update(0.1) }
        shot(v, "04_5years")
        fun dshot(name: String) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val d = org.robolectric.shadows.ShadowDialog.getLatestDialog() ?: return
            val dv = d.window!!.decorView
            val wpx = 2340; val hpx = 1080
            dv.measure(View.MeasureSpec.makeMeasureSpec((wpx * 0.62f).toInt(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(hpx, View.MeasureSpec.AT_MOST))
            dv.layout(0, 0, dv.measuredWidth, dv.measuredHeight)
            val bm = Bitmap.createBitmap(dv.measuredWidth, dv.measuredHeight, Bitmap.Config.ARGB_8888)
            val cv = Canvas(bm); cv.drawColor(android.graphics.Color.rgb(60, 60, 60)); dv.draw(cv)
            File(out, "$name.png").outputStream().use { bm.compress(Bitmap.CompressFormat.PNG, 100, it) }
            d.dismiss()
        }
        shop?.let { act.buildingDialog(it); dshot("05_shop") }
        mill?.let { act.buildingDialog(it); dshot("06_mill") }
        act.cityDialog(c); dshot("07_city")
        act.buildMenu(); dshot("08_build")
    }
}
