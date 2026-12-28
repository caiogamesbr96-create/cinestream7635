package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.data.model.CatalogSection
import com.example.data.model.ContinueWatchingEntry
import com.example.data.model.FavoriteItem
import android.graphics.Bitmap
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.data.model.MetaItem
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ImdbGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.util.LocalIsTvLiteMode
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.TvFocusGroup
import com.example.ui.util.optimizeImageUrlForLite
import com.example.ui.util.tvFocusHighlight
import kotlinx.coroutines.delay

private val LiteBgDark = Color(0xFF0F172A)
private val LiteSurfaceDark = Color(0xFF1E293B)

@Composable
fun RotatingHeroBanner(
    items: List<MetaItem>,
    isFavorite: (MetaItem) -> Boolean,
    onOpenDetail: (MetaItem) -> Unit,
    onToggleFavorite: (MetaItem) -> Unit,
    bannerHeight: Dp? = null,
    modifier: Modifier = Modifier,
) {
    val safeItems = remember(items) { items.take(5) }
    if (safeItems.isEmpty()) return
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current
    val pagerState = rememberPagerState(pageCount = { safeItems.size })

    LaunchedEffect(safeItems.size, isLiteMode) {
        if (safeItems.size <= 1 || isLiteMode) return@LaunchedEffect
        while (true) {
            delay(6_000L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % safeItems.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    val resolvedHeight = bannerHeight ?: if (isTvMode) 232.dp else 400.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(resolvedHeight)
            .testTag("hero_spotlight_banner"),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = safeItems[page]
            val fav = isFavorite(item)
            HeroSpotlightSlide(
                item = item,
                isFavorite = fav,
                myListLabel = if (fav) strings.myListAdded else strings.myListAdd,
                onOpenDetail = { onOpenDetail(item) },
                onToggleFavorite = { onToggleFavorite(item) },
            )
        }

        if (safeItems.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(safeItems.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (selected) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) cs.primary else cs.onBackground.copy(alpha = 0.35f))
                    )
                }
            }
        }
    }
}

@Composable
fun HeroSpotlightBanner(
    item: MetaItem,
    onOpenDetail: (MetaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isTvMode = LocalIsTvMode.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isTvMode) 232.dp else 390.dp)
            .testTag("hero_spotlight_banner"),
    ) {
        HeroSpotlightSlide(
            item = item,
            isFavorite = false,
            myListLabel = strings.detailsLabel,
            onOpenDetail = { onOpenDetail(item) },
            onToggleFavorite = { onOpenDetail(item) },
        )
    }
}

@Composable
private fun HeroSpotlightSlide(
    item: MetaItem,
    isFavorite: Boolean,
    myListLabel: String,
    onOpenDetail: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current

    val context = LocalContext.current
    val rawHeroUrl = item.background ?: item.poster
    val heroImageUrl = remember(rawHeroUrl, isLiteMode) {
        optimizeImageUrlForLite(rawHeroUrl, isLiteMode, isBackdrop = true)
    }
    val heroImageRequest = remember(heroImageUrl, isTvMode, isLiteMode, context) {
        ImageRequest.Builder(context)
            .data(heroImageUrl)
            .size(if (isLiteMode) 640 else 960, if (isLiteMode) 360 else 540)
            .precision(Precision.INEXACT)
            .bitmapConfig(if (isLiteMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
            .crossfade(!isTvMode && !isLiteMode)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isLiteMode) {
                    Modifier.background(LiteBgDark)
                } else {
                    Modifier.background(Brush.linearGradient(listOf(cs.surfaceVariant, cs.background)))
                }
            )
            .clickable(onClick = onOpenDetail),
    ) {
        if (!heroImageUrl.isNullOrBlank()) {
            AsyncImage(
                model = heroImageRequest,
                contentDescription = item.name,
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
                            0.0f to cs.background.copy(alpha = 0.72f),
                            0.32f to Color.Transparent,
                            0.68f to cs.background.copy(alpha = 0.80f),
                            1.0f to cs.background,
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to cs.background.copy(alpha = 0.82f),
                            0.65f to Color.Transparent,
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = if (isTvMode) 520.dp else 560.dp)
                .then(
                    if (isLiteMode) {
                        Modifier
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(LiteBgDark)
                            .border(1.dp, LiteSurfaceDark, RoundedCornerShape(10.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    } else {
                        Modifier.padding(
                            horizontal = if (isTvMode) 24.dp else 20.dp,
                            vertical = if (isTvMode) 14.dp else 22.dp,
                        )
                    }
                ),
            verticalArrangement = Arrangement.spacedBy(if (isTvMode) 5.dp else 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(cs.primary)
                        .padding(horizontal = if (isTvMode) 7.dp else 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = strings.featuredBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isTvMode) 10.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = cs.onPrimary,
                    )
                }
                item.displayRating?.let { rating -> RatingPill(rating = rating, compact = isTvMode) }
                item.displayYear?.let { year ->
                    Text(
                        text = year,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (isTvMode) 12.sp else 13.sp,
                        ),
                        color = cs.onBackground,
                    )
                }
                Text(
                    text = when {
                        item.isAnime -> strings.filterAnimeLabel
                        item.isSeries -> strings.filterSeriesLabel
                        else -> strings.filterMovieLabel
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (isTvMode) 12.sp else 13.sp,
                    ),
                    color = cs.onSurfaceVariant,
                )
            }

            Text(
                text = item.name,
                style = if (isTvMode) {
                    MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                } else {
                    MaterialTheme.typography.displaySmall
                },
                color = cs.onBackground,
                maxLines = if (isTvMode) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )

            item.description?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = if (isTvMode) 17.sp else 19.sp,
                    ),
                    color = cs.onBackground.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(if (isTvMode) 2.dp else 4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenDetail,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    contentPadding = if (isTvMode) {
                        PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    } else {
                        PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                    },
                    modifier = Modifier
                        .tvFocusHighlight(
                            shape = RoundedCornerShape(9.dp),
                            focusedScale = 1.05f,
                            focusGroup = TvFocusGroup.CONTENT,
                            isPreferredEntry = true,
                            onOkAction = onOpenDetail,
                        )
                        .testTag("hero_watch_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(if (isTvMode) 17.dp else 20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.watchNow,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                OutlinedButton(
                    onClick = onToggleFavorite,
                    shape = RoundedCornerShape(9.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isFavorite) cs.primary else cs.outline,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = when {
                            isFavorite -> cs.primaryContainer
                            isLiteMode -> LiteSurfaceDark
                            else -> cs.surface.copy(alpha = 0.78f)
                        },
                        contentColor = cs.onSurface,
                    ),
                    contentPadding = if (isTvMode) {
                        PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    } else {
                        PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    },
                    modifier = Modifier
                        .tvFocusHighlight(
                            shape = RoundedCornerShape(9.dp),
                            focusedScale = 1.05f,
                            focusGroup = TvFocusGroup.CONTENT,
                            onOkAction = onToggleFavorite,
                        )
                        .testTag("hero_my_list_button"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(if (isTvMode) 16.dp else 18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = myListLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun CatalogCarouselSection(
    section: CatalogSection,
    onItemClick: (MetaItem) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    cardWidth: Dp = 138.dp,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current
    val rowState = rememberLazyListState()
    val horizontalPad = if (isTvMode) 24.dp else 16.dp

    // In TV Box Lite mode, cap initial row cards to 12 and expand by +12 when remote reaches the end
    var visibleCount by remember(section.key, isLiteMode) {
        mutableIntStateOf(if (isLiteMode) 12 else Int.MAX_VALUE)
    }
    val displayItems = remember(section.items, visibleCount) {
        if (visibleCount < section.items.size) section.items.take(visibleCount) else section.items
    }

    val shouldExpandLocalWindow by remember(displayItems.size, section.items.size, visibleCount) {
        derivedStateOf {
            visibleCount < section.items.size &&
                (rowState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= (displayItems.size - 2).coerceAtLeast(0)
        }
    }

    LaunchedEffect(shouldExpandLocalWindow) {
        if (shouldExpandLocalWindow) {
            visibleCount += 12
        }
    }

    val shouldLoadMore by remember(displayItems.size, section.items.size, visibleCount, section.hasMore, section.isLoadingMore) {
        derivedStateOf {
            val total = rowState.layoutInfo.totalItemsCount
            val lastVisible = rowState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            visibleCount >= section.items.size &&
                section.hasMore &&
                !section.isLoadingMore &&
                total > 0 &&
                lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && section.items.isNotEmpty()) {
            onLoadMore()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = if (isTvMode) 8.dp else 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(if (isTvMode) 15.dp else 18.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                )
                Text(
                    text = section.displayTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = if (isTvMode) 15.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = cs.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (section.items.isNotEmpty()) {
                    "${strings.itemsCount(section.items.size)} • ${section.addonName}"
                } else {
                    section.addonName
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (isTvMode) 11.sp else 10.sp,
                ),
                color = cs.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.height(if (isTvMode) 6.dp else 12.dp))

        when {
            section.isLoading -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(6) { PosterSkeletonCard(width = cardWidth) }
                }
            }
            section.errorMessage != null -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = section.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, cs.outline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = cs.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.retry,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }
            section.items.isEmpty() -> {
                Text(
                    text = strings.catalogEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            else -> {
                LazyRow(
                    state = rowState,
                    contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = displayItems,
                        key = { "${section.key}:${it.type}:${it.id}" },
                        contentType = { "poster" },
                    ) { item ->
                        MediaPosterCard(
                            item = item,
                            onClick = { onItemClick(item) },
                            modifier = Modifier.width(cardWidth),
                        )
                    }

                    if (visibleCount < section.items.size || section.hasMore || section.isLoadingMore) {
                        item(key = "${section.key}:load_more", contentType = "load_more") {
                            LoadMorePosterCard(
                                width = cardWidth,
                                isLoading = section.isLoadingMore,
                                label = if (section.isLoadingMore) strings.loadingMore else strings.loadMore,
                                onClick = {
                                    if (visibleCount < section.items.size) {
                                        visibleCount += 12
                                    } else {
                                        onLoadMore()
                                    }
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
private fun LoadMorePosterCard(
    width: Dp,
    isLoading: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.width(width)) {
        Surface(
            onClick = onClick,
            enabled = !isLoading,
            shape = RoundedCornerShape(12.dp),
            color = cs.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                .border(1.dp, cs.outline, RoundedCornerShape(12.dp))
                .testTag("carousel_load_more_card"),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(12.dp),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = cs.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(cs.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = label,
                            tint = cs.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun MediaPosterCard(
    item: MetaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = if (isTvMode || isLiteMode) {
        1f
    } else {
        val isPressed by interactionSource.collectIsPressedAsState()
        val animated by animateFloatAsState(
            targetValue = if (isPressed) 0.96f else 1f,
            animationSpec = spring(stiffness = 600f),
            label = "poster_scale",
        )
        animated
    }
    val resolvedPoster = remember(item.poster, isLiteMode) {
        optimizeImageUrlForLite(item.poster, isLiteMode, isBackdrop = false)
    }
    val imageRequest = remember(resolvedPoster, isTvMode, isLiteMode, context) {
        ImageRequest.Builder(context)
            .data(resolvedPoster)
            .size(if (isLiteMode) 210 else 320, if (isLiteMode) 315 else 480)
            .precision(Precision.INEXACT)
            .bitmapConfig(if (isLiteMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
            .crossfade(!isTvMode && !isLiteMode)
            .build()
    }

    Column(
        modifier = modifier
            .tvFocusHighlight(
                shape = RoundedCornerShape(10.dp),
                focusedScale = 1.05f,
                focusGroup = TvFocusGroup.CONTENT,
                onOkAction = onClick,
            )
            .then(
                if (!isTvMode && !isLiteMode) {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = cs.primary.copy(alpha = 0.25f)),
                onClick = onClick,
            )
            .testTag("poster_card_${item.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isLiteMode) LiteSurfaceDark else cs.surfaceContainerHigh)
                .border(1.dp, cs.outlineVariant.copy(alpha = if (isLiteMode) 1f else 0.8f), RoundedCornerShape(12.dp)),
        ) {
            if (resolvedPoster.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isLiteMode) {
                                Modifier.background(LiteSurfaceDark)
                            } else {
                                Modifier.background(Brush.verticalGradient(listOf(cs.surfaceVariant, cs.background)))
                            }
                        )
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = when {
                                item.isAnime -> Icons.Rounded.Animation
                                item.isSeries -> Icons.Rounded.Tv
                                else -> Icons.Rounded.Movie
                            },
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            item.displayRating?.let { rating ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                ) {
                    RatingPill(rating = rating, compact = true)
                }
            }

            item.displayYear?.let { year ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .then(
                            if (isLiteMode) {
                                Modifier.background(LiteBgDark)
                            } else {
                                Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.72f))
                                    )
                                )
                            }
                        )
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = year,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.titleSmall,
            color = cs.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
fun RatingPill(
    rating: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isLiteMode = LocalIsTvLiteMode.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isLiteMode) LiteBgDark else ObsidianBlack.copy(alpha = 0.84f))
            .border(1.dp, ImdbGold.copy(alpha = if (isLiteMode) 0.9f else 0.55f), RoundedCornerShape(6.dp))
            .padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 2.dp else 3.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = ImdbGold,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp),
        )
        Text(
            text = rating,
            style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium)
                .copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun PosterSkeletonCard(width: Dp) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.width(width)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(cs.surfaceContainerHigh, cs.surfaceVariant)))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(cs.surfaceVariant)
        )
    }
}

@Composable
fun ContinueWatchingRow(
    entries: List<ContinueWatchingEntry>,
    onResume: (ContinueWatchingEntry) -> Unit,
    onRemove: (String) -> Unit,
    cardWidth: Dp = 148.dp,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current
    val horizontalPad = if (isTvMode) 24.dp else 16.dp
    val resolvedCardWidth = if (isTvMode) 180.dp else cardWidth
    val rowState = rememberLazyListState()
    var visibleCount by remember(entries.size, isLiteMode) {
        mutableIntStateOf(if (isLiteMode) 12 else Int.MAX_VALUE)
    }
    val displayEntries = remember(entries, visibleCount) {
        if (visibleCount < entries.size) entries.take(visibleCount) else entries
    }
    val shouldRevealMore by remember(displayEntries.size, entries.size, visibleCount) {
        derivedStateOf {
            visibleCount < entries.size &&
                (rowState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= (displayEntries.size - 2).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldRevealMore) {
        if (shouldRevealMore) visibleCount += 12
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = if (isTvMode) 6.dp else 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (isTvMode) 15.dp else 18.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
            )
            Text(
                text = "Continuar Assistindo",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = if (isTvMode) 15.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = cs.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${entries.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(if (isTvMode) 6.dp else 12.dp))

        val context = LocalContext.current
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = displayEntries,
                key = { "cw_${it.key}" },
                contentType = { "continue_watching" },
            ) { entry ->
                Column(
                    modifier = Modifier
                        .width(resolvedCardWidth)
                        .tvFocusHighlight(
                            shape = RoundedCornerShape(10.dp),
                            focusedScale = 1.05f,
                            focusGroup = TvFocusGroup.CONTENT,
                            onOkAction = { onResume(entry) },
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onResume(entry) }
                        .testTag("continue_card_${entry.mediaId}"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isTvMode) {
                                    Modifier.height(102.dp)
                                } else {
                                    Modifier.aspectRatio(2f / 3f)
                                }
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isLiteMode) LiteSurfaceDark else cs.surfaceContainerHigh)
                            .border(1.dp, cs.outlineVariant.copy(alpha = if (isLiteMode) 1f else 0.85f), RoundedCornerShape(10.dp)),
                    ) {
                        val rawImageModel = if (isTvMode) {
                            entry.background ?: entry.poster
                        } else {
                            entry.poster ?: entry.background
                        }
                        val imageModel = remember(rawImageModel, isLiteMode, isTvMode) {
                            optimizeImageUrlForLite(rawImageModel, isLiteMode, isBackdrop = isTvMode)
                        }
                        if (!imageModel.isNullOrBlank()) {
                            val cwRequest = remember(imageModel, isTvMode, isLiteMode, context) {
                                ImageRequest.Builder(context)
                                    .data(imageModel)
                                    .size(
                                        if (isLiteMode) 240 else if (isTvMode) 360 else 280,
                                        if (isLiteMode) 136 else if (isTvMode) 204 else 420,
                                    )
                                    .precision(Precision.INEXACT)
                                    .bitmapConfig(if (isLiteMode) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
                                    .crossfade(!isTvMode && !isLiteMode)
                                    .build()
                            }
                            AsyncImage(
                                model = cwRequest,
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (entry.mediaType == "series") Icons.Rounded.Tv else Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }

                        // Gradient scrim at bottom for progress bar contrast (omitted in Lite mode)
                        if (!isLiteMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.88f))
                                        )
                                    )
                            )
                        }

                        // Center play icon indicator
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isLiteMode) LiteBgDark else ObsidianBlack.copy(alpha = 0.65f))
                                .border(1.5.dp, Color.White.copy(alpha = if (isLiteMode) 1f else 0.85f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Continuar",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        // Episode tag (e.g. T1:E4)
                        entry.episodeBadge?.let { badge ->
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cs.primary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimary,
                                )
                            }
                        }

                        // Discrete remove "X" button (48.dp touch target)
                        IconButton(
                            onClick = { onRemove(entry.key) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .tvFocusHighlight(
                                    shape = CircleShape,
                                    focusedScale = 1.1f,
                                    focusGroup = TvFocusGroup.CONTENT,
                                    onOkAction = { onRemove(entry.key) },
                                )
                                .testTag("remove_continue_${entry.mediaId}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (isLiteMode) LiteBgDark else ObsidianBlack.copy(alpha = 0.72f))
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remover de Continuar Assistindo",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }

                        // Colored progress bar at bottom of cover
                        LinearProgressIndicator(
                            progress = { entry.progressFraction },
                            color = cs.primary,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(4.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildString {
                        entry.episodeBadge?.let { append("$it • ") }
                        val pct = (entry.progressFraction * 100f).toInt()
                        if (pct > 0) append("$pct%") else append("Retomar")
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun FavoritesRow(
    favorites: List<FavoriteItem>,
    onItemClick: (MetaItem) -> Unit,
    cardWidth: Dp = 134.dp,
    modifier: Modifier = Modifier,
) {
    if (favorites.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current
    val horizontalPad = if (isTvMode) 24.dp else 16.dp
    val rowState = rememberLazyListState()
    var visibleCount by remember(favorites.size, isLiteMode) {
        mutableIntStateOf(if (isLiteMode) 12 else Int.MAX_VALUE)
    }
    val displayFavs = remember(favorites, visibleCount) {
        if (visibleCount < favorites.size) favorites.take(visibleCount) else favorites
    }
    val shouldRevealMore by remember(displayFavs.size, favorites.size, visibleCount) {
        derivedStateOf {
            visibleCount < favorites.size &&
                (rowState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= (displayFavs.size - 2).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldRevealMore) {
        if (shouldRevealMore) visibleCount += 12
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = if (isTvMode) 6.dp else 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(if (isTvMode) 16.dp else 18.dp),
            )
            Text(
                text = "Meus Favoritos",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = if (isTvMode) 15.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = cs.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${favorites.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(if (isTvMode) 6.dp else 10.dp))
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = displayFavs,
                key = { "fav_${it.uniqueKey}" },
                contentType = { "favorite_poster" },
            ) { fav ->
                MediaPosterCard(
                    item = fav.toMetaItem(),
                    onClick = { onItemClick(fav.toMetaItem()) },
                    modifier = Modifier.width(cardWidth),
                )
            }
        }
    }
}
