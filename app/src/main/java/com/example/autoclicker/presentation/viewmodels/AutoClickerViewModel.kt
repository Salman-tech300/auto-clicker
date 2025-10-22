package com.example.autoclicker.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.*
import android.widget.ImageView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.autoclicker.R
import kotlinx.coroutines.*
import kotlin.math.atan2
import kotlin.math.hypot

class OverlayViewModel(private val context: Context) : ViewModel() {

    private val prefs = context.getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
    private val scope = viewModelScope

    private var isClicking = false
    private var isSwipeVisible = false
    private var isPlayMode = false

    // ✅ Add helper for Toast logging
    private fun showToast(msg: String) {
        Toast.makeText(context.applicationContext, msg, Toast.LENGTH_SHORT).show()
    }

    // 🔹 Add Click Overlay
    @RequiresApi(Build.VERSION_CODES.O)
    fun addClickOverlay(wm: WindowManager, stack: MutableList<View>) {
        val overlay = LayoutInflater.from(context).inflate(R.layout.overlaywidget1, null)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        params.x = 300
        params.y = 300 + (stack.size * 120)
        wm.addView(overlay, params)
        stack.add(overlay)
        showToast("Added overlay")
    }

    // 🔹 Remove Last Overlay
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    fun removeLastOverlay(wm: WindowManager, stack: MutableList<View>) {
        if (stack.size > 1) {
            val last = stack.removeLast()
            try { wm.removeViewImmediate(last) } catch (_: Exception) {}
            showToast("Removed overlay")
        } else {
            showToast("No overlays to remove")
        }
    }

    // 🔹 Toggle Clicking
    fun toggleClicking(wm: WindowManager, stack: MutableList<View>) {
        isClicking = !isClicking
        Log.d("OverlayVM", "▶️ Toggle clicking = $isClicking")

        if (isClicking) {
            showToast("Auto clicking started")
            startAutoClick()
        } else {
            showToast("Auto clicking stopped")
            stopAutoClick()
        }
    }

    // 🔹 Auto click handling
    private var clickJob: Job? = null

    private fun startAutoClick() {
        val interval = prefs.getInt("click_interval", 2000)
        clickJob = scope.launch(Dispatchers.IO) {
            while (isActive && isClicking) {
                val intent = Intent("AUTO_CLICKER_TOGGLE").apply {
                    putExtra("start", true)
                    putExtra("click", true)
                }
                context.sendBroadcast(intent)
                Log.d("OverlayVM", "✅ Auto click triggered")
                delay(interval.toLong())
            }
        }
    }

    private fun stopAutoClick() {
        clickJob?.cancel()
        isClicking = false
    }

    // 🔹 Animate Click Effect
    fun animateClickAt(wm: WindowManager, stack: MutableList<View>, x: Float, y: Float) {
        scope.launch(Dispatchers.Main) {
            if (stack.isEmpty()) return@launch
            val view = stack.last()
            view.animate().cancel()
            view.scaleX = 1f
            view.scaleY = 1f
            val dur = (prefs.getInt("click_interval", 2000) * 0.15).toLong().coerceIn(100, 300)
            view.animate()
                .scaleX(0.8f).scaleY(0.8f).alpha(0.5f)
                .setDuration(dur / 2)
                .withEndAction {
                    view.animate().scaleX(1f).scaleY(1f).alpha(1f)
                        .setDuration(dur / 2).start()
                }.start()
        }
    }

    // 🔹 Swipe Overlay Handling
    @RequiresApi(Build.VERSION_CODES.O)
    fun toggleSwipeOverlay(wm: WindowManager) {
        if (!isSwipeVisible) createIndependentSwipeOverlays(wm)
        else removeIndependentSwipeOverlays(wm)
    }

    // --- Swipe System ---
    private lateinit var topOverlay: View
    private lateinit var bottomOverlay: View
    private lateinit var connectorOverlay: View

    private lateinit var topParams: WindowManager.LayoutParams
    private lateinit var bottomParams: WindowManager.LayoutParams
    private lateinit var connectorParams: WindowManager.LayoutParams

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createIndependentSwipeOverlays(wm: WindowManager) {
        try {
            topOverlay = LayoutInflater.from(context).inflate(R.layout.top_point, null)
            bottomOverlay = LayoutInflater.from(context).inflate(R.layout.bottom_point, null)
            connectorOverlay = LayoutInflater.from(context).inflate(R.layout.connector_line, null)

            val flagsTouchable = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

            val flagsNonTouchable = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

            connectorParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flagsNonTouchable,
                PixelFormat.TRANSLUCENT
            )

            topParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flagsTouchable,
                PixelFormat.TRANSLUCENT
            )
            topParams.x = 200
            topParams.y = 400

            bottomParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flagsTouchable,
                PixelFormat.TRANSLUCENT
            )
            bottomParams.x = 200
            bottomParams.y = 800

            wm.addView(connectorOverlay, connectorParams)
            wm.addView(topOverlay, topParams)
            wm.addView(bottomOverlay, bottomParams)

            setupDragLogic(wm)
            isSwipeVisible = true

        } catch (e: Exception) {
            Log.e("OverlayVM", "❌ create swipe overlays: ${e.message}")
        }
    }

    private fun setupDragLogic(wm: WindowManager) {
        val topBtn = topOverlay.findViewById<ImageView>(R.id.topButton)
        val bottomBtn = bottomOverlay.findViewById<ImageView>(R.id.bottomButton)
        val line = connectorOverlay.findViewById<View>(R.id.connectorLine)

        var dX = 0f
        var dY = 0f

        fun updateConnector() {
            val topX = topParams.x + topOverlay.width / 2f
            val topY = topParams.y + topOverlay.height / 2f
            val bottomX = bottomParams.x + bottomOverlay.width / 2f
            val bottomY = bottomParams.y + bottomOverlay.height / 2f

            val dx = bottomX - topX
            val dy = bottomY - topY
            val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()

            val midX = (topX + bottomX) / 2f
            val midY = (topY + bottomY) / 2f

            line.post {
                line.layoutParams.height = distance.toInt().coerceAtLeast(1)
                line.pivotY = 0f
                line.rotation = angle
                line.x = midX - line.width / 2f
                line.y = midY - distance / 2f
                line.requestLayout()
            }
        }

        topOverlay.setOnTouchListener { _, e ->
            if (isPlayMode) return@setOnTouchListener false
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dX = e.rawX - topParams.x; dY = e.rawY - topParams.y; true }
                MotionEvent.ACTION_MOVE -> {
                    topParams.x = (e.rawX - dX).toInt()
                    topParams.y = (e.rawY - dY).toInt()
                    wm.updateViewLayout(topOverlay, topParams); updateConnector(); true
                }
                else -> false
            }
        }

        bottomOverlay.setOnTouchListener { _, e ->
            if (isPlayMode) return@setOnTouchListener false
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dX = e.rawX - bottomParams.x; dY = e.rawY - bottomParams.y; true }
                MotionEvent.ACTION_MOVE -> {
                    bottomParams.x = (e.rawX - dX).toInt()
                    bottomParams.y = (e.rawY - dY).toInt()
                    wm.updateViewLayout(bottomOverlay, bottomParams); updateConnector(); true
                }
                else -> false
            }
        }

        updateConnector()
    }

    private fun removeIndependentSwipeOverlays(wm: WindowManager) {
        try {
            if (::topOverlay.isInitialized) wm.removeViewImmediate(topOverlay)
            if (::bottomOverlay.isInitialized) wm.removeViewImmediate(bottomOverlay)
            if (::connectorOverlay.isInitialized) wm.removeViewImmediate(connectorOverlay)
            isSwipeVisible = false
        } catch (e: Exception) {
            Log.e("OverlayVM", "remove swipe overlays: ${e.message}")
        }
    }
}
