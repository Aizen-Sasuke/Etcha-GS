package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ResolvedThemePalette
import com.example.ui.ThemeStyles

val LocalEtchaPalette = staticCompositionLocalOf<ResolvedThemePalette> {
    ThemeStyles.resolvePalette(ThemeStyles.DEFAULT_THEME_ID)
}

val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Total bottom clearance (in dp) needed for scrollable screens so content never rests permanently behind the floating navigation dock.
 */
val LocalFloatingDockBottomPadding = staticCompositionLocalOf { 104.dp }

@Composable
fun rememberIsSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        isSystemAnimatorDisabled(context)
    }
}

private fun isSystemAnimatorDisabled(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale <= 0.01f
    } catch (_: Throwable) {
        false
    }
}

enum class LiquidGlassTier {
    SUBTLE,
    CARD,
    ELEVATED,
    MODAL
}

/**
 * High-performance 2D Liquid Glass surface modifier driven purely by drawWithCache + drawOutline.
 * Zero per-frame allocations, zero RenderNode blur passes in scrolling lists, and crisp refractive top/bottom edges.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    palette: ResolvedThemePalette,
    tier: LiquidGlassTier = LiquidGlassTier.CARD,
    accentGlow: Boolean = true,
    overrideFill: Color? = null
): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val baseFill = overrideFill ?: when (tier) {
        LiquidGlassTier.SUBTLE -> palette.subtleGlassSurface
        LiquidGlassTier.CARD -> palette.glassSurface
        LiquidGlassTier.ELEVATED -> palette.elevatedGlassSurface
        LiquidGlassTier.MODAL -> palette.modalSurface
    }

    val sheenAlpha = when (tier) {
        LiquidGlassTier.SUBTLE -> if (palette.isDark) 0.05f else 0.14f
        LiquidGlassTier.CARD -> if (palette.isDark) 0.08f else 0.22f
        LiquidGlassTier.ELEVATED -> if (palette.isDark) 0.11f else 0.28f
        LiquidGlassTier.MODAL -> if (palette.isDark) 0.09f else 0.24f
    }
    val tintAccent = if (accentGlow) {
        palette.primary.copy(alpha = if (palette.isDark) 0.055f else 0.04f)
    } else {
        Color.Transparent
    }

    val sheenBrush = Brush.linearGradient(
        0f to Color.White.copy(alpha = sheenAlpha),
        0.48f to tintAccent,
        1f to Color.Black.copy(alpha = if (palette.isDark) 0.12f else 0.025f),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )

    val rimBrush = Brush.verticalGradient(
        0f to palette.specularTopEdge,
        0.38f to palette.border.copy(alpha = if (palette.isDark) 0.22f else 0.18f),
        1f to palette.specularBottomEdge
    )
    val strokePx = if (tier == LiquidGlassTier.ELEVATED) 1.15.dp.toPx() else 0.9.dp.toPx()

    onDrawBehind {
        drawOutline(outline = outline, color = baseFill)
        drawOutline(outline = outline, brush = sheenBrush)
        drawOutline(
            outline = outline,
            brush = rimBrush,
            style = Stroke(width = strokePx)
        )
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    palette: ResolvedThemePalette = LocalEtchaPalette.current,
    tier: LiquidGlassTier = LiquidGlassTier.CARD,
    shape: Shape = RoundedCornerShape(18.dp),
    accentGlow: Boolean = true,
    overrideFill: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier
            .springPressScale(enabled = !reducedMotion, pressedScale = 0.985f, depressDp = 1.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = palette.primary.copy(alpha = 0.18f)),
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .clip(shape)
            .liquidGlassSurface(
                shape = shape,
                palette = palette,
                tier = tier,
                accentGlow = accentGlow,
                overrideFill = overrideFill
            )
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    palette: ResolvedThemePalette = LocalEtchaPalette.current,
    shape: Shape = RoundedCornerShape(50),
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val fill = if (selected) palette.primary else palette.subtleGlassSurface
    val rimColor = if (selected) palette.primary.copy(alpha = 0.85f) else palette.specularTopEdge
    val clickModifier = if (onClick != null) {
        Modifier
            .springPressScale(enabled = !reducedMotion, pressedScale = 0.96f, depressDp = 0.75.dp)
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val sheen = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (selected) 0.18f else if (palette.isDark) 0.08f else 0.24f),
                    1f to Color.Transparent
                )
                val border = Brush.verticalGradient(
                    0f to rimColor,
                    1f to if (selected) palette.primary else palette.specularBottomEdge
                )
                val strokePx = if (selected) 1.1.dp.toPx() else 0.8.dp.toPx()
                onDrawBehind {
                    drawOutline(outline = outline, color = fill)
                    drawOutline(outline = outline, brush = sheen)
                    drawOutline(outline = outline, brush = border, style = Stroke(width = strokePx))
                }
            }
            .then(clickModifier)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Immutable
data class LiquidNavItem(
    val index: Int,
    val testTag: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Floating Liquid Glass bottom navigation dock with sliding capsule pill indicator,
 * specular glass rim, ambient depth shadow, and proper gesture/system navigation bar insets.
 */
@Composable
fun LiquidGlassFloatingDock(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    appFont: FontFamily,
    palette: ResolvedThemePalette = LocalEtchaPalette.current,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val dockShape = RoundedCornerShape(30.dp)
    val pillShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    ambientColor = palette.ambientShadow,
                    spotColor = palette.ambientShadow
                )
                .clip(dockShape)
                .drawWithCache {
                    val outline = dockShape.createOutline(size, layoutDirection, this)
                    val topSpecular = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.42f),
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = if (palette.isDark) 0.16f else 0.04f)
                    )
                    val rim = Brush.verticalGradient(
                        0f to palette.specularTopEdge,
                        0.4f to palette.border.copy(alpha = 0.28f),
                        1f to palette.specularBottomEdge
                    )
                    val strokePx = 1.15.dp.toPx()
                    onDrawBehind {
                        drawOutline(outline = outline, color = palette.dockSurface)
                        drawOutline(outline = outline, brush = topSpecular)
                        drawOutline(outline = outline, brush = rim, style = Stroke(width = strokePx))
                    }
                }
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .testTag("main_navigation_bar")
        ) {
            val count = items.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count
            val safeIndex = selectedIndex.coerceIn(0, count - 1)
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * safeIndex,
                animationSpec = if (reducedMotion) tween(0) else MotionSpecs.SlideIntOffsetSpring.let {
                    androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 620f)
                },
                label = "dock_pill_offset"
            )

            // Sliding Liquid Glass active capsule indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .clip(pillShape)
                    .drawWithCache {
                        val outline = pillShape.createOutline(size, layoutDirection, this)
                        val gloss = Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.36f),
                            1f to Color.Transparent
                        )
                        val border = palette.primary.copy(alpha = if (palette.isDark) 0.34f else 0.25f)
                        val strokePx = 0.85.dp.toPx()
                        onDrawBehind {
                            drawOutline(outline = outline, color = palette.dockSelectedFill)
                            drawOutline(outline = outline, brush = gloss)
                            drawOutline(outline = outline, color = border, style = Stroke(width = strokePx))
                        }
                    }
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSel = item.index == selectedIndex
                    val tint by animateColorAsState(
                        targetValue = if (isSel) palette.dockAccent else palette.textSecondary,
                        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 150),
                        label = "dock_item_tint_${item.index}"
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .springPressScale(enabled = !reducedMotion, pressedScale = 0.94f, depressDp = 0.5.dp)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab
                            ) {
                                if (!isSel) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(item.index)
                                }
                            }
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            color = tint,
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = appFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Matching Floating Liquid Glass side Navigation Rail for tablets & expanded layouts.
 */
@Composable
fun LiquidGlassFloatingRail(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    appFont: FontFamily,
    palette: ResolvedThemePalette = LocalEtchaPalette.current,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val railShape = RoundedCornerShape(28.dp)
    val pillShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 12.dp, top = 16.dp, bottom = 16.dp, end = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(84.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = railShape,
                    ambientColor = palette.ambientShadow,
                    spotColor = palette.ambientShadow
                )
                .clip(railShape)
                .liquidGlassSurface(
                    shape = railShape,
                    palette = palette,
                    tier = LiquidGlassTier.ELEVATED,
                    overrideFill = palette.dockSurface
                )
                .padding(vertical = 12.dp, horizontal = 8.dp)
                .testTag("main_navigation_rail"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                val isSel = item.index == selectedIndex
                val tint = if (isSel) palette.dockAccent else palette.textSecondary
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(pillShape)
                        .then(
                            if (isSel) {
                                Modifier.background(palette.dockSelectedFill)
                            } else {
                                Modifier
                            }
                        )
                        .springPressScale(enabled = !reducedMotion, pressedScale = 0.94f, depressDp = 0.5.dp)
                        .clickable {
                            if (!isSel) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item.index)
                            }
                        }
                        .testTag(item.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        color = tint,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = appFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Redesigned Floating Action Button complementing the Liquid Glass dock:
 * luminous primary pill/squircle with specular top edge & spring press feedback.
 */
@Composable
fun LiquidGlassFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    palette: ResolvedThemePalette = LocalEtchaPalette.current,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val fabShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .size(56.dp)
            .shadow(
                elevation = 14.dp,
                shape = fabShape,
                ambientColor = palette.primary.copy(alpha = 0.45f),
                spotColor = palette.primary.copy(alpha = 0.45f)
            )
            .clip(fabShape)
            .drawWithCache {
                val outline = fabShape.createOutline(size, layoutDirection, this)
                val sheen = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.34f),
                    0.5f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.16f)
                )
                val border = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.65f),
                    1f to palette.primary.copy(alpha = 0.45f)
                )
                val strokePx = 1.1.dp.toPx()
                onDrawBehind {
                    drawOutline(outline = outline, color = palette.primary)
                    drawOutline(outline = outline, brush = sheen)
                    drawOutline(outline = outline, brush = border, style = Stroke(width = strokePx))
                }
            }
            .springPressScale(enabled = !reducedMotion, pressedScale = 0.92f, depressDp = 1.5.dp)
            .clickable(role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.onPrimary,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun ProvideEtchaDesignLocals(
    palette: ResolvedThemePalette,
    reducedMotion: Boolean,
    floatingDockBottomPadding: Dp,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalEtchaPalette provides palette,
        LocalReducedMotion provides reducedMotion,
        LocalFloatingDockBottomPadding provides floatingDockBottomPadding,
        content = content
    )
}
