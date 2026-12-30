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
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class TapScreen(private val act: Activity) : Screen {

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

    private fun dp(v: Int): Int = (v * act.resources.displayMetrics.density + 0.5f).toInt()

    private val rootView: View = build()

    override fun view(): View = rootView

    private fun build(): View {

        val scroll = ScrollView(act)
        val root = LinearLayout(act)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(24), dp(20), dp(32))
        scroll.addView(root, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        root.addView(sectionLabel("권한"))
        val permBox = LinearLayout(act)
        permBox.orientation = LinearLayout.VERTICAL
        permBox.setPadding(dp(14), dp(12), dp(14), dp(12))
        permBox.background = rounded("#25252C", 12)
        permText = TextView(act)
        permText.textSize = 15f
        permBox.addView(permText)
        val permBtn = Button(act)
        permBtn.text = "접근성 설정 열기"
        permBtn.setOnClickListener {
            act.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        permBox.addView(permBtn, matchWrap(0, 8, 0, 0))
        val infoBtn = Button(act)
        infoBtn.text = "앱 정보 열기 (제한된 설정 허용용)"
        infoBtn.setOnClickListener {
            val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            i.data = Uri.parse("package:" + act.packageName)
            act.startActivity(i)
        }
        permBox.addView(infoBtn, matchWrap(0, 4, 0, 0))
        root.addView(permBox, matchWrap(0, 0, 0, 16))

        root.addView(sectionLabel("초당 클릭 횟수"))
        val cpsRow = LinearLayout(act)
        cpsRow.orientation = LinearLayout.HORIZONTAL
        cpsRow.gravity = Gravity.CENTER_VERTICAL
        val minus = Button(act)
        minus.text = "−"
        val plus = Button(act)
        plus.text = "+"
        cpsText = TextView(act)
        cpsText.textSize = 22f
        cpsText.gravity = Gravity.CENTER
        cpsText.setTextColor(Ui.TEXT)
        cpsRow.addView(minus, LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT))
        cpsRow.addView(cpsText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        cpsRow.addView(plus, LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT))
        minus.setOnClickListener {
            Prefs.setCps(act, Prefs.cps(act) - 1)
            refresh()
        }
        plus.setOnClickListener {
            Prefs.setCps(act, Prefs.cps(act) + 1)
            refresh()
        }
        root.addView(cpsRow, matchWrap(0, 0, 0, 4))
        val cpsNote = TextView(act)
        cpsNote.text = "1~30회. 동그라미가 2개면 ①②를 번갈아 눌러서 전체 합이 이 횟수입니다."
        cpsNote.textSize = 12f
        cpsNote.setTextColor(Color.parseColor("#C4C4CE"))
        root.addView(cpsNote, matchWrap(0, 0, 0, 16))

        root.addView(sectionLabel("동그라미 개수"))
        val circleRow = LinearLayout(act)
        circleRow.orientation = LinearLayout.HORIZONTAL
        circle1 = Button(act)
        circle1.text = "1개"
        circle2 = Button(act)
        circle2.text = "2개"
        circleRow.addView(circle1, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        circleRow.addView(circle2, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        circle1.setOnClickListener {
            Prefs.setCircles(act, 1)
            refresh()
        }
        circle2.setOnClickListener {
            Prefs.setCircles(act, 2)
            refresh()
        }
        root.addView(circleRow, matchWrap(0, 0, 0, 16))

        root.addView(sectionLabel("실행 방식"))
        radioInf = RadioButton(act)
        radioInf.text = "무한 반복"
        radioInf.textSize = 16f
        radioInf.setOnClickListener {
            Prefs.setMode(act, Prefs.MODE_INFINITE)
            refresh()
        }
        root.addView(radioInf, matchWrap(0, 0, 0, 0))

        val timeRow = LinearLayout(act)
        timeRow.orientation = LinearLayout.HORIZONTAL
        timeRow.gravity = Gravity.CENTER_VERTICAL
        radioTime = RadioButton(act)
        radioTime.text = "시간 제한"
        radioTime.textSize = 16f
        radioTime.setOnClickListener {
            Prefs.setMode(act, Prefs.MODE_TIME)
            refresh()
        }
        timeBtn = Button(act)
        timeBtn.setOnClickListener { pickTime() }
        timeRow.addView(radioTime, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        timeRow.addView(timeBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(timeRow, matchWrap(0, 0, 0, 0))

        val countRow = LinearLayout(act)
        countRow.orientation = LinearLayout.HORIZONTAL
        countRow.gravity = Gravity.CENTER_VERTICAL
        radioCount = RadioButton(act)
        radioCount.text = "반복 제한 (횟수)"
        radioCount.textSize = 16f
        radioCount.setOnClickListener {
            Prefs.setMode(act, Prefs.MODE_COUNT)
            refresh()
        }
        countEdit = EditText(act)
        countEdit.inputType = InputType.TYPE_CLASS_NUMBER
        countEdit.gravity = Gravity.CENTER
        countEdit.setText(Prefs.count(act).toString())
        countEdit.setOnFocusChangeListener { _: View, hasFocus: Boolean ->
            if (hasFocus) {
                Prefs.setMode(act, Prefs.MODE_COUNT)
                refresh()
            }
        }
        countRow.addView(radioCount, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        countRow.addView(countEdit, LinearLayout.LayoutParams(dp(110), LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(countRow, matchWrap(0, 0, 0, 16))

        val keepNote = TextView(act)
        keepNote.text = "실행 중에는 화면이 꺼지지 않게 유지됩니다."
        keepNote.textSize = 13f
        keepNote.setTextColor(Color.parseColor("#5DD39E"))
        root.addView(keepNote, matchWrap(0, 0, 0, 16))

        launchBtn = Button(act)
        launchBtn.textSize = 17f
        launchBtn.setOnClickListener { launchOverlay() }
        root.addView(launchBtn, matchWrap(0, 0, 0, 12))

        val guide = TextView(act)
        guide.text = "사용 순서\n" +
            "1. 위 [동그라미 띄우기]를 누릅니다.\n" +
            "2. 누를 앱 화면으로 이동합니다.\n" +
            "3. 동그라미 ①②를 손가락으로 끌어 누를 버튼 위에 올려 둡니다.\n" +
            "4. 아래 바의 [실행]을 누르면 자동으로 누르기 시작합니다.\n" +
            "5. 멈추려면 [중지], 동그라미를 없애려면 [닫기]를 누릅니다.\n" +
            "아래 바는 위쪽 글자(초당 …회)를 끌면 위치를 옮길 수 있습니다."
        guide.textSize = 13f
        guide.setTextColor(Color.parseColor("#C4C4CE"))
        root.addView(guide, matchWrap(0, 0, 0, 12))

        return scroll
    }

    override fun onShow() {
        refresh()
    }

    override fun onHide() {
        saveCount()
    }

    private fun saveCount() {
        val t = countEdit.text.toString().trim()
        val n = t.toIntOrNull()
        if (n != null && n > 0) Prefs.setCount(act, n)
    }

    private fun refresh() {
        val on = YeontaService.instance != null
        permText.text = if (on) "접근성 서비스: 켜짐" else "접근성 서비스: 꺼짐 (아래 버튼으로 [메가티켓]를 켜 주세요)"
        permText.setTextColor(Color.parseColor(if (on) "#5DD39E" else "#FF6B6B"))

        cpsText.text = Prefs.cps(act).toString() + "회 / 초"

        val c = Prefs.circles(act)
        styleToggle(circle1, c == 1)
        styleToggle(circle2, c == 2)

        val mode = Prefs.mode(act)
        radioInf.isChecked = mode == Prefs.MODE_INFINITE
        radioTime.isChecked = mode == Prefs.MODE_TIME
        radioCount.isChecked = mode == Prefs.MODE_COUNT
        timeBtn.text = Prefs.formatTime(Prefs.timeSec(act))

        launchBtn.text = if (YeontaService.instance?.isShowing == true) "동그라미 다시 띄우기" else "동그라미 띄우기"
    }

    private fun launchOverlay() {
        saveCount()
        val s = YeontaService.instance
        if (s == null) {
            Toast.makeText(act, "먼저 접근성에서 [메가티켓]를 켜 주세요.", Toast.LENGTH_LONG).show()
            return
        }
        s.showOverlay()
        act.moveTaskToBack(true)
    }

    private fun pickTime() {
        val total = Prefs.timeSec(act)
        val row = LinearLayout(act)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        row.setPadding(dp(8), dp(16), dp(8), dp(8))

        val h = NumberPicker(act)
        h.minValue = 0
        h.maxValue = 23
        h.value = total / 3600
        val m = NumberPicker(act)
        m.minValue = 0
        m.maxValue = 59
        m.value = (total % 3600) / 60
        val s = NumberPicker(act)
        s.minValue = 0
        s.maxValue = 59
        s.value = total % 60

        row.addView(h)
        row.addView(unitLabel("시"))
        row.addView(m)
        row.addView(unitLabel("분"))
        row.addView(s)
        row.addView(unitLabel("초"))

        AlertDialog.Builder(act)
            .setTitle("시간 제한")
            .setView(row)
            .setPositiveButton("저장") { _, _ ->
                var t = h.value * 3600 + m.value * 60 + s.value
                if (t < 1) t = 1
                Prefs.setTimeSec(act, t)
                Prefs.setMode(act, Prefs.MODE_TIME)
                refresh()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun unitLabel(t: String): TextView {
        val v = TextView(act)
        v.text = t
        v.textSize = 15f
        v.setPadding(dp(4), 0, dp(10), 0)
        return v
    }

    private fun sectionLabel(t: String): TextView {
        val v = TextView(act)
        v.text = t
        v.textSize = 13f
        v.setTextColor(Color.parseColor("#C4C4CE"))
        v.setPadding(0, 0, 0, dp(6))
        return v
    }

    private fun styleToggle(b: Button, on: Boolean) {
        b.background = rounded(if (on) "#F5A623" else "#34343C", 8)
        b.setTextColor(Color.parseColor(if (on) "#1F1200" else "#C4C4CE"))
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
