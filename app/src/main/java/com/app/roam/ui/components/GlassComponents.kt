package com.app.roam.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.roam.ui.theme.LocalHapticsEnabled
import com.app.roam.ui.theme.LocalRoamPalette
import com.app.roam.ui.theme.RoamMotion

fun glassBorderBrush(
    topAlpha: Float = 0.16f,
    midAlpha: Float = 0.07f,
    bottomAlpha: Float = 0.03f,
    tint: Color = Color.White
): Brush = Brush.linearGradient(
    colors = listOf(
        tint.copy(alpha = topAlpha),
        tint.copy(alpha = midAlpha),
        tint.copy(alpha = bottomAlpha)
    ),
    start = Offset(0f, 0f),
    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    fillColor: Color = Color(0x12FFFFFF),
    tint: Color = Color.White,
    borderTopAlpha: Float = 0.16f,
    borderBottomAlpha: Float = 0.04f,
    borderWidth: Dp = 0.75.dp,
    elevation: Dp = 0.dp
): Modifier {
    val base = if (elevation > 0.dp && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        this.shadow(
            elevation = elevation.coerceAtMost(8.dp),
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.40f),
            spotColor = Color.Black.copy(alpha = 0.40f)
        )
    } else {
        this
    }

    val effectiveFill = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        fillColor
    } else {
        fillColor.copy(alpha = (fillColor.alpha + 0.06f).coerceAtMost(0.94f))
    }

    return base
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    effectiveFill.copy(alpha = (effectiveFill.alpha * 1.18f).coerceAtMost(0.96f)),
                    effectiveFill
                )
            ),
            shape = shape
        )
        .border(
            width = borderWidth,
            brush = glassBorderBrush(
                topAlpha = borderTopAlpha,
                bottomAlpha = borderBottomAlpha,
                tint = tint
            ),
            shape = shape
        )
}

fun Modifier.pressScaleClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    haptic: Boolean = false,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val hapticFeedback = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = if (isPressed) RoamMotion.FloatSnappy else RoamMotion.FloatBouncy,
        label = "press_scale"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = RoamMotion.FloatSnappy,
        label = "press_alpha"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = pressAlpha
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            if (haptic && hapticsEnabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    fillColor: Color? = null,
    tint: Color? = null,
    borderTopAlpha: Float = 0.16f,
    borderBottomAlpha: Float = 0.04f,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalRoamPalette.current
    val resolvedFill = fillColor ?: palette.glassFill
    val resolvedTint = tint ?: palette.borderTint
    val interactiveMod = if (onClick != null) {
        modifier.pressScaleClickable(haptic = false, onClick = onClick)
    } else {
        modifier
    }
    Box(
        modifier = interactiveMod
            .glassSurface(
                shape = shape,
                fillColor = resolvedFill,
                tint = resolvedTint,
                borderTopAlpha = borderTopAlpha,
                borderBottomAlpha = borderBottomAlpha,
                elevation = elevation
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = LocalRoamPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(22.dp),
                fillColor = palette.glassFillDark,
                tint = palette.borderTint,
                borderTopAlpha = 0.18f,
                borderBottomAlpha = 0.05f
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = trailing
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color? = null,
    fillColor: Color? = null,
    haptic: Boolean = true
) {
    val palette = LocalRoamPalette.current
    val resolvedTint = tint ?: palette.textPrimary
    val resolvedFill = fillColor ?: palette.glassFillStrong
    Box(
        modifier = modifier
            .size(size)
            .pressScaleClickable(pressedScale = 0.92f, haptic = haptic, onClick = onClick)
            .glassSurface(
                shape = CircleShape,
                fillColor = resolvedFill,
                tint = palette.borderTint,
                borderTopAlpha = 0.22f,
                borderBottomAlpha = 0.06f
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    isPrimary: Boolean = true,
    enabled: Boolean = true,
    height: Dp = 50.dp
) {
    val palette = LocalRoamPalette.current
    val resolvedAccent = accentColor ?: palette.primaryButtonBg
    val fill = if (isPrimary) {
        Brush.horizontalGradient(
            listOf(
                resolvedAccent.copy(alpha = if (enabled) 0.96f else 0.35f),
                resolvedAccent.copy(alpha = if (enabled) 0.86f else 0.28f)
            )
        )
    } else {
        Brush.horizontalGradient(listOf(palette.glassFillStrong, palette.glassFill))
    }
    val contentColor = if (isPrimary) {
        if (resolvedAccent.luminance() > 0.45f) Color(0xFF0A0B0D) else Color(0xFFF3EFE8)
    } else {
        palette.textPrimary
    }

    Row(
        modifier = modifier
            .height(height)
            .pressScaleClickable(enabled = enabled, pressedScale = 0.96f, haptic = true, onClick = onClick)
            .clip(CircleShape)
            .background(fill, CircleShape)
            .border(
                width = 0.75.dp,
                brush = glassBorderBrush(
                    topAlpha = if (isPrimary) 0.32f else 0.20f,
                    bottomAlpha = if (isPrimary) 0.08f else 0.04f,
                    tint = palette.borderTint
                ),
                shape = CircleShape
            )
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.1).sp
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    unselectedFillColor: Color? = null,
    selectedFillColor: Color? = null
) {
    val palette = LocalRoamPalette.current
    val resolvedAccent = accentColor ?: palette.accentSage
    val resolvedUnselected = unselectedFillColor ?: palette.glassFill
    val resolvedSelected = selectedFillColor ?: resolvedAccent.copy(alpha = 0.20f)
    val fill by animateColorAsState(
        targetValue = if (selected) resolvedSelected else resolvedUnselected,
        label = "chip_fill"
    )
    val borderTint by animateColorAsState(
        targetValue = if (selected) resolvedAccent else palette.borderTint,
        label = "chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) resolvedAccent else palette.textSecondary,
        label = "chip_text"
    )

    Row(
        modifier = modifier
            .height(36.dp)
            .pressScaleClickable(pressedScale = 0.95f, haptic = true, onClick = onClick)
            .glassSurface(
                shape = CircleShape,
                fillColor = fill,
                tint = borderTint,
                borderTopAlpha = if (selected) 0.45f else 0.16f,
                borderBottomAlpha = if (selected) 0.14f else 0.04f
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = textColor,
            maxLines = 1
        )
    }
}

data class DockItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

@Composable
fun GlassBottomDock(
    items: List<DockItem>,
    selectedRoute: String,
    onSelect: (DockItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRoamPalette.current
    val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    var rowWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .height(58.dp)
            .glassSurface(
                shape = CircleShape,
                fillColor = palette.dockFill,
                tint = palette.borderTint,
                borderTopAlpha = 0.18f,
                borderBottomAlpha = 0.05f,
                borderWidth = 0.75.dp
            )
            .padding(horizontal = 5.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .onSizeChanged { rowWidthPx = it.width }
        ) {
            if (rowWidthPx > 0 && items.isNotEmpty()) {
                val itemWidthDp = with(density) { (rowWidthPx.toFloat() / items.size).toDp() }
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidthDp * selectedIndex,
                    animationSpec = RoamMotion.DpSnappy,
                    label = "dock_indicator"
                )
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidthDp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.10f)
                            else Color(0xFF16171A).copy(alpha = 0.08f)
                        )
                        .border(
                            width = 0.6.dp,
                            brush = glassBorderBrush(
                                topAlpha = 0.22f,
                                bottomAlpha = 0.05f,
                                tint = palette.borderTint
                            ),
                            shape = CircleShape
                        )
                )
            }

            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                items.forEach { item ->
                    val isSelected = item.route == selectedRoute
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) palette.textPrimary else palette.textSecondary,
                        label = "dock_icon_tint"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pressScaleClickable(pressedScale = 0.94f, haptic = true) {
                                onSelect(item)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(19.dp)
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(RoamMotion.FloatSnappy) + expandHorizontally(RoamMotion.snappySpring()),
                            exit = fadeOut(RoamMotion.FloatSnappy) + shrinkHorizontally(RoamMotion.snappySpring())
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.sp,
                                        letterSpacing = 0.2.sp
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassSegmentedSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRoamPalette.current
    var widthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .glassSurface(
                shape = CircleShape,
                fillColor = palette.elevated.copy(alpha = if (palette.isDark) 0.72f else 0.85f),
                tint = palette.borderTint,
                borderTopAlpha = 0.16f,
                borderBottomAlpha = 0.04f
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .onSizeChanged { widthPx = it.width }
        ) {
            if (widthPx > 0 && options.isNotEmpty()) {
                val segWidthDp = with(density) { (widthPx.toFloat() / options.size).toDp() }
                val offsetDp by animateDpAsState(
                    targetValue = segWidthDp * selectedIndex,
                    animationSpec = RoamMotion.DpSnappy,
                    label = "seg_offset"
                )
                Box(
                    modifier = Modifier
                        .offset(x = offsetDp)
                        .width(segWidthDp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.13f)
                            else Color.White.copy(alpha = 0.90f)
                        )
                        .border(
                            width = 0.75.dp,
                            brush = glassBorderBrush(
                                topAlpha = 0.24f,
                                bottomAlpha = 0.05f,
                                tint = palette.borderTint
                            ),
                            shape = CircleShape
                        )
                )
            }
            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                options.forEachIndexed { index, label ->
                    val active = index == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (active) palette.textPrimary else palette.textSecondary,
                        label = "seg_text"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pressScaleClickable(pressedScale = 0.96f, haptic = true) {
                                onSelect(index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    accentColor: Color? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalRoamPalette.current
    val resolvedAccent = accentColor ?: palette.primaryButtonBg
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        fillColor = palette.glassFill,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .glassSurface(
                        shape = CircleShape,
                        fillColor = resolvedAccent.copy(alpha = 0.14f),
                        tint = resolvedAccent,
                        borderTopAlpha = 0.36f,
                        borderBottomAlpha = 0.08f
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedAccent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(20.dp))
                GlassActionButton(
                    label = actionLabel,
                    accentColor = resolvedAccent,
                    onClick = onAction,
                    height = 44.dp
                )
            }
        }
    }
}
