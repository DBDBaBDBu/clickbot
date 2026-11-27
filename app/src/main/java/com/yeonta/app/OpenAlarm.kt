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

    fun cancel(c: Context, ev: EventItem) {
        val am = c.getSystemService(AlarmManager::class.java)
        for (i in 0 until MAX) {
            try {
                am.cancel(pi(c, ev.eventNo, i))
            } catch (e: Exception) {
            }
        }
    }

    fun schedule(c: Context, ev: EventItem) {
        cancel(c, ev)
        if (!ev.alarmOn) return
        val am = c.getSystemService(AlarmManager::class.java)
        val now = System.currentTimeMillis()
        val show = PendingIntent.getActivity(c, 1, Intent(c, TicketActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        for ((i, o) in OpenTimes.decode(ev.opens).take(MAX).withIndex()) {
            val at = o.ms - OpenTimes.LEAD_MS
            if (at <= now) continue
            try {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi(c, ev.eventNo, i))
            } catch (e: Exception) {
            }
        }
    }

    fun rescheduleAll(c: Context) {
        for (ev in EventStore.list(c)) schedule(c, ev)
    }
}

class OpenAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val no = intent.getStringExtra("no") ?: return
        val idx = intent.getIntExtra("idx", 0)
        val ev = EventStore.list(context).firstOrNull { it.eventNo == no } ?: return
        if (!ev.alarmOn) return
        val o = OpenTimes.decode(ev.opens).getOrNull(idx) ?: return
        val name = if (ev.title.isNotEmpty()) ev.title else "이벤트 " + ev.eventNo
        AlarmController.fire(context, name,
            OpenTimes.fmt(o.ms) + " " + o.label + " (10분 전)",
            "빵원 오픈 10분 전", true)
        try {
            context.startForegroundService(Intent(context, MonitorService::class.java))
        } catch (e: Exception) {
        }
    }
}
