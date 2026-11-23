package com.bonk.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bonk.app.detector.DetectedPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val Context.usageDataStore: DataStore<Preferences> by preferencesDataStore(name = "bonk_usage")

data class DayUsage(
    val date: LocalDate,
    val dayLabel: String,      // "Mon", "Tue", "Today"
    val reelsSeconds: Long,
    val shortsSeconds: Long
) {
    val totalSeconds: Long get() = reelsSeconds + shortsSeconds
    val reelsMinutes: Int get() = (reelsSeconds / 60).toInt()
    val shortsMinutes: Int get() = (shortsSeconds / 60).toInt()
    val totalMinutes: Int get() = (totalSeconds / 60).toInt()
}

class UsageRepository(
    private val context: Context,
    private val preferences: BonkPreferences = BonkPreferences(context),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    companion object {
        private const val PREFIX_REELS = "usage_reels_"
        private const val PREFIX_SHORTS = "usage_shorts_"
        val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        /**
         * Calculates the effective logical date based on the configured day rollover hour.
         * For example, if dayStartHour is 3 (3:00 AM), any time between 00:00 and 02:59
         * belongs to yesterday's tracking bucket.
         */
        fun getEffectiveDate(now: LocalDateTime, dayStartHour: Int): LocalDate {
            return if (now.hour < dayStartHour) {
                now.toLocalDate().minusDays(1)
            } else {
                now.toLocalDate()
            }
        }
    }

    private val mutex = Mutex()
    private var pendingReelsSeconds = 0L
    private var pendingShortsSeconds = 0L

    @Volatile
    private var currentDayStartHour = BonkPreferences.DEFAULT_DAY_START_HOUR

    @Volatile
    private var lastFlushDate = getEffectiveDate(LocalDateTime.now(), currentDayStartHour)

    init {
        scope.launch {
            preferences.dayStartHour.collect { hour ->
                currentDayStartHour = hour
            }
        }
    }

    /**
     * Records one second of usage for the specified platform.
     * Buffers in memory and flushes every 10 seconds or on effective date rollover.
     */
    fun recordSecond(platform: DetectedPlatform) {
        val effectiveToday = getEffectiveDate(LocalDateTime.now(), currentDayStartHour)
        var shouldFlush = false

        synchronized(this) {
            if (effectiveToday != lastFlushDate) {
                shouldFlush = true
            }
            when (platform) {
                DetectedPlatform.INSTAGRAM_REELS -> {
                    pendingReelsSeconds++
                    if (pendingReelsSeconds >= 10) shouldFlush = true
                }
                DetectedPlatform.YOUTUBE_SHORTS -> {
                    pendingShortsSeconds++
                    if (pendingShortsSeconds >= 10) shouldFlush = true
                }
            }
        }

        if (shouldFlush) {
            flush()
        }
    }

    /**
     * Flushes buffered in-memory seconds to persistent DataStore.
     */
    fun flush() {
        scope.launch {
            mutex.withLock {
                var reelsToAdd: Long
                var shortsToAdd: Long
                val targetDate: LocalDate

                synchronized(this@UsageRepository) {
                    reelsToAdd = pendingReelsSeconds
                    shortsToAdd = pendingShortsSeconds
                    targetDate = lastFlushDate
                    pendingReelsSeconds = 0L
                    pendingShortsSeconds = 0L
                    lastFlushDate = getEffectiveDate(LocalDateTime.now(), currentDayStartHour)
                }

                if (reelsToAdd == 0L && shortsToAdd == 0L) return@withLock

                val dateStr = targetDate.format(DATE_FORMATTER)
                val reelsKey = longPreferencesKey(PREFIX_REELS + dateStr)
                val shortsKey = longPreferencesKey(PREFIX_SHORTS + dateStr)

                context.usageDataStore.edit { prefs ->
                    if (reelsToAdd > 0) {
                        val current = prefs[reelsKey] ?: 0L
                        prefs[reelsKey] = current + reelsToAdd
                    }
                    if (shortsToAdd > 0) {
                        val current = prefs[shortsKey] ?: 0L
                        prefs[shortsKey] = current + shortsToAdd
                    }
                }
            }
        }
    }

    /**
     * Returns a 7-day sliding window of usage ending on the effective today.
     * Dynamically recalculates when either usage data or the day start hour changes.
     */
    fun getWeeklyUsage(): Flow<List<DayUsage>> {
        return combine(
            context.usageDataStore.data,
            preferences.dayStartHour
        ) { prefs, dayStartHour ->
            val effectiveToday = getEffectiveDate(LocalDateTime.now(), dayStartHour)
            val list = mutableListOf<DayUsage>()
            for (i in 6 downTo 0) {
                val day = effectiveToday.minusDays(i.toLong())
                val dateStr = day.format(DATE_FORMATTER)
                val reels = prefs[longPreferencesKey(PREFIX_REELS + dateStr)] ?: 0L
                val shorts = prefs[longPreferencesKey(PREFIX_SHORTS + dateStr)] ?: 0L
                val label = if (i == 0) "Today" else day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                list.add(DayUsage(date = day, dayLabel = label, reelsSeconds = reels, shortsSeconds = shorts))
            }
            list
        }
    }
}
