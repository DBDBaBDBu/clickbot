package com.yeonta.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

object Ui {
    val PURPLE: Int = Color.parseColor("#F5A623")
    val PURPLE_DARK: Int = Color.parseColor("#F5B94D")
    val PURPLE_LIGHT: Int = Color.parseColor("#2E2E36")
    val BLACK: Int = Color.parseColor("#0E0E11")
    val WHITE: Int = Color.WHITE
    val TEXT: Int = Color.WHITE
    val BG: Int = Color.parseColor("#16161A")
    val CARD: Int = Color.parseColor("#25252C")
    val LINE: Int = Color.parseColor("#34343C")
    val SUB: Int = Color.parseColor("#C4C4CE")
    val ON_ACCENT: Int = Color.parseColor("#1F1200")
    val GRAY: Int = Color.parseColor("#C4C4CE")
    val GRAY_LIGHT: Int = Color.parseColor("#34343C")
    val GREEN: Int = Color.parseColor("#5DD39E")
    val RED: Int = Color.parseColor("#FF6B6B")

    private var fontCache: android.graphics.Typeface? = null
    fun font(c: Context): android.graphics.Typeface {
        var f = fontCache
        if (f == null) {
            f = try { c.resources.getFont(R.font.gowun_dodum) } catch (e: Exception) { android.graphics.Typeface.DEFAULT }
            fontCache = f
        }
        return f!!
    }

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density + 0.5f).toInt()

    fun rounded(c: Context, color: Int, radiusDp: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(c, radiusDp).toFloat()
        return g
    }

    fun outlined(c: Context, fill: Int, stroke: Int, radiusDp: Int): GradientDrawable {
        val g = rounded(c, fill, radiusDp)
        g.setStroke(dp(c, 1), stroke)
        return g
    }

    fun lp(c: Context, l: Int, t: Int, r: Int, b: Int): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b))
        return p
    }

    fun text(c: Context, t: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView {
        val v = TextView(c)
        v.text = t
        v.textSize = sizeSp
        v.setTextColor(color)
        v.setTypeface(font(c), android.graphics.Typeface.BOLD)
        return v
    }

    fun button(c: Context, label: String, fill: Int, textColor: Int, stroke: Int? = null): Button {
        val b = Button(c)
        b.text = label
        b.isAllCaps = false
        b.setTextColor(if (fill == PURPLE) ON_ACCENT else textColor)
        b.setTypeface(font(c), android.graphics.Typeface.BOLD)
        b.textSize = 15f
        b.stateListAnimator = null
        b.background = if (stroke != null) outlined(c, fill, stroke, 12) else rounded(c, fill, 12)
        b.minHeight = dp(c, 48)
        b.minimumHeight = dp(c, 48)
        return b
    }

    fun divider(c: Context): View {
        val v = View(c)
        v.setBackgroundColor(LINE)
        v.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1))
        return v
    }

    fun centered(c: Context): LinearLayout {
        val l = LinearLayout(c)
        l.orientation = LinearLayout.VERTICAL
        l.gravity = Gravity.CENTER_HORIZONTAL
        return l
    }
}
