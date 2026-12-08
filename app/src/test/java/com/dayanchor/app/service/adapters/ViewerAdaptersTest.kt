package com.dayanchor.app.service.adapters

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ViewerAdaptersTest {

    private val igAdapter = InstagramViewerAdapter()
    private val ytAdapter = YouTubeViewerAdapter()
    private val fbAdapter = FacebookReelsAdapter()
    private val snapAdapter = SnapchatSpotlightAdapter()
    private val screenW = 1080
    private val screenH = 2460

    @Test
    fun instagramDmThreadAndComposerAreAlwaysPermitted() {
        val nodes = listOf(
            UiNodeSnapshot("com.instagram.android:id/row_thread_composer_edittext", true, false, 100, 2100, 900, 2200),
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_VIEWER_CONTAINER, true, false, 0, 0, 1080, 2300),
        )
        assertNull(igAdapter.detect(nodes, screenW, screenH, "457.0.0.55.73", 1_000L))
    }

    @Test
    fun instagramHomeFeedWithOffscreenClipsContainerIsPermitted() {
        val nodes = listOf(
            UiNodeSnapshot(InstagramViewerAdapter.ID_FEED_TAB, true, true, 66, 2300, 255, 2440),
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_TAB, true, false, 255, 2300, 444, 2440),
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_VIEWER_CONTAINER, true, false, 0, 0, 1080, 2339),
        )
        assertNull(igAdapter.detect(nodes, screenW, screenH, "457.0.0.55.73", 1_000L))
    }

    @Test
    fun instagramReelsTabDetectsViewer() {
        val nodes = listOf(
            UiNodeSnapshot(InstagramViewerAdapter.ID_FEED_TAB, true, false, 66, 2300, 255, 2440),
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_TAB, true, true, 255, 2300, 444, 2440),
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_VIEWER_CONTAINER, true, false, 0, 0, 1080, 2185),
        )
        val detected = igAdapter.detect(nodes, screenW, screenH, "457.0.0.55.73", 2_000L)
        assertNotNull(detected)
        assertEquals("instagram_reels_tab", detected?.viewerId)
    }

    @Test
    fun instagramDmOrProfileReelDetectsViewer() {
        val nodes = listOf(
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_VIEWER_ACTION_BAR, true, false, 0, 80, 1080, 200),
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_VIEWER_CONTAINER, true, false, 0, 0, 1080, 2339),
        )
        val detected = igAdapter.detect(nodes, screenW, screenH, "457.0.0.55.73", 2_000L)
        assertNotNull(detected)
        assertEquals("instagram_reels_viewer", detected?.viewerId)
    }

    @Test
    fun instagramFullscreenReelFromDmOrHomeWithBackgroundBackstackStillDetectsViewer() {
        val nodes = listOf(
            UiNodeSnapshot(InstagramViewerAdapter.ID_FEED_TAB, true, true, 66, 2300, 255, 2440),
            UiNodeSnapshot("com.instagram.android:id/direct_thread_header", true, false, 0, 80, 1080, 200),
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_VIEWER_ACTION_BAR, true, false, 0, 80, 1080, 200),
            UiNodeSnapshot(InstagramViewerAdapter.ID_CLIPS_VIEWER_CONTAINER, true, false, 0, 0, 1080, 2339),
        )
        val detected = igAdapter.detect(nodes, screenW, screenH, "457.0.0.55.73", 2_500L)
        assertNotNull(detected)
        assertEquals("instagram_reels_viewer", detected?.viewerId)
    }

    @Test
    fun youtubeShortsWithDockedMiniplayerStillDetectsShorts() {
        val nodes = listOf(
            UiNodeSnapshot("com.google.android.youtube:id/watch_player", true, false, 600, 2050, 1060, 2280),
            UiNodeSnapshot("com.google.android.youtube:id/reel_watch_fragment_root", true, false, 0, 0, 1080, 2328),
        )
        val detected = ytAdapter.detect(nodes, screenW, screenH, "21.47.483", 3_500L)
        assertNotNull(detected)
        assertEquals("youtube_shorts_viewer", detected?.viewerId)
    }

    @Test
    fun youtubeNormalWatchPlayerIsPermitted() {
        val nodes = listOf(
            UiNodeSnapshot("com.google.android.youtube:id/watch_player", true, false, 0, 100, 1080, 720),
            UiNodeSnapshot("com.google.android.youtube:id/watch_while_time_bar_view", true, false, 0, 700, 1080, 730),
        )
        assertNull(ytAdapter.detect(nodes, screenW, screenH, "21.47.483", 3_000L))
    }

    @Test
    fun youtubeShortsPlayerDetectsViewer() {
        val nodes = listOf(
            UiNodeSnapshot("com.google.android.youtube:id/reel_watch_fragment_root", true, false, 0, 0, 1080, 2328),
            UiNodeSnapshot("com.google.android.youtube:id/reel_watch_player", true, false, 0, 0, 1080, 2328),
        )
        val detected = ytAdapter.detect(nodes, screenW, screenH, "21.47.483", 3_000L)
        assertNotNull(detected)
        assertEquals("youtube_shorts_viewer", detected?.viewerId)
    }

    @Test
    fun facebookReelsAdapterBlocksFullscreenAndPermitsComposer() {
        val reelsNodes = listOf(
            UiNodeSnapshot("com.facebook.katana:id/fb_reels_viewer_container", true, false, 0, 0, 1080, 2300),
        )
        val detected = fbAdapter.detect(reelsNodes, screenW, screenH, null, 4_000L)
        assertNotNull(detected)
        assertEquals("facebook_reels_viewer", detected?.viewerId)

        val composerNodes = reelsNodes + listOf(
            UiNodeSnapshot("com.facebook.katana:id/composer_status_text", true, false, 50, 400, 900, 600),
        )
        assertNull(fbAdapter.detect(composerNodes, screenW, screenH, null, 4_000L))
    }

    @Test
    fun snapchatSpotlightAdapterBlocksFullscreenAndPermitsChat() {
        val spotlightNodes = listOf(
            UiNodeSnapshot("com.snapchat.android:id/spotlight_player_container", true, false, 0, 0, 1080, 2300),
        )
        val detected = snapAdapter.detect(spotlightNodes, screenW, screenH, null, 5_000L)
        assertNotNull(detected)
        assertEquals("snapchat_spotlight_viewer", detected?.viewerId)

        val chatNodes = spotlightNodes + listOf(
            UiNodeSnapshot("com.snapchat.android:id/chat_input_text_field", true, false, 50, 2100, 900, 2250),
        )
        assertNull(snapAdapter.detect(chatNodes, screenW, screenH, null, 5_000L))
    }
}

