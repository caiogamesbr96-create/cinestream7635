package com.example.ui.util

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class TvFocusGroup {
    SIDEBAR,
    CONTENT,
    MODAL,
}

data class TvSpatialNode(
    val id: String,
    val group: TvFocusGroup,
    val layerKey: String,
    val bounds: Rect,
    val focusRequester: FocusRequester,
    val isPreferredEntry: Boolean = false,
    val onOkAction: (() -> Unit)? = null,
)

/**
 * Stremio Android TV-inspired geometric D-Pad Spatial Navigation Engine.
 *
 * Tracks visible focusable elements by their window bounds (Rect), resolves directional
 * neighbors on UP / DOWN / LEFT / RIGHT, opens the Sidebar when pressing LEFT on the
 * leftmost content item, returns to main content when pressing RIGHT from the Sidebar,
 * ensures initial focus lands on the first visible item after 100ms, and dispatches
 * direct click execution on OK / DPAD_CENTER / ENTER / SPACE.
 */
class TvSpatialNavigator {
    private val nodes = HashMap<String, TvSpatialNode>(64)
    private var currentFocusedId: String? = null
    private var lastContentFocusedId: String? = null
    private var lastContentFocusRequester: FocusRequester? = null

    fun registerOrUpdate(node: TvSpatialNode) {
        nodes[node.id] = node
        if (currentFocusedId == node.id && node.group == TvFocusGroup.CONTENT) {
            lastContentFocusedId = node.id
            lastContentFocusRequester = node.focusRequester
        }
    }

    fun unregister(id: String) {
        nodes.remove(id)
        if (currentFocusedId == id) {
            currentFocusedId = null
        }
        if (lastContentFocusedId == id) {
            lastContentFocusedId = null
        }
    }

    fun onFocused(id: String) {
        currentFocusedId = id
        val node = nodes[id] ?: return
        if (node.group == TvFocusGroup.CONTENT) {
            lastContentFocusedId = id
            lastContentFocusRequester = node.focusRequester
        }
    }

    fun hasActiveFocus(): Boolean {
        val id = currentFocusedId ?: return false
        val node = nodes[id] ?: return false
        return node.bounds.width > 1f && node.bounds.height > 1f
    }

    fun ensureInitialFocus(layerKey: String = "main"): Boolean {
        if (hasActiveFocus()) {
            val active = nodes[currentFocusedId]
            if (active != null && active.layerKey == layerKey) {
                return true
            }
        }
        val visible = nodes.values.filter {
            it.layerKey == layerKey && it.bounds.width > 1f && it.bounds.height > 1f
        }
        if (visible.isEmpty()) return false

        val preferred = visible.firstOrNull { it.group != TvFocusGroup.SIDEBAR && it.isPreferredEntry }
            ?: visible
                .filter { it.group == TvFocusGroup.CONTENT || it.group == TvFocusGroup.MODAL }
                .minWithOrNull(compareBy<TvSpatialNode> { it.bounds.top }.thenBy { it.bounds.left })
            ?: visible.minWithOrNull(compareBy<TvSpatialNode> { it.bounds.top }.thenBy { it.bounds.left })

        return if (preferred != null) {
            runCatching { preferred.focusRequester.requestFocus() }.isSuccess
        } else {
            false
        }
    }

    fun requestSidebarFocus(layerKey: String = "main"): Boolean {
        val sidebarNodes = nodes.values.filter {
            it.layerKey == layerKey &&
                it.group == TvFocusGroup.SIDEBAR &&
                it.bounds.width > 1f &&
                it.bounds.height > 1f
        }
        if (sidebarNodes.isEmpty()) return false
        val target = sidebarNodes.firstOrNull { it.isPreferredEntry }
            ?: sidebarNodes.minByOrNull { it.bounds.top }
            ?: return false
        return runCatching { target.focusRequester.requestFocus() }.isSuccess
    }

    fun requestContentFocus(layerKey: String = "main"): Boolean {
        val saved = lastContentFocusedId?.let { nodes[it] }
        if (saved != null && saved.layerKey == layerKey && saved.bounds.width > 1f) {
            if (runCatching { saved.focusRequester.requestFocus() }.isSuccess) {
                return true
            }
        }
        lastContentFocusRequester?.let { req ->
            if (runCatching { req.requestFocus() }.isSuccess) {
                return true
            }
        }
        val fallback = nodes.values
            .filter {
                it.layerKey == layerKey &&
                    it.group == TvFocusGroup.CONTENT &&
                    it.bounds.width > 1f &&
                    it.bounds.height > 1f
            }
            .minWithOrNull(compareBy<TvSpatialNode> { it.bounds.top }.thenBy { it.bounds.left })
            ?: return false
        return runCatching { fallback.focusRequester.requestFocus() }.isSuccess
    }

    fun triggerFocusedOk(): Boolean {
        val id = currentFocusedId ?: return false
        val node = nodes[id] ?: return false
        val action = node.onOkAction ?: return false
        action.invoke()
        return true
    }

    fun moveSpatial(direction: FocusDirection, layerKey: String = "main"): Boolean {
        val current = currentFocusedId?.let { nodes[it] }
        if (current == null || current.layerKey != layerKey || current.bounds.width <= 1f) {
            return ensureInitialFocus(layerKey)
        }

        // Stremio TV sidebar boundary transitions
        if (current.group == TvFocusGroup.SIDEBAR) {
            if (direction == FocusDirection.Right) {
                return requestContentFocus(layerKey)
            }
            val sidebarPeers = nodes.values.filter {
                it.id != current.id &&
                    it.layerKey == layerKey &&
                    it.group == TvFocusGroup.SIDEBAR &&
                    it.bounds.width > 1f &&
                    it.bounds.height > 1f
            }
            val nextSidebar = findNearestCandidate(current.bounds, sidebarPeers, direction)
            if (nextSidebar != null) {
                return runCatching { nextSidebar.focusRequester.requestFocus() }.isSuccess
            }
            return true // keep focus cleanly inside sidebar at top/bottom/left edge
        }

        val sameGroupPeers = nodes.values.filter {
            it.id != current.id &&
                it.layerKey == layerKey &&
                it.group == current.group &&
                it.bounds.width > 1f &&
                it.bounds.height > 1f
        }

        val bestMatch = findNearestCandidate(current.bounds, sameGroupPeers, direction)
        if (bestMatch != null) {
            return runCatching { bestMatch.focusRequester.requestFocus() }.isSuccess
        }

        // If user pressed LEFT on the leftmost visible CONTENT item, open & focus Sidebar!
        if (current.group == TvFocusGroup.CONTENT && direction == FocusDirection.Left) {
            if (requestSidebarFocus(layerKey)) {
                return true
            }
        }

        // Return false to allow Compose FocusManager fallback for offscreen LazyRow/LazyColumn scroll
        return false
    }

    companion object {
        internal fun findNearestCandidate(
            origin: Rect,
            candidates: List<TvSpatialNode>,
            direction: FocusDirection,
        ): TvSpatialNode? {
            if (candidates.isEmpty()) return null
            val ox = origin.center.x
            val oy = origin.center.y
            val maxSameRowTolerance = max(origin.height * 0.90f, 36f)

            val directional = candidates.filter { node ->
                val b = node.bounds
                val cx = b.center.x
                val cy = b.center.y
                when (direction) {
                    FocusDirection.Left -> cx < ox - 6f &&
                        (overlapLength(origin.top, origin.bottom, b.top, b.bottom) > 4f ||
                            abs(cy - oy) <= maxSameRowTolerance)
                    FocusDirection.Right -> cx > ox + 6f &&
                        (overlapLength(origin.top, origin.bottom, b.top, b.bottom) > 4f ||
                            abs(cy - oy) <= maxSameRowTolerance)
                    FocusDirection.Up -> cy < oy - 6f
                    FocusDirection.Down -> cy > oy + 6f
                    else -> false
                }
            }

            if (directional.isEmpty()) return null

            return directional.minByOrNull { node ->
                val b = node.bounds
                val cx = b.center.x
                val cy = b.center.y
                when (direction) {
                    FocusDirection.Left, FocusDirection.Right -> {
                        val primary = abs(cx - ox)
                        val overlap = overlapLength(origin.top, origin.bottom, b.top, b.bottom)
                        val ortho = abs(cy - oy)
                        primary + ortho * 2.5f - (if (overlap > 8f) 180f else 0f)
                    }
                    FocusDirection.Up, FocusDirection.Down -> {
                        val primary = abs(cy - oy)
                        val overlap = overlapLength(origin.left, origin.right, b.left, b.right)
                        val ortho = abs(cx - ox)
                        primary * 1.4f + ortho * 1.6f - (if (overlap > 8f) 240f else 0f)
                    }
                    else -> Float.MAX_VALUE
                }
            }
        }

        private fun overlapLength(aStart: Float, aEnd: Float, bStart: Float, bEnd: Float): Float {
            return max(0f, min(aEnd, bEnd) - max(aStart, bStart))
        }
    }
}

val LocalTvSpatialNavigator = compositionLocalOf<TvSpatialNavigator?> { null }

/**
 * Rewrites high-resolution poster/backdrop URLs (Metahub, Cinemeta, TMDB) to compact low-RAM
 * sizes (`/small/` or `/w300/`) when TV Box Ultra-Lite mode is active.
 */
fun optimizeImageUrlForLite(
    url: String?,
    isLiteMode: Boolean,
    isBackdrop: Boolean = false,
): String? {
    if (!isLiteMode || url.isNullOrBlank()) return url
    val trimmed = url.trim()
    if (trimmed.contains("image.tmdb.org/t/p/", ignoreCase = true)) {
        val targetSegment = if (isBackdrop) "/t/p/w500/" else "/t/p/w300/"
        return trimmed.replace(
            Regex("/t/p/(?:original|large|w1280|w780|w500|w342)/", RegexOption.IGNORE_CASE),
            targetSegment,
        )
    }
    return trimmed
        .replace("/poster/large/", "/poster/small/", ignoreCase = true)
        .replace("/poster/medium/", "/poster/small/", ignoreCase = true)
        .replace("/poster/original/", "/poster/small/", ignoreCase = true)
        .replace("/background/large/", "/background/small/", ignoreCase = true)
        .replace("/background/original/", "/background/small/", ignoreCase = true)
        .replace("/large/", "/small/", ignoreCase = true)
        .replace("/original/", "/small/", ignoreCase = true)
}
