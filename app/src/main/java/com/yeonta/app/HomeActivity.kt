package com.yeonta.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class HomeActivity : Activity() {

    private lateinit var tapScreen: TapScreen
    private lateinit var scheduleScreen: ScheduleScreen
    private lateinit var cancelScreen: CancelScreen
    private lateinit var screens: Array<Screen>
    private val labels = arrayOf("연타", "빵원 일정 알람", "빵원 취소 알림")
    private val tabTexts = ArrayList<TextView>()
    private val tabBars = ArrayList<View>()
    private lateinit var content: FrameLayout
    private var cur = 0
    private var dialogShowing = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.WHITE)
        setContentView(root)

        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.setBackgroundColor(Ui.BLACK)
        val title = LinearLayout(this)
        title.orientation = LinearLayout.HORIZONTAL
        title.gravity = Gravity.CENTER_VERTICAL
        title.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 4))
        title.addView(Ui.text(this, "연타", 20f, Ui.WHITE, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        title.addView(Ui.text(this, "ver.12", 12f, Color.parseColor("#BDB3E8")))
        header.addView(title)

        val tabRow = LinearLayout(this)
        tabRow.orientation = LinearLayout.HORIZONTAL
        for (i in labels.indices) {
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            val t = Ui.text(this, labels[i], 14f, Color.parseColor("#BDB3E8"))
            t.gravity = Gravity.CENTER
            t.maxLines = 1
            t.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 10))
            val bar = View(this)
            col.addView(t, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            col.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 3)))
            col.setOnClickListener { select(i) }
            tabTexts.add(t)
            tabBars.add(bar)
            tabRow.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        header.addView(tabRow)
        root.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        tapScreen = TapScreen(this)
        scheduleScreen = ScheduleScreen(this)
        cancelScreen = CancelScreen(this)
        screens = arrayOf(tapScreen, scheduleScreen, cancelScreen)
        for (s in screens) {
            content.addView(s.view(), FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        val fromIntent = intent.getIntExtra("tab", -1)
        val saved = Prefs.getString(this, "tab").toIntOrNull() ?: 0
        cur = if (fromIntent in 0..2) fromIntent else if (saved in 0..2) saved else 0
        applyTab()

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val t = intent.getIntExtra("tab", -1)
        if (t in 0..2) select(t)
    }

    override fun onResume() {
        super.onResume()
        try {
            OpenAlarm.rescheduleAll(this)
        } catch (e: Exception) {
        }
        screens[cur].onShow()
    }

    override fun onPause() {
        screens[cur].onHide()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) handler.postDelayed({ checkClipboard() }, 300)
    }

    private fun select(i: Int) {
        if (i == cur) return
        screens[cur].onHide()
        cur = i
        applyTab()
        Prefs.putString(this, "tab", i.toString())
        screens[cur].onShow()
    }

    private fun applyTab() {
        for (i in screens.indices) {
            screens[i].view().visibility = if (i == cur) View.VISIBLE else View.GONE
            val on = i == cur
            tabTexts[i].setTextColor(if (on) Ui.WHITE else Color.parseColor("#BDB3E8"))
            tabTexts[i].setTypeface(null, if (on) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            tabBars[i].setBackgroundColor(if (on) Ui.PURPLE else Color.TRANSPARENT)
        }
    }

    private fun checkClipboard() {
        if (dialogShowing || isFinishing) return
        val no = LinkUtil.clipEventNo(this) ?: return
        if (no == Prefs.getString(this, "lastPrompt")) return
        val inSched = ScheduleStore.list(this).any { it.eventNo == no }
        val inCancel = EventStore.list(this).any { it.eventNo == no }
        val msg = "복사해 둔 링크에서 찾았어요.\n이벤트 번호: " + no
        val b = AlertDialog.Builder(this)
            .setTitle("이 이벤트를 등록할까요?")
            .setMessage(msg)
            .setOnDismissListener { dialogShowing = false }
        when (cur) {
            1 -> {
                if (inSched) return
                b.setPositiveButton("등록") { _, _ -> scheduleScreen.addByNo(no) }
                b.setNegativeButton("취소", null)
            }
            2 -> {
                if (inCancel) return
                b.setPositiveButton("등록") { _, _ -> cancelScreen.addByNo(no) }
                b.setNegativeButton("취소", null)
            }
            else -> {
                if (inSched && inCancel) return
                b.setPositiveButton("일정 알람 등록") { _, _ ->
                    select(1)
                    scheduleScreen.addByNo(no)
                }
                b.setNegativeButton("취소 알림 등록") { _, _ ->
                    select(2)
                    cancelScreen.addByNo(no)
                }
                b.setNeutralButton("닫기", null)
            }
        }
        Prefs.putString(this, "lastPrompt", no)
        dialogShowing = true
        b.show()
    }
}
