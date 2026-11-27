package com.yeonta.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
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
    private const val AUTO_STOP_MS = 180000L

    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoStop = Runnable { stopAll(appCtx) }
    private var appCtx: Context? = null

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
    fun fire(c: Context, title: String, detail: String, head: String = "빵원 풀렸어요", sticky: Boolean = false) {
        val ctx = c.applicationContext
        appCtx = ctx
        Prefs.putString(ctx, "alarmTitle", title)
        Prefs.putString(ctx, "alarmDetail", detail)
        Prefs.putString(ctx, "alarmHead", head)
        Prefs.putString(ctx, "alarmSticky", if (sticky) "1" else "0")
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
            .setSmallIcon(R.drawable.ic_stat)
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

        startSound(ctx)
        ringing = true
        handler.removeCallbacks(autoStop)
        if (!sticky) handler.postDelayed(autoStop, AUTO_STOP_MS)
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

    private fun startSound(ctx: Context) {
        stopSound()
        try {
            val am = ctx.getSystemService(AudioManager::class.java)
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        } catch (e: Exception) {
        }
        try {
            var uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val mp = MediaPlayer()
            mp.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
            mp.setDataSource(ctx, uri)
            mp.isLooping = true
            mp.prepare()
            mp.start()
            player = mp
        } catch (e: Exception) {
        }
        try {
            val v = ctx.getSystemService(Vibrator::class.java)
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 400), 0))
        } catch (e: Exception) {
        }
    }

    private fun stopSound() {
        try {
            player?.stop()
        } catch (e: Exception) {
        }
        try {
            player?.release()
        } catch (e: Exception) {
        }
        player = null
        try {
            appCtx?.getSystemService(Vibrator::class.java)?.cancel()
        } catch (e: Exception) {
        }
    }

    @Synchronized
    fun stopAll(c: Context?) {
        handler.removeCallbacks(autoStop)
        stopSound()
        ringing = false
        val ctx = c ?: appCtx
        if (ctx != null) {
            ctx.getSystemService(NotificationManager::class.java).cancel(ID_ALARM)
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
