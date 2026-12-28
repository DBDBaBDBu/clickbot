package com.yeonta.app

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MonitorService : Service() {

    @Volatile
    private var running = false
    private var worker: Thread? = null
    private var wake: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AlarmController.ensureChannels(this)
        val n = buildNotice("감시를 시작합니다")
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(AlarmController.ID_WATCH, n, 1073741824)
        } else {
            startForeground(AlarmController.ID_WATCH, n)
        }
        if (!running) {
            running = true
            val pm = getSystemService(PowerManager::class.java)
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "yeonta:monitor")
            wake?.setReferenceCounted(false)
            worker = Thread { loop() }
            worker?.start()
        }
        return START_STICKY
    }

    private fun loop() {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.KOREA)
        var lastResched = 0L
        while (running) {
            val start = System.currentTimeMillis()
            if (start - lastResched > 60000L) {
                lastResched = start
                try {
                    OpenAlarm.rescheduleAll(this)
                } catch (e: Exception) {
                }
            }
            val events = EventStore.list(this)
            if ((events.isEmpty() || !Prefs.watchOn(this)) && !AlarmController.ringing) {
                running = false
                stopSelf()
                break
            }
            try {
                wake?.acquire(120000L)
                for (ev in events) {
                    if (!running) break
                    Poller.checkOne(this, ev)
                }
            } catch (e: Exception) {
            }
            val text = "이벤트 " + events.size + "개 감시 중 · 마지막 확인 " + fmt.format(Date())
            try {
                getSystemService(NotificationManager::class.java)
                    .notify(AlarmController.ID_WATCH, buildNotice(text))
            } catch (e: Exception) {
            }
            val wait = Prefs.intervalSec(this) * 1000L - (System.currentTimeMillis() - start)
            try {
                Thread.sleep(if (wait < 1000L) 1000L else wait)
            } catch (e: InterruptedException) {
                break
            }
        }
        try {
            if (wake?.isHeld == true) wake?.release()
        } catch (e: Exception) {
        }
    }

    private fun buildNotice(text: String): Notification {
        val open = Intent(this, HomeActivity::class.java)
        open.putExtra("tab", 2)
        val pi = PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, AlarmController.CH_WATCH)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("빵원티켓 알리미")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
    }

    override fun onDestroy() {
        running = false
        worker?.interrupt()
        try {
            if (wake?.isHeld == true) wake?.release()
        } catch (e: Exception) {
        }
        super.onDestroy()
    }

    companion object {
        fun sync(c: Context) {
            val want = Prefs.watchOn(c) && EventStore.list(c).isNotEmpty()
            val i = Intent(c, MonitorService::class.java)
            if (want) c.startForegroundService(i) else c.stopService(i)
        }
    }
}
