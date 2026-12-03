package com.yeonta.app

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL

object Poller {
    private const val UA = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
    private const val FAIL_NOTICE_AT = 8

    fun eventUrl(eventNo: String): String = "https://m.megabox.co.kr/event/detail?eventNo=" + eventNo

    fun fetch(eventNo: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(eventUrl(eventNo)).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 10000
            conn.setRequestProperty("User-Agent", UA)
            conn.setRequestProperty("Accept-Language", "ko-KR,ko;q=0.9")
            conn.setRequestProperty("Cache-Control", "no-cache")
            if (conn.responseCode != 200) null
            else conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun checkOne(c: Context, ev: EventItem, force: Boolean = false): EventItem {
        if (!force && !Prefs.inWatchWindow(c)) return ev
        val html = fetch(ev.eventNo)
        val r = if (html == null) null else TicketParser.parse(html)
        val now = System.currentTimeMillis()

        if (r == null) {
            ev.fails += 1
            ev.note = if (html == null) "연결 실패" else "페이지 형식 확인 불가"
            ev.lastMs = now
            if (ev.fails == FAIL_NOTICE_AT) {
                AlarmController.notifyInfo(c, "감시에 문제가 있습니다",
                    (if (ev.title.isNotEmpty()) ev.title else "이벤트 " + ev.eventNo) + " · " + ev.note + " (계속 시도 중)")
            }
            EventStore.update(c, ev)
            return ev
        }

        if (r.title.isNotEmpty()) ev.title = r.title
        ev.fails = 0
        ev.lastMs = now

        if (r.opens.isNotEmpty()) {
            ev.opens = OpenTimes.encode(r.opens)
        }
        val firstOpen = OpenTimes.decode(ev.opens).minOfOrNull { it.ms }

        var avail: Boolean
        var detail: String
        if (r.total == 0) {
            if (ev.total > 0) {
                avail = true
                ev.note = "페이지 형식이 바뀌었습니다. 직접 확인해 보세요."
                detail = ev.note
            } else {
                avail = false
                ev.note = "쿠폰 정보 없음"
                detail = ""
            }
        } else {
            ev.total = r.total
            ev.sold = r.sold
            avail = r.sold < r.total
            ev.note = ""
            detail = "쿠폰 " + (r.total - r.sold) + "개 사용 가능 (전체 " + r.total + "개)"
        }

        if (firstOpen != null && now < firstOpen) {
            // 오픈 전에는 취소표 알람을 울리지 않는다.
            avail = false
        }

        if (avail && !ev.alerted) {
            ev.alerted = true
            AlarmController.fire(c, if (ev.title.isNotEmpty()) ev.title else "이벤트 " + ev.eventNo, detail,
                "빵원 풀렸어요", "ticket", if (r.total > 0) (r.total - r.sold).toString() else "")
            if (Prefs.bookOn(c)) YeontaService.instance?.book(ev.eventNo, true)
        } else if (!avail) {
            ev.alerted = false
        }
        EventStore.update(c, ev)
        return ev
    }

    fun refreshSchedule(c: Context, target: ScheduleItem) {
        val html = fetch(target.eventNo)
        val now = System.currentTimeMillis()
        val item = ScheduleStore.get(c, target.eventNo) ?: return
        item.lastMs = now
        if (html == null) {
            item.note = "연결 실패"
            ScheduleStore.update(c, item)
            return
        }
        val t = TicketParser.title(html)
        if (t.isNotEmpty()) item.title = t
        val opens = OpenTimes.parse(html, now)
        if (opens.isNotEmpty()) {
            item.opens = OpenTimes.encode(opens)
            item.note = ""
        } else if (item.opens.isEmpty()) {
            item.note = "페이지에서 오픈 시각을 찾지 못했습니다"
        }
        ScheduleStore.update(c, item)
        OpenAlarm.schedule(c, item)
    }

    fun pollAll(c: Context) {
        for (ev in EventStore.list(c)) {
            checkOne(c, ev, true)
        }
    }
}
