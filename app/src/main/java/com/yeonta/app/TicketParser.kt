package com.yeonta.app

data class ParseResult(val title: String, val total: Int, val sold: Int, val opens: List<OpenTime> = emptyList())

object TicketParser {
    private val TITLE = Regex("class=\"n1\">([^<]*)<")
    private val ZEC_RATE = Regex("var cponRate = _\\.toNumber\\('(\\d*)'\\)")
    private val COUPON_TAG = Regex("coupon '\\+type\\+'")
    private const val SOLD = ">사용완료<"

    fun title(html: String): String = TITLE.find(html)?.groupValues?.get(1)?.trim() ?: ""

    fun parse(html: String, nowMs: Long = System.currentTimeMillis()): ParseResult? {
        val r = parseCoupons(html) ?: return null
        return ParseResult(r.title, r.total, r.sold, OpenTimes.parse(html, nowMs))
    }

    private fun parseCoupons(html: String): ParseResult? {
        if (!html.contains("sbscTyCd")) return null
        val title = TITLE.find(html)?.groupValues?.get(1)?.trim() ?: ""

        val zecpStart = html.indexOf("sbscTyCd == 'ZECP'")
        if (zecpStart >= 0) {
            var zecpEnd = html.indexOf("function fn_preAgree", zecpStart)
            if (zecpEnd < 0) zecpEnd = minOf(html.length, zecpStart + 20000)
            val block = html.substring(zecpStart, zecpEnd)
            val total = COUPON_TAG.findAll(block).count()
            if (total > 0) {
                val sold = countOf(block, SOLD)
                return ParseResult(title, total, minOf(sold, total))
            }
        }

        val rate = ZEC_RATE.find(html)?.groupValues?.get(1) ?: ""
        if (rate.isNotEmpty()) {
            val r = rate.toIntOrNull() ?: return null
            return ParseResult(title, 1, if (r >= 100) 1 else 0)
        }
        return ParseResult(title, 0, 0)
    }

    private fun countOf(text: String, needle: String): Int {
        var n = 0
        var i = text.indexOf(needle)
        while (i >= 0) {
            n++
            i = text.indexOf(needle, i + needle.length)
        }
        return n
    }
}
