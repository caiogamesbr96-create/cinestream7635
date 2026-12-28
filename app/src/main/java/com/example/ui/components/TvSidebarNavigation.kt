package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.BuildConfig
import com.example.data.model.HomeFilter
import com.example.data.model.ProfileAvatar
import com.example.data.model.ViewingProfile
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import com.example.ui.util.LocalIsTvLiteMode
import com.example.ui.util.TvFocusGroup
import com.example.ui.util.tvFocusHighlight

private val SidebarLiteBg = Color(0xFF0F172A)
private val SidebarLiteSurface = Color(0xFF1E293B)

@Composable
fun TvSidebarNavigation(
    activeFilter: HomeFilter,
    isSearchActive: Boolean,
    isFiltersPanelOpen: Boolean,
    activeFilterCount: Int,
    activeAddonCount: Int,
    activeDownloadCount: Int,
    activeProfile: ViewingProfile?,
    onOpenProfiles: () -> Unit,
    onSelectFilter: (HomeFilter) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onToggleFiltersPanel: () -> Unit,
    onSurpriseMe: () -> Unit,
    onOpenAddons: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isLiteMode = LocalIsTvLiteMode.current
    var isExpanded by remember { mutableStateOf(false) }

    val sidebarWidth = if (isLiteMode) {
        if (isExpanded) 180.dp else 56.dp
    } else {
        val animated by animateDpAsState(
            targetValue = if (isExpanded) 180.dp else 56.dp,
            animationSpec = spring(stiffness = 460f, dampingRatio = 0.85f),
            label = "tv_sidebar_width",
        )
        animated
    }

    val sidebarBg = if (isLiteMode) SidebarLiteBg else cs.surface.copy(alpha = 0.97f)
    val dividerColor = if (isLiteMode) SidebarLiteSurface else cs.outlineVariant.copy(alpha = 0.55f)

    Column(
        modifier = modifier
            .zIndex(if (isExpanded) 20f else 10f)
            .fillMaxHeight()
            .width(sidebarWidth)
            .background(sidebarBg)
            .border(width = 1.dp, color = dividerColor)
            .onFocusChanged { focusState ->
                isExpanded = focusState.hasFocus
            }
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = if (isExpanded) 10.dp else 8.dp,
                vertical = 14.dp,
            )
            .testTag("tv_sidebar_navigation"),
        horizontalAlignment = if (isExpanded) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Brand Logo
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isExpanded) Arrangement.spacedBy(8.dp) else Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isExpanded) 6.dp else 0.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(cs.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = cs.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (isExpanded) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Profile selector button
        val avatarAccent = activeProfile?.let {
            Color(it.themePreferences.accentColorArgb.toInt())
        } ?: cs.primary
        val profileShape = if (isExpanded) RoundedCornerShape(10.dp) else CircleShape
        Row(
            modifier = Modifier
                .then(if (isExpanded) Modifier.fillMaxWidth() else Modifier.size(38.dp))
                .tvFocusHighlight(
                    shape = profileShape,
                    focusColor = avatarAccent,
                    focusedScale = 1.05f,
                    filledGlow = !isLiteMode,
                    focusGroup = TvFocusGroup.SIDEBAR,
                    onOkAction = onOpenProfiles,
                )
                .clip(profileShape)
                .background(if (isLiteMode) SidebarLiteSurface else cs.surfaceVariant.copy(alpha = 0.72f))
                .clickable(onClick = onOpenProfiles)
                .padding(horizontal = if (isExpanded) 8.dp else 0.dp, vertical = if (isExpanded) 6.dp else 0.dp)
                .testTag("tv_sidebar_profiles"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isExpanded) Arrangement.spacedBy(8.dp) else Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(avatarAccent)
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = profileAvatarIcon(activeProfile?.avatar ?: ProfileAvatar.MOVIE),
                    contentDescription = "Perfil ${activeProfile?.name.orEmpty()}",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
            if (isExpanded) {
                Text(
                    text = activeProfile?.name ?: "Principal",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Quick search & filter triggers
        TvSidebarItem(
            label = if (isSearchActive) "Fechar" else "Buscar",
            icon = if (isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
            selected = isSearchActive,
            isExpanded = isExpanded,
            isLiteMode = isLiteMode,
            badgeText = null,
            accentColor = cs.primary,
            onClick = { onToggleSearch(!isSearchActive) },
            testTag = "tv_sidebar_search",
        )

        TvSidebarItem(
            label = "Filtros",
            icon = Icons.Rounded.Tune,
            selected = isFiltersPanelOpen,
            isExpanded = isExpanded,
            isLiteMode = isLiteMode,
            badgeText = activeFilterCount.takeIf { it > 0 }?.toString(),
            accentColor = cs.primary,
            onClick = onToggleFiltersPanel,
            testTag = "tv_sidebar_filters",
        )

        HorizontalDivider(
            color = dividerColor,
            modifier = Modifier.padding(vertical = 4.dp),
        )

        // Primary destinations
        HomeFilter.entries.forEach { filter ->
            val selected = filter == activeFilter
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
            val icon = when (filter) {
                HomeFilter.HOME -> Icons.Rounded.Home
                HomeFilter.MOVIES -> Icons.Rounded.Movie
                HomeFilter.SERIES -> Icons.Rounded.Tv
                HomeFilter.ANIMES -> Icons.Rounded.Animation
                HomeFilter.FAN_MADE -> Icons.Rounded.AutoAwesome
                HomeFilter.DOWNLOADS -> Icons.Rounded.DownloadDone
            }
            val accent = when {
                isFanMade -> AmberWarning
                isDownloads -> cs.secondary
                else -> cs.primary
            }
            TvSidebarItem(
                label = label,
                icon = icon,
                selected = selected,
                isExpanded = isExpanded,
                isLiteMode = isLiteMode,
                badgeText = if (isDownloads && activeDownloadCount > 0) activeDownloadCount.toString() else null,
                accentColor = accent,
                isPreferredSidebarTarget = selected,
                onClick = { onSelectFilter(filter) },
                testTag = "tv_sidebar_filter_${filter.name.lowercase()}",
            )
        }

        HorizontalDivider(
            color = dividerColor,
            modifier = Modifier.padding(vertical = 4.dp),
        )

        // Secondary utilities
        TvSidebarItem(
            label = strings.surpriseMe,
            icon = Icons.Rounded.Casino,
            selected = false,
            isExpanded = isExpanded,
            isLiteMode = isLiteMode,
            badgeText = null,
            accentColor = cs.tertiary,
            onClick = onSurpriseMe,
            testTag = "tv_sidebar_surprise",
        )

        TvSidebarItem(
            label = "Addons",
            icon = Icons.Rounded.Extension,
            selected = false,
            isExpanded = isExpanded,
            isLiteMode = isLiteMode,
            badgeText = activeAddonCount.takeIf { it > 0 }?.toString(),
            accentColor = cs.primary,
            onClick = onOpenAddons,
            testTag = "tv_sidebar_addons",
        )

        TvSidebarItem(
            label = "Ajustes",
            icon = Icons.Rounded.Settings,
            selected = false,
            isExpanded = isExpanded,
            isLiteMode = isLiteMode,
            badgeText = null,
            accentColor = cs.primary,
            onClick = onOpenSettings,
            testTag = "tv_sidebar_settings",
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = if (isExpanded) "CineStream v${BuildConfig.VERSION_NAME}" else "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = cs.onSurfaceVariant.copy(alpha = 0.7f),
            maxLines = 1,
            modifier = Modifier
                .padding(horizontal = if (isExpanded) 10.dp else 2.dp, vertical = 4.dp)
                .testTag("tv_sidebar_version_text"),
        )
    }
}

@Composable
private fun TvSidebarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isExpanded: Boolean,
    isLiteMode: Boolean,
    badgeText: String?,
    accentColor: Color,
    isPreferredSidebarTarget: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    val shape = if (isExpanded) RoundedCornerShape(10.dp) else CircleShape
    val bgColor = when {
        selected && isLiteMode -> SidebarLiteSurface
        selected -> accentColor.copy(alpha = 0.28f)
        else -> Color.Transparent
    }
    val iconColor = if (selected) Color.White else cs.onSurfaceVariant
    val textColor = if (selected) Color.White else cs.onSurface

    Row(
        modifier = Modifier
            .then(
                if (isExpanded) {
                    Modifier.fillMaxWidth().height(38.dp)
                } else {
                    Modifier.size(38.dp)
                }
            )
            .tvFocusHighlight(
                shape = shape,
                focusColor = accentColor,
                focusedScale = 1.05f,
                filledGlow = !isLiteMode,
                focusGroup = TvFocusGroup.SIDEBAR,
                isPreferredEntry = isPreferredSidebarTarget,
                onOkAction = onClick,
            )
            .clip(shape)
            .background(bgColor)
            .then(
                if (selected) {
                    Modifier.border(1.2.dp, accentColor, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (isExpanded) 10.dp else 0.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isExpanded) Arrangement.spacedBy(10.dp) else Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(19.dp),
        )
        if (isExpanded) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = cs.onPrimary,
                    )
                }
            }
        }
    }
}
