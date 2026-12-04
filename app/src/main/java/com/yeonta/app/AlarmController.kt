package com.yeonta.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator

object AlarmController {
    const val CH_WATCH = "watch"
    const val CH_ALARM = "alarm"
    const val ID_WATCH = 1
    const val ID_ALARM = 2
    const val ID_INFO = 3
    const val ACTION_STOPPED = "com.yeonta.app.ALARM_STOPPED"
    private const val SAFETY_MS = 1800000L

    private val handler = Handler(Looper.getMainLooper())
    private val safety = Runnable { stopAll(appCtx) }
    private var appCtx: Context? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var firedAt = 0L

    @Volatile
    var ringing = false

    fun ensureChannels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CH_WATCH) == null) {
            val ch = NotificationChannel(CH_WATCH, "감시 상태", NotificationManager.IMPORTANCE_LOW)
            ch.setShowBadge(false)
            nm.createNotificationChannel(ch)
        }
        if (nm.getNotificationChannel(CH_ALARM) == null) {
            val ch = NotificationChannel(CH_ALARM, "빵원 알람", NotificationManager.IMPORTANCE_HIGH)
            ch.setSound(null, null)
            ch.enableVibration(false)
            ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            nm.createNotificationChannel(ch)
        }
    }

    fun megaboxIntent(c: Context): Intent? {
        val pm = c.packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        for (ri in pm.queryIntentActivities(q, 0)) {
            val label = ri.loadLabel(pm).toString()
            if (label.contains("메가박스") || label.contains("megabox", true)) {
                val i = pm.getLaunchIntentForPackage(ri.activityInfo.packageName)
                if (i != null) {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return i
                }
            }
        }
        return null
    }

    @Synchronized
    fun fire(c: Context, title: String, detail: String, head: String, kind: String, badge: String = "") {
        val ctx = c.applicationContext
        appCtx = ctx
        Prefs.putString(ctx, "alarmTitle", title)
        Prefs.putString(ctx, "alarmDetail", detail)
        Prefs.putString(ctx, "alarmHead", head)
        Prefs.putString(ctx, "alarmKind", kind)
        Prefs.putString(ctx, "alarmBadge", badge)
        ensureChannels(ctx)

        val full = Intent(ctx, AlarmActivity::class.java)
        full.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val fullPi = PendingIntent.getActivity(ctx, 10, full, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val open = Intent(ctx, AlarmActivity::class.java)
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        open.putExtra("open", true)
        val openPi = PendingIntent.getActivity(ctx, 11, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val stop = Intent(ctx, AlarmStopReceiver::class.java)
        val stopPi = PendingIntent.getBroadcast(ctx, 12, stop, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val b = Notification.Builder(ctx, CH_ALARM)
            .setSmallIcon(Art.smallIcon(kind))
            .setLargeIcon(Art.largeIcon(kind, badge))
            .setContentTitle(head + " · " + title)
            .setContentText(if (detail.isEmpty()) "지금 메가박스 앱을 확인하세요" else detail)
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullPi)
            .setFullScreenIntent(fullPi, true)
            .addAction(Notification.Action.Builder(null, "메가박스 앱 열기", openPi).build())
            .addAction(Notification.Action.Builder(null, "알람 끄기", stopPi).build())
        ctx.getSystemService(NotificationManager::class.java).notify(ID_ALARM, b.build())

        firedAt = System.currentTimeMillis()
        startVibration(ctx)
        watchScreenOff(ctx)
        ringing = true
        handler.removeCallbacks(safety)
        handler.postDelayed(safety, SAFETY_MS)
    }

    fun notifyInfo(c: Context, title: String, text: String) {
        ensureChannels(c)
        val b = Notification.Builder(c, CH_ALARM)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
        c.getSystemService(NotificationManager::class.java).notify(ID_INFO, b.build())
    }

    private fun startVibration(ctx: Context) {
        val v = ctx.getSystemService(Vibrator::class.java) ?: return
        val timings = longArrayOf(0, 900, 350, 900, 350, 1600, 800)
        val amps = intArrayOf(0, 255, 0, 255, 0, 255, 0)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        try {
            val effect = if (v.hasAmplitudeControl())
                VibrationEffect.createWaveform(timings, amps, 0)
            else
                VibrationEffect.createWaveform(timings, 0)
            v.vibrate(effect, attrs)
        } catch (e: Exception) {
            try {
                v.vibrate(VibrationEffect.createWaveform(timings, 0))
            } catch (e2: Exception) {
            }
        }
    }

    private fun stopVibration() {
        try {
            appCtx?.getSystemService(Vibrator::class.java)?.cancel()
        } catch (e: Exception) {
        }
    }

    private fun watchScreenOff(ctx: Context) {
        unwatchScreenOff(ctx)
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (System.currentTimeMillis() - firedAt > 1000L) {
                    stopAll(context)
                }
            }
        }
        val f = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        f.addAction("android.media.STREAM_MUTE_CHANGED_ACTION")
        try {
            if (Build.VERSION.SDK_INT >= 33) ctx.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED)
            else ctx.registerReceiver(r, f)
            screenReceiver = r
        } catch (e: Exception) {
        }
    }

    private fun unwatchScreenOff(ctx: Context?) {
        val r = screenReceiver ?: return
        screenReceiver = null
        try {
            ctx?.unregisterReceiver(r)
        } catch (e: Exception) {
        }
    }

    @Synchronized
    fun stopAll(c: Context?) {
        handler.removeCallbacks(safety)
        stopVibration()
        ringing = false
        val ctx = c?.applicationContext ?: appCtx
        unwatchScreenOff(ctx)
        if (ctx != null) {
            ctx.getSystemService(NotificationManager::class.java).cancel(ID_ALARM)
            try {
                ctx.sendBroadcast(Intent(ACTION_STOPPED).setPackage(ctx.packageName))
            } catch (e: Exception) {
            }
        }
    }

    fun canFullScreen(c: Context): Boolean {
        if (Build.VERSION.SDK_INT < 34) return true
        return try {
            val nm = c.getSystemService(NotificationManager::class.java)
            nm.javaClass.getMethod("canUseFullScreenIntent").invoke(nm) as Boolean
        } catch (e: Exception) {
            true
        }
    }
}
