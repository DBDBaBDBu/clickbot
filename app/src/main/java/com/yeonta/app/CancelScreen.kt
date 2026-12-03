package com.yeonta.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.app.TimePickerDialog
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CancelScreen(private val act: Activity) : Screen {

    private val line: Int = Color.parseColor("#E1DDF0")
    private val scroll = ScrollView(act)
    private val notif = LinearLayout(act)
    private val statusBanner = TextView(act)
    private val watchSwitch = Switch(act)
    private val intervalText = TextView(act)
    private val list = LinearLayout(act)
    private val checks = LinearLayout(act)
    private val handler = Handler(Looper.getMainLooper())
    private val bookSwitch = Switch(act)
    private val bookAcc = TextView(act)
    private val theaterBtn = Button(act)
    private val rowBtn = Button(act)
    private val dayChecks = HashMap<Int, CheckBox>()
    private val dayBtns = HashMap<Int, Button>()
    private val winSwitch = Switch(act)
    private val winStartBtn = Button(act)
    private val winEndBtn = Button(act)
    private val dayLabels = mapOf(1 to "일", 2 to "월", 3 to "화", 4 to "수", 5 to "목", 6 to "금", 7 to "토")
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.KOREA)
    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 2000)
        }
    }

    init {
        build()
    }

    override fun view(): View = scroll

    private fun build() {
        scroll.setBackgroundColor(Ui.WHITE)
        val body = LinearLayout(act)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(Ui.dp(act, 16), Ui.dp(act, 16), Ui.dp(act, 16), Ui.dp(act, 28))
        scroll.addView(body, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        notif.orientation = LinearLayout.VERTICAL
        body.addView(notif, Ui.lp(act, 0, 0, 0, 10))

        val reg = Ui.button(act, "복사한 링크로 등록", Ui.PURPLE, Ui.WHITE)
        reg.setOnClickListener { registerFromClipboard() }
        body.addView(reg, Ui.lp(act, 0, 0, 0, 6))
        body.addView(Ui.text(act, "메가박스 앱에서 이벤트의 [링크 복사]를 누른 뒤 여기서 등록하세요.", 12f, Ui.GRAY),
            Ui.lp(act, 4, 0, 4, 12))

        statusBanner.textSize = 14f
        statusBanner.setTextColor(Ui.WHITE)
        statusBanner.setTypeface(statusBanner.typeface, android.graphics.Typeface.BOLD)
        statusBanner.setPadding(Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 14), Ui.dp(act, 12))
        body.addView(statusBanner, Ui.lp(act, 0, 0, 0, 12))

        val switchRow = LinearLayout(act)
        switchRow.orientation = LinearLayout.HORIZONTAL
        switchRow.gravity = Gravity.CENTER_VERTICAL
        switchRow.addView(Ui.text(act, "감시 켜기", 16f, Ui.BLACK),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        switchRow.addView(watchSwitch)
        body.addView(switchRow, Ui.lp(act, 4, 0, 4, 8))
        watchSwitch.setOnCheckedChangeListener { v, on ->
            if (v.isPressed) {
                Prefs.setWatchOn(act, on)
                try {
                    MonitorService.sync(act)
                } catch (e: Exception) {
                    Toast.makeText(act, "감시를 시작하지 못했습니다.", Toast.LENGTH_LONG).show()
                }
                refresh()
            }
        }

        val intervalRow = LinearLayout(act)
        intervalRow.orientation = LinearLayout.HORIZONTAL
        intervalRow.gravity = Gravity.CENTER_VERTICAL
        intervalRow.addView(Ui.text(act, "확인 간격", 16f, Ui.BLACK),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val minus = Ui.button(act, "−", Ui.GRAY_LIGHT, Ui.BLACK)
        val plus = Ui.button(act, "+", Ui.GRAY_LIGHT, Ui.BLACK)
        intervalText.textSize = 16f
        intervalText.setTextColor(Ui.BLACK)
        intervalText.gravity = Gravity.CENTER
        intervalRow.addView(minus, LinearLayout.LayoutParams(Ui.dp(act, 52), ViewGroup.LayoutParams.WRAP_CONTENT))
        intervalRow.addView(intervalText, LinearLayout.LayoutParams(Ui.dp(act, 72), ViewGroup.LayoutParams.WRAP_CONTENT))
        intervalRow.addView(plus, LinearLayout.LayoutParams(Ui.dp(act, 52), ViewGroup.LayoutParams.WRAP_CONTENT))
        body.addView(intervalRow, Ui.lp(act, 4, 0, 4, 4))
        minus.setOnClickListener {
            Prefs.setIntervalSec(act, Prefs.intervalSec(act) - 5)
            refresh()
        }
        plus.setOnClickListener {
            Prefs.setIntervalSec(act, Prefs.intervalSec(act) + 5)
            refresh()
        }
        body.addView(Ui.text(act, "10~60초. 너무 짧게 하면 메가박스가 접속을 막을 수 있어 15초를 권합니다.", 12f, Ui.GRAY),
            Ui.lp(act, 4, 0, 4, 16))

        body.addView(Ui.text(act, "등록한 이벤트", 13f, Ui.GRAY), Ui.lp(act, 4, 0, 0, 6))
        list.orientation = LinearLayout.VERTICAL
        body.addView(list, Ui.lp(act, 0, 0, 0, 12))

        val btnRow = LinearLayout(act)
        btnRow.orientation = LinearLayout.HORIZONTAL
        val checkNow = Ui.button(act, "지금 확인", Ui.BLACK, Ui.WHITE)
        val testAlarm = Ui.button(act, "진동 시험", Ui.WHITE, Ui.BLACK, Ui.BLACK)
        val half = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        val half2 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        half2.leftMargin = Ui.dp(act, 8)
        btnRow.addView(checkNow, half)
        btnRow.addView(testAlarm, half2)
        body.addView(btnRow, Ui.lp(act, 0, 0, 0, 20))
        checkNow.setOnClickListener {
            Toast.makeText(act, "확인 중입니다…", Toast.LENGTH_SHORT).show()
            Thread {
                try {
                    Poller.pollAll(act)
                } catch (e: Exception) {
                }
                act.runOnUiThread {
                    refresh()
                    Toast.makeText(act, "확인 완료", Toast.LENGTH_SHORT).show()
                }
            }.start()
        }
        testAlarm.setOnClickListener {
            AlarmController.fire(act, "진동 시험", "시험용 알람입니다. 정상이면 진동이 울립니다.", "빵원 풀렸어요", "ticket", "1")
        }

        body.addView(Ui.text(act, "자동 예매 (좌석 선택까지)", 13f, Ui.GRAY), Ui.lp(act, 4, 0, 0, 6))
        val bookBox = LinearLayout(act)
        bookBox.orientation = LinearLayout.VERTICAL
        bookBox.background = Ui.outlined(act, Ui.WHITE, line, 12)
        bookBox.setPadding(Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 14), Ui.dp(act, 12))
        body.addView(bookBox, Ui.lp(act, 0, 0, 0, 16))

        val bookRow = LinearLayout(act)
        bookRow.orientation = LinearLayout.HORIZONTAL
        bookRow.gravity = Gravity.CENTER_VERTICAL
        bookRow.addView(Ui.text(act, "자동 예매 켜기", 16f, Ui.BLACK),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bookRow.addView(bookSwitch)
        bookBox.addView(bookRow)
        bookSwitch.setOnCheckedChangeListener { v, on ->
            if (v.isPressed) {
                Prefs.setBookOn(act, on)
                if (on && YeontaService.instance == null) {
                    Toast.makeText(act, "연타 탭에서 접근성 [연타]를 먼저 켜 주세요.", Toast.LENGTH_LONG).show()
                }
                refresh()
            }
        }
        bookAcc.textSize = 12f
        bookBox.addView(bookAcc, Ui.lp(act, 0, 2, 0, 8))

        theaterBtn.setOnClickListener {
            val et = EditText(act)
            et.setText(Prefs.theater(act))
            et.setSingleLine(true)
            AlertDialog.Builder(act)
                .setTitle("극장 이름")
                .setMessage("메가박스 앱의 [극장변경]에 추가되어 있는 이름 그대로 입력하세요. 예: 광명소하")
                .setView(et)
                .setPositiveButton("저장") { _, _ ->
                    val t = et.text.toString().trim()
                    if (t.isNotEmpty()) Prefs.setTheater(act, t)
                    refresh()
                }
                .setNegativeButton("취소", null)
                .show()
        }
        bookBox.addView(theaterBtn, Ui.lp(act, 0, 0, 0, 4))

        rowBtn.setOnClickListener {
            val et = EditText(act)
            et.setText(Prefs.seatRow(act))
            et.setSingleLine(true)
            AlertDialog.Builder(act)
                .setTitle("좌석 열")
                .setMessage("영문 한 글자로 입력하세요. 예: H (그 열의 가운데, 양옆이 비어 있는 자리를 고릅니다)")
                .setView(et)
                .setPositiveButton("저장") { _, _ ->
                    val t = et.text.toString().trim()
                    if (t.length == 1 && t[0].isLetter()) Prefs.setSeatRow(act, t)
                    refresh()
                }
                .setNegativeButton("취소", null)
                .show()
        }
        bookBox.addView(rowBtn, Ui.lp(act, 0, 0, 0, 8))

        bookBox.addView(Ui.text(act, "예매할 요일과 시작 시각 (이 시각 이후 회차만, 가장 이른 회차부터)", 12f, Ui.GRAY),
            Ui.lp(act, 0, 0, 0, 4))
        for (dow in intArrayOf(2, 3, 4, 5, 6, 7, 1)) {
            val row = LinearLayout(act)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val cb = CheckBox(act)
            cb.text = dayLabels[dow] + "요일"
            cb.textSize = 15f
            cb.setOnCheckedChangeListener { v, on ->
                if (v.isPressed) {
                    Prefs.setDayOn(act, dow, on)
                    refresh()
                }
            }
            val tb = Button(act)
            tb.setOnClickListener {
                val m = Prefs.dayMin(act, dow)
                TimePickerDialog(act, { _, hh, mm ->
                    Prefs.setDayMin(act, dow, hh * 60 + mm)
                    refresh()
                }, m / 60, m % 60, true).show()
            }
            row.addView(cb, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(tb, LinearLayout.LayoutParams(Ui.dp(act, 150), ViewGroup.LayoutParams.WRAP_CONTENT))
            dayChecks[dow] = cb
            dayBtns[dow] = tb
            bookBox.addView(row)
        }

        val testBtn = Button(act)
        testBtn.text = "자동 예매 시험"
        testBtn.setOnClickListener {
            val s = YeontaService.instance
            if (s == null) {
                Toast.makeText(act, "연타 탭에서 접근성 [연타]를 먼저 켜 주세요.", Toast.LENGTH_LONG).show()
            } else {
                val no = EventStore.list(act).firstOrNull()?.eventNo
                Toast.makeText(act, "메가박스 앱을 엽니다. 쿠폰 버튼이 열려 있으면 실제로 받습니다.", Toast.LENGTH_LONG).show()
                s.book(no, true)
            }
        }
        bookBox.addView(testBtn, Ui.lp(act, 0, 10, 0, 4))
        val stopBtn = Button(act)
        stopBtn.text = "자동 진행 중단"
        stopBtn.setOnClickListener { YeontaService.instance?.booker?.cancel() }
        bookBox.addView(stopBtn, Ui.lp(act, 0, 0, 0, 6))
        bookBox.addView(Ui.text(act,
            "· 취소표가 감지되면 진동 알람이 먼저 울리고, 메가박스 앱을 열어 쿠폰 받기 → 예매 → 극장·회차 → 좌석 선택까지 진행합니다.\n" +
                "· 결제 버튼은 누르지 않습니다. 좌석 선택이 끝나면 진동이 한 번 더 울립니다. 그때부터 5분 안에 결제해야 합니다.\n" +
                "· 폰 화면 잠금(비밀번호·패턴)이 걸려 있으면 동작하지 않습니다.\n" +
                "· 진행 중 폰 오른쪽 전원 버튼을 누르면 진동만 꺼지고 자동 진행은 계속됩니다.",
            12f, Ui.GRAY), Ui.lp(act, 0, 0, 0, 0))

        body.addView(Ui.text(act, "감시 시간", 13f, Ui.GRAY), Ui.lp(act, 4, 0, 0, 6))
        val winBox = LinearLayout(act)
        winBox.orientation = LinearLayout.VERTICAL
        winBox.background = Ui.outlined(act, Ui.WHITE, line, 12)
        winBox.setPadding(Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 14), Ui.dp(act, 12))
        body.addView(winBox, Ui.lp(act, 0, 0, 0, 16))
        val winRow = LinearLayout(act)
        winRow.orientation = LinearLayout.HORIZONTAL
        winRow.gravity = Gravity.CENTER_VERTICAL
        winRow.addView(Ui.text(act, "감시 시간 지정", 16f, Ui.BLACK),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        winRow.addView(winSwitch)
        winBox.addView(winRow)
        winSwitch.setOnCheckedChangeListener { v, on ->
            if (v.isPressed) {
                Prefs.setWinOn(act, on)
                refresh()
            }
        }
        val winTimes = LinearLayout(act)
        winTimes.orientation = LinearLayout.HORIZONTAL
        winTimes.gravity = Gravity.CENTER_VERTICAL
        winTimes.addView(Ui.text(act, "시작", 14f, Ui.BLACK))
        winTimes.addView(winStartBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        winTimes.addView(Ui.text(act, "종료", 14f, Ui.BLACK))
        winTimes.addView(winEndBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        winBox.addView(winTimes, Ui.lp(act, 0, 6, 0, 4))
        winStartBtn.setOnClickListener {
            val m = Prefs.winStart(act)
            TimePickerDialog(act, { _, hh, mm ->
                Prefs.setWinStart(act, hh * 60 + mm)
                refresh()
            }, m / 60, m % 60, true).show()
        }
        winEndBtn.setOnClickListener {
            val m = Prefs.winEnd(act)
            TimePickerDialog(act, { _, hh, mm ->
                Prefs.setWinEnd(act, hh * 60 + mm)
                refresh()
            }, m / 60, m % 60, true).show()
        }
        winBox.addView(Ui.text(act,
            "· 지정한 시간에만 이벤트 페이지를 확인하고 알람을 울립니다. 그 밖의 시간(예: 새벽)에는 확인도 알람도 하지 않습니다.\n" +
                "· 종료가 시작보다 빠르면 자정을 넘기는 시간대로 계산합니다. 예: 22:00 ~ 02:00\n" +
                "· 빵원 일정 알람(오픈 10분 전)에는 적용되지 않습니다.",
            12f, Ui.GRAY), Ui.lp(act, 0, 0, 0, 0))

        body.addView(Ui.text(act, "먼저 확인해 주세요", 13f, Ui.GRAY), Ui.lp(act, 4, 0, 0, 6))
        checks.orientation = LinearLayout.VERTICAL
        body.addView(checks, Ui.lp(act, 0, 0, 0, 16))

        body.addView(Ui.text(act,
            "알아 두세요\n" +
                "· 폰이 켜져 있고 인터넷에 연결되어 있어야 합니다. 화면은 꺼져도 됩니다.\n" +
                "· 앱을 강제 종료하면 감시가 멈춥니다. 폰을 재부팅하면 자동으로 다시 시작합니다.\n" +
                "· 취소표가 나오면 티켓 모양 알람이 진동으로 울리고, [알람 끄기]나 전원 버튼을 누를 때까지 계속됩니다.\n" +
                "· 알람이 울리면 [메가박스 앱 열기]를 눌러 직접 예매하세요. 자동 결제는 하지 않습니다.\n" +
                "· 오픈 전의 이벤트는 취소표 알람이 울리지 않습니다. 오픈 시각은 [빵원 일정 알람] 탭에서 등록하세요.",
            12f, Ui.GRAY), Ui.lp(act, 4, 0, 4, 0))
    }

    private fun registerFromClipboard() {
        val no = LinkUtil.clipEventNo(act)
        if (no == null) {
            Toast.makeText(act, "복사한 링크에서 이벤트 번호를 찾지 못했습니다. 메가박스 앱에서 [링크 복사]를 누른 뒤 다시 눌러 주세요.",
                Toast.LENGTH_LONG).show()
            return
        }
        addByNo(no)
    }

    fun addByNo(no: String) {
        val added = EventStore.add(act, no)
        Prefs.setWatchOn(act, true)
        try {
            MonitorService.sync(act)
        } catch (e: Exception) {
            Toast.makeText(act, "감시를 시작하지 못했습니다. 감시 켜기 스위치를 확인해 주세요.", Toast.LENGTH_LONG).show()
        }
        Toast.makeText(act, if (added) "등록했습니다 · 감시 시작" else "이미 등록된 이벤트입니다", Toast.LENGTH_SHORT).show()
        refresh()
    }

    override fun onShow() {
        try {
            MonitorService.sync(act)
        } catch (e: Exception) {
        }
        refresh()
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, 2000)
    }

    override fun onHide() {
        handler.removeCallbacks(ticker)
    }

    private fun refresh() {
        notif.removeAllViews()
        val b = PermRows.banner(act)
        if (b != null) notif.addView(b)

        val events = EventStore.list(act)
        val on = Prefs.watchOn(act)
        val watching = on && events.isNotEmpty()
        val last = events.maxOfOrNull { it.lastMs } ?: 0L

        statusBanner.text = if (watching && !Prefs.inWatchWindow(act)) {
            "감시 시간 밖 · " + Prefs.hm(Prefs.winStart(act)) + " 부터 확인합니다"
        } else if (watching) {
            "감시 중 · " + Prefs.intervalSec(act) + "초마다 확인" +
                (if (last > 0) " · 마지막 " + fmt.format(Date(last)) else "")
        } else if (events.isEmpty()) {
            "등록된 이벤트가 없습니다"
        } else {
            "감시 꺼짐"
        }
        statusBanner.background = Ui.rounded(act,
            if (watching && Prefs.inWatchWindow(act)) Ui.PURPLE else Ui.GRAY, 12)

        bookSwitch.isChecked = Prefs.bookOn(act)
        val accOn = YeontaService.instance != null
        bookAcc.text = if (accOn) "접근성 서비스: 켜짐" else "접근성 서비스: 꺼짐 (연타 탭에서 [연타]를 켜 주세요)"
        bookAcc.setTextColor(Color.parseColor(if (accOn) "#188038" else "#D93025"))
        theaterBtn.text = "극장: " + Prefs.theater(act)
        rowBtn.text = "좌석 열: " + Prefs.seatRow(act) + "열 (가운데, 양옆 비어 있음)"
        for ((dow, cb) in dayChecks) cb.isChecked = Prefs.dayOn(act, dow)
        for ((dow, b) in dayBtns) b.text = Prefs.hm(Prefs.dayMin(act, dow)) + " 이후"
        winSwitch.isChecked = Prefs.winOn(act)
        winStartBtn.text = Prefs.hm(Prefs.winStart(act))
        winEndBtn.text = Prefs.hm(Prefs.winEnd(act))
        winStartBtn.isEnabled = Prefs.winOn(act)
        winEndBtn.isEnabled = Prefs.winOn(act)

        watchSwitch.isChecked = on
        intervalText.text = Prefs.intervalSec(act).toString() + "초"

        list.removeAllViews()
        for (ev in events) list.addView(eventCard(ev), Ui.lp(act, 0, 0, 0, 8))

        PermRows.fill(act, checks, true)
    }

    private fun eventCard(ev: EventItem): LinearLayout {
        val card = LinearLayout(act)
        card.orientation = LinearLayout.VERTICAL
        card.background = Ui.outlined(act, Ui.WHITE, line, 12)
        card.setPadding(Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 14), Ui.dp(act, 12))

        val top = LinearLayout(act)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        val name = if (ev.title.isNotEmpty()) ev.title else "이벤트 " + ev.eventNo
        top.addView(Ui.text(act, name, 16f, Ui.BLACK, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val del = Ui.text(act, "삭제", 13f, Ui.RED)
        del.setPadding(Ui.dp(act, 8), Ui.dp(act, 4), Ui.dp(act, 4), Ui.dp(act, 4))
        del.setOnClickListener {
            AlertDialog.Builder(act)
                .setTitle("이벤트 삭제")
                .setMessage(name + " 감시를 그만할까요?")
                .setPositiveButton("삭제") { _, _ ->
                    EventStore.remove(act, ev.eventNo)
                    try {
                        MonitorService.sync(act)
                    } catch (e: Exception) {
                    }
                    refresh()
                }
                .setNegativeButton("취소", null)
                .show()
        }
        top.addView(del)
        card.addView(top)

        card.addView(Ui.text(act, "이벤트 번호 " + ev.eventNo +
            (if (ev.lastMs > 0) " · " + fmt.format(Date(ev.lastMs)) + " 확인" else ""), 12f, Ui.GRAY),
            Ui.lp(act, 0, 2, 0, 8))

        val row = LinearLayout(act)
        row.orientation = LinearLayout.HORIZONTAL
        if (ev.lastMs == 0L) {
            row.addView(pill("확인 대기 중", Ui.GRAY_LIGHT, Ui.GRAY))
        } else if (ev.total > 0) {
            row.addView(pill("사용완료 " + ev.sold + " / " + ev.total, Ui.GRAY_LIGHT, Ui.GRAY))
            if (ev.sold < ev.total) {
                val p = pill("사용 가능 " + (ev.total - ev.sold) + "개", Ui.PURPLE, Ui.WHITE)
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.leftMargin = Ui.dp(act, 6)
                row.addView(p, lp)
            }
        }
        if (ev.fails > 0 || ev.note.isNotEmpty()) {
            val p = pill(if (ev.note.isNotEmpty()) ev.note else "연결 실패", Ui.PURPLE_LIGHT, Ui.RED)
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            if (row.childCount > 0) lp.leftMargin = Ui.dp(act, 6)
            row.addView(p, lp)
        }
        card.addView(row)
        return card
    }

    private fun pill(t: String, bg: Int, fg: Int): TextView {
        val v = Ui.text(act, t, 12f, fg)
        v.setPadding(Ui.dp(act, 10), Ui.dp(act, 5), Ui.dp(act, 10), Ui.dp(act, 5))
        v.background = Ui.rounded(act, bg, 8)
        return v
    }
}
