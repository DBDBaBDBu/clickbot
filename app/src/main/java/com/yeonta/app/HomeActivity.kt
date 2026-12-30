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
    private val labels = arrayOf("연타", "일정", "취소 알림")
    private val tabTexts = ArrayList<TextView>()
    private val tabBars = ArrayList<View>()
    private val tabIcons = ArrayList<android.widget.ImageView>()
    private lateinit var content: FrameLayout
    private var cur = 0
    private var dialogShowing = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.BG)
        setContentView(root)

        val title = LinearLayout(this)
        title.orientation = LinearLayout.HORIZONTAL
        title.gravity = Gravity.CENTER_VERTICAL
        title.setBackgroundColor(Ui.BG)
        title.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 10))
        title.addView(Ui.text(this, "메가티켓", 20f, Ui.TEXT, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        title.addView(Ui.text(this, "ver.14", 12f, Ui.SUB))
        root.addView(title, LinearLayout.LayoutParams(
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


        val navBar = LinearLayout(this)
        navBar.orientation = LinearLayout.HORIZONTAL
        navBar.setBackgroundColor(Color.parseColor("#1D1D22"))
        val icons = intArrayOf(R.drawable.ic_nav_tap, R.drawable.ic_nav_cal, R.drawable.ic_nav_bell)
        for (i in labels.indices) {
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER
            col.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7))
            val bar = View(this)
            val iv = android.widget.ImageView(this)
            iv.setImageResource(icons[i])
            val t = Ui.text(this, labels[i], 11f, Ui.SUB)
            t.gravity = Gravity.CENTER
            t.maxLines = 1
            col.addView(bar, LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 3)))
            col.addView(iv, LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)).also { it.topMargin = Ui.dp(this, 4) })
            col.addView(t, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            col.setOnClickListener { select(i) }
            tabTexts.add(t)
            tabBars.add(bar)
            tabIcons.add(iv)
            navBar.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        root.addView(navBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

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
            tabTexts[i].setTextColor(if (on) Ui.PURPLE else Ui.SUB)
            tabIcons[i].setColorFilter(if (on) Ui.PURPLE else Ui.SUB)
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
