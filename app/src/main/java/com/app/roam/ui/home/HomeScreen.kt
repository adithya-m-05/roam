package com.app.roam.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import com.app.roam.ui.theme.RoamMotion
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
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
import com.app.roam.media.LocationHelper
import com.app.roam.ui.components.AmbientCanvas
import com.app.roam.ui.components.CreateJourneySheet
import com.app.roam.ui.components.GlassActionButton
import com.app.roam.ui.components.GlassEmptyState
import com.app.roam.ui.components.glassBorderBrush
import com.app.roam.ui.components.pressScaleClickable
import com.app.roam.ui.theme.AccentAmber
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.BoneWhite
import com.app.roam.ui.theme.ObsidianBase
import com.app.roam.ui.theme.ObsidianElevated
import com.app.roam.ui.theme.TextPrimary
import com.app.roam.ui.theme.TextSecondary
import com.app.roam.ui.theme.TextTertiary
import com.app.roam.ui.theme.tabular
import com.app.roam.ui.util.accentColor
import com.app.roam.ui.util.formatCompactDate
import com.app.roam.ui.util.formatEditorialDateHeader
import com.app.roam.ui.util.icon
import java.io.File

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    locationHelper: LocationHelper,
    onOpenJourney: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dateHeader = remember { formatEditorialDateHeader() }
    val filters = HomeFilter.entries
    val initialIndex = filters.indexOf(state.selectedFilter).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { filters.size }
    val tabListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Sync pager swipe -> ViewModel filter & keep active tab visible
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
            // Restrained editorial masthead
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = statusTop + 22.dp,
                        bottom = 8.dp
                    )
            ) {
                Text(
                    text = dateHeader,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.8.sp,
                        color = TextTertiary
                    )
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Roam",
                        style = MaterialTheme.typography.displayLarge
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
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(Color.White.copy(alpha = 0.08f))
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
                        accentColor = if (filter == HomeFilter.WISHLIST) AccentAmber else BoneWhite,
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

            // Swipeable pages across all filters (including "Other" at the end)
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
                    columns = StaggeredGridCells.Fixed(2),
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
                                accentColor = if (pageFilter == HomeFilter.WISHLIST) AccentAmber else BoneWhite,
                                onAction = { viewModel.setCreateSheetOpen(true) }
                            )
                        }
                    } else {
                        val singleOrDouble = pageItems.size <= 2
                        itemsIndexed(
                            items = pageItems,
                            key = { _, item -> "${pageFilter.name}_${item.journey.id}" },
                            span = { index, _ ->
                                if (singleOrDouble || index == 0) {
                                    StaggeredGridItemSpan.FullLine
                                } else {
                                    StaggeredGridItemSpan.SingleLane
                                }
                            }
                        ) { index, summary ->
                            val isHero = singleOrDouble || index == 0
                            val height = when {
                                pageItems.size == 1 -> 400.dp
                                isHero -> 290.dp
                                index % 3 == 1 -> 248.dp
                                else -> 212.dp
                            }
                            GlassJourneyCard(
                                summary = summary,
                                height = height,
                                isHero = isHero,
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

        // Tactile warm bone-white floating "+ New" button (no neon cyan lozenge)
        GlassActionButton(
            label = "New",
            icon = Icons.Rounded.Add,
            accentColor = BoneWhite,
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
    val textColor by animateColorAsState(
        targetValue = if (selected) accentColor else TextTertiary,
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
    modifier: Modifier = Modifier
) {
    val journey = summary.journey
    val context = LocalContext.current
    val shape = RoundedCornerShape(if (isHero) 20.dp else 16.dp)
    val catAccent = if (journey.isWishlist) AccentAmber else journey.category.accentColor()
    val coverFile = remember(journey.coverPhotoPath) {
        journey.coverPhotoPath?.let { File(it) }?.takeIf { it.exists() }
    }
    val coverRequest = remember(coverFile) {
        coverFile?.let {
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
            .background(ObsidianElevated)
            .border(
                width = 0.6.dp,
                brush = glassBorderBrush(
                    topAlpha = if (journey.isWishlist) 0.28f else 0.14f,
                    bottomAlpha = 0.03f,
                    tint = if (journey.isWishlist) AccentAmber else Color.White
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
                                catAccent.copy(alpha = 0.18f),
                                ObsidianElevated,
                                ObsidianBase
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = journey.category.icon(),
                    contentDescription = null,
                    tint = catAccent.copy(alpha = 0.20f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(if (isHero) 68.dp else 44.dp)
                )
            }
        }

        // Subtle top vignette for crisp minimal label contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x66000000), Color.Transparent)
                    )
                )
        )

        // Single restrained editorial micro-label (no twin floating icon pills)
        val badgeText = buildString {
            append(if (journey.isWishlist) "WISHLIST" else journey.category.label.uppercase())
            if (summary.mediaCount > 0) {
                append("  ·  ${summary.mediaCount}")
            }
        }
        Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall.tabular().copy(
                color = BoneWhite.copy(alpha = 0.90f),
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 14.dp, vertical = 13.dp)
        )

        // Silky feathered bottom scrim (no hard black rectangle box)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x88050608),
                            Color(0xD6050608)
                        )
                    )
                )
                .padding(
                    start = if (isHero) 18.dp else 13.dp,
                    end = if (isHero) 18.dp else 13.dp,
                    top = if (isHero) 54.dp else 38.dp,
                    bottom = if (isHero) 18.dp else 13.dp
                )
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = journey.title,
                    style = if (isHero) {
                        MaterialTheme.typography.displaySmall
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    color = BoneWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatCompactDate(journey.startDate),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = BoneWhite.copy(alpha = 0.72f)
                    )
                    if (!journey.locationName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = AccentTeal,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = journey.locationName,
                                style = MaterialTheme.typography.labelMedium,
                                color = BoneWhite.copy(alpha = 0.72f),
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
