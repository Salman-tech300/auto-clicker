package com.example.autoclicker.presentation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.autoclicker.presentation.utils.sharingValues
import com.example.autoclicker.services.AutoClickerService
import com.example.autoclicker.services.OverlayService
import java.util.logging.Logger

class UnifiedBroadCastReciever : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action
        Log.d("UnifiedReceiver", "📡 Received broadcast: $action")

        if (AutoClickerService.instance == null) {
            Log.w("UnifiedReceiver", "❌ Service null — cannot forward $action")
            return
        }

        AutoClickerService.instance?.onReceiveIntent(action, intent)
        Log.d("UnifiedReceiver", "✅ Forwarded $action to AutoClickerService")
    }
}

