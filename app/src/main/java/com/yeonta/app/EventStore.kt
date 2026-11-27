package com.yeonta.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class EventItem(
    val eventNo: String,
    var title: String,
    var total: Int,
    var sold: Int,
    var lastMs: Long,
    var fails: Int,
    var alerted: Boolean,
    var note: String,
    var opens: String = "",
    var alarmOn: Boolean = true
)

object EventStore {
    private const val KEY = "events"

    @Synchronized
    fun list(c: Context): List<EventItem> {
        val raw = Prefs.getString(c, KEY)
        if (raw.isEmpty()) return emptyList()
        val out = ArrayList<EventItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(EventItem(
                    o.getString("no"),
                    o.optString("title", ""),
                    o.optInt("total", 0),
                    o.optInt("sold", 0),
                    o.optLong("last", 0L),
                    o.optInt("fails", 0),
                    o.optBoolean("alerted", false),
                    o.optString("note", ""),
                    o.optString("opens", ""),
                    o.optBoolean("alarmOn", true)
                ))
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return out
    }

    @Synchronized
    private fun save(c: Context, items: List<EventItem>) {
        val arr = JSONArray()
        for (e in items) {
            val o = JSONObject()
            o.put("no", e.eventNo)
            o.put("title", e.title)
            o.put("total", e.total)
            o.put("sold", e.sold)
            o.put("last", e.lastMs)
            o.put("fails", e.fails)
            o.put("alerted", e.alerted)
            o.put("note", e.note)
            o.put("opens", e.opens)
            o.put("alarmOn", e.alarmOn)
            arr.put(o)
        }
        Prefs.putString(c, KEY, arr.toString())
    }

    @Synchronized
    fun add(c: Context, eventNo: String): Boolean {
        val items = ArrayList(list(c))
        if (items.any { it.eventNo == eventNo }) return false
        items.add(EventItem(eventNo, "", 0, 0, 0L, 0, false, ""))
        save(c, items)
        return true
    }

    @Synchronized
    fun remove(c: Context, eventNo: String) {
        save(c, list(c).filter { it.eventNo != eventNo })
    }

    @Synchronized
    fun update(c: Context, item: EventItem) {
        val items = ArrayList(list(c))
        val i = items.indexOfFirst { it.eventNo == item.eventNo }
        if (i >= 0) {
            items[i] = item
            save(c, items)
        }
    }
}
