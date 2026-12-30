package com.yeonta.app

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.Toast

class AlarmActivity : Activity() {

    private var stopReceiver: BroadcastReceiver? = null

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val k = event.keyCode
        if (event.action == android.view.KeyEvent.ACTION_DOWN &&
            (k == android.view.KeyEvent.KEYCODE_VOLUME_UP || k == android.view.KeyEvent.KEYCODE_VOLUME_DOWN)) {
            AlarmController.stopAll(this)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (intent.getBooleanExtra("open", false)) {
            openMegabox()
            return
        }
        listenForStop()
        build()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open", false)) openMegabox()
    }

    override fun onDestroy() {
        try {
            stopReceiver?.let { unregisterReceiver(it) }
        } catch (e: Exception) {
        }
        stopReceiver = null
        super.onDestroy()
    }

    private fun listenForStop() {
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                finish()
            }
        }
        val f = IntentFilter(AlarmController.ACTION_STOPPED)
        try {
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED)
            else registerReceiver(r, f)
            stopReceiver = r
        } catch (e: Exception) {
        }
    }

    private fun build() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.setBackgroundColor(Color.parseColor("#0E0E11"))
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 56), Ui.dp(this, 24), Ui.dp(this, 32))

        val kind = Prefs.getString(this, "alarmKind").ifEmpty { "clock" }
        root.addView(ArtView(this, kind, Prefs.getString(this, "alarmBadge")))

        val head = Ui.text(this, Prefs.getString(this, "alarmHead").ifEmpty { "빵원 알람" }, 28f, Ui.WHITE, true)
        head.gravity = Gravity.CENTER
        root.addView(head, Ui.lp(this, 0, 24, 0, 0))

        val title = Ui.text(this, Prefs.getString(this, "alarmTitle"), 20f, Ui.WHITE)
        title.gravity = Gravity.CENTER
        root.addView(title, Ui.lp(this, 0, 12, 0, 0))

        val detail = Ui.text(this, Prefs.getString(this, "alarmDetail"), 16f, Ui.SUB)
        detail.gravity = Gravity.CENTER
        root.addView(detail, Ui.lp(this, 0, 6, 0, 0))

        val spacer = android.view.View(this)
        root.addView(spacer, LinearLayout.LayoutParams(0, 0, 1f))

        val open = Ui.button(this, "메가박스 앱 열기", Ui.PURPLE, Ui.ON_ACCENT)
        open.setOnClickListener { openMegabox() }
        root.addView(open, Ui.lp(this, 0, 0, 0, 12))

        val stop = Ui.button(this, "알람 끄기", Ui.CARD, Ui.WHITE, Ui.PURPLE)
        stop.setOnClickListener {
            AlarmController.stopAll(this)
            finish()
        }
        root.addView(stop, Ui.lp(this, 0, 0, 0, 12))

        val note = Ui.text(this, "소리 없이 진동만 울립니다\n소리 줄이기·키우기 버튼을 눌러도 꺼집니다", 12f, Ui.SUB)
        note.gravity = Gravity.CENTER
        root.addView(note, Ui.lp(this, 0, 4, 0, 0))

        setContentView(root)
    }

    private fun openMegabox() {
        AlarmController.stopAll(this)
        val i = AlarmController.megaboxIntent(this)
        if (i != null) {
            startActivity(i)
        } else {
            Toast.makeText(this, "메가박스 앱을 찾지 못했습니다. 직접 열어 주세요.", Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
