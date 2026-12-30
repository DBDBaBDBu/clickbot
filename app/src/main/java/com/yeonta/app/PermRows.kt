package com.yeonta.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout

object PermRows {

    fun openNotificationSettings(act: Activity) {
        val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        i.putExtra(Settings.EXTRA_APP_PACKAGE, act.packageName)
        try {
            act.startActivity(i)
        } catch (e: Exception) {
            act.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + act.packageName)))
        }
    }

    fun banner(act: Activity): View? {
        if (Perms.notificationsOk(act)) return null
        val box = LinearLayout(act)
        box.orientation = LinearLayout.VERTICAL
        box.background = Ui.rounded(act, Ui.RED, 12)
        box.setPadding(Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 14), Ui.dp(act, 12))
        box.addView(Ui.text(act, "알림이 꺼져 있어요. 켜야 알람이 울려요", 14f, Ui.WHITE, true))
        val b = Ui.button(act, "설정하기", Ui.WHITE, Ui.RED)
        b.setOnClickListener { openNotificationSettings(act) }
        box.addView(b, Ui.lp(act, 0, 8, 0, 0))
        return box
    }

    fun fill(act: Activity, box: LinearLayout, includeBattery: Boolean) {
        box.removeAllViews()
        box.addView(row(act, "알림 허용", Perms.notificationsOk(act)) { openNotificationSettings(act) })
        box.addView(row(act, "잠금 화면에서 알람 화면 띄우기", Perms.fullScreenOk(act)) {
            val i = Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT")
            i.data = Uri.parse("package:" + act.packageName)
            try {
                act.startActivity(i)
            } catch (e: Exception) {
                act.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + act.packageName)))
            }
        })
        if (includeBattery) {
            box.addView(row(act, "배터리 사용 제한 없음", Perms.batteryOk(act)) {
                val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                i.data = Uri.parse("package:" + act.packageName)
                try {
                    act.startActivity(i)
                } catch (e: Exception) {
                    act.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            })
        }
    }

    private fun row(act: Activity, label: String, ok: Boolean, action: () -> Unit): LinearLayout {
        val r = LinearLayout(act)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.setPadding(Ui.dp(act, 4), Ui.dp(act, 6), Ui.dp(act, 4), Ui.dp(act, 6))
        r.addView(Ui.text(act, label, 14f, Ui.TEXT),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (ok) {
            r.addView(Ui.text(act, "완료", 13f, Ui.GREEN, true))
        } else {
            val b = Ui.button(act, "설정하기", Ui.PURPLE, Ui.ON_ACCENT)
            b.minHeight = Ui.dp(act, 36)
            b.minimumHeight = Ui.dp(act, 36)
            b.textSize = 13f
            b.setOnClickListener { action() }
            r.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(act, 38)))
        }
        return r
    }
}
