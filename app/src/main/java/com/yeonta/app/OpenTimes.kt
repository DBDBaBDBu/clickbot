package com.yeonta.app

import java.util.Calendar
import java.util.TimeZone

data class OpenTime(val ms: Long, val label: String)

object OpenTimes {
    const val LEAD_MS = 10 * 60 * 1000L
    private val KST = TimeZone.getTimeZone("Asia/Seoul")
    private const val SP = "(?:\\s|&nbsp;)*"
    private val DATE_TIME = Regex(
        "(\\d{1,2})월" + SP + "(\\d{1,2})일" + SP + "\\([월화수목금토일]\\)" + SP + "(\\d{1,2}):(\\d{2})" + SP + "~")
    private val YEAR_PERIOD = Regex("기간" + SP + "(20\\d{2})\\.(\\d{2})\\.(\\d{2})")
    private val PERIOD_FULL = Regex("기간" + SP + "(20\\d{2})\\.(\\d{2})\\.(\\d{2})" + SP + "\\([월화수목금토일]\\)" + SP + "(\\d{1,2}):(\\d{2})")
    private val ANY_YEAR = Regex("(20\\d{2})\\.\\d{2}\\.\\d{2}")

    fun make(y: Int, mo: Int, d: Int, h: Int, mi: Int): Long {
        val c = Calendar.getInstance(KST)
        c.clear()
        c.set(y, mo - 1, d, h, mi, 0)
        return c.timeInMillis
    }

    fun parse(html: String, nowMs: Long): List<OpenTime> {
        val year = YEAR_PERIOD.find(html)?.groupValues?.get(1)?.toIntOrNull()
            ?: ANY_YEAR.find(html)?.groupValues?.get(1)?.toIntOrNull()
            ?: Calendar.getInstance(KST).apply { timeInMillis = nowMs }.get(Calendar.YEAR)

        val found = ArrayList<OpenTime>()
        for (m in DATE_TIME.findAll(html)) {
            val before = html.substring(maxOf(0, m.range.first - 30), m.range.first)
            val label = when {
                before.contains("다운로드") -> "쿠폰 다운로드 오픈"
                before.contains("예매") -> "예매 시작"
                else -> continue
            }
            val g = m.groupValues
            found.add(OpenTime(make(year, g[1].toInt(), g[2].toInt(), g[3].toInt(), g[4].toInt()), label))
        }

        if (found.isEmpty()) {
            val p = PERIOD_FULL.find(html)
            if (p != null) {
                val g = p.groupValues
                found.add(OpenTime(make(g[1].toInt(), g[2].toInt(), g[3].toInt(), g[4].toInt(), g[5].toInt()), "오픈"))
            }
        }

        // 같은 시각이면 한 건으로 합친다.
        val merged = ArrayList<OpenTime>()
        for (o in found.sortedBy { it.ms }) {
            val last = merged.lastOrNull()
            if (last != null && last.ms == o.ms) {
                if (!last.label.contains(o.label)) {
                    merged[merged.size - 1] = OpenTime(last.ms, last.label + "·" + o.label)
                }
            } else if (merged.none { it.ms == o.ms && it.label == o.label }) {
                merged.add(o)
            }
        }
        return merged.take(3)
    }

    fun encode(list: List<OpenTime>): String =
        list.joinToString(";") { it.ms.toString() + "|" + it.label }

    fun decode(s: String): List<OpenTime> {
        if (s.isEmpty()) return emptyList()
        val out = ArrayList<OpenTime>()
        for (part in s.split(";")) {
            val i = part.indexOf('|')
            if (i <= 0) continue
            val ms = part.substring(0, i).toLongOrNull() ?: continue
            out.add(OpenTime(ms, part.substring(i + 1)))
        }
        return out
    }

    fun dayKey(ms: Long): String {
        val c = Calendar.getInstance(KST)
        c.timeInMillis = ms
        return String.format("%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun hm(ms: Long): String {
        val c = Calendar.getInstance(KST)
        c.timeInMillis = ms
        return String.format("%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    fun fmt(ms: Long): String {
        val c = Calendar.getInstance(KST)
        c.timeInMillis = ms
        val dow = arrayOf("일", "월", "화", "수", "목", "금", "토")[c.get(Calendar.DAY_OF_WEEK) - 1]
        return String.format("%d/%d(%s) %02d:%02d",
            c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), dow,
            c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }
}
