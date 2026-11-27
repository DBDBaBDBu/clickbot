package com.yeonta.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.view.View
import java.util.Calendar

object Art {
    private val PURPLE = Color.parseColor("#6C3BDB")
    private val PURPLE_DARK = Color.parseColor("#4A24A8")
    private val PURPLE_PALE = Color.parseColor("#E0D6FA")
    private val BLACK = Color.parseColor("#111111")

    private fun fill(color: Int): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.FILL
        p.color = color
        return p
    }

    private fun stroke(color: Int, w: Float): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.color = color
        p.strokeWidth = w
        p.strokeCap = Paint.Cap.ROUND
        return p
    }

    private fun clearPaint(): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.FILL
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        return p
    }

    fun drawClock(c: Canvas, size: Float, hour: Int, min: Int, mono: Boolean) {
        c.save()
        c.scale(size / 120f, size / 120f)
        val white = Color.WHITE
        val bell = if (mono) white else PURPLE_DARK
        c.drawCircle(26f, 20f, 13f, fill(bell))
        c.drawCircle(94f, 20f, 13f, fill(bell))
        val foot = stroke(if (mono) white else PURPLE, 4f)
        c.drawLine(34f, 104f, 26f, 116f, foot)
        c.drawLine(86f, 104f, 94f, 116f, foot)
        c.drawCircle(60f, 62f, 46f, fill(if (mono) white else PURPLE))
        if (mono) c.drawCircle(60f, 62f, 38f, clearPaint()) else c.drawCircle(60f, 62f, 38f, fill(white))
        if (!mono) {
            val tick = stroke(BLACK, 2f)
            c.drawLine(60f, 27f, 60f, 32f, tick)
            c.drawLine(95f, 62f, 90f, 62f, tick)
            c.drawLine(60f, 97f, 60f, 92f, tick)
            c.drawLine(25f, 62f, 30f, 62f, tick)
        }
        val ha = Math.toRadians(((hour % 12) * 30 + min * 0.5).toDouble())
        val ma = Math.toRadians((min * 6).toDouble())
        c.drawLine(60f, 62f, (60 + 24 * Math.sin(ha)).toFloat(), (62 - 24 * Math.cos(ha)).toFloat(),
            stroke(if (mono) white else BLACK, 3.5f))
        c.drawLine(60f, 62f, (60 + 32 * Math.sin(ma)).toFloat(), (62 - 32 * Math.cos(ma)).toFloat(),
            stroke(if (mono) white else PURPLE, 2.5f))
        c.drawCircle(60f, 62f, 3f, fill(if (mono) white else BLACK))
        c.restore()
    }

    fun drawTicket(c: Canvas, w: Float, h: Float, badge: String, mono: Boolean) {
        c.save()
        c.scale(w / 230f, h / 150f)
        val path = Path()
        path.addRect(14f, 20f, 216f, 128f, Path.Direction.CW)
        val notch = Path()
        notch.addCircle(216f, 68f, 14f, Path.Direction.CW)
        notch.addCircle(14f, 68f, 14f, Path.Direction.CW)
        path.op(notch, Path.Op.DIFFERENCE)
        c.drawPath(path, fill(if (mono) Color.WHITE else PURPLE))
        val dash = if (mono) stroke(Color.WHITE, 3f) else stroke(Color.WHITE, 2f)
        dash.pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
        if (mono) dash.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        c.drawLine(160f, 26f, 160f, 122f, dash)
        if (!mono) {
            val t1 = fill(Color.WHITE)
            t1.textSize = 13f
            c.drawText("MEGABOX", 34f, 52f, t1)
            val t2 = fill(Color.WHITE)
            t2.textSize = 30f
            t2.typeface = Typeface.DEFAULT_BOLD
            c.drawText("빵원 티켓", 34f, 86f, t2)
            val t3 = fill(PURPLE_PALE)
            t3.textSize = 13f
            c.drawText("취소표 발생", 34f, 112f, t3)
            val t4 = fill(Color.WHITE)
            t4.textAlign = Paint.Align.CENTER
            t4.typeface = Typeface.DEFAULT_BOLD
            if (badge.isNotEmpty()) {
                t4.textSize = 26f
                c.drawText(badge, 188f, 80f, t4)
                val t5 = fill(PURPLE_PALE)
                t5.textAlign = Paint.Align.CENTER
                t5.textSize = 11f
                c.drawText("남음", 188f, 100f, t5)
            } else {
                t4.textSize = 34f
                c.drawText("!", 188f, 90f, t4)
            }
        }
        c.restore()
    }

    fun largeIcon(kind: String, badge: String): Bitmap {
        val s = 192
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (kind == "clock") {
            val cal = Calendar.getInstance()
            drawClock(c, s.toFloat(), cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false)
        } else {
            val h = s * 150f / 230f
            c.translate(0f, (s - h) / 2f)
            drawTicket(c, s.toFloat(), h, badge, false)
        }
        return bmp
    }

    fun smallIcon(kind: String): Icon {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (kind == "clock") {
            drawClock(c, s.toFloat(), 10, 10, true)
        } else {
            val h = s * 150f / 230f
            c.translate(0f, (s - h) / 2f)
            drawTicket(c, s.toFloat(), h, "", true)
        }
        return Icon.createWithBitmap(bmp)
    }
}

class ArtView(c: Context, private val kind: String, private val badge: String) : View(c) {
    private val wPx = (if (kind == "clock") 170 else 240) * c.resources.displayMetrics.density
    private val hPx = (if (kind == "clock") 170 else 156) * c.resources.displayMetrics.density

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(wPx.toInt(), hPx.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (kind == "clock") {
            val cal = Calendar.getInstance()
            Art.drawClock(canvas, width.toFloat(), cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false)
        } else {
            Art.drawTicket(canvas, width.toFloat(), height.toFloat(), badge, false)
        }
    }
}
