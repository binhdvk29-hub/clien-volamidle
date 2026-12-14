package com.example.webview

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.KeepAliveService
import com.example.data.PreferencesManager
import com.example.model.CharacterStats
import com.example.model.TabLifecycleState
import com.example.model.TabLimits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.UUID

class KeepAliveWebView(context: Context) : WebView(context) {
    var keepAliveInBackground: Boolean = false
    var lastTouchTimeMs: Long = 0L
    private var lastTouchSyncAtMs: Long = 0L

    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
        if (ev != null) {
            val now = System.currentTimeMillis()
            lastTouchTimeMs = now
            when (ev.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN,
                android.view.MotionEvent.ACTION_POINTER_DOWN -> {
                    lastTouchSyncAtMs = now
                    post {
                        runCatching {
                            evaluateJavascript("window.__isUserTouching=true;if(window.__vlmTouchStamp)window.__vlmTouchStamp(true);", null)
                        }
                    }
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    if (now - lastTouchSyncAtMs >= 900L) {
                        lastTouchSyncAtMs = now
                        post {
                            runCatching {
                                evaluateJavascript("window.__isUserTouching=true;if(window.__vlmTouchStamp)window.__vlmTouchStamp(true);", null)
                            }
                        }
                    }
                }
                android.view.MotionEvent.ACTION_UP,
                android.view.MotionEvent.ACTION_CANCEL -> {
                    lastTouchSyncAtMs = now
                    post {
                        runCatching {
                            evaluateJavascript("window.__isUserTouching=false;if(window.__vlmTouchStamp)window.__vlmTouchStamp(false);", null)
                        }
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchWindowVisibilityChanged(visibility: Int) {
        if (keepAliveInBackground && visibility != View.VISIBLE) {
            super.dispatchWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.dispatchWindowVisibilityChanged(visibility)
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (keepAliveInBackground && visibility != View.VISIBLE) {
            super.onWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.onWindowVisibilityChanged(visibility)
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        if (keepAliveInBackground && visibility != View.VISIBLE) {
            super.onVisibilityChanged(changedView, View.VISIBLE)
        } else {
            super.onVisibilityChanged(changedView, visibility)
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        if (keepAliveInBackground) {
            super.onWindowFocusChanged(true)
        } else {
            super.onWindowFocusChanged(hasWindowFocus)
        }
    }
}

class GameTabManager(
    private val context: Context,
    private val prefs: PreferencesManager,
    private val coroutineScope: CoroutineScope
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    private val contextWrappers = Array(TabLimits.SLOT_COUNT) {
        android.content.MutableContextWrapper(context)
    }

    fun updateActivityContext(activityContext: Context) {
        for (wrapper in contextWrappers) {
            if (wrapper.baseContext !== activityContext) {
                wrapper.baseContext = activityContext
            }
        }
    }

    private val _isSystemRunning = MutableStateFlow(false)
    val isSystemRunning: StateFlow<Boolean> = _isSystemRunning.asStateFlow()

    private val _characterStatsList = MutableStateFlow<List<CharacterStats>>(
        (0 until TabLimits.SLOT_COUNT).map {
            CharacterStats(tabIndex = it, state = TabLifecycleState.IDLE)
        }
    )
    val characterStatsList: StateFlow<List<CharacterStats>> = _characterStatsList.asStateFlow()

    private val _gameLogs = MutableStateFlow<List<String>>(emptyList())
    val gameLogs: StateFlow<List<String>> = _gameLogs.asStateFlow()

    fun appendGameLog(tabIndex: Int, message: String) {
        val clean = message.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) return
        val ts = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        val entry = "[$ts] [Tab ${tabIndex + 1}] $clean"
        mainHandler.post {
            val next = ArrayList<String>((_gameLogs.value.size + 1).coerceAtMost(251))
            next.add(entry)
            next.addAll(_gameLogs.value.take(249))
            _gameLogs.value = next
        }
    }

    fun clearGameLogs() {
        mainHandler.post {
            _gameLogs.value = emptyList()
        }
    }

    private val webViews = arrayOfNulls<KeepAliveWebView>(TabLimits.SLOT_COUNT)
    private val isTabActive = BooleanArray(TabLimits.SLOT_COUNT) { false }

    val isLowRam: Boolean = isLowRamDevice()
    private val hasLowTotalRam: Boolean = hasLowTotalRamDevice()
    val isConstrainedMemory: Boolean
        get() = isLowRam || hasLowTotalRam || DeviceProfiler.isVirtualEnvironment
    val maxTabCount: Int = if (isLowRam) TabLimits.RECOMMENDED_MAX else TabLimits.HARD_MAX

    @Volatile
    private var hasRecoveredFromOom: Boolean = false

    @Volatile
    private var tabCount: Int = prefs.getTabCount()
        .coerceIn(TabLimits.MIN, maxTabCount)

    private val _tabCountState = MutableStateFlow(tabCount)
    val tabCountState: StateFlow<Int> = _tabCountState.asStateFlow()

    var onFpsChanged: ((Int) -> Unit)? = null

    private var loginAllJob: Job? = null
    private var loginQueueJob: Job? = null
    private var periodicWatchdogJob: Job? = null
    private var garbageCollectionJob: Job? = null

    private val mainFrameRetryCount = IntArray(TabLimits.SLOT_COUNT) { 0 }
    private val lastGameLogAtMs = LongArray(TabLimits.SLOT_COUNT) { 0L }
    private val lastLoginStepAtMs = LongArray(TabLimits.SLOT_COUNT) { 0L }
    private val lastScanHeartbeatMs = LongArray(TabLimits.SLOT_COUNT) { System.currentTimeMillis() }
    private val gameLogStickyMs = 8_000L
    private val lastMainFrameError = arrayOfNulls<Int>(TabLimits.SLOT_COUNT)
    private val retryRunnables = arrayOfNulls<Runnable>(TabLimits.SLOT_COUNT)
    private val recoveryRunnables = arrayOfNulls<Runnable>(TabLimits.SLOT_COUNT)
    private val slotAttachers = arrayOfNulls<(WebView) -> Unit>(TabLimits.SLOT_COUNT)

    @Volatile
    private var isSleepModeActive = false

    @Volatile
    private var isAppInBackgroundFlag = false

    @Volatile
    private var isHideMapSynced: Boolean = prefs.getHideMap()

    @Volatile
    private var isHideGameSynced: Boolean = prefs.getHideGame()

    @Volatile
    private var isPcModeActive: Boolean = prefs.getPcMode()

    private val ultraLightTabs = BooleanArray(TabLimits.SLOT_COUNT) { i -> prefs.getUltraLight(i) }

    @Volatile
    private var visibleTabsInLayout: Set<Int> = (0 until TabLimits.SLOT_COUNT).toSet()

    @Volatile
    private var selectedTabIndexState: Int = 0

    private val recoveryHistory =
        Array(TabLimits.SLOT_COUNT) { java.util.ArrayDeque<Long>() }
    private val recoveryBlocked = BooleanArray(TabLimits.SLOT_COUNT) { false }

    private val excessStaggerRunnables = mutableListOf<Runnable>()
    private var excessSellToken: String = ""
    private val excessPendingTabs = mutableSetOf<Int>()
    private var excessOkCount: Int = 0
    private var excessFailCount: Int = 0
    private var excessSummaryTimeoutRunnable: Runnable? = null

    private val autoPilot: GameAutoPilot = GameAutoPilot(
        scope = coroutineScope,
        tabCount = { tabCount },
        initialConfigJsonForTab = { i -> prefs.getAutoConfig(i) },
        webViewAt = { i -> webViews.getOrNull(i) },
        isTabActive = { i -> isTabActive.getOrNull(i) == true },
        isSystemRunning = { _isSystemRunning.value }
    )

    fun saveAutoConfigOnly(tabIndex: Int, json: String?) {
        autoPilot.saveConfigOnly(tabIndex, json)
        val cfg = autoPilot.currentConfig(tabIndex)
        appendGameLog(tabIndex, "Luu Tab ${tabIndex + 1} (auto=${if (cfg.on) "BAT" else "TAT"}, ChiLT=${if (cfg.thapNeDon) cfg.thapAfterMode else "Tat"}, TBK=${cfg.tbk}, tinVat=${cfg.tbkTinVat}, SauHD=${if (!cfg.afterDailyEnabled) "Tat" else if (cfg.afterDailyFarm) "LC:${cfg.farmMap}" else if (cfg.thap) "LT:${cfg.thapAfterMode}" else "Tat"}, QHT=${cfg.qht}/${cfg.qhtMua})")
    }

    fun updateAutoConfig(tabIndex: Int, json: String?, immediate: Boolean = true) {
        autoPilot.updateConfig(tabIndex, json, immediate = immediate)
    }

    fun resetAutoDailyCounters(tabIndex: Int? = null) {
        autoPilot.resetDailyCounters(tabIndex)
    }

    fun updateVisibleTabs(visibleIndices: Set<Int>, selectedTabIndex: Int = selectedTabIndexState) {
        val layoutUnchanged = (visibleTabsInLayout == visibleIndices)
        val selectionUnchanged = (selectedTabIndexState == selectedTabIndex)
        if (layoutUnchanged && selectionUnchanged) return
        visibleTabsInLayout = visibleIndices
        selectedTabIndexState = selectedTabIndex
        val bg = isAppInBackgroundFlag
        val isMultiVisible = visibleIndices.size > 1
        for (i in 0 until tabCount) {
            val wv = webViews[i] ?: continue
            val keepBg = bg || !visibleIndices.contains(i)
            val isMultiUnselected = isMultiVisible && visibleIndices.contains(i) && i != selectedTabIndex
            wv.keepAliveInBackground = keepBg
            if (isTabActive[i]) {
                try {
                    wv.onResume()
                    wv.resumeTimers()
                    applyRendererPriority(i, wv)
                    if (wv.url != null && wv.url != "about:blank") {
                        wv.evaluateJavascript(
                            "window.__isAppInBackground = $keepBg;window.__vlmMultiTabUnselected = $isMultiUnselected;",
                            null
                        )
                    }
                } catch (_: Exception) {}
            } else {
                applyRendererPriority(i, wv)
            }
        }
        if (!layoutUnchanged) {
            mainHandler.postDelayed({ adjustAllViewports() }, 180L)
        }
    }

    fun registerSlot(tabIndex: Int, attacher: (WebView) -> Unit) {
        if (tabIndex in webViews.indices) {
            slotAttachers[tabIndex] = attacher
        }
    }

    fun markUiInteraction(tabIndex: Int? = null) {
        val now = System.currentTimeMillis()
        if (tabIndex != null && tabIndex in webViews.indices) {
            val wv = webViews[tabIndex]
            if (wv != null) {
                wv.lastTouchTimeMs = now
                mainHandler.post {
                    runCatching {
                        if (wv.url != null && wv.url != "about:blank") {
                            wv.evaluateJavascript("if(window.__vlmTouchStamp)window.__vlmTouchStamp(false);", null)
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val MAX_MAIN_FRAME_RETRY = 5
        private const val MAIN_FRAME_RETRY_BASE_MS = 2500L
        private const val HEARTBEAT_STALE_MS = 180_000L
        private const val MAX_RECOVERIES_IN_WINDOW = 3
        private const val RECOVERY_WINDOW_MS = 120_000L
        private const val RECOVERY_BASE_DELAY_MS = 3_000L
        private const val RECOVERY_ATTEMPT_BACKOFF_MS = 3_500L
        private const val RECOVERY_TAB_STAGGER_MS = 1_800L
        private const val CONSTRAINED_RAM_BYTES = 4L * 1024L * 1024L * 1024L
        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36 VoLamIdle/1.0"
        private val TRANSPARENT_PNG = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, 0xC4.toByte(),
            0x89.toByte(), 0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41,
            0x54, 0x78, 0x9C.toByte(), 0x63, 0x00, 0x01, 0x00, 0x00,
            0x05, 0x00, 0x01, 0x0D, 0x0A, 0x2D, 0xB4.toByte(), 0x00,
            0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(),
            0x42, 0x60, 0x82.toByte()
        )
        private val EMPTY_BYTES = ByteArray(0)
        private val BLOCKED_IMG_REGEX = Regex("\\.(png|jpe?g|webp|gif|svg|ico|bmp)(?:\\?|#|$)", RegexOption.IGNORE_CASE)
        private val BLOCKED_MEDIA_REGEX = Regex("\\.(mp3|wav|ogg|m4a|aac|flac|mp4|webm|woff2?|ttf|otf)(?:\\?|#|$)", RegexOption.IGNORE_CASE)
    }

    private fun isLowRamDevice(): Boolean = try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true
    } catch (_: Exception) {
        false
    }

    private fun hasLowTotalRamDevice(): Boolean = try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am != null) {
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            mi.totalMem in 1L..CONSTRAINED_RAM_BYTES
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }

    internal fun resolveRendererPriority(tabIndex: Int): Pair<Int, Boolean> {
        val active = isTabActive.getOrNull(tabIndex) == true
        if (!active) {
            return WebView.RENDERER_PRIORITY_WAIVED to true
        }
        // Giu quyen uu tien cao cho tat ca tab dang hoat dong (ke ca tab an) de Android/Chromium khong dong bang JS
        return WebView.RENDERER_PRIORITY_IMPORTANT to false
    }

    private fun applyRendererPriority(tabIndex: Int, wv: WebView) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val (prio, waived) = resolveRendererPriority(tabIndex)
            try {
                wv.setRendererPriorityPolicy(prio, waived)
            } catch (_: Exception) {}
        }
    }

    internal fun computeRecoveryDelayMs(tabIndex: Int, attemptInWindow: Int, didCrash: Boolean): Long {
        val attempt = attemptInWindow.coerceAtLeast(1)
        val oomExtra = if (didCrash) 0L else 1_200L
        return RECOVERY_BASE_DELAY_MS +
            (attempt - 1) * RECOVERY_ATTEMPT_BACKOFF_MS +
            (tabIndex.coerceAtLeast(0) * RECOVERY_TAB_STAGGER_MS) +
            oomExtra
    }

    init {
        DeviceProfiler.setSelectedMode(prefs.getDeviceOptModeOrNull())
        mainHandler.post {
            for (i in 0 until tabCount) {
                getOrCreateWebView(i)
            }
        }
        startBackgroundLoops()
        autoPilot.start()
    }

    fun setTabCount(requested: Int): Int {
        val target = requested.coerceIn(TabLimits.MIN, maxTabCount)
        val old = tabCount
        if (target == old) return target

        if (target < old) {
            for (i in target until old) {
                isTabActive[i] = false
            }
        }

        tabCount = target
        prefs.setTabCount(target)
        _tabCountState.value = target

        mainHandler.post {
            if (target < old) {
                for (i in target until old) {
                    if (i >= tabCount) {
                        tearDownSlot(i)
                    }
                }
            }

            val fpsThreshold = DeviceProfiler.autoFpsThresholdTabCount()
            if ((tabCount > TabLimits.RECOMMENDED_MAX || (DeviceProfiler.isVirtualEnvironment && tabCount >= fpsThreshold)) &&
                prefs.getFps() != 30
            ) {
                applyFps(30)
                onFpsChanged?.invoke(30)
                runCatching {
                    Toast.makeText(
                        context,
                        "Đã hạ xuống 30 FPS để giữ ổn định khi chạy $tabCount tab.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            if (target > old && _isSystemRunning.value) {
                val stagger = DeviceProfiler.tabStaggerMs()
                for (i in old until target) {
                    mainHandler.postDelayed({
                        if (i < tabCount) openSingleTab(i)
                    }, stagger * (i - old))
                }
            }

            adjustAllViewports()
        }
        return target
    }

    private fun tearDownSlot(i: Int) {
        if (i !in webViews.indices) return
        isTabActive[i] = false
        retryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
        retryRunnables[i] = null
        recoveryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
        recoveryRunnables[i] = null
        try {
            val old = webViews[i]
            (old?.parent as? ViewGroup)?.removeView(old)
        } catch (_: Exception) {}
        try {
            webViews[i]?.destroy()
        } catch (_: Exception) {}
        webViews[i] = null
        mainFrameRetryCount[i] = 0
        lastMainFrameError[i] = null
        setTabState(i, TabLifecycleState.OFFLINE)
        updateStatus(i, "Đã dừng (Offline)")
        autoPilot.onTabRemoved(i)
    }

    private fun getClusterId(): String {
        return when (prefs.getCluster()) {
            "Cụm 2" -> "2"
            "Cụm 3" -> "3"
            else -> "1"
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(tabIndex: Int): WebView {
        require(tabIndex in webViews.indices) { "tabIndex $tabIndex ngoài dải slot" }
        val existing = webViews[tabIndex]
        if (existing != null) {
            return existing
        }

        val webView = KeepAliveWebView(contextWrappers[tabIndex])
        val clusterId = getClusterId()
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            try {
                WebViewCompat.setProfile(webView, "Isolated_Cluster_${clusterId}_Tab_${tabIndex}")
            } catch (_: Exception) {}
        }

        applyRendererPriority(tabIndex, webView)

        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = false
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            allowFileAccess = false
            allowContentAccess = false
            setNeedInitialFocus(false)
            setGeolocationEnabled(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = MOBILE_USER_AGENT
            javaScriptCanOpenWindowsAutomatically = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                offscreenPreRaster = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = false
            }
        }

        webView.addJavascriptInterface(AndroidGameBridge(tabIndex), "AndroidBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val url = request?.url?.toString() ?: return null
                if (!(isHideGameSynced || ultraLightTabs.getOrNull(tabIndex) == true)) return null
                if (request.isForMainFrame) return null
                val lower = url.lowercase()
                if (lower.startsWith("data:") || lower.startsWith("blob:") ||
                    lower.contains("captcha") || lower.contains("favicon")) return null
                if (BLOCKED_IMG_REGEX.containsMatchIn(url)) {
                    return WebResourceResponse("image/png", null, ByteArrayInputStream(TRANSPARENT_PNG))
                }
                if (BLOCKED_MEDIA_REGEX.containsMatchIn(url)) {
                    return WebResourceResponse("application/octet-stream", null, ByteArrayInputStream(EMPTY_BYTES))
                }
                return null
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                lastMainFrameError[tabIndex] = null
                lastScanHeartbeatMs[tabIndex] = System.currentTimeMillis()
                if (url != "about:blank" && isTabActive[tabIndex]) {
                    updateStatus(tabIndex, "Đang tải trang...")
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val fps = prefs.getFps()
                val hiddenOrBg = isAppInBackgroundFlag || !visibleTabsInLayout.contains(tabIndex)
                val isMultiUnselected = visibleTabsInLayout.size > 1 && visibleTabsInLayout.contains(tabIndex) && tabIndex != selectedTabIndexState
                (view as? KeepAliveWebView)?.keepAliveInBackground = hiddenOrBg
                val currentSpec = DeviceProfiler.currentSpec()
                view?.evaluateJavascript(
                    GameScriptInjector.buildFpsLimiterScript(fps, DeviceProfiler.isEmulator, currentSpec),
                    null
                )
                view?.evaluateJavascript(
                    "window.__isAppInBackground = $hiddenOrBg;window.__vlmMultiTabUnselected = $isMultiUnselected;",
                    null
                )
                view?.evaluateJavascript("window.__isSleepMode = $isSleepModeActive;", null)
                view?.evaluateJavascript(GameScriptInjector.buildAdjustViewportScript(), null)
                view?.evaluateJavascript(
                    GameScriptInjector.buildRenderOptimizationScript(isHideMapSynced),
                    null
                )
                view?.evaluateJavascript(
                    buildHideGameScript(isHideGameSynced),
                    null
                )
                view?.evaluateJavascript(
                    buildPcModeScript(isPcModeActive),
                    null
                )
                view?.evaluateJavascript(
                    buildUltraLightScript(ultraLightTabs.getOrNull(tabIndex) == true),
                    null
                )
                if (url != null && url != "about:blank") {
                    view?.evaluateJavascript(
                        GameScriptInjector.buildRealtimeStateBridgeScript(tabIndex),
                        null
                    )
                    autoPilot.onTabRestarted(tabIndex)
                }

                if (url == null || url == "about:blank") {
                    updateStatus(tabIndex, "Chờ mở tab (Idle)")
                } else if (isTabActive[tabIndex]) {
                    if (lastMainFrameError[tabIndex] == null) {
                        mainFrameRetryCount[tabIndex] = 0
                        updateStatus(tabIndex, "Trang đã sẵn sàng")
                    }
                    if (_isSystemRunning.value) {
                        val account = prefs.getAccount(tabIndex)
                        if (account.username.isNotBlank() && account.password.isNotBlank()) {
                            mainHandler.postDelayed({
                                if (_isSystemRunning.value && isTabActive[tabIndex]) {
                                    val currentStats = _characterStatsList.value.getOrNull(tabIndex)
                                    val targetWv = webViews.getOrNull(tabIndex) ?: view
                                    if (currentStats?.state == TabLifecycleState.LOGGING_IN && targetWv != null) {
                                        lastLoginStepAtMs[tabIndex] = System.currentTimeMillis()
                                        wakeWebViewForAutomation(tabIndex, targetWv)
                                        val script = GameScriptInjector.buildAutoLoginStepScript(
                                            tabIndex = tabIndex,
                                            username = account.username,
                                            password = account.password
                                        )
                                        targetWv.evaluateJavascript(script, null)
                                    }
                                }
                            }, 900L)
                        }
                    }
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: android.webkit.SslErrorHandler?,
                error: android.net.http.SslError?
            ) {
                handler?.proceed()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame != true || !isTabActive[tabIndex]) return

                val code = error?.errorCode ?: 0
                lastMainFrameError[tabIndex] = code

                if (code == WebViewClient.ERROR_HOST_LOOKUP) {
                    updateStatus(tabIndex, "❌ Không tìm thấy máy chủ")
                    return
                }

                val attempt = mainFrameRetryCount[tabIndex] + 1
                if (attempt > MAX_MAIN_FRAME_RETRY) {
                    updateStatus(tabIndex, "❌ Máy chủ không phản hồi sau $MAX_MAIN_FRAME_RETRY lần thử")
                    return
                }
                mainFrameRetryCount[tabIndex] = attempt

                val delayMs = MAIN_FRAME_RETRY_BASE_MS * attempt
                updateStatus(tabIndex, "Đang kết nối lại máy chủ... (lần $attempt/$MAX_MAIN_FRAME_RETRY)")

                retryRunnables[tabIndex]?.let { mainHandler.removeCallbacks(it) }
                val retryRunnable = Runnable {
                    retryRunnables[tabIndex] = null
                    if (tabIndex >= tabCount) return@Runnable
                    if (isTabActive[tabIndex] && _isSystemRunning.value) {
                        val account = prefs.getAccount(tabIndex)
                        val targetUrl = account.customUrl.ifBlank { prefs.getClusterUrl(prefs.getCluster()) }
                        try {
                            (webViews[tabIndex] ?: view)?.loadUrl(targetUrl)
                        } catch (_: Exception) {}
                    }
                }
                retryRunnables[tabIndex] = retryRunnable
                mainHandler.postDelayed(retryRunnable, delayMs)
            }

            override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    detail?.didCrash() == true
                } else {
                    true
                }
                handleRenderProcessGone(tabIndex, view, didCrash)
                return true
            }
        }

        webView.webChromeClient = WebChromeClient()

        webViews[tabIndex] = webView
        slotAttachers[tabIndex]?.invoke(webView)
        return webView
    }

    fun loginAll() {
        _isSystemRunning.value = true
        KeepAliveService.start(context)
        val cluster = prefs.getCluster()
        val defaultUrl = prefs.getClusterUrl(cluster)

        startLoginStepLoop()
        loginAllJob?.cancel()
        loginAllJob = coroutineScope.launch(Dispatchers.Main) {
            val total = tabCount
            for (i in 0 until total) {
                if (!_isSystemRunning.value) break
                if (i >= tabCount) break
                recoveryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
                recoveryRunnables[i] = null
                recoveryBlocked[i] = false
                isTabActive[i] = true
                lastLoginStepAtMs[i] = 0L
                val account = prefs.getAccount(i)
                val targetUrl = account.customUrl.ifBlank { defaultUrl }
                val wv = getOrCreateWebView(i)
                wakeWebViewForAutomation(i, wv)

                setTabState(i, TabLifecycleState.LOGGING_IN)
                updateStatus(i, "Đang kết nối máy chủ...")

                val currentUrl = wv.url
                val isGamePageLoaded = currentUrl != null &&
                    currentUrl != "about:blank" &&
                    (currentUrl.contains("volamidle") || currentUrl.contains("vlidle") || (account.customUrl.isNotBlank() && currentUrl.startsWith("http")))
                if (!isGamePageLoaded) {
                    wv.loadUrl(targetUrl)
                } else if (account.username.isNotBlank() && account.password.isNotBlank()) {
                    lastLoginStepAtMs[i] = System.currentTimeMillis()
                    val script = GameScriptInjector.buildAutoLoginStepScript(
                        tabIndex = i,
                        username = account.username,
                        password = account.password
                    )
                    wv.evaluateJavascript(script, null)
                }
                if (i < total - 1) {
                    delay(DeviceProfiler.tabStaggerMs())
                }
            }
        }
    }

    fun openSingleTab(tabIndex: Int) {
        if (tabIndex !in 0 until tabCount) return
        recoveryRunnables[tabIndex]?.let { mainHandler.removeCallbacks(it) }
        recoveryRunnables[tabIndex] = null
        recoveryBlocked[tabIndex] = false
        recoveryHistory[tabIndex].clear()

        _isSystemRunning.value = true
        isTabActive[tabIndex] = true
        KeepAliveService.start(context)
        if (loginQueueJob?.isActive != true) {
            startLoginStepLoop()
        }
        val cluster = prefs.getCluster()
        val defaultUrl = prefs.getClusterUrl(cluster)
        val account = prefs.getAccount(tabIndex)
        val targetUrl = account.customUrl.ifBlank { defaultUrl }

        mainHandler.post {
            if (tabIndex >= tabCount) return@post
            val wv = getOrCreateWebView(tabIndex)
            wakeWebViewForAutomation(tabIndex, wv)
            setTabState(tabIndex, TabLifecycleState.LOGGING_IN)
            updateStatus(tabIndex, "Đang mở tab...")

            val currentUrl = wv.url
            val isGamePageLoaded = currentUrl != null &&
                currentUrl != "about:blank" &&
                (currentUrl.contains("volamidle") || currentUrl.contains("vlidle") || (account.customUrl.isNotBlank() && currentUrl.startsWith("http")))
            if (!isGamePageLoaded) {
                wv.loadUrl(targetUrl)
            } else if (account.username.isNotBlank() && account.password.isNotBlank()) {
                val script = GameScriptInjector.buildAutoLoginStepScript(
                    tabIndex = tabIndex,
                    username = account.username,
                    password = account.password
                )
                wv.evaluateJavascript(script, null)
            }
        }
    }

    fun reloadTab(tabIndex: Int) {
        if (tabIndex !in 0 until tabCount) return
        recoveryRunnables[tabIndex]?.let { mainHandler.removeCallbacks(it) }
        recoveryRunnables[tabIndex] = null
        retryRunnables[tabIndex]?.let { mainHandler.removeCallbacks(it) }
        retryRunnables[tabIndex] = null
        recoveryBlocked[tabIndex] = false
        recoveryHistory[tabIndex].clear()
        mainFrameRetryCount[tabIndex] = 0
        lastMainFrameError[tabIndex] = null

        mainHandler.post {
            if (tabIndex >= tabCount) return@post
            val existing = webViews[tabIndex]
            val currentUrl = existing?.url
            if (existing == null || currentUrl == null || currentUrl == "about:blank") {
                openSingleTab(tabIndex)
            } else {
                _isSystemRunning.value = true
                isTabActive[tabIndex] = true
                KeepAliveService.start(context)
                if (loginQueueJob?.isActive != true) {
                    startLoginStepLoop()
                }
                wakeWebViewForAutomation(tabIndex, existing)
                updateStatus(tabIndex, "🔄 Đang tải lại trang...")
                existing.reload()
            }
        }
    }

    fun reopenAndReloginTab(tabIndex: Int) {
        if (tabIndex !in 0 until tabCount) return
        if (!_isSystemRunning.value || !isTabActive[tabIndex]) return
        val cluster = prefs.getCluster()
        val defaultUrl = prefs.getClusterUrl(cluster)
        val account = prefs.getAccount(tabIndex)
        val targetUrl = account.customUrl.ifBlank { defaultUrl }

        mainHandler.post {
            if (tabIndex >= tabCount || !_isSystemRunning.value || !isTabActive[tabIndex]) return@post
            lastScanHeartbeatMs[tabIndex] = System.currentTimeMillis()
            val wv = getOrCreateWebView(tabIndex)
            wakeWebViewForAutomation(tabIndex, wv)
            setTabState(tabIndex, TabLifecycleState.LOGGING_IN)
            updateStatus(tabIndex, "⚡ Tự động mở lại...")
            wv.loadUrl(targetUrl)
            autoPilot.onTabRestarted(tabIndex)
        }
    }

    internal fun handleRenderProcessGone(
        tabIndex: Int,
        view: WebView?,
        didCrash: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val cleanupView = Runnable {
            if (tabIndex in webViews.indices) {
                retryRunnables[tabIndex]?.let { mainHandler.removeCallbacks(it) }
                retryRunnables[tabIndex] = null
                recoveryRunnables[tabIndex]?.let { mainHandler.removeCallbacks(it) }
                recoveryRunnables[tabIndex] = null
                if (view == null || webViews[tabIndex] === view) {
                    webViews[tabIndex] = null
                }
            }
            autoPilot.onTabRemoved(tabIndex)
            try {
                (view?.parent as? ViewGroup)?.removeView(view)
            } catch (_: Exception) {}
            try {
                view?.destroy()
            } catch (_: Exception) {}
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            cleanupView.run()
        } else {
            if (tabIndex in webViews.indices && (view == null || webViews[tabIndex] === view)) {
                webViews[tabIndex] = null
            }
            mainHandler.post(cleanupView)
        }

        if (!didCrash) {
            hasRecoveredFromOom = true
            mainHandler.post {
                for (i in 0 until tabCount) {
                    if (i == tabIndex) continue
                    val survivor = webViews[i] ?: continue
                    applyRendererPriority(i, survivor)
                    try {
                        survivor.clearCache(false)
                    } catch (_: Exception) {}
                }
            }
        }

        if (tabIndex !in 0 until tabCount || !_isSystemRunning.value || !isTabActive[tabIndex]) {
            if (tabIndex in webViews.indices) {
                setTabState(tabIndex, TabLifecycleState.OFFLINE)
                updateStatus(tabIndex, "Đã dừng (Offline)")
            }
            return
        }

        if (recoveryBlocked[tabIndex]) {
            setTabState(tabIndex, TabLifecycleState.OFFLINE)
            return
        }

        val history = recoveryHistory[tabIndex]
        while (history.isNotEmpty() && nowMs - history.first() > RECOVERY_WINDOW_MS) {
            history.removeFirst()
        }
        history.addLast(nowMs)
        if (history.size >= MAX_RECOVERIES_IN_WINDOW) {
            recoveryBlocked[tabIndex] = true
            setTabState(tabIndex, TabLifecycleState.OFFLINE)
            updateStatus(tabIndex, "⚠️ Máy hết RAM – hãy giảm số tab")
            return
        }

        val delayMs = computeRecoveryDelayMs(tabIndex, history.size, didCrash)
        val sec = ((delayMs + 500L) / 1000L).coerceAtLeast(1L)
        updateStatus(
            tabIndex,
            if (didCrash) {
                "⚠️ Tiến trình WebView gặp sự cố – tự mở lại sau ${sec}s..."
            } else {
                "⚠️ Tiến trình WebView bị thu hồi RAM – tự mở lại sau ${sec}s..."
            }
        )

        val recoverRun = Runnable {
            if (tabIndex in recoveryRunnables.indices) {
                recoveryRunnables[tabIndex] = null
            }
            reopenAndReloginTab(tabIndex)
        }
        if (tabIndex in recoveryRunnables.indices) {
            recoveryRunnables[tabIndex] = recoverRun
        }
        mainHandler.postDelayed(recoverRun, delayMs)
    }

    internal fun hasPendingRecovery(tabIndex: Int): Boolean =
        tabIndex in recoveryRunnables.indices && recoveryRunnables[tabIndex] != null

    fun stopAll() {
        loginAllJob?.cancel()
        loginAllJob = null
        _isSystemRunning.value = false
        for (i in webViews.indices) {
            isTabActive[i] = false
            retryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
            retryRunnables[i] = null
            recoveryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
            recoveryRunnables[i] = null
        }
        mainHandler.post {
            for (i in 0 until tabCount) {
                isTabActive[i] = false
                val wv = webViews[i]
                if (wv != null) {
                    try {
                        wv.stopLoading()
                        wv.loadUrl("about:blank")
                        wv.pauseTimers()
                        wv.clearCache(false)
                        applyRendererPriority(i, wv)
                    } catch (_: Exception) {}
                }
                setTabState(i, TabLifecycleState.OFFLINE)
                updateStatus(i, "Đã dừng (Offline)")
                autoPilot.onTabRemoved(i)
            }
            runCatching { CookieManager.getInstance().flush() }
        }
    }

    fun stopSingleTab(tabIndex: Int) {
        if (tabIndex !in webViews.indices) return
        isTabActive[tabIndex] = false
        retryRunnables[tabIndex]?.let { mainHandler.removeCallbacks(it) }
        retryRunnables[tabIndex] = null
        recoveryRunnables[tabIndex]?.let { mainHandler.removeCallbacks(it) }
        recoveryRunnables[tabIndex] = null
        mainHandler.post {
            val wv = webViews[tabIndex]
            if (wv != null) {
                try {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.clearCache(false)
                    applyRendererPriority(tabIndex, wv)
                } catch (_: Exception) {}
            }
            setTabState(tabIndex, TabLifecycleState.OFFLINE)
            updateStatus(tabIndex, "Đã dừng (Offline)")
            autoPilot.onTabRemoved(tabIndex)
        }
    }

    fun clearAccountSession(tabIndex: Int) {
        if (tabIndex !in webViews.indices) return
        mainHandler.post {
            val wv = webViews[tabIndex]
                ?: if (tabIndex < tabCount) getOrCreateWebView(tabIndex) else null

            isTabActive[tabIndex] = false
            setTabState(tabIndex, TabLifecycleState.IDLE)
            updateStatus(tabIndex, "Chờ mở tab (Idle)")

            if (wv == null) {
                return@post
            }

            val multiProfile = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
            var finished = false
            val closePage = {
                if (!finished) {
                    finished = true
                    try {
                        wv.stopLoading()
                        wv.loadUrl("about:blank")
                    } catch (_: Exception) {}
                    setTabState(tabIndex, TabLifecycleState.IDLE)
                    updateStatus(tabIndex, "Chờ mở tab (Idle)")
                }
            }

            var pending = if (multiProfile) 2 else 1
            val finish = {
                pending--
                if (pending <= 0) closePage()
            }

            if (multiProfile) {
                try {
                    val profile = WebViewCompat.getProfile(wv)
                    profile.cookieManager.removeAllCookies { finish() }
                    profile.webStorage.deleteAllData()
                } catch (_: Exception) {
                    finish()
                }
            }

            wv.evaluateJavascript(GameScriptInjector.buildClearStorageScript()) { finish() }

            mainHandler.postDelayed({ closePage() }, 3_000L)
        }
    }

    fun onAccountChanged(tabIndex: Int) {
        if (tabIndex !in webViews.indices) return
        mainHandler.post {
            val wv = webViews[tabIndex]
            val account = prefs.getAccount(tabIndex)
            if (wv != null && account.username.isNotBlank() && account.password.isNotBlank()) {
                val script = GameScriptInjector.buildAutoLoginStepScript(
                    tabIndex = tabIndex,
                    username = account.username,
                    password = account.password
                )
                wv.evaluateJavascript(script, null)
            }
            if (_isSystemRunning.value && isTabActive[tabIndex]) {
                reopenAndReloginTab(tabIndex)
            }
        }
    }

    fun adjustAllViewports() {
        mainHandler.post {
            val script = GameScriptInjector.buildAdjustViewportScript()
            for (i in 0 until tabCount) {
                val wv = webViews[i] ?: continue
                if (wv.url == null || wv.url == "about:blank") continue
                wv.evaluateJavascript(script, null)
                if (_isSystemRunning.value && isTabActive[i]) {
                    val currentStats = _characterStatsList.value.getOrNull(i)
                    val now = System.currentTimeMillis()
                    if (currentStats?.state == TabLifecycleState.LOGGING_IN &&
                        now - lastLoginStepAtMs[i] >= DeviceProfiler.loginRoundIntervalMs()
                    ) {
                        val account = prefs.getAccount(i)
                        if (account.username.isNotBlank() && account.password.isNotBlank()) {
                            lastLoginStepAtMs[i] = now
                            val loginScript = GameScriptInjector.buildAutoLoginStepScript(
                                tabIndex = i,
                                username = account.username,
                                password = account.password
                            )
                            wv.evaluateJavascript(loginScript, null)
                        }
                    }
                }
            }
        }
    }

    fun onAppBackgrounded() {
        isAppInBackgroundFlag = true
        if (_isSystemRunning.value || isTabActive.any { it }) {
            KeepAliveService.start(context)
        }
        mainHandler.post {
            for (i in 0 until tabCount) {
                val wv = webViews[i] ?: continue
                wv.keepAliveInBackground = true
                if (isTabActive[i]) {
                    try {
                        wv.onResume()
                        wv.resumeTimers()
                        applyRendererPriority(i, wv)
                        if (wv.url != null && wv.url != "about:blank") {
                            wv.evaluateJavascript("window.__isAppInBackground = true;window.__vlmMultiTabUnselected = false;", null)
                        }
                    } catch (_: Exception) {}
                } else {
                    applyRendererPriority(i, wv)
                }
            }
            runCatching { CookieManager.getInstance().flush() }
        }
    }

    fun onAppForegrounded() {
        isAppInBackgroundFlag = false
        mainHandler.post {
            val gcScript = GameScriptInjector.buildDomGarbageCollectionScript()
            val visibleSnapshot = visibleTabsInLayout
            val isMultiVisible = visibleSnapshot.size > 1
            for (i in 0 until tabCount) {
                val wv = webViews[i] ?: continue
                val isHiddenTab = !visibleSnapshot.contains(i)
                val isMultiUnselected = isMultiVisible && !isHiddenTab && i != selectedTabIndexState
                wv.keepAliveInBackground = isHiddenTab
                if (isTabActive[i]) {
                    try {
                        wv.onResume()
                        wv.resumeTimers()
                        applyRendererPriority(i, wv)
                        if (wv.url != null && wv.url != "about:blank") {
                            wv.evaluateJavascript(
                                "window.__isAppInBackground = $isHiddenTab;window.__vlmMultiTabUnselected = $isMultiUnselected;",
                                null
                            )
                            wv.evaluateJavascript(gcScript, null)
                        }
                    } catch (_: Exception) {}
                } else {
                    applyRendererPriority(i, wv)
                }
            }
        }
    }

    fun syncAutoMode(modeText: String) {
        mainHandler.post {
            val script = GameScriptInjector.buildSyncAutoModeScript(modeText)
            val leavingTower = !modeText.contains("Tháp", ignoreCase = true)
            val releaseJs = if (leavingTower) {
                "(function(){try{if(window.__vlmOrbitRelease)window.__vlmOrbitRelease();}catch(e){}})();"
            } else {
                null
            }
            val staggerMs = if (isConstrainedMemory || isLowRam) 140L else 80L
            for (i in 0 until tabCount) {
                val runTab = Runnable {
                    if (i >= tabCount) return@Runnable
                    val wv = webViews[i] ?: return@Runnable
                    val url = wv.url ?: return@Runnable
                    if (url == "about:blank") return@Runnable
                    if (releaseJs != null) {
                        runCatching { wv.evaluateJavascript(releaseJs, null) }
                    }
                    if (isTabActive[i]) {
                        wv.evaluateJavascript(script) { result ->
                            val cleaned = result?.trim('"') ?: ""
                            if (cleaned.startsWith("SELECTED_OPTION:") ||
                                cleaned.startsWith("CLICKED_DIRECT:") ||
                                cleaned.startsWith("ALREADY_IN_MODE:") ||
                                cleaned.startsWith("OPENED_TRIGGER_AND_SELECTING:")
                            ) {
                                updateStatus(i, "⚡ Chế độ: $modeText")
                            }
                        }
                    } else {
                        wv.evaluateJavascript(script, null)
                    }
                }
                if (i == 0) {
                    runTab.run()
                } else {
                    mainHandler.postDelayed(runTab, staggerMs * i)
                }
            }
        }
    }

    fun syncBlackScreen(enabled: Boolean) {
        mainHandler.post {
            val script = GameScriptInjector.buildSyncBlackScreenScript(enabled)
            for (i in 0 until tabCount) {
                val wv = webViews[i]
                if (wv != null && isTabActive[i]) {
                    wv.evaluateJavascript(script) { _ ->
                        updateStatus(i, if (enabled) "🌑 Màn hình đen: Đang bật" else "☀️ Màn hình đen: Đã tắt")
                    }
                } else {
                    wv?.evaluateJavascript(script, null)
                }
            }
        }
    }

    fun syncHideMap(enabled: Boolean) {
        isHideMapSynced = enabled
        prefs.setHideMap(enabled)
        applyRenderOptimizationToAllTabs(
            statusMessage = if (enabled) "🗺️ Đã xoá hiển thị bản đồ" else "🗺️ Đã bật lại bản đồ"
        )
    }

    fun syncHideGame(enabled: Boolean) {
        isHideGameSynced = enabled
        prefs.setHideGame(enabled)
        val statusMsg = if (enabled) "👁️ Đã bật Ẩn game (giảm tải GPU)" else "👁️ Đã tắt Ẩn game"
        mainHandler.post {
            val script = buildHideGameScript(enabled)
            for (i in 0 until tabCount) {
                val wv = webViews[i] ?: continue
                try {
                    if (wv.url != null && wv.url != "about:blank") {
                        wv.evaluateJavascript(script, null)
                    }
                    if (isTabActive[i]) {
                        updateStatus(i, statusMsg)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    fun applyPcMode(enabled: Boolean) {
        val changed = (isPcModeActive != enabled)
        isPcModeActive = enabled
        mainHandler.post {
            val script = buildPcModeScript(enabled)
            val statusMsg = if (enabled) "🖥️ Chế độ PC: Toàn màn hình (70%)" else "🖥️ Đã tắt Chế độ PC"
            for (i in 0 until tabCount) {
                val wv = webViews[i] ?: continue
                try {
                    if (wv.url != null && wv.url != "about:blank") {
                        wv.evaluateJavascript(script, null)
                    }
                    if (changed && isTabActive[i]) {
                        updateStatus(i, statusMsg)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private fun buildPcModeScript(enabled: Boolean): String {
        val flag = if (enabled) "true" else "false"
        return """
            (function(pcOn) {
                try {
                    var id = '__vlm_pc_mode_css';
                    var el = document.getElementById(id);
                    if (pcOn) {
                        if (!el) {
                            el = document.createElement('style');
                            el.id = id;
                            el.textContent = 'html { zoom: 0.70 !important; }';
                            (document.head || document.documentElement).appendChild(el);
                        }
                    } else if (el) {
                        el.remove();
                    }
                    setTimeout(function() {
                        try { window.dispatchEvent(new Event('resize')); } catch (e) {}
                    }, 80);
                } catch (e) {}
            })($flag);
        """.trimIndent()
    }

    fun setTabUltraLight(tabIndex: Int, enabled: Boolean) {
        if (tabIndex !in 0 until TabLimits.SLOT_COUNT) return
        ultraLightTabs[tabIndex] = enabled
        prefs.setUltraLight(tabIndex, enabled)
        val statusMsg = if (enabled) {
            "⚡ Siêu nhẹ: ĐANG BẬT (Ngủ đồ họa + Giữ 1.0x logic + Ẩn chat)"
        } else {
            "⚡ Siêu nhẹ: Đã tắt"
        }
        appendGameLog(tabIndex, if (enabled) "Bat che do Sieu nhe (Tab ${tabIndex + 1})" else "Tat che do Sieu nhe (Tab ${tabIndex + 1})")
        mainHandler.post {
            val wv = webViews.getOrNull(tabIndex)
            try {
                if (wv != null && wv.url != null && wv.url != "about:blank") {
                    wakeWebViewForAutomation(tabIndex, wv)
                    wv.evaluateJavascript(buildUltraLightScript(enabled), null)
                }
                if (isTabActive.getOrNull(tabIndex) == true) {
                    updateStatus(tabIndex, statusMsg)
                }
            } catch (_: Exception) {}
        }
    }

    private fun buildUltraLightScript(enabled: Boolean): String {
        val flag = if (enabled) "true" else "false"
        return """
            (function(ulOn) {
                try {
                    var CSS_ID = '__vlm_ultra_light_css';
                    var S = window.__vlmUltraLight;
                    if (!S) {
                        S = window.__vlmUltraLight = {
                            on: false,
                            lastTouch: 0,
                            wakeTimer: 0,
                            pruneTimer: 0,
                            syncTimer: 0,
                            gameSynced: false,
                            syncTries: 0,
                            prevOnSnapshot: false,
                            wasU20LogOff: false,
                            wasChatQuiet: false,
                            touchBound: false
                        };
                    }
                    S.on = !!ulOn;

                    var root = document.documentElement;
                    var ensureCss = function() {
                        var el = document.getElementById(CSS_ID);
                        if (!el) {
                            el = document.createElement('style');
                            el.id = CSS_ID;
                            (document.head || root).appendChild(el);
                        }
                        el.textContent =
                            'html.__vlm-ul-on #chatBox, html.__vlm-ul-on #chatLines, html.__vlm-ul-on #u20lines, ' +
                            'html.__vlm-ul-on #logBox, html.__vlm-ul-on #u20log, html.__vlm-ul-on #chatWrap, ' +
                            'html.__vlm-ul-on #chatPanel, html.__vlm-ul-on .chat-box, html.__vlm-ul-on .chat-panel { ' +
                            '  display: none !important; ' +
                            '} ' +
                            'html.__vlm-ul-on *, html.__vlm-ul-on *::before, html.__vlm-ul-on *::after { ' +
                            '  animation: none !important; transition: none !important; ' +
                            '  box-shadow: none !important; text-shadow: none !important; ' +
                            '  backdrop-filter: none !important; -webkit-backdrop-filter: none !important; ' +
                            '} ' +
                            'html.__vlm-ul-on:not(.__vlm-ul-awake) canvas { ' +
                            '  opacity: 0.015 !important; ' +
                            '}';
                    };

                    var pruneChatDom = function() {
                        if (!S.on) return;
                        try {
                            var ids = ['chatLines', 'u20lines', 'logBox'];
                            for (var i = 0; i < ids.length; i++) {
                                var box = document.getElementById(ids[i]);
                                if (!box || !box.children) continue;
                                var extra = box.children.length - 15;
                                while (extra > 0 && box.firstElementChild) {
                                    box.removeChild(box.firstElementChild);
                                    extra--;
                                }
                            }
                        } catch (eP) {}
                    };

                    var syncRenderFlag = function() {
                        if (!S.on) {
                            window.__vlmUltraLightOn = false;
                            window.__vlmUltraLightAwake = false;
                            window.__vlmUltraLightSkipRender = false;
                            try {
                                if (root) root.classList.remove('__vlm-ul-awake');
                            } catch (eAw0) {}
                            return;
                        }
                        var now = Date.now();
                        var orbitBusy = !!window.__vlmOrbitSpyActive;
                        var userAwake = (now - (S.lastTouch || 0)) < 10000;
                        var stealthOn = !!(root && root.classList.contains('__vlm-stealth'));
                        var modalLock = !!((window.__vlmModalLockUntil || 0) > now);
                        var modalOpen = false;
                        try {
                            var md = document.getElementById('modal');
                            if (md && !md.classList.contains('hidden')) modalOpen = true;
                        } catch (eMd) {}
                        var awake = orbitBusy || userAwake || stealthOn || modalLock || modalOpen;
                        window.__vlmUltraLightOn = true;
                        window.__vlmUltraLightAwake = awake;
                        window.__vlmUltraLightSkipRender = !awake;
                        try {
                            if (root) {
                                if (awake) root.classList.add('__vlm-ul-awake');
                                else root.classList.remove('__vlm-ul-awake');
                            }
                        } catch (eAw1) {}
                    };
                    window.__vlmUltraLightSyncRenderFlag = syncRenderFlag;

                    var markUserTouch = function(ev) {
                        if (ev && ev.isTrusted === false) return;
                        S.lastTouch = Date.now();
                        if (!S.on) return;
                        syncRenderFlag();
                        if (S.wakeTimer) clearTimeout(S.wakeTimer);
                        S.wakeTimer = setTimeout(function() {
                            S.wakeTimer = 0;
                            syncRenderFlag();
                        }, 10050);
                    };

                    if (!S.touchBound) {
                        S.touchBound = true;
                        window.addEventListener('pointerdown', markUserTouch, true);
                        window.addEventListener('touchstart', markUserTouch, { capture: true, passive: true });
                    }

                    var restoreChatUi = function() {
                        try {
                            var chatSels = ['#chatBox', '#chatLines', '#u20lines', '#logBox', '#u20log', '#chatWrap', '#chatPanel', '.chat-box', '.chat-panel'];
                            for (var ci = 0; ci < chatSels.length; ci++) {
                                var nodes = document.querySelectorAll(chatSels[ci]);
                                for (var ni = 0; ni < nodes.length; ni++) {
                                    var node = nodes[ni];
                                    if (!node || !node.style) continue;
                                    if (node.style.display === 'none') {
                                        var isU20Body = !!(document.body && document.body.classList.contains('u20'));
                                        var isU2mBody = !!(document.body && document.body.classList.contains('u2m'));
                                        if (node.id === 'chatBox' && isU20Body && !node.classList.contains('open')) continue;
                                        if (node.id === 'u20log' && !isU20Body && !isU2mBody) continue;
                                        node.style.removeProperty('display');
                                    }
                                    if (node.style.visibility === 'hidden') node.style.removeProperty('visibility');
                                    if (node.style.opacity === '0') node.style.removeProperty('opacity');
                                }
                            }
                            if (document.body) {
                                if (!S.wasU20LogOff && document.body.classList.contains('u20logoff')) {
                                    var ltBtn = document.getElementById('u20lt') || document.getElementById('u20hide');
                                    if (ltBtn) {
                                        try { ltBtn.click(); } catch (eLt) {}
                                    }
                                    document.body.classList.remove('u20logoff');
                                }
                            }
                            var cbBox = document.getElementById('chatBox');
                            if (cbBox && !S.wasChatQuiet) {
                                cbBox.classList.remove('quiet');
                            }
                        } catch (eRc) {}
                    };

                    if (S.on) {
                        if (!S.prevOnSnapshot) {
                            S.prevOnSnapshot = true;
                            S.wasU20LogOff = !!(document.body && document.body.classList.contains('u20logoff'));
                            var cb0 = document.getElementById('chatBox');
                            S.wasChatQuiet = !!(cb0 && cb0.classList.contains('quiet'));
                        }
                        ensureCss();
                        if (root) {
                            root.classList.add('__vlm-ul-on');
                        }
                        if (document.body) {
                            document.body.classList.remove('__vlm-ul-on');
                            document.body.classList.remove('__vlm-ul-awake');
                        }
                        syncRenderFlag();
                        pruneChatDom();
                        if (S.pruneTimer) clearInterval(S.pruneTimer);
                        S.pruneTimer = setInterval(pruneChatDom, 30000);
                        if (S.syncTimer) { clearTimeout(S.syncTimer); S.syncTimer = 0; }
                    } else {
                        if (S.pruneTimer) { clearInterval(S.pruneTimer); S.pruneTimer = 0; }
                        if (S.syncTimer) { clearTimeout(S.syncTimer); S.syncTimer = 0; }
                        if (S.wakeTimer) { clearTimeout(S.wakeTimer); S.wakeTimer = 0; }
                        if (root) {
                            root.classList.remove('__vlm-ul-on');
                            root.classList.remove('__vlm-ul-awake');
                        }
                        if (document.body) {
                            document.body.classList.remove('__vlm-ul-on');
                            document.body.classList.remove('__vlm-ul-awake');
                        }
                        syncRenderFlag();
                        var cssEls = document.querySelectorAll('#' + CSS_ID);
                        for (var si = 0; si < cssEls.length; si++) {
                            try { cssEls[si].remove(); } catch (eCss) {}
                        }
                        restoreChatUi();
                        S.prevOnSnapshot = false;
                        S.gameSynced = false;
                        S.syncTries = 0;
                        try { window.dispatchEvent(new Event('resize')); } catch (eRz1) {}
                        if (typeof window.requestAnimationFrame === 'function') {
                            window.requestAnimationFrame(function() {
                                restoreChatUi();
                                try { window.dispatchEvent(new Event('resize')); } catch (eRz2) {}
                            });
                        }
                    }
                } catch (e) {}
            })($flag);
        """.trimIndent()
    }

    private fun buildHideGameScript(enabled: Boolean): String {
        val flag = if (enabled) "true" else "false"
        return """
            (function(hide) {
                try {
                    var id = '__vlm_hide_game_css';
                    var el = document.getElementById(id);
                    if (hide) {
                        if (!el) {
                            el = document.createElement('style');
                            el.id = id;
                            el.textContent = 'canvas { opacity: 0.001 !important; pointer-events: none !important; }';
                            (document.head || document.documentElement).appendChild(el);
                        }
                    } else if (el) {
                        el.remove();
                    }
                } catch (e) {}
            })($flag);
        """.trimIndent()
    }

    private fun applyRenderOptimizationToAllTabs(statusMessage: String) {
        mainHandler.post {
            val script = GameScriptInjector.buildRenderOptimizationScript(
                hideMap = isHideMapSynced
            )
            for (i in 0 until tabCount) {
                val wv = webViews[i] ?: continue
                try {
                    if (wv.url != null && wv.url != "about:blank") {
                        wv.evaluateJavascript(script, null)
                    }
                    if (isTabActive[i]) {
                        updateStatus(i, statusMessage)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private fun isTabReadyForBagAction(tabIndex: Int): Boolean {
        val wv = webViews.getOrNull(tabIndex) ?: return false
        val url = wv.url ?: return false
        if (url == "about:blank") return false
        val st = _characterStatsList.value.getOrNull(tabIndex)?.state
        return isTabActive[tabIndex] ||
            st == TabLifecycleState.IN_GAME ||
            st == TabLifecycleState.LOGGING_IN
    }

    private fun wakeWebViewForAutomation(tabIndex: Int, wv: WebView) {
        try {
            wv.onResume()
            wv.resumeTimers()
            applyRendererPriority(tabIndex, wv)
        } catch (_: Exception) {}
    }

    private fun clearRunnables(list: MutableList<Runnable>) {
        for (r in list) {
            mainHandler.removeCallbacks(r)
        }
        list.clear()
    }

    private fun setTabStatusSticky(tabIndex: Int, status: String) {
        val now = System.currentTimeMillis()
        if (tabIndex in lastGameLogAtMs.indices) {
            lastGameLogAtMs[tabIndex] = now
        }
        updateStatus(tabIndex, status)
    }

    fun syncSellExcessItems() {
        mainHandler.post {
            clearRunnables(excessStaggerRunnables)
            excessSummaryTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
            val readyTabs = mutableListOf<Int>()
            for (i in 0 until tabCount) {
                if (isTabReadyForBagAction(i)) {
                    readyTabs.add(i)
                }
            }
            if (readyTabs.isEmpty()) {
                runCatching {
                    Toast.makeText(context, "Chưa có tab nào đang vào game để bán đồ thừa.", Toast.LENGTH_SHORT).show()
                }
                return@post
            }

            val token = UUID.randomUUID().toString()
            excessSellToken = token
            excessPendingTabs.clear()
            excessPendingTabs.addAll(readyTabs)
            excessOkCount = 0
            excessFailCount = 0

            readyTabs.forEachIndexed { offset, tabIdx ->
                val wv = webViews[tabIdx] ?: return@forEachIndexed
                wakeWebViewForAutomation(tabIdx, wv)
                setTabStatusSticky(tabIdx, "🧹 Đang bán ẩn đồ thừa...")
                val run = Runnable {
                    if (excessSellToken != token) return@Runnable
                    val targetWv = webViews.getOrNull(tabIdx)
                    if (targetWv == null || !isTabReadyForBagAction(tabIdx)) {
                        handleExcessTabResult(tabIdx, token, false, "⚠️ Tab ${tabIdx + 1}: Chưa sẵn sàng")
                        return@Runnable
                    }
                    wakeWebViewForAutomation(tabIdx, targetWv)
                    targetWv.evaluateJavascript(
                        GameScriptInjector.buildSellExcessItemsScript(tabIdx, token),
                        null
                    )
                }
                excessStaggerRunnables.add(run)
                if (offset == 0) {
                    run.run()
                } else {
                    mainHandler.postDelayed(run, 220L * offset)
                }
            }

            val total = readyTabs.size
            val timeoutRun = Runnable {
                if (excessSellToken == token && excessPendingTabs.isNotEmpty()) {
                    val timedOut = excessPendingTabs.toList()
                    excessPendingTabs.clear()
                    for (tIdx in timedOut) {
                        setTabStatusSticky(tIdx, "⚠️ Hết thời gian chờ bán đồ thừa")
                        excessFailCount++
                    }
                    runCatching {
                        val msg = "🧹 Bán đồ thừa: $excessOkCount/$total tab xong ($excessFailCount tab lỗi/chờ)."
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            excessSummaryTimeoutRunnable = timeoutRun
            mainHandler.postDelayed(timeoutRun, 10_000L + 220L * readyTabs.size)
        }
    }

    private fun handleExcessTabResult(tabIdx: Int, token: String, ok: Boolean, message: String) {
        if (token.isNotBlank() && excessSellToken != token) return
        if (excessPendingTabs.remove(tabIdx)) {
            if (ok) excessOkCount++ else excessFailCount++
            if (excessPendingTabs.isEmpty()) {
                excessSummaryTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                val total = excessOkCount + excessFailCount
                runCatching {
                    val summary = if (excessFailCount == 0) {
                        "🧹 Đã xong bán đồ thừa ($excessOkCount/$total tab)"
                    } else {
                        "🧹 Bán đồ thừa: $excessOkCount/$total tab xong, $excessFailCount tab lỗi"
                    }
                    Toast.makeText(context, summary, Toast.LENGTH_SHORT).show()
                }
            }
        }
        if (message.isNotBlank()) {
            setTabStatusSticky(tabIdx, message)
        }
    }

    fun applyFps(fps: Int) {
        prefs.setFps(fps)
        mainHandler.post {
            val spec = DeviceProfiler.currentSpec()
            val script = GameScriptInjector.buildFpsLimiterScript(fps, DeviceProfiler.isEmulator, spec)
            for (i in 0 until tabCount) {
                webViews[i]?.evaluateJavascript(script, null)
            }
        }
    }

    fun applyDeviceOptimizationMode(
        mode: DeviceOptimizationMode,
        adjustRecommendedFps: Boolean = true
    ) {
        DeviceProfiler.setSelectedMode(mode)
        prefs.setDeviceOptMode(mode)
        val spec = DeviceProfiler.specFor(mode)
        val targetFps = if (adjustRecommendedFps) {
            spec.recommendedFpsForTabCount(tabCount).also {
                prefs.setFps(it)
                onFpsChanged?.invoke(it)
            }
        } else {
            prefs.getFps()
        }
        mainHandler.post {
            val fpsScript = GameScriptInjector.buildFpsLimiterScript(
                targetFps,
                mode == DeviceOptimizationMode.EMULATOR,
                spec
            )
            for (i in 0 until tabCount) {
                webViews[i]?.evaluateJavascript(fpsScript, null)
            }
            startBackgroundLoops()
        }
    }

    fun setSleepMode(enabled: Boolean) {
        isSleepModeActive = enabled
        mainHandler.post {
            val gcScript = if (enabled) GameScriptInjector.buildDomGarbageCollectionScript() else null
            for (i in 0 until tabCount) {
                val wv = webViews[i] ?: continue
                try {
                    wv.evaluateJavascript("window.__isSleepMode = $enabled;", null)
                    if (gcScript != null && isTabActive[i]) {
                        wv.evaluateJavascript(gcScript, null)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    fun trimMemory(level: Int) {
        mainHandler.post {
            val shouldGc = level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE
            if (!shouldGc) return@post
            val gcScript = GameScriptInjector.buildDomGarbageCollectionScript()
            val aggressiveTrim = DeviceProfiler.currentSpec().aggressiveCacheTrimOnCriticalMemory
            val clearWebCache = level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE ||
                (aggressiveTrim && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL)
            for (i in webViews.indices) {
                val wv = webViews[i] ?: continue
                try {
                    if (isTabActive[i] && wv.url != null && wv.url != "about:blank") {
                        wv.evaluateJavascript(gcScript, null)
                    }
                    if (clearWebCache) {
                        wv.clearCache(false)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    fun switchCluster(newCluster: String) {
        prefs.setCluster(newCluster)
        if (_isSystemRunning.value) {
            mainHandler.post {
                for (i in webViews.indices) {
                    retryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
                    retryRunnables[i] = null
                    recoveryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
                    recoveryRunnables[i] = null
                    mainFrameRetryCount[i] = 0
                    lastMainFrameError[i] = null
                    try {
                        val old = webViews[i]
                        (old?.parent as? ViewGroup)?.removeView(old)
                    } catch (_: Exception) {}
                    try {
                        webViews[i]?.destroy()
                    } catch (_: Exception) {}
                    webViews[i] = null
                }
                loginAll()
            }
        }
    }

    private fun startLoginStepLoop() {
        loginQueueJob?.cancel()
        val staggerMs = DeviceProfiler.loginStepStaggerMs()
        val perTabIntervalMs = DeviceProfiler.loginRoundIntervalMs()
        loginQueueJob = coroutineScope.launch(Dispatchers.Main) {
            var cursor = 0
            while (true) {
                delay(staggerMs)
                if (!_isSystemRunning.value) continue
                val count = tabCount
                if (count <= 0) continue

                val now = System.currentTimeMillis()
                var picked = -1
                for (offset in 0 until count) {
                    val idx = (cursor + offset) % count
                    if (!isTabActive[idx]) continue
                    val currentStats = _characterStatsList.value.getOrNull(idx)
                    if (currentStats?.state != TabLifecycleState.LOGGING_IN) continue
                    val wv = webViews[idx] ?: continue
                    if (now - wv.lastTouchTimeMs < 5000L) continue
                    if (now - lastLoginStepAtMs[idx] < perTabIntervalMs) continue
                    if (wv.url == null || wv.url == "about:blank") continue
                    picked = idx
                    cursor = (idx + 1) % count
                    break
                }

                if (picked >= 0) {
                    val wv = webViews[picked] ?: continue
                    lastLoginStepAtMs[picked] = now
                    wakeWebViewForAutomation(picked, wv)
                    val account = prefs.getAccount(picked)
                    val script = GameScriptInjector.buildAutoLoginStepScript(
                        tabIndex = picked,
                        username = account.username,
                        password = account.password
                    )
                    wv.evaluateJavascript(script, null)
                }
            }
        }
    }

    private fun startBackgroundLoops() {
        startLoginStepLoop()

        periodicWatchdogJob?.cancel()
        periodicWatchdogJob = coroutineScope.launch(Dispatchers.Main) {
            var nextTab = 0
            while (true) {
                val activeCount = (0 until tabCount).count { isTabActive[it] }.coerceAtLeast(1)
                delay(DeviceProfiler.watchdogTickMs(activeCount))
                if (_isSystemRunning.value) {
                    val count = tabCount
                    if (count <= 0) continue
                    val i = nextTab % count
                    nextTab = (nextTab + 1) % count
                    val wv = webViews[i]
                    val now = System.currentTimeMillis()
                    if (wv != null && now - wv.lastTouchTimeMs >= 5000L && isTabActive[i]) {
                        val currentStats = _characterStatsList.value.getOrNull(i)
                        if (currentStats?.state == TabLifecycleState.IN_GAME &&
                            wv.url != null && wv.url != "about:blank"
                        ) {
                            wakeWebViewForAutomation(i, wv)
                            if (now - lastScanHeartbeatMs[i] > HEARTBEAT_STALE_MS) {
                                lastScanHeartbeatMs[i] = now
                                updateStatus(i, "⚠️ Mất phản hồi kéo dài, đang tự kết nối lại...")
                                reopenAndReloginTab(i)
                            } else {
                                wv.evaluateJavascript(GameScriptInjector.buildPeriodicWatchdogAndScanScript(i), null)
                            }
                        }
                    }
                }
            }
        }

        garbageCollectionJob?.cancel()
        garbageCollectionJob = coroutineScope.launch(Dispatchers.Main) {
            var nextTab = 0
            while (true) {
                delay(DeviceProfiler.gcTickMs())
                val count = tabCount
                if (count <= 0) continue
                val i = nextTab % count
                nextTab = (nextTab + 1) % count
                val wv = webViews[i] ?: continue
                if (wv.url == null || wv.url == "about:blank") continue
                if (System.currentTimeMillis() - wv.lastTouchTimeMs < 5000L) continue
                wv.evaluateJavascript(GameScriptInjector.buildDomGarbageCollectionScript(), null)
            }
        }
    }

    private fun setTabState(tabIndex: Int, state: TabLifecycleState) {
        val currentList = _characterStatsList.value
        if (tabIndex !in currentList.indices) return
        val mutable = currentList.toMutableList()
        val existing = mutable[tabIndex] ?: CharacterStats(tabIndex = tabIndex)
        mutable[tabIndex] = existing.copy(
            state = state,
            isOnline = (state == TabLifecycleState.IN_GAME),
            lastUpdateEpoch = System.currentTimeMillis()
        )
        _characterStatsList.value = mutable
    }

    private fun updateStatus(tabIndex: Int, status: String) {
        val currentList = _characterStatsList.value
        if (tabIndex !in currentList.indices) return
        val mutable = currentList.toMutableList()
        val existing = mutable[tabIndex] ?: CharacterStats(tabIndex = tabIndex)
        mutable[tabIndex] = existing.copy(
            lastStatus = status,
            lastUpdateEpoch = System.currentTimeMillis()
        )
        _characterStatsList.value = mutable
    }

    fun cleanup() {
        loginAllJob?.cancel()
        loginAllJob = null
        loginQueueJob?.cancel()
        periodicWatchdogJob?.cancel()
        garbageCollectionJob?.cancel()
        autoPilot.shutdown()
        mainHandler.post {
            for (i in webViews.indices) {
                retryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
                retryRunnables[i] = null
                recoveryRunnables[i]?.let { mainHandler.removeCallbacks(it) }
                recoveryRunnables[i] = null
                try {
                    val old = webViews[i]
                    (old?.parent as? ViewGroup)?.removeView(old)
                } catch (_: Exception) {}
                try {
                    webViews[i]?.destroy()
                } catch (_: Exception) {}
                webViews[i] = null
            }
        }
    }

    inner class AndroidGameBridge(private val tabIndex: Int) {
        @JavascriptInterface
        fun onInGameDetected(idx: Int) {
            mainHandler.post {
                if (tabIndex !in 0 until tabCount || !isTabActive[tabIndex]) return@post
                lastScanHeartbeatMs[tabIndex] = System.currentTimeMillis()
                setTabState(tabIndex, TabLifecycleState.IN_GAME)
                updateStatus(tabIndex, "🟢 Đã vào game")
                autoPilot.onTabEnteredGame(tabIndex)
            }
        }

        @JavascriptInterface
        fun onGameKickedDetected(idx: Int) {
            mainHandler.post {
                if (tabIndex >= tabCount) return@post
                val now = System.currentTimeMillis()
                lastScanHeartbeatMs[tabIndex] = now
                if (_isSystemRunning.value && isTabActive[tabIndex]) {
                    setTabState(tabIndex, TabLifecycleState.LOGGING_IN)
                    updateStatus(tabIndex, "⚡ Tự động đăng nhập...")
                    val account = prefs.getAccount(tabIndex)
                    if (account.username.isNotBlank() && account.password.isNotBlank() &&
                        now - lastLoginStepAtMs[tabIndex] >= 1500L
                    ) {
                        lastLoginStepAtMs[tabIndex] = now
                        webViews[tabIndex]?.let { wakeWebViewForAutomation(tabIndex, it) }
                        val script = GameScriptInjector.buildAutoLoginStepScript(
                            tabIndex = tabIndex,
                            username = account.username,
                            password = account.password
                        )
                        webViews[tabIndex]?.evaluateJavascript(script, null)
                    }
                }
            }
        }

        @JavascriptInterface
        fun onGameStateScanned(idx: Int, jsonStr: String) {
            mainHandler.post {
                try {
                    if (!isTabActive[tabIndex]) return@post
                    if (tabIndex !in _characterStatsList.value.indices) return@post
                    lastScanHeartbeatMs[tabIndex] = System.currentTimeMillis()
                    val json = JSONObject(jsonStr)
                    val currentList = _characterStatsList.value.toMutableList()
                    val prev = currentList[tabIndex] ?: CharacterStats(tabIndex = tabIndex)

                    val charName = json.optString("characterName", prev.characterName)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val sect = json.optString("sect", prev.sect)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val level = json.optString("level", prev.level)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val exp = json.optString("expPercent", prev.expPercent)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val daiHb = json.optString("daiHongBao", prev.daiHongBao)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val hb = json.optString("hongBao", prev.hongBao)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val thap = json.optString("thapRecord", prev.thapRecord)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val boss = json.optString("bossHoangKim", prev.bossHoangKim)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val daTau = json.optString("daTauQuest", prev.daTauQuest)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val tasksCompleted = json.optString("tasksCompleted", prev.tasksCompleted)
                        .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    val recentLog = System.currentTimeMillis() - lastGameLogAtMs[tabIndex] < gameLogStickyMs
                    val status = if (recentLog) {
                        prev.lastStatus
                    } else {
                        json.optString("lastStatus", prev.lastStatus)
                            .replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    }

                    currentList[tabIndex] = prev.copy(
                        state = TabLifecycleState.IN_GAME,
                        isOnline = true,
                        characterName = if (charName.isNotBlank() && !charName.matches(Regex("^\\d+$"))) charName else prev.characterName,
                        sect = if (sect.isNotBlank()) sect else prev.sect,
                        level = if (level.isNotBlank()) level else prev.level,
                        expPercent = if (exp.isNotBlank()) exp else prev.expPercent,
                        daiHongBao = if (daiHb.isNotBlank()) daiHb else prev.daiHongBao,
                        hongBao = if (hb.isNotBlank()) hb else prev.hongBao,
                        thapRecord = if (thap.isNotBlank()) thap else prev.thapRecord,
                        bossHoangKim = if (boss.isNotBlank()) boss else prev.bossHoangKim,
                        daTauQuest = if (daTau.isNotBlank()) daTau else prev.daTauQuest,
                        tasksCompleted = if (tasksCompleted.isNotBlank()) tasksCompleted else prev.tasksCompleted,
                        lastStatus = status,
                        lastUpdateEpoch = System.currentTimeMillis()
                    )
                    val updated = currentList[tabIndex]
                    val changed = updated.state != prev.state ||
                        updated.characterName != prev.characterName ||
                        updated.sect != prev.sect ||
                        updated.level != prev.level ||
                        updated.expPercent != prev.expPercent ||
                        updated.daiHongBao != prev.daiHongBao ||
                        updated.hongBao != prev.hongBao ||
                        updated.thapRecord != prev.thapRecord ||
                        updated.bossHoangKim != prev.bossHoangKim ||
                        updated.daTauQuest != prev.daTauQuest ||
                        updated.tasksCompleted != prev.tasksCompleted ||
                        updated.lastStatus != prev.lastStatus
                    if (changed) {
                        _characterStatsList.value = currentList
                    }
                } catch (_: Exception) {}
            }
        }

        @JavascriptInterface
        fun onGameLog(idx: Int, message: String) {
            mainHandler.post {
                if (tabIndex !in _characterStatsList.value.indices) return@post
                val now = System.currentTimeMillis()
                lastScanHeartbeatMs[tabIndex] = now
                lastGameLogAtMs[tabIndex] = now
                val currentList = _characterStatsList.value.toMutableList()
                val prev = currentList[tabIndex] ?: CharacterStats(tabIndex = tabIndex)
                currentList[tabIndex] = prev.copy(
                    lastStatus = message.replace("\n", " ").replace(Regex("\\s+"), " ").trim(),
                    lastUpdateEpoch = System.currentTimeMillis()
                )
                _characterStatsList.value = currentList
                appendGameLog(tabIndex, message)
            }
        }

        @JavascriptInterface
        fun onLiveTelemetry(idx: Int, jsonStr: String) {
            mainHandler.post {
                try {
                    if (tabIndex !in _characterStatsList.value.indices) return@post
                    val now = System.currentTimeMillis()
                    lastScanHeartbeatMs[tabIndex] = now
                    val json = JSONObject(jsonStr)
                    val currentList = _characterStatsList.value.toMutableList()
                    val prev = currentList[tabIndex] ?: CharacterStats(tabIndex = tabIndex)

                    val daiHb = json.optString("daiHongBao", "").trim()
                    val hb = json.optString("hongBao", "").trim()
                    val bossHk = json.optString("bossHoangKim", "").trim()
                    val wbSummary = json.optString("wbSummary", "").trim()
                    val ldSummary = json.optString("lienDauSummary", "").trim()
                    val daTau = json.optString("daTauQuest", "").trim()
                    val knbInfo = json.optString("knbSummary", "").trim()
                    val actionStatus = json.optString("actionStatus", "").trim()

                    val mergedDaTau = if (daTau.isNotBlank() && knbInfo.isNotBlank()) {
                        "$daTau · KNB: $knbInfo"
                    } else if (daTau.isNotBlank()) {
                        daTau
                    } else if (knbInfo.isNotBlank()) {
                        "KNB: $knbInfo"
                    } else {
                        prev.daTauQuest
                    }

                    val nextStatus = if (actionStatus.isNotBlank()) {
                        lastGameLogAtMs[tabIndex] = now
                        actionStatus.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                    } else {
                        prev.lastStatus
                    }

                    currentList[tabIndex] = prev.copy(
                        daiHongBao = if (daiHb.isNotBlank()) daiHb else prev.daiHongBao,
                        hongBao = if (hb.isNotBlank()) hb else prev.hongBao,
                        bossHoangKim = if (bossHk.isNotBlank()) bossHk else prev.bossHoangKim,
                        bossTuan = if (wbSummary.isNotBlank()) wbSummary else prev.bossTuan,
                        lienDau = if (ldSummary.isNotBlank()) ldSummary else prev.lienDau,
                        daTauQuest = mergedDaTau,
                        lastStatus = nextStatus,
                        lastUpdateEpoch = now
                    )
                    _characterStatsList.value = currentList
                } catch (_: Exception) {}
            }
        }

        @JavascriptInterface
        fun onExcessSellResult(idx: Int, token: String, ok: Boolean, soldCount: Int, message: String) {
            mainHandler.post {
                val cleaned = message.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
                handleExcessTabResult(tabIndex, token, ok, cleaned)
            }
        }
    }
}
