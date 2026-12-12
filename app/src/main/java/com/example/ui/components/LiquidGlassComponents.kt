package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

@Immutable
data class FloatingNavClearance(
    val contentBottomPadding: Dp,
    val fabBottomOffset: Dp,
    val fabScrollClearance: Dp
)

val LocalFloatingNavClearance = staticCompositionLocalOf<FloatingNavClearance?> { null }

@Composable
fun rememberFloatingContentBottomPadding(): Dp {
    val navClearance = LocalFloatingNavClearance.current
    if (navClearance != null) {
        return navClearance.contentBottomPadding
    }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return LocalFloatingDockBottomPadding.current + navBottomInset
}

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
 * High-performance multi-layered 2D Liquid Glass surface modifier driven purely by drawWithCache + drawOutline.
 * Combines a translucent base core, top Fresnel reflection crest, soft diagonal refractive lens wash,
 * subtle bottom bounce light, and crisp specular rim stroke with zero RenderNode blur overhead in lists.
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

    val topGlowAlpha = when (tier) {
        LiquidGlassTier.SUBTLE -> if (palette.isDark) 0.07f else 0.22f
        LiquidGlassTier.CARD -> if (palette.isDark) 0.115f else 0.30f
        LiquidGlassTier.ELEVATED -> if (palette.isDark) 0.16f else 0.38f
        LiquidGlassTier.MODAL -> if (palette.isDark) 0.13f else 0.32f
    }
    val bottomBounceAlpha = when (tier) {
        LiquidGlassTier.SUBTLE -> if (palette.isDark) 0.02f else 0.08f
        LiquidGlassTier.CARD -> if (palette.isDark) 0.045f else 0.14f
        LiquidGlassTier.ELEVATED -> if (palette.isDark) 0.065f else 0.18f
        LiquidGlassTier.MODAL -> if (palette.isDark) 0.05f else 0.15f
    }
    val fresnelHighlight = if (palette.isDark) {
        lerp(Color.White, palette.primary, 0.14f)
    } else {
        Color.White
    }
    val fresnelWash = Brush.verticalGradient(
        0f to fresnelHighlight.copy(alpha = topGlowAlpha),
        0.26f to fresnelHighlight.copy(alpha = topGlowAlpha * 0.24f),
        0.72f to Color.Transparent,
        1f to fresnelHighlight.copy(alpha = bottomBounceAlpha)
    )

    val tintAccent = if (accentGlow) {
        palette.primary.copy(
            alpha = when (tier) {
                LiquidGlassTier.SUBTLE -> if (palette.isDark) 0.03f else 0.025f
                LiquidGlassTier.CARD -> if (palette.isDark) 0.065f else 0.045f
                LiquidGlassTier.ELEVATED -> if (palette.isDark) 0.095f else 0.065f
                LiquidGlassTier.MODAL -> if (palette.isDark) 0.075f else 0.05f
            }
        )
    } else {
        Color.Transparent
    }
    val diagonalLens = Brush.linearGradient(
        0f to Color.White.copy(alpha = if (palette.isDark) topGlowAlpha * 0.45f else topGlowAlpha * 0.55f),
        0.46f to tintAccent,
        1f to Color.Black.copy(alpha = if (palette.isDark) 0.06f else 0.015f),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )

    val midRimAlpha = when (tier) {
        LiquidGlassTier.SUBTLE -> if (palette.isDark) 0.18f else 0.14f
        LiquidGlassTier.CARD -> if (palette.isDark) 0.28f else 0.22f
        LiquidGlassTier.ELEVATED -> if (palette.isDark) 0.36f else 0.28f
        LiquidGlassTier.MODAL -> if (palette.isDark) 0.30f else 0.24f
    }
    val rimBrush = Brush.verticalGradient(
        0f to palette.specularTopEdge,
        0.30f to palette.border.copy(alpha = midRimAlpha),
        0.78f to palette.border.copy(alpha = midRimAlpha * 0.72f),
        1f to palette.specularBottomEdge
    )
    val strokePx = when (tier) {
        LiquidGlassTier.ELEVATED -> 1.25.dp.toPx()
        LiquidGlassTier.MODAL -> 1.15.dp.toPx()
        LiquidGlassTier.CARD -> 1.0.dp.toPx()
        LiquidGlassTier.SUBTLE -> 0.85.dp.toPx()
    }

    onDrawBehind {
        drawOutline(outline = outline, color = baseFill)
        drawOutline(outline = outline, brush = fresnelWash)
        drawOutline(outline = outline, brush = diagonalLens)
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
    val rimColor = if (selected) {
        lerp(Color.White, palette.primary, 0.45f).copy(alpha = 0.88f)
    } else {
        palette.specularTopEdge
    }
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
                    0f to Color.White.copy(alpha = if (selected) 0.24f else if (palette.isDark) 0.11f else 0.28f),
                    0.45f to Color.Transparent,
                    1f to Color.White.copy(alpha = if (selected) 0.04f else if (palette.isDark) 0.03f else 0.10f)
                )
                val border = Brush.verticalGradient(
                    0f to rimColor,
                    1f to if (selected) palette.primary.copy(alpha = 0.85f) else palette.specularBottomEdge
                )
                val strokePx = if (selected) 1.15.dp.toPx() else 0.85.dp.toPx()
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
    onDockHeightMeasured: ((Dp) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dockShape = RoundedCornerShape(30.dp)
    val pillShape = RoundedCornerShape(24.dp)

    val dockPillHeight = (64f * density.fontScale.coerceIn(1f, 1.25f)).dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                if (onDockHeightMeasured != null && size.height > 0) {
                    onDockHeightMeasured(with(density) { size.height.toDp() })
                }
            }
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(dockPillHeight)
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    ambientColor = palette.ambientShadow,
                    spotColor = palette.ambientShadow
                )
                .clip(dockShape)
                .drawWithCache {
                    val outline = dockShape.createOutline(size, layoutDirection, this)
                    val fresnelTint = if (palette.isDark) {
                        lerp(Color.White, palette.primary, 0.15f)
                    } else {
                        Color.White
                    }
                    val topSpecular = Brush.verticalGradient(
                        0f to fresnelTint.copy(alpha = if (palette.isDark) 0.16f else 0.46f),
                        0.32f to palette.primary.copy(alpha = if (palette.isDark) 0.045f else 0.03f),
                        0.76f to Color.Transparent,
                        1f to fresnelTint.copy(alpha = if (palette.isDark) 0.055f else 0.18f)
                    )
                    val rim = Brush.verticalGradient(
                        0f to palette.specularTopEdge,
                        0.34f to palette.border.copy(alpha = if (palette.isDark) 0.34f else 0.28f),
                        1f to palette.specularBottomEdge
                    )
                    val strokePx = 1.2.dp.toPx()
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
                            0f to Color.White.copy(alpha = if (palette.isDark) 0.18f else 0.44f),
                            0.55f to palette.primary.copy(alpha = if (palette.isDark) 0.06f else 0.04f),
                            1f to Color.White.copy(alpha = if (palette.isDark) 0.04f else 0.14f)
                        )
                        val border = Brush.verticalGradient(
                            0f to lerp(Color.White, palette.primary, 0.45f).copy(alpha = if (palette.isDark) 0.52f else 0.45f),
                            1f to palette.primary.copy(alpha = if (palette.isDark) 0.28f else 0.22f)
                        )
                        val strokePx = 0.95.dp.toPx()
                        onDrawBehind {
                            drawOutline(outline = outline, color = palette.dockSelectedFill)
                            drawOutline(outline = outline, brush = gloss)
                            drawOutline(outline = outline, brush = border, style = Stroke(width = strokePx))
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
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    palette: ResolvedThemePalette = LocalEtchaPalette.current,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    confirmButton: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalEtchaPalette provides palette) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.62f else 0.44f))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .pointerInput(onDismissRequest) {
                        detectTapGestures { onDismissRequest() }
                    }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                val dialogShape = RoundedCornerShape(24.dp)
                LiquidGlassCard(
                    palette = palette,
                    tier = LiquidGlassTier.MODAL,
                    overrideFill = lerp(palette.modalSurface, palette.elevatedGlassSurface, 0.35f),
                    shape = dialogShape,
                    contentPadding = PaddingValues(20.dp),
                    modifier = modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .shadow(
                            elevation = 18.dp,
                            shape = dialogShape,
                            ambientColor = palette.ambientShadow,
                            spotColor = palette.ambientShadow
                        )
                        .pointerInput(Unit) {
                            detectTapGestures { }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (title != null) {
                            title()
                        }
                        content()
                        if (dismissButton != null || confirmButton != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                dismissButton?.invoke()
                                confirmButton?.invoke()
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    palette: ResolvedThemePalette = LocalEtchaPalette.current,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val sheetBg = lerp(palette.modalSurface, palette.elevatedGlassSurface, 0.48f)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = if (palette.isDark) 0.58f else 0.40f),
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        val topSheen = Brush.verticalGradient(
                            0f to palette.specularTopEdge.copy(alpha = if (palette.isDark) 0.30f else 0.52f),
                            0.45f to palette.specularTopEdge.copy(alpha = if (palette.isDark) 0.08f else 0.14f),
                            1f to Color.Transparent
                        )
                        val strokePx = 1.dp.toPx()
                        onDrawBehind {
                            drawRect(brush = topSheen)
                            drawLine(
                                color = palette.specularTopEdge,
                                start = Offset(0f, strokePx / 2f),
                                end = Offset(size.width, strokePx / 2f),
                                strokeWidth = strokePx
                            )
                        }
                    }
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(
                            lerp(palette.textSecondary, Color.White, if (palette.isDark) 0.18f else 0.35f)
                                .copy(alpha = 0.48f)
                        )
                )
            }
        },
        modifier = modifier
    ) {
        CompositionLocalProvider(LocalEtchaPalette provides palette) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding(),
                content = content
            )
        }
    }
}

@Composable
fun ProvideEtchaDesignLocals(
    palette: ResolvedThemePalette,
    reducedMotion: Boolean,
    floatingDockBottomPadding: Dp,
    floatingNavClearance: FloatingNavClearance? = null,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalEtchaPalette provides palette,
        LocalReducedMotion provides reducedMotion,
        LocalFloatingDockBottomPadding provides floatingDockBottomPadding,
        LocalFloatingNavClearance provides floatingNavClearance,
        content = content
    )
}
