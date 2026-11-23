package com.bonk.app.detector

import android.view.accessibility.AccessibilityNodeInfo

enum class DetectedPlatform(val displayName: String, val packageNames: Set<String>) {
    YOUTUBE_SHORTS(
        "YouTube Shorts",
        setOf(
            "com.google.android.youtube",
            "app.morphe.android.youtube",
            "app.revanced.android.youtube"
        )
    ),
    INSTAGRAM_REELS(
        "Instagram Reels",
        setOf("com.instagram.android")
    );

    val packageName: String get() = packageNames.first()

    fun matchesPackage(pkg: String): Boolean = packageNames.contains(pkg)
}

interface PlatformDetector {
    val platform: DetectedPlatform
    fun isConsumingShorts(rootNode: AccessibilityNodeInfo?, isSessionActive: Boolean = false): Boolean
}
