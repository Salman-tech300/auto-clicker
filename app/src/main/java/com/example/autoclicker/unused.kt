

/*
package com.example.autoclicker.services

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.*
import android.util.Log
import android.view.*
import android.widget.*
import androidx.appcompat.widget.SwitchCompat
import com.example.autoclicker.R

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private lateinit var overlayView1: View
    private lateinit var swipeOverlay: View

    private lateinit var clickIcon: ImageView
    private lateinit var swipeIcon: ImageView
    private lateinit var addIcon: ImageView
    private lateinit var removeIcon: ImageView
    private var isClicking = false
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var contentView: View
    lateinit var layoutParams: WindowManager.LayoutParams
    private var isClickIconDraggable = true
    lateinit var swipeParams: WindowManager.LayoutParams


    private var lastX = -1f
    private var lastY = -1f

    private val clickRunnable = object : Runnable {
        override fun run() {
            if (isClicking) {
                val loc = IntArray(2)
                clickIcon.getLocationOnScreen(loc)
                val x = loc[0] + clickIcon.width / 2f
                val y = loc[1] + clickIcon.height / 2f

                showClickEffect(clickIcon)

                if (x != lastX || y != lastY) {
                    lastX = x
                    lastY = y

                    Log.d("OverlayService", "Sending click at ($x, $y)")
                    val intent = Intent("AUTO_CLICKER_TOGGLE").apply {
                        putExtra("start", true)
                        putExtra("x", x)
                        putExtra("y", y)
                    }
                    sendBroadcast(intent)
                } else {
                    Log.d("OverlayService", "Position unchanged ($x, $y), skipping broadcast")
                }

                val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
                val interval = prefs.getInt("click_interval", 300)
                handler.postDelayed(this, interval.toLong())
            }
        }
    }

    override fun onBind(intent: Intent?) = null

    @SuppressLint("InflateParams", "ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater

        overlayView = inflater.inflate(R.layout.overlay_widget, null)
        val params1 = createLayoutParams(50, 200)
        windowManager.addView(overlayView, params1)

        overlayView1 = inflater.inflate(R.layout.overlaywidget1, null)
        val params2 = createLayoutParams(800, 500)
        windowManager.addView(overlayView1, params2)

        val playIcon = overlayView.findViewById<ImageView>(R.id.ic_play)
        val settingIcon = overlayView.findViewById<ImageView>(R.id.ic_setting)
        val addIcon = overlayView.findViewById<ImageView>(R.id.ic_add)
        val removeIcon = overlayView.findViewById<ImageView>(R.id.ic_remove)

        clickIcon = overlayView1.findViewById(R.id.click_icon)
        swipeIcon = overlayView.findViewById(R.id.ic_swipe)

        makeDraggableWithClick(overlayView, params1)
        makeDraggableWithClick(clickIcon, params2, overlayView1)

        playIcon.setOnClickListener {
            isClicking = !isClicking
            isClickIconDraggable = !isClicking

            if (isClicking) {
                // 🔒 Disable touch on overlayView1
                if (::overlayView1.isInitialized && overlayView1.windowToken != null) {
                    val params = overlayView1.layoutParams as WindowManager.LayoutParams
                    params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    windowManager.updateViewLayout(overlayView1, params)
                }

                // 🔒 Disable touch on swipeOverlay
                if (::swipeOverlay.isInitialized && swipeOverlay.windowToken != null) {
                    swipeParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    windowManager.updateViewLayout(swipeOverlay, swipeParams)
                }

                // ✅ Trigger swipe AND click together safely after layout is ready
                swipeOverlay.postDelayed({
                    try {
                        val topButton = swipeOverlay.findViewById<View>(R.id.topButton)
                        val bottomButton = swipeOverlay.findViewById<View>(R.id.bottomButton)

                        val topLoc = IntArray(2)
                        val bottomLoc = IntArray(2)
                        topButton.getLocationOnScreen(topLoc)
                        bottomButton.getLocationOnScreen(bottomLoc)

                        val fromX = topLoc[0] + topButton.width / 2f
                        val fromY = topLoc[1] + topButton.height / 2f
                        val toX = bottomLoc[0] + bottomButton.width / 2f
                        val toY = bottomLoc[1] + bottomButton.height / 2f

                        // ✅ Send swipe + click enabled
                        val intent = Intent("AUTO_CLICKER_TOGGLE").apply {
                            putExtra("start", true)
                            putExtra("swipe", true)
                            putExtra("click", true)
                            putExtra("fromX", fromX)
                            putExtra("fromY", fromY)
                            putExtra("toX", toX)
                            putExtra("toY", toY)
                        }
                        sendBroadcast(intent)
                        Log.d("OverlayService", "Swipe from ($fromX, $fromY) to ($toX, $toY)")
                    } catch (e: Exception) {
                        Log.e("OverlayService", "Swipe error: ${e.message}")
                    }
                }, 100)

                // ✅ Start click loop separately (always last)
                clickIcon.post {
                    handler.post(clickRunnable)
                }

            } else {
                // 🛑 Stop click loop
                handler.removeCallbacks(clickRunnable)

                // 🔓 Re-enable touch for overlayView1
                if (::overlayView1.isInitialized && overlayView1.windowToken != null) {
                    val params = overlayView1.layoutParams as WindowManager.LayoutParams
                    params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    windowManager.updateViewLayout(overlayView1, params)
                }

                // 🔓 Re-enable swipe overlay touch & reset button visibility
                if (::swipeOverlay.isInitialized && swipeOverlay.windowToken != null) {
                    swipeParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    windowManager.updateViewLayout(swipeOverlay, swipeParams)

                    // ✅ Ensure buttons are visible again (no translation)
                    val topButton = swipeOverlay.findViewById<View>(R.id.topButton)
                    val bottomButton = swipeOverlay.findViewById<View>(R.id.bottomButton)
                    topButton.visibility = View.VISIBLE
                    bottomButton.visibility = View.VISIBLE
                }

                // 🛑 Send stop broadcast
                sendBroadcast(Intent("AUTO_CLICKER_TOGGLE").apply {
                    putExtra("start", false)
                })
            }
        }
        swipeOverlay = inflater.inflate(R.layout.swipe_overlay, null)

        val topButton = swipeOverlay.findViewById<ImageView>(R.id.topButton)
        topButton.setOnClickListener {
            Log.d("OverlayTopButtonCheck", "TopButton Clicked - Showing Swipe Settings Dialog")
            showSwipeSettingsOverlayDialog()
        }

        removeIcon.setOnClickListener {
            try {
                if (::overlayView1.isInitialized && overlayView1.parent != null) {
                    windowManager.removeView(overlayView1)
                    // Also reset clickIcon reference

                }

                if (::swipeOverlay.isInitialized && swipeOverlay.parent != null) {
                    windowManager.removeView(swipeOverlay)
                }

                Toast.makeText(this, "Overlay(s) removed", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }


        swipeIcon.setOnClickListener {
            // Inflate a fresh instance of swipeOverlay
            swipeOverlay = LayoutInflater.from(this).inflate(R.layout.swipe_overlay, null)

            swipeParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else
                    WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )

            swipeParams.gravity = Gravity.TOP or Gravity.START
            swipeParams.x = 0
            swipeParams.y = 0

            // ✅ Reorder overlays to ensure swipeOverlay is always at the bottom
            try {
                // Remove existing views if they exist
                if (::swipeOverlay.isInitialized && swipeOverlay.parent != null) {
                    windowManager.removeView(swipeOverlay)
                }
                if (::overlayView.isInitialized && overlayView.parent != null) {
                    windowManager.removeView(overlayView)
                }
                if (::overlayView1.isInitialized && overlayView1.parent != null) {
                    windowManager.removeView(overlayView1)
                }

                // Add swipeOverlay first so it's at the bottom
                windowManager.addView(swipeOverlay, swipeParams)

                // Add other overlays on top
                windowManager.addView(overlayView, params1)
                windowManager.addView(overlayView1, params2)

                // Setup draggable logic for swipeOverlay buttons
                setupDraggableLogic(swipeOverlay)

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        swipeIcon.setOnLongClickListener {
            showSwipeSettingsOverlayDialog()
            true
        }

        addIcon.setOnClickListener {
            val inflater = LayoutInflater.from(this)
            val overlayView = inflater.inflate(R.layout.overlaywidget1, null)

            val layoutParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else
                    WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            )

            layoutParams.gravity = Gravity.TOP or Gravity.START
            layoutParams.x = 100
            layoutParams.y = 100

            val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            windowManager.addView(overlayView, layoutParams)

            // Make the overlayView moveable
            overlayView.setOnTouchListener(object : View.OnTouchListener {
                var initialX = 0
                var initialY = 0
                var initialTouchX = 0f
                var initialTouchY = 0f

                override fun onTouch(v: View?, event: MotionEvent): Boolean {
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            initialX = layoutParams.x
                            initialY = layoutParams.y
                            initialTouchX = event.rawX
                            initialTouchY = event.rawY
                            return true
                        }

                        MotionEvent.ACTION_MOVE -> {
                            layoutParams.x = initialX + (event.rawX - initialTouchX).toInt()
                            layoutParams.y = initialY + (event.rawY - initialTouchY).toInt()
                            windowManager.updateViewLayout(overlayView, layoutParams)
                            return true
                        }
                    }
                    return false
                }
            })
        }

        settingIcon.setOnClickListener {
            showSettingsDialog()
        }
        playIcon.setOnClickListener {
            isClicking = !isClicking
            isClickIconDraggable = !isClicking

            if (isClicking) {
                // 🔒 Disable touch on overlayView1
                if (::overlayView1.isInitialized && overlayView1.windowToken != null) {
                    val params = overlayView1.layoutParams as WindowManager.LayoutParams
                    params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    windowManager.updateViewLayout(overlayView1, params)
                }

                // 🔒 Disable touch on swipeOverlay
                if (::swipeOverlay.isInitialized && swipeOverlay.windowToken != null) {
                    swipeParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    windowManager.updateViewLayout(swipeOverlay, swipeParams)
                }

                // ✅ Trigger swipe AND click together safely after layout is ready
                swipeOverlay.postDelayed({
                    try {
                        val topButton = swipeOverlay.findViewById<View>(R.id.topButton)
                        val bottomButton = swipeOverlay.findViewById<View>(R.id.bottomButton)

                        val topLoc = IntArray(2)
                        val bottomLoc = IntArray(2)
                        topButton.getLocationOnScreen(topLoc)
                        bottomButton.getLocationOnScreen(bottomLoc)

                        val fromX = topLoc[0] + topButton.width / 2f
                        val fromY = topLoc[1] + topButton.height / 2f
                        val toX = bottomLoc[0] + bottomButton.width / 2f
                        val toY = bottomLoc[1] + bottomButton.height / 2f

                        // ✅ Send swipe + click enabled
                        val intent = Intent("AUTO_CLICKER_TOGGLE").apply {
                            putExtra("start", true)
                            putExtra("swipe", true)
                            putExtra("click", true)
                            putExtra("fromX", fromX)
                            putExtra("fromY", fromY)
                            putExtra("toX", toX)
                            putExtra("toY", toY)
                        }
                        sendBroadcast(intent)
                        Log.d("OverlayService", "Swipe from ($fromX, $fromY) to ($toX, $toY)")
                    } catch (e: Exception) {
                        Log.e("OverlayService", "Swipe error: ${e.message}")
                    }
                }, 100)

                // ✅ Start click loop separately (always last)
                clickIcon.post {
                    handler.post(clickRunnable)
                }

            } else {
                // 🛑 Stop click loop
                handler.removeCallbacks(clickRunnable)

                // 🔓 Re-enable touch for overlayView1
                if (::overlayView1.isInitialized && overlayView1.windowToken != null) {
                    val params = overlayView1.layoutParams as WindowManager.LayoutParams
                    params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    windowManager.updateViewLayout(overlayView1, params)
                }

                // 🔓 Re-enable swipe overlay touch & reset button visibility
                if (::swipeOverlay.isInitialized && swipeOverlay.windowToken != null) {
                    swipeParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    windowManager.updateViewLayout(swipeOverlay, swipeParams)

                    // ✅ Ensure buttons are visible again (no translation)
                    val topButton = swipeOverlay.findViewById<View>(R.id.topButton)
                    val bottomButton = swipeOverlay.findViewById<View>(R.id.bottomButton)
                    topButton.visibility = View.VISIBLE
                    bottomButton.visibility = View.VISIBLE
                }

                // 🛑 Send stop broadcast
                sendBroadcast(Intent("AUTO_CLICKER_TOGGLE").apply {
                    putExtra("start", false)
                })
            }
        }




    }
    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(clickRunnable)
        if (::overlayView.isInitialized) windowManager.removeView(overlayView)
        if (::overlayView1.isInitialized) windowManager.removeView(overlayView1)
    }

    private val overlayPositions = mutableListOf<Pair<Float, Float>>()
    private var currentOverlayView: View? = null

    private var isOverlayAdded = false

    fun addOverlayWidget() {
        if (isOverlayAdded) return // Prevent multiple overlays

        val inflater = LayoutInflater.from(this)
        val overlayView = inflater.inflate(R.layout.overlaywidget1, null)
        currentOverlayView = overlayView

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        layoutParams.gravity = Gravity.TOP or Gravity.START
        layoutParams.x = 100
        layoutParams.y = 100

        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        try {
            windowManager.addView(overlayView, layoutParams)
            isOverlayAdded = true // Mark overlay as added
        } catch (e: Exception) {
            Log.e("OverlayService", "Error adding overlay: ${e.message}")
        }

        // Make draggable
        overlayView.setOnTouchListener(object : View.OnTouchListener {
            var initialX = 0
            var initialY = 0
            var initialTouchX = 0f
            var initialTouchY = 0f

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = layoutParams.x
                        initialY = layoutParams.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        layoutParams.x = initialX + (event.rawX - initialTouchX).toInt()
                        layoutParams.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(overlayView, layoutParams)
                        return true
                    }
                }
                return false
            }
        })
    }
    private fun showSettingsDialog() {
        val inflater = LayoutInflater.from(this)
        val view = inflater.inflate(R.layout.setting_overlay, null)

        val editInterval = view.findViewById<EditText>(R.id.edit_interval)
        val spinnerUnit = view.findViewById<Spinner>(R.id.spinner_unit)
        val btnSave = view.findViewById<Button>(R.id.button_save)
        val btnCancel = view.findViewById<Button>(R.id.button_cancel)

        val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
        val savedInterval = prefs.getInt("click_raw_value", 2)
        val savedUnit = prefs.getString("click_unit", "seconds") ?: "seconds"

        editInterval.setText(savedInterval.toString())

        val unitOptions = resources.getStringArray(R.array.time_units)
        val unitIndex = unitOptions.indexOfFirst { it.equals(savedUnit, ignoreCase = true) }
        if (unitIndex >= 0) spinnerUnit.setSelection(unitIndex)

        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .create()

        dialog.window?.setType(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE
        )

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val raw = editInterval.text.toString().toIntOrNull() ?: 1
            val unit = spinnerUnit.selectedItem.toString().lowercase().trim()

            val interval = when (unit) {
                "seconds" -> raw * 1000
                "milliseconds" -> raw
                "minutes" -> raw * 60 * 1000
                else -> raw
            }

            prefs.edit()
                .putInt("click_interval", interval)
                .putInt("click_raw_value", raw)
                .putString("click_unit", unit)
                .apply()

            // ✅ Save current clickIcon position here
            clickIcon.post {
                val loc = IntArray(2)
                clickIcon.getLocationOnScreen(loc)
                val x = loc[0] + clickIcon.width / 2f
                val y = loc[1] + clickIcon.height / 2f

                prefs.edit()
                    .putFloat("last_click_x", x)
                    .putFloat("last_click_y", y)
                    .apply()

                // ✅ Now send broadcast after coordinates are updated
                val intent = Intent("AUTO_CLICKER_TOGGLE").apply {
                    putExtra("start", true)
                    putExtra("multiClick", true)
                    putExtra("coords", ArrayList(overlayPositions))
                }
                sendBroadcast(intent)
            }

            dialog.dismiss()
        }


        dialog.show()
    }
    private fun createLayoutParams(x: Int, y: Int) =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.x = x
            this.y = y
            gravity = Gravity.TOP or Gravity.START
        }

    @SuppressLint("ClickableViewAccessibility")
    private fun makeDraggableWithClick(
        dragView: View,
        params: WindowManager.LayoutParams,
        attachedView: View = dragView
    ) {
        dragView.setOnTouchListener(object : View.OnTouchListener {
            private var initX = 0
            private var initY = 0
            private var touchX = 0f
            private var touchY = 0f
            private var downTime = 0L
            private var isClick = false

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                if (!isClickIconDraggable && dragView == clickIcon) return false

                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = params.x
                        initY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        downTime = System.currentTimeMillis()
                        isClick = true
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchX).toInt()
                        val dy = (event.rawY - touchY).toInt()
                        if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) {
                            isClick = false
                            params.x = initX + dx
                            params.y = initY + dy
                            windowManager.updateViewLayout(attachedView, params)
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val duration = System.currentTimeMillis() - downTime
                        if (isClick && duration < 200) {
                            v?.performClick()
                            return false
                        }
                        return true
                    }
                    else -> return false
                }
            }
        })
    }

    @SuppressLint("ClickableViewAccessibility")
    fun setupDraggableLogic(overlayView: View) {
        val topButton = overlayView.findViewById<ImageView>(R.id.topButton)
        val bottomButton = overlayView.findViewById<ImageView>(R.id.bottomButton)
        val arrowContainer = overlayView.findViewById<LinearLayout>(R.id.arrowContainer)
        val parent = overlayView.findViewById<ViewGroup>(R.id.overlay_root)

        fun updateArrowPosition() {
            val topCenterY = topButton.y + topButton.height / 2
            val bottomCenterY = bottomButton.y + bottomButton.height / 2
            val centerY = (topCenterY + bottomCenterY) / 2

            val topCenterX = topButton.x + topButton.width / 2
            val bottomCenterX = bottomButton.x + bottomButton.width / 2
            val centerX = (topCenterX + bottomCenterX) / 2

            arrowContainer.x = centerX - arrowContainer.width / 2
            arrowContainer.y = centerY - arrowContainer.height / 2
        }

        fun setupDrag(view: View) {
            var dX = 0f
            var dY = 0f

            view.setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        dX = v.x - event.rawX
                        dY = v.y - event.rawY
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        var newX = event.rawX + dX
                        var newY = event.rawY + dY

                        val maxX = parent.width - v.width
                        val maxY = parent.height - v.height

                        // Clamp movement within screen
                        newX = newX.coerceIn(0f, maxX.toFloat())
                        newY = newY.coerceIn(0f, maxY.toFloat())

                        v.x = newX
                        v.y = newY

                        updateArrowPosition()
                        true
                    }

                    else -> false
                }
            }
        }

        setupDrag(topButton)
        setupDrag(bottomButton)

        overlayView.post { updateArrowPosition() }
    }
    private fun showSwipeSettingsOverlayDialog() {
        // Ensure touch is enabled on overlay so clicks can register
        if (::swipeOverlay.isInitialized && swipeOverlay.windowToken != null) {
            swipeParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            windowManager.updateViewLayout(swipeOverlay, swipeParams)
        }

        val builder = AlertDialog.Builder(applicationContext)
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_swipe, null)

        builder.setView(view)
        val dialog = builder.create()

        dialog.window?.setType(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE
        )

        dialog.show()

        Log.d("OverlayTopButtonCheck", "Dialog is showing")

        view.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }

        view.findViewById<Button>(R.id.btn_save).setOnClickListener {
            val editInterval = view.findViewById<EditText>(R.id.edit_interval_swipe)
            val intervalText = editInterval.text.toString()
            val intervalValue = intervalText.toIntOrNull() ?: 1000  // Fallback to 1000ms if input is empty/invalid

            val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
            prefs.edit().putInt("swipe_interval", intervalValue).apply()

            dialog.dismiss()
            Log.d("SwipeSettingsDialog", "Saved swipe interval: $intervalValue ms")
        }
    }


    private fun showClickEffect(view: View) {
        view.animate()
            .scaleX(0.7f).scaleY(0.7f).setDuration(100)
            .withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
            }.start()
    }
}

*/

//auto  clicker servive
/*
package com.example.autoclicker.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.*
import android.graphics.Path
import android.os.*
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.annotation.RequiresApi

class AutoClickerService : AccessibilityService() {

    private var clickHandler: Handler? = null
    private var clickRunnable: Runnable? = null

    private var swipeHandler: Handler? = null
    private var swipeRunnable: Runnable? = null

    private var isSwipeMode = false

    private var clickX: Float = -1f
    private var clickY: Float = -1f

    private var fromX: Float = -1f
    private var fromY: Float = -1f
    private var toX: Float = -1f
    private var toY: Float = -1f

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d("AutoClickerService", "✅ Service connected")
        val filter = IntentFilter("AUTO_CLICKER_TOGGLE")
        registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != "AUTO_CLICKER_TOGGLE") return

            val shouldStart = intent.getBooleanExtra("start", false)
            isSwipeMode = intent.getBooleanExtra("swipe", false)

            val prefs = context?.getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
            val storedX = prefs?.getFloat("last_click_x", -1f) ?: -1f
            val storedY = prefs?.getFloat("last_click_y", -1f) ?: -1f

            clickX = intent.getFloatExtra("x", storedX)
            clickY = intent.getFloatExtra("y", storedY)

            fromX = intent.getFloatExtra("fromX", -1f)
            fromY = intent.getFloatExtra("fromY", -1f)
            toX = intent.getFloatExtra("toX", -1f)
            toY = intent.getFloatExtra("toY", -1f)

            Log.d("AutoClickerService", "▶️ start=$shouldStart | swipe=$isSwipeMode")
            Log.d("AutoClickerService", "Click=($clickX, $clickY), Swipe=($fromX, $fromY → $toX, $toY)")

            if (shouldStart) {
                stopAutoClicking()
                stopAutoSwiping()

                // Always start clicking first
                if (clickX >= 0 && clickY >= 0) {
                    startAutoClickingAt(clickX, clickY)
                }

                // Start swiping in parallel with its own handler
                if (isSwipeMode && fromX >= 0 && fromY >= 0 && toX >= 0 && toY >= 0) {
                    startAutoSwiping(fromX, fromY, toX, toY)
                }
            } else {
                stopAutoClicking()
                stopAutoSwiping()
            }
        }


    }

    private fun startAutoClickingAt(x: Float, y: Float) {
        val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
        val interval = prefs.getInt("click_interval", 2000)

        clickHandler = Handler(Looper.getMainLooper())
        clickRunnable = object : Runnable {
            override fun run() {
                clickUsingGesture(x.toInt(), y.toInt())
                clickHandler?.postDelayed(this, interval.toLong())
            }
        }
        clickHandler?.post(clickRunnable!!)
        Log.d("AutoClickerService", "🔁 Clicking every $interval ms at ($x, $y)")
    }

    private fun startAutoSwiping(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
        val interval = prefs.getInt("swipe_interval", 10000)

        swipeHandler = Handler(Looper.getMainLooper())
        swipeRunnable = object : Runnable {
            override fun run() {
                performSwipe(fromX.toInt(), fromY.toInt(), toX.toInt(), toY.toInt())
                swipeHandler?.postDelayed(this, interval.toLong())
            }
        }
        swipeHandler?.post(swipeRunnable!!)
        Log.d("AutoClickerService", "🔁 Swiping every $interval ms from ($fromX, $fromY) → ($toX, $toY)")
    }

    private fun stopAutoClicking() {
        clickRunnable?.let { clickHandler?.removeCallbacks(it) }
        clickHandler = null
        clickRunnable = null
        Log.d("AutoClickerService", "🛑 Clicking stopped")
    }

    private fun stopAutoSwiping() {
        swipeRunnable?.let { swipeHandler?.removeCallbacks(it) }
        swipeHandler = null
        swipeRunnable = null
        Log.d("AutoClickerService", "🛑 Swiping stopped")
    }

    private fun clickUsingGesture(x: Int, y: Int) {
        val path = Path().apply {
            moveTo(x.toFloat(), y.toFloat())
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                Log.d("AutoClickerService", "✅ Click at ($x, $y)")
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                Log.e("AutoClickerService", "❌ Click cancelled at ($x, $y)")
            }
        }, null)
    }

    private fun performSwipe(fromX: Int, fromY: Int, toX: Int, toY: Int) {
        val path = Path().apply {
            moveTo(fromX.toFloat(), fromY.toFloat())
            lineTo(toX.toFloat(), toY.toFloat())
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                Log.d("AutoClickerService", "✅ Swipe completed")
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                Log.e("AutoClickerService", "❌ Swipe cancelled")
            }
        }, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        stopAutoClicking()
        stopAutoSwiping()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(receiver)
        } catch (e: Exception) {
            Log.e("AutoClickerService", "⚠️ Receiver unregister failed: ${e.message}")
        }
        stopAutoClicking()
        stopAutoSwiping()
        super.onDestroy()
    }
}
*/


// call it in playicon
/*
private fun saveSwipeCoordinatesAndStart() {
    val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
    prefs.edit()
        .putFloat("fromX", swipeFromX)
        .putFloat("fromY", swipeFromY)
        .putFloat("toX", swipeToX)
        .putFloat("toY", swipeToY)
        .apply()

    val intent = Intent("AUTO_CLICKER_TOGGLE").apply {
        putExtra("start", true)
        putExtra("swipe", true)
        putExtra("fromX", swipeFromX)
        putExtra("fromY", swipeFromY)
        putExtra("toX", swipeToX)
        putExtra("toY", swipeToY)
    }
    sendBroadcast(intent)
}*/


/*
fun addOverlayWidget() {
    if (isOverlayAdded) return // Prevent multiple overlays

    val inflater = LayoutInflater.from(this)
    val overlayView = inflater.inflate(R.layout.overlaywidget1, null)
    currentOverlayView = overlayView

    val layoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    )

    layoutParams.gravity = Gravity.TOP or Gravity.START
    layoutParams.x = 100
    layoutParams.y = 100

    val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

    try {
        windowManager.addView(overlayView, layoutParams)
        isOverlayAdded = true // Mark overlay as added
    } catch (e: Exception) {
        Log.e("OverlayService", "Error adding overlay: ${e.message}")
    }

    // Make draggable
    overlayView.setOnTouchListener(object : View.OnTouchListener {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        override fun onTouch(v: View?, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    layoutParams.x = initialX + (event.rawX - initialTouchX).toInt()
                    layoutParams.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(overlayView, layoutParams)
                    return true
                }
            }
            return false
        }
    })
}*/


//click on google play mic automatically

/*
package com.example.autoclicker.services

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.*
import android.os.*
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AutoClickerService : AccessibilityService() {

    private var isClickPending = false
    private var lastMicClickTime = 0L

    private val toggleReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val start = intent?.getBooleanExtra("start", false) ?: false
            isClickPending = start
            if (start) {
                Log.d("AutoClickerService", "🟢 Will try to click mic on Play Store")
            } else {
                Log.d("AutoClickerService", "🔴 Mic click cancelled")
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onServiceConnected() {
        super.onServiceConnected()
        registerReceiver(toggleReceiver, IntentFilter("AUTO_CLICK_NOW"))
    }

    override fun onDestroy() {
        unregisterReceiver(toggleReceiver)
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isClickPending) return

        if (event?.packageName == "com.android.vending" &&
            event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            val now = System.currentTimeMillis()
            if (now - lastMicClickTime < 2000) return // throttle

            val rootNode = rootInActiveWindow ?: return
            logAllDescriptions(rootNode)
            val micNode = findNodeByContentDescription(rootNode, "Voice Search")

            if (micNode != null && micNode.isClickable) {
                micNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                Log.d("AutoClickerService", "✅ Clicked mic via contentDescription")
                lastMicClickTime = now
                isClickPending = false
            } else {
                Log.w("AutoClickerService", "❌ Mic not found or not clickable")
            }
        }
    }

    private fun findNodeByContentDescription(
        node: AccessibilityNodeInfo?,
        description: String
    ): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.contentDescription?.toString()?.contains(description, ignoreCase = true) == true) {
            return if (node.isClickable) node else node.parent
        }

        for (i in 0 until node.childCount) {
            val result = findNodeByContentDescription(node.getChild(i), description)
            if (result != null) return result
        }

        return null
    }

    private fun logAllDescriptions(node: AccessibilityNodeInfo?, level: Int = 0) {
        if (node == null) return

        val indent = "  ".repeat(level)
        val desc = node.contentDescription
        val text = node.text
        if (!desc.isNullOrBlank() || !text.isNullOrBlank()) {
            Log.d("NodeLog", "$indent• desc=${desc}, text=${text}, clickable=${node.isClickable}")
        }

        for (i in 0 until node.childCount) {
            logAllDescriptions(node.getChild(i), level + 1)
        }
    }

}
*/

// compose screen where set time and app name
/*
package com.example.autoclicker.presentation

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.autoclicker.presentation.utils.sharingValues

@Composable
fun ScriptScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        AutoClickerScreen()
    }
}

@Composable
fun AutoClickerScreen() {
    val context = LocalContext.current

    var appNameTextFieldValue by remember { mutableStateOf("") }
    var sliderValue by remember { mutableStateOf(sharingValues.delayMillis.toFloat()) }
    val sliderRange = 1f..60000f // seconds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Enter App Name:", style = MaterialTheme.typography.labelLarge)

        TextField(
            value = appNameTextFieldValue,
            onValueChange = { appNameTextFieldValue = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            placeholder = { Text("e.g. Temple Run") }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "Set Time Interval: ${sliderValue.toInt()} ms",
            style = MaterialTheme.typography.labelLarge
        )

        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it
                Log.d("AutoClickerService ","Slider value changed to $it")
                            sharingValues.delayMillis = it.toLong()
                Log.d("AutoClickerService ","Slider value after changed to ${sharingValues.delayMillis}")

            },
            valueRange = sliderRange,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = {
            val intent = context.packageManager.getLaunchIntentForPackage("com.android.vending")
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)

                // Send broadcast with the app name from text field
                val clickIntent = Intent("AUTO_CLICK_SEARCH_RESULT").apply {
                    putExtra("appTitle", appNameTextFieldValue.trim())
                }
                context.sendBroadcast(clickIntent)
            } else {
                // fallback if Play Store not available
                val fallback = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store")
                )
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }) {
            Text("Auto Search & Install & Open")
        }
    }
}
*/

// launch google play auto install app and play with flow
/*
package com.example.autoclicker.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.*
import android.graphics.Path
import android.graphics.Rect
import android.os.*
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.autoclicker.presentation.utils.sharingValues
import com.example.autoclicker.presentation.utils.sharingValues.delayMillis

class AutoClickerService : AccessibilityService() {

    private var appToFind: String? = null
    private var step = 0
    private val handler = Handler(Looper.getMainLooper())

    private var clickedAppNode = false
    private var installClickDone = false
    private var openClickDone = false
    private var scrollAttempts = 0

    private val scrollDelayMillis = 1500L

    private val searchReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            appToFind = intent?.getStringExtra("appTitle")?.trim()
//            delayMillis = intent?.getLongExtra("delayMillis", 2000L) ?: 2000L

            step = 0
            clickedAppNode = false
            installClickDone = false
            openClickDone = false
            scrollAttempts = 0

            Log.d("AutoClickerService", "🌟 Triggered search for: $appToFind (delay=${sharingValues.delayMillis})")
            handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onServiceConnected() {
        registerReceiver(searchReceiver, IntentFilter("AUTO_CLICK_SEARCH_RESULT"))
    }

    override fun onDestroy() {
        unregisterReceiver(searchReceiver)
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (appToFind.isNullOrEmpty()) return
        if (event?.packageName != "com.android.vending") return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return
    }

    private fun proceedStep() {
        val root = rootInActiveWindow ?: return

        when (step) {
            0 -> {
                val tab = findTextNode(root, "Search")
                if (tab != null && getClickableParent(tab)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
                    Log.d("AutoClickerService", "🔘 Clicked bottom tab 'Search'")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            1 -> {
                val bar = findExactTextNode(root, "Search apps & games")
                if (bar != null && getClickableParent(bar)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
                    Log.d("AutoClickerService", "🔍 Clicked search bar")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            2 -> {
                val inputField = findEditableNode(root)
                if (inputField != null) {
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("search", appToFind))
                    inputField.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                    inputField.performAction(AccessibilityNodeInfo.ACTION_PASTE)
                    Log.d("AutoClickerService", "⌨️ Pasted search query: $appToFind")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            3 -> {
                val inputField = findEditableNode(root)
                val inputBottom = getNodeBottom(inputField)

                val suggestion = findFirstTextNodeBelow(root, inputBottom + 5)
                if (suggestion != null) {
                    val rect = Rect()
                    suggestion.getBoundsInScreen(rect)
                    Log.d("AutoClickerService", "✅ Clicking visible suggestion: ${suggestion.text}")
                    performClickGesture(rect.centerX(), rect.centerY())
                } else {
                    Log.d("AutoClickerService", "⚠️ No visible suggestion. Tapping fallback")
                    performClickGesture(resources.displayMetrics.widthPixels / 2, inputBottom + 100)
                }

                step++
                handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
            }

            4 -> {
                val appNode = findAppNode(root, appToFind!!)
                if (appNode != null) {
                    val clickable = getClickableParent(appNode)
                    if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        Log.d("AutoClickerService", "✅ Clicked app node: $appToFind")
                        clickedAppNode = true
                        step++
                        handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                    }
                } else {
                    if (scrollAttempts++ < 10 && scrollListView(root)) {
                        Log.d("AutoClickerService", "🔄 Scrolling to find app… Attempt=$scrollAttempts")
                        handler.postDelayed({ proceedStep() }, scrollDelayMillis)
                    } else {
                        Log.d("AutoClickerService", "❌ App not found after max scrolls.")
                    }
                }
            }

            5 -> {
                val installNode = findButtonByText(root, listOf("install", "get", "download"))
                if (installNode != null && installNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Log.d("AutoClickerService", "📥 Clicked Install button")
                    installClickDone = true
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                } else {
                    Log.d("AutoClickerService", "⏳ Waiting for Install button…")
                    handler.postDelayed({ proceedStep() }, delayMillis)
                }
            }

            6 -> {
                val openNode = findButtonByText(root, listOf("open", "play"))
                if (openNode != null && openNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Log.d("AutoClickerService", "🚀 Clicked Open/Play button")
                    openClickDone = true
                    step = 0
                    appToFind = null
                } else {
                    Log.d("AutoClickerService", "⏳ Waiting for Open/Play button…")
                    handler.postDelayed({ proceedStep() }, delayMillis)
                }
            }
        }
    }

    private fun findAppNode(node: AccessibilityNodeInfo?, query: String): AccessibilityNodeInfo? {
        if (node == null) return null
        val q = query.lowercase()
        val match = node.text?.toString()?.lowercase()?.contains(q) == true ||
                node.contentDescription?.toString()?.lowercase()?.contains(q) == true

        if (match && node.isVisibleToUser) return node

        for (i in 0 until node.childCount) {
            findAppNode(node.getChild(i), query)?.let { return it }
        }
        return null
    }

    private fun findButtonByText(node: AccessibilityNodeInfo?, labels: List<String>): AccessibilityNodeInfo? {
        if (node == null) return null
        val t = node.text?.toString()?.lowercase()?.trim() ?: ""
        val d = node.contentDescription?.toString()?.lowercase()?.trim() ?: ""

        if (labels.any { it == t || it == d }) {
            val clickable = getClickableParent(node)
            if (clickable?.isClickable == true && clickable.isVisibleToUser) return clickable
        }

        for (i in 0 until node.childCount) {
            findButtonByText(node.getChild(i), labels)?.let { return it }
        }
        return null
    }

    private fun scrollListView(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        if (node.isScrollable && node.isVisibleToUser) {
            return node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }
        for (i in 0 until node.childCount) {
            if (scrollListView(node.getChild(i))) return true
        }
        return false
    }

    private fun findTextNode(node: AccessibilityNodeInfo?, text: String): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()?.contains(text, ignoreCase = true) == true && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findTextNode(node.getChild(i), text)?.let { return it }
        }
        return null
    }

    private fun findExactTextNode(node: AccessibilityNodeInfo?, exact: String): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()?.trim()?.equals(exact, ignoreCase = true) == true && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findExactTextNode(node.getChild(i), exact)?.let { return it }
        }
        return null
    }

    private fun findEditableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isEditable && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findEditableNode(node.getChild(i))?.let { return it }
        }
        return null
    }

    private fun getNodeBottom(node: AccessibilityNodeInfo?): Int {
        val rect = Rect()
        node?.getBoundsInScreen(rect)
        return rect.bottom
    }

    private fun findFirstTextNodeBelow(node: AccessibilityNodeInfo?, minTop: Int): AccessibilityNodeInfo? {
        if (node == null) return null
        val rect = Rect()
        node.getBoundsInScreen(rect)

        if (!node.text.isNullOrEmpty() && node.isVisibleToUser && rect.top > minTop) {
            return node
        }

        for (i in 0 until node.childCount) {
            findFirstTextNodeBelow(node.getChild(i), minTop)?.let { return it }
        }

        return null
    }

    private fun getClickableParent(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var current = node
        repeat(4) {
            if (current?.isClickable == true) return current
            current = current?.parent
        }
        return null
    }

    private fun performClickGesture(x: Int, y: Int) {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, null, null)
        Log.d("AutoClickerService", "🎯 Performed gesture tap at ($x, $y)")
    }
}
*/

// app install with dev name
/*
package com.example.autoclicker.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.*
import android.graphics.Path
import android.graphics.Rect
import android.os.*
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.autoclicker.presentation.utils.sharingValues

class AutoClickerService : AccessibilityService() {

    private var appToFind: String? = null
    private var developerToFind: String? = null
    private var step = 0
    private val handler = Handler(Looper.getMainLooper())
    private val scrollDelayMillis = 1500L

    private val searchReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            appToFind = intent?.getStringExtra("appTitle")?.trim()
            developerToFind = intent?.getStringExtra("developerName")?.trim()

            step = 0
            Log.d("AutoClickerService", "🔍 Searching: App='$appToFind', Dev='$developerToFind'")
            handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onServiceConnected() {
        registerReceiver(searchReceiver, IntentFilter("AUTO_CLICK_SEARCH_RESULT"))
    }

    override fun onDestroy() {
        unregisterReceiver(searchReceiver)
        super.onDestroy()
    }

    override fun onInterrupt() {}
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    private fun proceedStep() {
        val root = rootInActiveWindow ?: return

        when (step) {
            0 -> {
                val tab = findTextNode(root, "Search")
                if (tab != null && getClickableParent(tab)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
                    Log.d("AutoClickerService", "🔘 Clicked Search tab")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            1 -> {
                val bar = findExactTextNode(root, "Search apps & games")
                if (bar != null && getClickableParent(bar)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
                    Log.d("AutoClickerService", "🔍 Clicked search bar")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            2 -> {
                val inputField = findEditableNode(root)
                if (inputField != null) {
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("search", appToFind))
                    inputField.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                    inputField.performAction(AccessibilityNodeInfo.ACTION_PASTE)
                    Log.d("AutoClickerService", "⌨️ Pasted: $appToFind")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            3 -> {
                val inputField = findEditableNode(root)
                if (inputField != null) {
                    val inputBottom = getNodeBottom(inputField)
                    val suggestion = findFirstTextNodeBelow(root, inputBottom + 5)
                    if (suggestion != null) {
                        val rect = Rect()
                        suggestion.getBoundsInScreen(rect)
                        performClickGesture(rect.centerX(), rect.centerY())
                        Log.d("AutoClickerService", "✅ Clicked suggestion: ${suggestion.text}")
                    } else {
                        Log.d("AutoClickerService", "⚠️ No suggestion, fallback click")
                        performClickGesture(resources.displayMetrics.widthPixels / 2, inputBottom + 100)
                    }
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            4 -> {
                Log.d("AutoClickerService", "📋 Searching list for app match")
                if (findAndClickMatchingApp(root, appToFind!!, developerToFind!!)) {
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                } else if (scrollListView(root)) {
                    Log.d("AutoClickerService", "🔄 Scrolling down…")
                    handler.postDelayed({ proceedStep() }, scrollDelayMillis)
                } else {
                    Log.d("AutoClickerService", "❌ App not found after scrolling.")
                }
            }

            5 -> {
                val installNode = findButtonByText(root, listOf("install", "get", "download"))
                if (installNode != null && installNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Log.d("AutoClickerService", "📥 Clicked Install button")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            6 -> {
                val openNode = findButtonByText(root, listOf("open", "play"))
                if (openNode != null && openNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Log.d("AutoClickerService", "🚀 Clicked Open/Play button")
                    step = 0
                    appToFind = null
                    developerToFind = null
                } else {
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }
        }
    }

    private fun getNodeBottom(node: AccessibilityNodeInfo?): Int {
        val rect = Rect()
        node?.getBoundsInScreen(rect)
        return rect.bottom
    }

    private fun findTextNode(node: AccessibilityNodeInfo?, text: String): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()?.contains(text, ignoreCase = true) == true && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findTextNode(node.getChild(i), text)?.let { return it }
        }
        return null
    }

    private fun findExactTextNode(node: AccessibilityNodeInfo?, exact: String): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()?.trim()?.equals(exact, ignoreCase = true) == true && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findExactTextNode(node.getChild(i), exact)?.let { return it }
        }
        return null
    }

    private fun findEditableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isEditable && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findEditableNode(node.getChild(i))?.let { return it }
        }
        return null
    }

    private fun findFirstTextNodeBelow(node: AccessibilityNodeInfo?, minTop: Int): AccessibilityNodeInfo? {
        if (node == null) return null
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (!node.text.isNullOrEmpty() && node.isVisibleToUser && rect.top > minTop) {
            return node
        }
        for (i in 0 until node.childCount) {
            findFirstTextNodeBelow(node.getChild(i), minTop)?.let { return it }
        }
        return null
    }

    private fun findButtonByText(node: AccessibilityNodeInfo?, labels: List<String>): AccessibilityNodeInfo? {
        if (node == null) return null
        val t = node.text?.toString()?.lowercase()?.trim() ?: ""
        val d = node.contentDescription?.toString()?.lowercase()?.trim() ?: ""
        if (labels.any { it == t || it == d }) return getClickableParent(node)
        for (i in 0 until node.childCount) {
            findButtonByText(node.getChild(i), labels)?.let { return it }
        }
        return null
    }

    private fun getClickableParent(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var current = node
        repeat(5) {
            if (current?.isClickable == true) return current
            current = current?.parent
        }
        return null
    }

    private fun performClickGesture(x: Int, y: Int) {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, null, null)
        Log.d("AutoClickerService", "🌟 Gesture tap at ($x, $y)")
    }

    private fun scrollListView(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        if (node.isScrollable && node.isVisibleToUser) {
            return node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }
        for (i in 0 until node.childCount) {
            if (scrollListView(node.getChild(i))) return true
        }
        return false
    }

    private fun normalize(text: String?): String {
        return text?.lowercase()?.replace("™", "")
            ?.replace("®", "")
            ?.replace("-", "")
            ?.replace(Regex("\\s+"), " ")
            ?.trim() ?: ""
    }

    private fun findAndClickMatchingApp(root: AccessibilityNodeInfo?, appName: String, developerName: String): Boolean {
        if (root == null) return false

        val nodeList = ArrayList<AccessibilityNodeInfo>()
        collectAllNodes(root, nodeList)

        for (node in nodeList) {
            val desc = node.contentDescription?.toString()?.trim() ?: continue
            if (desc.contains(appName, true) && desc.contains(developerName, true)) {
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                val clickable = getClickableParent(node)
                if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Log.d("AutoClickerService", "✅ Clicked node by content-desc")
                    return true
                } else {
                    performClickGesture(bounds.centerX(), bounds.centerY())
                    return true
                }
            }
        }
        return false
    }

    private fun collectAllNodes(node: AccessibilityNodeInfo?, list: MutableList<AccessibilityNodeInfo>) {
        if (node == null) return
        list.add(node)
        for (i in 0 until node.childCount) {
            collectAllNodes(node.getChild(i), list)
        }
    }
}
*/

// both app install and clicking other app is working
/*
package com.example.autoclicker.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.*
import android.graphics.Path
import android.graphics.Rect
import android.os.*
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.autoclicker.presentation.utils.sharingValues

class AutoClickerService : AccessibilityService() {

    private var appToFind: String? = null
    private var developerToFind: String? = null
    private var step = 0
    private val handler = Handler(Looper.getMainLooper())
    private val scrollDelayMillis = 1500L
    private var clickHandler: Handler? = null
    private var clickRunnable: Runnable? = null

    private var swipeHandler: Handler? = null
    private var swipeRunnable: Runnable? = null

    private var isSwipeMode = false

    private var clickX: Float = -1f
    private var clickY: Float = -1f

    private var fromX: Float = -1f
    private var fromY: Float = -1f
    private var toX: Float = -1f
    private var toY: Float = -1f


    private val unifiedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "AUTO_CLICK_SEARCH_RESULT" -> {
                    appToFind = intent.getStringExtra("appTitle")?.trim()
                    developerToFind = intent.getStringExtra("developerName")?.trim()

                    step = 0
                    Log.d("AutoClickerService", "🔍 Searching: App='$appToFind', Dev='$developerToFind'")
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }

                "AUTO_CLICKER_TOGGLE" -> {
                    val shouldStart = intent.getBooleanExtra("start", false)
                    isSwipeMode = intent.getBooleanExtra("swipe", false)

                    val prefs = context?.getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
                    val storedX = prefs?.getFloat("last_click_x", -1f) ?: -1f
                    val storedY = prefs?.getFloat("last_click_y", -1f) ?: -1f

                    clickX = intent.getFloatExtra("x", storedX)
                    clickY = intent.getFloatExtra("y", storedY)

                    fromX = intent.getFloatExtra("fromX", -1f)
                    fromY = intent.getFloatExtra("fromY", -1f)
                    toX = intent.getFloatExtra("toX", -1f)
                    toY = intent.getFloatExtra("toY", -1f)

                    Log.d("AutoClickerService", "▶️ start=$shouldStart | swipe=$isSwipeMode")
                    Log.d("AutoClickerService", "Click=($clickX, $clickY), Swipe=($fromX, $fromY → $toX, $toY)")

                    if (shouldStart) {
                        stopAutoClicking()
                        stopAutoSwiping()

                        if (clickX >= 0 && clickY >= 0) {
                            startAutoClickingAt(clickX, clickY)
                        }

                        if (isSwipeMode && fromX >= 0 && fromY >= 0 && toX >= 0 && toY >= 0) {
                            startAutoSwiping(fromX, fromY, toX, toY)
                        }
                    } else {
                        stopAutoClicking()
                        stopAutoSwiping()
                    }
                }

                else -> {
                    Log.w("AutoClickerService", "❓ Received unknown intent action: ${intent?.action}")
                }
            }
        }
    }


    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onServiceConnected() {
        val filter = IntentFilter().apply {
            addAction("AUTO_CLICK_SEARCH_RESULT")
            addAction("AUTO_CLICKER_TOGGLE")
        }
        registerReceiver(unifiedReceiver, filter)
    }


    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(unifiedReceiver)
    }

    override fun onInterrupt() {
        stopAutoClicking()
        stopAutoSwiping()
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    private fun proceedStep() {
        val root = rootInActiveWindow ?: return

        when (step) {
            0 -> {
                val tab = findTextNode(root, "Search")
                if (tab != null && getClickableParent(tab)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
                    Log.d("AutoClickerService", "🔘 Clicked Search tab")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            1 -> {
                val bar = findExactTextNode(root, "Search apps & games")
                if (bar != null && getClickableParent(bar)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
                    Log.d("AutoClickerService", "🔍 Clicked search bar")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            2 -> {
                val inputField = findEditableNode(root)
                if (inputField != null) {
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("search", appToFind))
                    inputField.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                    inputField.performAction(AccessibilityNodeInfo.ACTION_PASTE)
                    Log.d("AutoClickerService", "⌨️ Pasted: $appToFind")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            3 -> {
                val inputField = findEditableNode(root)
                if (inputField != null) {
                    val inputBottom = getNodeBottom(inputField)
                    val suggestion = findFirstTextNodeBelow(root, inputBottom + 5)

                    if (suggestion != null) {
                        val rect = Rect()
                        suggestion.getBoundsInScreen(rect)
                        performClickGesture(rect.centerX(), rect.centerY())
                        Log.d("AutoClickerService", "✅ Clicked suggestion: ${suggestion.text}")
                    } else {
                        // Preferred: Perform proper keyboard "Enter" action (no gesture tap)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val actionId = AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id
                            if (inputField.performAction(actionId)) {
                                Log.d("AutoClickerService", "✅ IME Enter action executed")
                            } else {
                                Log.w("AutoClickerService", "⚠️ IME Enter action not supported")
                            }
                        } else {
                            Log.w("AutoClickerService", "⚠️ IME Enter requires API >= 30")
                        }
                    }

                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            4 -> {
                Log.d("AutoClickerService", "📋 Searching list for app match")
                if (findAndClickMatchingApp(root, appToFind!!, developerToFind!!)) {
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                } else if (scrollListView(root)) {
                    Log.d("AutoClickerService", "🔄 Scrolling down…")
                    handler.postDelayed({ proceedStep() }, scrollDelayMillis)
                } else {
                    // Scroll failed – try "View More" if it exists
                    val viewMoreNode = findButtonByText(root, listOf("view more", "show more", "see more"))
                    if (viewMoreNode != null && getClickableParent(viewMoreNode)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) {
                        Log.d("AutoClickerService", "➕ Clicked View More button")
                        handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                    } else {
                        Log.d("AutoClickerService", "❌ App not found and no View More button available.")
                    }
                }
            }


            5 -> {
                val installNode = findButtonByText(root, listOf("install", "get", "download"))
                if (installNode != null && installNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Log.d("AutoClickerService", "📥 Clicked Install button")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            6 -> {
                val openNode = findButtonByText(root, listOf("open", "play"))
                if (openNode != null && openNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Log.d("AutoClickerService", "🚀 Clicked Open/Play button")
                    step = 0
                    appToFind = null
                    developerToFind = null
                } else {
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }
        }
    }
    private fun startAutoClickingAt(x: Float, y: Float) {
        val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
        val interval = prefs.getInt("click_interval", 2000)

        clickHandler = Handler(Looper.getMainLooper())
        clickRunnable = object : Runnable {
            override fun run() {
                clickUsingGesture(x.toInt(), y.toInt())
                clickHandler?.postDelayed(this, interval.toLong())
            }
        }
        clickHandler?.post(clickRunnable!!)
        Log.d("AutoClickerService", "🔁 Clicking every $interval ms at ($x, $y)")
    }

    private fun startAutoSwiping(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
        val interval = prefs.getInt("swipe_interval", 10000)

        swipeHandler = Handler(Looper.getMainLooper())
        swipeRunnable = object : Runnable {
            override fun run() {
                performSwipe(fromX.toInt(), fromY.toInt(), toX.toInt(), toY.toInt())
                swipeHandler?.postDelayed(this, interval.toLong())
            }
        }
        swipeHandler?.post(swipeRunnable!!)
        Log.d("AutoClickerService", "🔁 Swiping every $interval ms from ($fromX, $fromY) → ($toX, $toY)")
    }

    private fun stopAutoClicking() {
        clickRunnable?.let { clickHandler?.removeCallbacks(it) }
        clickHandler = null
        clickRunnable = null
        Log.d("AutoClickerService", "🛑 Clicking stopped")
    }

    private fun stopAutoSwiping() {
        swipeRunnable?.let { swipeHandler?.removeCallbacks(it) }
        swipeHandler = null
        swipeRunnable = null
        Log.d("AutoClickerService", "🛑 Swiping stopped")
    }

    private fun clickUsingGesture(x: Int, y: Int) {
        val path = Path().apply {
            moveTo(x.toFloat(), y.toFloat())
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                Log.d("AutoClickerService", "✅ Click at ($x, $y)")
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                Log.e("AutoClickerService", "❌ Click cancelled at ($x, $y)")
            }
        }, null)
    }

    private fun performSwipe(fromX: Int, fromY: Int, toX: Int, toY: Int) {
        val path = Path().apply {
            moveTo(fromX.toFloat(), fromY.toFloat())
            lineTo(toX.toFloat(), toY.toFloat())
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                Log.d("AutoClickerService", "✅ Swipe completed")
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                Log.e("AutoClickerService", "❌ Swipe cancelled")
            }
        }, null)
    }
    private fun getNodeBottom(node: AccessibilityNodeInfo?): Int {
        val rect = Rect()
        node?.getBoundsInScreen(rect)
        return rect.bottom
    }

    private fun findTextNode(node: AccessibilityNodeInfo?, text: String): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()?.contains(text, ignoreCase = true) == true && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findTextNode(node.getChild(i), text)?.let { return it }
        }
        return null
    }

    private fun findExactTextNode(node: AccessibilityNodeInfo?, exact: String): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()?.trim()?.equals(exact, ignoreCase = true) == true && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findExactTextNode(node.getChild(i), exact)?.let { return it }
        }
        return null
    }

    private fun findEditableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isEditable && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            findEditableNode(node.getChild(i))?.let { return it }
        }
        return null
    }

    private fun findFirstTextNodeBelow(node: AccessibilityNodeInfo?, minTop: Int): AccessibilityNodeInfo? {
        if (node == null) return null
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (!node.text.isNullOrEmpty() && node.isVisibleToUser && rect.top > minTop) {
            return node
        }
        for (i in 0 until node.childCount) {
            findFirstTextNodeBelow(node.getChild(i), minTop)?.let { return it }
        }
        return null
    }

    private fun findButtonByText(node: AccessibilityNodeInfo?, labels: List<String>): AccessibilityNodeInfo? {
        if (node == null) return null
        val t = node.text?.toString()?.lowercase()?.trim() ?: ""
        val d = node.contentDescription?.toString()?.lowercase()?.trim() ?: ""
        if (labels.any { it == t || it == d }) return getClickableParent(node)
        for (i in 0 until node.childCount) {
            findButtonByText(node.getChild(i), labels)?.let { return it }
        }
        return null
    }

    private fun getClickableParent(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var current = node
        repeat(5) {
            if (current?.isClickable == true) return current
            current = current?.parent
        }
        return null
    }

    private fun performClickGesture(x: Int, y: Int) {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, null, null)
        Log.d("AutoClickerService", "🌟 Gesture tap at ($x, $y)")
    }

    private fun scrollListView(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        if (node.isScrollable && node.isVisibleToUser) {
            return node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }
        for (i in 0 until node.childCount) {
            if (scrollListView(node.getChild(i))) return true
        }
        return false
    }

    private fun findAndClickMatchingApp(root: AccessibilityNodeInfo?, appName: String, developerName: String): Boolean {
        if (root == null) return false

        val nodeList = ArrayList<AccessibilityNodeInfo>()
        collectAllNodes(root, nodeList)

        for (node in nodeList) {
            val desc = node.contentDescription?.toString()?.trim() ?: continue
            if (desc.contains(appName, true) && desc.contains(developerName, true)) {
                val bounds = Rect()
                node.getBoundsInScreen(bounds)
                val clickable = getClickableParent(node)
                if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Log.d("AutoClickerService", "✅ Clicked node by content-desc")
                    return true
                } else {
                    performClickGesture(bounds.centerX(), bounds.centerY())
                    return true
                }
            }
        }
        return false
    }

    private fun collectAllNodes(node: AccessibilityNodeInfo?, list: MutableList<AccessibilityNodeInfo>) {
        if (node == null) return
        list.add(node)
        for (i in 0 until node.childCount) {
            collectAllNodes(node.getChild(i), list)
        }
    }
}
*/
