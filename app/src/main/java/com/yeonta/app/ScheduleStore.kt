package com.yeonta.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ScheduleItem(
    val eventNo: String,
    var title: String,
    var opens: String,
    var alarmOn: Boolean,
    var lastMs: Long,
    var note: String
)

object ScheduleStore {
    private const val KEY = "sched"

    @Synchronized
    fun list(c: Context): List<ScheduleItem> {
        val raw = Prefs.getString(c, KEY)
        if (raw.isEmpty()) return emptyList()
        val out = ArrayList<ScheduleItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(ScheduleItem(
                    o.getString("no"),
                    o.optString("title", ""),
                    o.optString("opens", ""),
                    o.optBoolean("alarmOn", true),
                    o.optLong("last", 0L),
                    o.optString("note", "")
                ))
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return out
    }

    @Synchronized
    private fun save(c: Context, items: List<ScheduleItem>) {
        val arr = JSONArray()
        for (e in items) {
            val o = JSONObject()
            o.put("no", e.eventNo)
            o.put("title", e.title)
            o.put("opens", e.opens)
            o.put("alarmOn", e.alarmOn)
            o.put("last", e.lastMs)
            o.put("note", e.note)
            arr.put(o)
        }
        Prefs.putString(c, KEY, arr.toString())
    }

    @Synchronized
    fun add(c: Context, eventNo: String): Boolean {
        val items = ArrayList(list(c))
        if (items.any { it.eventNo == eventNo }) return false
        items.add(ScheduleItem(eventNo, "", "", true, 0L, ""))
        save(c, items)
        return true
    }

    @Synchronized
    fun remove(c: Context, eventNo: String) {
        save(c, list(c).filter { it.eventNo != eventNo })
    }

    @Synchronized
    fun update(c: Context, item: ScheduleItem) {
        val items = ArrayList(list(c))
        val i = items.indexOfFirst { it.eventNo == item.eventNo }
        if (i >= 0) {
            items[i] = item
            save(c, items)
        }
    }

    @Synchronized
    fun get(c: Context, eventNo: String): ScheduleItem? = list(c).firstOrNull { it.eventNo == eventNo }
}
