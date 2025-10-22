package com.example.autoclicker.presentation


import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import com.example.autoclicker.domain.AutoClickUseCase
import com.example.autoclicker.services.OverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AutoClickViewModel(
    private val autoClickUseCase: AutoClickUseCase
) : ViewModel() {

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    fun toggleClicking(context: Context) {
        if (isRunning.value) {
            context.stopService(Intent(context, OverlayService::class.java))
        } else {
            context.startService(Intent(context, OverlayService::class.java))
        }
        _isRunning.value = !_isRunning.value
    }

}
