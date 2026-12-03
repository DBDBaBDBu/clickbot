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


    fun bookOn(c: Context): Boolean = sp(c).getBoolean("bookOn", false)
    fun setBookOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("bookOn", v).apply()

    fun theater(c: Context): String = sp(c).getString("theater", "광명소하") ?: "광명소하"
    fun setTheater(c: Context, v: String) = sp(c).edit().putString("theater", v.trim()).apply()

    fun seatRow(c: Context): String = (sp(c).getString("seatRow", "H") ?: "H").uppercase()
    fun setSeatRow(c: Context, v: String) = sp(c).edit().putString("seatRow", v.trim().uppercase()).apply()

    // dow: Calendar.DAY_OF_WEEK (1=일 … 7=토)
    fun dayOn(c: Context, dow: Int): Boolean = sp(c).getBoolean("dayOn$dow", dow == 1 || dow == 7)
    fun setDayOn(c: Context, dow: Int, v: Boolean) = sp(c).edit().putBoolean("dayOn$dow", v).apply()
    fun dayMin(c: Context, dow: Int): Int = sp(c).getInt("dayMin$dow", 600).coerceIn(0, 1439)
    fun setDayMin(c: Context, dow: Int, v: Int) = sp(c).edit().putInt("dayMin$dow", v.coerceIn(0, 1439)).apply()

    fun winOn(c: Context): Boolean = sp(c).getBoolean("winOn", false)
    fun setWinOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("winOn", v).apply()
    fun winStart(c: Context): Int = sp(c).getInt("winStart", 480).coerceIn(0, 1439)
    fun winEnd(c: Context): Int = sp(c).getInt("winEnd", 1380).coerceIn(0, 1439)
    fun setWinStart(c: Context, v: Int) = sp(c).edit().putInt("winStart", v.coerceIn(0, 1439)).apply()
    fun setWinEnd(c: Context, v: Int) = sp(c).edit().putInt("winEnd", v.coerceIn(0, 1439)).apply()

    fun inWatchWindow(c: Context): Boolean {
        if (!winOn(c)) return true
        val cal = java.util.Calendar.getInstance()
        val now = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val s = winStart(c)
        val e = winEnd(c)
        return if (s == e) true else if (s < e) now in s until e else (now >= s || now < e)
    }

    fun hm(min: Int): String = String.format("%02d:%02d", min / 60, min % 60)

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
