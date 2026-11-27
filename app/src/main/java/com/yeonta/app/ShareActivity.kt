package com.yeonta.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class ShareActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent?.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        val no = Regex("eventNo=(\\d+)").find(text)?.groupValues?.get(1)
        if (no == null) {
            Toast.makeText(this, "이벤트 번호를 찾지 못했습니다. 이벤트 상세 화면의 공유 버튼으로 보내 주세요.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val added = EventStore.add(this, no)
        Prefs.setWatchOn(this, true)
        try {
            MonitorService.sync(this)
        } catch (e: Exception) {
            Toast.makeText(this, "감시를 시작하지 못했습니다. 연타 앱에서 켜 주세요.", Toast.LENGTH_LONG).show()
        }
        Toast.makeText(this,
            if (added) "빵원 이벤트 등록됨 · 감시 시작" else "이미 등록된 이벤트입니다",
            Toast.LENGTH_SHORT).show()
        if (!Perms.allOk(this)) {
            startActivity(Intent(this, TicketActivity::class.java))
        }
        finish()
    }
}
