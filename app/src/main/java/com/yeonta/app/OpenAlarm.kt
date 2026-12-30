package com.yeonta.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri

object OpenAlarm {
    private const val MAX = 3

    private fun pi(c: Context, eventNo: String, idx: Int): PendingIntent {
        val i = Intent(c, OpenAlarmReceiver::class.java)
        i.data = Uri.parse("yeonta://open/" + eventNo + "/" + idx)
        i.putExtra("no", eventNo)
        i.putExtra("idx", idx)
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun rings(o: OpenTime): Boolean = o.label.contains("예매")

    fun cancel(c: Context, item: ScheduleItem) {
        val am = c.getSystemService(AlarmManager::class.java)
        for (i in 0 until MAX) {
            try {
                am.cancel(pi(c, item.eventNo, i))
            } catch (e: Exception) {
            }
        }
    }

    fun logOf(c: Context, no: String): String {
        val a = Prefs.getString(c, "ol_" + no)
        val b = Prefs.getString(c, "of_" + no)
        return if (b.isEmpty()) a else if (a.isEmpty()) b else a + "\n" + b
    }

    private fun setLog(c: Context, no: String, v: String) {
        Prefs.putString(c, "ol_" + no, v)
    }

    fun schedule(c: Context, item: ScheduleItem) {
        cancel(c, item)
        val stamp = OpenTimes.hm(System.currentTimeMillis())
        if (!item.alarmOn) {
            setLog(c, item.eventNo, "예약 안 함: 알람 스위치 꺼짐 (확인 " + stamp + ")")
            return
        }
        if (item.opens.isEmpty()) {
            setLog(c, item.eventNo, "예약 안 함: 오픈 시각을 읽지 못함 (확인 " + stamp + ")")
            return
        }
        val am = c.getSystemService(AlarmManager::class.java)
        val now = System.currentTimeMillis()
        val open = Intent(c, HomeActivity::class.java)
        open.putExtra("tab", 1)
        val show = PendingIntent.getActivity(c, 1, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val ok = ArrayList<String>()
        var late = 0
        var err = ""
        for ((i, o) in OpenTimes.decode(item.opens).take(MAX).withIndex()) {
            if (!rings(o)) continue
            val at = o.ms - OpenTimes.LEAD_MS
            if (at <= now) {
                late++
                continue
            }
            try {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi(c, item.eventNo, i))
                ok.add(OpenTimes.fmt(at))
            } catch (e: Exception) {
                err = e.javaClass.simpleName
                try {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(c, item.eventNo, i))
                    ok.add(OpenTimes.fmt(at) + "(대략)")
                    err = ""
                } catch (e2: Exception) {
                    err = err + "/" + e2.javaClass.simpleName
                }
            }
        }
        val msg = StringBuilder()
        if (ok.isNotEmpty()) msg.append("예약됨: ").append(ok.joinToString(", "))
        else msg.append("예약된 알람 없음")
        if (late > 0) msg.append(" · 시간 지난 ").append(late).append("건 제외")
        if (err.isNotEmpty()) msg.append(" · 오류 ").append(err)
        msg.append(" (확인 ").append(stamp).append(")")
        setLog(c, item.eventNo, msg.toString())
    }

    fun rescheduleAll(c: Context) {
        for (it in ScheduleStore.list(c)) schedule(c, it)
    }
}

class OpenAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val no = intent.getStringExtra("no") ?: return
        val idx = intent.getIntExtra("idx", 0)
        val at = OpenTimes.hm(System.currentTimeMillis())
        val item = ScheduleStore.get(context, no)
        if (item == null) {
            Prefs.putString(context, "of_" + no, "알람 시각 도착 " + at + " · 건너뜀: 일정 없음")
            return
        }
        if (!item.alarmOn) {
            Prefs.putString(context, "of_" + no, "알람 시각 도착 " + at + " · 건너뜀: 스위치 꺼짐")
            return
        }
        val o = OpenTimes.decode(item.opens).getOrNull(idx)
        if (o == null) {
            Prefs.putString(context, "of_" + no, "알람 시각 도착 " + at + " · 건너뜀: 오픈 시각 정보 없음")
            return
        }
        Prefs.putString(context, "of_" + no, "마지막 울림 " + at)
        val name = if (item.title.isNotEmpty()) item.title else "이벤트 " + item.eventNo
        AlarmController.fire(context, name,
            OpenTimes.fmt(o.ms) + " " + o.label,
            "빵원 오픈 3분 전", "clock")
        try {
            context.startForegroundService(Intent(context, MonitorService::class.java))
        } catch (e: Exception) {
        }
    }
}
