package com.app.roam.ui.collections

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.app.roam.data.model.JourneySummary
import com.app.roam.data.model.roamMediaExists
import com.app.roam.data.model.toRoamMediaModel
import com.app.roam.ui.theme.LocalRoamPalette
import com.app.roam.ui.components.AmbientCanvas
import com.app.roam.ui.components.GlassActionButton
import com.app.roam.ui.components.GlassCard
import com.app.roam.ui.components.GlassEmptyState
import com.app.roam.ui.components.glassBorderBrush
import com.app.roam.ui.components.glassSurface
import com.app.roam.ui.theme.AccentAmber
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.AmbientAmber
import com.app.roam.ui.theme.AmbientPlum
import com.app.roam.ui.theme.ObsidianElevated
import com.app.roam.ui.theme.TextPrimary
import com.app.roam.ui.theme.TextSecondary
import com.app.roam.ui.theme.tabular
import com.app.roam.ui.util.accentColor
import com.app.roam.ui.util.icon
import java.io.File

@Composable
fun CollectionsScreen(
    viewModel: CollectionsViewModel,
    onOpenJourney: (String) -> Unit,
    onNavigateHome: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalRoamPalette.current
    val haptic = LocalHapticFeedback.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    AmbientCanvas(
        coolAccent = palette.ambientSecondary,
        warmAccent = palette.ambientWarm
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + 18.dp,
                bottom = navBottom + 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "CURATED OVERVIEW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.6.sp,
                            color = palette.accentSand
                        )
                    )
                    Text(
                        text = "Collections",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${state.totalActiveJourneys} journeys grouped · ${state.totalWishlistCount} saved to visit",
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = palette.textSecondary
                    )
                }
            }

            if (state.categories.isEmpty() && state.wishlistJourneys.isEmpty()) {
                item(key = "empty") {
                    Spacer(Modifier.height(16.dp))
                    GlassEmptyState(
                        icon = Icons.Rounded.CollectionsBookmark,
                        title = "Nothing curated yet",
                        subtitle = "Create journeys or bookmark spots you want to visit — Roam automatically organizes them here with photo stacks.",
                        actionLabel = "Go to Journeys",
                        accentColor = AccentAmber,
                        onAction = onNavigateHome
                    )
                }
            }

            // Category Photo-Stack Grid
            if (state.categories.isNotEmpty()) {
                item(key = "cat_title") {
                    Text(
                        text = "BY CATEGORY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            color = palette.textSecondary
                        ),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                val chunked = state.categories.chunked(2)
                items(chunked, key = { pair -> pair.first().category.name }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        row.forEach { col ->
                            CategoryStackCard(
                                collection = col,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    col.latestJourneyId?.let(onOpenJourney) ?: onNavigateHome()
                                }
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Wishlist / Want to Visit section
            if (state.wishlistJourneys.isNotEmpty()) {
                item(key = "wishlist_title") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "WANT TO VISIT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.4.sp,
                                color = AccentAmber
                            )
                        )
                    }
                }

                items(state.wishlistJourneys, key = { it.journey.id }) { summary ->
                    WishlistSpotCard(
                        summary = summary,
                        onOpen = { onOpenJourney(summary.journey.id) },
                        onConvert = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.convertWishlistToActive(summary.journey.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryStackCard(
    collection: CategoryCollection,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val accent = collection.category.accentColor()

    GlassCard(
        modifier = modifier.height(198.dp),
        shape = RoundedCornerShape(22.dp),
        fillColor = Color(0x16FFFFFF),
        tint = accent,
        borderTopAlpha = 0.28f,
        borderBottomAlpha = 0.06f,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Photo stack preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp),
                contentAlignment = Alignment.Center
            ) {
                val paths = collection.stackPreviewPaths.mapNotNull { path ->
                    path.takeIf { it.roamMediaExists() }?.toRoamMediaModel()
                }
                if (paths.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .glassSurface(
                                shape = RoundedCornerShape(18.dp),
                                fillColor = accent.copy(alpha = 0.18f),
                                tint = accent,
                                borderTopAlpha = 0.42f
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = collection.category.icon(),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                } else {
                    paths.reversed().forEachIndexed { idx, file ->
                        val depth = paths.lastIndex - idx
                        val rotation = when (depth) {
                            1 -> -8f
                            2 -> 9f
                            else -> 0f
                        }
                        val xOff = when (depth) {
                            1 -> (-18).dp
                            2 -> 18.dp
                            else -> 0.dp
                        }
                        Box(
                            modifier = Modifier
                                .offset(x = xOff, y = (depth * 2).dp)
                                .rotate(rotation)
                                .size(width = 72.dp, height = 84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianElevated)
                                .border(
                                    width = 1.dp,
                                    brush = glassBorderBrush(topAlpha = 0.40f, bottomAlpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(file)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = collection.category.pluralLabel,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${collection.journeyCount} ${if (collection.journeyCount == 1) "trip" else "trips"}",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = accent
                    )
                    if (collection.mediaCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = collection.mediaCount.toString(),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WishlistSpotCard(
    summary: JourneySummary,
    onOpen: () -> Unit,
    onConvert: () -> Unit
) {
    val journey = summary.journey
    GlassCard(
        shape = RoundedCornerShape(22.dp),
        fillColor = AccentAmber.copy(alpha = 0.10f),
        tint = AccentAmber,
        borderTopAlpha = 0.36f,
        borderBottomAlpha = 0.06f,
        contentPadding = PaddingValues(14.dp),
        onClick = onOpen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .glassSurface(
                            shape = RoundedCornerShape(14.dp),
                            fillColor = AccentAmber.copy(alpha = 0.20f),
                            tint = AccentAmber
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = journey.category.icon(),
                        contentDescription = null,
                        tint = AccentAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = journey.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = journey.category.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = AccentAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        if (!journey.locationName.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = journey.locationName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (journey.description.isNotBlank()) {
                Text(
                    text = journey.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            GlassActionButton(
                label = "Start Journey (Mark Visited)",
                icon = Icons.Rounded.CheckCircle,
                accentColor = AccentTeal,
                isPrimary = true,
                onClick = onConvert,
                modifier = Modifier.fillMaxWidth(),
                height = 42.dp
            )
        }
    }
}
