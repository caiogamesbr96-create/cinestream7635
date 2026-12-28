package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdvancedFilterState
import com.example.data.model.GenreOption
import com.example.data.model.SortOption
import com.example.data.model.TypeFilterOption
import com.example.data.model.YearFilterOption
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.tvFocusHighlight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedFilterBar(
    isExpanded: Boolean,
    filters: AdvancedFilterState,
    onUpdateFilters: ((AdvancedFilterState) -> AdvancedFilterState) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current

    AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isTvMode) 24.dp else 16.dp, vertical = 6.dp)
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp))
                .testTag("advanced_filter_panel"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = strings.filtersTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                    }
                    if (filters.hasActiveFilters()) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.05f)
                                .testTag("clear_advanced_filters_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ClearAll,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.filtersClear,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                            )
                        }
                    }
                }

                // Special Highlighted Category: Fan-Made
                Box(
                    modifier = Modifier
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusColor = AmberWarning, focusedScale = 1.05f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (filters.fanMadeOnly) AmberWarning.copy(alpha = 0.22f)
                            else cs.surfaceVariant
                        )
                        .border(
                            width = 1.dp,
                            color = if (filters.fanMadeOnly) AmberWarning else cs.outlineVariant,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable {
                            onUpdateFilters { it.copy(fanMadeOnly = !it.fanMadeOnly) }
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("filter_fan_made_toggle"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (filters.fanMadeOnly) AmberWarning else cs.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = strings.filterFanMadeChip,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (filters.fanMadeOnly) cs.onBackground else cs.onSurface,
                        )
                    }
                }

                // Type filter
                FilterSection(title = strings.filterTypeSection) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TypeFilterOption.entries.forEach { option ->
                            val label = when (option) {
                                TypeFilterOption.ALL -> strings.filterTypeAll
                                TypeFilterOption.MOVIE -> strings.navMovies
                                TypeFilterOption.SERIES -> strings.navSeries
                                TypeFilterOption.ANIME -> strings.navAnimes
                            }
                            FilterOptionChip(
                                label = label,
                                selected = filters.typeFilter == option,
                                onClick = { onUpdateFilters { it.copy(typeFilter = option) } },
                                testTag = "adv_type_${option.name.lowercase()}",
                            )
                        }
                    }
                }

                // Genre filter (scrollable row so compact screens remain tidy)
                FilterSection(title = strings.filterGenreSection) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GenreOption.entries) { genre ->
                            val label = when (genre) {
                                GenreOption.ALL -> strings.filterGenreAll
                                GenreOption.ACTION -> strings.filterGenreAction
                                GenreOption.COMEDY -> strings.filterGenreComedy
                                GenreOption.DRAMA -> strings.filterGenreDrama
                                GenreOption.HORROR -> strings.filterGenreHorror
                                GenreOption.SCI_FI -> strings.filterGenreSciFi
                                GenreOption.ANIME -> strings.filterGenreAnime
                                GenreOption.DOCUMENTARY -> strings.filterGenreDoc
                            }
                            FilterOptionChip(
                                label = label,
                                selected = filters.genre == genre,
                                onClick = { onUpdateFilters { it.copy(genre = genre) } },
                                testTag = "adv_genre_${genre.name.lowercase()}",
                            )
                        }
                    }
                }

                // Release Year filter
                FilterSection(title = strings.filterYearSection) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(YearFilterOption.entries) { year ->
                            val label = when (year) {
                                YearFilterOption.ALL -> strings.filterYearAll
                                YearFilterOption.Y2026 -> "2026"
                                YearFilterOption.Y2025 -> "2025"
                                YearFilterOption.Y2024 -> "2024"
                                YearFilterOption.Y2023 -> "2023"
                                YearFilterOption.D2020S -> "2020s"
                                YearFilterOption.D2010S -> "2010s"
                                YearFilterOption.D2000S -> "2000s"
                                YearFilterOption.CLASSIC -> strings.filterYearClassic
                            }
                            FilterOptionChip(
                                label = label,
                                selected = filters.year == year,
                                onClick = { onUpdateFilters { it.copy(year = year) } },
                                testTag = "adv_year_${year.name.lowercase()}",
                            )
                        }
                    }
                }

                // Sort Order filter
                FilterSection(title = strings.filterSortSection) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SortOption.entries) { sort ->
                            val label = when (sort) {
                                SortOption.DEFAULT -> strings.filterSortDefault
                                SortOption.NEWEST -> strings.filterSortNewest
                                SortOption.RATING -> strings.filterSortRating
                                SortOption.TITLE_ASC -> strings.filterSortTitle
                            }
                            FilterOptionChip(
                                label = label,
                                selected = filters.sortBy == sort,
                                onClick = { onUpdateFilters { it.copy(sortBy = sort) } },
                                testTag = "adv_sort_${sort.name.lowercase()}",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun FilterOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.06f)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(if (selected) cs.primary else cs.surfaceVariant)
            .border(
                width = 1.dp,
                color = if (selected) cs.primary else cs.outlineVariant,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) cs.onPrimary else cs.onSurface,
            maxLines = 1,
        )
    }
}
