package com.vlad.industry

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Small UI kit for in-game windows: dark panel, icon header, cards, icon rows, bars, steppers, buttons. */
object Ui {
    val BG = Color.rgb(28, 32, 42)
    val CARD = Color.rgb(40, 46, 60)
    val TEXT = Color.rgb(236, 238, 242)
    val DIM = Color.rgb(150, 158, 175)
    val ACCENT = Color.rgb(255, 196, 64)
    val GOOD = Color.rgb(110, 210, 120)
    val BAD = Color.rgb(240, 110, 100)

    fun round(color: Int, r: Float, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = r; if (stroke != 0) setStroke(2, stroke)
    }

    /** Pixel sprite as an ImageView (nearest-neighbour), or an emoji fallback. */
    fun icon(a: Activity, key: String?, emoji: String, sizeDp: Int): View {
        val d = a.resources.displayMetrics.density
        val bm = key?.let { Sprites.get(it) }
        return if (bm != null) ImageView(a).apply {
            setImageDrawable(BitmapDrawable(a.resources, bm).apply { isFilterBitmap = false })
            layoutParams = LinearLayout.LayoutParams((sizeDp * d).toInt(), (sizeDp * d).toInt())
        } else TextView(a).apply {
            text = emoji; textSize = sizeDp * 0.62f; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams((sizeDp * d).toInt(), (sizeDp * d).toInt())
        }
    }
}

class Panel(private val a: MainActivity, title: String, sprite: String? = null, emoji: String = "", subtitle: String? = null) {
    private val d = a.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    val dialog = Dialog(a)
    private val root = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; background = Ui.round(Ui.BG, 18 * d, Color.rgb(70, 78, 96)); setPadding(dp(14), dp(12), dp(14), dp(12)) }
    private val body = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val footer = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END }
    private var card: LinearLayout? = null
    var onClose: (() -> Unit)? = null

    init {
        val head = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        if (sprite != null || emoji.isNotEmpty()) head.addView(Ui.icon(a, sprite, emoji, 40).also { (it.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(10) })
        val tt = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        tt.addView(TextView(a).apply { text = title; textSize = 19f; setTextColor(Ui.TEXT); typeface = Typeface.DEFAULT_BOLD })
        if (subtitle != null) tt.addView(TextView(a).apply { text = subtitle; textSize = 13f; setTextColor(Ui.DIM) })
        head.addView(tt, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(TextView(a).apply {
            text = "✕"; textSize = 20f; setTextColor(Ui.DIM); setPadding(dp(12), dp(4), dp(4), dp(4))
            setOnClickListener { dialog.dismiss() }
        })
        root.addView(head)
        val maxH = (a.resources.displayMetrics.heightPixels * 0.94f).toInt() - dp(130)
        val sv = object : ScrollView(a) {
            override fun onMeasure(w: Int, h: Int) = super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(maxH, View.MeasureSpec.AT_MOST))
        }.apply { isVerticalScrollBarEnabled = false }
        sv.addView(body)
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        root.addView(footer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
    }

    /** Starts a new card (grouped block) with an optional caption. */
    fun section(caption: String? = null): Panel {
        if (caption != null) body.addView(TextView(a).apply {
            text = caption.uppercase(); textSize = 11f; setTextColor(Ui.ACCENT); letterSpacing = 0.08f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(10), 0, dp(4))
        })
        card = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; background = Ui.round(Ui.CARD, 12 * d); setPadding(dp(10), dp(6), dp(10), dp(6)) }
        body.addView(card)
        return this
    }

    private fun target(): LinearLayout = card ?: run { section(); card!! }

    fun text(s: String, color: Int = Ui.DIM, size: Float = 13f): Panel {
        target().addView(TextView(a).apply { text = s; textSize = size; setTextColor(color); setPadding(0, dp(3), 0, dp(3)) }); return this
    }

    /** Icon · label (+ small sub-line) · value on the right. */
    fun row(sprite: String?, emoji: String, label: String, value: String = "", sub: String? = null, valueColor: Int = Ui.TEXT, onClick: (() -> Unit)? = null): Panel {
        val r = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(5), 0, dp(5)) }
        if (sprite != null || emoji.isNotEmpty()) r.addView(Ui.icon(a, sprite, emoji, 26).also { (it.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(10) })
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(a).apply { text = label; textSize = 15f; setTextColor(Ui.TEXT) })
        if (sub != null) col.addView(TextView(a).apply { text = sub; textSize = 12f; setTextColor(Ui.DIM) })
        r.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (value.isNotEmpty()) r.addView(TextView(a).apply { text = value; textSize = 15f; setTextColor(valueColor); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.END })
        if (onClick != null) { r.background = Ui.round(Color.TRANSPARENT, 8 * d); r.isClickable = true
            r.setOnClickListener { dialog.dismiss(); onClick() }
            r.addView(TextView(a).apply { text = "  ›"; textSize = 20f; setTextColor(Ui.DIM) }) }
        target().addView(r); return this
    }

    /** Label with a fill bar (e.g. stock 34/60). */
    fun bar(label: String, cur: Int, max: Int, color: Int = Ui.ACCENT): Panel {
        val r = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(3), 0, dp(5)) }
        val top = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL }
        top.addView(TextView(a).apply { text = label; textSize = 13f; setTextColor(Ui.TEXT) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(TextView(a).apply { text = "$cur / $max"; textSize = 13f; setTextColor(Ui.DIM) })
        r.addView(top)
        val track = FrameLayout(a).apply { background = Ui.round(Color.rgb(24, 27, 36), 4 * d) }
        val fill = View(a).apply { background = Ui.round(color, 4 * d) }
        track.addView(fill, FrameLayout.LayoutParams(0, dp(6)))
        track.post { fill.layoutParams = FrameLayout.LayoutParams((track.width * (cur.toFloat() / max.coerceAtLeast(1)).coerceIn(0f, 1f)).toInt(), dp(6)) }
        r.addView(track, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).apply { topMargin = dp(3) })
        target().addView(r); return this
    }

    /** Row with − value + controls that update in place. */
    fun stepper(sprite: String?, emoji: String, label: String, sub: () -> String, value: () -> String, minus: () -> Unit, plus: () -> Unit): Panel {
        val r = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(5), 0, dp(5)) }
        r.addView(Ui.icon(a, sprite, emoji, 26).also { (it.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(10) })
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(a).apply { text = label; textSize = 15f; setTextColor(Ui.TEXT) })
        val subV = TextView(a).apply { text = sub(); textSize = 12f; setTextColor(Ui.DIM) }
        col.addView(subV)
        r.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val v = TextView(a).apply { text = value(); textSize = 15f; setTextColor(Ui.ACCENT); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; minWidth = dp(92) }
        fun btn(s: String, f: () -> Unit) = TextView(a).apply {
            text = s; textSize = 20f; setTextColor(Ui.TEXT); gravity = Gravity.CENTER; background = Ui.round(Color.rgb(60, 68, 88), 10 * d)
            setOnClickListener { f(); v.text = value(); subV.text = sub() }
        }
        r.addView(btn("−", minus), LinearLayout.LayoutParams(dp(40), dp(36)))
        r.addView(v)
        r.addView(btn("+", plus), LinearLayout.LayoutParams(dp(40), dp(36)))
        target().addView(r); return this
    }

    fun button(label: String, primary: Boolean = false, danger: Boolean = false, onClick: () -> Unit): Panel {
        footer.addView(TextView(a).apply {
            text = label; textSize = 14f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (primary) Color.rgb(30, 30, 30) else if (danger) Ui.BAD else Ui.TEXT)
            background = Ui.round(if (primary) Ui.ACCENT else Color.rgb(52, 60, 78), 12 * d)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { dialog.dismiss(); onClick() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(8) })
        return this
    }

    fun show() {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(root)
        dialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val dm = a.resources.displayMetrics
            w.setLayout((dm.widthPixels * 0.62f).toInt().coerceAtLeast(dp(340)).coerceAtMost(dm.widthPixels - dp(24)), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        if (footer.childCount == 0) footer.visibility = View.GONE
        a.panelShown(dialog) { onClose?.invoke() }
        dialog.show()
    }
}
