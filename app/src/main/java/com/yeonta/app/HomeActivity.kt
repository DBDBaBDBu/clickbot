package com.yeonta.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class HomeActivity : Activity() {

    private lateinit var tapStatus: TextView
    private lateinit var ticketStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Ui.WHITE)
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        scroll.addView(root, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(scroll)

        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.gravity = Gravity.CENTER_HORIZONTAL
        header.setBackgroundColor(Ui.BLACK)
        header.setPadding(Ui.dp(this, 20), Ui.dp(this, 36), Ui.dp(this, 20), Ui.dp(this, 24))
        val logo = ImageView(this)
        logo.setImageResource(R.drawable.logo)
        header.addView(logo, LinearLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 120)))
        val sub = Ui.text(this, "자동 터치 · 빵원티켓 알리미", 14f, Ui.WHITE)
        sub.gravity = Gravity.CENTER
        header.addView(sub, Ui.lp(this, 0, 8, 0, 0))
        root.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 28))
        root.addView(body, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val cardTap = card(Ui.BLACK, "연타", "화면의 정해 둔 자리를 초당 여러 번 자동으로 누릅니다.")
        tapStatus = Ui.text(this, "", 13f, Ui.WHITE)
        cardTap.addView(tapStatus, Ui.lp(this, 0, 10, 0, 0))
        cardTap.setOnClickListener { startActivity(Intent(this, TapActivity::class.java)) }
        body.addView(cardTap, Ui.lp(this, 0, 0, 0, 14))

        val cardTicket = card(Ui.PURPLE, "빵원티켓 알리미", "빵원 이벤트에 취소 표가 나오면 알람으로 알려 줍니다.")
        ticketStatus = Ui.text(this, "", 13f, Ui.WHITE)
        cardTicket.addView(ticketStatus, Ui.lp(this, 0, 10, 0, 0))
        cardTicket.setOnClickListener { startActivity(Intent(this, TicketActivity::class.java)) }
        body.addView(cardTicket, Ui.lp(this, 0, 0, 0, 20))

        val ver = Ui.text(this, "연타 ver.03", 12f, Ui.GRAY)
        ver.gravity = Gravity.CENTER
        body.addView(ver, Ui.lp(this, 0, 8, 0, 0))
    }

    override fun onResume() {
        super.onResume()
        val on = YeontaService.instance != null
        tapStatus.text = if (on) "접근성 서비스: 켜짐" else "접근성 서비스: 꺼짐 · 눌러서 설정"
        val n = EventStore.list(this).size
        val watching = Prefs.watchOn(this) && n > 0
        ticketStatus.text = if (watching) "감시 중 · 이벤트 " + n + "개" else if (n > 0) "감시 꺼짐 · 이벤트 " + n + "개" else "등록된 이벤트 없음"
    }

    private fun card(bg: Int, title: String, desc: String): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = Ui.rounded(this, bg, 16)
        c.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20))
        c.addView(Ui.text(this, title, 22f, Ui.WHITE, true))
        c.addView(Ui.text(this, desc, 14f, Ui.WHITE), Ui.lp(this, 0, 6, 0, 0))
        return c
    }
}
