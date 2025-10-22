package com.example.autoclicker.data


import android.content.Context
import android.content.Intent
import com.example.autoclicker.domain.AutoClickUseCase

class AutoClickRepositoryImpl(private val context: Context) : AutoClickUseCase {

    override fun startClicking() {
        sendBroadcast(true)
    }

    override fun stopClicking() {
        sendBroadcast(false)
    }

    private fun sendBroadcast(start: Boolean) {
        val intent = Intent("AUTO_CLICKER_TOGGLE")
        intent.putExtra("start", start)
        context.sendBroadcast(intent)
    }
}
