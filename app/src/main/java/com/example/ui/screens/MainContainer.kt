package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.HabitViewModel
import com.example.ui.ThemeStyles
import com.example.ui.components.FloatingNavClearance
import com.example.ui.components.LiquidAmbientBackdrop
import com.example.ui.components.LiquidGlassFloatingDock
import com.example.ui.components.LiquidGlassFloatingRail
import com.example.ui.components.LiquidNavItem
import com.example.ui.components.ProvideEtchaDesignLocals
import com.example.ui.components.rememberIsSystemReducedMotion

@Composable
fun MainContainer(
    viewModel: HabitViewModel,
    modifier: Modifier = Modifier,
    windowWidthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    openSettingsRequest: Boolean = false,
    onOpenSettingsConsumed: () -> Unit = {}
) {
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    val saveableStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(openSettingsRequest) {
        if (openSettingsRequest) {
            activeTab = 3
            onOpenSettingsConsumed()
        }
    }

    // Intercept back presses on secondary tabs to navigate back to Home first
    BackHandler(enabled = activeTab != 0) {
        activeTab = 0
    }

    val isExpandedLayout = windowWidthSizeClass != WindowWidthSizeClass.Compact
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val ambientMotionEnabled by viewModel.ambientMotionEnabled.collectAsStateWithLifecycle()
    val appFont = remember(selectedFont) { ThemeStyles.getSelectedFontFamily(selectedFont) }

    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val systemReducedMotion = rememberIsSystemReducedMotion()

    val homeLabel = stringResource(R.string.nav_home)
    val analyticsLabel = stringResource(R.string.nav_analytics)
    val historyLabel = stringResource(R.string.nav_history)
    val settingsLabel = stringResource(R.string.nav_settings)

    val navItems = remember(homeLabel, analyticsLabel, historyLabel, settingsLabel) {
        listOf(
            LiquidNavItem(0, "nav_home", homeLabel, Icons.Default.Home),
            LiquidNavItem(1, "nav_analytics", analyticsLabel, Icons.Default.DateRange),
            LiquidNavItem(2, "nav_history", historyLabel, Icons.AutoMirrored.Filled.List),
            LiquidNavItem(3, "nav_settings", settingsLabel, Icons.Default.Settings)
        )
    }

    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var measuredCompactDockHeight by remember { mutableStateOf(0.dp) }
    val effectiveCompactDockHeight = maxOf(measuredCompactDockHeight, navBarBottomInset + 82.dp)

    val navClearance = remember(isExpandedLayout, navBarBottomInset, effectiveCompactDockHeight) {
        if (isExpandedLayout) {
            val expandedContentBottom = navBarBottomInset + 24.dp
            val expandedFabOffset = navBarBottomInset + 20.dp
            FloatingNavClearance(
                contentBottomPadding = expandedContentBottom,
                fabBottomOffset = expandedFabOffset,
                fabScrollClearance = expandedFabOffset + 56.dp + 16.dp
            )
        } else {
            val compactContentBottom = effectiveCompactDockHeight + 22.dp
            val compactFabOffset = effectiveCompactDockHeight + 12.dp
            FloatingNavClearance(
                contentBottomPadding = compactContentBottom,
                fabBottomOffset = compactFabOffset,
                fabScrollClearance = compactFabOffset + 56.dp + 16.dp
            )
        }
    }

    ProvideEtchaDesignLocals(
        palette = palette,
        reducedMotion = systemReducedMotion,
        floatingDockBottomPadding = navClearance.contentBottomPadding,
        floatingNavClearance = navClearance
    ) {
        LiquidAmbientBackdrop(
            selectedTheme = selectedTheme,
            customPrimaryHex = customHex,
            customBackgroundHex = customBgHex,
            animateMotion = ambientMotionEnabled,
            modifier = modifier.fillMaxSize()
        ) {
            val compactSafeInsets = WindowInsets.statusBars
                .union(WindowInsets.displayCutout)
                .union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

            val expandedHorizontalSafeInsets = WindowInsets.displayCutout
                .union(WindowInsets.navigationBars)
                .only(WindowInsetsSides.Horizontal)

            if (isExpandedLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(expandedHorizontalSafeInsets)
                ) {
                    LiquidGlassFloatingRail(
                        items = navItems,
                        selectedIndex = activeTab,
                        onSelect = { activeTab = it },
                        appFont = appFont,
                        palette = palette,
                        modifier = Modifier
                            .statusBarsPadding()
                            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        MainTabContent(
                            activeTab = activeTab,
                            reducedMotion = systemReducedMotion,
                            saveableStateHolder = saveableStateHolder,
                            viewModel = viewModel,
                            isExpandedLayout = true,
                            onNavigateToReports = { trackerId ->
                                viewModel.selectReportTracker(trackerId)
                                activeTab = 1
                            },
                            onNavigateToHistory = { trackerId ->
                                viewModel.selectTracker(trackerId)
                                activeTab = 2
                            }
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(compactSafeInsets)
                    ) {
                        MainTabContent(
                            activeTab = activeTab,
                            reducedMotion = systemReducedMotion,
                            saveableStateHolder = saveableStateHolder,
                            viewModel = viewModel,
                            isExpandedLayout = false,
                            onNavigateToReports = { trackerId ->
                                viewModel.selectReportTracker(trackerId)
                                activeTab = 1
                            },
                            onNavigateToHistory = { trackerId ->
                                viewModel.selectTracker(trackerId)
                                activeTab = 2
                            }
                        )
                    }

                    // Soft edge-feathering scrim behind the floating dock so scrolling content stays quiet beneath glass
                    Spacer(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(effectiveCompactDockHeight + 24.dp)
                            .drawWithCache {
                                val scrimBrush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.42f to palette.background.copy(alpha = 0.56f),
                                    0.82f to palette.background.copy(alpha = 0.86f),
                                    1f to palette.background.copy(alpha = 0.94f)
                                )
                                onDrawBehind {
                                    drawRect(brush = scrimBrush)
                                }
                            }
                    )

                    LiquidGlassFloatingDock(
                        items = navItems,
                        selectedIndex = activeTab,
                        onSelect = { activeTab = it },
                        appFont = appFont,
                        palette = palette,
                        onDockHeightMeasured = { measured ->
                            if (measured != measuredCompactDockHeight) {
                                measuredCompactDockHeight = measured
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    activeTab: Int,
    reducedMotion: Boolean,
    saveableStateHolder: androidx.compose.runtime.saveable.SaveableStateHolder,
    viewModel: HabitViewModel,
    isExpandedLayout: Boolean,
    onNavigateToReports: (String) -> Unit,
    onNavigateToHistory: (String) -> Unit
) {
    AnimatedContent(
        targetState = activeTab,
        transitionSpec = {
            if (reducedMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (fadeIn(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing))) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 90, easing = LinearEasing))
            }
        },
        label = "main_tab_animated_content"
    ) { tab ->
        saveableStateHolder.SaveableStateProvider(key = tab) {
            when (tab) {
                0 -> HomeScreen(
                    viewModel = viewModel,
                    isTwoPane = isExpandedLayout,
                    onNavigateToReports = onNavigateToReports,
                    onNavigateToHistory = onNavigateToHistory
                )
                1 -> ReportScreen(viewModel = viewModel, isTwoPane = isExpandedLayout)
                2 -> UsageScreen(viewModel = viewModel, isTwoPane = isExpandedLayout)
                3 -> PreferencesScreen(viewModel = viewModel, isTwoPane = isExpandedLayout)
            }
        }
    }
}
