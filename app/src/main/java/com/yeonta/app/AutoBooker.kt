package com.yeonta.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Display
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Calendar

/**
 * 취소표 감지 후 메가박스 앱 화면의 글자를 읽어 좌석 선택까지만 진행한다.
 * 결제 버튼은 절대 누르지 않는다.
 */
class AutoBooker(private val svc: YeontaService) {

    private class T(val text: String, val rect: Rect, val node: AccessibilityNodeInfo)

    private val h = Handler(Looper.getMainLooper())

    @Volatile
    var active = false
        private set

    private var eventNo: String? = null
    private var startMs = 0L
    private var lastKey = ""
    private var sameCount = 0
    private var couponDone = false
    private var dlgCount = 0
    private var theaterClicked = false
    private var dIdx = 0
    private var tabClicked = false
    private var emptyWait = 0
    private var curDow = 0
    private var curIsToday = false
    private var pendingSeat = -1
    private var backCount = 0
    private var busy = false
    private val tried = HashSet<String>()
    private val seatTried = HashSet<Int>()
    private var wl: PowerManager.WakeLock? = null
    private var megaPkg: String? = null

    private val timeRx = Regex("^\\d{1,2}:\\d{2}$")
    private val seatRx = Regex("^[A-Z]\\d{1,2}$")
    private val labelRx = Regex("^(?:[0-9.]+\\s*)?(오늘|내일|[월화수목금토일])$")

    fun start(eventNo: String?, launch: Boolean) {
        if (active) return
        active = true
        this.eventNo = eventNo
        startMs = SystemClock.uptimeMillis()
        lastKey = ""
        sameCount = 0
        couponDone = false
        dlgCount = 0
        theaterClicked = false
        dIdx = 0
        tabClicked = false
        emptyWait = 0
        pendingSeat = -1
        backCount = 0
        busy = false
        tried.clear()
        seatTried.clear()
        try {
            val pm = svc.getSystemService(PowerManager::class.java)
            @Suppress("DEPRECATION")
            val w = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "yeonta:book")
            w.acquire(200000L)
            wl = w
        } catch (e: Exception) {
        }
        if (launch) launchMega(eventNo)
        h.postDelayed({ tick() }, if (launch) 3000L else 300L)
    }

    fun cancel() {
        if (!active) return
        active = false
        h.removeCallbacksAndMessages(null)
        releaseWake()
    }

    fun onPowerButton() {
        if (!active) return
        h.postDelayed({ wake(10000L) }, 500L)
    }

    private fun wake(ms: Long) {
        try {
            val pm = svc.getSystemService(PowerManager::class.java)
            @Suppress("DEPRECATION")
            val w = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "yeonta:book2")
            w.acquire(ms)
        } catch (e: Exception) {
        }
    }

    private fun releaseWake() {
        try {
            val w = wl
            if (w != null && w.isHeld) w.release()
        } catch (e: Exception) {
        }
        wl = null
    }

    private fun mega(): String? {
        if (megaPkg == null) megaPkg = AlarmController.megaboxIntent(svc)?.component?.packageName
        return megaPkg
    }

    private fun launchMega(eventNo: String?) {
        var ok = false
        if (eventNo != null) {
            try {
                val i = Intent(Intent.ACTION_VIEW, Uri.parse(Poller.eventUrl(eventNo)))
                val p = mega()
                if (p != null) i.setPackage(p)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                svc.startActivity(i)
                ok = true
            } catch (e: Exception) {
            }
        }
        if (!ok) {
            try {
                val i = AlarmController.megaboxIntent(svc)
                if (i != null) svc.startActivity(i)
            } catch (e: Exception) {
            }
        }
    }

    private fun next(ms: Long) {
        if (active) h.postDelayed({ tick() }, ms)
    }

    private fun mark(key: String) {
        if (key == lastKey) sameCount++ else {
            lastKey = key
            sameCount = 0
        }
        if (sameCount >= 8) finish(false, "같은 화면에서 더 진행되지 않습니다 (" + key + ")")
    }

    private fun finish(ok: Boolean, msg: String) {
        if (!active) return
        active = false
        h.removeCallbacksAndMessages(null)
        releaseWake()
        val ev = EventStore.list(svc).firstOrNull { it.eventNo == eventNo }
        val name = if (ev != null && ev.title.isNotEmpty()) ev.title else "이벤트 " + (eventNo ?: "")
        AlarmController.fire(svc, name, msg, if (ok) "좌석 선택 완료" else "예매 진행 멈춤", "ticket", "")
    }

    private fun collect(n: AccessibilityNodeInfo?, out: ArrayList<T>, depth: Int) {
        if (n == null || depth > 45) return
        val t = (n.text?.toString() ?: n.contentDescription?.toString() ?: "").trim()
        if (t.isNotEmpty()) {
            val r = Rect()
            n.getBoundsInScreen(r)
            out.add(T(t, r, n))
        }
        for (i in 0 until n.childCount) collect(n.getChild(i), out, depth + 1)
    }

    private fun click(t: T): Boolean {
        var n: AccessibilityNodeInfo? = t.node
        var d = 0
        while (n != null && d < 6) {
            if (n.isClickable && n.isEnabled) {
                if (n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            }
            n = n.parent
            d++
        }
        val r = t.rect
        if (r.width() > 0 && r.height() > 0) {
            svc.tap(r.exactCenterX(), r.exactCenterY())
            return true
        }
        return false
    }

    private fun tick() {
        if (!active) return
        if (busy) {
            next(400L)
            return
        }
        val now = SystemClock.uptimeMillis()
        if (now - startMs > 150000L) {
            finish(false, "시간 초과 (150초)")
            return
        }
        val dm = svc.resources.displayMetrics
        val sh = dm.heightPixels
        val root = svc.rootInActiveWindow
        val list = ArrayList<T>()
        val pkg = root?.packageName?.toString() ?: ""
        val mp = mega()
        if (root != null && mp != null && pkg == mp) collect(root, list, 0)

        fun has(s: String): Boolean = list.any { it.text.contains(s) }

        if (has("할인적용") && has("결제수단")) {
            finish(true, "결제 화면입니다. 직접 결제해 주세요.")
            return
        }
        if (backCount > 0 && has("나가") ) {
            val ok = list.firstOrNull { it.text == "확인" }
            if (ok != null) {
                click(ok)
                mark("leave")
                next(1000L)
                return
            }
        }
        if (has("쿠폰 다운로드 후 예매 가능합니다")) {
            dlgCount++
            if (dlgCount >= 3) {
                finish(false, "쿠폰을 받지 못했습니다. 취소표가 이미 사라졌을 수 있습니다.")
                return
            }
            couponDone = false
            val ok = list.firstOrNull { it.text == "확인" }
            if (ok != null) click(ok)
            mark("dlg")
            next(1200L)
            return
        }
        val person = list.firstOrNull { it.text.startsWith("동의하고 좌석선택") }
        if (person != null) {
            click(person)
            mark("person")
            next(1500L)
            return
        }
        val seatCount = list.count { seatRx.matches(it.text) }
        if (seatCount >= 10) {
            doSeat(list, sh, dm.widthPixels)
            return
        }
        if (has("이벤트 예매") && (has("극장변경") || list.any { timeRx.matches(it.text) })) {
            doSchedule(list, sh)
            return
        }
        if (has("지금 빵티로 예매하기")) {
            doEvent(list, sh)
            return
        }
        if (now - startMs > 25000L) {
            finish(false, "메가박스 이벤트 화면을 찾지 못했습니다. 이벤트 화면을 열어 둔 뒤 다시 시도해 주세요.")
            return
        }
        next(700L)
    }

    private fun doEvent(list: ArrayList<T>, sh: Int) {
        if (couponDone) {
            val ok = list.firstOrNull { it.text == "확인" }
            if (ok != null) {
                click(ok)
                mark("ok")
                next(900L)
                return
            }
        }
        val cp = list.filter { it.text.contains("관람 쿠폰") && it.rect.top > sh * 0.6 }
        val pick = cp.firstOrNull { it.text.contains("빵원") } ?: cp.firstOrNull()
        if (!couponDone && pick != null) {
            click(pick)
            couponDone = true
            mark("coupon")
            next(2000L)
            return
        }
        val go = list.firstOrNull { it.text.contains("지금 빵티로 예매하기") }
        if (go != null) {
            click(go)
            mark("reserve")
            next(1500L)
            return
        }
        next(700L)
    }

    private fun dowOf(label: String): Int {
        val c = Calendar.getInstance()
        return when (label) {
            "오늘" -> c.get(Calendar.DAY_OF_WEEK)
            "내일" -> {
                c.add(Calendar.DAY_OF_MONTH, 1)
                c.get(Calendar.DAY_OF_WEEK)
            }
            "일" -> 1
            "월" -> 2
            "화" -> 3
            "수" -> 4
            "목" -> 5
            "금" -> 6
            else -> 7
        }
    }

    private fun toMin(t: String): Int {
        val p = t.split(":")
        return p[0].toInt() * 60 + p[1].toInt()
    }

    private fun doSchedule(list: ArrayList<T>, sh: Int) {
        val theater = Prefs.theater(svc)
        val chipCount = list.count { it.text == theater }
        if (chipCount < 2 && !theaterClicked) {
            val chip = list.firstOrNull { it.text == theater }
            if (chip == null) {
                finish(false, "극장 '" + theater + "'을(를) 찾지 못했습니다. 메가박스 앱의 극장변경에서 이 극장을 추가해 주세요.")
                return
            }
            click(chip)
            theaterClicked = true
            mark("theater")
            next(1300L)
            return
        }
        theaterClicked = true

        val tabs = ArrayList<Pair<String, T>>()
        for (t in list) {
            if (t.rect.top >= sh * 0.4) continue
            val m = labelRx.find(t.text) ?: continue
            tabs.add(Pair(m.groupValues[1], t))
        }
        tabs.sortBy { it.second.rect.left }
        if (tabs.isEmpty()) {
            emptyWait++
            if (emptyWait > 8) finish(false, "날짜 탭을 찾지 못했습니다.") else next(700L)
            return
        }
        val elig = tabs.filter { Prefs.dayOn(svc, dowOf(it.first)) }
        if (dIdx >= elig.size) {
            finish(false, if (backCount > 0)
                "조건에 맞는 좌석(" + Prefs.seatRow(svc) + "열 중앙, 양옆 비어 있음)이 있는 회차가 없습니다."
            else "조건에 맞는 요일·시간의 회차가 없습니다.")
            return
        }
        val tab = elig[dIdx]
        if (!tabClicked) {
            click(tab.second)
            tabClicked = true
            emptyWait = 0
            curDow = dowOf(tab.first)
            curIsToday = tab.first == "오늘"
            mark("tab")
            next(1400L)
            return
        }
        val th = Prefs.dayMin(svc, curDow)
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val starts = list
            .filter { timeRx.matches(it.text) && it.rect.top > sh * 0.25 }
            .map { Pair(toMin(it.text), it) }
            .filter { it.first >= th }
            .filter { !(curIsToday && it.first < nowMin + 5) }
            .filter { !tried.contains(dIdx.toString() + "|" + it.second.text) }
            .sortedBy { it.first }
        if (starts.isEmpty()) {
            if (emptyWait < 2) {
                emptyWait++
                next(900L)
                return
            }
            dIdx++
            tabClicked = false
            emptyWait = 0
            next(300L)
            return
        }
        val pick = starts[0].second
        tried.add(dIdx.toString() + "|" + pick.text)
        click(pick)
        mark("show")
        next(1600L)
    }

    private fun shot(cb: (Bitmap?) -> Unit) {
        if (Build.VERSION.SDK_INT < 30) {
            cb(null)
            return
        }
        try {
            svc.takeScreenshot(Display.DEFAULT_DISPLAY, svc.mainExecutor,
                object : AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                        var bmp: Bitmap? = null
                        try {
                            val hb = r.hardwareBuffer
                            bmp = Bitmap.wrapHardwareBuffer(hb, r.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false)
                            hb.close()
                        } catch (e: Exception) {
                        }
                        cb(bmp)
                    }

                    override fun onFailure(errorCode: Int) {
                        cb(null)
                    }
                })
        } catch (e: Exception) {
            cb(null)
        }
    }

    private fun colorAt(b: Bitmap, r: Rect): Int {
        val x = (r.left + r.width() * 0.2f).toInt().coerceIn(0, b.width - 1)
        val y = (r.top + r.height() * 0.15f).toInt().coerceIn(0, b.height - 1)
        return b.getPixel(x, y)
    }

    private fun isPurple(c: Int): Boolean =
        Color.blue(c) > 180 && Color.blue(c) > Color.red(c) + 40 && Color.blue(c) > Color.green(c) + 80

    private fun onScreen(r: Rect, sw: Int, sh: Int): Boolean =
        r.left >= 0 && r.right <= sw && r.top >= 0 && r.bottom <= sh * 0.70f

    private fun doSeat(list: ArrayList<T>, sh: Int, sw: Int) {
        val row = Prefs.seatRow(svc)
        val rowRx = Regex("^" + Regex.escape(row) + "(\\d{1,2})$")
        val seats = HashMap<Int, T>()
        for (t in list) {
            val m = rowRx.find(t.text) ?: continue
            seats[m.groupValues[1].toInt()] = t
        }
        if (seats.isEmpty()) {
            finish(false, "좌석 " + row + "열을 찾지 못했습니다.")
            return
        }

        if (pendingSeat >= 0) {
            val n = pendingSeat
            pendingSeat = -1
            val t = seats[n]
            busy = true
            shot { bmp ->
                busy = false
                if (!active) return@shot
                if (bmp == null || t == null) {
                    finish(true, row + n + " 선택함 (선택 여부를 화면으로 확인하지 못했습니다). 5분 안에 결제하세요.")
                } else if (isPurple(colorAt(bmp, t.rect))) {
                    finish(true, row + n + " 선택 완료. 5분 안에 결제하세요.")
                } else {
                    mark("seat-verify")
                    next(300L)
                }
            }
            return
        }

        val all = list.filter { seatRx.matches(it.text) }
        val flags = all.map { it.node.isEnabled }.distinct()
        if (flags.size > 1) {
            pickAndClick(seats, sw, sh) { n -> seats[n]?.node?.isEnabled == true }
            return
        }
        busy = true
        shot { bmp ->
            busy = false
            if (!active) return@shot
            if (bmp == null) {
                finish(false, "좌석이 비었는지 화면으로 확인하지 못했습니다. 직접 좌석을 골라 주세요.")
                return@shot
            }
            val counts = HashMap<Int, Int>()
            for (t in all) {
                if (!onScreen(t.rect, sw, sh)) continue
                val q = colorAt(bmp, t.rect) and 0xF0F0F0
                counts[q] = (counts[q] ?: 0) + 1
            }
            val modal = counts.maxByOrNull { it.value }?.key
            pickAndClick(seats, sw, sh) { n ->
                val t = seats[n]
                if (t == null || modal == null || !onScreen(t.rect, sw, sh)) false
                else (colorAt(bmp, t.rect) and 0xF0F0F0) == modal
            }
        }
    }

    private fun pickAndClick(seats: HashMap<Int, T>, sw: Int, sh: Int, free: (Int) -> Boolean) {
        val nums = seats.keys.sorted()
        val lo = nums.first()
        val hi = nums.last()
        val center = (lo + hi) / 2.0
        val order = nums.sortedBy { Math.abs(it - center) }
        for (n in order) {
            if (seatTried.contains(n)) continue
            val t = seats[n] ?: continue
            if (!onScreen(t.rect, sw, sh)) continue
            if (!free(n)) continue
            val l = n - 1
            val r = n + 1
            if (l >= lo && seats.containsKey(l) && !free(l)) continue
            if (r <= hi && seats.containsKey(r) && !free(r)) continue
            seatTried.add(n)
            if (seatTried.size > 5) break
            click(t)
            pendingSeat = n
            mark("seat")
            next(1000L)
            return
        }
        seatFail("조건에 맞는 좌석(" + Prefs.seatRow(svc) + "열 중앙, 양옆 비어 있음)이 없습니다.")
    }

    private fun seatFail(msg: String) {
        if (backCount < 3 && svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)) {
            backCount++
            seatTried.clear()
            tabClicked = false
            emptyWait = 0
            mark("back")
            next(1500L)
        } else {
            finish(false, msg)
        }
    }
}
