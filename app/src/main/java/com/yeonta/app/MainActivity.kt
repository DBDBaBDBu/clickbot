package com.yeonta.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var permText: TextView
    private lateinit var cpsText: TextView
    private lateinit var circle1: Button
    private lateinit var circle2: Button
    private lateinit var radioInf: RadioButton
    private lateinit var radioTime: RadioButton
    private lateinit var radioCount: RadioButton
    private lateinit var timeBtn: Button
    private lateinit var countEdit: EditText
    private lateinit var launchBtn: Button

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(32), dp(20), dp(32))
        scroll.addView(root, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(scroll)

        val title = TextView(this)
        title.text = "연타"
        title.textSize = 26f
        title.setTextColor(Color.parseColor("#202124"))
        title.gravity = Gravity.CENTER
        root.addView(title, matchWrap(0, 0, 0, 16))

        root.addView(sectionLabel("권한"))
        val permBox = LinearLayout(this)
        permBox.orientation = LinearLayout.VERTICAL
        permBox.setPadding(dp(14), dp(12), dp(14), dp(12))
        permBox.background = rounded("#F1F3F4", 12)
        permText = TextView(this)
        permText.textSize = 15f
        permBox.addView(permText)
        val permBtn = Button(this)
        permBtn.text = "접근성 설정 열기"
        permBtn.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        permBox.addView(permBtn, matchWrap(0, 8, 0, 0))
        val infoBtn = Button(this)
        infoBtn.text = "앱 정보 열기 (제한된 설정 허용용)"
        infoBtn.setOnClickListener {
            val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            i.data = Uri.parse("package:" + packageName)
            startActivity(i)
        }
        permBox.addView(infoBtn, matchWrap(0, 4, 0, 0))
        root.addView(permBox, matchWrap(0, 0, 0, 16))

        root.addView(sectionLabel("초당 클릭 횟수"))
        val cpsRow = LinearLayout(this)
        cpsRow.orientation = LinearLayout.HORIZONTAL
        cpsRow.gravity = Gravity.CENTER_VERTICAL
        val minus = Button(this)
        minus.text = "−"
        val plus = Button(this)
        plus.text = "+"
        cpsText = TextView(this)
        cpsText.textSize = 22f
        cpsText.gravity = Gravity.CENTER
        cpsText.setTextColor(Color.parseColor("#202124"))
        cpsRow.addView(minus, LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT))
        cpsRow.addView(cpsText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        cpsRow.addView(plus, LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT))
        minus.setOnClickListener {
            Prefs.setCps(this, Prefs.cps(this) - 1)
            refresh()
        }
        plus.setOnClickListener {
            Prefs.setCps(this, Prefs.cps(this) + 1)
            refresh()
        }
        root.addView(cpsRow, matchWrap(0, 0, 0, 4))
        val cpsNote = TextView(this)
        cpsNote.text = "1~30회. 동그라미가 2개면 ①②를 번갈아 눌러서 전체 합이 이 횟수입니다."
        cpsNote.textSize = 12f
        cpsNote.setTextColor(Color.parseColor("#5F6368"))
        root.addView(cpsNote, matchWrap(0, 0, 0, 16))

        root.addView(sectionLabel("동그라미 개수"))
        val circleRow = LinearLayout(this)
        circleRow.orientation = LinearLayout.HORIZONTAL
        circle1 = Button(this)
        circle1.text = "1개"
        circle2 = Button(this)
        circle2.text = "2개"
        circleRow.addView(circle1, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        circleRow.addView(circle2, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        circle1.setOnClickListener {
            Prefs.setCircles(this, 1)
            refresh()
        }
        circle2.setOnClickListener {
            Prefs.setCircles(this, 2)
            refresh()
        }
        root.addView(circleRow, matchWrap(0, 0, 0, 16))

        root.addView(sectionLabel("실행 방식"))
        radioInf = RadioButton(this)
        radioInf.text = "무한 반복"
        radioInf.textSize = 16f
        radioInf.setOnClickListener {
            Prefs.setMode(this, Prefs.MODE_INFINITE)
            refresh()
        }
        root.addView(radioInf, matchWrap(0, 0, 0, 0))

        val timeRow = LinearLayout(this)
        timeRow.orientation = LinearLayout.HORIZONTAL
        timeRow.gravity = Gravity.CENTER_VERTICAL
        radioTime = RadioButton(this)
        radioTime.text = "시간 제한"
        radioTime.textSize = 16f
        radioTime.setOnClickListener {
            Prefs.setMode(this, Prefs.MODE_TIME)
            refresh()
        }
        timeBtn = Button(this)
        timeBtn.setOnClickListener { pickTime() }
        timeRow.addView(radioTime, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        timeRow.addView(timeBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(timeRow, matchWrap(0, 0, 0, 0))

        val countRow = LinearLayout(this)
        countRow.orientation = LinearLayout.HORIZONTAL
        countRow.gravity = Gravity.CENTER_VERTICAL
        radioCount = RadioButton(this)
        radioCount.text = "반복 제한 (횟수)"
        radioCount.textSize = 16f
        radioCount.setOnClickListener {
            Prefs.setMode(this, Prefs.MODE_COUNT)
            refresh()
        }
        countEdit = EditText(this)
        countEdit.inputType = InputType.TYPE_CLASS_NUMBER
        countEdit.gravity = Gravity.CENTER
        countEdit.setText(Prefs.count(this).toString())
        countEdit.setOnFocusChangeListener { _: View, hasFocus: Boolean ->
            if (hasFocus) {
                Prefs.setMode(this, Prefs.MODE_COUNT)
                refresh()
            }
        }
        countRow.addView(radioCount, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        countRow.addView(countEdit, LinearLayout.LayoutParams(dp(110), LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(countRow, matchWrap(0, 0, 0, 16))

        val keepNote = TextView(this)
        keepNote.text = "실행 중에는 화면이 꺼지지 않게 유지됩니다."
        keepNote.textSize = 13f
        keepNote.setTextColor(Color.parseColor("#188038"))
        root.addView(keepNote, matchWrap(0, 0, 0, 16))

        launchBtn = Button(this)
        launchBtn.textSize = 17f
        launchBtn.setOnClickListener { launchOverlay() }
        root.addView(launchBtn, matchWrap(0, 0, 0, 12))

        val guide = TextView(this)
        guide.text = "사용 순서\n" +
            "1. 위 [동그라미 띄우기]를 누릅니다.\n" +
            "2. 누를 앱 화면으로 이동합니다.\n" +
            "3. 동그라미 ①②를 손가락으로 끌어 누를 버튼 위에 올려 둡니다.\n" +
            "4. 아래 바의 [실행]을 누르면 자동으로 누르기 시작합니다.\n" +
            "5. 멈추려면 [중지], 동그라미를 없애려면 [닫기]를 누릅니다.\n" +
            "아래 바는 위쪽 글자(초당 …회)를 끌면 위치를 옮길 수 있습니다."
        guide.textSize = 13f
        guide.setTextColor(Color.parseColor("#5F6368"))
        root.addView(guide, matchWrap(0, 0, 0, 12))

        val ver = TextView(this)
        ver.text = "연타 ver.01"
        ver.textSize = 12f
        ver.gravity = Gravity.CENTER
        ver.setTextColor(Color.parseColor("#9AA0A6"))
        root.addView(ver, matchWrap(0, 8, 0, 0))
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onPause() {
        saveCount()
        super.onPause()
    }

    private fun saveCount() {
        val t = countEdit.text.toString().trim()
        val n = t.toIntOrNull()
        if (n != null && n > 0) Prefs.setCount(this, n)
    }

    private fun refresh() {
        val on = YeontaService.instance != null
        permText.text = if (on) "접근성 서비스: 켜짐" else "접근성 서비스: 꺼짐 (아래 버튼으로 [연타]를 켜 주세요)"
        permText.setTextColor(Color.parseColor(if (on) "#188038" else "#D93025"))

        cpsText.text = Prefs.cps(this).toString() + "회 / 초"

        val c = Prefs.circles(this)
        styleToggle(circle1, c == 1)
        styleToggle(circle2, c == 2)

        val mode = Prefs.mode(this)
        radioInf.isChecked = mode == Prefs.MODE_INFINITE
        radioTime.isChecked = mode == Prefs.MODE_TIME
        radioCount.isChecked = mode == Prefs.MODE_COUNT
        timeBtn.text = Prefs.formatTime(Prefs.timeSec(this))

        launchBtn.text = if (YeontaService.instance?.isShowing == true) "동그라미 다시 띄우기" else "동그라미 띄우기"
    }

    private fun launchOverlay() {
        saveCount()
        val s = YeontaService.instance
        if (s == null) {
            Toast.makeText(this, "먼저 접근성에서 [연타]를 켜 주세요.", Toast.LENGTH_LONG).show()
            return
        }
        s.showOverlay()
        moveTaskToBack(true)
    }

    private fun pickTime() {
        val total = Prefs.timeSec(this)
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        row.setPadding(dp(8), dp(16), dp(8), dp(8))

        val h = NumberPicker(this)
        h.minValue = 0
        h.maxValue = 23
        h.value = total / 3600
        val m = NumberPicker(this)
        m.minValue = 0
        m.maxValue = 59
        m.value = (total % 3600) / 60
        val s = NumberPicker(this)
        s.minValue = 0
        s.maxValue = 59
        s.value = total % 60

        row.addView(h)
        row.addView(unitLabel("시"))
        row.addView(m)
        row.addView(unitLabel("분"))
        row.addView(s)
        row.addView(unitLabel("초"))

        AlertDialog.Builder(this)
            .setTitle("시간 제한")
            .setView(row)
            .setPositiveButton("저장") { _, _ ->
                var t = h.value * 3600 + m.value * 60 + s.value
                if (t < 1) t = 1
                Prefs.setTimeSec(this, t)
                Prefs.setMode(this, Prefs.MODE_TIME)
                refresh()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun unitLabel(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 15f
        v.setPadding(dp(4), 0, dp(10), 0)
        return v
    }

    private fun sectionLabel(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 13f
        v.setTextColor(Color.parseColor("#5F6368"))
        v.setPadding(0, 0, 0, dp(6))
        return v
    }

    private fun styleToggle(b: Button, on: Boolean) {
        b.background = rounded(if (on) "#D2E3FC" else "#F1F3F4", 8)
        b.setTextColor(Color.parseColor(if (on) "#174EA6" else "#5F6368"))
    }

    private fun rounded(color: String, radiusDp: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(Color.parseColor(color))
        g.cornerRadius = dp(radiusDp).toFloat()
        return g
    }

    private fun matchWrap(l: Int, t: Int, r: Int, b: Int): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins(dp(l), dp(t), dp(r), dp(b))
        return lp
    }
}
