package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTheme
import com.example.ui.ThemeStyles
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.ThemeEffectPreviewCanvas
import com.example.ui.components.recessedWell
import com.example.ui.components.springPressScale
import com.example.ui.components.surface3DCard

@Composable
internal fun FavoriteHeartPillButton(
    isFavorite: Boolean,
    contentDescription: String,
    accentColor: Color,
    isDarkSurface: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEtchaPalette.current
    val rose = palette.favoriteRose
    val heartColor = if (isFavorite) {
        rose
    } else if (isDarkSurface) {
        Color.White.copy(alpha = 0.85f)
    } else {
        ThemeStyles.contrastOn(Color.White)
    }
    val pillBg = if (isFavorite) {
        rose.copy(alpha = 0.18f)
    } else if (isDarkSurface) {
        Color.Black.copy(alpha = 0.42f)
    } else {
        Color.White.copy(alpha = 0.82f)
    }
    val pillBorder = if (isFavorite) rose.copy(alpha = 0.65f) else accentColor.copy(alpha = 0.25f)

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(pillBg)
                .border(0.8.dp, pillBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = contentDescription,
                tint = heartColor,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
internal fun ThemeHeroPreviewCard(
    heroTheme: AppTheme,
    isApplied: Boolean,
    isLocked: Boolean,
    isFavorite: Boolean,
    animatePreview: Boolean,
    cellShape: Shape,
    appFont: FontFamily,
    onToggleFavorite: () -> Unit,
    onUnlockOrApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    val cardColor = if (heroTheme.isGlass) heroTheme.card.copy(alpha = heroTheme.glassAlpha) else heroTheme.card
    val heroPrimary = heroTheme.primary
    val heroAccentText = ThemeStyles.accentOnSurface(heroPrimary, heroTheme.card, fallbackInk = heroTheme.textPrimary)
    val heroOnPrimary = ThemeStyles.contrastOn(heroPrimary)
    val heroBorder = if (heroTheme.isGlass) {
        Color.White.copy(alpha = if (heroTheme.isDark) 0.34f else 0.85f)
    } else {
        heroTheme.border.copy(alpha = 0.7f)
    }

    val heroShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .heightIn(min = 122.dp)
            .surface3DCard(
                shape = heroShape,
                isLight = !heroTheme.isDark,
                primaryColor = heroPrimary,
                isGlass = heroTheme.isGlass,
                elevationDp = 8.dp
            )
            .clip(heroShape)
            .border(1.2.dp, heroBorder, heroShape)
            .testTag("theme_hero_preview")
    ) {
        ThemeEffectPreviewCanvas(
            theme = heroTheme,
            animated = animatePreview && !reducedMotion,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cardColor)
                            .border(0.8.dp, heroBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🧘", fontSize = 16.sp)
                    }
                    Column {
                        AnimatedContent(
                            targetState = heroTheme.name,
                            transitionSpec = {
                                val dur = if (reducedMotion) 0 else 180
                                fadeIn(tween(dur)) togetherWith fadeOut(tween(if (reducedMotion) 0 else 140))
                            },
                            label = "hero_title"
                        ) { name ->
                            Text(
                                text = name,
                                fontFamily = appFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = heroTheme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val styleLabel = heroTheme.badgeLabel ?: when {
                                heroTheme.isGlass -> "LIQUID GLASS"
                                heroTheme.isDark -> "DARK STUDIO"
                                else -> "EDITORIAL"
                            }
                            Text(
                                text = "LIVE PREVIEW · $styleLabel",
                                fontFamily = appFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = heroTheme.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FavoriteHeartPillButton(
                        isFavorite = isFavorite,
                        contentDescription = if (isFavorite) "Remove from favorite themes" else "Add to favorite themes",
                        accentColor = heroPrimary,
                        isDarkSurface = heroTheme.isDark,
                        testTag = "hero_favorite_button",
                        onClick = onToggleFavorite
                    )

                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUnlockOrApply() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isLocked -> palette.supporterGold
                                        isApplied -> heroTheme.card.copy(alpha = 0.85f)
                                        else -> heroPrimary
                                    }
                                )
                                .border(
                                    0.8.dp,
                                    if (isApplied && !isLocked) heroPrimary else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isLocked -> "👑 Unlock"
                                    isApplied -> "✓ Active"
                                    else -> "Apply"
                                },
                                fontFamily = appFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isLocked -> palette.supporterGoldInk
                                    isApplied -> heroAccentText
                                    else -> heroOnPrimary
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            val miniCardShape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .surface3DCard(
                        shape = miniCardShape,
                        isLight = !heroTheme.isDark,
                        primaryColor = heroPrimary,
                        isGlass = heroTheme.isGlass,
                        elevationDp = 3.dp
                    )
                    .clip(miniCardShape)
                    .background(cardColor)
                    .border(0.8.dp, heroBorder, miniCardShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "🔥 14d Streak",
                        fontFamily = appFont,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = heroTheme.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "86% Consistency",
                        fontFamily = appFont,
                        fontSize = 10.sp,
                        color = heroTheme.textSecondary,
                        maxLines = 1
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(true, true, false, true, true).forEachIndexed { idx, done ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .then(
                                    if (done) {
                                        Modifier.surface3DCard(
                                            shape = cellShape,
                                            isLight = !heroTheme.isDark,
                                            primaryColor = heroPrimary,
                                            elevationDp = 2.dp
                                        )
                                    } else {
                                        Modifier.recessedWell(cellShape, isLight = !heroTheme.isDark)
                                    }
                                )
                                .clip(cellShape)
                                .background(
                                    if (done) heroPrimary.copy(alpha = if (idx == 4) 0.28f else 0.18f)
                                    else heroTheme.background.copy(alpha = 0.45f)
                                )
                                .border(
                                    width = if (idx == 4) 1.4.dp else 0.8.dp,
                                    color = if (done) heroPrimary.copy(alpha = 0.78f) else heroTheme.border.copy(alpha = 0.45f),
                                    shape = cellShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (done) "✓" else "${11 + idx}",
                                fontFamily = appFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (done) heroAccentText else heroTheme.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ThemeCategoryFilterChip(
    label: String,
    selected: Boolean,
    isSpecialHighlight: Boolean,
    primaryColor: Color,
    accentTextColor: Color,
    isLightSurface: Boolean,
    cardBgColor: Color,
    borderColor: Color,
    textColor: Color,
    appFont: FontFamily,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val accentGold = palette.supporterGoldOnSurface
    val goldFill = palette.supporterGold
    val bg = when {
        isSpecialHighlight && selected -> goldFill.copy(alpha = 0.25f)
        isSpecialHighlight -> goldFill.copy(alpha = 0.11f)
        selected -> primaryColor.copy(alpha = 0.20f)
        else -> cardBgColor
    }
    val stroke = when {
        isSpecialHighlight -> accentGold.copy(alpha = if (selected) 0.92f else 0.45f)
        selected -> primaryColor
        else -> borderColor
    }
    val labelColor = when {
        isSpecialHighlight -> if (selected) textColor else textColor.copy(alpha = 0.88f)
        selected -> accentTextColor
        else -> textColor
    }
    val chipShape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(chipShape)
            .clickable { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(chipShape)
                .background(bg)
                .border(if (selected) 1.4.dp else 0.8.dp, stroke, chipShape)
                .padding(horizontal = 13.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = appFont,
                fontSize = 12.sp,
                color = labelColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun ThemeSectionHeader(
    sectionTag: String,
    emoji: String,
    title: String,
    subtitle: String,
    count: Int,
    appFont: FontFamily,
    accentTextColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    cardBgColor: Color,
    borderColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp)
            .testTag(sectionTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "$emoji $title",
                fontFamily = appFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontFamily = appFont,
                fontSize = 11.sp,
                color = secondaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(cardBgColor)
                .border(0.6.dp, borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = "$count",
                fontFamily = appFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accentTextColor
            )
        }
    }
}

@Composable
fun ThemeSwatchCard(
    theme: AppTheme,
    selectedTheme: String,
    isSupporter: Boolean,
    appFont: FontFamily,
    screenTextColor: Color,
    screenSecondaryTextColor: Color,
    isPreviewed: Boolean = false,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onSelect: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    val isSelected = selectedTheme == theme.id
    val isLocked = theme.isSupporterOnly && !isSupporter
    val borderColor = when {
        isSelected -> theme.primary
        isPreviewed -> theme.primary.copy(alpha = 0.65f)
        theme.isGlass -> Color.White.copy(alpha = if (theme.isDark) 0.34f else 0.88f)
        else -> theme.border.copy(alpha = 0.55f)
    }
    val swatchAccentText = ThemeStyles.accentOnSurface(theme.primary, theme.card, fallbackInk = theme.textPrimary)
    val swatchOnPrimary = ThemeStyles.contrastOn(theme.primary)
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        horizontalAlignment = Alignment.Start,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_card_${theme.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.42f)
                .springPressScale(enabled = !reducedMotion, pressedScale = 0.97f, depressDp = 1.dp)
                .surface3DCard(
                    shape = cardShape,
                    isLight = !theme.isDark,
                    primaryColor = theme.primary,
                    isGlass = theme.isGlass,
                    elevationDp = if (isSelected) 8.dp else 5.dp
                )
                .clip(cardShape)
                .border(
                    width = if (isSelected) 2.2.dp else if (theme.isGlass) 1.1.dp else 0.8.dp,
                    color = borderColor,
                    shape = cardShape
                )
                .clickable { onSelect() }
        ) {
            ThemeEffectPreviewCanvas(
                theme = theme,
                animated = false,
                modifier = Modifier.matchParentSize()
            )

            val innerCardShape = RoundedCornerShape(11.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .align(Alignment.BottomCenter)
                    .clip(innerCardShape)
                    .background(if (theme.isGlass) theme.card.copy(alpha = theme.glassAlpha) else theme.card)
                    .border(
                        width = if (theme.isGlass) 0.8.dp else 0.5.dp,
                        color = if (theme.isGlass) Color.White.copy(alpha = if (theme.isDark) 0.28f else 0.82f) else theme.border.copy(alpha = 0.45f),
                        shape = innerCardShape
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(theme.ambientHighlight))
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(theme.primary))
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(theme.textPrimary.copy(alpha = 0.78f)))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(theme.primary.copy(alpha = 0.22f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Aa",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = appFont,
                            color = swatchAccentText
                        )
                    }
                }
            }

            val topBadge = theme.badgeLabel ?: when {
                theme.isGlass -> "GLASS"
                theme.isSupporterOnly -> "VIP"
                else -> null
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                FavoriteHeartPillButton(
                    isFavorite = isFavorite,
                    contentDescription = if (isFavorite) "Unfavorite ${theme.name}" else "Favorite ${theme.name}",
                    accentColor = theme.primary,
                    isDarkSurface = theme.isDark,
                    testTag = "theme_favorite_${theme.id}",
                    onClick = onToggleFavorite
                )

                if (topBadge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                if (theme.isSupporterOnly) palette.supporterGold.copy(alpha = 0.90f)
                                else theme.card.copy(alpha = if (theme.isGlass) 0.78f else 0.88f)
                            )
                            .border(
                                0.6.dp,
                                if (theme.isSupporterOnly) palette.supporterGold else Color.White.copy(alpha = if (theme.isDark) 0.28f else 0.7f),
                                RoundedCornerShape(7.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (theme.isSupporterOnly) "★ $topBadge" else topBadge,
                            fontFamily = appFont,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (theme.isSupporterOnly) palette.supporterGoldInk else theme.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            if (isLocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.60f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Supporter Locked",
                        tint = palette.supporterGold,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(theme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = swatchOnPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = theme.name,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            fontFamily = appFont,
            color = if (isSelected) screenTextColor else screenSecondaryTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
fun CustomThemeSwatchCard(
    selectedTheme: String,
    appFont: FontFamily,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color = textColor.copy(alpha = 0.7f),
    customBgColor: Color = primaryColor.copy(alpha = 0.10f),
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onSelect: () -> Unit
) {
    val isSelected = selectedTheme == "custom"
    val isCustomLight = ThemeStyles.isLightColor(customBgColor)
    val customInk = ThemeStyles.contrastOn(customBgColor)
    val cardShape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_card_custom")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .surface3DCard(
                    shape = cardShape,
                    isLight = isCustomLight,
                    primaryColor = primaryColor,
                    elevationDp = if (isSelected) 7.dp else 4.dp
                )
                .clip(cardShape)
                .background(customBgColor)
                .clickable { onSelect() }
                .border(
                    width = if (isSelected) 2.2.dp else 1.2.dp,
                    color = if (isSelected) primaryColor else primaryColor.copy(alpha = 0.55f),
                    shape = cardShape
                )
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🎨", fontSize = 22.sp)
                    Column {
                        Text(
                            text = "Custom Studio Palette",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = appFont,
                            color = customInk
                        )
                        Text(
                            text = "Adaptive luminance ink on your colors",
                            fontSize = 10.5.sp,
                            fontFamily = appFont,
                            color = customInk.copy(alpha = 0.72f)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FavoriteHeartPillButton(
                        isFavorite = isFavorite,
                        contentDescription = if (isFavorite) "Unfavorite Custom Studio Palette" else "Favorite Custom Studio Palette",
                        accentColor = primaryColor,
                        isDarkSurface = !isCustomLight,
                        testTag = "theme_favorite_custom",
                        onClick = onToggleFavorite
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                            .border(1.dp, customInk.copy(alpha = 0.45f), CircleShape)
                    )
                }
            }
        }
    }
}
