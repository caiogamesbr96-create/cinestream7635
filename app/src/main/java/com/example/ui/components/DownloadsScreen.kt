package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedItem
import com.example.data.model.StorageBreakdown
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EmeraldActive
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.tvFocusHighlight
import java.util.Locale

@Composable
fun DownloadsScreen(
    downloads: List<DownloadedItem>,
    storageBreakdown: StorageBreakdown,
    onPlayOffline: (DownloadedItem) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current

    val inProgress = remember(downloads) {
        downloads.filter { it.status != DownloadStatus.COMPLETED }
    }
    val completedMovies = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.COMPLETED && !it.mediaType.equals("series", true) }
    }
    val completedSeriesGrouped = remember(downloads) {
        downloads
            .filter { it.status == DownloadStatus.COMPLETED && it.mediaType.equals("series", true) }
            .groupBy { it.title }
            .mapValues { (_, list) ->
                list.sortedWith(compareBy<DownloadedItem>({ it.season ?: 0 }, { it.episode ?: 0 }))
            }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("downloads_screen"),
        contentPadding = PaddingValues(
            horizontal = if (isTvMode) 24.dp else 16.dp,
            vertical = if (isTvMode) 18.dp else 14.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (isTvMode) 12.dp else 14.dp),
    ) {
        item(key = "downloads_storage_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderZip,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Armazenamento Offline",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                        Text(
                            text = "Downloads: ${formatHumanSize(storageBreakdown.offlineDownloadsBytes)} • Cache: ${formatHumanSize(storageBreakdown.cacheBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (downloads.isEmpty()) {
            item(key = "downloads_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Nenhum vídeo baixado ainda",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Abra qualquer filme ou episódio de série e toque em \"${strings.downloadOffline}\" ao lado da fonte para assistir mesmo sem internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        if (inProgress.isNotEmpty()) {
            item(key = "header_active_downloads") {
                Text(
                    text = "Em andamento (${inProgress.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground,
                )
            }
            items(inProgress, key = { "dl_active_${it.id}" }) { item ->
                ActiveDownloadRowCard(
                    item = item,
                    onPause = { onPauseDownload(item.id) },
                    onResume = { onResumeDownload(item.id) },
                    onDelete = { onDeleteDownload(item.id) },
                )
            }
        }

        if (completedMovies.isNotEmpty()) {
            item(key = "header_movies_downloads") {
                Text(
                    text = "Filmes Baixados (${completedMovies.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground,
                )
            }
            items(completedMovies, key = { "dl_movie_${it.id}" }) { item ->
                CompletedDownloadCard(
                    item = item,
                    watchLabel = strings.watchOffline,
                    onPlay = { onPlayOffline(item) },
                    onDelete = { onDeleteDownload(item.id) },
                )
            }
        }

        if (completedSeriesGrouped.isNotEmpty()) {
            item(key = "header_series_downloads") {
                Text(
                    text = "Séries Baixadas",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground,
                )
            }
            completedSeriesGrouped.forEach { (seriesTitle, episodes) ->
                item(key = "dl_series_group_$seriesTitle") {
                    Text(
                        text = "$seriesTitle (${episodes.size} ep.)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(episodes, key = { "dl_ep_${it.id}" }) { epItem ->
                    CompletedDownloadCard(
                        item = epItem,
                        watchLabel = strings.watchOffline,
                        onPlay = { onPlayOffline(epItem) },
                        onDelete = { onDeleteDownload(epItem.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadRowCard(
    item: DownloadedItem,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.episodeBadge?.let { "${item.title} • $it" } ?: item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = when (item.status) {
                        DownloadStatus.DOWNLOADING ->
                            "${item.progressPercent}% • ${formatHumanSize(item.downloadedBytes)} / ${formatHumanSize(item.totalBytes)} • ${formatHumanSize(item.speedBytesPerSec)}/s"
                        DownloadStatus.QUEUED -> "Na fila..."
                        DownloadStatus.PAUSED ->
                            item.errorMessage ?: "Pausado em ${item.progressPercent}%"
                        DownloadStatus.FAILED ->
                            item.errorMessage ?: "Falha no download"
                        DownloadStatus.COMPLETED -> "Concluído"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.status == DownloadStatus.FAILED) cs.error else cs.onSurfaceVariant,
                        maxLines = 2,
                    )
                }

                if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED) {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .testTag("pause_download_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pausar download",
                            tint = cs.onSurface,
                        )
                    }
                } else {
                    IconButton(
                        onClick = onResume,
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .testTag("resume_download_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Retomar download",
                            tint = cs.primary,
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .tvFocusHighlight(shape = CircleShape, focusColor = cs.error, focusedScale = 1.1f, filledGlow = true)
                        .testTag("delete_download_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Cancelar e excluir",
                        tint = cs.error,
                    )
                }
            }

            if (item.status == DownloadStatus.QUEUED && item.totalBytes == 0L) {
                LinearProgressIndicator(
                    color = cs.primary,
                    trackColor = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                )
            } else {
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    color = if (item.status == DownloadStatus.FAILED) cs.error else cs.primary,
                    trackColor = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                )
            }
        }
    }
}

@Composable
private fun CompletedDownloadCard(
    item: DownloadedItem,
    watchLabel: String,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
            .testTag("completed_download_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(80.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = item.poster ?: item.background,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Icon(
                            imageVector = if (item.mediaType.equals("series", true)) Icons.Rounded.Tv else Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                        )
                    },
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (item.episodeBadge != null) {
                        "${item.episodeBadge} • ${item.episodeTitle ?: item.title}"
                    } else {
                        item.title
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.qualityLabel} • ${formatHumanSize(item.totalBytes.coerceAtLeast(item.downloadedBytes))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldActive,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onPlay,
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(9.dp), focusedScale = 1.04f)
                            .testTag("play_offline_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = watchLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(9.dp), focusColor = cs.error, focusedScale = 1.06f)
                            .testTag("delete_completed_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remover download",
                            tint = cs.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

fun formatHumanSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
