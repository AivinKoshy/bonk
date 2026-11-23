package com.bonk.app.service

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.bonk.app.audio.BonkAudioPlayer
import com.bonk.app.data.BonkPreferences
import com.bonk.app.data.UsageRepository
import com.bonk.app.detector.DetectedPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SessionState(
    val isWatchingShorts: Boolean = false,
    val platform: DetectedPlatform? = null,
    val elapsedSeconds: Int = 0,
    val targetLimitSeconds: Int = 300,
    val isOverlayShowing: Boolean = false
)

class SessionTracker(
    private val context: Context,
    private val preferences: BonkPreferences,
    private val scope: CoroutineScope,
    private val timeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val usageRepository: UsageRepository = UsageRepository(context = context, preferences = preferences, scope = scope)
) {
    companion object {
        private const val TAG = "SessionTracker"
        const val FEED_INACTIVITY_GRACE_PERIOD_MS = 1500L // 1.5s snappy feed debounce
        const val APP_SWITCH_TIMEOUT_MS = 2000L // Fallback if no window state change was delivered
        const val INACTIVITY_GRACE_PERIOD_MS = FEED_INACTIVITY_GRACE_PERIOD_MS
        const val RESUME_WINDOW_MS = 5 * 60 * 1000L // 5-minute cooldown window
    }

    private val _sessionState = MutableStateFlow(SessionState())
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private var tickerJob: Job? = null
    private var configuredIntervalMinutes = BonkPreferences.DEFAULT_INTERVAL_MINUTES
    private var isSoundEnabled = true

    @Volatile
    private var lastShortsSeenTimestamp = 0L

    @Volatile
    private var inactiveSinceTimestamp = 0L

    @Volatile
    private var sessionPausedTimestamp = 0L

    @Volatile
    private var persistedElapsedSeconds = 0

    @Volatile
    private var persistedTargetLimitSeconds = 0

    init {
        scope.launch {
            preferences.intervalMinutes.collect { minutes ->
                configuredIntervalMinutes = minutes
                if (!_sessionState.value.isWatchingShorts && persistedElapsedSeconds == 0) {
                    _sessionState.value = _sessionState.value.copy(
                        targetLimitSeconds = minutes * 60
                    )
                }
            }
        }
        scope.launch {
            preferences.soundEnabled.collect { enabled ->
                isSoundEnabled = enabled
            }
        }
    }

    /**
     * Called whenever Reels or Shorts are actively detected in the node tree.
     * Common timer across Instagram Reels and YouTube Shorts:
     * If user returns within [RESUME_WINDOW_MS] (5 mins), the accumulated elapsed time resumes.
     */
    @Synchronized
    fun onShortsActive(platform: DetectedPlatform) {
        val current = _sessionState.value
        // If takeover overlay is currently showing, ignore events until user snoozes or exits
        if (current.isOverlayShowing) return

        val now = timeProvider()
        lastShortsSeenTimestamp = now
        inactiveSinceTimestamp = 0L

        if (!current.isWatchingShorts) {
            val canResume = sessionPausedTimestamp != 0L &&
                    (now - sessionPausedTimestamp <= RESUME_WINDOW_MS) &&
                    persistedElapsedSeconds > 0

            val elapsed = if (canResume) persistedElapsedSeconds else 0
            val target = if (canResume && persistedTargetLimitSeconds > 0) {
                persistedTargetLimitSeconds
            } else {
                configuredIntervalMinutes * 60
            }

            if (canResume) {
                val pausedMinutesAgo = (now - sessionPausedTimestamp) / 1000 / 60
                Log.i(TAG, "Resuming common session on ${platform.displayName} at ${elapsed}s / ${target}s (paused ${pausedMinutesAgo}m ago)")
            } else {
                Log.i(TAG, "Starting fresh continuous session on ${platform.displayName} (Limit: ${configuredIntervalMinutes}m)")
            }

            sessionPausedTimestamp = 0L

            _sessionState.value = SessionState(
                isWatchingShorts = true,
                platform = platform,
                elapsedSeconds = elapsed,
                targetLimitSeconds = target,
                isOverlayShowing = false
            )
            // Update floating bubble
            BonkFloatingBubble.update(context, elapsed, target)
            startTicker()
        } else if (current.platform != platform) {
            Log.i(TAG, "Switching platform from ${current.platform?.displayName} to ${platform.displayName} in common active session")
            _sessionState.value = current.copy(platform = platform)
        }
    }

    /**
     * Called when an event within IG/YT did not match shorts (e.g. user scrolled normal feed).
     * If this persists for > 5.0s while active, pause the session.
     */
    @Synchronized
    fun onPotentialInactive() {
        val current = _sessionState.value
        // Inactivity checks are strictly disabled when idle or when the takeover overlay is displayed
        if (!current.isWatchingShorts || current.isOverlayShowing) return

        val now = timeProvider()
        if (inactiveSinceTimestamp == 0L) {
            inactiveSinceTimestamp = now
            Log.i(TAG, "Potential inactive state detected on ${current.platform?.displayName}")
        } else if (now - inactiveSinceTimestamp > FEED_INACTIVITY_GRACE_PERIOD_MS) {
            Log.i(TAG, "Browsing regular non-shorts feed for >1.5s. Pausing session.")
            pauseSession()
        }
    }

    /**
     * Called when user completely switches to a different app or launcher.
     */
    @Synchronized
    fun onAppSwitchedAway() {
        val current = _sessionState.value
        if (current.isWatchingShorts) {
            Log.i(TAG, "App switched away. Pausing continuous session.")
            pauseSession()
        }
    }

    /**
     * Pauses the active session: saves elapsed progress, hides bubble, and starts
     * the 5-minute resume countdown window.
     */
    @Synchronized
    fun pauseSession() {
        val current = _sessionState.value
        if (!current.isWatchingShorts) return

        tickerJob?.cancel()
        tickerJob = null

        sessionPausedTimestamp = timeProvider()
        persistedElapsedSeconds = current.elapsedSeconds
        persistedTargetLimitSeconds = current.targetLimitSeconds

        inactiveSinceTimestamp = 0L
        lastShortsSeenTimestamp = 0L

        _sessionState.value = current.copy(
            isWatchingShorts = false,
            platform = null
        )
        BonkFloatingBubble.hide(context)
        usageRepository.flush()
        Log.i(TAG, "Session paused at ${persistedElapsedSeconds}s. Resume window active for 5 mins.")
    }

    /**
     * Snooze triggered by user in takeover overlay.
     */
    @Synchronized
    fun snooze(snoozeMinutes: Int) {
        val current = _sessionState.value
        val additionalSeconds = snoozeMinutes * 60
        val newTarget = current.elapsedSeconds + additionalSeconds
        Log.i(TAG, "Snoozed for $snoozeMinutes mins. Next alert at ${newTarget}s")

        inactiveSinceTimestamp = 0L
        lastShortsSeenTimestamp = timeProvider()
        sessionPausedTimestamp = 0L
        persistedElapsedSeconds = current.elapsedSeconds
        persistedTargetLimitSeconds = newTarget

        _sessionState.value = current.copy(
            targetLimitSeconds = newTarget,
            isOverlayShowing = false
        )
        BonkOverlayService.hide(context)
        BonkFloatingBubble.update(context, current.elapsedSeconds, newTarget)
        startTicker()
    }

    /**
     * Exit App triggered by user in takeover overlay.
     * Performs a full reset since the user voluntarily acknowledged the block and left.
     */
    fun exitApp() {
        Log.i(TAG, "Exit app requested. Performing HOME global action and resetting.")
        BonkOverlayService.hide(context)
        BonkFloatingBubble.hide(context)
        BonkAccessibilityService.instance?.performGlobalAction(
            android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
        )
        resetSession(fullReset = true)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        tickerJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(1000L)
                val current = _sessionState.value
                if (!current.isWatchingShorts) break

                // If device display is off, pause session
                if (powerManager?.isInteractive == false) {
                    Log.i(TAG, "Screen turned off. Pausing session.")
                    pauseSession()
                    break
                }

                // If takeover overlay is currently showing, freeze the timer and inactivity checks.
                // The takeover screen is modal and stays until the user explicitly taps Snooze or Exit App.
                if (current.isOverlayShowing) {
                    continue
                }

                val now = timeProvider()

                // Check 1: Inactivity due to browsing non-shorts content within target app (snappy 1.5s feed debounce)
                if (inactiveSinceTimestamp != 0L && (now - inactiveSinceTimestamp > FEED_INACTIVITY_GRACE_PERIOD_MS)) {
                    Log.i(TAG, "Browsing non-shorts content for >1.5s. Pausing session from ticker.")
                    pauseSession()
                    break
                }

                // Check 2: Inactivity due to leaving the app entirely (fallback timeout if window event was missed)
                if (lastShortsSeenTimestamp != 0L && (now - lastShortsSeenTimestamp > APP_SWITCH_TIMEOUT_MS)) {
                    Log.i(TAG, "No shorts events received for >2.0s. Pausing session from ticker.")
                    pauseSession()
                    break
                }

                val newElapsed = current.elapsedSeconds + 1
                persistedElapsedSeconds = newElapsed
                _sessionState.value = current.copy(elapsedSeconds = newElapsed)

                // Record second of usage to repository
                current.platform?.let { p ->
                    usageRepository.recordSecond(p)
                }

                if (newElapsed % 30 == 0) {
                    Log.i(TAG, "Continuous session progress: ${newElapsed}s / ${current.targetLimitSeconds}s")
                }

                // Update floating bubble
                if (!current.isOverlayShowing) {
                    BonkFloatingBubble.update(context, newElapsed, current.targetLimitSeconds)
                }

                // Check if threshold reached
                if (newElapsed >= current.targetLimitSeconds && !current.isOverlayShowing) {
                    triggerAlert(current.platform ?: DetectedPlatform.YOUTUBE_SHORTS, newElapsed)
                }
            }
        }
    }

    @Synchronized
    fun resetSession(fullReset: Boolean = true) {
        tickerJob?.cancel()
        tickerJob = null
        inactiveSinceTimestamp = 0L
        lastShortsSeenTimestamp = 0L
        if (fullReset) {
            sessionPausedTimestamp = 0L
            persistedElapsedSeconds = 0
            persistedTargetLimitSeconds = configuredIntervalMinutes * 60
        }
        _sessionState.value = SessionState(
            isWatchingShorts = false,
            platform = null,
            elapsedSeconds = if (fullReset) 0 else persistedElapsedSeconds,
            targetLimitSeconds = if (fullReset) configuredIntervalMinutes * 60 else persistedTargetLimitSeconds,
            isOverlayShowing = false
        )
        BonkFloatingBubble.hide(context)
        BonkOverlayService.hide(context)
        usageRepository.flush()
        Log.i(TAG, "Session ${if (fullReset) "fully reset" else "paused"} successfully")
    }

    private fun triggerAlert(platform: DetectedPlatform, elapsedSeconds: Int) {
        Log.i(TAG, "Alert threshold reached (${elapsedSeconds}s). Triggering takeover and bonk sound.")
        inactiveSinceTimestamp = 0L // Clear any pending inactivity flag
        _sessionState.value = _sessionState.value.copy(isOverlayShowing = true)

        // Hide floating bubble while takeover is active
        BonkFloatingBubble.hide(context)

        // 1. Play the Bonk sound
        if (isSoundEnabled) {
            BonkAudioPlayer.play(context)
        }

        // 2. Show Fullscreen Takeover
        val elapsedMins = (elapsedSeconds / 60).coerceAtLeast(1)
        BonkOverlayService.show(context, platform, elapsedMins)
    }
}
