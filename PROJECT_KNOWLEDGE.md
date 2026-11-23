# PROJECT KNOWLEDGE & GROUND TRUTH: BONK

## Canonical Architecture & Platform
- **Project**: Bonk (`com.bonk.app`)
- **Type**: Android Digital Wellbeing App
- **Language / Framework**: Kotlin, Jetpack Compose, Android Accessibility Service API, Preferences DataStore
- **Target OS**: Android 8.0+ (API 26 to API 35)

## Critical Constraints & System Gates
1. **7-Day Activity Bar Graph UI (`WeeklyUsageBarGraph.kt`)**:
   - **Variable Y-Axis & Horizontal Gridlines**: Dynamic tick marks (`100%`, `75%`, `50%`, `25%`, `0`) scaled to maximum daily usage with clean format (e.g. `2.5 h`, `1.8 h`, `30 m`, `0`).
   - **Baseline X-Axis**: Solid horizontal axis baseline with day abbreviations (`Sun`, `Mon`, `Tue`, `Wed`, `Thu`, `Fri`, `Today`) aligned below each bar.
   - **Clean Two-Tone Stacked Bars (32dp width)**:
     - **Instagram Reels**: `#E1306C` (Magenta/Pink, bottom segment).
     - **YouTube / Morphe Shorts**: `#FF0000` (Red, top segment).
   - **Interactive Day Inspection**: Tapping any bar displays the exact breakdown in the detail pill.
   - **Minimalist Clean Header**: Header shows `WEEKLY ACTIVITY` and 7-day total watch time. The redundant top color legend and average line have been removed for a clean, distraction-free aesthetic.

2. **Dashboard Controls (`DashboardScreen.kt`, `BonkPreferences.kt`)**:
   - **Continuous Watch Limit**: Stepper control adjusting unbroken session threshold (1 to 60 mins).
   - **Custom Day Rollover Time (`day_start_hour`)**:
     - Configurable boundary (default 12:00 AM Midnight, up to 12:00 PM).
     - Usage before this boundary hour automatically maps into yesterday's tracking window in both `UsageRepository` and `WeeklyUsageBarGraph`.
   - **Monitored Platforms**: Clean toggles for Instagram Reels and YouTube Shorts.
   - The "Play Bonk Sound" toggle and testing buttons have been removed from the UI.

3. **Instant 0ms App Switch & Snappy 1.5s Feed Debounce (`SessionTracker.kt`, `BonkAccessibilityService.kt`)**:
   - **0ms Instant App Switch / Exit**:
     - `BonkAccessibilityService.onServiceConnected()` dynamically resolves the current default launcher (e.g. Niagara Launcher `bitpit.launcher`, Nova, Motorola, etc.) and whitelists `com.android.systemui`.
     - Tapping Home, opening the App Switcher, or navigating to any outside application triggers an immediate `TYPE_WINDOW_STATE_CHANGED` event that invokes `sessionTracker.onAppSwitchedAway()` with **0ms latency**, instantaneously dismissing the floating bubble.
   - **1.5s In-App Feed Inactivity (`FEED_INACTIVITY_GRACE_PERIOD_MS = 1500L`)**:
     - Scrolling normal feed, search, or profile pauses the session after a snappy 1.5-second debounce.
   - **5-Minute Resume Window (`RESUME_WINDOW_MS = 5 * 60 * 1000L`)**:
     - Returning to Reels or Shorts within 5 minutes continues the elapsed session from where it paused.
     - Staying away for > 5 minutes fully resets the session back to 0.

4. **Stability & Hardening Architecture**:
   - **Window Detach Safety**: `BonkFloatingBubble` and `BonkOverlayService` strictly check `view.isAttachedToWindow` before invoking `WindowManager.removeView()` to prevent `IllegalArgumentException`.
   - **Context Leak Immunity**: `BonkFloatingBubble` and `BonkAudioPlayer` strictly use `applicationContext` for UI bindings, SoundPool and MediaPlayer.
   - **Crash-Proof Event Loop**: Main-thread accessibility traversal executes in `<0.5ms` with full top-level `try/catch` and shallow node bounds (`depth <= 12`, `nodes <= 100`) with zero cross-thread recycling or IPC thread blocking.

4. **Morphe & ReVanced YouTube Support (`PlatformDetector.kt`, `accessibility_service_config.xml`)**:
   - `DetectedPlatform.YOUTUBE_SHORTS` encompasses official YouTube (`com.google.android.youtube`), Morphe YouTube (`app.morphe.android.youtube`), and ReVanced YouTube (`app.revanced.android.youtube`).
   - `accessibility_service_config.xml` explicitly whitelists `com.instagram.android,com.google.android.youtube,app.morphe.android.youtube,app.revanced.android.youtube,com.android.systemui`.
   - Banking & UPI apps remain completely excluded.

5. **Build & Deployment Hygiene**:
   - Release APK signed locally via `signingConfigs.getByName("release")`.
   - Never push to remote git repositories without explicit user confirmation.
   - All build and test artifacts remain inside `D:\projects\reel-blocker\`.
