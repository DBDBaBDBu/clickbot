package com.yeonta.app

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager

object Perms {
    fun notificationsOk(c: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        return c.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }

    fun fullScreenOk(c: Context): Boolean = AlarmController.canFullScreen(c)

    fun batteryOk(c: Context): Boolean =
        c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)

    fun allOk(c: Context): Boolean = notificationsOk(c) && fullScreenOk(c) && batteryOk(c)
}
