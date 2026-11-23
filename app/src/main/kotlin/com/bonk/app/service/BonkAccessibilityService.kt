package com.bonk.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.bonk.app.audio.BonkAudioPlayer
import com.bonk.app.data.BonkPreferences
import com.bonk.app.detector.DetectedPlatform
import com.bonk.app.detector.InstagramReelsDetector
import com.bonk.app.detector.YouTubeShortsDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BonkAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "BonkAccessibility"
        var instance: BonkAccessibilityService? = null
            private set
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    lateinit var preferences: BonkPreferences
        private set
    lateinit var sessionTracker: SessionTracker
        private set

    private val youtubeDetector = YouTubeShortsDetector()
    private val instagramDetector = InstagramReelsDetector()

    @Volatile
    private var isYoutubeEnabled = true
    @Volatile
    private var isInstagramEnabled = true

    private var lastCheckTimestamp = 0L
    private val THROTTLE_MS = 250L

    override fun onCreate() {
        super.onCreate()
        instance = this
        preferences = BonkPreferences(applicationContext)
        sessionTracker = SessionTracker(applicationContext, preferences, serviceScope)
        BonkAudioPlayer.init(applicationContext)
        BonkFloatingBubble.init(applicationContext)

        // Cache preferences in memory to avoid suspending DataStore reads during accessibility events
        serviceScope.launch {
            preferences.youtubeEnabled.collect { isYoutubeEnabled = it }
        }
        serviceScope.launch {
            preferences.instagramEnabled.collect { isInstagramEnabled = it }
        }

        Log.i(TAG, "BonkAccessibilityService created and initialized")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this

        try {
            val info = serviceInfo ?: AccessibilityServiceInfo()
            val basePackages = mutableSetOf(
                "com.instagram.android",
                "com.google.android.youtube",
                "app.morphe.android.youtube",
                "app.revanced.android.youtube",
                "com.android.systemui"
            )

            // Dynamically resolve default launcher package to guarantee instant 0ms exit detection
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolveInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                packageManager.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            val launcherPkg = resolveInfo?.activityInfo?.packageName
            if (!launcherPkg.isNullOrEmpty() && launcherPkg != "android") {
                basePackages.add(launcherPkg)
                Log.i(TAG, "Added default launcher package to accessibility filter: $launcherPkg")
            }

            info.packageNames = basePackages.toTypedArray()
            serviceInfo = info
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to configure dynamic package filter: ${e.message}")
        }

        Log.i(TAG, "BonkAccessibilityService connected to system")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val pkgName = event.packageName?.toString() ?: ""

        // Ignore events from Bonk's own overlays or on-screen keyboards
        if (pkgName.isEmpty() ||
            pkgName == applicationContext.packageName ||
            pkgName.contains("inputmethod")
        ) {
            return
        }

        val isWindowStateChange = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED

        // If user switched away to a different app (Launcher, SystemUI, Home, WhatsApp, etc.)
        if (!DetectedPlatform.YOUTUBE_SHORTS.matchesPackage(pkgName) &&
            !DetectedPlatform.INSTAGRAM_REELS.matchesPackage(pkgName)
        ) {
            if (isWindowStateChange) {
                // Instant 0ms app switch / exit detection
                sessionTracker.onAppSwitchedAway()
            }
            return
        }

        // Throttle high-frequency scroll and content updates within target apps
        val now = SystemClock.uptimeMillis()
        if (!isWindowStateChange && (now - lastCheckTimestamp < THROTTLE_MS)) {
            return
        }
        lastCheckTimestamp = now

        // Obtain root node safely on the service main thread. Fallback to event.source if rootInActiveWindow is temporarily null.
        val rootNode = try {
            rootInActiveWindow ?: event.source
        } catch (e: Throwable) {
            null
        } ?: return // Never drop or manipulate active sessions on a null root

        val isCurrentSessionActive = sessionTracker.sessionState.value.isWatchingShorts

        // Execute node evaluation synchronously on the main thread.
        // Node traversal is strictly shallow (<= 12 depth, <= 100 nodes), completing in <0.5ms without IPC thread hazards.
        try {
            when {
                DetectedPlatform.YOUTUBE_SHORTS.matchesPackage(pkgName) -> {
                    if (isYoutubeEnabled) {
                        val isShorts = youtubeDetector.isConsumingShorts(rootNode, isCurrentSessionActive)
                        if (isShorts) {
                            sessionTracker.onShortsActive(DetectedPlatform.YOUTUBE_SHORTS)
                        } else {
                            sessionTracker.onPotentialInactive()
                        }
                    } else {
                        sessionTracker.onAppSwitchedAway()
                    }
                }
                DetectedPlatform.INSTAGRAM_REELS.matchesPackage(pkgName) -> {
                    if (isInstagramEnabled) {
                        val isReels = instagramDetector.isConsumingShorts(rootNode, isCurrentSessionActive)
                        if (isReels) {
                            sessionTracker.onShortsActive(DetectedPlatform.INSTAGRAM_REELS)
                        } else {
                            sessionTracker.onPotentialInactive()
                        }
                    } else {
                        sessionTracker.onAppSwitchedAway()
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Safe catch during accessibility evaluation: ${t.message}", t)
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "BonkAccessibilityService interrupted")
        sessionTracker.onAppSwitchedAway()
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        serviceScope.cancel()
        BonkAudioPlayer.release()
        BonkFloatingBubble.hide(applicationContext)
        Log.i(TAG, "BonkAccessibilityService destroyed")
    }
}
