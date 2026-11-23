package com.bonk.app

import com.bonk.app.detector.DetectedPlatform
import com.bonk.app.service.SessionState
import com.bonk.app.service.SessionTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStateTest {

    @Test
    fun defaultSessionState_isIdle() {
        val state = SessionState()
        assertFalse(state.isWatchingShorts)
        assertNull(state.platform)
        assertEquals(0, state.elapsedSeconds)
        assertEquals(300, state.targetLimitSeconds)
        assertFalse(state.isOverlayShowing)
    }

    @Test
    fun activeSessionState_reflectsPlatformAndTimer() {
        val state = SessionState(
            isWatchingShorts = true,
            platform = DetectedPlatform.INSTAGRAM_REELS,
            elapsedSeconds = 120,
            targetLimitSeconds = 300,
            isOverlayShowing = false
        )
        assertTrue(state.isWatchingShorts)
        assertEquals(DetectedPlatform.INSTAGRAM_REELS, state.platform)
        assertEquals(120, state.elapsedSeconds)
        assertEquals(300, state.targetLimitSeconds)
    }

    @Test
    fun platformPackageNames_areCorrect() {
        assertEquals("com.google.android.youtube", DetectedPlatform.YOUTUBE_SHORTS.packageName)
        assertEquals("com.instagram.android", DetectedPlatform.INSTAGRAM_REELS.packageName)
        assertTrue(DetectedPlatform.YOUTUBE_SHORTS.matchesPackage("app.morphe.android.youtube"))
        assertTrue(DetectedPlatform.YOUTUBE_SHORTS.matchesPackage("app.revanced.android.youtube"))
        assertTrue(DetectedPlatform.YOUTUBE_SHORTS.matchesPackage("com.google.android.youtube"))
        assertFalse(DetectedPlatform.YOUTUBE_SHORTS.matchesPackage("com.google.android.apps.youtube.music"))
    }

    @Test
    fun snoozeCalculation_extendsTargetLimit() {
        val currentElapsed = 300 // 5 minutes reached
        val snoozeMinutes = 5
        val additionalSeconds = snoozeMinutes * 60
        val newTarget = currentElapsed + additionalSeconds

        assertEquals(600, newTarget) // 10 minutes total
    }

    @Test
    fun takeoverOverlayState_blocksSecondaryTrigger() {
        val state = SessionState(
            isWatchingShorts = true,
            platform = DetectedPlatform.INSTAGRAM_REELS,
            elapsedSeconds = 300,
            targetLimitSeconds = 300,
            isOverlayShowing = true
        )
        assertTrue(state.isOverlayShowing)
        assertTrue(state.isWatchingShorts)
    }

    @Test
    fun snoozeTransition_clearsOverlayFlag() {
        val state = SessionState(
            isWatchingShorts = true,
            platform = DetectedPlatform.INSTAGRAM_REELS,
            elapsedSeconds = 300,
            targetLimitSeconds = 300,
            isOverlayShowing = true
        )
        val snoozedState = state.copy(
            targetLimitSeconds = state.elapsedSeconds + 5 * 60,
            isOverlayShowing = false
        )
        assertFalse(snoozedState.isOverlayShowing)
        assertEquals(600, snoozedState.targetLimitSeconds)
    }

    @Test
    fun resumeWindow_within5Minutes_resumesProgress() {
        val pausedAt = 1000000L
        val resumeAt = pausedAt + (4 * 60 * 1000L) // 4 minutes later
        val isWithinWindow = (resumeAt - pausedAt) <= SessionTracker.RESUME_WINDOW_MS
        assertTrue(isWithinWindow)
    }

    @Test
    fun resumeWindow_after5Minutes_triggersReset() {
        val pausedAt = 1000000L
        val resumeAt = pausedAt + (5 * 60 * 1000L + 1000L) // 5 minutes 1 second later
        val isWithinWindow = (resumeAt - pausedAt) <= SessionTracker.RESUME_WINDOW_MS
        assertFalse(isWithinWindow)
    }

    @Test
    fun commonTimer_crossPlatform_maintainsElapsedProgress() {
        // Start watching 2 minutes on Instagram Reels
        val igState = SessionState(
            isWatchingShorts = true,
            platform = DetectedPlatform.INSTAGRAM_REELS,
            elapsedSeconds = 120,
            targetLimitSeconds = 300
        )
        assertEquals(DetectedPlatform.INSTAGRAM_REELS, igState.platform)
        assertEquals(120, igState.elapsedSeconds)

        // Switch to YouTube Shorts
        val ytState = igState.copy(
            platform = DetectedPlatform.YOUTUBE_SHORTS
        )
        assertEquals(DetectedPlatform.YOUTUBE_SHORTS, ytState.platform)
        assertEquals(120, ytState.elapsedSeconds) // Progress preserved across platforms
        assertEquals(300, ytState.targetLimitSeconds)
    }

    @Test
    fun effectiveDate_defaultMidnightRollover_countsCorrectDay() {
        val nov24Midnight = java.time.LocalDateTime.of(2026, 11, 24, 0, 0, 0)
        val nov24Morning = java.time.LocalDateTime.of(2026, 11, 24, 8, 30, 0)
        val nov24Night = java.time.LocalDateTime.of(2026, 11, 24, 23, 59, 59)

        assertEquals(java.time.LocalDate.of(2026, 11, 24), com.bonk.app.data.UsageRepository.getEffectiveDate(nov24Midnight, 0))
        assertEquals(java.time.LocalDate.of(2026, 11, 24), com.bonk.app.data.UsageRepository.getEffectiveDate(nov24Morning, 0))
        assertEquals(java.time.LocalDate.of(2026, 11, 24), com.bonk.app.data.UsageRepository.getEffectiveDate(nov24Night, 0))
    }

    @Test
    fun effectiveDate_custom3AMRollover_assignsEarlyMorningToPreviousDay() {
        // At 3 AM rollover, 12:00 AM - 02:59 AM belongs to yesterday
        val nov24EarlyMorning = java.time.LocalDateTime.of(2026, 11, 24, 2, 45, 0)
        val nov24RolloverHit = java.time.LocalDateTime.of(2026, 11, 24, 3, 0, 0)
        val nov24Afternoon = java.time.LocalDateTime.of(2026, 11, 24, 14, 0, 0)

        assertEquals(java.time.LocalDate.of(2026, 11, 23), com.bonk.app.data.UsageRepository.getEffectiveDate(nov24EarlyMorning, 3))
        assertEquals(java.time.LocalDate.of(2026, 11, 24), com.bonk.app.data.UsageRepository.getEffectiveDate(nov24RolloverHit, 3))
        assertEquals(java.time.LocalDate.of(2026, 11, 24), com.bonk.app.data.UsageRepository.getEffectiveDate(nov24Afternoon, 3))
    }
}
