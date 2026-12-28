package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.data.model.ResolvedStream
import com.example.data.model.StreamsUiState
import com.example.data.model.SubtitleSizePref
import com.example.data.model.SubtitleTrack
import com.example.data.model.SubtitlesUiState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Slate400
import com.example.ui.util.rememberTvAutoFocus
import com.example.ui.util.tvFocusHighlight

data class PlayerTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean,
)

@Composable
fun PlayerSourcesSheet(
    streamsState: StreamsUiState,
    currentStream: ResolvedStream,
    onSelectStream: (ResolvedStream) -> Unit,
    onDownloadStream: (ResolvedStream) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val closeFocus = rememberTvAutoFocus(triggerKey = "player_sources_sheet")
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onDismiss)
            .zIndex(30f),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
            color = ElevatedSurface.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.90f)
                .widthIn(max = 420.dp)
                .border(1.dp, HairlineBorder, RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .testTag("player_sources_sheet"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = strings.playerSourcesButton,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(closeFocus)
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .testTag("close_player_sources_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = PureWhite)
                    }
                }
                HorizontalDivider(color = HairlineBorder)

                when (streamsState) {
                    StreamsUiState.Idle, StreamsUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is StreamsUiState.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = streamsState.message, color = Slate400)
                        }
                    }
                    is StreamsUiState.Success -> {
                        val streams = streamsState.streams.filter { it.isDirectPlayable || it.isP2pPlayable }
                        if (streams.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = strings.streamsEmptyTitle, color = Slate400)
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(streams, key = { it.id }) { item ->
                                    val isCurrent = item.id == currentStream.id ||
                                        (!item.url.isNullOrBlank() && item.url == currentStream.url)
                                    Surface(
                                        onClick = {
                                            onSelectStream(item)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                        } else {
                                            Color.White.copy(alpha = 0.06f)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.03f)
                                            .border(
                                                1.dp,
                                                if (isCurrent) MaterialTheme.colorScheme.primary else HairlineBorder,
                                                RoundedCornerShape(12.dp),
                                            ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = "${item.kind.badge} • ${item.name}",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = PureWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = item.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Slate400,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = item.addonName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isCurrent) EmeraldActive else Slate400,
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDownloadStream(item) },
                                                modifier = Modifier
                                                    .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                                                    .testTag("player_source_download_${item.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Download,
                                                    contentDescription = strings.downloadOffline,
                                                    tint = PureWhite,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerAudioSubtitleSheet(
    subtitlesState: SubtitlesUiState,
    selectedExternalSubtitle: SubtitleTrack?,
    embeddedSubtitleTracks: List<PlayerTrackOption>,
    audioTracks: List<PlayerTrackOption>,
    subtitleSize: SubtitleSizePref,
    onStepSubtitleSize: (Int) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSelectExternalSubtitle: (SubtitleTrack) -> Unit,
    onSelectEmbeddedSubtitle: (PlayerTrackOption) -> Unit,
    onSelectAudioTrack: (PlayerTrackOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val disableSubsFocus = rememberTvAutoFocus(triggerKey = "player_audio_subs_sheet")
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onDismiss)
            .zIndex(30f),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
            color = ElevatedSurface.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.90f)
                .widthIn(max = 420.dp)
                .border(1.dp, HairlineBorder, RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .testTag("player_audio_subs_sheet"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Subtitles,
                        contentDescription = null,
                        tint = EmeraldActive,
                    )
                    Text(
                        text = strings.playerAudioSubsButton,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .testTag("close_player_subs_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = PureWhite)
                    }
                }
                HorizontalDivider(color = HairlineBorder)

                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1-Tap Disable Subtitles Button
                    item(key = "disable_subtitles") {
                        Button(
                            onClick = {
                                onDisableSubtitles()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedExternalSubtitle == null && embeddedSubtitleTracks.none { it.isSelected }) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.14f)
                                },
                                contentColor = PureWhite,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .focusRequester(disableSubsFocus)
                                .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.03f)
                                .testTag("disable_subtitles_button"),
                        ) {
                            Icon(Icons.Rounded.SubtitlesOff, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.playerDisableSubs, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Live Font Size Stepper (- / +)
                    item(key = "subtitle_size_stepper") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Tamanho: ${subtitleSize.labelPt}",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onStepSubtitleSize(-1) },
                                    modifier = Modifier
                                        .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                                        .testTag("sub_size_minus"),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Diminuir legenda", tint = PureWhite)
                                }
                                IconButton(
                                    onClick = { onStepSubtitleSize(1) },
                                    modifier = Modifier
                                        .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                                        .testTag("sub_size_plus"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Aumentar legenda", tint = PureWhite)
                                }
                            }
                        }
                    }

                    // Audio Tracks Section
                    if (audioTracks.isNotEmpty()) {
                        item(key = "audio_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 6.dp),
                            ) {
                                Icon(Icons.Rounded.Audiotrack, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("Faixas de Áudio", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                            }
                        }
                        items(audioTracks, key = { "audio_${it.groupIndex}_${it.trackIndex}" }) { track ->
                            TrackOptionRow(
                                title = track.label,
                                subtitle = track.language ?: "Faixa de áudio",
                                selected = track.isSelected,
                                onClick = {
                                    onSelectAudioTrack(track)
                                    onDismiss()
                                },
                            )
                        }
                    }

                    // Embedded Subtitle Tracks
                    if (embeddedSubtitleTracks.isNotEmpty()) {
                        item(key = "embedded_sub_header") {
                            Text(
                                text = "Legendas Embutidas no Vídeo",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        items(embeddedSubtitleTracks, key = { "emb_${it.groupIndex}_${it.trackIndex}" }) { track ->
                            TrackOptionRow(
                                title = track.label,
                                subtitle = track.language ?: "Embutida",
                                selected = track.isSelected,
                                onClick = {
                                    onSelectEmbeddedSubtitle(track)
                                    onDismiss()
                                },
                            )
                        }
                    }

                    // External Subtitles from Addons
                    item(key = "ext_sub_header") {
                        Text(
                            text = "Legendas Externas (Addons)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    when (subtitlesState) {
                        is SubtitlesUiState.Success -> {
                            if (subtitlesState.subtitles.isEmpty()) {
                                item(key = "ext_sub_empty") {
                                    Text(text = strings.subtitlesEmpty, style = MaterialTheme.typography.bodySmall, color = Slate400)
                                }
                            } else {
                                items(subtitlesState.subtitles.take(25), key = { "ext_${it.id}" }) { sub ->
                                    TrackOptionRow(
                                        title = sub.displayLang,
                                        subtitle = sub.addonName,
                                        selected = selectedExternalSubtitle?.id == sub.id,
                                        onClick = {
                                            onSelectExternalSubtitle(sub)
                                            onDismiss()
                                        },
                                    )
                                }
                            }
                        }
                        SubtitlesUiState.Loading -> {
                            item(key = "ext_sub_loading") {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) EmeraldActive.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.03f)
            .border(1.dp, if (selected) EmeraldActive else HairlineBorder, RoundedCornerShape(12.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = Slate400, maxLines = 1)
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = "Selecionado", tint = EmeraldActive, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerSpeedSleepSheet(
    currentSpeed: Float,
    remainingSleepSeconds: Int?,
    onSelectSpeed: (Float) -> Unit,
    onSelectSleepMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val closeFocus = rememberTvAutoFocus(triggerKey = "player_speed_sleep_sheet")
    BackHandler(onBack = onDismiss)
    val speedOptions = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    val sleepOptions = remember { listOf(null to "Desligado", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onDismiss)
            .zIndex(30f),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ElevatedSurface.copy(alpha = 0.97f),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .testTag("player_speed_sleep_sheet"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(strings.playerSpeedButton, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite, modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .focusRequester(closeFocus)
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true),
                    ) { Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = PureWhite) }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    speedOptions.forEach { spd ->
                        val selected = kotlin.math.abs(currentSpeed - spd) < 0.05f
                        Box(
                            modifier = Modifier
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f))
                                .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else HairlineBorder, RoundedCornerShape(10.dp))
                                .clickable { onSelectSpeed(spd) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${spd}x", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        }
                    }
                }

                HorizontalDivider(color = HairlineBorder)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    val titleText = if (remainingSleepSeconds != null) {
                        "${strings.playerSleepTimer} (${remainingSleepSeconds / 60}m ${remainingSleepSeconds % 60}s)"
                    } else {
                        strings.playerSleepTimer
                    }
                    Text(titleText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sleepOptions.forEach { (mins, label) ->
                        val isOff = mins == null && remainingSleepSeconds == null
                        Box(
                            modifier = Modifier
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.06f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isOff) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f))
                                .border(1.dp, if (isOff) MaterialTheme.colorScheme.primary else HairlineBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectSleepMinutes(mins)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentalPinDialog(
    errorMessage: String?,
    onConfirmPin: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var pin by remember { mutableStateOf("") }
    val pinInputFocus = rememberTvAutoFocus(triggerKey = "parental_pin_dialog")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .widthIn(max = 380.dp)
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(cs.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.primary)
                    }
                    Column {
                        Text("Área Protegida por PIN", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("Digite o PIN de 4 dígitos do Controle Parental", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.02f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceVariant)
                        .border(1.dp, cs.outline, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (pin.isEmpty()) {
                        Text("••••", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
                    }
                    BasicTextField(
                        value = pin,
                        onValueChange = { pin = it.filter { c -> c.isDigit() }.take(4) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        textStyle = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(cs.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(pinInputFocus)
                            .testTag("parental_pin_prompt_input"),
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(text = errorMessage, style = MaterialTheme.typography.labelSmall, color = cs.error)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.05f),
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { onConfirmPin(pin) },
                        enabled = pin.length == 4,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.05f)
                            .testTag("parental_pin_confirm_button"),
                    ) {
                        Text("Desbloquear", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
