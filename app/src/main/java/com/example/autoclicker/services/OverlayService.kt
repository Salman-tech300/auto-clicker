    package com.example.autoclicker.services
    
    import android.annotation.SuppressLint
    import android.app.AlertDialog
    import android.app.Service
    import android.content.BroadcastReceiver
    import android.content.Context
    import android.content.Intent
    import android.content.IntentFilter
    import android.graphics.Color
    import android.graphics.PixelFormat
    import android.os.*
    import android.util.Log
    import android.view.*
    import android.widget.*
    import androidx.annotation.RequiresApi
    import com.example.autoclicker.R
    import com.example.autoclicker.presentation.ConnectorLineView
    import kotlinx.coroutines.launch
    import kotlinx.coroutines.CoroutineScope
    import kotlinx.coroutines.Dispatchers
    import kotlinx.coroutines.*

    class OverlayService : Service() {

        private lateinit var windowManager: WindowManager
        private lateinit var overlayView: View
        private lateinit var overlayView1: View
        private lateinit var swipeOverlay: View
        private var isSwipeOverlayVisible = false
        private lateinit var clickIcon: ImageView
        private lateinit var swipeIcon: ImageView
        private lateinit var animationReceiver: BroadcastReceiver

        private var isClicking = false
        private val handler = Handler(Looper.getMainLooper())
        private var isClickIconDraggable = true
        lateinit var swipeParams: WindowManager.LayoutParams
        // -------- Overlay stack management (grouped version) --------
        private sealed class OverlayEntry {
            data class Click(val view: View) : OverlayEntry()
            data class Swipe(val top: View, val bottom: View, val connector: View) : OverlayEntry()
        }
        private val overlayStack2 = ArrayDeque<OverlayEntry>()

        private fun View.safeAdd(params: WindowManager.LayoutParams) {
            if (this.parent == null) windowManager.addView(this, params)
        }
        private fun View.safeRemove() {
            try { if (this.parent != null) windowManager.removeViewImmediate(this) } catch (_: Exception) {}
        }
        private val overlayClickJobs = mutableMapOf<Int, Job>()
        private var animationJob: Job? = null
        private var allowAnimation = false
        private lateinit var topView: View
        private lateinit var bottomView: View
        private var connectorView: ConnectorLineView? = null
        private var sequenceJob: Job? = null


        val autoClickerPrefs by lazy {
            getSharedPreferences(
                "auto_clicker_prefs",
                Context.MODE_PRIVATE
            )
        }
        var autoClickInterval = 0

        companion object {
            var instance: OverlayService? = null

        }
        override fun onBind(intent: Intent?) = null

        @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
        @SuppressLint("InflateParams", "ClickableViewAccessibility", "UnspecifiedRegisterReceiverFlag")
        override fun onCreate() {
            super.onCreate()
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
            autoClickInterval = autoClickerPrefs.getInt("click_interval", 300)
            overlayView = inflater.inflate(R.layout.overlay_widget, null)
            val params1 = createLayoutParams(50, 200)
            windowManager.addView(overlayView, params1)

            overlayView1 = inflater.inflate(R.layout.overlaywidget1, null)
            val overlayView1Id = View.generateViewId()
            val params2 = createLayoutParams(800, 500)
            overlayView1.safeAdd(params2)
            overlayView1.post {
                overlayStack2.addLast(OverlayEntry.Click(overlayView1))
                Log.d("OverlayStack", "🧩 overlayView1 registered in stack after attach")
            }

            overlayView1.setTag(R.id.overlay_tag_id, overlayView1Id)
            Log.d("OverlayClick", "✅ overlayView1 tag id = $overlayView1Id")

            val playIcon = overlayView.findViewById<ImageView>(R.id.ic_play)
            val settingIcon = overlayView.findViewById<ImageView>(R.id.ic_setting)
            val addIcon = overlayView.findViewById<ImageView>(R.id.ic_add)
            val removeIcon = overlayView.findViewById<ImageView>(R.id.ic_remove)

            clickIcon = overlayView1.findViewById(R.id.click_icon)
            clickIcon.setTag(R.id.overlay_tag_id, R.id.click_icon_unique_id)
            swipeIcon = overlayView.findViewById(R.id.ic_swipe)

            makeDraggableWithClick(overlayView, params1)
            makeDraggableWithClick(clickIcon, params2, overlayView1)

            animationReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (!allowAnimation) {
                        Log.d("OverlayAnimation", "🚫 Ignored animation trigger — not in play mode")
                        return
                    }

                    val x = intent?.getFloatExtra("x", -1f) ?: return
                    val y = intent.getFloatExtra("y", -1f)
                    Log.d("OverlayAnimation", "🔥 Animation trigger at ($x,$y)")

                    animationJob?.cancel()
                    animationJob = CoroutineScope(Dispatchers.Main).launch {
                        showClickEffect(clickIcon)
                    }
                }
            }



            val filter = IntentFilter("AUTO_CLICK_ANIMATION")

            registerReceiver(animationReceiver, filter)


            addIcon.setOnClickListener {
                val inflater = LayoutInflater.from(this)
                val overlayView = inflater.inflate(R.layout.overlaywidget1, null)

                // ✅ Assign a unique tag to each overlay (required for click logic)
                val uniqueId = View.generateViewId()
                overlayView.setTag(R.id.overlay_tag_id, uniqueId)
//            Log.d("AddIcon", "✅ Assigned tag id=$uniqueId to new overlay at index=${overlayStack.size}")

                // Offset for each overlay to prevent overlap
                val offsetStep = 150
                val offset = overlayStack2.size * offsetStep
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = 200 + (offset % 500) // wrap x offset
                    y = 200 + (offset / 2)   // stagger y offset
                }

                // Add to screen and track
                overlayView.safeAdd(params)
                overlayView.post {
                    overlayStack2.addLast(OverlayEntry.Click(overlayView))
                    Log.d("OverlayStack", "🧩 New overlay registered after attach")
                }


                // Draggable
                overlayView.setOnTouchListener(object : View.OnTouchListener {
                    var initialX = 0
                    var initialY = 0
                    var initialTouchX = 0f
                    var initialTouchY = 0f

                    override fun onTouch(v: View?, event: MotionEvent): Boolean {
                        if ((params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0) return false

                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> {
                                initialX = params.x
                                initialY = params.y
                                initialTouchX = event.rawX
                                initialTouchY = event.rawY
                                return true
                            }

                            MotionEvent.ACTION_MOVE -> {
                                params.x = initialX + (event.rawX - initialTouchX).toInt()
                                params.y = initialY + (event.rawY - initialTouchY).toInt()
                                windowManager.updateViewLayout(overlayView, params)
                                return true
                            }

                            else -> return false
                        }
                    }
                })
            }
            playIcon.setOnClickListener {
                // Toggle the state
                isClicking = !isClicking
                isClickIconDraggable = !isClicking
                Log.d("OverlayClick", "▶️ Play toggled. isClicking=$isClicking")

                if (isClicking) {
                    // ---------- START SEQUENTIAL / AUTO MODE ----------
                    allowAnimation = true

                    // 1️⃣ Disable all overlays' touch interactions
                    overlayView1.setTouchableState(false)
                    setSwipeViewsTouchable(false)

                    overlayStack2.forEach { entry ->
                        when (entry) {
                            is OverlayEntry.Click -> entry.view.setTouchableState(false)
                            is OverlayEntry.Swipe -> setSwipeViewsTouchable(false)
                        }
                    }

                    // ⚙️ Decide if sequencer should start
                    if (overlayStack2.size > 1 || (overlayStack2.size == 1 && overlayStack2.first() is OverlayEntry.Swipe)) {
                        // If there are more than one overlay or swipe is active, start sequential execution
                        startSequentialExecution()
                        Log.d("OverlayClick", "🚀 Sequential execution started")
                    } else {
                        // Only one click overlay → perform single click normally
                        val loc = IntArray(2)
                        clickIcon.getLocationOnScreen(loc)
                        val x = loc[0] + clickIcon.width / 2f
                        val y = loc[1] + clickIcon.height / 2f

                        // Send click broadcast
                        sendBroadcast(Intent("AUTO_CLICKER_TOGGLE").apply {
                            putExtra("start", true)
                            putExtra("click", true)
                            putExtra("swipe", false)
                            putExtra("x", x)
                            putExtra("y", y)
                        })

                        Log.d("OverlayClick", "▶️ Single click overlay — normal click mode started")
                    }

                } else {
                    // ---------- STOP EVERYTHING ----------
                    allowAnimation = false

                    // Cancel any ongoing jobs
                    overlayClickJobs.values.forEach { it.cancel() }
                    overlayClickJobs.clear()
                    sequenceJob?.cancel()

                    // Re-enable overlays' touch interactions
                    overlayView1.setTouchableState(true)
                    setSwipeViewsTouchable(true)

                    overlayStack2.forEach { entry ->
                        when (entry) {
                            is OverlayEntry.Click -> entry.view.setTouchableState(true)
                            is OverlayEntry.Swipe -> setSwipeViewsTouchable(true)
                        }
                    }

                    // Stop all broadcasts
                    sendBroadcast(Intent("AUTO_CLICKER_TOGGLE").apply {
                        putExtra("start", false)
                        putExtra("stopAll", true)
                    })

                    // Restore the touch focus to allow user interactions
                    restoreTouchFocus()

                    // Reset overlays' alpha values to normal
                    overlayView1.alpha = 1f
                    if (::topView.isInitialized) topView.alpha = 1f
                    if (::bottomView.isInitialized) bottomView.alpha = 1f
                    connectorView?.alpha = 1f

                    Log.d("OverlayClick", "⏹️ All auto modes stopped and overlays restored")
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
                    if (overlayStack2.isEmpty()) {
                        if (::overlayView1.isInitialized) overlayView1.safeRemove()
                        Toast.makeText(this, "No overlays to remove", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }

                    when (val last = overlayStack2.removeLast()) {
                        is OverlayEntry.Click -> {
                            last.view.safeRemove()
                            Log.d("OverlayRemove", "🧹 Removed click overlay")
                        }
                        is OverlayEntry.Swipe -> {
                            last.top.safeRemove()
                            last.bottom.safeRemove()
                            last.connector.safeRemove()
                            isSwipeOverlayVisible = false
                            Log.d("OverlayRemove", "🧹 Removed swipe group")
                        }
                    }

                    if (overlayStack2.isEmpty() && ::overlayView1.isInitialized) {
                        overlayView1.safeRemove()
                        Log.d("OverlayRemove", "🧹 Default overlay cleaned (stack empty)")
                    }

                    Toast.makeText(this, "Removed last overlay", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Log.e("OverlayRemove", "⚠️ remove failed: ${e.message}")
                    Toast.makeText(this, "Error removing overlay", Toast.LENGTH_SHORT).show()
                }
            }


            swipeIcon.setOnClickListener {
                if (isSwipeOverlayVisible) {
                    Log.d("SwipeOverlay", "Swipe overlay already active.")
                    return@setOnClickListener
                }

                Log.d("SwipeOverlay", "🆕 Initializing independent swipe overlays...")
                isSwipeOverlayVisible = true

                val inflater = LayoutInflater.from(this)

                // 1️⃣ Inflate the draggable buttons
                topView = inflater.inflate(R.layout.top_point, null)
                bottomView = inflater.inflate(R.layout.bottom_point, null)

                connectorView = ConnectorLineView(
                    this,
                    topView.findViewById(R.id.topButton),
                    bottomView.findViewById(R.id.bottomButton)
                )

                // 2️⃣ Connector params with WRAP_CONTENT initially
                val connectorParams = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    else
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT
                )

                // Pehle connector add karo (bottom layer)
                connectorView!!.safeAdd(connectorParams)
                connectorView!!.post {
                    overlayStack2.addLast(OverlayEntry.Swipe(topView, bottomView, connectorView!!))
                    Log.d("OverlayStack", "🧩 Swipe overlay registered as group")
                }

                // 3️⃣ Top aur bottom params
                val topParams = createLayoutParams(300, 300)
                val bottomParams = createLayoutParams(300, 900)

                windowManager.addView(topView, topParams)
                windowManager.addView(bottomView, bottomParams)

                // Sync params
                topView.layoutParams = (topView.layoutParams as WindowManager.LayoutParams)
                bottomView.layoutParams = (bottomView.layoutParams as WindowManager.LayoutParams)

                // 4️⃣ Update connector bounds initially
                updateConnectorBounds()

                // 5️⃣ Make both buttons draggable, aur drag end par connector update
                makeDraggableWithClick(topView.findViewById(R.id.topButton), topParams, topView)
                makeDraggableWithClick(bottomView.findViewById(R.id.bottomButton), bottomParams, bottomView)

                Log.d("SwipeOverlay", "✅ Connector line and buttons added successfully.")
            }






            swipeIcon.setOnLongClickListener {
                showSwipeSettingsOverlayDialog()
                true
            }


            settingIcon.setOnClickListener {
                showSettingsDialog()
            }


        }

        override fun onDestroy() {
            super.onDestroy()
//        handler.removeCallbacks(clickRunnable)
            unregisterReceiver(animationReceiver)

            if (::overlayView.isInitialized) windowManager.removeView(overlayView)
            if (::overlayView1.isInitialized && overlayView1.parent != null)
                windowManager.removeView(overlayView1)

        }
        private fun View.centerOnScreen(): Pair<Float, Float> {
            val loc = IntArray(2)
            getLocationOnScreen(loc)
            return Pair(loc[0] + width / 2f, loc[1] + height / 2f)
        }
        private fun updateConnectorBounds() {
            if (connectorView == null) return

            // Get screen positions of top and bottom views
            val topLoc = IntArray(2)
            val bottomLoc = IntArray(2)
            topView.getLocationOnScreen(topLoc)
            bottomView.getLocationOnScreen(bottomLoc)

            // Calculate min bounding box (left, top, right, bottom)
            val left = minOf(topLoc[0], bottomLoc[0])
            val top = minOf(topLoc[1], bottomLoc[1])
            val right = maxOf(topLoc[0] + topView.width, bottomLoc[0] + bottomView.width)
            val bottom = maxOf(topLoc[1] + topView.height, bottomLoc[1] + bottomView.height)

            // Add padding for line visibility (adjust as needed)
            val padding = 30 // pixels, line aur arrow ke liye
            val width = right - left + padding * 2
            val height = bottom - top + padding * 2

            // Update connector params
            val params = connectorView!!.layoutParams as WindowManager.LayoutParams
            params.width = width
            params.height = height
            params.x = left - padding
            params.y = top - padding

            try {
                windowManager.updateViewLayout(connectorView!!, params)
                connectorView!!.invalidate() // Redraw line
                Log.d("ConnectorUpdate", "Updated bounds: x=${params.x}, y=${params.y}, w=$width, h=$height")
            } catch (e: Exception) {
                Log.e("ConnectorUpdate", "Failed to update connector: ${e.message}")
            }
        }
        private fun startSequentialExecution() {
            val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)

            sequenceJob?.cancel()
            sequenceJob = CoroutineScope(Dispatchers.Default).launch {
                while (isActive) {
                    if (overlayStack2.isEmpty()) { delay(800); continue }

                    for (entry in overlayStack2) {
                        if (!isActive) break

                        when (entry) {
                            is OverlayEntry.Click -> {
                                val clickInterval = prefs.getInt("click_interval", 2000)
                                val clickView = entry.view.findViewById<ImageView>(R.id.click_icon)
                                if (clickView == null) {
                                    Log.w("Sequence", "⚠️ click_icon missing, skipping click entry")
                                } else {
                                    val (cx, cy) = clickView.centerOnScreen()
                                    Log.d("Sequence", "🎯 CLICK slot window=$clickInterval ms @ ($cx,$cy)")

                                    sendBroadcast(Intent("AUTO_CLICKER_TOGGLE").apply {
                                        putExtra("start", true)
                                        putExtra("click", true)
                                        putExtra("swipe", false)
                                        putExtra("x", cx)
                                        putExtra("y", cy)
                                    })

                                    delay(clickInterval.toLong() + 150L)

                                    Log.d("Sequence", "🛰️ Broadcasting CLICK stop")
                                    sendBroadcast(Intent("AUTO_CLICKER_TOGGLE").apply {
                                        putExtra("start", false)
                                        putExtra("click", true)
                                    })
                                }

                                delay(200)
                            }

                            is OverlayEntry.Swipe -> {
                                val swipeInterval = prefs.getInt("swipe_interval", 5000)
                                val topParams = entry.top.layoutParams as WindowManager.LayoutParams
                                val bottomParams = entry.bottom.layoutParams as WindowManager.LayoutParams

                                val fromX = topParams.x + entry.top.width / 2f
                                val fromY = topParams.y + entry.top.height / 2f
                                val toX = bottomParams.x + entry.bottom.width / 2f
                                val toY = bottomParams.y + entry.bottom.height / 2f

                                Log.d("Sequence", "🧭 SWIPE slot=$swipeInterval ms ($fromX,$fromY)->($toX,$toY)")
                                sendBroadcast(Intent("AUTO_CLICKER_TOGGLE").apply {
                                    putExtra("start", true)
                                    putExtra("click", false)
                                    putExtra("swipe", true)
                                    putExtra("fromX", fromX)
                                    putExtra("fromY", fromY)
                                    putExtra("toX", toX)
                                    putExtra("toY", toY)
                                })

                                delay(swipeInterval.toLong() + 200L)

                                Log.d("Sequence", "🛰️ Broadcasting SWIPE stop")
                                sendBroadcast(Intent("AUTO_CLICKER_TOGGLE").apply {
                                    putExtra("start", false)
                                    putExtra("swipe", true)
                                })

                                delay(250)
                            }
                        }

                        // gap before next overlay
                        delay(250)
                    }

                    // loop
                    delay(300)
                }
            }
        }



        fun View.setTouchableState(isTouchable: Boolean) {
            if (this.windowToken == null) return

            val current = this.layoutParams as? WindowManager.LayoutParams ?: return

            // ✅ Clone manually instead of using unavailable constructor
            val updatedParams = WindowManager.LayoutParams(
                current.width,
                current.height,
                current.type,
                current.flags,
                current.format
            ).apply {
                gravity = current.gravity
                x = current.x
                y = current.y
                flags = if (isTouchable) {
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                } else {
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                }
            }

            try {
                // ✅ Apply new flags and sync back
                windowManager.updateViewLayout(this, updatedParams)
                this.layoutParams = updatedParams
                Log.d("OverlayService", "Touchable state set: $isTouchable for $this")
            } catch (e: Exception) {
                Log.e("OverlayService", "Failed to update touch state: ${e.message}")
            }
        }


        private val overlayPositions = mutableListOf<Pair<Float, Float>>()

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
            attachedView: View = dragView,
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
                            // Update connector bounds after drag (for top/bottom views)
                            if (attachedView == topView || attachedView == bottomView) {
                                updateConnectorBounds()
                            }
                            return true
                        }

                        else -> return false
                    }
                }
            })
        }


        private fun showSwipeSettingsOverlayDialog() {
            // enable touch on overlay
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

            // -------- PREFS: load existing saved values --------
            val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
            val savedInterval = prefs.getInt("swipe_interval", 3000)
            val savedDuration = prefs.getInt("swipe_duration", 500)
            val savedRepetitions = prefs.getInt("swipe_repetitions", 1)
            val savedSync = prefs.getBoolean("swipe_sync", false)

            // -------- find all views --------
            val editInterval = view.findViewById<EditText>(R.id.edit_interval_swipe)
            val editDuration = view.findViewById<EditText>(R.id.edit_duration)
            val editRepetitions = view.findViewById<EditText>(R.id.edit_repetitions)
            val switchSync = view.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switch_sync)
            val spinnerUnit = view.findViewById<Spinner>(R.id.spinner_unit)

            // -------- prefill existing values --------
            editInterval.setText(savedInterval.toString())
            editDuration.setText(savedDuration.toString())
            editRepetitions.setText(savedRepetitions.toString())
            switchSync.isChecked = savedSync

            // optional: spinner unit setup (ms / s)
            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                listOf("ms", "s")
            )
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerUnit.adapter = adapter
            spinnerUnit.setSelection(0) // default ms

            // -------- buttons --------
            view.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
                dialog.dismiss()
            }

            view.findViewById<Button>(R.id.btn_save).setOnClickListener {
                val intervalText = editInterval.text.toString()
                val durationText = editDuration.text.toString()
                val repetitionsText = editRepetitions.text.toString()

                val intervalValue = intervalText.toIntOrNull() ?: 3000
                val durationValue = durationText.toIntOrNull() ?: 500
                val repetitionsValue = repetitionsText.toIntOrNull() ?: 1
                val syncValue = switchSync.isChecked

                prefs.edit()
                    .putInt("swipe_interval", intervalValue)
                    .putInt("swipe_duration", durationValue)
                    .putInt("swipe_repetitions", repetitionsValue)
                    .putBoolean("swipe_sync", syncValue)
                    .apply()

                Log.d(
                    "SwipeSettingsDialog",
                    "Saved swipe interval=$intervalValue, duration=$durationValue, reps=$repetitionsValue, sync=$syncValue"
                )

                dialog.dismiss()
            }
        }



        private fun showClickEffect(view: View) {
            view.animate().cancel()
            view.clearAnimation()
            view.scaleX = 1f
            view.scaleY = 1f
            view.alpha = 1f

            val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
            val interval = prefs.getInt("click_interval", 2000)
            val animDuration = (interval * 0.12).toLong().coerceIn(100L, 300L)

            view.animate()
                .scaleX(0.85f)
                .scaleY(0.85f)
                .alpha(0.6f)
                .setDuration(animDuration / 2)
                .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
                .withEndAction {
                    view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .alpha(1f)
                        .setDuration(animDuration / 2)
                        .start()
                }
                .start()
        }
        private fun setSwipeViewsTouchable(isTouchable: Boolean) {
            try {
                val flagsForButtons = if (isTouchable) {
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                } else {
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                }

                // Update overlay views' touchability flags
                if (::topView.isInitialized) {
                    val p = topView.layoutParams as WindowManager.LayoutParams
                    p.flags = flagsForButtons
                    windowManager.updateViewLayout(topView, p)
                }
                if (::bottomView.isInitialized) {
                    val p = bottomView.layoutParams as WindowManager.LayoutParams
                    p.flags = flagsForButtons
                    windowManager.updateViewLayout(bottomView, p)
                }

                // Connector should always pass-through
                connectorView?.let {
                    val p = it.layoutParams as WindowManager.LayoutParams
                    p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    windowManager.updateViewLayout(it, p)
                }

            } catch (e: Exception) {
                Log.e("OverlayService", "setSwipeViewsTouchable error: ${e.message}")
            }
        }


        private fun restoreTouchFocus() {
            try {
                val dummy = View(this)
                val p = WindowManager.LayoutParams(
                    1, 1,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    else
                        WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT
                )
                dummy.setBackgroundColor(android.graphics.Color.TRANSPARENT)
                windowManager.addView(dummy, p)
                Handler(Looper.getMainLooper()).postDelayed({
                    try { windowManager.removeView(dummy) } catch (_: Exception) { }
                }, 200)
                Log.d("OverlayFix", "🟢 Touch focus restored cleanly")
            } catch (e: Exception) {
                Log.e("OverlayFix", "⚠️ RestoreTouchFocus failed: ${e.message}")
            }
        }

    }
    
