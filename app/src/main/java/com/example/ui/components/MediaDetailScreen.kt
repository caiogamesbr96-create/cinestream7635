package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.model.DetailUiState
import com.example.data.model.MetaItem
import com.example.data.model.ResolvedStream
import com.example.data.model.StreamKind
import com.example.data.model.StreamsUiState
import com.example.data.model.SubtitleTrack
import com.example.data.model.SubtitlesUiState
import com.example.data.model.VideoEpisode
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.SkyStream
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.SmartDisplay
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedItem
import com.example.data.model.TrailerInfo
import android.graphics.Bitmap
import com.example.ui.util.LocalIsTvLiteMode
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.TvFocusGroup
import com.example.ui.util.optimizeImageUrlForLite
import com.example.ui.util.rememberTvAutoFocus
import com.example.ui.util.tvFocusHighlight
import com.example.ui.util.tvFocusTrap

private val DetailLiteBg = Color(0xFF0F172A)
private val DetailLiteSurface = Color(0xFF1E293B)

private fun episodeMatchesSelectedId(
    meta: MetaItem,
    episode: VideoEpisode,
    selectedEpisodeId: String?,
): Boolean {
    if (selectedEpisodeId == null) return false
    if (episode.id == selectedEpisodeId) return true
    val canonicalId = "${meta.id}:${episode.season}:${episode.episode}"
    return selectedEpisodeId == canonicalId
}

@Composable
fun MediaDetailScreen(
    detailState: DetailUiState,
    isShowingSourcesScreen: Boolean,
    selectedSeason: Int,
    selectedEpisodeId: String?,
    streamsState: StreamsUiState,
    subtitlesState: SubtitlesUiState,
    selectedSubtitle: SubtitleTrack?,
    isFavorite: Boolean,
    downloads: List<DownloadedItem> = emptyList(),
    onToggleFavorite: (MetaItem) -> Unit,
    onWatchTrailer: (mediaTitle: String, trailer: TrailerInfo) -> Unit,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (meta: MetaItem, episode: VideoEpisode) -> Unit,
    onOpenMovieSources: () -> Unit,
    onBackFromSources: () -> Unit,
    onSelectSubtitle: (SubtitleTrack?) -> Unit,
    onPlayStream: (ResolvedStream, String) -> Unit,
    onDownloadStream: (MetaItem, VideoEpisode?, ResolvedStream) -> Unit = { _, _, _ -> },
    onRetryStreams: () -> Unit,
    onOpenAddons: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Hardware back first leaves Sources back to Episodes/Details, then closes Details.
    BackHandler {
        if (isShowingSourcesScreen) {
            onBackFromSources()
        } else {
            onClose()
        }
    }

    val meta: MetaItem = when (detailState) {
        is DetailUiState.Success -> detailState.meta
        is DetailUiState.Loading -> detailState.preview
        is DetailUiState.Error -> detailState.preview
        DetailUiState.Idle -> return
    }
    val isLoadingDetail = detailState is DetailUiState.Loading
    val detailError = (detailState as? DetailUiState.Error)?.message

    val episodesBySeason = remember(meta.videos) {
        meta.videos
            .sortedWith(compareBy<VideoEpisode>({ it.season }, { it.episode }))
            .groupBy { it.season }
    }
    val seasons = remember(episodesBySeason) {
        episodesBySeason.keys.sorted()
    }
    val episodesInSeason = remember(episodesBySeason, selectedSeason) {
        episodesBySeason[selectedSeason].orEmpty()
    }
    val activeEpisode = remember(meta, selectedEpisodeId) {
        meta.videos.firstOrNull { episodeMatchesSelectedId(meta, it, selectedEpisodeId) }
    }
    val playerTitle = if (activeEpisode != null) {
        "${meta.name} • T${activeEpisode.season}:E${activeEpisode.episode} - ${activeEpisode.title}"
    } else {
        meta.name
    }

    val isLiteMode = LocalIsTvLiteMode.current
    val renderContent: @Composable (Boolean) -> Unit = { showingSources ->
        if (showingSources) {
            val activeDownload = remember(downloads, meta.id, meta.type, activeEpisode?.season, activeEpisode?.episode) {
                val expectedId = DownloadedItem.buildId(meta.type, meta.id, activeEpisode?.season, activeEpisode?.episode)
                downloads.firstOrNull { it.id == expectedId }
            }
            Box(modifier = Modifier.fillMaxSize().tvFocusTrap(isBlocked = !isShowingSourcesScreen)) {
                DedicatedSourcesScreen(
                    meta = meta,
                    activeEpisode = activeEpisode,
                    playerTitle = playerTitle,
                    streamsState = streamsState,
                    subtitlesState = subtitlesState,
                    selectedSubtitle = selectedSubtitle,
                    activeDownload = activeDownload,
                    onSelectSubtitle = onSelectSubtitle,
                    onPlayStream = onPlayStream,
                    onDownloadStream = { stream -> onDownloadStream(meta, activeEpisode, stream) },
                    onRetryStreams = onRetryStreams,
                    onOpenAddons = onOpenAddons,
                    onBack = onBackFromSources,
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().tvFocusTrap(isBlocked = isShowingSourcesScreen)) {
                PureDetailsScreen(
                    meta = meta,
                    isLoadingDetail = isLoadingDetail,
                    detailError = detailError,
                    isFavorite = isFavorite,
                    seasons = seasons,
                    episodesBySeason = episodesBySeason,
                    selectedSeason = selectedSeason,
                    episodesInSeason = episodesInSeason,
                    selectedEpisodeId = selectedEpisodeId,
                    onToggleFavorite = { onToggleFavorite(meta) },
                    onWatchTrailer = { tr -> onWatchTrailer(meta.name, tr) },
                    onSelectSeason = onSelectSeason,
                    onSelectEpisode = { ep -> onSelectEpisode(meta, ep) },
                    onOpenMovieSources = onOpenMovieSources,
                    onClose = onClose,
                )
            }
        }
    }

    if (isLiteMode) {
        Box(modifier = modifier.fillMaxSize()) {
            renderContent(isShowingSourcesScreen)
        }
    } else {
        Crossfade(
            targetState = isShowingSourcesScreen,
            label = "details_sources_crossfade",
            modifier = modifier.fillMaxSize(),
        ) { showingSources ->
            renderContent(showingSources)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PureDetailsScreen(
    meta: MetaItem,
    isLoadingDetail: Boolean,
    detailError: String?,
    isFavorite: Boolean,
    seasons: List<Int>,
    episodesBySeason: Map<Int, List<VideoEpisode>>,
    selectedSeason: Int,
    episodesInSeason: List<VideoEpisode>,
    selectedEpisodeId: String?,
    onToggleFavorite: () -> Unit,
    onWatchTrailer: (TrailerInfo) -> Unit,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (VideoEpisode) -> Unit,
    onOpenMovieSources: () -> Unit,
    onClose: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current
    val movieWatchFocus = rememberTvAutoFocus(triggerKey = "detail_movie_${meta.id}", enabled = !meta.isEpisodic, delayMs = 100L)
    val firstEpisodeFocus = rememberTvAutoFocus(
        triggerKey = "detail_ep_${meta.id}_${selectedSeason}_${episodesInSeason.firstOrNull()?.id}",
        enabled = meta.isEpisodic && episodesInSeason.isNotEmpty(),
        delayMs = 100L,
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isLiteMode) DetailLiteBg else cs.background),
    ) {
        val isWide = maxWidth >= 760.dp

        Column(modifier = Modifier.fillMaxSize()) {
            val context = LocalContext.current
            val backdropUrl = remember(meta.background, meta.poster, isLiteMode) {
                optimizeImageUrlForLite(meta.background ?: meta.poster, isLiteMode, isBackdrop = true)
            }
            val backdropReq = remember(backdropUrl, isTvMode, isLiteMode, context) {
                ImageRequest.Builder(context)
                    .data(backdropUrl)
                    .size(if (isLiteMode) 640 else 960, if (isLiteMode) 360 else 540)
                    .precision(Precision.INEXACT)
                    .bitmapConfig(if (isLiteMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
                    .crossfade(!isTvMode && !isLiteMode)
                    .build()
            }
            // Hero backdrop header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTvMode) 210.dp else if (isWide) 270.dp else 250.dp)
                    .then(
                        if (isLiteMode) {
                            Modifier.background(DetailLiteBg)
                        } else {
                            Modifier.background(Brush.linearGradient(listOf(cs.surfaceVariant, cs.background)))
                        }
                    ),
            ) {
                if (!backdropUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = backdropReq,
                        contentDescription = meta.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (!isLiteMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to cs.background.copy(alpha = 0.65f),
                                    0.45f to cs.background.copy(alpha = 0.25f),
                                    1.0f to cs.background,
                                )
                            )
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(8.dp)
                        .tvFocusHighlight(
                            shape = CircleShape,
                            filledGlow = !isLiteMode,
                            focusGroup = TvFocusGroup.MODAL,
                            layerKey = "detail",
                            onOkAction = onClose,
                        )
                        .clip(CircleShape)
                        .background(if (isLiteMode) DetailLiteBg else Color.Black.copy(alpha = 0.58f))
                        .testTag("detail_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = Color.White,
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp)
                        .tvFocusHighlight(
                            shape = CircleShape,
                            filledGlow = !isLiteMode,
                            focusGroup = TvFocusGroup.MODAL,
                            layerKey = "detail",
                            onOkAction = onToggleFavorite,
                        )
                        .clip(CircleShape)
                        .background(if (isLiteMode) DetailLiteBg else Color.Black.copy(alpha = 0.58f))
                        .testTag("detail_favorite_button"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                        tint = if (isFavorite) Color(0xFFFF4D6D) else Color.White,
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .then(
                            if (isLiteMode) {
                                Modifier
                                    .background(DetailLiteBg)
                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                            } else {
                                Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                            }
                        ),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (isWide) 112.dp else 92.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isLiteMode) DetailLiteSurface else cs.surfaceContainerHigh)
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                meta.isAnime -> Icons.Rounded.Animation
                                meta.isSeries -> Icons.Rounded.Tv
                                else -> Icons.Rounded.Movie
                            },
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                        )
                        val resolvedPoster = remember(meta.poster, isLiteMode) {
                            optimizeImageUrlForLite(meta.poster, isLiteMode, isBackdrop = false)
                        }
                        if (!resolvedPoster.isNullOrBlank()) {
                            val posterReq = remember(resolvedPoster, isTvMode, isLiteMode, context) {
                                ImageRequest.Builder(context)
                                    .data(resolvedPoster)
                                    .size(if (isLiteMode) 200 else 280, if (isLiteMode) 300 else 420)
                                    .precision(Precision.INEXACT)
                                    .bitmapConfig(if (isLiteMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
                                    .crossfade(!isTvMode && !isLiteMode)
                                    .build()
                            }
                            AsyncImage(
                                model = posterReq,
                                contentDescription = meta.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = meta.name,
                            style = if (isWide) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
                            color = cs.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            meta.displayRating?.let { RatingPill(rating = it) }
                            meta.displayYear?.let { MetaChip(text = it) }
                            meta.runtime?.let { MetaChip(text = it) }
                            MetaChip(
                                text = when {
                                    meta.isAnime -> strings.filterAnimeLabel
                                    meta.isSeries -> strings.filterSeriesLabel
                                    else -> strings.filterMovieLabel
                                },
                                accent = true,
                            )
                        }
                    }
                }
            }

            if (isLoadingDetail) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = cs.primary,
                    trackColor = cs.surfaceVariant,
                )
            }

            // Body: ONLY Synopsis / Cast / Director / Primary Movie CTA OR Series Season+Episodes.
            // Streams/Sources are strictly NOT shown on this screen.
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    horizontal = if (isTvMode) 24.dp else 20.dp,
                    vertical = if (isTvMode) 14.dp else 18.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isTvMode) 14.dp else 18.dp),
            ) {
                if (!meta.isEpisodic) {
                    item(key = "movie_watch_cta") {
                        Button(
                            onClick = onOpenMovieSources,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .heightIn(min = 54.dp)
                                .focusRequester(movieWatchFocus)
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(14.dp),
                                    focusedScale = 1.04f,
                                    isPreferredEntry = true,
                                    onOkAction = onOpenMovieSources,
                                )
                                .testTag("movie_watch_sources_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.watchViewSources,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                // Quick actions row: Official Trailer + Favorite toggle
                item(key = "detail_secondary_actions") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val trailer = meta.primaryTrailer
                        if (trailer != null) {
                            OutlinedButton(
                                onClick = { onWatchTrailer(trailer) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = cs.surfaceVariant,
                                    contentColor = cs.onSurface,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(
                                        shape = RoundedCornerShape(12.dp),
                                        focusedScale = 1.04f,
                                        onOkAction = { onWatchTrailer(trailer) },
                                    )
                                    .testTag("watch_trailer_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SmartDisplay,
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Assistir Trailer",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onToggleFavorite,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isFavorite) Color(0xFFFF4D6D).copy(alpha = 0.8f) else cs.outline,
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isFavorite) Color(0xFFFF4D6D).copy(alpha = 0.14f) else cs.surfaceVariant,
                                contentColor = if (isFavorite) Color(0xFFFF4D6D) else cs.onSurface,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(12.dp),
                                    focusedScale = 1.04f,
                                    onOkAction = onToggleFavorite,
                                )
                                .testTag("detail_favorite_chip_button"),
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFavorite) "Favoritado" else "Favoritar",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (detailError != null) {
                    item(key = "detail_error") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.surfaceVariant)
                                .border(1.dp, cs.outlineVariant, RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = detailError,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                            )
                        }
                    }
                }

                if (meta.genres.isNotEmpty()) {
                    item(key = "genres") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            meta.genres.forEach { genre ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cs.surfaceVariant)
                                        .border(1.dp, cs.outlineVariant, CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = genre,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "synopsis") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.detailsSynopsis,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onBackground,
                        )
                        Text(
                            text = meta.description ?: strings.detailsNoSynopsis,
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onBackground.copy(alpha = 0.88f),
                        )
                    }
                }

                if (meta.cast.isNotEmpty()) {
                    item(key = "cast") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.detailsCast,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onBackground,
                            )
                            Text(
                                text = meta.cast.take(12).joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (meta.director.isNotEmpty()) {
                    item(key = "director") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.detailsDirector,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onBackground,
                            )
                            Text(
                                text = meta.director.joinToString(", "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Series & Animes: Seasons & Episodes list; tapping opens dedicated Sources screen
                if (meta.isEpisodic && meta.videos.isNotEmpty()) {
                    item(key = "episodes_header") {
                        HorizontalDivider(color = cs.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.detailsEpisodes,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = cs.onBackground,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cs.surfaceVariant)
                                        .border(1.dp, cs.outlineVariant, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = strings.detailsAllEpisodesCount(meta.videos.size),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = strings.tapEpisodeHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }

                    if (seasons.size > 1 || (seasons.size == 1 && seasons.first() == 0)) {
                        item(key = "season_chips") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(seasons, key = { "season_$it" }) { season ->
                                    val isSelected = season == selectedSeason
                                    val count = episodesBySeason[season]?.size ?: 0
                                    val seasonLabel = if (season == 0) {
                                        "${strings.detailsSpecials} ($count)"
                                    } else {
                                        "T$season ($count)"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .tvFocusHighlight(
                                                shape = RoundedCornerShape(10.dp),
                                                focusedScale = 1.06f,
                                                onOkAction = { onSelectSeason(season) },
                                            )
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) cs.primary else cs.surfaceVariant)
                                            .border(
                                                1.dp,
                                                if (isSelected) cs.primary else cs.outlineVariant,
                                                RoundedCornerShape(10.dp),
                                            )
                                            .clickable { onSelectSeason(season) }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                            .testTag("season_chip_$season"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = seasonLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (isSelected) cs.onPrimary else cs.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = episodesInSeason,
                        key = { _, ep -> "ep_${ep.season}_${ep.episode}_${ep.id}" },
                        contentType = { _, _ -> "episode" },
                    ) { index, episode ->
                        EpisodeRowCard(
                            episode = episode,
                            selected = episodeMatchesSelectedId(meta, episode, selectedEpisodeId),
                            onClick = { onSelectEpisode(episode) },
                            modifier = if (index == 0) Modifier.focusRequester(firstEpisodeFocus) else Modifier,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DedicatedSourcesScreen(
    meta: MetaItem,
    activeEpisode: VideoEpisode?,
    playerTitle: String,
    streamsState: StreamsUiState,
    subtitlesState: SubtitlesUiState,
    selectedSubtitle: SubtitleTrack?,
    activeDownload: DownloadedItem? = null,
    onSelectSubtitle: (SubtitleTrack?) -> Unit,
    onPlayStream: (ResolvedStream, String) -> Unit,
    onDownloadStream: (ResolvedStream) -> Unit = {},
    onRetryStreams: () -> Unit,
    onOpenAddons: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val hasStreams = streamsState is StreamsUiState.Success && streamsState.streams.isNotEmpty()
    val firstStreamFocus = rememberTvAutoFocus(
        triggerKey = "first_stream_${meta.id}_${activeEpisode?.id}_${hasStreams}",
        enabled = hasStreams,
    )
    val backButtonFocus = rememberTvAutoFocus(
        triggerKey = "sources_back_${meta.id}_${activeEpisode?.id}_${streamsState::class.simpleName}",
        enabled = !hasStreams,
    )

    val handleStreamActivation: (ResolvedStream) -> Unit = { stream ->
        // All streams (direct HTTP/HTTPS/MP4/M3U8, P2P/Magnet, or addon URLs) play 100% internally
        onPlayStream(stream, playerTitle)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .navigationBarsPadding(),
    ) {
        // Dedicated Sources Top Bar with clear "Voltar aos Episódios" / "Voltar aos Detalhes"
        Surface(
            color = cs.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isTvMode) 24.dp else 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .focusRequester(backButtonFocus)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(12.dp),
                                focusedScale = 1.05f,
                                isPreferredEntry = true,
                                onOkAction = onBack,
                            )
                            .testTag("sources_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = cs.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (meta.isEpisodic) strings.backToEpisodes else strings.backToDetails,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (streamsState is StreamsUiState.Success) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = strings.streamsOptionsCount(streamsState.streams.size),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                            )
                        }
                    }
                }
                HorizontalDivider(color = cs.outlineVariant)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Compact Selected Media / Episode Summary Header
            item(key = "sources_summary") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val isLiteMode = LocalIsTvLiteMode.current
                        Box(
                            modifier = Modifier
                                .width(if (activeEpisode != null) 108.dp else 66.dp)
                                .height(if (activeEpisode != null) 68.dp else 94.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isLiteMode) DetailLiteSurface else cs.surfaceContainerLowest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when {
                                    meta.isAnime -> Icons.Rounded.Animation
                                    meta.isSeries -> Icons.Rounded.Tv
                                    else -> Icons.Rounded.Movie
                                },
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                            )
                            val rawSummaryUrl = activeEpisode?.thumbnail ?: meta.poster ?: meta.background
                            val imageUrl = remember(rawSummaryUrl, isLiteMode) {
                                optimizeImageUrlForLite(rawSummaryUrl, isLiteMode, isBackdrop = false)
                            }
                            if (!imageUrl.isNullOrBlank()) {
                                val summaryReq = remember(imageUrl, isTvMode, isLiteMode, context) {
                                    ImageRequest.Builder(context)
                                        .data(imageUrl)
                                        .size(if (isLiteMode) 180 else 240, if (isLiteMode) 180 else 240)
                                        .precision(Precision.INEXACT)
                                        .bitmapConfig(if (isLiteMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
                                        .crossfade(!isTvMode && !isLiteMode)
                                        .build()
                                }
                                AsyncImage(
                                    model = summaryReq,
                                    contentDescription = playerTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.sourcesScreenTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                            )
                            Text(
                                text = meta.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (activeEpisode != null) {
                                Text(
                                    text = "T${activeEpisode.season} • Ep ${activeEpisode.episode}: ${activeEpisode.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                meta.displayYear?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "streams_panel") {
                StreamsPanel(
                    streamsState = streamsState,
                    activeDownload = activeDownload,
                    firstStreamFocusRequester = firstStreamFocus,
                    onActivateStream = handleStreamActivation,
                    onDownloadStream = onDownloadStream,
                    onRetry = onRetryStreams,
                    onOpenAddons = onOpenAddons,
                )
            }

            item(key = "subtitles_divider") {
                HorizontalDivider(color = cs.outlineVariant)
            }

            item(key = "subtitles_panel") {
                SubtitlesPanel(
                    subtitlesState = subtitlesState,
                    selectedSubtitle = selectedSubtitle,
                    onSelectSubtitle = onSelectSubtitle,
                )
            }
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: VideoEpisode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isLiteMode = LocalIsTvLiteMode.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = when {
            selected && isLiteMode -> DetailLiteSurface
            selected -> cs.primary.copy(alpha = 0.14f)
            isLiteMode -> DetailLiteBg
            else -> cs.surfaceContainerHigh
        },
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(
                shape = RoundedCornerShape(12.dp),
                focusedScale = 1.03f,
                onOkAction = onClick,
            )
            .border(
                width = 1.dp,
                color = if (selected) cs.primary else cs.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .testTag("episode_card_${episode.season}_${episode.episode}"),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLiteMode) DetailLiteSurface else cs.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) {
                val resolvedThumb = remember(episode.thumbnail, isLiteMode) {
                    optimizeImageUrlForLite(episode.thumbnail, isLiteMode, isBackdrop = true)
                }
                if (!resolvedThumb.isNullOrBlank()) {
                    val epCtx = LocalContext.current
                    val thumbReq = remember(resolvedThumb, isLiteMode, epCtx) {
                        ImageRequest.Builder(epCtx)
                            .data(resolvedThumb)
                            .size(if (isLiteMode) 192 else 256, if (isLiteMode) 108 else 144)
                            .precision(Precision.INEXACT)
                            .bitmapConfig(if (isLiteMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
                            .crossfade(!isLiteMode)
                            .build()
                    }
                    AsyncImage(
                        model = thumbReq,
                        contentDescription = episode.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (selected) cs.primary else cs.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "E${episode.episode}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${episode.episode}. ${episode.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                episode.overview?.let { ov ->
                    Text(
                        text = ov,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (selected) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun StreamsPanel(
    streamsState: StreamsUiState,
    activeDownload: DownloadedItem? = null,
    firstStreamFocusRequester: FocusRequester? = null,
    onActivateStream: (ResolvedStream) -> Unit,
    onDownloadStream: (ResolvedStream) -> Unit = {},
    onRetry: () -> Unit,
    onOpenAddons: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (streamsState) {
            StreamsUiState.Idle,
            StreamsUiState.Loading -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = cs.primary,
                        )
                        Text(
                            text = strings.streamsLoading,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                        )
                    }
                }
            }

            is StreamsUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = cs.error,
                            )
                            Text(
                                text = streamsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                            )
                        }
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, cs.outline),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = cs.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.retry, color = cs.onSurface)
                        }
                    }
                }
            }

            is StreamsUiState.Success -> {
                if (streamsState.streams.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Extension,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant,
                                )
                                Text(
                                    text = strings.streamsEmptyTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                )
                            }
                            Text(
                                text = if (streamsState.queriedAddonCount == 0) {
                                    strings.streamsEmptySubtitle
                                } else {
                                    strings.streamsEmptyQueried(streamsState.queriedAddonCount)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = onOpenAddons,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, cs.outline),
                                modifier = Modifier.testTag("detail_open_addons_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Extension,
                                    contentDescription = null,
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = strings.myAddons, color = cs.onSurface)
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        streamsState.streams.forEachIndexed { index, stream ->
                            StreamSourceCard(
                                stream = stream,
                                activeDownload = activeDownload,
                                onActivate = { onActivateStream(stream) },
                                onDownload = { onDownloadStream(stream) },
                                modifier = if (index == 0 && firstStreamFocusRequester != null) {
                                    Modifier.focusRequester(firstStreamFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamSourceCard(
    stream: ResolvedStream,
    activeDownload: DownloadedItem? = null,
    onActivate: () -> Unit,
    onDownload: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isMagnet = stream.isP2pPlayable && !stream.isDirectPlayable
    val canDownload = stream.isDirectPlayable || stream.isP2pPlayable

    val badgeColor = when (stream.kind) {
        StreamKind.HLS -> cs.secondary
        StreamKind.MP4, StreamKind.DIRECT -> EmeraldActive
        StreamKind.EXTERNAL -> cs.tertiary
        StreamKind.TORRENT -> cs.tertiary
    }

    val isSameDownloadedSource = activeDownload != null && (
        (!stream.url.isNullOrBlank() && activeDownload.sourceUrl == stream.url) ||
            (!stream.infoHash.isNullOrBlank() && activeDownload.infoHash == stream.infoHash)
        )

    Surface(
        onClick = onActivate,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.03f,
                onOkAction = onActivate,
            )
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
            .testTag(
                when {
                    stream.isDirectPlayable -> "play_stream_button"
                    isMagnet -> "play_magnet_stream_button"
                    else -> "open_external_stream_button"
                }
            ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = stream.kind.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                    )
                }
                Text(
                    text = stream.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(cs.primary.copy(alpha = 0.14f))
                        .border(1.dp, cs.primary.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "[${stream.addonName}]",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = stream.title,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurface.copy(alpha = 0.88f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = strings.streamAddonPrefix(stream.addonName),
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
            )

            if (isMagnet) {
                Text(
                    text = strings.streamMagnetChooserHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.tertiary,
                )
            }

            if (isSameDownloadedSource && activeDownload != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val statusLabel = when (activeDownload.status) {
                        DownloadStatus.COMPLETED -> "Baixado Offline ✓"
                        DownloadStatus.DOWNLOADING -> "Baixando ${activeDownload.progressPercent}%"
                        DownloadStatus.QUEUED -> "Na fila..."
                        DownloadStatus.PAUSED -> "Pausado (${activeDownload.progressPercent}%)"
                        DownloadStatus.FAILED -> activeDownload.errorMessage ?: "Falha no download"
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = when (activeDownload.status) {
                            DownloadStatus.COMPLETED -> EmeraldActive
                            DownloadStatus.FAILED -> cs.error
                            else -> cs.secondary
                        },
                    )
                    if (activeDownload.status == DownloadStatus.DOWNLOADING ||
                        activeDownload.status == DownloadStatus.PAUSED
                    ) {
                        LinearProgressIndicator(
                            progress = { activeDownload.progressFraction },
                            color = cs.primary,
                            trackColor = cs.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onActivate,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(
                            shape = RoundedCornerShape(9.dp),
                            focusedScale = 1.04f,
                            onOkAction = onActivate,
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isMagnet -> strings.p2pPlayInternal
                            else -> strings.streamPlay
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (canDownload) {
                    OutlinedButton(
                        onClick = onDownload,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSameDownloadedSource && activeDownload?.status == DownloadStatus.COMPLETED) {
                                EmeraldActive
                            } else {
                                cs.outline
                            },
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(9.dp),
                                focusedScale = 1.04f,
                                onOkAction = onDownload,
                            )
                            .testTag("download_stream_button"),
                    ) {
                        Icon(
                            imageVector = if (isSameDownloadedSource && activeDownload?.status == DownloadStatus.COMPLETED) {
                                Icons.Rounded.DownloadDone
                            } else {
                                Icons.Rounded.Download
                            },
                            contentDescription = strings.downloadOffline,
                            tint = if (isSameDownloadedSource && activeDownload?.status == DownloadStatus.COMPLETED) {
                                EmeraldActive
                            } else {
                                cs.onSurface
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSameDownloadedSource && activeDownload?.status == DownloadStatus.COMPLETED) {
                                "Salvo"
                            } else {
                                strings.downloadOffline
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(text: String, accent: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (accent) cs.primary.copy(alpha = 0.2f) else cs.surfaceVariant.copy(alpha = 0.9f))
            .border(
                1.dp,
                if (accent) cs.primary.copy(alpha = 0.55f) else cs.outlineVariant,
                RoundedCornerShape(6.dp),
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onBackground,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitlesPanel(
    subtitlesState: SubtitlesUiState,
    selectedSubtitle: SubtitleTrack?,
    onSelectSubtitle: (SubtitleTrack?) -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Subtitles,
                    contentDescription = null,
                    tint = EmeraldActive,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = strings.subtitlesTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground,
                )
            }
            if (subtitlesState is SubtitlesUiState.Success && subtitlesState.subtitles.isNotEmpty()) {
                Text(
                    text = strings.subtitlesAvailableCount(subtitlesState.subtitles.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        when (subtitlesState) {
            SubtitlesUiState.Idle,
            SubtitlesUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceVariant)
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = EmeraldActive,
                    )
                    Text(
                        text = strings.subtitlesLoading,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface,
                    )
                }
            }

            is SubtitlesUiState.Error -> {
                Text(
                    text = subtitlesState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }

            is SubtitlesUiState.Success -> {
                if (subtitlesState.subtitles.isEmpty()) {
                    Text(
                        text = strings.subtitlesEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val noneSelected = selectedSubtitle == null
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (noneSelected) cs.surfaceContainerHighest else cs.surfaceVariant)
                                .border(
                                    1.dp,
                                    if (noneSelected) cs.primary else cs.outlineVariant,
                                    RoundedCornerShape(9.dp),
                                )
                                .clickable { onSelectSubtitle(null) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.subtitlesNoneSelected,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (noneSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (noneSelected) cs.onBackground else cs.onSurfaceVariant,
                            )
                        }

                        subtitlesState.subtitles.take(12).forEach { sub ->
                            val isSelected = selectedSubtitle?.id == sub.id
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (isSelected) EmeraldActive.copy(alpha = 0.22f) else cs.surfaceContainerHigh
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) EmeraldActive else cs.outlineVariant,
                                        RoundedCornerShape(9.dp),
                                    )
                                    .clickable { onSelectSubtitle(sub) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${sub.displayLang} • ${sub.addonName}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
