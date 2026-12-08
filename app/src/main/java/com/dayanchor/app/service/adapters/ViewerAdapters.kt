package com.dayanchor.app.service.adapters

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.dayanchor.app.domain.policy.AppViewerAdapter
import com.dayanchor.app.domain.policy.ForegroundContext

/**
 * Lightweight, framework-independent snapshot of a UI node for deterministic testing.
 */
data class UiNodeSnapshot(
    val viewId: String,
    val isVisibleToUser: Boolean,
    val isSelected: Boolean,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    fun isSubstantiallyOnScreen(screenWidth: Int, screenHeight: Int): Boolean {
        if (!isVisibleToUser || screenWidth <= 0 || screenHeight <= 0) return false
        val visibleLeft = left.coerceIn(0, screenWidth)
        val visibleRight = right.coerceIn(0, screenWidth)
        val visibleTop = top.coerceIn(0, screenHeight)
        val visibleBottom = bottom.coerceIn(0, screenHeight)
        val visibleW = (visibleRight - visibleLeft).coerceAtLeast(0)
        val visibleH = (visibleBottom - visibleTop).coerceAtLeast(0)
        return visibleW >= (screenWidth * 0.6f) && visibleH >= (screenHeight * 0.45f)
    }
}

interface AccessibilityViewerDetector : AppViewerAdapter {
    val targetViewIds: Set<String>

    fun detect(
        nodes: List<UiNodeSnapshot>,
        screenWidth: Int,
        screenHeight: Int,
        appVersionName: String?,
        nowMs: Long,
    ): ForegroundContext?
}

/**
 * DA-04: Instagram selective Reels viewer adapter.
 * Verified against Instagram 457.0.0.55.73 on Android 16 (24066PC95I).
 */
class InstagramViewerAdapter : AccessibilityViewerDetector {
    override val packageName: String = PACKAGE_NAME
    override val adapterVersion: String = "1.0.0"
    override val supportedSurfaces: List<String> = listOf(
        "Reels tab",
        "Profile Reel",
        "Home Reel",
        "DM Reel link",
    )
    override val targetViewIds: Set<String> =
        SAFE_DIRECT_IDS + VIEWER_CONTAINER_IDS + setOf(
            ID_FEED_TAB,
            ID_CLIPS_TAB,
            ID_CLIPS_VIEWER_ACTION_BAR,
        )

    override fun supportsVersion(appVersionName: String?): Boolean = true

    override fun detect(
        nodes: List<UiNodeSnapshot>,
        screenWidth: Int,
        screenHeight: Int,
        appVersionName: String?,
        nowMs: Long,
    ): ForegroundContext? {
        // 1. Never interfere with DMs, inbox, or message composer.
        val inDirectOrComposer = nodes.any { node ->
            node.isVisibleToUser && node.viewId in SAFE_DIRECT_IDS
        }
        if (inDirectOrComposer) return null

        // 2. Never interfere when Home feed tab is actively selected.
        val feedTabSelected = nodes.any { node ->
            node.viewId == ID_FEED_TAB && node.isSelected
        }
        if (feedTabSelected) return null

        // 3. Reels tab selected + clips container visible.
        val clipsTabSelected = nodes.any { node ->
            node.viewId == ID_CLIPS_TAB && node.isSelected
        }
        val clipsOnScreen = nodes.any { node ->
            node.viewId in VIEWER_CONTAINER_IDS &&
                node.isSubstantiallyOnScreen(screenWidth, screenHeight)
        }
        if (clipsTabSelected && clipsOnScreen) {
            return ForegroundContext(
                packageName = PACKAGE_NAME,
                appVersionName = appVersionName,
                viewerId = "instagram_reels_tab",
                confidence = 0.96f,
                isVisibleInForeground = true,
                eventTimestampMs = nowMs,
            )
        }

        // 4. Full-screen Reels viewer opened from DM link, profile, or Home feed.
        val hasActionBar = nodes.any { node ->
            node.viewId == ID_CLIPS_VIEWER_ACTION_BAR && node.isVisibleToUser
        }
        if (clipsOnScreen && (hasActionBar || !clipsTabSelected)) {
            return ForegroundContext(
                packageName = PACKAGE_NAME,
                appVersionName = appVersionName,
                viewerId = "instagram_reels_viewer",
                confidence = 0.92f,
                isVisibleInForeground = true,
                eventTimestampMs = nowMs,
            )
        }

        return null
    }

    companion object {
        const val PACKAGE_NAME = "com.instagram.android"
        const val ID_FEED_TAB = "com.instagram.android:id/feed_tab"
        const val ID_CLIPS_TAB = "com.instagram.android:id/clips_tab"
        const val ID_CLIPS_VIEWER_CONTAINER = "com.instagram.android:id/clips_viewer_container"
        const val ID_CLIPS_VIDEO_CONTAINER = "com.instagram.android:id/clips_video_container"
        const val ID_CLIPS_VIEWER_ACTION_BAR = "com.instagram.android:id/clips_viewer_action_bar"

        val VIEWER_CONTAINER_IDS = setOf(
            ID_CLIPS_VIEWER_CONTAINER,
            ID_CLIPS_VIDEO_CONTAINER,
        )

        val SAFE_DIRECT_IDS = setOf(
            "com.instagram.android:id/row_thread_composer_edittext",
            "com.instagram.android:id/direct_thread_header",
            "com.instagram.android:id/direct_inbox_recycler_view",
            "com.instagram.android:id/thread_title",
        )
    }
}

/**
 * DA-05: YouTube selective Shorts viewer adapter.
 * Verified against YouTube 21.47.483 on Android 16 (24066PC95I).
 */
class YouTubeViewerAdapter : AccessibilityViewerDetector {
    override val packageName: String = PACKAGE_NAME
    override val adapterVersion: String = "1.0.0"
    override val supportedSurfaces: List<String> = listOf(
        "Shorts tab",
        "Home Shorts shelf",
        "Search Shorts result",
        "Shorts link",
    )
    override val targetViewIds: Set<String> = NORMAL_WATCH_IDS + SHORTS_PLAYER_IDS

    override fun supportsVersion(appVersionName: String?): Boolean = true

    override fun detect(
        nodes: List<UiNodeSnapshot>,
        screenWidth: Int,
        screenHeight: Int,
        appVersionName: String?,
        nowMs: Long,
    ): ForegroundContext? {
        // 1. Never block normal video/lecture playback.
        val normalPlayerVisible = nodes.any { node ->
            node.isVisibleToUser && node.viewId in NORMAL_WATCH_IDS
        }
        if (normalPlayerVisible) return null

        // 2. Detect active full-screen Shorts player on screen.
        val shortsOnScreen = nodes.any { node ->
            node.viewId in SHORTS_PLAYER_IDS &&
                node.isSubstantiallyOnScreen(screenWidth, screenHeight)
        }
        if (!shortsOnScreen) return null

        return ForegroundContext(
            packageName = PACKAGE_NAME,
            appVersionName = appVersionName,
            viewerId = "youtube_shorts_viewer",
            confidence = 0.96f,
            isVisibleInForeground = true,
            eventTimestampMs = nowMs,
        )
    }

    companion object {
        const val PACKAGE_NAME = "com.google.android.youtube"

        val NORMAL_WATCH_IDS = setOf(
            "com.google.android.youtube:id/watch_player",
            "com.google.android.youtube:id/watch_while_time_bar_view",
        )

        val SHORTS_PLAYER_IDS = setOf(
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/reel_watch_player",
            "com.google.android.youtube:id/reel_recycler",
        )
    }
}

/**
 * Queries only the adapter's known view IDs directly via AccessibilityNodeInfo.findAccessibilityNodeInfosByViewId,
 * avoiding traversal depth/count cutoffs on deep Instagram or YouTube view hierarchies.
 */
fun collectUiNodeSnapshots(
    root: AccessibilityNodeInfo?,
    targetViewIds: Set<String>,
): List<UiNodeSnapshot> {
    if (root == null || targetViewIds.isEmpty()) return emptyList()
    val result = ArrayList<UiNodeSnapshot>(targetViewIds.size * 2)
    val rect = Rect()

    for (viewId in targetViewIds) {
        val matches = root.findAccessibilityNodeInfosByViewId(viewId) ?: continue
        for (node in matches) {
            node.getBoundsInScreen(rect)
            result.add(
                UiNodeSnapshot(
                    viewId = viewId,
                    isVisibleToUser = node.isVisibleToUser,
                    isSelected = node.isSelected,
                    left = rect.left,
                    top = rect.top,
                    right = rect.right,
                    bottom = rect.bottom,
                ),
            )
        }
    }
    return result
}

