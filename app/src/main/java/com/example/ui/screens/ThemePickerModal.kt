package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTheme
import com.example.ui.HabitViewModel
import com.example.ui.ThemeData
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidAmbientBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.MotionSpecs
import com.example.ui.components.recessedWell
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ThemePickerModal(
    viewModel: HabitViewModel,
    onClose: () -> Unit,
    onOpenDonate: () -> Unit = {}
) {
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val calendarCellShapeName by viewModel.calendarCellShape.collectAsStateWithLifecycle()
    val isSupporter by viewModel.isSupporter.collectAsStateWithLifecycle()
    val favoriteThemes by viewModel.favoriteThemes.collectAsStateWithLifecycle()
    val ambientMotionEnabled by viewModel.ambientMotionEnabled.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current

    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val isCurrentLight = !palette.isDark

    var previewThemeId by remember(selectedTheme) { mutableStateOf(selectedTheme) }
    val activePreviewThemeId = previewThemeId
    val heroAppTheme = remember(activePreviewThemeId, customHex, customBgHex) {
        if (activePreviewThemeId == "custom") {
            val isLight = ThemeStyles.isLightTheme("custom", customBgHex)
            AppTheme(
                id = "custom",
                name = "Custom Studio Palette",
                isDark = !isLight,
                background = ThemeStyles.getBackgroundColor("custom", customBgHex),
                card = ThemeStyles.getCardBackgroundColor("custom", customBgHex),
                primary = ThemeStyles.getPrimaryColor("custom", customHex),
                border = ThemeStyles.getBorderColor("custom", customBgHex),
                textPrimary = ThemeStyles.getTextColor("custom", customBgHex),
                textSecondary = ThemeStyles.getSecondaryTextColor("custom", customBgHex),
                category = if (isLight) "light" else "dark",
                badgeLabel = "CUSTOM"
            )
        } else {
            ThemeStyles.getAppTheme(activePreviewThemeId)
        }
    }

    val cardBgColor = palette.cardSurface
    val modalCardColor = palette.modalSurface
    val borderColor = palette.border
    val primaryColor = palette.primary
    val accentTextColor = palette.accentOnSurface
    val appFont = ThemeStyles.getSelectedFontFamily(selectedFont)
    val textColor = palette.textPrimary
    val secondaryTextColor = palette.textSecondary
    val activeCellShape = ThemeStyles.getCalendarCellShape(calendarCellShapeName)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }
    var lockedThemeToPreview by remember { mutableStateOf<AppTheme?>(null) }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val scope = rememberCoroutineScope()
    val closeAndDismiss = {
        if (reducedMotion) {
            onClose()
        } else {
            visible = false
            scope.launch {
                delay(160)
                onClose()
            }
        }
    }

    BackHandler(enabled = visible) { closeAndDismiss() }

    CompositionLocalProvider(LocalEtchaPalette provides palette) {
        Dialog(
            onDismissRequest = { closeAndDismiss() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = if (reducedMotion) EnterTransition.None else {
                    slideInVertically(
                        animationSpec = MotionSpecs.SlideIntOffsetSpring,
                        initialOffsetY = { it / 3 }
                    ) + fadeIn(tween(200))
                },
                exit = if (reducedMotion) ExitTransition.None else {
                    slideOutVertically(
                        animationSpec = tween(170),
                        targetOffsetY = { it / 2 }
                    ) + fadeOut(tween(150))
                },
                modifier = Modifier.fillMaxSize()
            ) {
                LiquidAmbientBackdrop(
                    selectedTheme = activePreviewThemeId,
                    customPrimaryHex = customHex,
                    customBackgroundHex = customBgHex,
                    animateMotion = ambientMotionEnabled && !reducedMotion,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(modifier = Modifier.fillMaxSize().imePadding()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { closeAndDismiss() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Close",
                                    tint = textColor
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Theme Studio",
                                    fontFamily = appFont,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ThemeData.ALL_THEMES.size} curated themes & Liquid Glass shaders",
                                    fontFamily = appFont,
                                    fontSize = 10.5.sp,
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setAmbientMotionEnabled(!ambientMotionEnabled) }
                                    .testTag("theme_studio_motion_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (ambientMotionEnabled) primaryColor.copy(alpha = 0.2f) else cardBgColor)
                                        .border(0.8.dp, if (ambientMotionEnabled) primaryColor else borderColor, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (ambientMotionEnabled) "✨ Motion On" else "Motion Off",
                                        fontFamily = appFont,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (ambientMotionEnabled) accentTextColor else secondaryTextColor
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    closeAndDismiss()
                                    onOpenDonate()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Text("👑", fontSize = 18.sp)
                            }
                        }

                        val chipScroll = rememberScrollState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(chipScroll)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeCategoryFilterChip(
                                label = "✨ All (${ThemeData.ALL_THEMES.size})",
                                selected = selectedCategory == "all",
                                isSpecialHighlight = false,
                                primaryColor = primaryColor,
                                accentTextColor = accentTextColor,
                                isLightSurface = isCurrentLight,
                                cardBgColor = cardBgColor,
                                borderColor = borderColor,
                                textColor = textColor,
                                appFont = appFont,
                                testTag = "theme_filter_all",
                                onClick = { selectedCategory = "all" }
                            )

                            ThemeCategoryFilterChip(
                                label = "❤️ Favorites (${favoriteThemes.size})",
                                selected = selectedCategory == "favorites",
                                isSpecialHighlight = false,
                                primaryColor = primaryColor,
                                accentTextColor = accentTextColor,
                                isLightSurface = isCurrentLight,
                                cardBgColor = cardBgColor,
                                borderColor = borderColor,
                                textColor = textColor,
                                appFont = appFont,
                                testTag = "theme_filter_favorites",
                                onClick = { selectedCategory = "favorites" }
                            )

                            ThemeData.CATEGORIES.forEach { cat ->
                                val count = ThemeData.ALL_THEMES.count { it.category == cat.id }
                                val isSelected = selectedCategory == cat.id
                                val isVipOrElemental = cat.id == "vip" || cat.id == "elemental"
                                ThemeCategoryFilterChip(
                                    label = "${cat.emoji} ${cat.title} ($count)",
                                    selected = isSelected,
                                    isSpecialHighlight = isVipOrElemental,
                                    primaryColor = primaryColor,
                                    accentTextColor = accentTextColor,
                                    isLightSurface = isCurrentLight,
                                    cardBgColor = cardBgColor,
                                    borderColor = borderColor,
                                    textColor = textColor,
                                    appFont = appFont,
                                    testTag = "theme_filter_${cat.id}",
                                    onClick = { selectedCategory = cat.id }
                                )
                            }
                        }

                        val visibleCategories = remember(selectedCategory) {
                            when (selectedCategory) {
                                "all" -> ThemeData.CATEGORIES
                                "favorites" -> emptyList()
                                else -> ThemeData.CATEGORIES.filter { it.id == selectedCategory }
                            }
                        }

                        val favoriteThemeItems = remember(favoriteThemes, searchQuery) {
                            ThemeData.ALL_THEMES.filter { theme ->
                                theme.id in favoriteThemes &&
                                    (searchQuery.isBlank() ||
                                        theme.name.contains(searchQuery, ignoreCase = true) ||
                                        (theme.badgeLabel?.contains(searchQuery, ignoreCase = true) == true))
                            }
                        }

                        val includeCustom = remember(searchQuery, selectedCategory, favoriteThemes) {
                            val matchesQuery = searchQuery.isBlank() ||
                                "custom studio palette".contains(searchQuery, ignoreCase = true)
                            when (selectedCategory) {
                                "favorites" -> matchesQuery && ("custom" in favoriteThemes)
                                "all", "light", "dark" -> matchesQuery
                                else -> false
                            }
                        }

                        val gridState = rememberLazyGridState()
                        LaunchedEffect(selectedCategory) {
                            gridState.scrollToItem(0)
                        }

                        val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp)
                                .testTag("theme_picker_grid"),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 84.dp + navBarBottomInset),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(
                                key = "studio_hero_preview",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                ThemeHeroPreviewCard(
                                    heroTheme = heroAppTheme,
                                    isApplied = selectedTheme == heroAppTheme.id,
                                    isLocked = heroAppTheme.isSupporterOnly && !isSupporter,
                                    isFavorite = heroAppTheme.id in favoriteThemes,
                                    animatePreview = ambientMotionEnabled,
                                    cellShape = activeCellShape,
                                    appFont = appFont,
                                    onToggleFavorite = { viewModel.toggleFavoriteTheme(heroAppTheme.id) },
                                    onUnlockOrApply = {
                                        if (heroAppTheme.isSupporterOnly && !isSupporter) {
                                            lockedThemeToPreview = heroAppTheme
                                        } else {
                                            viewModel.setSelectedTheme(heroAppTheme.id)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            item(
                                key = "studio_search_bar",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = {
                                        Text(
                                            "Search Volcano, Glacier, Glass, Cream, VIP...",
                                            fontFamily = appFont,
                                            fontSize = 12.5.sp,
                                            color = secondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = cardBgColor,
                                        unfocusedContainerColor = cardBgColor,
                                        focusedBorderColor = primaryColor,
                                        unfocusedBorderColor = borderColor,
                                        focusedTextColor = textColor,
                                        unfocusedTextColor = textColor,
                                        cursorColor = primaryColor
                                    ),
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = appFont, fontSize = 13.5.sp),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .recessedWell(RoundedCornerShape(14.dp), isLight = isCurrentLight)
                                )
                            }

                            if (selectedCategory == "favorites") {
                                if (favoriteThemeItems.isEmpty() && !includeCustom) {
                                    item(
                                        key = "favorites_empty_state",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        LiquidGlassCard(
                                            palette = palette,
                                            tier = LiquidGlassTier.CARD,
                                            shape = RoundedCornerShape(18.dp),
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp)
                                                .testTag("favorites_empty_state")
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text("🤍", fontSize = 30.sp)
                                                Text(
                                                    text = if (searchQuery.isBlank()) "No Favorite Themes Yet" else "No matching favorites",
                                                    fontFamily = appFont,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textColor,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = if (searchQuery.isBlank()) {
                                                        "Tap the heart icon on any theme card or in the live preview above to pin your favorites here."
                                                    } else {
                                                        "Try clearing your search filter to see all pinned favorite themes."
                                                    },
                                                    fontFamily = appFont,
                                                    fontSize = 12.sp,
                                                    color = secondaryTextColor,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    item(
                                        key = "header_favorites",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        ThemeSectionHeader(
                                            sectionTag = "theme_section_favorites",
                                            emoji = "❤️",
                                            title = "Favorite Themes",
                                            subtitle = "Your pinned studios & shaders for instant switching",
                                            count = favoriteThemeItems.size + if (includeCustom) 1 else 0,
                                            appFont = appFont,
                                            accentTextColor = accentTextColor,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            cardBgColor = cardBgColor,
                                            borderColor = borderColor
                                        )
                                    }

                                    items(
                                        items = favoriteThemeItems,
                                        key = { "fav_${it.id}" }
                                    ) { theme ->
                                        ThemeSwatchCard(
                                            theme = theme,
                                            selectedTheme = selectedTheme,
                                            isSupporter = isSupporter,
                                            isFavorite = true,
                                            appFont = appFont,
                                            screenTextColor = textColor,
                                            screenSecondaryTextColor = secondaryTextColor,
                                            isPreviewed = activePreviewThemeId == theme.id,
                                            onToggleFavorite = { viewModel.toggleFavoriteTheme(theme.id) },
                                            onSelect = {
                                                previewThemeId = theme.id
                                                if (theme.isSupporterOnly && !isSupporter) {
                                                    lockedThemeToPreview = theme
                                                } else {
                                                    viewModel.setSelectedTheme(theme.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            visibleCategories.forEach { category ->
                                val catThemes = ThemeData.ALL_THEMES.filter { theme ->
                                    theme.category == category.id &&
                                        (searchQuery.isBlank() ||
                                            theme.name.contains(searchQuery, ignoreCase = true) ||
                                            (theme.badgeLabel?.contains(searchQuery, ignoreCase = true) == true) ||
                                            category.title.contains(searchQuery, ignoreCase = true))
                                }
                                if (catThemes.isNotEmpty()) {
                                    item(
                                        key = "header_${category.id}",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        ThemeSectionHeader(
                                            sectionTag = "theme_section_${category.id}",
                                            emoji = category.emoji,
                                            title = category.title,
                                            subtitle = category.subtitle,
                                            count = catThemes.size,
                                            appFont = appFont,
                                            accentTextColor = accentTextColor,
                                            textColor = textColor,
                                            secondaryTextColor = secondaryTextColor,
                                            cardBgColor = cardBgColor,
                                            borderColor = borderColor
                                        )
                                    }

                                    items(
                                        items = catThemes,
                                        key = { it.id }
                                    ) { theme ->
                                        ThemeSwatchCard(
                                            theme = theme,
                                            selectedTheme = selectedTheme,
                                            isPreviewed = activePreviewThemeId == theme.id,
                                            isSupporter = isSupporter,
                                            isFavorite = theme.id in favoriteThemes,
                                            appFont = appFont,
                                            screenTextColor = textColor,
                                            screenSecondaryTextColor = secondaryTextColor,
                                            onToggleFavorite = { viewModel.toggleFavoriteTheme(theme.id) },
                                            onSelect = {
                                                previewThemeId = theme.id
                                                if (theme.isSupporterOnly && !isSupporter) {
                                                    lockedThemeToPreview = theme
                                                } else {
                                                    viewModel.setSelectedTheme(theme.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            if (includeCustom) {
                                item(
                                    key = "header_custom",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    Text(
                                        text = "🎨 Custom Studio Palette",
                                        fontFamily = appFont,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                                item(
                                    key = "swatch_custom",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    CustomThemeSwatchCard(
                                        selectedTheme = selectedTheme,
                                        isFavorite = "custom" in favoriteThemes,
                                        appFont = appFont,
                                        primaryColor = primaryColor,
                                        customBgColor = ThemeStyles.getBackgroundColor("custom", customBgHex),
                                        textColor = textColor,
                                        secondaryTextColor = secondaryTextColor,
                                        onToggleFavorite = { viewModel.toggleFavoriteTheme("custom") },
                                        onSelect = {
                                            previewThemeId = "custom"
                                            viewModel.setSelectedTheme("custom")
                                        }
                                    )
                                }
                            }
                        }
                    }

                    lockedThemeToPreview?.let { lockedTheme ->
                        LiquidGlassDialog(
                            onDismissRequest = { lockedThemeToPreview = null },
                            palette = palette,
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("👑 ", fontSize = 20.sp)
                                    Text(
                                        text = "Bonus Supporter Theme",
                                        fontFamily = appFont,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.supporterGoldOnSurface,
                                        fontSize = 17.sp
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        lockedThemeToPreview = null
                                        viewModel.setSupporter(true)
                                        viewModel.setSelectedTheme(lockedTheme.id)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.supporterGold,
                                        contentColor = palette.supporterGoldInk
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("✨ Unlock & Apply", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        lockedThemeToPreview = null
                                        closeAndDismiss()
                                        onOpenDonate()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("View Vault", fontFamily = appFont, color = accentTextColor, fontSize = 12.sp)
                                }
                            }
                        ) {
                            Text(
                                text = "«${lockedTheme.name}» is previewing live in the Theme Studio banner.",
                                fontFamily = appFont,
                                fontSize = 13.sp,
                                color = textColor
                            )
                            val previewPalette = remember(lockedTheme.id) {
                                ThemeStyles.resolvePalette(lockedTheme.id)
                            }
                            LiquidGlassCard(
                                palette = previewPalette,
                                tier = LiquidGlassTier.CARD,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Preview Palette" + if (lockedTheme.isGlass) " · Live Shader & Glass" else "",
                                        fontFamily = appFont,
                                        fontSize = 12.sp,
                                        color = previewPalette.textSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(lockedTheme.ambientStart)
                                                .border(1.dp, previewPalette.border, CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(lockedTheme.card)
                                                .border(1.dp, previewPalette.border, CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(lockedTheme.primary)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Activate Supporter Edition (100% free & offline) to apply all VIP themes and extra streak freezes.",
                                fontFamily = appFont,
                                fontSize = 12.sp,
                                color = secondaryTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}
