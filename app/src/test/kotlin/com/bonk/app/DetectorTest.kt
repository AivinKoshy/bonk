package com.bonk.app

import com.bonk.app.detector.InstagramReelsDetector
import com.bonk.app.detector.NodeInfoView
import com.bonk.app.detector.YouTubeShortsDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeNode(
    override val viewId: String? = null,
    override val text: CharSequence? = null,
    override val contentDescription: CharSequence? = null,
    override val isSelected: Boolean = false,
    val children: List<FakeNode> = emptyList()
) : NodeInfoView {
    override val childCount: Int get() = children.size
    override fun getChild(index: Int): NodeInfoView? = children.getOrNull(index)
}

class DetectorTest {

    private val igDetector = InstagramReelsDetector()
    private val ytDetector = YouTubeShortsDetector()

    @Test
    fun instagram_detectsFullscreenReelsViewer() {
        val root = FakeNode(
            viewId = "com.instagram.android:id/root_clips_layout",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/clips_viewer_view_pager"),
                FakeNode(viewId = "com.instagram.android:id/clips_video_container"),
                FakeNode(contentDescription = "Remix with this reel")
            )
        )
        assertTrue(igDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun instagram_detectsReelOpenedFromExploreTab_evenWhenSearchTabIsSelected() {
        // Critical scenario: User browsed Explore (search_tab.isSelected = true), tapped a Reel.
        // Fullscreen clips viewer is active on top of search tab!
        val root = FakeNode(
            viewId = "com.instagram.android:id/main_container",
            children = listOf(
                FakeNode(
                    viewId = "com.instagram.android:id/tab_bar",
                    children = listOf(
                        FakeNode(viewId = "com.instagram.android:id/feed_tab", isSelected = false),
                        FakeNode(viewId = "com.instagram.android:id/search_tab", isSelected = true),
                        FakeNode(viewId = "com.instagram.android:id/clips_tab", isSelected = false)
                    )
                ),
                FakeNode(
                    viewId = "com.instagram.android:id/clips_viewer_container",
                    children = listOf(
                        FakeNode(viewId = "com.instagram.android:id/clips_viewer_view_pager"),
                        FakeNode(viewId = "com.instagram.android:id/clips_video_container")
                    )
                )
            )
        )
        // Must be detected as TRUE because the active fullscreen clips viewer takes precedence!
        assertTrue(igDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun instagram_detectsReelOpenedFromHomeFeed_evenWhenFeedTabIsSelected() {
        // Critical scenario: User tapped a Reel from the Home feed.
        val root = FakeNode(
            viewId = "com.instagram.android:id/main_container",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/feed_tab", isSelected = true),
                FakeNode(
                    viewId = "com.instagram.android:id/root_clips_layout",
                    children = listOf(
                        FakeNode(viewId = "com.instagram.android:id/clips_viewer_view_pager")
                    )
                )
            )
        )
        assertTrue(igDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun instagram_detectsDedicatedClipsTabSelected() {
        val root = FakeNode(
            viewId = "com.instagram.android:id/main_container",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/feed_tab", isSelected = false),
                FakeNode(viewId = "com.instagram.android:id/clips_tab", isSelected = true)
            )
        )
        assertTrue(igDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun instagram_ignoresDirectMessageChat_evenWhenSharedReelIsInsideMessage() {
        val root = FakeNode(
            viewId = "com.instagram.android:id/direct_thread_layout",
            children = listOf(
                FakeNode(
                    viewId = "com.instagram.android:id/action_bar_container",
                    children = listOf(
                        FakeNode(viewId = "com.instagram.android:id/action_bar_title", text = "Best Friend"),
                        FakeNode(viewId = "com.instagram.android:id/audio_call_button"),
                        FakeNode(viewId = "com.instagram.android:id/video_call_button")
                    )
                ),
                FakeNode(
                    viewId = "com.instagram.android:id/direct_message_list",
                    children = listOf(
                        FakeNode(
                            viewId = "com.instagram.android:id/row_thread_message",
                            children = listOf(
                                FakeNode(viewId = "com.instagram.android:id/clips_video_container"),
                                FakeNode(viewId = "com.instagram.android:id/clips_media_component")
                            )
                        )
                    )
                ),
                FakeNode(
                    viewId = "com.instagram.android:id/row_thread_composer",
                    children = listOf(
                        FakeNode(
                            viewId = "com.instagram.android:id/row_thread_composer_edittext",
                            text = "Message..."
                        ),
                        FakeNode(viewId = "com.instagram.android:id/voice_record_button")
                    )
                )
            )
        )

        assertFalse(igDetector.isConsumingShorts(root, isSessionActive = false))
        assertFalse(igDetector.isConsumingShorts(root, isSessionActive = true))
    }

    @Test
    fun instagram_ignoresDirectInbox() {
        val root = FakeNode(
            viewId = "com.instagram.android:id/direct_inbox",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/threads_list")
            )
        )
        assertFalse(igDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun instagram_ignoresRegularHomeFeed() {
        val root = FakeNode(
            viewId = "com.instagram.android:id/main_feed_view",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/feed_story_tray"),
                FakeNode(viewId = "com.instagram.android:id/row_feed_photo")
            )
        )
        assertFalse(igDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun instagram_ignoresWhenHomeTabIsSelectedWithoutClipsViewer() {
        val root = FakeNode(
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/feed_tab", isSelected = true),
                FakeNode(viewId = "com.instagram.android:id/clips_tab", isSelected = false)
            )
        )
        assertFalse(igDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun instagram_preservesActiveSessionWhenCommentsSheetOpened() {
        val root = FakeNode(
            viewId = "com.instagram.android:id/bottom_sheet_container",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/layout_comment_thread"),
                FakeNode(viewId = "com.instagram.android:id/comments_recycler_view"),
                FakeNode(
                    viewId = "com.instagram.android:id/comment_composer_edittext",
                    text = "Add a comment..."
                )
            )
        )
        assertTrue(igDetector.isConsumingShorts(root, isSessionActive = true))
    }

    @Test
    fun instagram_detectsClipsViewerPager() {
        val root = FakeNode(
            viewId = "com.instagram.android:id/clips_viewer_pager",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/clips_video_container")
            )
        )
        assertTrue(igDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun instagram_ignoresStoryViewer_evenWithVideoElementsOrReelKeyword() {
        // Test various story viewer container IDs
        val storyRoot1 = FakeNode(
            viewId = "com.instagram.android:id/reel_viewer",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/clips_video_container"),
                FakeNode(text = "Original audio")
            )
        )
        assertFalse(igDetector.isConsumingShorts(storyRoot1, isSessionActive = false))
        assertFalse(igDetector.isConsumingShorts(storyRoot1, isSessionActive = true))

        val storyRoot2 = FakeNode(
            viewId = "com.instagram.android:id/story_viewer_container",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/clips_layout")
            )
        )
        assertFalse(igDetector.isConsumingShorts(storyRoot2, isSessionActive = false))

        val storyRoot3 = FakeNode(
            viewId = "com.instagram.android:id/reel_viewer_root"
        )
        assertFalse(igDetector.isConsumingShorts(storyRoot3, isSessionActive = false))

        val storyRoot4 = FakeNode(
            viewId = "com.instagram.android:id/stories_carousel_view"
        )
        assertFalse(igDetector.isConsumingShorts(storyRoot4, isSessionActive = false))
    }

    @Test
    fun instagram_ignoresInFeedReelsCarousel_netegoPosts() {
        val root1 = FakeNode(
            viewId = "com.instagram.android:id/clips_netego_container",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/clips_video_container"),
                FakeNode(viewId = "com.instagram.android:id/clips_item_overlay_component")
            )
        )
        assertFalse(igDetector.isConsumingShorts(root1, isSessionActive = false))
        assertFalse(igDetector.isConsumingShorts(root1, isSessionActive = true))

        val root2 = FakeNode(
            viewId = "com.instagram.android:id/netego_bloks_container",
            children = listOf(
                FakeNode(viewId = "com.instagram.android:id/clips_media_component")
            )
        )
        assertFalse(igDetector.isConsumingShorts(root2, isSessionActive = false))
    }

    @Test
    fun youtube_detectsShorts() {
        val root = FakeNode(
            viewId = "com.google.android.youtube:id/reel_watch_fragment_root",
            children = listOf(
                FakeNode(viewId = "com.google.android.youtube:id/reel_progress_bar"),
                FakeNode(contentDescription = "Remix this short")
            )
        )
        assertTrue(ytDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun youtube_detectsShortsViaReelRecyclerAndPlayerContainer() {
        val root1 = FakeNode(
            viewId = "com.google.android.youtube:id/reel_recycler",
            children = listOf(
                FakeNode(viewId = "com.google.android.youtube:id/reel_video_interactions")
            )
        )
        assertTrue(ytDetector.isConsumingShorts(root1, isSessionActive = false))

        val root2 = FakeNode(
            viewId = "com.google.android.youtube:id/reel_player_page_container",
            children = listOf(
                FakeNode(viewId = "com.google.android.youtube:id/reel_player_page_view")
            )
        )
        assertTrue(ytDetector.isConsumingShorts(root2, isSessionActive = false))
    }

    @Test
    fun youtube_detectsShortsOpenedFromSearch_evenWhenSearchOrHomeTabActive() {
        val root = FakeNode(
            viewId = "com.google.android.youtube:id/main_layout",
            children = listOf(
                FakeNode(
                    viewId = "com.google.android.youtube:id/bottom_bar",
                    children = listOf(
                        FakeNode(contentDescription = "Home", isSelected = true),
                        FakeNode(contentDescription = "Shorts", isSelected = false),
                        FakeNode(contentDescription = "Subscriptions", isSelected = false)
                    )
                ),
                FakeNode(
                    viewId = "com.google.android.youtube:id/reel_watch_fragment_root",
                    children = listOf(
                        FakeNode(viewId = "com.google.android.youtube:id/reel_player_overlay_root"),
                        FakeNode(contentDescription = "Dislike this short")
                    )
                )
            )
        )
        assertTrue(ytDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun youtube_detectsDedicatedShortsTabSelected() {
        val root = FakeNode(
            viewId = "com.google.android.youtube:id/bottom_bar",
            children = listOf(
                FakeNode(contentDescription = "Home", isSelected = false),
                FakeNode(contentDescription = "Shorts", isSelected = true)
            )
        )
        assertTrue(ytDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun youtube_ignoresInFeedShortsShelfOnHomeFeed() {
        val root = FakeNode(
            viewId = "com.google.android.youtube:id/pane_fragment_container",
            children = listOf(
                FakeNode(contentDescription = "Home", isSelected = true),
                FakeNode(
                    viewId = "com.google.android.youtube:id/reel_shelf",
                    children = listOf(
                        FakeNode(viewId = "com.google.android.youtube:id/reel_shelf_item"),
                        FakeNode(viewId = "com.google.android.youtube:id/inline_preview_container")
                    )
                )
            )
        )
        assertFalse(ytDetector.isConsumingShorts(root, isSessionActive = false))
        assertFalse(ytDetector.isConsumingShorts(root, isSessionActive = true))
    }

    @Test
    fun youtube_ignoresInFeedShortsShelfInSearchResults() {
        val root = FakeNode(
            viewId = "com.google.android.youtube:id/results_view",
            children = listOf(
                FakeNode(
                    viewId = "com.google.android.youtube:id/shorts_shelf",
                    children = listOf(
                        FakeNode(viewId = "com.google.android.youtube:id/reel_multiple_items_shelf"),
                        FakeNode(viewId = "com.google.android.youtube:id/rich_shelf_header_layout")
                    )
                )
            )
        )
        assertFalse(ytDetector.isConsumingShorts(root, isSessionActive = false))
        assertFalse(ytDetector.isConsumingShorts(root, isSessionActive = true))
    }

    @Test
    fun youtube_ignoresRegularVideoPlayback() {
        val root = FakeNode(
            children = listOf(
                FakeNode(viewId = "com.google.android.youtube:id/player_control_play_pause_replay_button"),
                FakeNode(viewId = "com.google.android.youtube:id/watch_panel"),
                FakeNode(viewId = "com.google.android.youtube:id/player_time_bar"),
                FakeNode(viewId = "com.google.android.youtube:id/watch_while_layout")
            )
        )
        assertFalse(ytDetector.isConsumingShorts(root, isSessionActive = false))
    }

    @Test
    fun youtube_ignoresChannelHeaderAndSearchResultsView() {
        val root1 = FakeNode(
            viewId = "com.google.android.youtube:id/channel_header"
        )
        assertFalse(ytDetector.isConsumingShorts(root1, isSessionActive = false))

        val root2 = FakeNode(
            viewId = "com.google.android.youtube:id/results_view"
        )
        assertFalse(ytDetector.isConsumingShorts(root2, isSessionActive = false))
    }

    @Test
    fun youtube_preservesActiveSessionWhenEngagementPanelOpened() {
        val root = FakeNode(
            viewId = "com.google.android.youtube:id/engagement_panel",
            children = listOf(
                FakeNode(viewId = "com.google.android.youtube:id/comments_list"),
                FakeNode(viewId = "com.google.android.youtube:id/comment_sheet")
            )
        )
        assertTrue(ytDetector.isConsumingShorts(root, isSessionActive = true))
    }

    @Test
    fun youtube_dropsSessionWhenSwitchingToNonShortsTabWithoutFullscreenContainer() {
        val root = FakeNode(
            viewId = "com.google.android.youtube:id/bottom_bar",
            children = listOf(
                FakeNode(contentDescription = "Subscriptions", isSelected = true),
                FakeNode(contentDescription = "Shorts", isSelected = false)
            )
        )
        assertFalse(ytDetector.isConsumingShorts(root, isSessionActive = true))

        val rootYou = FakeNode(
            children = listOf(
                FakeNode(contentDescription = "You", isSelected = true)
            )
        )
        assertFalse(ytDetector.isConsumingShorts(rootYou, isSessionActive = true))
    }

    @Test
    fun youtube_detectsShortsInMorphePatchedYouTube() {
        val root = FakeNode(
            viewId = "app.morphe.android.youtube:id/reel_watch_fragment_root",
            children = listOf(
                FakeNode(viewId = "app.morphe.android.youtube:id/reel_player_overlay_root"),
                FakeNode(contentDescription = "Remix this short")
            )
        )
        assertTrue(ytDetector.isConsumingShorts(root, isSessionActive = false))
    }
}
