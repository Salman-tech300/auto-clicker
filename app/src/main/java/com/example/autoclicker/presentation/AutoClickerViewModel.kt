/*
package com.example.autoclicker.presentation

import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import com.example.autoclicker.domain.TogglePremiumFeatureUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AutoClickerViewModel(
    private val togglePremiumFeatureUseCase: TogglePremiumFeatureUseCase
) : ViewModel() {

    private val _currentScreen = MutableStateFlow(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen

    private val _premiumOptions = mutableStateMapOf(
        "Game Mode" to false,
        "Script Timer" to false,
        "One-click script switch" to false,
        "Folded Controller Bar" to false,
        "Horizontal Controller Bar" to false
    )
    val premiumOptions: Map<String, Boolean> get() = _premiumOptions

    fun updateScreen(screen: Screen) {
        _currentScreen.value = screen
    }

    fun toggleOption(option: String) {
        val current = _premiumOptions[option] ?: false
        _premiumOptions[option] = togglePremiumFeatureUseCase(current)
    }
}
*/
