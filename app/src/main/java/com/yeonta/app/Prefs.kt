package com.yeonta.app

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    const val MODE_INFINITE = 0
    const val MODE_TIME = 1
    const val MODE_COUNT = 2

    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("yeonta", Context.MODE_PRIVATE)

    fun cps(c: Context): Int = sp(c).getInt("cps", 10).coerceIn(1, 30)
    fun setCps(c: Context, v: Int) = sp(c).edit().putInt("cps", v.coerceIn(1, 30)).apply()

    fun circles(c: Context): Int = sp(c).getInt("circles", 2).coerceIn(1, 2)
    fun setCircles(c: Context, v: Int) = sp(c).edit().putInt("circles", v.coerceIn(1, 2)).apply()

    fun mode(c: Context): Int = sp(c).getInt("mode", MODE_INFINITE).coerceIn(0, 2)
    fun setMode(c: Context, v: Int) = sp(c).edit().putInt("mode", v.coerceIn(0, 2)).apply()

    fun timeSec(c: Context): Int = sp(c).getInt("timeSec", 30).coerceIn(1, 86399)
    fun setTimeSec(c: Context, v: Int) = sp(c).edit().putInt("timeSec", v.coerceIn(1, 86399)).apply()

    fun count(c: Context): Int = sp(c).getInt("count", 100).coerceIn(1, 100000)
    fun setCount(c: Context, v: Int) = sp(c).edit().putInt("count", v.coerceIn(1, 100000)).apply()

    fun circleX(c: Context, i: Int, def: Int): Int = sp(c).getInt("cx$i", def)
    fun circleY(c: Context, i: Int, def: Int): Int = sp(c).getInt("cy$i", def)
    fun setCirclePos(c: Context, i: Int, x: Int, y: Int) =
        sp(c).edit().putInt("cx$i", x).putInt("cy$i", y).apply()


    fun watchOn(c: Context): Boolean = sp(c).getBoolean("watchOn", true)
    fun setWatchOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("watchOn", v).apply()

    fun intervalSec(c: Context): Int = sp(c).getInt("intervalSec", 15).coerceIn(10, 60)
    fun setIntervalSec(c: Context, v: Int) = sp(c).edit().putInt("intervalSec", v.coerceIn(10, 60)).apply()

    fun getString(c: Context, key: String): String = sp(c).getString(key, "") ?: ""
    fun putString(c: Context, key: String, v: String) = sp(c).edit().putString(key, v).apply()

    fun describe(c: Context): String {
        val base = "초당 " + cps(c) + "회"
        return when (mode(c)) {
            MODE_TIME -> base + " · " + formatTime(timeSec(c)) + " 동안"
            MODE_COUNT -> base + " · " + count(c) + "회까지"
            else -> base + " · 무한 반복"
        }
    }

    fun formatTime(sec: Int): String {
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return String.format("%02d:%02d:%02d", h, m, s)
    }
}
