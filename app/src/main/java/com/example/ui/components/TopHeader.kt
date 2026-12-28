package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.data.model.HomeFilter
import com.example.data.model.ViewingProfile
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import com.example.ui.util.tvFocusHighlight

@Composable
fun TopHeader(
    activeFilter: HomeFilter,
    searchQuery: String,
    isSearchActive: Boolean,
    isFiltersPanelOpen: Boolean,
    activeFilterCount: Int,
    activeAddonCount: Int,
    activeDownloadCount: Int = 0,
    activeProfile: ViewingProfile?,
    onOpenProfiles: () -> Unit,
    onSelectFilter: (HomeFilter) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onToggleFiltersPanel: () -> Unit,
    onSurpriseMe: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenAddons: () -> Unit,
    onOpenSettings: () -> Unit,
    isWideLayout: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        cs.background.copy(alpha = 0.97f),
                        cs.background.copy(alpha = 0.90f),
                        cs.background.copy(alpha = 0.0f),
                    )
                )
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Brand wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .then(if (isWideLayout) Modifier else Modifier.weight(1f))
                    .padding(end = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isWideLayout) 32.dp else 28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(cs.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = cs.onPrimary,
                        modifier = Modifier.size(if (isWideLayout) 20.dp else 18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.appName,
                    style = (if (isWideLayout) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium)
                        .copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isWideLayout) {
                DarkSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onClear = onClearSearch,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .widthIn(max = 420.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                if (!isWideLayout) {
                    IconButton(
                        onClick = { onToggleSearch(!isSearchActive) },
                        modifier = Modifier.testTag("toggle_search_button"),
                    ) {
                        Icon(
                            imageVector = if (isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = if (isSearchActive) strings.close else strings.searchPlaceholder,
                            tint = cs.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFiltersPanel,
                    modifier = Modifier.testTag("toggle_filters_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = strings.filtersToggle,
                            tint = if (isFiltersPanelOpen || activeFilterCount > 0) cs.primary else cs.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                        if (activeFilterCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(start = 13.dp, bottom = 13.dp)
                                    .heightIn(min = 16.dp)
                                    .clip(CircleShape)
                                    .background(cs.primary)
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = activeFilterCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimary,
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onSurpriseMe,
                    modifier = Modifier.testTag("surprise_me_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = strings.surpriseMe,
                        tint = cs.tertiary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                IconButton(
                    onClick = onOpenProfiles,
                    modifier = Modifier.testTag("open_profiles_button"),
                ) {
                    val avatarAccent = activeProfile?.let {
                        Color(it.themePreferences.accentColorArgb.toInt())
                    } ?: cs.primary
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(avatarAccent)
                            .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = profileAvatarIcon(activeProfile?.avatar ?: com.example.data.model.ProfileAvatar.MOVIE),
                            contentDescription = "Trocar perfil (${activeProfile?.name.orEmpty()})",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settingsTitle,
                        tint = cs.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        if (!isWideLayout) {
            AnimatedVisibility(
                visible = isSearchActive || searchQuery.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                DarkSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onClear = onClearSearch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Scrollable filter pills left (including "Feitos por Fãs") + Puzzle-piece Addons icon directly below Settings right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HomeFilter.entries.forEach { filter ->
                    val selected = filter == activeFilter
                    val isAnimes = filter == HomeFilter.ANIMES
                    val isFanMade = filter == HomeFilter.FAN_MADE
                    val isDownloads = filter == HomeFilter.DOWNLOADS
                    val label = when (filter) {
                        HomeFilter.HOME -> strings.navHome
                        HomeFilter.MOVIES -> strings.navMovies
                        HomeFilter.SERIES -> strings.navSeries
                        HomeFilter.ANIMES -> strings.navAnimes
                        HomeFilter.FAN_MADE -> strings.navFanMade
                        HomeFilter.DOWNLOADS -> strings.navDownloads
                    }
                    val bgColor = when {
                        selected && isFanMade -> AmberWarning
                        selected -> cs.primary
                        else -> cs.surfaceVariant.copy(alpha = 0.9f)
                    }
                    val borderColor = when {
                        selected && isFanMade -> AmberWarning
                        selected -> cs.primary
                        isFanMade -> AmberWarning.copy(alpha = 0.55f)
                        else -> cs.outlineVariant
                    }
                    val fgColor = when {
                        selected && isFanMade -> Color(0xFF111827)
                        selected -> cs.onPrimary
                        else -> cs.onSurface
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(bgColor)
                            .border(width = 1.dp, color = borderColor, shape = CircleShape)
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (isAnimes) {
                                Icon(
                                    imageVector = Icons.Rounded.Animation,
                                    contentDescription = null,
                                    tint = if (selected) cs.onPrimary else cs.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            } else if (isFanMade) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (selected) Color(0xFF111827) else cs.tertiary,
                                    modifier = Modifier.size(15.dp),
                                )
                            } else if (isDownloads) {
                                Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = null,
                                    tint = if (selected) cs.onPrimary else cs.secondary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = if (isDownloads && activeDownloadCount > 0) "$label ($activeDownloadCount)" else label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = fgColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onOpenAddons,
                modifier = Modifier.testTag("my_addons_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = strings.myAddons,
                        tint = cs.onBackground,
                        modifier = Modifier.size(23.dp),
                    )
                    if (activeAddonCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(start = 14.dp, bottom = 14.dp)
                                .heightIn(min = 16.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = activeAddonCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DarkSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.02f)
            .clip(RoundedCornerShape(12.dp))
            .background(cs.surfaceVariant)
            .border(1.dp, cs.outline, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = strings.searchPlaceholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                cursorBrush = SolidColor(cs.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                    .testTag("clear_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.clearSearch,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
