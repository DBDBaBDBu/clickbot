package com.yeonta.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar
import java.util.TimeZone

class ScheduleScreen(private val act: Activity) : Screen {

    private val kst: TimeZone = TimeZone.getTimeZone("Asia/Seoul")
    private val line: Int = Ui.LINE
    private val scroll = ScrollView(act)
    private val banner = LinearLayout(act)
    private val calBox = LinearLayout(act)
    private val dayBox = LinearLayout(act)
    private val missBox = LinearLayout(act)
    private val permBox = LinearLayout(act)
    private val handler = Handler(Looper.getMainLooper())
    private var year = 0
    private var month0 = 0
    private var selKey = ""
    private var autoSel = true
    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 3000)
        }
    }

    init {
        build()
    }

    override fun view(): View = scroll

    private fun build() {
        scroll.setBackgroundColor(Ui.BG)
        val root = LinearLayout(act)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(Ui.dp(act, 16), Ui.dp(act, 16), Ui.dp(act, 16), Ui.dp(act, 28))
        scroll.addView(root, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        banner.orientation = LinearLayout.VERTICAL
        root.addView(banner, Ui.lp(act, 0, 0, 0, 10))

        val reg = Ui.button(act, "복사한 링크로 등록", Ui.PURPLE, Ui.WHITE)
        reg.setOnClickListener { registerFromClipboard() }
        root.addView(reg, Ui.lp(act, 0, 0, 0, 6))
        root.addView(Ui.text(act, "메가박스 앱에서 이벤트의 [링크 복사]를 누른 뒤 여기서 등록하세요.", 12f, Ui.GRAY),
            Ui.lp(act, 4, 0, 4, 12))

        calBox.orientation = LinearLayout.VERTICAL
        calBox.background = Ui.outlined(act, Ui.CARD, line, 12)
        calBox.setPadding(Ui.dp(act, 10), Ui.dp(act, 10), Ui.dp(act, 10), Ui.dp(act, 10))
        root.addView(calBox, Ui.lp(act, 0, 0, 0, 14))

        dayBox.orientation = LinearLayout.VERTICAL
        root.addView(dayBox, Ui.lp(act, 0, 0, 0, 8))

        missBox.orientation = LinearLayout.VERTICAL
        root.addView(missBox, Ui.lp(act, 0, 0, 0, 8))

        val test = Ui.button(act, "진동 시험", Ui.CARD, Ui.TEXT, Ui.LINE)
        test.setOnClickListener {
            AlarmController.fire(act, "진동 시험", "시험용 알람입니다. 정상이면 진동이 울립니다.", "빵원 오픈 3분 전", "clock")
        }
        root.addView(test, Ui.lp(act, 0, 8, 0, 16))

        root.addView(Ui.text(act, "먼저 확인해 주세요", 13f, Ui.GRAY), Ui.lp(act, 4, 0, 0, 6))
        permBox.orientation = LinearLayout.VERTICAL
        root.addView(permBox, Ui.lp(act, 0, 0, 0, 16))

        root.addView(Ui.text(act,
            "알아 두세요\n" +
                "· 오픈 3분 전에 시계 모양 알람이 진동으로 울리고, [알람 끄기]나 소리 버튼(볼륨 +/−)을 누를 때까지 계속됩니다.\n" +
                "· 알람은 소리 없이 진동만 울립니다. 폰의 진동 세기를 낮춰 두었다면 올려 주세요.\n" +
                "· 알람은 앱을 켜 두지 않아도 정해진 시각에 울립니다. 앱을 강제 종료해도 예약은 유지됩니다.\n" +
                "· 오픈 시각은 이벤트 페이지에서 읽어 온 값입니다. 페이지가 바뀌면 앱을 열 때 다시 읽습니다.",
            12f, Ui.GRAY), Ui.lp(act, 4, 0, 4, 0))
    }

    override fun onShow() {
        refresh()
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, 3000)
        Thread {
            val now = System.currentTimeMillis()
            var changed = false
            for (it in ScheduleStore.list(act)) {
                if (it.lastMs == 0L || now - it.lastMs > 600000L) {
                    try {
                        Poller.refreshSchedule(act, it)
                        changed = true
                    } catch (e: Exception) {
                    }
                }
            }
            if (changed) act.runOnUiThread { refresh() }
        }.start()
    }

    override fun onHide() {
        handler.removeCallbacks(ticker)
    }

    private fun toast(t: String) {
        Toast.makeText(act, t, Toast.LENGTH_LONG).show()
    }

    private fun registerFromClipboard() {
        val no = LinkUtil.clipEventNo(act)
        if (no == null) {
            toast("복사한 링크에서 이벤트 번호를 찾지 못했습니다. 메가박스 앱에서 [링크 복사]를 누른 뒤 다시 눌러 주세요.")
            return
        }
        addByNo(no)
    }

    fun addByNo(no: String) {
        if (!ScheduleStore.add(act, no)) {
            toast("이미 등록된 이벤트입니다")
            return
        }
        toast("등록했습니다. 오픈 시각을 읽는 중입니다")
        refresh()
        Thread {
            try {
                val it = ScheduleStore.get(act, no)
                if (it != null) Poller.refreshSchedule(act, it)
            } catch (e: Exception) {
            }
            act.runOnUiThread {
                val after = ScheduleStore.get(act, no)
                val n = if (after == null) 0 else OpenTimes.decode(after.opens).size
                toast(if (n > 0) "오픈 시각 " + n + "개를 등록했습니다" else "오픈 시각을 찾지 못했습니다")
                refresh()
            }
        }.start()
    }

    private fun cal(ms: Long): Calendar {
        val c = Calendar.getInstance(kst)
        c.timeInMillis = ms
        return c
    }

    private fun refresh() {
        banner.removeAllViews()
        val b = PermRows.banner(act)
        if (b != null) banner.addView(b)

        val items = ScheduleStore.list(act)
        val now = System.currentTimeMillis()
        val byDay = HashMap<String, MutableList<ScheduleItem>>()
        val future = HashMap<String, Boolean>()
        var nextMs = Long.MAX_VALUE
        for (it in items) {
            for (o in OpenTimes.decode(it.opens)) {
                val k = OpenTimes.dayKey(o.ms)
                val l = byDay.getOrPut(k) { ArrayList() }
                if (l.none { x -> x.eventNo == it.eventNo }) l.add(it)
                if (o.ms >= now) {
                    future[k] = true
                    if (o.ms < nextMs) nextMs = o.ms
                }
            }
        }

        if (autoSel || selKey.isEmpty()) {
            val base = if (nextMs != Long.MAX_VALUE) nextMs else now
            val c = cal(base)
            selKey = OpenTimes.dayKey(base)
            year = c.get(Calendar.YEAR)
            month0 = c.get(Calendar.MONTH)
        }

        drawCalendar(byDay, future, now)
        drawDay(byDay, now)
        drawMissing(items)
        PermRows.fill(act, permBox, false)
    }

    private fun drawCalendar(byDay: Map<String, List<ScheduleItem>>, future: Map<String, Boolean>, now: Long) {
        calBox.removeAllViews()

        val head = LinearLayout(act)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        val prev = Ui.text(act, "‹", 24f, Ui.TEXT, true)
        prev.gravity = Gravity.CENTER
        prev.setOnClickListener { moveMonth(-1) }
        val next = Ui.text(act, "›", 24f, Ui.TEXT, true)
        next.gravity = Gravity.CENTER
        next.setOnClickListener { moveMonth(1) }
        val title = Ui.text(act, year.toString() + "년 " + (month0 + 1) + "월", 16f, Ui.TEXT, true)
        title.gravity = Gravity.CENTER
        head.addView(prev, LinearLayout.LayoutParams(Ui.dp(act, 48), Ui.dp(act, 40)))
        head.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(next, LinearLayout.LayoutParams(Ui.dp(act, 48), Ui.dp(act, 40)))
        calBox.addView(head)

        val dw = LinearLayout(act)
        dw.orientation = LinearLayout.HORIZONTAL
        val names = arrayOf("일", "월", "화", "수", "목", "금", "토")
        for ((i, n) in names.withIndex()) {
            val t = Ui.text(act, n, 12f, if (i == 0) Ui.RED else Ui.GRAY)
            t.gravity = Gravity.CENTER
            dw.addView(t, LinearLayout.LayoutParams(0, Ui.dp(act, 24), 1f))
        }
        calBox.addView(dw)

        val first = Calendar.getInstance(kst)
        first.clear()
        first.set(year, month0, 1)
        val lead = first.get(Calendar.DAY_OF_WEEK) - 1
        val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val rows = (lead + days + 6) / 7
        val todayKey = OpenTimes.dayKey(now)

        for (r in 0 until rows) {
            val row = LinearLayout(act)
            row.orientation = LinearLayout.HORIZONTAL
            for (col in 0 until 7) {
                val day = r * 7 + col - lead + 1
                val cell = LinearLayout(act)
                cell.orientation = LinearLayout.VERTICAL
                cell.gravity = Gravity.CENTER
                if (day in 1..days) {
                    val key = String.format("%04d-%02d-%02d", year, month0 + 1, day)
                    val sel = key == selKey
                    val has = byDay.containsKey(key)
                    val t = Ui.text(act, day.toString(), 14f,
                        if (sel) Ui.ON_ACCENT else if (col == 0) Ui.RED else Ui.TEXT, sel || key == todayKey)
                    t.gravity = Gravity.CENTER
                    cell.addView(t)
                    val dot = View(act)
                    val dotColor = if (sel) Ui.ON_ACCENT else if (future[key] == true) Ui.PURPLE else Color.parseColor("#6A6A74")
                    dot.background = Ui.rounded(act, if (has) dotColor else Color.TRANSPARENT, 3)
                    cell.addView(dot, LinearLayout.LayoutParams(Ui.dp(act, 6), Ui.dp(act, 6)).also {
                        it.topMargin = Ui.dp(act, 2)
                    })
                    if (sel) cell.background = Ui.rounded(act, Ui.PURPLE, 10)
                    else if (key == todayKey) cell.background = Ui.outlined(act, Ui.CARD, Ui.PURPLE, 10)
                    cell.setOnClickListener {
                        autoSel = false
                        selKey = key
                        refresh()
                    }
                }
                row.addView(cell, LinearLayout.LayoutParams(0, Ui.dp(act, 46), 1f))
            }
            calBox.addView(row)
        }

        val legend = Ui.text(act, "● 주황: 예정   ● 회색: 지남", 11f, Ui.GRAY)
        legend.gravity = Gravity.CENTER
        calBox.addView(legend, Ui.lp(act, 0, 6, 0, 0))
    }

    private fun moveMonth(d: Int) {
        autoSel = false
        month0 += d
        if (month0 < 0) {
            month0 = 11
            year -= 1
        } else if (month0 > 11) {
            month0 = 0
            year += 1
        }
        refresh()
    }

    private fun drawDay(byDay: Map<String, List<ScheduleItem>>, now: Long) {
        dayBox.removeAllViews()
        val p = selKey.split("-")
        if (p.size == 3) {
            val c = Calendar.getInstance(kst)
            c.clear()
            c.set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt())
            val dow = arrayOf("일", "월", "화", "수", "목", "금", "토")[c.get(Calendar.DAY_OF_WEEK) - 1]
            dayBox.addView(Ui.text(act, p[1].toInt().toString() + "월 " + p[2].toInt() + "일(" + dow + ")", 15f, Ui.TEXT, true),
                Ui.lp(act, 4, 0, 0, 8))
        }
        val list = byDay[selKey]
        if (list == null || list.isEmpty()) {
            dayBox.addView(Ui.text(act, "이 날짜에 등록된 오픈 일정이 없습니다.", 13f, Ui.GRAY), Ui.lp(act, 4, 0, 0, 0))
            return
        }
        for (it in list) dayBox.addView(card(it, now), Ui.lp(act, 0, 0, 0, 8))
    }

    private fun drawMissing(items: List<ScheduleItem>) {
        missBox.removeAllViews()
        val miss = items.filter { OpenTimes.decode(it.opens).isEmpty() }
        if (miss.isEmpty()) return
        missBox.addView(Ui.text(act, "오픈 시각을 읽지 못한 이벤트", 13f, Ui.GRAY), Ui.lp(act, 4, 8, 0, 6))
        for (it in miss) {
            val card = LinearLayout(act)
            card.orientation = LinearLayout.VERTICAL
            card.background = Ui.outlined(act, Ui.CARD, line, 12)
            card.setPadding(Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 14), Ui.dp(act, 12))
            val top = LinearLayout(act)
            top.orientation = LinearLayout.HORIZONTAL
            top.gravity = Gravity.CENTER_VERTICAL
            val name = if (it.title.isNotEmpty()) it.title else "이벤트 " + it.eventNo
            top.addView(Ui.text(act, name, 15f, Ui.TEXT, true),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            top.addView(deleteLink(it))
            card.addView(top)
            card.addView(Ui.text(act,
                if (it.lastMs == 0L) "오픈 시각을 읽는 중입니다" else if (it.note.isNotEmpty()) it.note else "오픈 시각을 찾지 못했습니다",
                12f, Ui.GRAY), Ui.lp(act, 0, 4, 0, 0))
            missBox.addView(card, Ui.lp(act, 0, 0, 0, 8))
        }
    }

    private fun deleteLink(item: ScheduleItem): TextView {
        val name = if (item.title.isNotEmpty()) item.title else "이벤트 " + item.eventNo
        val del = Ui.text(act, "삭제", 13f, Ui.RED)
        del.setPadding(Ui.dp(act, 8), Ui.dp(act, 4), Ui.dp(act, 4), Ui.dp(act, 4))
        del.setOnClickListener {
            AlertDialog.Builder(act)
                .setTitle("이벤트 삭제")
                .setMessage(name + " 알람을 삭제할까요?")
                .setPositiveButton("삭제") { _, _ ->
                    val cur = ScheduleStore.get(act, item.eventNo)
                    if (cur != null) OpenAlarm.cancel(act, cur)
                    ScheduleStore.remove(act, item.eventNo)
                    autoSel = true
                    refresh()
                }
                .setNegativeButton("취소", null)
                .show()
        }
        return del
    }

    private fun card(item: ScheduleItem, now: Long): LinearLayout {
        val card = LinearLayout(act)
        card.orientation = LinearLayout.VERTICAL
        card.background = Ui.outlined(act, Ui.CARD, line, 12)
        card.setPadding(Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 14), Ui.dp(act, 12))

        val top = LinearLayout(act)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        val name = if (item.title.isNotEmpty()) item.title else "이벤트 " + item.eventNo
        top.addView(Ui.text(act, name, 16f, Ui.TEXT, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(deleteLink(item))
        card.addView(top)
        card.addView(Ui.text(act, "이벤트 번호 " + item.eventNo, 12f, Ui.GRAY), Ui.lp(act, 0, 2, 0, 8))

        val box = LinearLayout(act)
        box.orientation = LinearLayout.VERTICAL
        box.background = Ui.rounded(act, Ui.PURPLE_LIGHT, 10)
        box.setPadding(Ui.dp(act, 12), Ui.dp(act, 10), Ui.dp(act, 12), Ui.dp(act, 10))

        val head = LinearLayout(act)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(Ui.text(act, "오픈 알람 (3분 전)", 14f, Ui.PURPLE_DARK, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val sw = Switch(act)
        sw.isChecked = item.alarmOn
        sw.setOnCheckedChangeListener { v, on ->
            if (v.isPressed) {
                val cur = ScheduleStore.get(act, item.eventNo)
                if (cur != null) {
                    cur.alarmOn = on
                    ScheduleStore.update(act, cur)
                    OpenAlarm.schedule(act, cur)
                }
                refresh()
            }
        }
        head.addView(sw)
        box.addView(head)

        for (o in OpenTimes.decode(item.opens)) {
            val at = o.ms - OpenTimes.LEAD_MS
            val state = if (o.ms <= now) "지남"
            else if (!OpenAlarm.rings(o)) "알람 없음"
            else if (!item.alarmOn) "알람 꺼짐"
            else if (at <= now) "알람 시간 지남"
            else "알람 " + OpenTimes.hm(at)
            val tm = OpenTimes.fmt(o.ms)
            val sp = android.text.SpannableString(tm + "   " + o.label + "  ·  " + state)
            sp.setSpan(android.text.style.RelativeSizeSpan(1.45f), 0, tm.length, 0)
            sp.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, tm.length, 0)
            sp.setSpan(android.text.style.ForegroundColorSpan(
                if (o.ms > now && OpenAlarm.rings(o)) Ui.PURPLE else Ui.TEXT), 0, tm.length, 0)
            val t = Ui.text(act, "", 12f,
                if (o.ms > now && OpenAlarm.rings(o) && item.alarmOn && at > now) Ui.PURPLE_DARK else Ui.GRAY)
            t.text = sp
            box.addView(t, Ui.lp(act, 0, 4, 0, 0))
        }
        val lg = OpenAlarm.logOf(act, item.eventNo)
        if (lg.isNotEmpty()) box.addView(Ui.text(act, lg, 11f, Ui.GRAY), Ui.lp(act, 0, 6, 0, 0))
        card.addView(box)
        return card
    }
}
