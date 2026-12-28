package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.P2pBufferState
import com.example.data.model.P2pPhase
import com.example.data.model.ResolvedStream
import com.example.data.model.StreamKind
import com.example.data.model.SubtitleTrack
import com.example.data.model.VideoAspectRatio
import com.example.data.model.VideoEpisode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate400
import com.example.ui.theme.SoftWhite
import com.example.ui.util.findActivity
import com.example.ui.util.tvFocusTrap
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.ui.CaptionStyleCompat
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.example.data.model.PlayerAdvancedSettings
import com.example.data.model.StreamsUiState
import com.example.data.model.SubtitleBgPref
import com.example.data.model.SubtitlesUiState
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.tvFocusHighlight

private const val SEEK_STEP_MS = 10_000L
private const val SKIP_INTRO_START_MS = 15_000L
private const val SKIP_INTRO_END_MS = 150_000L
private const val SKIP_INTRO_DELTA_MS = 85_000L
private const val NEXT_EPISODE_WINDOW_MS = 60_000L
private const val UNLOCK_DOUBLE_TAP_WINDOW_MS = 450L

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerOverlay(
    stream: ResolvedStream,
    mediaTitle: String,
    subtitleTrack: SubtitleTrack? = null,
    streamsState: StreamsUiState = StreamsUiState.Idle,
    subtitlesState: SubtitlesUiState = SubtitlesUiState.Idle,
    advancedSettings: PlayerAdvancedSettings = PlayerAdvancedSettings(),
    nextEpisode: VideoEpisode? = null,
    onNextEpisode: (() -> Unit)? = null,
    p2pState: P2pBufferState? = null,
    onRetryP2p: (() -> Unit)? = null,
    initialSeekMs: Long = 0L,
    isMinimized: Boolean = false,
    suppressMiniPlayer: Boolean = false,
    isInPipMode: Boolean = false,
    onToggleMinimize: () -> Unit = {},
    onSwitchStream: (ResolvedStream, currentPosMs: Long) -> Unit = { _, _ -> },
    onSwitchSubtitle: (SubtitleTrack?, currentPosMs: Long) -> Unit = { _, _ -> },
    onStepSubtitleSize: (Int) -> Unit = {},
    onDownloadStream: (ResolvedStream) -> Unit = {},
    onProgressUpdate: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onPlayingStateChanged: (Boolean) -> Unit = {},
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val closeSafely = {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onClose()
    }

    // Back closes player when fullscreen; when minimized, do NOT intercept Back
    if (!isMinimized && !isInPipMode) {
        BackHandler(onBack = closeSafely)
    }

    // Keep screen always on when setting enabled; restore orientation & brightness on dispose
    DisposableEffect(activity, advancedSettings.keepScreenOn) {
        val window = activity?.window
        if (advancedSettings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = lp
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            onPlayingStateChanged(false)
        }
    }

    val effectiveStreamUrl = if (p2pState != null) {
        p2pState.streamUrl.orEmpty()
    } else {
        stream.url.orEmpty()
    }

    if (p2pState != null && effectiveStreamUrl.isBlank()) {
        P2pBufferingOverlay(
            mediaTitle = mediaTitle,
            stream = stream,
            p2pState = p2pState,
            onRetry = onRetryP2p,
            onClose = closeSafely,
        )
        return
    }

    ActiveExoPlayerContent(
        stream = stream,
        streamUrl = effectiveStreamUrl,
        mediaTitle = mediaTitle,
        subtitleTrack = subtitleTrack,
        streamsState = streamsState,
        subtitlesState = subtitlesState,
        advancedSettings = advancedSettings,
        nextEpisode = nextEpisode,
        onNextEpisode = onNextEpisode,
        p2pState = p2pState,
        onRetryP2p = onRetryP2p,
        initialSeekMs = initialSeekMs,
        isMinimized = isMinimized,
        suppressMiniPlayer = suppressMiniPlayer,
        isInPipMode = isInPipMode,
        onToggleMinimize = onToggleMinimize,
        onSwitchStream = onSwitchStream,
        onSwitchSubtitle = onSwitchSubtitle,
        onStepSubtitleSize = onStepSubtitleSize,
        onDownloadStream = onDownloadStream,
        onProgressUpdate = onProgressUpdate,
        onPlayingStateChanged = onPlayingStateChanged,
        activity = activity,
        onClose = closeSafely,
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun ActiveExoPlayerContent(
    stream: ResolvedStream,
    streamUrl: String,
    mediaTitle: String,
    subtitleTrack: SubtitleTrack?,
    streamsState: StreamsUiState,
    subtitlesState: SubtitlesUiState,
    advancedSettings: PlayerAdvancedSettings,
    nextEpisode: VideoEpisode?,
    onNextEpisode: (() -> Unit)?,
    p2pState: P2pBufferState?,
    onRetryP2p: (() -> Unit)?,
    initialSeekMs: Long,
    isMinimized: Boolean,
    suppressMiniPlayer: Boolean,
    isInPipMode: Boolean,
    onToggleMinimize: () -> Unit,
    onSwitchStream: (ResolvedStream, currentPosMs: Long) -> Unit,
    onSwitchSubtitle: (SubtitleTrack?, currentPosMs: Long) -> Unit,
    onStepSubtitleSize: (Int) -> Unit,
    onDownloadStream: (ResolvedStream) -> Unit,
    onProgressUpdate: (positionMs: Long, durationMs: Long) -> Unit,
    onPlayingStateChanged: (Boolean) -> Unit,
    activity: Activity?,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val closeSafely = onClose
    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    var isRootDirectlyFocused by remember { mutableStateOf(false) }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxStreamVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }

    var volumeLevel by remember {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        mutableFloatStateOf((current.toFloat() / maxStreamVolume.toFloat()).coerceIn(0f, 1f))
    }
    var isMuted by remember { mutableStateOf(volumeLevel <= 0.01f) }
    var lastNonZeroVolume by remember { mutableFloatStateOf(if (volumeLevel > 0f) volumeLevel else 0.7f) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var volumeHudTick by remember { mutableLongStateOf(0L) }

    // Brightness state (left-side vertical drag gesture)
    var brightnessLevel by remember {
        val cur = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (cur in 0.05f..1f) cur else 0.65f)
    }
    var showBrightnessHud by remember { mutableStateOf(false) }
    var brightnessHudTick by remember { mutableLongStateOf(0L) }

    // Screen Touch Lock (double-tap to unlock)
    var isScreenLocked by remember { mutableStateOf(false) }
    var showUnlockHint by remember { mutableStateOf(false) }
    var unlockHintTick by remember { mutableLongStateOf(0L) }
    var lastLockTapMs by remember { mutableLongStateOf(0L) }

    // Draggable mini-player offset
    var miniOffsetX by remember { mutableFloatStateOf(0f) }
    var miniOffsetY by remember { mutableFloatStateOf(0f) }

    var aspectRatioMode by remember { mutableStateOf(VideoAspectRatio.FIT) }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableLongStateOf(0L) }

    // In-player overlay sheets & cinema states
    var showSourcesMenu by remember { mutableStateOf(false) }
    var showAudioSubMenu by remember { mutableStateOf(false) }
    var showSpeedSleepMenu by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var sleepTimerSeconds by remember { mutableStateOf<Int?>(null) }
    var audioTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var embeddedSubtitleTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var pendingSeekAfterLoadMs by remember { mutableLongStateOf(initialSeekMs) }

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }

    var playbackError by remember { mutableStateOf<String?>(null) }
    var isLandscape by remember { mutableStateOf(false) }
    var skipIntroDismissed by remember(streamUrl) { mutableStateOf(false) }
    var nextEpisodeDismissed by remember(streamUrl) { mutableStateOf(false) }

    // Reusable HTTP DataSource factory supporting custom stream headers & 45s read timeout for P2P local server
    val httpDataSourceFactory = remember {
        DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(45_000)
            .setAllowCrossProtocolRedirects(true)
    }

    // Single reusable ExoPlayer instance across source & subtitle swaps
    val exoPlayer = remember(httpDataSourceFactory) {
        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setSeekBackIncrementMs(SEEK_STEP_MS)
            .setSeekForwardIncrementMs(SEEK_STEP_MS)
            .build()
    }

    // Load or swap stream / external subtitle preserving timestamp cleanly
    LaunchedEffect(streamUrl, subtitleTrack?.url, stream.requestHeaders) {
        if (streamUrl.isBlank()) return@LaunchedEffect
        httpDataSourceFactory.setDefaultRequestProperties(stream.requestHeaders)
        val targetSeek = initialSeekMs.coerceAtLeast(0L)
        pendingSeekAfterLoadMs = targetSeek
        isBuffering = true
        playbackError = null
        if (targetSeek == 0L) {
            currentPositionMs = 0L
            durationMs = 0L
        } else {
            currentPositionMs = targetSeek
        }

        val builder = MediaItem.Builder().setUri(streamUrl)
        if (stream.kind == StreamKind.HLS || streamUrl.contains(".m3u8", ignoreCase = true)) {
            builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        if (subtitleTrack != null) {
            val cleanSubPath = subtitleTrack.url.substringBefore('?').substringBefore('#')
            val subMime = when {
                cleanSubPath.endsWith(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
                cleanSubPath.endsWith(".ass", ignoreCase = true) ||
                    cleanSubPath.endsWith(".ssa", ignoreCase = true) -> MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            val subConfig = MediaItem.SubtitleConfiguration.Builder(subtitleTrack.url.toUri())
                .setMimeType(subMime)
                .setLanguage(subtitleTrack.lang)
                .setLabel("${subtitleTrack.displayLang} • ${subtitleTrack.addonName}")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            builder.setSubtitleConfigurations(listOf(subConfig))
        }

        val paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        if (subtitleTrack != null) {
            paramsBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        }
        exoPlayer.trackSelectionParameters = paramsBuilder.build()

        exoPlayer.setMediaItem(builder.build())
        exoPlayer.prepare()
        if (targetSeek > 500L) {
            exoPlayer.seekTo(targetSeek)
        }
        exoPlayer.setPlaybackSpeed(playbackSpeed)
        exoPlayer.playWhenReady = !showSourcesMenu && !showAudioSubMenu && !showSpeedSleepMenu
    }

    // Apply quality cap, data saver mode & playback speed live
    LaunchedEffect(exoPlayer, advancedSettings.preferredQuality, advancedSettings.dataSaverMode) {
        val maxH = if (advancedSettings.dataSaverMode) {
            minOf(advancedSettings.preferredQuality.maxHeightPx, 480)
        } else {
            advancedSettings.preferredQuality.maxHeightPx
        }
        val paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        if (maxH < Int.MAX_VALUE) {
            paramsBuilder.setMaxVideoSize(Int.MAX_VALUE, maxH)
        } else {
            paramsBuilder.clearVideoSizeConstraints()
        }
        if (advancedSettings.dataSaverMode) {
            paramsBuilder.setMaxVideoBitrate(1_500_000)
        } else {
            paramsBuilder.setMaxVideoBitrate(Int.MAX_VALUE)
        }
        exoPlayer.trackSelectionParameters = paramsBuilder.build()
    }

    LaunchedEffect(exoPlayer, playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(sleepTimerSeconds) {
        val remaining = sleepTimerSeconds ?: return@LaunchedEffect
        if (remaining <= 0) {
            exoPlayer.pause()
            sleepTimerSeconds = null
            closeSafely()
            return@LaunchedEffect
        }
        delay(1_000L)
        sleepTimerSeconds = remaining - 1
    }

    val applyVolume: (Float, Boolean) -> Unit = { newVol, fromGesture ->
        val clamped = newVol.coerceIn(0f, 1f)
        volumeLevel = clamped
        if (clamped > 0f) {
            isMuted = false
            lastNonZeroVolume = clamped
            exoPlayer.volume = 1f
        } else {
            isMuted = true
            exoPlayer.volume = 0f
        }
        val targetInt = (clamped * maxStreamVolume).roundToInt().coerceIn(0, maxStreamVolume)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetInt, 0)
        }
        if (fromGesture) {
            showVolumeHud = true
            volumeHudTick++
        } else {
            interactionTick++
        }
    }

    val toggleMute: () -> Unit = {
        if (isMuted || volumeLevel <= 0.01f) {
            applyVolume(lastNonZeroVolume.coerceAtLeast(0.5f), false)
        } else {
            lastNonZeroVolume = volumeLevel
            isMuted = true
            exoPlayer.volume = 0f
            interactionTick++
        }
    }

    val cycleAspectRatio: () -> Unit = {
        val all = VideoAspectRatio.entries
        aspectRatioMode = all[(all.indexOf(aspectRatioMode) + 1) % all.size]
        interactionTick++
    }

    val seekRelative: (Long) -> Unit = { deltaMs ->
        val safeDuration = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, safeDuration)
        exoPlayer.seekTo(target)
        currentPositionMs = target
        interactionTick++
    }

    val applyBrightness: (Float) -> Unit = { newLevel ->
        val clamped = newLevel.coerceIn(0.05f, 1.0f)
        brightnessLevel = clamped
        activity?.window?.let { w ->
            val lp = w.attributes
            lp.screenBrightness = clamped
            w.attributes = lp
        }
        showBrightnessHud = true
        brightnessHudTick++
    }

    val currentErrorLabel by rememberUpdatedState(strings.playerError)
    val currentNextEpisode by rememberUpdatedState(nextEpisode)
    val currentOnNextEpisode by rememberUpdatedState(onNextEpisode)
    val currentNextEpisodeDismissed by rememberUpdatedState(nextEpisodeDismissed)
    val currentPlaybackError by rememberUpdatedState(playbackError)
    val currentApplyVolume by rememberUpdatedState(applyVolume)
    val currentApplyBrightness by rememberUpdatedState(applyBrightness)
    val currentSeekRelative by rememberUpdatedState(seekRelative)
    val currentVolumeLevel by rememberUpdatedState(volumeLevel)
    val currentBrightnessLevel by rememberUpdatedState(brightnessLevel)
    val currentOnProgressUpdate by rememberUpdatedState(onProgressUpdate)
    val currentOnPlayingStateChanged by rememberUpdatedState(onPlayingStateChanged)
    val currentIsScreenLocked by rememberUpdatedState(isScreenLocked)
    val currentIsInPipMode by rememberUpdatedState(isInPipMode)
    val currentInitialSeekMs by rememberUpdatedState(initialSeekMs)

    // Release ExoPlayer ONLY when the player instance itself changes or leaves composition
    DisposableEffect(exoPlayer) {
        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            if (pos > 0L) currentOnProgressUpdate(pos, dur)
            currentOnPlayingStateChanged(false)
            exoPlayer.release()
        }
    }

    val currentSubtitleTrack by rememberUpdatedState(subtitleTrack)

    // Player listener & lifecycle handling (never releases exoPlayer on callback/locale changes)
    DisposableEffect(exoPlayer, lifecycleOwner) {
        var endedHandled = false
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    endedHandled = false
                    playbackError = null
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    if (pendingSeekAfterLoadMs > 500L && (durationMs == 0L || durationMs > pendingSeekAfterLoadMs + 1_000L)) {
                        val seekToMs = pendingSeekAfterLoadMs
                        pendingSeekAfterLoadMs = 0L
                        exoPlayer.seekTo(seekToMs)
                        currentPositionMs = seekToMs
                    } else {
                        pendingSeekAfterLoadMs = 0L
                    }
                }
                if (playbackState == Player.STATE_ENDED &&
                    !endedHandled &&
                    currentNextEpisode != null &&
                    !currentNextEpisodeDismissed
                ) {
                    endedHandled = true
                    currentOnNextEpisode?.invoke()
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val foundAudio = mutableListOf<PlayerTrackOption>()
                val foundEmbeddedSubs = mutableListOf<PlayerTrackOption>()
                val activeExternalLabel = currentSubtitleTrack?.let { "${it.displayLang} • ${it.addonName}" }

                tracks.groups.forEachIndexed { gIdx, group ->
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val langName = fmt.language?.let { code ->
                                Locale.forLanguageTag(code).displayLanguage.replaceFirstChar { c -> c.uppercase() }
                            }?.takeIf { it.isNotBlank() && it != fmt.language } ?: fmt.language
                            val label = fmt.label?.takeIf { it.isNotBlank() }
                                ?: langName
                                ?: "Áudio ${foundAudio.size + 1}"
                            foundAudio.add(
                                PlayerTrackOption(
                                    groupIndex = gIdx,
                                    trackIndex = i,
                                    label = label,
                                    language = fmt.language,
                                    isSelected = group.isTrackSelected(i),
                                )
                            )
                        }
                    } else if (group.type == C.TRACK_TYPE_TEXT) {
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            if (activeExternalLabel != null && fmt.label == activeExternalLabel) {
                                continue
                            }
                            val langName = fmt.language?.let { code ->
                                Locale.forLanguageTag(code).displayLanguage.replaceFirstChar { c -> c.uppercase() }
                            }?.takeIf { it.isNotBlank() } ?: fmt.language
                            val label = fmt.label?.takeIf { it.isNotBlank() }
                                ?: langName
                                ?: "Legenda ${foundEmbeddedSubs.size + 1}"
                            foundEmbeddedSubs.add(
                                PlayerTrackOption(
                                    groupIndex = gIdx,
                                    trackIndex = i,
                                    label = label,
                                    language = fmt.language,
                                    isSelected = group.isTrackSelected(i),
                                )
                            )
                        }
                    }
                }
                audioTracks = foundAudio
                embeddedSubtitleTracks = foundEmbeddedSubs
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                currentOnPlayingStateChanged(playing)
                if (!playing) {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    if (pos > 0L) currentOnProgressUpdate(pos, dur)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: currentErrorLabel
            }
        }
        exoPlayer.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    if (pos > 0L) currentOnProgressUpdate(pos, dur)
                    if (!currentIsInPipMode) {
                        exoPlayer.pause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> if (currentPlaybackError == null && !showSourcesMenu && !showAudioSubMenu && !showSpeedSleepMenu) {
                    exoPlayer.play()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
        }
    }

    // Poll playback position smoothly every 500ms & report progress every ~5s
    LaunchedEffect(exoPlayer) {
        var tickCount = 0
        while (true) {
            if (!isSeeking) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val d = exoPlayer.duration
                if (d > 0L) durationMs = d
                tickCount++
                if (tickCount % 10 == 0 && currentPositionMs > 5_000L) {
                    currentOnProgressUpdate(currentPositionMs, durationMs)
                }
            }
            delay(500L)
        }
    }

    // Request D-Pad focus cleanly on TV after 50ms when player opens, controls toggle, or internal sheets close
    LaunchedEffect(isTvMode, controlsVisible, showSourcesMenu, showAudioSubMenu, showSpeedSleepMenu, isMinimized) {
        if (!isTvMode || isMinimized || showSourcesMenu || showAudioSubMenu || showSpeedSleepMenu) return@LaunchedEffect
        delay(50L)
        runCatching {
            if (controlsVisible) {
                playPauseFocusRequester.requestFocus()
            } else {
                rootFocusRequester.requestFocus()
            }
        }
    }

    // Auto-hide controls after 4s while playing (slightly longer 6s on TV for remote navigation)
    LaunchedEffect(controlsVisible, isPlaying, interactionTick, playbackError, isTvMode) {
        if (controlsVisible && isPlaying && playbackError == null) {
            delay(if (isTvMode) 6000L else 4000L)
            controlsVisible = false
        }
    }

    // Auto-hide volume gesture HUD
    LaunchedEffect(volumeHudTick) {
        if (showVolumeHud) {
            delay(1300L)
            showVolumeHud = false
        }
    }

    // Auto-hide brightness gesture HUD
    LaunchedEffect(brightnessHudTick) {
        if (showBrightnessHud) {
            delay(1300L)
            showBrightnessHud = false
        }
    }

    // Auto-hide unlock hint pill
    LaunchedEffect(unlockHintTick) {
        if (showUnlockHint) {
            delay(1600L)
            showUnlockHint = false
        }
    }

    val remainingMs = if (durationMs > 0L) (durationMs - currentPositionMs).coerceAtLeast(0L) else Long.MAX_VALUE
    val showSkipIntro = advancedSettings.showSkipIntroButton &&
        !skipIntroDismissed &&
        playbackError == null &&
        currentPositionMs in SKIP_INTRO_START_MS..SKIP_INTRO_END_MS &&
        (durationMs == 0L || durationMs > 180_000L)
    val showNextEpisode = nextEpisode != null &&
        onNextEpisode != null &&
        !nextEpisodeDismissed &&
        playbackError == null &&
        durationMs > NEXT_EPISODE_WINDOW_MS &&
        remainingMs <= NEXT_EPISODE_WINDOW_MS

    val aspectLabel = when (aspectRatioMode) {
        VideoAspectRatio.FIT -> strings.playerAspectFit
        VideoAspectRatio.FILL -> strings.playerAspectFill
        VideoAspectRatio.STRETCH -> strings.playerAspectStretch
        VideoAspectRatio.RATIO_16_9 -> strings.playerAspect16x9
    }

    val exoResizeMode = when (aspectRatioMode) {
        VideoAspectRatio.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoAspectRatio.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        VideoAspectRatio.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        VideoAspectRatio.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }

    // Render live ExoPlayer inside draggable Mini-Player when minimized (yield cleanly behind modals)
    if (isMinimized && !isInPipMode) {
        if (suppressMiniPlayer) return
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 18.dp)
                    .offset { IntOffset(miniOffsetX.roundToInt(), miniOffsetY.roundToInt()) }
                    .width(240.dp)
                    .aspectRatio(16f / 9f)
                    .border(1.5.dp, cs.primary.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            miniOffsetX = (miniOffsetX + dragAmount.x).coerceIn(-600f, 40f)
                            miniOffsetY = (miniOffsetY + dragAmount.y).coerceIn(-1400f, 40f)
                        }
                    }
                    .zIndex(20f)
                    .testTag("mini_player_window"),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                keepScreenOn = true
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer) view.player = exoPlayer
                            view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        },
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Subtle scrim + mini controls
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.62f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f),
                                    )
                                )
                            )
                    )

                    Text(
                        text = mediaTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, end = 48.dp, top = 8.dp),
                    )

                    IconButton(
                        onClick = closeSafely,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("mini_player_close_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.68f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fechar mini-player",
                                tint = PureWhite,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier.testTag("mini_player_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                                tint = PureWhite,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        IconButton(
                            onClick = onToggleMinimize,
                            modifier = Modifier.testTag("mini_player_expand_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Expandir player",
                                tint = PureWhite,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    if (durationMs > 0L) {
                        LinearProgressIndicator(
                            progress = { (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) },
                            color = cs.primary,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp),
                        )
                    }
                }
            }
        }
        return
    }

    val handleRemoteKey: (android.view.KeyEvent) -> Boolean = key@{ nativeEvent ->
        if (nativeEvent.action != AndroidKeyEvent.ACTION_DOWN) return@key false
        if (isMinimized || isInPipMode || showSourcesMenu || showAudioSubMenu || showSpeedSleepMenu) {
            return@key false
        }
        when (nativeEvent.keyCode) {
            AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                controlsVisible = true
                interactionTick++
                true
            }
            AndroidKeyEvent.KEYCODE_MEDIA_PLAY -> {
                exoPlayer.play()
                controlsVisible = true
                interactionTick++
                true
            }
            AndroidKeyEvent.KEYCODE_MEDIA_PAUSE -> {
                exoPlayer.pause()
                controlsVisible = true
                interactionTick++
                true
            }
            AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> {
                seekRelative(-SEEK_STEP_MS)
                controlsVisible = true
                interactionTick++
                true
            }
            AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                seekRelative(SEEK_STEP_MS)
                controlsVisible = true
                interactionTick++
                true
            }
            AndroidKeyEvent.KEYCODE_DPAD_CENTER,
            AndroidKeyEvent.KEYCODE_ENTER,
            AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
            AndroidKeyEvent.KEYCODE_SPACE -> {
                if (!controlsVisible || isRootDirectlyFocused) {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    controlsVisible = true
                    interactionTick++
                    true
                } else {
                    interactionTick++
                    false // let focused control button handle OK/Enter/Space
                }
            }
            AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                if (!controlsVisible || isRootDirectlyFocused) {
                    seekRelative(-SEEK_STEP_MS)
                    controlsVisible = true
                    interactionTick++
                    true
                } else {
                    interactionTick++
                    false // let D-Pad move focus between buttons
                }
            }
            AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (!controlsVisible || isRootDirectlyFocused) {
                    seekRelative(SEEK_STEP_MS)
                    controlsVisible = true
                    interactionTick++
                    true
                } else {
                    interactionTick++
                    false // let D-Pad move focus between buttons
                }
            }
            AndroidKeyEvent.KEYCODE_DPAD_UP,
            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                if (!controlsVisible) {
                    controlsVisible = true
                    interactionTick++
                    true
                } else {
                    interactionTick++
                    false
                }
            }
            AndroidKeyEvent.KEYCODE_BACK,
            AndroidKeyEvent.KEYCODE_ESCAPE -> {
                if (isTvMode && controlsVisible && playbackError == null) {
                    controlsVisible = false
                    true
                } else {
                    false
                }
            }
            else -> false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .onFocusChanged { isRootDirectlyFocused = it.isFocused }
            .focusable()
            .onPreviewKeyEvent { event -> handleRemoteKey(event.nativeKeyEvent) },
    ) {
        val currentWidthPx by rememberUpdatedState(constraints.maxWidth.toFloat().coerceAtLeast(1f))
        val currentHeightPx by rememberUpdatedState(constraints.maxHeight.toFloat().coerceAtLeast(1f))

        // Video surface with Aspect Ratio, Volume (right), Brightness (left) & Lock protection
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(exoPlayer) {
                    detectTapGestures(
                        onTap = {
                            if (currentIsInPipMode) return@detectTapGestures
                            if (currentIsScreenLocked) {
                                showUnlockHint = true
                                unlockHintTick++
                            } else {
                                controlsVisible = !controlsVisible
                                if (controlsVisible) interactionTick++
                            }
                        },
                        onDoubleTap = { offset ->
                            if (currentIsScreenLocked || currentIsInPipMode) return@detectTapGestures
                            if (offset.x < currentWidthPx / 2f) {
                                currentSeekRelative(-SEEK_STEP_MS)
                            } else {
                                currentSeekRelative(SEEK_STEP_MS)
                            }
                        },
                    )
                }
                .pointerInput(exoPlayer) {
                    var startX = 0f
                    detectVerticalDragGestures(
                        onDragStart = { offset -> startX = offset.x },
                        onVerticalDrag = { _, dragAmount ->
                            if (currentIsScreenLocked || currentIsInPipMode) return@detectVerticalDragGestures
                            val delta = -dragAmount / (currentHeightPx * 0.55f)
                            if (startX >= currentWidthPx * 0.5f) {
                                currentApplyVolume(currentVolumeLevel + delta, true)
                            } else {
                                currentApplyBrightness(currentBrightnessLevel + delta)
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val videoModifier = if (aspectRatioMode == VideoAspectRatio.RATIO_16_9) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            } else {
                Modifier.fillMaxSize()
            }

            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        keepScreenOn = advancedSettings.keepScreenOn
                        resizeMode = exoResizeMode
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                    view.resizeMode = exoResizeMode
                    view.keepScreenOn = advancedSettings.keepScreenOn
                    view.subtitleView?.let { subView ->
                        val fgColor = advancedSettings.subtitleColor.argb.toInt()
                        val (bgColor, edgeType, edgeColor) = when (advancedSettings.subtitleBackground) {
                            SubtitleBgPref.TRANSPARENT -> Triple(
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_NONE,
                                android.graphics.Color.TRANSPARENT,
                            )
                            SubtitleBgPref.SHADOW -> Triple(
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                android.graphics.Color.BLACK,
                            )
                            SubtitleBgPref.BLACK_BOX -> Triple(
                                android.graphics.Color.argb(195, 0, 0, 0),
                                CaptionStyleCompat.EDGE_TYPE_NONE,
                                android.graphics.Color.TRANSPARENT,
                            )
                        }
                        subView.setStyle(
                            CaptionStyleCompat(
                                fgColor,
                                bgColor,
                                android.graphics.Color.TRANSPARENT,
                                edgeType,
                                edgeColor,
                                null,
                            )
                        )
                        subView.setFixedTextSize(
                            android.util.TypedValue.COMPLEX_UNIT_SP,
                            advancedSettings.subtitleSize.textSizeSp,
                        )
                    }
                },
                modifier = if (isInPipMode) videoModifier else videoModifier.navigationBarsPadding(),
            )
        }

        // Brightness Gesture HUD Pill (left side)
        AnimatedVisibility(
            visible = showBrightnessHud && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp),
        ) {
            GestureHudPill(
                icon = Icons.Rounded.BrightnessHigh,
                fraction = brightnessLevel,
                accent = cs.primary,
                label = "${(brightnessLevel * 100f).roundToInt()}%",
                contentDescription = "Brilho",
            )
        }

        // Volume Gesture HUD Pill (right side)
        AnimatedVisibility(
            visible = showVolumeHud && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp),
        ) {
            GestureHudPill(
                icon = if (isMuted || volumeLevel <= 0.01f) {
                    Icons.AutoMirrored.Rounded.VolumeOff
                } else {
                    Icons.AutoMirrored.Rounded.VolumeUp
                },
                fraction = if (isMuted) 0f else volumeLevel,
                accent = cs.primary,
                label = "${(if (isMuted) 0f else volumeLevel * 100f).roundToInt()}%",
                contentDescription = strings.playerVolume,
            )
        }

        // Screen Locked Overlay: floating Cadeado icon requiring 2 quick taps to unlock
        if (isScreenLocked && !isInPipMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastLockTapMs <= UNLOCK_DOUBLE_TAP_WINDOW_MS) {
                            isScreenLocked = false
                            controlsVisible = true
                            interactionTick++
                            lastLockTapMs = 0L
                        } else {
                            lastLockTapMs = now
                            showUnlockHint = true
                            unlockHintTick++
                        }
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.5.dp, cs.primary, CircleShape)
                        .testTag("player_unlock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Toque 2x rápido para destravar",
                        tint = cs.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                AnimatedVisibility(visible = showUnlockHint, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.80f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "Toque 2x rápido para destravar",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }
            }
        }

        // Custom auto-hiding controls overlay (trapped whenever an internal sheet is open)
        val anyInternalSheetOpen = showSourcesMenu || showAudioSubMenu || showSpeedSleepMenu
        AnimatedVisibility(
            visible = controlsVisible && !isScreenLocked && !isInPipMode && playbackError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .tvFocusTrap(isBlocked = anyInternalSheetOpen),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
            ) {
                // Top bar: Close, Title, Lock, Mini-Player, Aspect Ratio Selector, Fullscreen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(ObsidianBlack.copy(alpha = 0.92f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = closeSafely,
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .testTag("player_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.playerClose,
                            tint = PureWhite,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildString {
                                append("${stream.kind.badge} • ${stream.addonName}")
                                if (subtitleTrack != null) append(" • CC ${subtitleTrack.displayLang}")
                                if (p2pState != null) {
                                    append(" • ${p2pState.formattedSpeed} • ${p2pState.connectedPeers} peers")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            maxLines = 1,
                        )
                    }

                    // Screen Touch Lock button ("Travar Toques") — touch mode focused
                    if (!isTvMode) {
                        IconButton(
                            onClick = {
                                isScreenLocked = true
                                controlsVisible = false
                                showUnlockHint = true
                                unlockHintTick++
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                                .testTag("player_lock_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = "Travar Toques",
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Minimize to floating Mini-Player button
                    IconButton(
                        onClick = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            isLandscape = false
                            onToggleMinimize()
                        },
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .testTag("player_minimize_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Minimizar (Mini-Player)",
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Aspect Ratio cycle button
                    OutlinedButton(
                        onClick = cycleAspectRatio,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.5f),
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                            .testTag("player_aspect_ratio_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = strings.playerAspectRatio,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = aspectLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    IconButton(
                        onClick = {
                            val act = activity ?: return@IconButton
                            isLandscape = !isLandscape
                            act.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                            interactionTick++
                        },
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .testTag("player_fullscreen_toggle"),
                    ) {
                        Icon(
                            imageVector = if (isLandscape) {
                                Icons.Rounded.FullscreenExit
                            } else {
                                Icons.Rounded.Fullscreen
                            },
                            contentDescription = if (isLandscape) {
                                strings.playerExitFullscreen
                            } else {
                                strings.playerFullscreen
                            },
                            tint = PureWhite,
                        )
                    }
                }

                // Center playback controls: synced -10s | Play/Pause | +10s
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    IconButton(
                        onClick = { seekRelative(-SEEK_STEP_MS) },
                        modifier = Modifier
                            .size(60.dp)
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("player_seek_back_10"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = strings.playerBack10,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                            interactionTick++
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .focusRequester(playPauseFocusRequester)
                            .tvFocusHighlight(shape = CircleShape, focusColor = Color.White, focusedScale = 1.1f, filledGlow = true)
                            .clip(CircleShape)
                            .background(cs.primary)
                            .testTag("player_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) strings.playerPause else strings.playerPlay,
                            tint = cs.onPrimary,
                            modifier = Modifier.size(40.dp),
                        )
                    }

                    IconButton(
                        onClick = { seekRelative(SEEK_STEP_MS) },
                        modifier = Modifier
                            .size(60.dp)
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("player_seek_forward_10"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = strings.playerForward10,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                // Bottom bar: Timeline Slider + Timestamps + Mute Button + Volume Slider
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.94f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val progress = if (durationMs > 0L) {
                        if (isSeeking) seekSliderValue else (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatPlaybackTime(
                                if (isSeeking && durationMs > 0L) (seekSliderValue * durationMs).toLong() else currentPositionMs
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                        )
                        Text(
                            text = formatPlaybackTime(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }

                    Slider(
                        value = progress,
                        onValueChange = { fraction ->
                            isSeeking = true
                            seekSliderValue = fraction
                            interactionTick++
                        },
                        onValueChangeFinished = {
                            if (durationMs > 0L) {
                                val target = (seekSliderValue * durationMs).toLong().coerceIn(0L, durationMs)
                                exoPlayer.seekTo(target)
                                currentPositionMs = target
                            }
                            isSeeking = false
                            interactionTick++
                        },
                        enabled = durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = cs.primary,
                            activeTrackColor = cs.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("player_seek_slider"),
                    )

                    // Quick Cinema & Stream Action Pills (Sources, Subtitles/Audio, Speed & Sleep Timer)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                exoPlayer.pause()
                                controlsVisible = false
                                showSourcesMenu = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.52f),
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                                .testTag("player_sources_button"),
                        ) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.playerSourcesButton,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                exoPlayer.pause()
                                controlsVisible = false
                                showAudioSubMenu = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.52f),
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                                .testTag("player_audio_subs_button"),
                        ) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.playerAudioSubsButton,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                controlsVisible = false
                                showSpeedSleepMenu = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (sleepTimerSeconds != null || kotlin.math.abs(playbackSpeed - 1.0f) > 0.05f) {
                                    cs.primary
                                } else {
                                    Color.White.copy(alpha = 0.28f)
                                }
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.52f),
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                                .testTag("player_speed_timer_button"),
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            val speedSleepLabel = buildString {
                                append("${playbackSpeed}x")
                                sleepTimerSeconds?.let { sec ->
                                    append(" • ${sec / 60}m")
                                }
                            }
                            Text(
                                text = speedSleepLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    // Volume row: Mute/Unmute button + visible Volume Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = toggleMute,
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                                .testTag("player_mute_button"),
                        ) {
                            Icon(
                                imageVector = if (isMuted || volumeLevel <= 0.01f) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (isMuted) strings.playerUnmute else strings.playerMute,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Slider(
                            value = if (isMuted) 0f else volumeLevel,
                            onValueChange = { applyVolume(it, false) },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = cs.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .testTag("player_volume_slider"),
                        )

                        Text(
                            text = "${(if (isMuted) 0f else volumeLevel * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SoftWhite,
                            modifier = Modifier.width(38.dp),
                        )
                    }
                }
            }
        }

        // Floating "Pular Intro (+85s)" button between 0:15 and 2:30
        AnimatedVisibility(
            visible = showSkipIntro && !showSourcesMenu && !showAudioSubMenu && !showSpeedSleepMenu,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = if (controlsVisible) 186.dp else 28.dp),
        ) {
            Button(
                onClick = {
                    seekRelative(SKIP_INTRO_DELTA_MS)
                    skipIntroDismissed = true
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.94f),
                    contentColor = ObsidianBlack,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.06f)
                    .testTag("player_skip_intro_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.playerSkipIntro,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }

        // Floating "Próximo Episódio" card when <= 60s remain
        AnimatedVisibility(
            visible = showNextEpisode && !showSourcesMenu && !showAudioSubMenu && !showSpeedSleepMenu,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, start = 16.dp, bottom = if (controlsVisible) 186.dp else 24.dp),
        ) {
            val ep = nextEpisode
            if (ep != null) {
                val secondsLeft = ceil(remainingMs / 1000.0).toInt().coerceIn(0, 60)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedSurface.copy(alpha = 0.96f),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .border(1.dp, cs.primary.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                        .testTag("player_next_episode_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.playerNextEpisodeCountdown(secondsLeft),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                            )
                        }
                        Text(
                            text = "T${ep.season}:E${ep.episode} • ${ep.title}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onNextEpisode?.invoke() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                                    .testTag("player_next_episode_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.playerNextEpisode,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            OutlinedButton(
                                onClick = { nextEpisodeDismissed = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                                    .testTag("player_cancel_next_episode_button"),
                            ) {
                                Text(
                                    text = strings.playerCancel,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = cs.primary,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.Center),
            )
        }

        playbackError?.let { errorMsg ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ElevatedSurface.copy(alpha = 0.96f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = strings.playerError,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                )
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftWhite.copy(alpha = 0.8f),
                )
                if (p2pState != null) {
                    onRetryP2p?.let { retry ->
                        Button(
                            onClick = retry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                                .testTag("p2p_error_retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.retry)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = closeSafely,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                            .testTag("player_error_close_button"),
                    ) {
                        Text(text = strings.playerClose, color = PureWhite)
                    }
                }
            }
        }

        // In-Player Translucent Sources / Server Switcher Overlay
        if (showSourcesMenu && !isInPipMode) {
            PlayerSourcesSheet(
                streamsState = streamsState,
                currentStream = stream,
                onSelectStream = { chosen ->
                    val resumeAtMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    onSwitchStream(chosen, resumeAtMs)
                },
                onDownloadStream = { chosen ->
                    onDownloadStream(chosen)
                },
                onDismiss = {
                    showSourcesMenu = false
                    if (playbackError == null) exoPlayer.play()
                },
            )
        }

        // In-Player Translucent Subtitles & Audio Tracks Overlay
        if (showAudioSubMenu && !isInPipMode) {
            PlayerAudioSubtitleSheet(
                subtitlesState = subtitlesState,
                selectedExternalSubtitle = subtitleTrack,
                embeddedSubtitleTracks = embeddedSubtitleTracks,
                audioTracks = audioTracks,
                subtitleSize = advancedSettings.subtitleSize,
                onStepSubtitleSize = onStepSubtitleSize,
                onDisableSubtitles = {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                    val resumeAtMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    onSwitchSubtitle(null, resumeAtMs)
                },
                onSelectExternalSubtitle = { track ->
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .build()
                    val resumeAtMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    onSwitchSubtitle(track, resumeAtMs)
                },
                onSelectEmbeddedSubtitle = { option ->
                    val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex)
                    if (group != null) {
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
                            .build()
                    }
                    if (subtitleTrack != null) {
                        onSwitchSubtitle(null, exoPlayer.currentPosition.coerceAtLeast(0L))
                    }
                },
                onSelectAudioTrack = { option ->
                    val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex)
                    if (group != null) {
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
                            .build()
                    }
                },
                onDismiss = {
                    showAudioSubMenu = false
                    if (playbackError == null) exoPlayer.play()
                },
            )
        }

        // In-Player Speed & Sleep Timer Overlay
        if (showSpeedSleepMenu && !isInPipMode) {
            PlayerSpeedSleepSheet(
                currentSpeed = playbackSpeed,
                remainingSleepSeconds = sleepTimerSeconds,
                onSelectSpeed = { spd -> playbackSpeed = spd },
                onSelectSleepMinutes = { mins -> sleepTimerSeconds = mins?.times(60) },
                onDismiss = { showSpeedSleepMenu = false },
            )
        }
    }
}

@Composable
private fun P2pBufferingOverlay(
    mediaTitle: String,
    stream: ResolvedStream,
    p2pState: P2pBufferState,
    onRetry: (() -> Unit)?,
    onClose: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val pct = p2pState.progressPercent.coerceIn(0, 100)
    val isError = p2pState.phase == P2pPhase.ERROR
    val statusText = when (p2pState.phase) {
        P2pPhase.IDLE, P2pPhase.CONNECTING -> strings.p2pConnectingPeers(pct)
        P2pPhase.FETCHING_METADATA -> strings.p2pFetchingMetadata
        P2pPhase.BUFFERING, P2pPhase.READY -> strings.p2pBufferingLabel(pct)
        P2pPhase.ERROR -> strings.p2pErrorTitle
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("p2p_buffering_overlay"),
    ) {
        // Top bar with Close button and Title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
                    .testTag("p2p_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.playerClose,
                    tint = PureWhite,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mediaTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${stream.kind.badge} • ${stream.addonName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    maxLines = 1,
                )
            }
        }

        // Center buffer status card
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (isError) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(cs.errorContainer.copy(alpha = 0.25f))
                        .border(1.dp, cs.error.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                )
                p2pState.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftWhite.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    onRetry?.let { retry ->
                        Button(
                            onClick = retry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.06f)
                                .testTag("p2p_retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.retry)
                        }
                    }
                    OutlinedButton(
                        onClick = onClose,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.06f)
                            .testTag("p2p_cancel_button"),
                    ) {
                        Text(text = strings.playerClose, color = PureWhite)
                    }
                }
            } else {
                // Circular ring with live percentage
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (p2pState.phase == P2pPhase.BUFFERING && pct > 0) {
                        CircularProgressIndicator(
                            progress = { pct / 100f },
                            color = cs.primary,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            strokeWidth = 6.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CircularProgressIndicator(
                            color = cs.primary,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            strokeWidth = 6.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Downloading,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            modifier = Modifier.testTag("p2p_progress_text"),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = PureWhite,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = strings.p2pInternalHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                        textAlign = TextAlign.Center,
                    )
                }

                // Linear progress bar
                if (p2pState.phase == P2pPhase.BUFFERING && pct > 0) {
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        color = cs.primary,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                } else {
                    LinearProgressIndicator(
                        color = cs.primary,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }

                // Stats row: Speed + Peers/Seeds
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, HairlineBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = strings.p2pSpeedLabel,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = p2pState.formattedSpeed,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                modifier = Modifier.testTag("p2p_speed_text"),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, HairlineBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.p2pPeersCount(p2pState.connectedPeers, p2pState.totalSeeds),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PureWhite,
                                modifier = Modifier.testTag("p2p_peers_text"),
                            )
                        }
                    }
                }

                p2pState.fileName?.takeIf { it.isNotBlank() }?.let { fname ->
                    Text(
                        text = fname,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GestureHudPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    fraction: Float,
    accent: Color,
    label: String,
    contentDescription: String,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.80f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(22.dp),
        )
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(84.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.20f)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((84f * fraction.coerceIn(0f, 1f)).dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
    }
}

private fun formatPlaybackTime(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
