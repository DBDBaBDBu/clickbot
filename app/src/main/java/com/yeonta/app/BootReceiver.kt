package com.yeonta.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            OpenAlarm.rescheduleAll(context)
        } catch (e: Exception) {
        }
        try {
            MonitorService.sync(context)
        } catch (e: Exception) {
        }
    }
}
