package com.bonk.app.detector

import android.view.accessibility.AccessibilityNodeInfo

class InstagramReelsDetector : PlatformDetector {
    override val platform: DetectedPlatform = DetectedPlatform.INSTAGRAM_REELS

    companion object {
        private const val TAG = "InstagramDetector"

        // Primary fullscreen containers strictly present when actively viewing Reels
        private val FULLSCREEN_REELS_CONTAINER_IDS = listOf(
            "clips_viewer_view_pager",
            "clips_viewer_pager",
            "root_clips_layout",
            "clips_viewer_container",
            "clips_swipe_refresh_container"
        )

        // Negative guards for Story viewers (Stories often contain video elements or "reel" IDs)
        private val STORY_VIEWER_IDS = listOf(
            "reel_viewer",
            "story_viewer_container",
            "reel_viewer_root",
            "stories_carousel_view"
        )

        // Negative guards for In-Feed carousels / Netego posts (Reels preview carousels inside Home feed)
        private val IN_FEED_CAROUSEL_IDS = listOf(
            "clips_netego_container",
            "netego_bloks_container"
        )

        // General component IDs found within the Reels UI
        private val REELS_COMPONENT_IDS = listOf(
            "clips_action_bar_container",
            "clips_video_container",
            "clips_ufi_component",
            "clips_item_overlay_component",
            "clips_author_info_component",
            "clips_media_component",
            "clips_linear_layout_container",
            "clips_viewer_video_layout",
            "clips_layout"
        )

        private val REELS_TEXT_KEYWORDS = listOf(
            "remix with this reel",
            "create a reel",
            "use template",
            "reel by ",
            "original audio"
        )

        // Overlay sheets that open on top of an active Reel (Comments, Share sheet)
        private val REELS_OVERLAY_SHEET_KEYWORDS = listOf(
            "bottom_sheet_container",
            "layout_comment_thread",
            "comment_composer",
            "comment_thread_parent",
            "comment_sheet",
            "comments_recycler_view",
            "comment_composer_edittext",
            "direct_share_sheet"
        )

        // View IDs identifying Direct Message chats or the Direct Inbox
        private val CHAT_OR_DM_VIEW_IDS = listOf(
            "row_thread_composer",
            "row_thread_composer_edittext",
            "direct_text_message_composer",
            "direct_composer",
            "direct_media_composer",
            "direct_voice_message",
            "direct_thread_edit_text",
            "message_edit_text",
            "direct_send_button",
            "voice_record_button",
            "direct_unified_camera_button",
            "direct_message_list",
            "direct_thread_layout",
            "direct_thread_content",
            "thread_fragment",
            "row_thread_message",
            "row_thread_message_bubble",
            "direct_messages_container",
            "direct_inbox",
            "threads_list",
            "inbox_search",
            "direct_inbox_search",
            "audio_call_button",
            "video_call_button"
        )

        // Text or content descriptions strictly indicative of a Direct Message chat
        private val CHAT_OR_DM_TEXT_KEYWORDS = listOf(
            "voice message",
            "audio call",
            "video call",
            "start a call",
            "start a video chat",
            "type a message"
        )

        // Non-reels tabs in Instagram bottom navigation bar
        private val NON_REELS_BOTTOM_TABS = listOf(
            "feed_tab",
            "direct_tab",
            "search_tab",
            "profile_tab"
        )

        // Guards indicating normal Instagram home feed (photo posts, story tray)
        private val REGULAR_INSTAGRAM_FEED_IDS = listOf(
            "row_feed_photo",
            "row_feed_media_playback",
            "feed_story_tray",
            "main_feed_view"
        )
    }

    override fun isConsumingShorts(rootNode: AccessibilityNodeInfo?, isSessionActive: Boolean): Boolean {
        if (rootNode == null) return false
        return isConsumingShorts(RealNodeInfoView(rootNode), isSessionActive)
    }

    fun isConsumingShorts(rootView: NodeInfoView?, isSessionActive: Boolean = false): Boolean {
        if (rootView == null) return false

        var foundFullscreenReelsContainer = false
        var foundStoryViewer = false
        var foundInFeedCarousel = false
        var foundReelsComponent = false
        var foundChatOrDM = false
        var foundOverlaySheet = false
        var foundRegularFeed = false
        var isClipsTabSelected = false
        var isOtherTabSelected = false

        traverseNodes(rootView, maxDepth = 15, maxNodes = 150) { node ->
            val resId = node.viewId?.lowercase() ?: ""
            val desc = node.contentDescription?.toString()?.lowercase() ?: ""
            val text = node.text?.toString()?.lowercase() ?: ""

            // 1. Check for negative Story Viewer guards
            for (storyId in STORY_VIEWER_IDS) {
                if (resId.contains(storyId)) {
                    foundStoryViewer = true
                }
            }

            // 2. Check for negative In-Feed carousel / Netego guards
            for (netegoId in IN_FEED_CAROUSEL_IDS) {
                if (resId.contains(netegoId)) {
                    foundInFeedCarousel = true
                }
            }

            // 3. Check for primary fullscreen Reels container
            for (containerId in FULLSCREEN_REELS_CONTAINER_IDS) {
                if (resId.contains(containerId)) {
                    foundFullscreenReelsContainer = true
                }
            }

            // 4. Direct Message / Chat guard
            for (chatId in CHAT_OR_DM_VIEW_IDS) {
                if (resId.contains(chatId)) {
                    foundChatOrDM = true
                }
            }

            // Distinguish direct composer from comment composer:
            // "comment_composer_edittext" contains "composer_edittext", so check that it's NOT a comment field
            if (resId.contains("composer_edittext") && !resId.contains("comment")) {
                foundChatOrDM = true
            }

            for (chatKeyword in CHAT_OR_DM_TEXT_KEYWORDS) {
                if (desc.contains(chatKeyword) || text.contains(chatKeyword)) {
                    if (!desc.contains("comment") && !text.contains("comment")) {
                        foundChatOrDM = true
                    }
                }
            }

            // Chat input hint check (specifically "Message...", excluding comments)
            if ((text.startsWith("message") || desc.startsWith("message")) &&
                !text.contains("comment") && !desc.contains("comment")
            ) {
                foundChatOrDM = true
            }

            // 3. Check bottom navigation tabs
            if (resId.contains("clips_tab") && node.isSelected) {
                isClipsTabSelected = true
            }

            for (tab in NON_REELS_BOTTOM_TABS) {
                if (resId.contains(tab) && node.isSelected) {
                    isOtherTabSelected = true
                }
            }

            // 4. Check for regular home feed items (photo posts, story tray)
            for (feedId in REGULAR_INSTAGRAM_FEED_IDS) {
                if (resId.contains(feedId)) {
                    foundRegularFeed = true
                }
            }

            // 5. Check for Reels component IDs and text
            for (keyword in REELS_COMPONENT_IDS) {
                if (resId.contains(keyword)) {
                    foundReelsComponent = true
                }
            }

            for (keyword in REELS_TEXT_KEYWORDS) {
                if (desc.contains(keyword) || text.contains(keyword)) {
                    foundReelsComponent = true
                }
            }

            // 6. Check for Comments / Share sheet overlay if user was already watching Reels
            if (isSessionActive) {
                for (keyword in REELS_OVERLAY_SHEET_KEYWORDS) {
                    if (resId.contains(keyword)) {
                        foundOverlaySheet = true
                    }
                }
                if (text.contains("add a comment") || desc.contains("add a comment")) {
                    foundOverlaySheet = true
                }
            }

            true
        }

        // HIERARCHICAL DECISION LOGIC:

        // 1. If definitive chat or Direct Message indicators are present, it is NEVER a Reels session.
        if (foundChatOrDM) {
            return false
        }

        // 2. Negative guards: Story viewer or In-Feed carousel/Netego container
        if (foundStoryViewer || foundInFeedCarousel) {
            return false
        }

        // 3. Active Fullscreen Reels Container:
        // When a user opens a Reel from the Explore/Search tab or Home feed, Instagram opens the
        // fullscreen Clips viewer over the activity, but the background activity retains search_tab.isSelected = true.
        // If the fullscreen Reels container is present, it strictly overrides any background tab state!
        if (foundFullscreenReelsContainer) {
            return true
        }

        // 4. Dedicated Clips Tab in bottom navigation bar
        if (isClipsTabSelected) {
            return true
        }

        // 5. If session is active and comments/share sheet is open over the Reel
        if (isSessionActive && foundOverlaySheet) {
            return true
        }

        // 6. If user explicitly switched to another tab (Home, DMs, Search, Profile) and no fullscreen viewer exists
        if (isOtherTabSelected) {
            return false
        }

        // 7. If regular home feed items (photo post cards, stories tray) are visible
        if (foundRegularFeed) {
            return false
        }

        // 8. Fallback Reels component confirmation
        if (foundReelsComponent && !isOtherTabSelected) {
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
