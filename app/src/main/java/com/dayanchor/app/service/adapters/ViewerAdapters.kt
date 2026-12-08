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
        // 1. Check if Reels tab is actively selected with the clips container on screen.
        val clipsTabSelected = nodes.any { node ->
            node.viewId == ID_CLIPS_TAB && node.isSelected
        }
        val clipsOnScreen = nodes.any { node ->
            node.viewId in VIEWER_CONTAINER_IDS &&
                node.isSubstantiallyOnScreen(screenWidth, screenHeight)
        }
        val hasActionBar = nodes.any { node ->
            node.viewId == ID_CLIPS_VIEWER_ACTION_BAR && node.isVisibleToUser
        }
        val inDirectOrComposer = nodes.any { node ->
            node.isVisibleToUser && node.viewId in SAFE_DIRECT_IDS
        }
        val feedTabSelected = nodes.any { node ->
            node.viewId == ID_FEED_TAB && node.isSelected
        }

        // Full-screen Reels viewer opened from DM link, Home feed, or Profile
        // (background feed_tab or direct_thread_header can remain attached in backstack).
        if (clipsOnScreen && hasActionBar) {
            return ForegroundContext(
                packageName = PACKAGE_NAME,
                appVersionName = appVersionName,
                viewerId = if (clipsTabSelected) "instagram_reels_tab" else "instagram_reels_viewer",
                confidence = 0.94f,
                isVisibleInForeground = true,
                eventTimestampMs = nowMs,
            )
        }

        // Never interfere with DMs, inbox, or message composer when not in full-screen Reels viewer.
        if (inDirectOrComposer) return null

        // Never interfere when Home feed tab is actively selected without full-screen Reels action bar.
        if (feedTabSelected) return null

        // Reels tab selected + clips container visible.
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

        // Fallback full-screen Reels viewer when neither Home feed nor DM composer is active.
        if (clipsOnScreen && !clipsTabSelected) {
            return ForegroundContext(
                packageName = PACKAGE_NAME,
                appVersionName = appVersionName,
                viewerId = "instagram_reels_viewer",
                confidence = 0.90f,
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
        // 1. Detect active full-screen Shorts player on screen.
        val shortsOnScreen = nodes.any { node ->
            node.viewId in SHORTS_PLAYER_IDS &&
                node.isSubstantiallyOnScreen(screenWidth, screenHeight)
        }
        if (!shortsOnScreen) return null

        // 2. Never block normal full/landscape/inline video playback (ignore small docked miniplayer).
        val normalPlayerSubstantial = nodes.any { node ->
            node.isVisibleToUser &&
                node.viewId in NORMAL_WATCH_IDS &&
                (screenWidth <= 0 || screenHeight <= 0 ||
                    ((node.right - node.left) >= screenWidth * 0.5f &&
                        (node.bottom - node.top) >= screenHeight * 0.22f))
        }
        if (normalPlayerSubstantial) return null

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
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/shorts_video_player_container",
        )
    }
}

/**
 * DA-09 (B04): Facebook Reels full-screen viewer adapter.
 * Experimental: pending real-device verification on a handset with com.facebook.katana installed.
 */
class FacebookReelsAdapter : AccessibilityViewerDetector {
    override val packageName: String = PACKAGE_NAME
    override val adapterVersion: String = "0.1.0-experimental"
    override val supportedSurfaces: List<String> = listOf("Full-screen Reels viewer (experimental)")
    override val targetViewIds: Set<String> = REELS_PLAYER_IDS + SAFE_NAVIGATION_IDS

    override fun supportsVersion(appVersionName: String?): Boolean = false

    override fun detect(
        nodes: List<UiNodeSnapshot>,
        screenWidth: Int,
        screenHeight: Int,
        appVersionName: String?,
        nowMs: Long,
    ): ForegroundContext? {
        val inSafeSurface = nodes.any { node ->
            node.isVisibleToUser && node.viewId in SAFE_NAVIGATION_IDS
        }
        if (inSafeSurface) return null

        val reelsOnScreen = nodes.any { node ->
            node.viewId in REELS_PLAYER_IDS &&
                node.isSubstantiallyOnScreen(screenWidth, screenHeight)
        }
        if (!reelsOnScreen) return null

        return ForegroundContext(
            packageName = PACKAGE_NAME,
            appVersionName = appVersionName,
            viewerId = "facebook_reels_viewer",
            confidence = 0.88f,
            isVisibleInForeground = true,
            eventTimestampMs = nowMs,
        )
    }

    companion object {
        const val PACKAGE_NAME = "com.facebook.katana"

        val SAFE_NAVIGATION_IDS = setOf(
            "com.facebook.katana:id/composer_status_text",
            "com.facebook.katana:id/search_edit_text",
        )

        val REELS_PLAYER_IDS = setOf(
            "com.facebook.katana:id/fb_reels_viewer_container",
            "com.facebook.katana:id/reels_viewer_root",
        )
    }
}

/**
 * DA-09 (B04): Snapchat Spotlight full-screen viewer adapter.
 * Experimental: pending real-device verification on a handset with com.snapchat.android installed.
 */
class SnapchatSpotlightAdapter : AccessibilityViewerDetector {
    override val packageName: String = PACKAGE_NAME
    override val adapterVersion: String = "0.1.0-experimental"
    override val supportedSurfaces: List<String> = listOf("Full-screen Spotlight viewer (experimental)")
    override val targetViewIds: Set<String> = SPOTLIGHT_PLAYER_IDS + SAFE_CHAT_IDS

    override fun supportsVersion(appVersionName: String?): Boolean = false

    override fun detect(
        nodes: List<UiNodeSnapshot>,
        screenWidth: Int,
        screenHeight: Int,
        appVersionName: String?,
        nowMs: Long,
    ): ForegroundContext? {
        val inSafeChatOrCamera = nodes.any { node ->
            node.isVisibleToUser && node.viewId in SAFE_CHAT_IDS
        }
        if (inSafeChatOrCamera) return null

        val spotlightOnScreen = nodes.any { node ->
            node.viewId in SPOTLIGHT_PLAYER_IDS &&
                node.isSubstantiallyOnScreen(screenWidth, screenHeight)
        }
        if (!spotlightOnScreen) return null

        return ForegroundContext(
            packageName = PACKAGE_NAME,
            appVersionName = appVersionName,
            viewerId = "snapchat_spotlight_viewer",
            confidence = 0.88f,
            isVisibleInForeground = true,
            eventTimestampMs = nowMs,
        )
    }

    companion object {
        const val PACKAGE_NAME = "com.snapchat.android"

        val SAFE_CHAT_IDS = setOf(
            "com.snapchat.android:id/chat_input_text_field",
            "com.snapchat.android:id/camera_capture_button",
        )

        val SPOTLIGHT_PLAYER_IDS = setOf(
            "com.snapchat.android:id/spotlight_feed_container",
            "com.snapchat.android:id/spotlight_player_container",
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

