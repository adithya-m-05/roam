package com.app.roam.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed as lazyItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.roam.data.model.JourneySummary
import com.app.roam.data.model.roamMediaExists
import com.app.roam.data.model.toRoamMediaModel
import com.app.roam.data.settings.JourneySortOrder
import com.app.roam.media.LocationHelper
import com.app.roam.ui.components.AmbientCanvas
import com.app.roam.ui.components.CreateJourneySheet
import com.app.roam.ui.components.GlassActionButton
import com.app.roam.ui.components.GlassEmptyState
import com.app.roam.ui.components.GlassIconButton
import com.app.roam.ui.components.glassBorderBrush
import com.app.roam.ui.components.pressScaleClickable
import com.app.roam.ui.theme.BoneWhite
import com.app.roam.ui.theme.LocalRoamPalette
import com.app.roam.ui.theme.LocalRoamSettings
import com.app.roam.ui.theme.RoamMotion
import com.app.roam.ui.theme.tabular
import com.app.roam.ui.util.accentColor
import com.app.roam.ui.util.formatCompactDate
import com.app.roam.ui.util.formatEditorialDateHeader
import com.app.roam.ui.util.icon
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    locationHelper: LocationHelper,
    onOpenJourney: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalRoamPalette.current
    val settings = LocalRoamSettings.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dateHeader = remember { formatEditorialDateHeader() }
    val filters = HomeFilter.entries
    val initialIndex = filters.indexOf(state.selectedFilter).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { filters.size }
    val tabListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showSortMenu by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        val currentFilter = filters[pagerState.currentPage]
        if (state.selectedFilter != currentFilter) {
            viewModel.selectFilter(currentFilter)
        }
        tabListState.animateScrollToItem(
            index = (pagerState.currentPage - 1).coerceAtLeast(0)
        )
    }

    AmbientCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            // Restrained editorial masthead with minimal Settings button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = statusTop + 20.dp,
                        bottom = 8.dp
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dateHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.8.sp,
                            color = palette.textTertiary
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box {
                            GlassIconButton(
                                icon = Icons.Rounded.Sort,
                                contentDescription = "Sort journeys",
                                size = 38.dp,
                                iconSize = 18.dp,
                                fillColor = palette.glassFill,
                                tint = palette.textSecondary,
                                onClick = { showSortMenu = true }
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = palette.elevated
                            ) {
                                JourneySortOrder.entries.forEach { order ->
                                    val selected = settings.journeySortOrder == order
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = order.label,
                                                color = palette.textPrimary,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            showSortMenu = false
                                            viewModel.setSortOrder(order)
                                        }
                                    )
                                }
                            }
                        }
                        GlassIconButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            size = 38.dp,
                            iconSize = 18.dp,
                            fillColor = palette.glassFill,
                            tint = palette.textSecondary,
                            onClick = onOpenSettings
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Roam",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.textPrimary
                    )
                    val countLine = buildString {
                        append("${state.totalJourneys} ${if (state.totalJourneys == 1) "entry" else "entries"}")
                        append("  ·  ")
                        append("${state.totalPhotos} media")
                        if (state.totalWishlist > 0) {
                            append("  ·  ${state.totalWishlist} saved")
                        }
                    }
                    Text(
                        text = countLine,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = palette.textSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(palette.divider)
                )
            }

            // Quiet typographic filter tabs with animated underline indicator
            LazyRow(
                state = tabListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                lazyItemsIndexed(filters, key = { _, f -> f.name }) { index, filter ->
                    EditorialFilterTab(
                        label = filter.label,
                        selected = pagerState.currentPage == index,
                        accentColor = if (filter == HomeFilter.WISHLIST) palette.accentSand else palette.textPrimary,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = index,
                                    animationSpec = RoamMotion.FloatSmooth
                                )
                            }
                        }
                    )
                }
            }

            // Swipeable pages across all filters
            val columns = settings.gridDensity.columns
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val pageFilter = filters[page]
                val pageItems = remember(state.allJourneys, pageFilter) {
                    filterJourneys(state.allJourneys, pageFilter)
                }
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 8.dp,
                        bottom = navBottom + 160.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 14.dp
                ) {
                    if (pageItems.isEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Spacer(Modifier.height(28.dp))
                            val isFiltering = pageFilter != HomeFilter.ALL
                            GlassEmptyState(
                                icon = if (pageFilter == HomeFilter.WISHLIST) {
                                    Icons.Rounded.Bookmark
                                } else {
                                    Icons.Rounded.Explore
                                },
                                title = if (isFiltering) {
                                    "No ${pageFilter.label.lowercase()} yet"
                                } else {
                                    "Your journal is empty"
                                },
                                subtitle = if (isFiltering) {
                                    "Tag a journey as ${pageFilter.label} to keep it organized here."
                                } else {
                                    "Create a folder for your next drive, cafe stop, or viewpoint. Everything stays offline on your phone."
                                },
                                actionLabel = "New Journey",
                                accentColor = if (pageFilter == HomeFilter.WISHLIST) palette.accentSand else palette.primaryButtonBg,
                                onAction = { viewModel.setCreateSheetOpen(true) }
                            )
                        }
                    } else {
                        val singleOrDouble = pageItems.size <= 2 && columns == 2
                        itemsIndexed(
                            items = pageItems,
                            key = { _, item -> "${pageFilter.name}_${item.journey.id}" },
                            span = { index, _ ->
                                if (columns == 2 && (singleOrDouble || index == 0)) {
                                    StaggeredGridItemSpan.FullLine
                                } else {
                                    StaggeredGridItemSpan.SingleLane
                                }
                            }
                        ) { index, summary ->
                            val isHero = columns == 2 && (singleOrDouble || index == 0)
                            val height = when {
                                columns == 3 -> if (index % 3 == 0) 172.dp else 150.dp
                                pageItems.size == 1 -> 400.dp
                                isHero -> 290.dp
                                index % 3 == 1 -> 248.dp
                                else -> 212.dp
                            }
                            GlassJourneyCard(
                                summary = summary,
                                height = height,
                                isHero = isHero,
                                compact = columns == 3,
                                onClick = { onOpenJourney(summary.journey.id) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = RoamMotion.FloatSmooth,
                                    placementSpec = RoamMotion.OffsetSmooth,
                                    fadeOutSpec = RoamMotion.FloatSnappy
                                )
                            )
                        }
                    }
                }
            }
        }

        // Tactile floating "+ New" button
        GlassActionButton(
            label = "New",
            icon = Icons.Rounded.Add,
            accentColor = palette.primaryButtonBg,
            isPrimary = true,
            onClick = { viewModel.setCreateSheetOpen(true) },
            height = 48.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = navBottom + 90.dp)
        )
    }

    if (state.isCreateSheetOpen) {
        CreateJourneySheet(
            locationHelper = locationHelper,
            onDismiss = { viewModel.setCreateSheetOpen(false) },
            onSave = { title, desc, cat, isWishlist, lat, lon, locName ->
                viewModel.createJourney(
                    title = title,
                    description = desc,
                    category = cat,
                    isWishlist = isWishlist,
                    latitude = lat,
                    longitude = lon,
                    locationName = locName,
                    onCreated = onOpenJourney
                )
            }
        )
    }
}

@Composable
private fun EditorialFilterTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalRoamPalette.current
    val textColor by animateColorAsState(
        targetValue = if (selected) accentColor else palette.textTertiary,
        animationSpec = RoamMotion.snappySpring(),
        label = "tab_text"
    )
    val underlineWidth by animateDpAsState(
        targetValue = if (selected) 20.dp else 0.dp,
        animationSpec = RoamMotion.DpSnappy,
        label = "tab_underline"
    )
    Column(
        modifier = Modifier
            .pressScaleClickable(pressedScale = 0.94f, haptic = true, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                letterSpacing = 0.2.sp
            ),
            color = textColor,
            maxLines = 1
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(underlineWidth)
                .height(1.5.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
    }
}

@Composable
fun GlassJourneyCard(
    summary: JourneySummary,
    height: Dp,
    isHero: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val journey = summary.journey
    val context = LocalContext.current
    val palette = LocalRoamPalette.current
    val shape = RoundedCornerShape(if (isHero) 20.dp else if (compact) 14.dp else 16.dp)
    val catAccent = if (journey.isWishlist) palette.accentSand else journey.category.accentColor()
    val coverModel = remember(journey.coverPhotoPath) {
        journey.coverPhotoPath?.takeIf { it.roamMediaExists() }?.toRoamMediaModel()
    }
    val coverRequest = remember(coverModel) {
        coverModel?.let {
            ImageRequest.Builder(context)
                .data(it)
                .crossfade(true)
                .build()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .pressScaleClickable(pressedScale = 0.98f, haptic = true, onClick = onClick)
            .clip(shape)
            .background(palette.elevated)
            .border(
                width = 0.6.dp,
                brush = glassBorderBrush(
                    topAlpha = if (journey.isWishlist) 0.30f else 0.16f,
                    bottomAlpha = 0.04f,
                    tint = if (journey.isWishlist) palette.accentSand else palette.borderTint
                ),
                shape = shape
            )
    ) {
        if (coverRequest != null) {
            AsyncImage(
                model = coverRequest,
                contentDescription = journey.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                catAccent.copy(alpha = 0.20f),
                                palette.elevated,
                                palette.canvas
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = journey.category.icon(),
                    contentDescription = null,
                    tint = catAccent.copy(alpha = 0.24f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(if (isHero) 68.dp else 40.dp)
                )
            }
        }

        val hasPhoto = coverRequest != null
        val cardTextPrimary = if (hasPhoto) BoneWhite else palette.textPrimary
        val cardTextSecondary = if (hasPhoto) BoneWhite.copy(alpha = 0.74f) else palette.textSecondary

        if (hasPhoto) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent))
                    )
            )
        }

        val badgeText = buildString {
            append(if (journey.isWishlist) "WISHLIST" else journey.category.label.uppercase())
            if (summary.mediaCount > 0 && !compact) {
                append("  ·  ${summary.mediaCount}")
            }
        }
        Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall.tabular().copy(
                color = cardTextPrimary.copy(alpha = 0.90f),
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Medium,
                fontSize = if (compact) 8.sp else 10.sp
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = if (compact) 9.dp else 14.dp, vertical = if (compact) 9.dp else 13.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    if (hasPhoto) {
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0x88050608), Color(0xD6050608))
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .padding(
                    start = if (isHero) 18.dp else if (compact) 9.dp else 13.dp,
                    end = if (isHero) 18.dp else if (compact) 9.dp else 13.dp,
                    top = if (isHero) 54.dp else 30.dp,
                    bottom = if (isHero) 18.dp else if (compact) 9.dp else 13.dp
                )
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = journey.title,
                    style = when {
                        isHero -> MaterialTheme.typography.displaySmall
                        compact -> MaterialTheme.typography.labelLarge
                        else -> MaterialTheme.typography.titleLarge
                    },
                    color = cardTextPrimary,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatCompactDate(journey.startDate),
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = cardTextSecondary
                        )
                        if (!journey.locationName.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = palette.accentSage,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = journey.locationName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cardTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
