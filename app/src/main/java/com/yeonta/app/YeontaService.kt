package com.yeonta.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView

class YeontaService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: YeontaService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager

    private val circleViews = ArrayList<CircleView>()
    private val circleParams = ArrayList<WindowManager.LayoutParams>()

    private var barView: LinearLayout? = null
    private var barParams: WindowManager.LayoutParams? = null
    private var statusText: TextView? = null
    private var runButton: TextView? = null
    private var stopButton: TextView? = null

    private var running = false
    private var tapIndex = 0
    private var tapCount = 0
    private var startedAt = 0L
    private var intervalMs = 100L
    private var limitMode = Prefs.MODE_INFINITE
    private var limitTimeMs = 0L
    private var limitCount = 0
    private var wakeLock: PowerManager.WakeLock? = null

    val isShowing: Boolean get() = barView != null

    val booker: AutoBooker by lazy { AutoBooker(this) }

    fun book(eventNo: String?, launch: Boolean) {
        Handler(Looper.getMainLooper()).post { booker.start(eventNo, launch) }
    }

    fun onPowerButton() {
        booker.onPowerButton()
    }

    fun tap(x: Float, y: Float) {
        val path = Path()
        path.moveTo(x, y)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 40L)).build()
        dispatchGesture(g, null, null)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onInterrupt() {
        stopRun()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        hideOverlay()
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        hideOverlay()
        instance = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    fun showOverlay() {
        if (barView != null) hideOverlay()
        val count = Prefs.circles(this)
        val dm = resources.displayMetrics
        val size = dp(56)

        for (i in 0 until count) {
            val defX = dm.widthPixels / 2 - size / 2 + (if (i == 0) -dp(50) else dp(50))
            val defY = dm.heightPixels / 2 - size / 2 + i * dp(90)
            val cv = CircleView(this, (i + 1).toString(), i)
            val lp = WindowManager.LayoutParams(
                size, size,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.TOP or Gravity.START
            lp.x = Prefs.circleX(this, i, defX).coerceIn(0, maxOf(0, dm.widthPixels - size))
            lp.y = Prefs.circleY(this, i, defY).coerceIn(0, maxOf(0, dm.heightPixels - size))
            attachDrag(cv, lp, i)
            wm.addView(cv, lp)
            circleViews.add(cv)
            circleParams.add(lp)
        }

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.VERTICAL
        bar.setPadding(dp(14), dp(8), dp(14), dp(8))
        val bg = GradientDrawable()
        bg.setColor(Color.parseColor("#E6202124"))
        bg.cornerRadius = dp(22).toFloat()
        bar.background = bg

        val status = TextView(this)
        status.text = Prefs.describe(this)
        status.setTextColor(Color.WHITE)
        status.textSize = 12f
        status.gravity = Gravity.CENTER
        statusText = status
        bar.addView(status, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        val run = makeBarButton("실행", "#3DDC84")
        val stop = makeBarButton("중지", "#FF6B6B")
        val close = makeBarButton("닫기", "#CCCCCC")
        runButton = run
        stopButton = stop
        row.addView(run)
        row.addView(stop)
        row.addView(close)
        bar.addView(row, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        run.setOnClickListener { startRun() }
        stop.setOnClickListener { stopRun() }
        close.setOnClickListener { hideOverlay() }

        val blp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        blp.gravity = Gravity.TOP or Gravity.START
        blp.x = Prefs.circleX(this, 9, dm.widthPixels / 2 - dp(120)).coerceIn(0, maxOf(0, dm.widthPixels - dp(240)))
        blp.y = Prefs.circleY(this, 9, dm.heightPixels - dp(200)).coerceIn(0, maxOf(0, dm.heightPixels - dp(100)))
        attachBarDrag(status, bar, blp)
        wm.addView(bar, blp)
        barView = bar
        barParams = blp
        refreshButtons()
    }

    fun hideOverlay() {
        stopRun()
        for (v in circleViews) {
            try { wm.removeView(v) } catch (e: Exception) { }
        }
        circleViews.clear()
        circleParams.clear()
        val b = barView
        if (b != null) {
            try { wm.removeView(b) } catch (e: Exception) { }
        }
        barView = null
        barParams = null
        statusText = null
        runButton = null
        stopButton = null
    }

    private fun makeBarButton(label: String, color: String): TextView {
        val t = TextView(this)
        t.text = label
        t.textSize = 15f
        t.setTypeface(null, Typeface.BOLD)
        t.setTextColor(Color.parseColor(color))
        t.gravity = Gravity.CENTER
        t.setPadding(dp(16), dp(8), dp(16), dp(8))
        return t
    }

    private fun attachDrag(v: View, lp: WindowManager.LayoutParams, index: Int) {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        v.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startX = lp.x
                    startY = lp.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (e.rawX - downX).toInt()
                    lp.y = startY + (e.rawY - downY).toInt()
                    try { wm.updateViewLayout(v, lp) } catch (ex: Exception) { }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    Prefs.setCirclePos(this, index, lp.x, lp.y)
                    true
                }
                else -> true
            }
        }
    }

    private fun attachBarDrag(handle: View, bar: View, lp: WindowManager.LayoutParams) {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        handle.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startX = lp.x
                    startY = lp.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (e.rawX - downX).toInt()
                    lp.y = startY + (e.rawY - downY).toInt()
                    try { wm.updateViewLayout(bar, lp) } catch (ex: Exception) { }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    Prefs.setCirclePos(this, 9, lp.x, lp.y)
                    true
                }
                else -> true
            }
        }
    }

    private fun setCirclesTouchable(touchable: Boolean) {
        for (i in circleViews.indices) {
            val lp = circleParams[i]
            lp.flags = if (touchable) {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            }
            circleViews[i].running = !touchable
            circleViews[i].invalidate()
            try { wm.updateViewLayout(circleViews[i], lp) } catch (e: Exception) { }
        }
    }

    private fun setKeepScreenOn(on: Boolean) {
        val lp = barParams
        val b = barView
        if (lp != null && b != null) {
            val base = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            lp.flags = if (on) base or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else base
            try { wm.updateViewLayout(b, lp) } catch (e: Exception) { }
        }
        try {
            if (on) {
                if (wakeLock == null) {
                    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                    @Suppress("DEPRECATION")
                    wakeLock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK, "yeonta:run")
                }
                val wl = wakeLock
                if (wl != null && !wl.isHeld) wl.acquire(60L * 60L * 1000L)
            } else {
                val wl = wakeLock
                if (wl != null && wl.isHeld) wl.release()
            }
        } catch (e: Exception) { }
    }

    private fun refreshButtons() {
        runButton?.alpha = if (running) 0.35f else 1f
        stopButton?.alpha = if (running) 1f else 0.35f
    }

    private fun startRun(auto: Boolean = false) {
        if (running || circleViews.isEmpty()) return
        val cps = Prefs.cps(this)
        intervalMs = maxOf(1L, 1000L / cps)
        limitMode = Prefs.mode(this)
        limitTimeMs = Prefs.timeSec(this) * 1000L
        limitCount = Prefs.count(this)
        if (auto && limitMode == Prefs.MODE_INFINITE) {
            limitMode = Prefs.MODE_TIME
            limitTimeMs = 60000L
        }
        tapIndex = 0
        tapCount = 0
        startedAt = SystemClock.uptimeMillis()
        running = true
        setCirclesTouchable(false)
        setKeepScreenOn(true)
        refreshButtons()
        statusText?.text = "실행 중 · 0회"
        handler.postDelayed({ tick() }, 300L)
    }

    fun stopRun() {
        val was = running
        running = false
        handler.removeCallbacksAndMessages(null)
        if (circleViews.isNotEmpty()) setCirclesTouchable(true)
        setKeepScreenOn(false)
        refreshButtons()
        if (was) statusText?.text = "중지됨 · 총 " + tapCount + "회"
    }

    private fun tick() {
        if (!running) return
        if (limitMode == Prefs.MODE_COUNT && tapCount >= limitCount) {
            stopRun()
            return
        }
        if (limitMode == Prefs.MODE_TIME && SystemClock.uptimeMillis() - startedAt >= limitTimeMs) {
            stopRun()
            return
        }
        val view = circleViews[tapIndex % circleViews.size]
        tapIndex++
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val x = loc[0] + view.width / 2f
        val y = loc[1] + view.height / 2f

        val path = Path()
        path.moveTo(x, y)
        val stroke = GestureDescription.StrokeDescription(path, 0L, 10L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val t0 = SystemClock.uptimeMillis()
        tapCount++
        if (tapCount % 5 == 0) statusText?.text = "실행 중 · " + tapCount + "회"

        val cb = object : GestureResultCallback() {
            override fun onCompleted(g: GestureDescription?) {
                scheduleNext(t0)
            }

            override fun onCancelled(g: GestureDescription?) {
                scheduleNext(t0)
            }
        }
        val ok = dispatchGesture(gesture, cb, handler)
        if (!ok) scheduleNext(t0)
    }

    private fun scheduleNext(t0: Long) {
        if (!running) return
        val elapsed = SystemClock.uptimeMillis() - t0
        val wait = maxOf(0L, intervalMs - elapsed)
        handler.postDelayed({ tick() }, wait)
    }

    class CircleView(context: Context, private val label: String, private val index: Int) : View(context) {
        var running = false
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG)
        private val text = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            ring.style = Paint.Style.STROKE
            ring.strokeWidth = 4f * resources.displayMetrics.density
            text.color = Color.WHITE
            text.textAlign = Paint.Align.CENTER
            text.typeface = Typeface.DEFAULT_BOLD
            text.textSize = 20f * resources.displayMetrics.density
        }

        override fun onDraw(canvas: Canvas) {
            val base = if (index == 0) Color.parseColor("#6C3BDB") else Color.parseColor("#111111")
            fill.color = base
            fill.alpha = if (running) 60 else 150
            ring.color = base
            ring.alpha = if (running) 120 else 255
            val cx = width / 2f
            val cy = height / 2f
            val r = minOf(width, height) / 2f - ring.strokeWidth
            canvas.drawCircle(cx, cy, r, fill)
            canvas.drawCircle(cx, cy, r, ring)
            if (!running) {
                val ty = cy - (text.descent() + text.ascent()) / 2f
                canvas.drawText(label, cx, ty, text)
            }
        }
    }
}
