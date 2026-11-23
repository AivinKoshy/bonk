package com.bonk.app.detector

import android.view.accessibility.AccessibilityNodeInfo

class YouTubeShortsDetector : PlatformDetector {
    override val platform: DetectedPlatform = DetectedPlatform.YOUTUBE_SHORTS

    companion object {
        private const val TAG = "YouTubeDetector"

        // Primary fullscreen containers strictly present when actively viewing Shorts
        private val FULLSCREEN_SHORTS_CONTAINER_IDS = listOf(
            "reel_watch_fragment_root",
            "reel_player_page_container",
            "reel_recycler",
            "reel_watch_fragment",
            "reel_player_page_view",
            "reel_watch_player"
        )

        // Negative guards for In-Feed Shorts shelves/carousels (preview shelves inside Home/Search feed)
        private val IN_FEED_SHORTS_SHELF_IDS = listOf(
            "reel_shelf",
            "shorts_shelf",
            "reel_multiple_items_shelf",
            "reel_shelf_item",
            "rich_shelf_header_layout",
            "inline_preview_container"
        )

        // Guards indicating normal long-form YouTube video playback or browsing (NOT present in Shorts)
        private val REGULAR_YOUTUBE_VIEW_IDS = listOf(
            "player_control_play_pause_replay_button",
            "player_time_bar",
            "watch_panel",
            "watch_while_layout",
            "results_view",
            "channel_header",
            "inline_player"
        )

        // General component IDs found within the Shorts UI
        private val SHORTS_COMPONENT_IDS = listOf(
            "reel_player_overlay_root",
            "reel_video_interactions",
            "reel_player_footer_container",
            "reel_progress_bar",
            "reel_time_bar"
        )

        private val SHORTS_TEXT_KEYWORDS = listOf(
            "dislike this short",
            "remix this short",
            "sound used in this short",
            "comments for this short",
            "shorts audio",
            "original sound"
        )

        // Overlay sheets that open over a Short (e.g. Comments / engagement panel)
        private val SHORTS_OVERLAY_SHEET_KEYWORDS = listOf(
            "engagement_panel",
            "comment_sheet",
            "comments_list",
            "panel_content",
            "bottom_sheet"
        )

        private val NON_SHORTS_TABS = listOf(
            "home",
            "subscriptions",
            "library",
            "you"
        )
    }

    override fun isConsumingShorts(rootNode: AccessibilityNodeInfo?, isSessionActive: Boolean): Boolean {
        if (rootNode == null) return false
        return isConsumingShorts(RealNodeInfoView(rootNode), isSessionActive)
    }

    fun isConsumingShorts(rootView: NodeInfoView?, isSessionActive: Boolean = false): Boolean {
        if (rootView == null) return false

        var foundFullscreenShortsContainer = false
        var foundInFeedShelf = false
        var foundRegularVideoControls = false
        var foundShortsComponent = false
        var foundOverlaySheet = false
        var isShortsTabSelected = false
        var isOtherTabSelected = false

        traverseNodes(rootView, maxDepth = 15, maxNodes = 150) { node ->
            val resId = node.viewId?.lowercase() ?: ""
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            val text = node.text?.toString()?.lowercase() ?: ""

            // 1. Check for negative In-Feed Shorts shelf guards
            for (shelfId in IN_FEED_SHORTS_SHELF_IDS) {
                if (resId.contains(shelfId)) {
                    foundInFeedShelf = true
                }
            }

            // 2. Check for negative regular long-form playback elements or search/channel views
            for (guard in REGULAR_YOUTUBE_VIEW_IDS) {
                if (resId.contains(guard)) {
                    foundRegularVideoControls = true
                }
            }

            // 3. Check for primary fullscreen Shorts containers
            for (containerId in FULLSCREEN_SHORTS_CONTAINER_IDS) {
                if (resId.contains(containerId)) {
                    foundFullscreenShortsContainer = true
                }
            }

            // 4. Check bottom navigation tabs
            if (desc == "shorts" && node.isSelected) {
                isShortsTabSelected = true
            }

            for (tab in NON_SHORTS_TABS) {
                if (desc == tab && node.isSelected) {
                    isOtherTabSelected = true
                }
            }

            // 5. Check for Shorts component IDs and text
            for (keyword in SHORTS_COMPONENT_IDS) {
                if (resId.contains(keyword)) {
                    foundShortsComponent = true
                }
            }

            for (keyword in SHORTS_TEXT_KEYWORDS) {
                if (desc.contains(keyword) || text.contains(keyword)) {
                    foundShortsComponent = true
                }
            }

            // 6. Check for engagement panel / comments overlay on active Short
            if (isSessionActive) {
                for (keyword in SHORTS_OVERLAY_SHEET_KEYWORDS) {
                    if (resId.contains(keyword)) {
                        foundOverlaySheet = true
                    }
                }
            }

            true
        }

        // HIERARCHICAL DECISION LOGIC:

        // 1. Negative Guard: In-Feed Shorts Shelf (if not currently inside a fullscreen shorts player)
        if (foundInFeedShelf && !foundFullscreenShortsContainer) {
            return false
        }

        // 2. Negative Guard: Regular Long-Form Video Controls (if not currently inside a fullscreen shorts player)
        if (foundRegularVideoControls && !foundFullscreenShortsContainer) {
            return false
        }

        // 3. Primary Fullscreen Shorts Container:
        // When a user opens a Short from Search, Home feed, or a channel, YouTube displays the
        // fullscreen Shorts player over the activity, but the background activity retains Home/Search selected.
        // If the fullscreen Shorts container is present, it strictly overrides background tab selection!
        if (foundFullscreenShortsContainer) {
            return true
        }

        // 4. Dedicated Shorts Tab in bottom navigation
        if (isShortsTabSelected) {
            return true
        }

        // 5. Active Session Overlays (Comments / Engagement Drawer)
        if (isSessionActive && foundOverlaySheet) {
            return true
        }

        // 6. Other Tab Selected without fullscreen container
        if (isOtherTabSelected) {
            return false
        }

        // 7. Regular Feed / Channel / Search Results Active
        if (foundRegularVideoControls) {
            return false
        }

        // 8. Fallback Shorts Component Confirmation
        if (foundShortsComponent && !isOtherTabSelected) {
            return true
        }

        return false
    }

    private fun traverseNodes(
        root: NodeInfoView,
        maxDepth: Int,
        maxNodes: Int,
        onNode: (NodeInfoView) -> Boolean
    ) {
        var count = 0

        fun dfs(node: NodeInfoView, depth: Int): Boolean {
            if (depth > maxDepth || count >= maxNodes) return false
            count++

            if (!onNode(node)) return false

            val childCount = node.childCount
            for (i in 0 until childCount) {
                val child = node.getChild(i) ?: continue
                val continueSearch = dfs(child, depth + 1)
                if (!continueSearch) return false
            }
            return true
        }

        dfs(root, 0)
    }
}
