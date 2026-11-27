package com.yeonta.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TicketActivity : Activity() {

    private lateinit var banner: TextView
    private lateinit var watchSwitch: Switch
    private lateinit var intervalText: TextView
    private lateinit var list: LinearLayout
    private lateinit var checks: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 2000)
        }
    }
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.KOREA)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Ui.WHITE)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        scroll.addView(root, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(scroll)

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.setBackgroundColor(Ui.BLACK)
        header.setPadding(Ui.dp(this, 20), Ui.dp(this, 28), Ui.dp(this, 20), Ui.dp(this, 16))
        header.addView(Ui.text(this, "빵원티켓 알리미", 20f, Ui.WHITE, true))
        root.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 28))
        root.addView(body, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        banner = Ui.text(this, "", 14f, Ui.WHITE, true)
        banner.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12))
        body.addView(banner, Ui.lp(this, 0, 0, 0, 12))

        val switchRow = LinearLayout(this)
        switchRow.orientation = LinearLayout.HORIZONTAL
        switchRow.gravity = Gravity.CENTER_VERTICAL
        val switchLabel = Ui.text(this, "감시 켜기", 16f, Ui.BLACK)
        switchRow.addView(switchLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        watchSwitch = Switch(this)
        switchRow.addView(watchSwitch)
        body.addView(switchRow, Ui.lp(this, 4, 0, 4, 8))
        watchSwitch.setOnCheckedChangeListener { v, on ->
            if (v.isPressed) {
                Prefs.setWatchOn(this, on)
                try {
                    MonitorService.sync(this)
                } catch (e: Exception) {
                    Toast.makeText(this, "감시를 시작하지 못했습니다.", Toast.LENGTH_LONG).show()
                }
                refresh()
            }
        }

        val intervalRow = LinearLayout(this)
        intervalRow.orientation = LinearLayout.HORIZONTAL
        intervalRow.gravity = Gravity.CENTER_VERTICAL
        intervalRow.addView(Ui.text(this, "확인 간격", 16f, Ui.BLACK),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val minus = Ui.button(this, "−", Ui.GRAY_LIGHT, Ui.BLACK)
        val plus = Ui.button(this, "+", Ui.GRAY_LIGHT, Ui.BLACK)
        intervalText = Ui.text(this, "", 16f, Ui.BLACK, true)
        intervalText.gravity = Gravity.CENTER
        intervalRow.addView(minus, LinearLayout.LayoutParams(Ui.dp(this, 52), ViewGroup.LayoutParams.WRAP_CONTENT))
        intervalRow.addView(intervalText, LinearLayout.LayoutParams(Ui.dp(this, 72), ViewGroup.LayoutParams.WRAP_CONTENT))
        intervalRow.addView(plus, LinearLayout.LayoutParams(Ui.dp(this, 52), ViewGroup.LayoutParams.WRAP_CONTENT))
        body.addView(intervalRow, Ui.lp(this, 4, 0, 4, 4))
        minus.setOnClickListener {
            Prefs.setIntervalSec(this, Prefs.intervalSec(this) - 5)
            refresh()
        }
        plus.setOnClickListener {
            Prefs.setIntervalSec(this, Prefs.intervalSec(this) + 5)
            refresh()
        }
        body.addView(Ui.text(this, "10~60초. 너무 짧게 하면 메가박스가 접속을 막을 수 있어 15초를 권합니다.", 12f, Ui.GRAY),
            Ui.lp(this, 4, 0, 4, 16))

        body.addView(Ui.text(this, "등록한 이벤트", 13f, Ui.GRAY), Ui.lp(this, 4, 0, 0, 6))
        list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        body.addView(list, Ui.lp(this, 0, 0, 0, 0))

        val hint = Ui.text(this,
            "추가하는 방법: 메가박스 앱에서 이벤트 상세 화면 오른쪽 위 공유 버튼 → 공유 목록에서 [빵원티켓 등록]을 고르세요.",
            13f, Ui.GRAY)
        hint.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14))
        hint.background = Ui.outlined(this, Ui.WHITE, Color_DASH, 12)
        body.addView(hint, Ui.lp(this, 0, 4, 0, 16))

        val btnRow = LinearLayout(this)
        btnRow.orientation = LinearLayout.HORIZONTAL
        val checkNow = Ui.button(this, "지금 확인", Ui.BLACK, Ui.WHITE)
        val testAlarm = Ui.button(this, "알람 소리 시험", Ui.WHITE, Ui.BLACK, Ui.BLACK)
        val half = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        val half2 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        half2.leftMargin = Ui.dp(this, 8)
        btnRow.addView(checkNow, half)
        btnRow.addView(testAlarm, half2)
        body.addView(btnRow, Ui.lp(this, 0, 0, 0, 20))
        checkNow.setOnClickListener {
            Toast.makeText(this, "확인 중입니다…", Toast.LENGTH_SHORT).show()
            Thread {
                try {
                    Poller.pollAll(this)
                } catch (e: Exception) {
                }
                runOnUiThread {
                    refresh()
                    Toast.makeText(this, "확인 완료", Toast.LENGTH_SHORT).show()
                }
            }.start()
        }
        testAlarm.setOnClickListener {
            AlarmController.fire(this, "알람 시험", "시험용 알람입니다. 정상이면 소리와 진동이 울립니다.", "알람 시험", true)
        }

        body.addView(Ui.text(this, "먼저 확인해 주세요", 13f, Ui.GRAY), Ui.lp(this, 4, 0, 0, 6))
        checks = LinearLayout(this)
        checks.orientation = LinearLayout.VERTICAL
        body.addView(checks, Ui.lp(this, 0, 0, 0, 16))

        val guide = Ui.text(this,
            "알아 두세요\n" +
                "· 폰이 켜져 있고 인터넷에 연결되어 있어야 합니다. 화면은 꺼져도 됩니다.\n" +
                "· 앱을 강제 종료하면 감시가 멈춥니다. 폰을 재부팅하면 자동으로 다시 시작합니다.\n" +
                "· 오픈 알람은 오픈 10분 전에 소리·진동으로 울리고, [알람 끄기]를 누를 때까지 계속됩니다.\n" +
                "· 알람이 울리면 [메가박스 앱 열기]를 눌러 직접 예매하세요. 자동 결제는 하지 않습니다.\n" +
                "· 취소된 표는 다른 사람이 빨리 가져갈 수 있습니다.",
            12f, Ui.GRAY)
        body.addView(guide, Ui.lp(this, 4, 0, 4, 0))

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            MonitorService.sync(this)
        } catch (e: Exception) {
        }
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    private fun refresh() {
        val events = EventStore.list(this)
        val on = Prefs.watchOn(this)
        val watching = on && events.isNotEmpty()
        val last = events.maxOfOrNull { it.lastMs } ?: 0L

        banner.text = if (watching) {
            "감시 중 · " + Prefs.intervalSec(this) + "초마다 확인" +
                (if (last > 0) " · 마지막 " + fmt.format(Date(last)) else "")
        } else if (events.isEmpty()) {
            "등록된 이벤트가 없습니다"
        } else {
            "감시 꺼짐"
        }
        banner.background = Ui.rounded(this, if (watching) Ui.PURPLE else Ui.GRAY, 12)

        watchSwitch.isChecked = on
        intervalText.text = Prefs.intervalSec(this).toString() + "초"

        list.removeAllViews()
        for (ev in events) list.addView(eventCard(ev), Ui.lp(this, 0, 0, 0, 8))

        checks.removeAllViews()
        checks.addView(checkRow("알림 허용", Perms.notificationsOk(this)) {
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
            } else {
                val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                i.putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                startActivity(i)
            }
        })
        checks.addView(checkRow("잠금 화면에서 알람 화면 띄우기", Perms.fullScreenOk(this)) {
            val i = Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT")
            i.data = Uri.parse("package:" + packageName)
            try {
                startActivity(i)
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + packageName)))
            }
        })
        checks.addView(checkRow("배터리 사용 제한 없음", Perms.batteryOk(this)) {
            val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            i.data = Uri.parse("package:" + packageName)
            try {
                startActivity(i)
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        })
    }

    private fun eventCard(ev: EventItem): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = Ui.outlined(this, Ui.WHITE, Color_LINE, 12)
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12))

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        val name = if (ev.title.isNotEmpty()) ev.title else "이벤트 " + ev.eventNo
        top.addView(Ui.text(this, name, 16f, Ui.BLACK, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val del = Ui.text(this, "삭제", 13f, Ui.RED)
        del.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4))
        del.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("이벤트 삭제")
                .setMessage(name + " 감시를 그만할까요?")
                .setPositiveButton("삭제") { _, _ ->
                    OpenAlarm.cancel(this, ev)
                    EventStore.remove(this, ev.eventNo)
                    try {
                        MonitorService.sync(this)
                    } catch (e: Exception) {
                    }
                    refresh()
                }
                .setNegativeButton("취소", null)
                .show()
        }
        top.addView(del)
        card.addView(top)

        card.addView(Ui.text(this, "이벤트 번호 " + ev.eventNo +
            (if (ev.lastMs > 0) " · " + fmt.format(Date(ev.lastMs)) + " 확인" else ""), 12f, Ui.GRAY),
            Ui.lp(this, 0, 2, 0, 8))

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        if (ev.lastMs == 0L) {
            row.addView(pill("확인 대기 중", Ui.GRAY_LIGHT, Ui.GRAY))
        } else if (ev.total > 0) {
            row.addView(pill("사용완료 " + ev.sold + " / " + ev.total, Ui.GRAY_LIGHT, Ui.GRAY))
            if (ev.sold < ev.total) {
                val p = pill("사용 가능 " + (ev.total - ev.sold) + "개", Ui.PURPLE, Ui.WHITE)
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.leftMargin = Ui.dp(this, 6)
                row.addView(p, lp)
            }
        }
        if (ev.fails > 0 || ev.note.isNotEmpty()) {
            val p = pill(if (ev.note.isNotEmpty()) ev.note else "연결 실패", Ui.PURPLE_LIGHT, Ui.RED)
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            if (row.childCount > 0) lp.leftMargin = Ui.dp(this, 6)
            row.addView(p, lp)
        }
        card.addView(row)

        val opens = OpenTimes.decode(ev.opens)
        val now = System.currentTimeMillis()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.background = Ui.rounded(this, Ui.PURPLE_LIGHT, 10)
        box.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10))

        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(Ui.text(this, "오픈 알람 (10분 전)", 14f, Ui.BLACK, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val sw = Switch(this)
        sw.isChecked = ev.alarmOn
        sw.setOnCheckedChangeListener { v, on ->
            if (v.isPressed) {
                ev.alarmOn = on
                EventStore.update(this, ev)
                OpenAlarm.schedule(this, ev)
                refresh()
            }
        }
        head.addView(sw)
        box.addView(head)

        if (opens.isEmpty()) {
            box.addView(Ui.text(this,
                if (ev.lastMs == 0L) "오픈 시각을 읽는 중입니다" else "페이지에서 오픈 시각을 찾지 못했습니다",
                12f, Ui.GRAY), Ui.lp(this, 0, 4, 0, 0))
        } else {
            for (o in opens) {
                val at = o.ms - OpenTimes.LEAD_MS
                val state = if (o.ms <= now) "지남"
                else if (!ev.alarmOn) "알람 꺼짐"
                else if (at <= now) "알람 시간 지남"
                else "알람 " + OpenTimes.hm(at)
                val t = Ui.text(this, OpenTimes.fmt(o.ms) + "  " + o.label + "  ·  " + state, 12f,
                    if (o.ms > now && ev.alarmOn && at > now) Ui.PURPLE_DARK else Ui.GRAY)
                box.addView(t, Ui.lp(this, 0, 4, 0, 0))
            }
        }
        card.addView(box, Ui.lp(this, 0, 10, 0, 0))
        return card
    }

    private fun pill(t: String, bg: Int, fg: Int): TextView {
        val v = Ui.text(this, t, 12f, fg)
        v.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5))
        v.background = Ui.rounded(this, bg, 8)
        return v
    }

    private fun checkRow(label: String, ok: Boolean, action: () -> Unit): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6))
        r.addView(Ui.text(this, label, 14f, Ui.BLACK),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (ok) {
            r.addView(Ui.text(this, "완료", 13f, Ui.GREEN, true))
        } else {
            val b = Ui.button(this, "설정하기", Ui.PURPLE, Ui.WHITE)
            b.minHeight = Ui.dp(this, 36)
            b.minimumHeight = Ui.dp(this, 36)
            b.textSize = 13f
            b.setOnClickListener { action() }
            r.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 38)))
        }
        return r
    }

    companion object {
        private val Color_LINE: Int = android.graphics.Color.parseColor("#E1DDF0")
        private val Color_DASH: Int = android.graphics.Color.parseColor("#B9A8EC")
    }
}
