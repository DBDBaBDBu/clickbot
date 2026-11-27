package com.yeonta.app

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast

class AlarmActivity : Activity() {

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
        build()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open", false)) openMegabox()
    }

    private fun build() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.setBackgroundColor(Ui.BLACK)
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 56), Ui.dp(this, 24), Ui.dp(this, 32))

        val logo = ImageView(this)
        logo.setImageResource(R.drawable.logo)
        root.addView(logo, LinearLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 120)))

        val head = Ui.text(this, Prefs.getString(this, "alarmHead").ifEmpty { "빵원 풀렸어요" }, 30f, Ui.WHITE, true)
        head.gravity = Gravity.CENTER
        root.addView(head, Ui.lp(this, 0, 24, 0, 0))

        val title = Ui.text(this, Prefs.getString(this, "alarmTitle"), 20f, Ui.WHITE)
        title.gravity = Gravity.CENTER
        root.addView(title, Ui.lp(this, 0, 12, 0, 0))

        val detail = Ui.text(this, Prefs.getString(this, "alarmDetail"), 16f, Ui.PURPLE_LIGHT)
        detail.gravity = Gravity.CENTER
        root.addView(detail, Ui.lp(this, 0, 6, 0, 0))

        val spacer = android.view.View(this)
        root.addView(spacer, LinearLayout.LayoutParams(0, 0, 1f))

        val open = Ui.button(this, "메가박스 앱 열기", Ui.PURPLE, Ui.WHITE)
        open.setOnClickListener { openMegabox() }
        root.addView(open, Ui.lp(this, 0, 0, 0, 12))

        val stop = Ui.button(this, "알람 끄기", Ui.BLACK, Ui.WHITE, Ui.WHITE)
        stop.setOnClickListener {
            AlarmController.stopAll(this)
            finish()
        }
        root.addView(stop, Ui.lp(this, 0, 0, 0, 12))

        val note = Ui.text(this, if (Prefs.getString(this, "alarmSticky") == "1") "소리와 진동은 [알람 끄기]를 누를 때까지 계속됩니다" else "소리와 진동은 끌 때까지 계속됩니다 (최대 3분)", 12f, Ui.PURPLE_LIGHT)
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
