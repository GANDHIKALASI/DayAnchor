package com.dayanchor.app.service.adapters

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ViewerAdaptersTest {

    private val igAdapter = InstagramViewerAdapter()
    private val ytAdapter = YouTubeViewerAdapter()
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
}

