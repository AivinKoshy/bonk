package com.bonk.app.ui.dashboard

import android.app.Application
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bonk.app.audio.BonkAudioPlayer
import com.bonk.app.data.BonkPreferences
import com.bonk.app.data.DayUsage
import com.bonk.app.data.UsageRepository
import com.bonk.app.detector.DetectedPlatform
import com.bonk.app.service.BonkAccessibilityService
import com.bonk.app.service.BonkOverlayService
import com.bonk.app.service.SessionState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = BonkPreferences(application)
    private val usageRepository = UsageRepository(application)

    val intervalMinutes: StateFlow<Int> = preferences.intervalMinutes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BonkPreferences.DEFAULT_INTERVAL_MINUTES
    )

    val dayStartHour: StateFlow<Int> = preferences.dayStartHour.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BonkPreferences.DEFAULT_DAY_START_HOUR
    )

    val weeklyUsage: StateFlow<List<DayUsage>> = usageRepository.getWeeklyUsage().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val soundEnabled: StateFlow<Boolean> = preferences.soundEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val youtubeEnabled: StateFlow<Boolean> = preferences.youtubeEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val instagramEnabled: StateFlow<Boolean> = preferences.instagramEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val onboardingCompleted: StateFlow<Boolean?> = preferences.onboardingCompleted.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun setIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            preferences.setIntervalMinutes(minutes)
        }
    }

    fun setDayStartHour(hour: Int) {
        viewModelScope.launch {
            preferences.setDayStartHour(hour)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSoundEnabled(enabled)
        }
    }

    fun setYouTubeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setYouTubeEnabled(enabled)
        }
    }

    fun setInstagramEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setInstagramEnabled(enabled)
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(completed)
        }
    }

    fun isAccessibilityPermissionGranted(context: Context): Boolean {
        val expectedServiceName = "${context.packageName}/${BonkAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)
        while (colonSplitter.hasNext()) {
            val componentName = colonSplitter.next()
            if (componentName.equals(expectedServiceName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun isOverlayPermissionGranted(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        return pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }

    fun requestIgnoreBatteryOptimizations(context: Context) {
        try {
            val intent = android.content.Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = android.content.Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                context.startActivity(fallback)
            } catch (_: Exception) {}
        }
    }

    fun testBonkSound(context: Context) {
        BonkAudioPlayer.play(context)
    }

    fun testTakeoverOverlay(context: Context) {
        BonkOverlayService.show(
            context = context,
            platform = DetectedPlatform.INSTAGRAM_REELS,
            elapsedMinutes = intervalMinutes.value
        )
    }
}
