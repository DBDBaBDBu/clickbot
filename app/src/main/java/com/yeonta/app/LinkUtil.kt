package com.yeonta.app

import android.content.ClipboardManager
import android.content.Context

object LinkUtil {
    private val NO = Regex("eventNo=(\\d+)")

    fun eventNo(text: String?): String? {
        if (text == null) return null
        return NO.find(text)?.groupValues?.get(1)
    }

    fun clipText(c: Context): String {
        return try {
            val cm = c.getSystemService(ClipboardManager::class.java)
            val clip = cm.primaryClip
            if (clip == null || clip.itemCount == 0) "" else (clip.getItemAt(0).coerceToText(c)?.toString() ?: "")
        } catch (e: Exception) {
            ""
        }
    }

    fun clipEventNo(c: Context): String? = eventNo(clipText(c))
}
