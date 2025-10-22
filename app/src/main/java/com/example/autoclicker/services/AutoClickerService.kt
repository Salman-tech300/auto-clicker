package com.example.autoclicker.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.RequiresApi
import com.example.autoclicker.presentation.UnifiedBroadCastReciever
import com.example.autoclicker.presentation.utils.sharingValues
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlinx.coroutines.channels.Channel


class AutoClickerService : AccessibilityService() {

    companion object {
        var instance: AutoClickerService? = null

    }

    private var appToFind: String? = null
    private var developerToFind: String? = null
    private var findKeyWord: String? = null
    private var step = 0
    private val handler = Handler(Looper.getMainLooper())
    private val scrollDelayMillis = 1500L
//    private var clickHandler: Handler? = null
    private var clickRunnable: Runnable? = null

    private var swipeHandler: Handler? = null
    private var swipeRunnable: Runnable? = null

    private var isSwipeMode = false
    private var allowAnimation = false


    private var clickX: Float = -1f
    private var clickY: Float = -1f

    private var fromX: Float = -1f
    private var fromY: Float = -1f
    private var toX: Float = -1f
    private var toY: Float = -1f
//    private val clickHandlers = mutableListOf<Handler>()
//    private val clickRunnables = mutableListOf<Runnable>()
    private lateinit var unifiedReceiver: UnifiedBroadCastReciever
    private var swipeJob: Job? = null
    private var clickJob: Job? = null
    private var masterJob: Job? = null

    // 🔹 Gesture queue system
    private lateinit var clickChannel: Channel<GestureDescription>
    private lateinit var swipeChannel: Channel<GestureDescription>
    private var firstClickDone = false
    private var firstSwipeDone = false




    fun onReceiveIntent(action: String?, intent: Intent?) {
        Log.d("AutoClickService", "onReceived action call in accessibility service: $action")

        when (intent?.action) {

            // 🔹 SEARCH RESULT HANDLER (same as before)
            "AUTO_CLICK_SEARCH_RESULT" -> {
                findKeyWord = intent.getStringExtra("KeyWord")?.trim()
                appToFind = intent.getStringExtra("appTitle")?.trim()
                developerToFind = intent.getStringExtra("developerName")?.trim()

                step = 0
                Log.d(
                    "AutoClickerService",
                    "keyWord ='$findKeyWord'🔍 Searching: App='$appToFind', Dev='$developerToFind'"
                )
                handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
            }

            // 🔹 NORMAL AUTO CLICK / SWIPE TOGGLE (from OverlayService play button)
            "AUTO_CLICKER_TOGGLE" -> {
                val shouldStart = intent.getBooleanExtra("start", false)
                val isClick = intent.getBooleanExtra("click", false)
                val isSwipe = intent.getBooleanExtra("swipe", false)

                val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
                val storedX = prefs.getFloat("last_click_x", -1f)
                val storedY = prefs.getFloat("last_click_y", -1f)

                clickX = intent.getFloatExtra("x", storedX)
                clickY = intent.getFloatExtra("y", storedY)

                fromX = intent.getFloatExtra("fromX", -1f)
                fromY = intent.getFloatExtra("fromY", -1f)
                toX = intent.getFloatExtra("toX", -1f)
                toY = intent.getFloatExtra("toY", -1f)

                Log.d(
                    "AutoClickerService",
                    "▶️ start=$shouldStart | click=$isClick | swipe=$isSwipe"
                )
                Log.d(
                    "AutoClickerService",
                    "Coords: Click=($clickX,$clickY), Swipe=($fromX,$fromY → $toX,$toY)"
                )

//                if (shouldStart && autoClickJob?.isActive == true) {
//                    Log.d("AutoClickerService", "⏭️ Already running — ignoring duplicate start")
//                    return
//                }

             /*   if (shouldStart) {
                    // ❌ pehle dono ko mat roko — sirf jo restart ho raha usko stop karo
                    if (isClick) stopAutoClicking()
                    if (isSwipe) stopAutoSwiping()

                    // ✅ independent start (parallel)
                    if (isClick && clickX >= 0 && clickY >= 0) {
                        Log.d("AutoClickerService", "🚀 Starting Auto Clicking")
                        startAutoClickingAt(clickX, clickY)
                    }
                    if (isSwipe && fromX >= 0 && fromY >= 0 && toX >= 0 && toY >= 0) {
                        Log.d("AutoClickerService", "🚀 Starting Auto Swiping")
                        startAutoSwiping(fromX, fromY, toX, toY)
                    }
                } else
                {
                    // Stop: 'stopAll' ko respect karo warna selective stop
                    val stopAll = intent.getBooleanExtra("stopAll", false)
                    if (stopAll) {
                        stopAutoClicking()
                        stopAutoSwiping()
                    } else {
                        if (isClick) stopAutoClicking()
                        if (isSwipe) stopAutoSwiping()
                    }
                    Log.d("AutoClickerService", "🛑 Stopped selective auto modes (stopAll=$stopAll)")
                }
                Log.d("AutoClickerService", "🔍 Broadcast details: start=$shouldStart click=$isClick swipe=$isSwipe")
*/
                if (shouldStart) {
                    // Don't cancel both jobs, only cancel the relevant one
                    if (isClick) stopAutoClicking()
                    if (isSwipe) stopAutoSwiping()

                    if (isClick && clickX >= 0 && clickY >= 0) {
                        Log.d("AutoClickerService", "🚀 Starting Auto Clicking")
                        startAutoClickingAt(clickX, clickY)
                    }
                    if (isSwipe && fromX >= 0 && fromY >= 0 && toX >= 0 && toY >= 0) {
                        Log.d("AutoClickerService", "🚀 Starting Auto Swiping")
                        startAutoSwiping(fromX, fromY, toX, toY)
                    }
                } else {
                    // Selectively stop jobs
                    val stopAll = intent.getBooleanExtra("stopAll", false)
                    if (stopAll) {
                        stopAutoClicking()
                        stopAutoSwiping()
                    } else {
                        if (isClick) stopAutoClicking()
                        if (isSwipe) stopAutoSwiping()
                    }
                    Log.d("AutoClickerService", "🛑 Stopped selective auto modes (stopAll=$stopAll)")
                }



            }



            // 🔹 fallback for any unknown broadcast
            else -> {
                Log.w(
                    "AutoClickerService",
                    "❓ Received unknown intent action: ${intent?.action}"
                )
            }
        }
    }


    @RequiresApi(Build.VERSION_CODES.O)
    override fun onServiceConnected() {
        instance=this
        // 🔹 Initialize gesture queue processor here (guaranteed lifecycle start)
        clickChannel = Channel(Channel.UNLIMITED)
        swipeChannel = Channel(Channel.UNLIMITED)

// 🔹 Processor for click gestures
        CoroutineScope(Dispatchers.Main).launch {
            for (gesture in clickChannel) {
                dispatchGesture(gesture, null, null)
                delay(150) // safe spacing
            }
        }

// 🔹 Processor for swipe gestures — ALWAYS on Main
        CoroutineScope(Dispatchers.Main).launch {
            for (gesture in swipeChannel) {
                dispatchGesture(gesture, null, null)
                delay(250) // swipes take longer
            }
        }



        Log.d("AutoClickerService", "✅ Separate click/swipe processors initialized")


        unifiedReceiver = UnifiedBroadCastReciever()

        val filter = IntentFilter().apply {
            addAction("AUTO_CLICK_SEARCH_RESULT")
            addAction("AUTO_CLICKER_TOGGLE")
            addAction("AUTO_SWIPE_TRIGGER")

        }

        registerReceiver(unifiedReceiver, filter, Context.RECEIVER_NOT_EXPORTED)

    }


    override fun onDestroy() {
        super.onDestroy()
        masterJob?.cancel()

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
                    clipboard.setPrimaryClip(ClipData.newPlainText("search", findKeyWord))
                    inputField.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                    inputField.performAction(AccessibilityNodeInfo.ACTION_PASTE)
                    Log.d("AutoClickerService", "⌨️ Pasted: $findKeyWord")
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                }
            }

            3 -> {
                val inputField = findEditableNode(rootInActiveWindow ?: root)

                if (inputField != null) {
                    val rootNode = rootInActiveWindow ?: root
                    val suggestion = findSuggestionTextNode(rootNode)

                    if (suggestion != null) {
                        val rect = Rect()
                        suggestion.getBoundsInScreen(rect)
                        performClickGesture(rect.centerX(), rect.centerY())
                        Log.d("AutoClickerService", "✅ Clicked suggestion: ${suggestion.text}")
                    } else {
                        Log.w("AutoClickerService", "❌ No suggestion found — trying IME enter")

                        val enterWorked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val actionId = AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id
                            inputField.performAction(actionId).also {
                                Log.d("AutoClickerService", if (it) "✅ IME Enter action worked" else "⚠️ IME Enter failed")
                            }
                        } else {
                            false
                        }

                        if (!enterWorked) {
                            Log.d("AutoClickerService", "🔁 Sending KEYCODE_ENTER fallback")
                            sendEnterKeyEvent()
                        }
                    }

                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                } else {
                    Log.w("AutoClickerService", "⚠️ No input field found")
                }
            }

            4 -> {
                Log.d("AutoClickerService", "📋 Searching list for app match")

                logAllNodes(rootInActiveWindow)

                if (findAndClickMatchingApp(root, appToFind!!, developerToFind!!)) {
                    step++
                    handler.postDelayed({ proceedStep() }, sharingValues.delayMillis)
                } else if (scrollListView(root)) {
                    Log.d("AutoClickerService", "🔄 Scrolling down…")
                    handler.postDelayed({ proceedStep() }, scrollDelayMillis)
                } else {
                    val viewMoreNode = findButtonByText(root, listOf("view more", "how more", "see more"))
                    if (viewMoreNode != null && getClickableParent(viewMoreNode)
                            ?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
                    ) {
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

    private fun logAllNodes(root: AccessibilityNodeInfo?, depth: Int = 0) {
        if (root == null) return

        val indent = "  ".repeat(depth)
        val rect = Rect()
        root.getBoundsInScreen(rect)

        val text = root.text?.toString()?.trim().orEmpty()
        val viewId = root.viewIdResourceName?.toString()?.trim().orEmpty()
        val contentDesc = root.contentDescription?.toString()?.trim().orEmpty()
        val className = root.className?.toString() ?: "?"

        Log.d(
            "ScreenDump",
            "$indent📦 [$className] text=\"$text\" viewId=\"$viewId\" contentDesc=\"$contentDesc\" bounds=$rect"
        )

        for (i in 0 until root.childCount) {
            logAllNodes(root.getChild(i), depth + 1)
        }
    }

    private fun findSuggestionTextNode(root: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (root == null) return null

        val nodes = ArrayList<AccessibilityNodeInfo>()
        collectAllNodes(root, nodes)

        return nodes.firstOrNull { node ->
            node.text != null &&
                    node.className?.contains("TextView", ignoreCase = true) == true &&
                    node.isVisibleToUser &&
                    node.parent != null &&
                    node.parent?.className?.contains("LinearLayout", ignoreCase = true) == true
        }
    }
    private fun sendEnterKeyEvent() {
        try {
            val command = "input keyevent KEYCODE_ENTER"
            Runtime.getRuntime().exec(command)
        } catch (e: Exception) {
            Log.e("AutoClickerService", "❌ Failed to send KEYCODE_ENTER: ${e.message}")
        }
    }


    private fun startAutoClickingAt(x: Float, y: Float) {
        val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
        val interval = prefs.getInt("click_interval", 2000)

        clickJob?.cancel()
        clickJob = CoroutineScope(Dispatchers.Default).launch {
            Log.d("AutoClickerService", "🔁 Click loop start ($x,$y) every $interval")
            delay(500) // 🌡 warm-up: first click miss ko avoid karta hai
            while (isActive) {
                clickUsingGesture(x.toInt(), y.toInt())
                delay(interval.toLong())
            }
        }
    }

    private fun startAutoSwiping(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
        val interval = prefs.getInt("swipe_interval", 7000)

        swipeJob?.cancel()
        swipeJob = CoroutineScope(Dispatchers.Default).launch {
            Log.d("AutoClickerService", "🔁 Swipe loop start every $interval")
            delay(500) // 🌡 warm-up: first swipe miss ko avoid karta hai
            while (isActive) {
                performSwipe(fromX, fromY, toX, toY)
                delay(interval.toLong())
            }
        }
    }


    private fun stopAutoClicking() {
        clickJob?.cancel()
        clickJob = null
        firstClickDone = false
        Log.d("AutoClickerService", "🛑 Click job stopped")
    }

    private fun stopAutoSwiping() {
        swipeJob?.cancel()
        swipeJob = null
        firstSwipeDone = false
        Log.d("AutoClickerService", "🛑 Swipe job stopped")
    }


    private suspend fun dispatchBlockingGesture(tag: String, gesture: GestureDescription) {
        val done = CompletableDeferred<Boolean>()
        withContext(Dispatchers.Main) {
            dispatchGesture(gesture, object : GestureResultCallback() {
                override fun onCompleted(gd: GestureDescription?) {
                    Log.d("GestureDispatch", "✅ $tag completed")
                    done.complete(true)
                }
                override fun onCancelled(gd: GestureDescription?) {
                    Log.w("GestureDispatch", "❌ $tag cancelled by system")
                    done.complete(false)
                }
            }, null)
        }
        done.await()
    }

    suspend fun clickUsingGesture(x: Int, y: Int) {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()

        Log.d("AutoClickerService", "🖱️ Dispatching click gesture at ($x, $y)")
        dispatchBlockingGesture("Click($x,$y)", gesture)

        withContext(Dispatchers.Main) {
            sendBroadcast(Intent("AUTO_CLICK_ANIMATION").apply { putExtra("x", x); putExtra("y", y) })
        }
    }


    suspend fun performSwipe(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        val prefs = getSharedPreferences("auto_clicker_prefs", Context.MODE_PRIVATE)
        val duration = prefs.getInt("swipe_duration", 500)
        val path = Path().apply { moveTo(fromX, fromY); lineTo(toX, toY) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, duration.toLong()))
            .build()

        Log.d("AutoSwipe", "🧭 Dispatching swipe gesture ($fromX,$fromY)->($toX,$toY)")
        dispatchBlockingGesture("Swipe($fromX,$fromY)->($toX,$toY)", gesture)
    }






    private fun getNodeBottom(node: AccessibilityNodeInfo?): Int {
        val rect = Rect()
        node?.getBoundsInScreen(rect)
        return rect.bottom
    }

    private fun findTextNode(node: AccessibilityNodeInfo?, text: String): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()
                ?.contains(text, ignoreCase = true) == true && node.isVisibleToUser
        ) return node
        for (i in 0 until node.childCount) {
            findTextNode(node.getChild(i), text)?.let { return it }
        }
        return null
    }

    private fun findExactTextNode(
        node: AccessibilityNodeInfo?,
        exact: String,
    ): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.text?.toString()?.trim()
                ?.equals(exact, ignoreCase = true) == true && node.isVisibleToUser
        ) return node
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

    private fun findFirstTextNodeBelow(
        node: AccessibilityNodeInfo?,
        minTop: Int,
    ): AccessibilityNodeInfo? {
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

    private fun findButtonByText(
        node: AccessibilityNodeInfo?,
        labels: List<String>,
    ): AccessibilityNodeInfo? {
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
    private fun scrollListView(node: AccessibilityNodeInfo?): Boolean { // ye final hy jis me scrolling krta ha
        if (node == null) return false
        if (node.isScrollable && node.isVisibleToUser) {
            return node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }
        for (i in 0 until node.childCount) {
            if (scrollListView(node.getChild(i))) return true
        }
        return false
    }
/*
private fun scrollListView(root: AccessibilityNodeInfo?): Boolean {
    if (root == null) return false

    val className = root.className?.toString() ?: ""

    // ✅ Scroll only if it's a known list type
    if ((className.contains("RecyclerView", true) ||
                className.contains("ListView", true) ||
                className.contains("ScrollView", true)) &&
        root.actionList.any { it.id == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD }) {

        Log.d("AutoClickerService", "↕️ Scrolling node: $className")
        return root.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
    }

    // 🔁 Otherwise keep searching in children
    for (i in 0 until root.childCount) {
        if (scrollListView(root.getChild(i))) return true
    }
    return false
}
*/


    private fun findAndClickMatchingApp(
        root: AccessibilityNodeInfo?,
        appName: String,
        developerName: String,
    ): Boolean {
        if (root == null) return false

        val nodeList = ArrayList<AccessibilityNodeInfo>()
        collectAllNodes(root, nodeList)

        val listOfAppNames = appName.split(",").map { it.trim() }

        Log.i("AutoClickerService", "listOfAppNames: $listOfAppNames")

        for (node in nodeList) {
            val desc = node.contentDescription?.toString()?.trim()
            val text = node.text?.toString()?.trim()

            val fullText = listOfNotNull(desc, text).joinToString(" ").lowercase()

            // Check if node matches any app name
            if (listOfAppNames.any { fullText.contains(it.lowercase()) }) {
                // Try to find developer name nearby (parent or sibling nodes)
                val parent = node.parent ?: continue
                val devMatch = hasDeveloperNearby(parent, developerName)
                if (devMatch) {
                    val bounds = Rect()
                    node.getBoundsInScreen(bounds)
                    val clickable = getClickableParent(node)
                    if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        Log.d("AutoClickerService", "✅ Clicked node by match")
                        return true
                    } else {
                        performClickGesture(bounds.centerX(), bounds.centerY())
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun hasDeveloperNearby(node: AccessibilityNodeInfo, developerName: String): Boolean {
        val developer = developerName.lowercase()

        // Check current node
        val selfText = node.text?.toString()?.lowercase() ?: ""
        val selfDesc = node.contentDescription?.toString()?.lowercase() ?: ""
        if (selfText.contains(developer) || selfDesc.contains(developer)) return true

        // Check children
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val childText = child.text?.toString()?.lowercase() ?: ""
            val childDesc = child.contentDescription?.toString()?.lowercase() ?: ""
            if (childText.contains(developer) || childDesc.contains(developer)) return true
        }

        return false
    }


    private fun collectAllNodes(
        node: AccessibilityNodeInfo?,
        list: MutableList<AccessibilityNodeInfo>,
    ) {
        if (node == null) return
        list.add(node)
        for (i in 0 until node.childCount) {
            collectAllNodes(node.getChild(i), list)
        }
    }

}
