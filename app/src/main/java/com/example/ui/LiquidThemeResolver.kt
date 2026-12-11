package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp

/**
 * Derives per-theme Liquid Glass material hierarchy tokens from each theme's identity.
 * Ensures every theme (light editorial, dark studio, glass silk, elemental, retro CRT, VIP jewel, custom)
 * renders its own coherent translucent material, specular rim, and contrast-safe dock accents.
 */
internal object LiquidThemeResolver {

    fun buildPalette(
        themeId: String,
        appTheme: AppTheme?,
        isDark: Boolean,
        isGlass: Boolean,
        background: Color,
        cardSurface: Color,
        modalSurface: Color,
        neutralWell: Color,
        primary: Color,
        onPrimary: Color,
        accentOnSurface: Color,
        border: Color,
        textPrimary: Color,
        textSecondary: Color,
        danger: Color,
        onDanger: Color,
        positive: Color
    ): ResolvedThemePalette {
        val category = if (themeId == "custom") "custom" else (appTheme?.category ?: if (isDark) "dark" else "light")
        val effectStyle = if (themeId == "custom") "solid" else (appTheme?.effectStyle ?: "solid")
        val rawCard = appTheme?.card ?: modalSurface

        val ambientStart: Color
        val ambientEnd: Color
        val ambientHighlight: Color
        val ambientTertiary: Color

        when (category) {
            "glass", "elemental" -> {
                ambientStart = appTheme?.ambientStart ?: background
                ambientEnd = appTheme?.ambientEnd ?: background
                ambientHighlight = appTheme?.ambientHighlight ?: primary
                ambientTertiary = appTheme?.ambientTertiary ?: primary
            }
            "light" -> {
                ambientStart = lerp(background, Color.White, 0.24f)
                ambientEnd = lerp(background, rawCard, 0.70f)
                ambientHighlight = lerp(primary, Color.White, 0.30f)
                ambientTertiary = lerp(rawCard, primary, 0.14f)
            }
            "retro" -> {
                ambientStart = background
                ambientEnd = lerp(background, rawCard, 0.75f)
                ambientHighlight = primary
                ambientTertiary = lerp(rawCard, primary, 0.35f)
            }
            "vip" -> {
                ambientStart = if (isDark) lerp(background, Color.Black, 0.16f) else lerp(background, Color.White, 0.18f)
                ambientEnd = lerp(background, rawCard, 0.68f)
                ambientHighlight = primary
                ambientTertiary = lerp(rawCard, primary, 0.28f)
            }
            else -> { // "dark" or "custom"
                ambientStart = when {
                    themeId == "matte_black" -> background
                    isDark -> lerp(background, Color.Black, 0.18f)
                    else -> lerp(background, Color.White, 0.20f)
                }
                ambientEnd = lerp(background, rawCard, 0.60f)
                ambientHighlight = primary
                ambientTertiary = lerp(rawCard, primary, 0.22f)
            }
        }

        val glassSurface: Color
        val elevatedGlassSurface: Color
        val subtleGlassSurface: Color
        val dockSurface: Color
        val specularTopEdge: Color
        val specularBottomEdge: Color
        val ambientShadow: Color

        when (category) {
            "glass", "elemental" -> {
                val baseAlpha = (appTheme?.glassAlpha ?: 0.64f).coerceIn(0.50f, 0.85f)
                glassSurface = rawCard.copy(alpha = baseAlpha)
                elevatedGlassSurface = lerp(rawCard, background, 0.10f)
                    .copy(alpha = (baseAlpha + 0.16f).coerceAtMost(0.88f))
                subtleGlassSurface = rawCard.copy(alpha = (baseAlpha - 0.14f).coerceAtLeast(0.36f))
                dockSurface = if (isDark) {
                    lerp(modalSurface, primary, 0.08f).copy(alpha = 0.84f)
                } else {
                    lerp(modalSurface, Color.White, 0.38f).copy(alpha = 0.88f)
                }
                specularTopEdge = when (effectStyle) {
                    "volcano_magma" -> Color(0xFFFFB284).copy(alpha = 0.42f)
                    "frozen_liquid" -> Color(0xFFDFF6FF).copy(alpha = if (isDark) 0.50f else 0.88f)
                    else -> if (isDark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.88f)
                }
                specularBottomEdge = border.copy(alpha = if (isDark) 0.34f else 0.40f)
                ambientShadow = if (isDark) {
                    Color.Black.copy(alpha = 0.40f)
                } else {
                    lerp(border, Color.Black, 0.25f).copy(alpha = 0.16f)
                }
            }
            "light" -> {
                glassSurface = lerp(rawCard, Color.White, 0.34f).copy(alpha = 0.86f)
                elevatedGlassSurface = lerp(rawCard, Color.White, 0.48f).copy(alpha = 0.91f)
                subtleGlassSurface = rawCard.copy(alpha = 0.64f)
                dockSurface = lerp(rawCard, Color.White, 0.58f).copy(alpha = 0.90f)
                specularTopEdge = Color.White.copy(alpha = 0.82f)
                specularBottomEdge = border.copy(alpha = 0.28f)
                ambientShadow = lerp(border, Color.Black, 0.30f).copy(alpha = 0.12f)
            }
            "retro" -> {
                glassSurface = rawCard.copy(alpha = 0.85f)
                elevatedGlassSurface = lerp(rawCard, primary, 0.06f).copy(alpha = 0.90f)
                subtleGlassSurface = rawCard.copy(alpha = 0.62f)
                dockSurface = lerp(rawCard, primary, 0.08f).copy(alpha = 0.90f)
                specularTopEdge = lerp(Color.White, primary, 0.52f).copy(alpha = 0.32f)
                specularBottomEdge = border.copy(alpha = 0.55f)
                ambientShadow = Color.Black.copy(alpha = 0.45f)
            }
            "vip" -> {
                glassSurface = if (isDark) {
                    lerp(rawCard, Color.White, 0.04f).copy(alpha = 0.83f)
                } else {
                    lerp(rawCard, Color.White, 0.38f).copy(alpha = 0.86f)
                }
                elevatedGlassSurface = lerp(rawCard, primary, 0.07f).copy(alpha = 0.90f)
                subtleGlassSurface = rawCard.copy(alpha = 0.62f)
                dockSurface = lerp(modalSurface, primary, 0.07f).copy(alpha = 0.90f)
                specularTopEdge = lerp(Color.White, primary, 0.30f)
                    .copy(alpha = if (isDark) 0.36f else 0.82f)
                specularBottomEdge = border.copy(alpha = if (isDark) 0.42f else 0.35f)
                ambientShadow = if (isDark) Color.Black.copy(alpha = 0.44f) else border.copy(alpha = 0.20f)
            }
            else -> { // "dark" or "custom"
                glassSurface = if (isDark) {
                    lerp(modalSurface, Color.White, 0.04f).copy(alpha = 0.84f)
                } else {
                    lerp(modalSurface, Color.White, 0.32f).copy(alpha = 0.86f)
                }
                elevatedGlassSurface = if (isDark) {
                    lerp(modalSurface, Color.White, 0.07f).copy(alpha = 0.90f)
                } else {
                    lerp(modalSurface, Color.White, 0.44f).copy(alpha = 0.91f)
                }
                subtleGlassSurface = modalSurface.copy(alpha = if (isDark) 0.60f else 0.64f)
                dockSurface = if (isDark) {
                    lerp(modalSurface, primary, 0.06f).copy(alpha = 0.89f)
                } else {
                    lerp(modalSurface, Color.White, 0.50f).copy(alpha = 0.90f)
                }
                specularTopEdge = if (isDark) {
                    Color.White.copy(alpha = if (themeId == "matte_black") 0.18f else 0.24f)
                } else {
                    Color.White.copy(alpha = 0.80f)
                }
                specularBottomEdge = if (isDark) Color.Black.copy(alpha = 0.45f) else border.copy(alpha = 0.30f)
                ambientShadow = if (isDark) Color.Black.copy(alpha = 0.38f) else border.copy(alpha = 0.15f)
            }
        }

        val opaqueDockSurface = dockSurface.compositeOver(background)
        val dockAccent = ThemeStyles.accentOnSurface(primary, opaqueDockSurface, fallbackInk = textPrimary)
        val dockSelectedFill = primary.copy(alpha = if (isDark) 0.22f else 0.16f)

        return ResolvedThemePalette(
            isDark = isDark,
            isGlass = isGlass,
            background = background,
            cardSurface = cardSurface,
            modalSurface = modalSurface,
            neutralWell = neutralWell,
            primary = primary,
            onPrimary = onPrimary,
            accentOnSurface = accentOnSurface,
            border = border,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            danger = danger,
            onDanger = onDanger,
            positive = positive,
            themeId = themeId,
            category = category,
            effectStyle = effectStyle,
            glassSurface = glassSurface,
            elevatedGlassSurface = elevatedGlassSurface,
            subtleGlassSurface = subtleGlassSurface,
            dockSurface = dockSurface,
            dockSelectedFill = dockSelectedFill,
            dockAccent = dockAccent,
            specularTopEdge = specularTopEdge,
            specularBottomEdge = specularBottomEdge,
            ambientStart = ambientStart,
            ambientEnd = ambientEnd,
            ambientHighlight = ambientHighlight,
            ambientTertiary = ambientTertiary,
            ambientShadow = ambientShadow
        )
    }
}
