package com.yeonta.app

import android.view.View

interface Screen {
    fun view(): View
    fun onShow()
    fun onHide()
}
