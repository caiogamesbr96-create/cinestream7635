package com.example.ui.util

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.DeviceInterfaceMode
import com.example.data.model.PlayerAdvancedSettings
import com.example.data.model.TvUiZoomLevel
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicLong

/**
 * Ambient flag telling composables whether Smart TV (D-Pad Remote Control) UX is active.
 */
val LocalIsTvMode = compositionLocalOf { false }

/**
 * Ambient flag telling composables whether Ultra-Lite Low-RAM TV Box optimizations are active
 * (zero blur/shadows/animations, solid dark colors, `/small/` / `/w300/` posters, 12-item row cap).
 */
val LocalIsTvLiteMode = compositionLocalOf { false }

/**
 * Ambient TV zoom level (70% | 80% | 90% | 100%) applied globally in TV mode.
 */
val LocalTvUiZoom = compositionLocalOf { TvUiZoomLevel.ZOOM_80 }

/**
 * Ambient spatial navigation layer key (`"main"`, `"detail"`, `"modal"`).
 */
val LocalTvLayerKey = compositionLocalOf { "main" }

/**
 * Ambient default spatial focus group (`CONTENT` on main screen, `MODAL` in overlays/dialogs).
 */
val LocalTvDefaultFocusGroup = compositionLocalOf { TvFocusGroup.CONTENT }

private val tvNodeIdCounter = AtomicLong(1L)

/**
 * Automatically detects whether the current device is an Android TV / Google TV / TV Box
 * via [UiModeManager.getCurrentModeType] == [Configuration.UI_MODE_TYPE_TELEVISION].
 */
fun detectIsAndroidTv(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    return uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
}

/**
 * Resolves the active interface mode from user preference + hardware detection.
 */
fun resolveIsTvMode(preference: DeviceInterfaceMode, isHardwareTv: Boolean): Boolean =
    when (preference) {
        DeviceInterfaceMode.AUTO -> isHardwareTv
        DeviceInterfaceMode.MOBILE -> false
        DeviceInterfaceMode.TV -> true
    }

/**
 * Resolves whether TV Box Low-RAM Ultra-Lite mode should be active (ON by default on TV).
 */
fun resolveIsTvLiteMode(settings: PlayerAdvancedSettings, isTvMode: Boolean): Boolean =
    settings.effectiveLiteMode(isTvMode)

/**
 * Blocks D-Pad / keyboard focus on an inactive underlying layer whenever a Details screen,
 * Dedicated Sources screen, Video Player, Player internal sheet, or Modal is open above it.
 */
fun Modifier.tvFocusTrap(isBlocked: Boolean): Modifier =
    this.focusProperties { canFocus = !isBlocked }

/**
 * Creates a [FocusRequester] that automatically grabs D-Pad focus after [delayMs] (default 100ms)
 * whenever [triggerKey] changes and TV mode is active (while [enabled] is true).
 */
@Composable
fun rememberTvAutoFocus(
    triggerKey: Any?,
    enabled: Boolean = true,
    delayMs: Long = 100L,
): FocusRequester {
    val isTvMode = LocalIsTvMode.current
    val requester = remember { FocusRequester() }
    LaunchedEffect(isTvMode, enabled, triggerKey) {
        if (isTvMode && enabled) {
            delay(delayMs)
            runCatching { requester.requestFocus() }
        }
    }
    return requester
}

/**
 * Adds a Stremio TV focus border + spatial navigation registration + automatic `bringIntoView()`
 * whenever D-Pad focus lands on an element in TV mode.
 *
 * When [LocalIsTvLiteMode] is active (default on Android TV / TV Box), GPU shadows, translucent
 * overlays, and scale zoom animations are completely bypassed and replaced with a single crisp
 * `2.dp` solid border so 1GB/2GB TV Boxes stay 100% fluid with zero memory/frame drops.
 *
 * On touch phones when both TV mode and Lite mode are false, this is a zero-cost no-op.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(10.dp),
    focusColor: Color? = null,
    focusedScale: Float = 1.05f,
    borderWidth: Dp = 2.dp,
    filledGlow: Boolean = false,
    forceHighlight: Boolean = false,
    focusGroup: TvFocusGroup? = null,
    layerKey: String? = null,
    isPreferredEntry: Boolean = false,
    onOkAction: (() -> Unit)? = null,
): Modifier = composed {
    val isTvMode = LocalIsTvMode.current || forceHighlight
    if (!isTvMode) return@composed this

    val resolvedFocusGroup = focusGroup ?: LocalTvDefaultFocusGroup.current
    val resolvedLayerKey = layerKey ?: LocalTvLayerKey.current
    val isLiteMode = LocalIsTvLiteMode.current
    val ringColor = focusColor ?: MaterialTheme.colorScheme.primary
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val spatialNavigator = LocalTvSpatialNavigator.current
    val spatialRequester = remember { FocusRequester() }
    val nodeId = remember { "tv_node_${tvNodeIdCounter.getAndIncrement()}" }
    var isFocused by remember { mutableStateOf(false) }
    var lastBounds by remember { mutableStateOf<Rect?>(null) }
    val currentOnOk by rememberUpdatedState(onOkAction)

    DisposableEffect(spatialNavigator, nodeId) {
        onDispose {
            spatialNavigator?.unregister(nodeId)
        }
    }

    LaunchedEffect(spatialNavigator, nodeId, resolvedFocusGroup, resolvedLayerKey, isPreferredEntry) {
        val b = lastBounds ?: return@LaunchedEffect
        spatialNavigator?.registerOrUpdate(
            TvSpatialNode(
                id = nodeId,
                group = resolvedFocusGroup,
                layerKey = resolvedLayerKey,
                bounds = b,
                focusRequester = spatialRequester,
                isPreferredEntry = isPreferredEntry,
                onOkAction = { currentOnOk?.invoke() },
            )
        )
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            spatialNavigator?.onFocused(nodeId)
            bringIntoViewRequester.bringIntoView()
        }
    }

    val scaleModifier = if (isLiteMode || !isFocused) {
        Modifier
    } else {
        val scale by animateFloatAsState(
            targetValue = focusedScale,
            animationSpec = tween(durationMillis = 80),
            label = "tv_focus_scale",
        )
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }

    val borderModifier = if (!isFocused) {
        Modifier
    } else if (isLiteMode) {
        // Ultra-Lite: single solid 2dp high-contrast border, zero alpha overdraw / zero blur
        Modifier.border(
            width = 2.dp,
            color = ringColor,
            shape = shape,
        )
    } else {
        Modifier
            .then(
                if (filledGlow) {
                    Modifier.background(ringColor.copy(alpha = 0.28f), shape)
                } else {
                    Modifier
                }
            )
            .border(
                width = borderWidth + 2.dp,
                color = ringColor.copy(alpha = 0.30f),
                shape = shape,
            )
            .border(
                width = borderWidth,
                color = ringColor,
                shape = shape,
            )
            .border(
                width = 1.2.dp,
                color = Color.White.copy(alpha = 0.92f),
                shape = shape,
            )
    }

    this
        .focusRequester(spatialRequester)
        .onGloballyPositioned { coords ->
            if (coords.isAttached && spatialNavigator != null) {
                val rect = coords.boundsInWindow()
                if (rect.width > 1f && rect.height > 1f) {
                    lastBounds = rect
                    spatialNavigator.registerOrUpdate(
                        TvSpatialNode(
                            id = nodeId,
                            group = resolvedFocusGroup,
                            layerKey = resolvedLayerKey,
                            bounds = rect,
                            focusRequester = spatialRequester,
                            isPreferredEntry = isPreferredEntry,
                            onOkAction = { currentOnOk?.invoke() },
                        )
                    )
                }
            }
        }
        .bringIntoViewRequester(bringIntoViewRequester)
        .zIndex(if (isFocused) 8f else 0f)
        .then(scaleModifier)
        .then(borderModifier)
        .onFocusChanged { focusState ->
            isFocused = focusState.isFocused || focusState.hasFocus
        }
}
