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
                val baseAlpha = (appTheme?.glassAlpha ?: 0.66f).coerceIn(0.52f, 0.85f)
                glassSurface = rawCard.copy(alpha = baseAlpha)
                elevatedGlassSurface = lerp(rawCard, primary, if (isDark) 0.08f else 0.05f)
                    .let { lerp(it, if (isDark) Color.White else Color.White, if (isDark) 0.05f else 0.20f) }
                    .copy(alpha = (baseAlpha + 0.16f).coerceAtMost(0.90f))
                subtleGlassSurface = rawCard.copy(alpha = (baseAlpha - 0.16f).coerceAtLeast(0.36f))
                dockSurface = if (isDark) {
                    lerp(modalSurface, primary, 0.08f).copy(alpha = 0.90f)
                } else {
                    lerp(modalSurface, Color.White, 0.44f).copy(alpha = 0.92f)
                }
                specularTopEdge = when (effectStyle) {
                    "volcano_magma" -> Color(0xFFFFBC94).copy(alpha = 0.48f)
                    "frozen_liquid" -> Color(0xFFE3F7FF).copy(alpha = if (isDark) 0.54f else 0.90f)
                    else -> if (isDark) {
                        lerp(Color.White, primary, 0.16f).copy(alpha = 0.34f)
                    } else {
                        Color.White.copy(alpha = 0.90f)
                    }
                }
                specularBottomEdge = if (isDark) {
                    lerp(border, Color.White, 0.08f).copy(alpha = 0.36f)
                } else {
                    border.copy(alpha = 0.36f)
                }
                ambientShadow = if (isDark) {
                    Color.Black.copy(alpha = 0.42f)
                } else {
                    lerp(border, Color.Black, 0.25f).copy(alpha = 0.16f)
                }
            }
            "light" -> {
                glassSurface = lerp(rawCard, Color.White, 0.36f).copy(alpha = 0.86f)
                elevatedGlassSurface = lerp(rawCard, Color.White, 0.54f).copy(alpha = 0.92f)
                subtleGlassSurface = lerp(rawCard, background, 0.18f).copy(alpha = 0.62f)
                dockSurface = lerp(rawCard, Color.White, 0.62f).copy(alpha = 0.92f)
                specularTopEdge = Color.White.copy(alpha = 0.88f)
                specularBottomEdge = border.copy(alpha = 0.30f)
                ambientShadow = lerp(border, Color.Black, 0.30f).copy(alpha = 0.12f)
            }
            "retro" -> {
                glassSurface = rawCard.copy(alpha = 0.86f)
                elevatedGlassSurface = lerp(rawCard, primary, 0.08f).copy(alpha = 0.92f)
                subtleGlassSurface = rawCard.copy(alpha = 0.58f)
                dockSurface = lerp(rawCard, primary, 0.09f).copy(alpha = 0.92f)
                specularTopEdge = lerp(Color.White, primary, 0.46f).copy(alpha = 0.38f)
                specularBottomEdge = border.copy(alpha = 0.50f)
                ambientShadow = Color.Black.copy(alpha = 0.46f)
            }
            "vip" -> {
                glassSurface = if (isDark) {
                    lerp(rawCard, Color.White, 0.05f).copy(alpha = 0.84f)
                } else {
                    lerp(rawCard, Color.White, 0.40f).copy(alpha = 0.87f)
                }
                elevatedGlassSurface = lerp(rawCard, primary, 0.09f)
                    .let { if (isDark) lerp(it, Color.White, 0.04f) else lerp(it, Color.White, 0.22f) }
                    .copy(alpha = 0.92f)
                subtleGlassSurface = rawCard.copy(alpha = 0.58f)
                dockSurface = lerp(modalSurface, primary, 0.08f).copy(alpha = 0.92f)
                specularTopEdge = lerp(Color.White, primary, 0.28f)
                    .copy(alpha = if (isDark) 0.40f else 0.86f)
                specularBottomEdge = border.copy(alpha = if (isDark) 0.40f else 0.34f)
                ambientShadow = if (isDark) Color.Black.copy(alpha = 0.45f) else border.copy(alpha = 0.20f)
            }
            else -> { // "dark" or "custom"
                glassSurface = if (isDark) {
                    lerp(modalSurface, Color.White, 0.045f).copy(alpha = 0.84f)
                } else {
                    lerp(modalSurface, Color.White, 0.34f).copy(alpha = 0.86f)
                }
                elevatedGlassSurface = if (isDark) {
                    lerp(modalSurface, primary, 0.06f).let { lerp(it, Color.White, 0.055f) }.copy(alpha = 0.91f)
                } else {
                    lerp(modalSurface, Color.White, 0.50f).copy(alpha = 0.92f)
                }
                subtleGlassSurface = modalSurface.copy(alpha = if (isDark) 0.56f else 0.60f)
                dockSurface = if (isDark) {
                    lerp(modalSurface, primary, 0.08f).copy(alpha = 0.91f)
                } else {
                    lerp(modalSurface, Color.White, 0.56f).copy(alpha = 0.92f)
                }
                specularTopEdge = if (isDark) {
                    lerp(Color.White, primary, 0.16f).copy(alpha = if (themeId == "matte_black") 0.22f else 0.30f)
                } else {
                    Color.White.copy(alpha = 0.86f)
                }
                specularBottomEdge = if (isDark) {
                    lerp(border, Color.Black, 0.32f).copy(alpha = 0.42f)
                } else {
                    border.copy(alpha = 0.28f)
                }
                ambientShadow = if (isDark) Color.Black.copy(alpha = 0.40f) else border.copy(alpha = 0.15f)
            }
        }

        val opaqueDockSurface = dockSurface.compositeOver(background)
        val dockAccent = ThemeStyles.accentOnSurface(primary, opaqueDockSurface, fallbackInk = textPrimary)
        val dockSelectedFill = primary.copy(alpha = if (isDark) 0.25f else 0.18f)
        val supporterGold = if (isDark) Color(0xFFFFD700) else Color(0xFFE6AF00)
        val supporterGoldOnSurface = ThemeStyles.accentOnSurface(
            accent = if (isDark) Color(0xFFFFD700) else Color(0xFF9A5B00),
            surface = modalSurface,
            fallbackInk = textPrimary
        )
        val supporterGoldInk = ThemeStyles.contrastOn(supporterGold)
        val favoriteRose = Color(0xFFFF4D6D)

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
            ambientShadow = ambientShadow,
            supporterGold = supporterGold,
            supporterGoldOnSurface = supporterGoldOnSurface,
            supporterGoldInk = supporterGoldInk,
            favoriteRose = favoriteRose
        )
    }
}
