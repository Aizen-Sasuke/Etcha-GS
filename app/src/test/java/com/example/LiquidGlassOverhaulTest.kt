package com.example

import android.appwidget.AppWidgetManager
import android.app.Application
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Looper
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDatabase
import com.example.data.HabitEntry
import com.example.data.PreferenceEntry
import com.example.data.Tracker
import com.example.ui.HabitViewModel
import com.example.ui.ThemeData
import com.example.ui.ThemeStyles
import com.example.ui.TrackerConfig
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalFloatingDockBottomPadding
import com.example.ui.components.LocalReducedMotion
import com.example.ui.screens.AddTrackerSheet
import com.example.ui.screens.ArchiveTrackerDialog
import com.example.ui.screens.DailyJournalModal
import com.example.ui.screens.MainContainer
import com.example.ui.screens.ThemePickerModal
import com.example.widget.HabitAppWidgetProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiquidGlassOverhaulTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private val createdViewModels = mutableListOf<HabitViewModel>()

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        resetSingletonDb()
        context.getSharedPreferences("habit_widget_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun teardown() {
        runBlocking {
            createdViewModels.forEach { vm ->
                try {
                    vm.awaitInitialized()
                } catch (_: Exception) {
                }
                vm.clearForTest()
            }
            createdViewModels.clear()
        }
        resetSingletonDb()
        context.getSharedPreferences("habit_widget_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun createTestViewModel(): HabitViewModel {
        val app = context.applicationContext as Application
        return HabitViewModel(app).also { createdViewModels.add(it) }
    }

    private fun resetSingletonDb() {
        try {
            val field = AppDatabase::class.java.getDeclaredField("INSTANCE")
            field.isAccessible = true
            val singleton = field.get(null) as? AppDatabase
            singleton?.close()
            field.set(null, null)
        } catch (_: Exception) {
        }
        context.deleteDatabase("habit_tracker_database")
    }

    @Test
    fun allThemesResolveCoherentLiquidGlassTokensAndWcagDockContrast() {
        assertEquals(47, ThemeData.ALL_THEMES.size)

        ThemeData.ALL_THEMES.forEach { appTheme ->
            val palette = ThemeStyles.resolvePalette(appTheme.id)
            // Built-in palette resolves strictly from cache on second lookup
            val cached = ThemeStyles.resolvePalette(appTheme.id)
            assertSame("Expected cached instance for ${appTheme.id}", palette, cached)

            // Every theme provides cohesive non-transparent Liquid Glass layer hierarchy
            assertTrue("glassSurface alpha out of range for ${appTheme.id}", palette.glassSurface.alpha in 0.45f..0.95f)
            assertTrue("elevatedGlassSurface alpha out of range for ${appTheme.id}", palette.elevatedGlassSurface.alpha in 0.70f..0.96f)
            assertTrue("subtleGlassSurface alpha out of range for ${appTheme.id}", palette.subtleGlassSurface.alpha in 0.30f..0.80f)
            assertTrue("dockSurface alpha out of range for ${appTheme.id}", palette.dockSurface.alpha in 0.75f..0.96f)
            assertTrue("specularTopEdge alpha missing for ${appTheme.id}", palette.specularTopEdge.alpha > 0.10f)
            assertTrue("ambientShadow alpha missing for ${appTheme.id}", palette.ambientShadow.alpha > 0.08f)

            // Dock accent maintains WCAG AA >= 4.5:1 over composited dock surface
            val compositedDock = palette.dockSurface.compositeOver(palette.background)
            val dockContrast = ThemeStyles.contrastRatio(palette.dockAccent, compositedDock)
            assertTrue(
                "dockAccent contrast too low (${dockContrast}) on ${appTheme.id}",
                dockContrast >= 4.5f
            )

            // Primary surface text remains WCAG AA >= 4.5:1
            val textContrast = ThemeStyles.contrastRatio(palette.textPrimary, palette.modalSurface)
            assertTrue(
                "textPrimary contrast too low (${textContrast}) on ${appTheme.id}",
                textContrast >= 4.5f
            )
        }

        // Custom light and dark presets both produce high-contrast Liquid Glass tokens
        val customLight = ThemeStyles.resolvePalette("custom", "#C32021", "#F5EFE6")
        assertFalse(customLight.isDark)
        assertTrue(ThemeStyles.contrastRatio(customLight.dockAccent, customLight.dockSurface.compositeOver(customLight.background)) >= 4.5f)

        val customDark = ThemeStyles.resolvePalette("custom", "#60A5FA", "#0F172A")
        assertTrue(customDark.isDark)
        assertTrue(ThemeStyles.contrastRatio(customDark.dockAccent, customDark.dockSurface.compositeOver(customDark.background)) >= 4.5f)
    }

    @Test
    fun mainContainerFloatingDockAndRailTabNavigationWorkEndToEnd() {
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.trackerDao().getAllTrackersList()
            db.habitDao().insertPreference(PreferenceEntry("has_seen_onboarding", "true"))
        }
        val viewModel = createTestViewModel()
        runBlocking { viewModel.awaitInitialized() }

        composeTestRule.setContent {
            MainContainer(
                viewModel = viewModel,
                windowWidthSizeClass = WindowWidthSizeClass.Compact
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("main_navigation_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_analytics").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_history").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_settings").assertIsDisplayed()

        // Navigate across all 4 tabs via Floating Dock
        composeTestRule.onNodeWithTag("nav_analytics").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preferences_lazy_column").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun reducedMotionAndAmbientMotionPreferenceToggleCleanlyWithoutRegression() {
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.trackerDao().getAllTrackersList()
            db.habitDao().insertPreference(PreferenceEntry("has_seen_onboarding", "true"))
        }
        val viewModel = createTestViewModel()
        runBlocking { viewModel.awaitInitialized() }

        // Default ambient motion is false for calm first render
        assertFalse(viewModel.ambientMotionEnabled.value)

        val palette = ThemeStyles.resolvePalette("liquid_obsidian")
        var observedAmbientMotion = false
        composeTestRule.setContent {
            val motionState by viewModel.ambientMotionEnabled.collectAsStateWithLifecycle()
            observedAmbientMotion = motionState
            CompositionLocalProvider(
                LocalEtchaPalette provides palette,
                LocalReducedMotion provides true,
                LocalFloatingDockBottomPadding provides 108.dp
            ) {
                MainContainer(
                    viewModel = viewModel,
                    windowWidthSizeClass = WindowWidthSizeClass.Compact
                )
            }
        }
        composeTestRule.waitForIdle()

        viewModel.setAmbientMotionEnabled(true)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            observedAmbientMotion && viewModel.ambientMotionEnabled.value
        }

        viewModel.setAmbientMotionEnabled(false)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !observedAmbientMotion && !viewModel.ambientMotionEnabled.value
        }

        composeTestRule.onNodeWithTag("main_navigation_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preferences_lazy_column").assertIsDisplayed()
    }

    @Test
    fun dailyJournalPastReflectionsDisplaysFormattedHabitTitleNotRawTrackerId() {
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.trackerDao().deleteAllTrackers()
            db.habitDao().deleteAllHabitEntries()
            db.trackerDao().insertTracker(
                Tracker(
                    id = "tracker_9991234",
                    title = "Evening Reading",
                    icon = "📚",
                    sortOrder = 0
                )
            )
            db.habitDao().insertEntry(
                HabitEntry(
                    dateString = "2026-11-15",
                    count = 1,
                    notes = "[MOOD:😊] Finished two chapters",
                    trackerId = "tracker_9991234"
                )
            )
            db.habitDao().insertPreference(PreferenceEntry("selected_tracker_id", "tracker_9991234"))
            db.habitDao().insertPreference(PreferenceEntry("has_seen_onboarding", "true"))
        }
        val viewModel = createTestViewModel()
        runBlocking { viewModel.awaitInitialized() }

        composeTestRule.setContent {
            DailyJournalModal(
                viewModel = viewModel,
                onDismiss = {}
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("📖 Past Reflections").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("📚 Evening Reading").assertIsDisplayed()
        composeTestRule.onNodeWithText("Finished two chapters").assertIsDisplayed()
        composeTestRule.onNodeWithText("tracker_9991234").assertDoesNotExist()
    }

    @Test
    fun compactFabClearsFloatingDockAndExpandedRailShowsAllTabsCleanly() {
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.trackerDao().getAllTrackersList()
            db.habitDao().insertPreference(PreferenceEntry("has_seen_onboarding", "true"))
        }
        val viewModel = createTestViewModel()
        runBlocking { viewModel.awaitInitialized() }

        composeTestRule.setContent {
            MainContainer(
                viewModel = viewModel,
                windowWidthSizeClass = WindowWidthSizeClass.Compact
            )
        }
        composeTestRule.waitForIdle()

        val dockBounds = composeTestRule.onNodeWithTag("main_navigation_bar").fetchSemanticsNode().boundsInRoot
        val fabBounds = composeTestRule.onNodeWithTag("floating_add_button").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expected floating FAB bottom (${fabBounds.bottom}) to sit cleanly above dock top (${dockBounds.top})",
            fabBounds.bottom <= dockBounds.top
        )

        // Verify Preferences bottom controls remain reachable on scroll
        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preferences_lazy_column")
            .performScrollToNode(hasTestTag("pref_vacation_mode_card"))
        composeTestRule.onNodeWithTag("pref_vacation_mode_card").assertIsDisplayed()

        // Verify History & Analytics tabs render refined sections cleanly
        composeTestRule.onNodeWithTag("nav_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("History & Logs").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_analytics").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("THIS MONTH'S CONSISTENCY").assertIsDisplayed()
    }

    @Test
    fun expandedWindowShowsFloatingRailAndAllNavigationTargets() {
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.trackerDao().getAllTrackersList()
            db.habitDao().insertPreference(PreferenceEntry("has_seen_onboarding", "true"))
        }
        val viewModel = createTestViewModel()
        runBlocking { viewModel.awaitInitialized() }

        composeTestRule.setContent {
            MainContainer(
                viewModel = viewModel,
                windowWidthSizeClass = WindowWidthSizeClass.Expanded
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("main_navigation_rail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("floating_add_button").assertIsDisplayed()
    }

    @Test
    fun supporterAndWidgetGlassTokensHaveValidContrastAcrossAllThemes() {
        val sampleThemeIds = ThemeData.ALL_THEMES.map { it.id } + "custom"
        sampleThemeIds.forEach { themeId ->
            val palette = ThemeStyles.resolvePalette(themeId, "#C32021", "#EBE4D3")
            val modalGoldContrast = ThemeStyles.contrastRatio(palette.supporterGoldOnSurface, palette.modalSurface)
            assertTrue(
                "supporterGoldOnSurface contrast too low ($modalGoldContrast) for $themeId",
                modalGoldContrast >= 4.5f
            )
            val buttonGoldContrast = ThemeStyles.contrastRatio(palette.supporterGoldInk, palette.supporterGold)
            assertTrue(
                "supporterGoldInk contrast too low ($buttonGoldContrast) for $themeId",
                buttonGoldContrast >= 4.5f
            )

            val argb = ThemeStyles.resolveArgbPalette(themeId, "#C32021", "#EBE4D3")
            assertTrue("glassCardFill should be non-transparent for $themeId", AndroidColor.alpha(argb.glassCardFill) > 150)
            assertTrue("glassRimTop should be non-transparent for $themeId", AndroidColor.alpha(argb.glassRimTop) > 40)
            assertTrue("glassRimBottom should be non-transparent for $themeId", AndroidColor.alpha(argb.glassRimBottom) > 10)
            assertTrue("glassPillFill should be non-transparent for $themeId", AndroidColor.alpha(argb.glassPillFill) > 120)
            assertTrue("glassPillStroke should be non-transparent for $themeId", AndroidColor.alpha(argb.glassPillStroke) > 20)
        }
    }

    @Test
    fun liquidGlassDialogAndMigratedDialogsRenderAndInvokeActions() {
        val palette = ThemeStyles.resolvePalette("frosted_glacier")
        var confirmed = false
        var dismissed = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalEtchaPalette provides palette) {
                LiquidGlassDialog(
                    onDismissRequest = { dismissed = true },
                    palette = palette,
                    title = { Text("Glass Dialog Title") },
                    confirmButton = {
                        Button(
                            onClick = { confirmed = true },
                            modifier = Modifier.testTag("dialog_confirm_btn")
                        ) { Text("Confirm") }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { dismissed = true },
                            modifier = Modifier.testTag("dialog_dismiss_btn")
                        ) { Text("Dismiss") }
                    }
                ) {
                    Text("Body inside translucent Liquid Glass container")
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Glass Dialog Title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Body inside translucent Liquid Glass container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialog_confirm_btn").performClick()
        assertTrue(confirmed)
        composeTestRule.onNodeWithTag("dialog_dismiss_btn").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun archiveDialogRendersWithLiquidGlassAndConfirms() {
        var archiveConfirmedId: String? = null
        val palette = ThemeStyles.resolvePalette("revolutionary_cream")
        composeTestRule.setContent {
            CompositionLocalProvider(LocalEtchaPalette provides palette) {
                ArchiveTrackerDialog(
                    tracker = TrackerConfig(id = "meditate", title = "Meditate", icon = "🧘"),
                    onDismiss = {},
                    onConfirm = { archiveConfirmedId = it },
                    appFont = FontFamily.Default,
                    primaryColor = palette.primary,
                    textColor = palette.textPrimary,
                    secondaryTextColor = palette.textSecondary,
                    cardBgColor = palette.modalSurface,
                    borderColor = palette.border
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Archive habit").assertIsDisplayed().performClick()
        assertEquals("meditate", archiveConfirmedId)
    }

    @Test
    fun addTrackerSheetRendersWithLiquidGlassAndSaveButton() {
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.trackerDao().getAllTrackersList()
            db.habitDao().insertPreference(PreferenceEntry("has_seen_onboarding", "true"))
        }
        val viewModel = createTestViewModel()
        runBlocking { viewModel.awaitInitialized() }

        val palette = ThemeStyles.resolvePalette("revolutionary_cream")
        var sheetDismissed = false
        composeTestRule.setContent {
            CompositionLocalProvider(LocalEtchaPalette provides palette) {
                AddTrackerSheet(
                    visible = true,
                    onDismiss = { sheetDismissed = true },
                    viewModel = viewModel,
                    appFont = FontFamily.Default,
                    primaryColor = palette.primary,
                    textColor = palette.textPrimary,
                    secondaryTextColor = palette.textSecondary,
                    cardBgColor = palette.modalSurface,
                    borderColor = palette.border,
                    selectedTheme = "revolutionary_cream"
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("New Custom Tracker").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create").performScrollTo().assertIsDisplayed()
        assertFalse(sheetDismissed)
    }

    @Test
    fun themePickerInteractiveControlsMeet48dpAccessibilityTargets() {
        val db = AppDatabase.getDatabase(context)
        runBlocking {
            db.trackerDao().getAllTrackersList()
            db.habitDao().insertPreference(PreferenceEntry("has_seen_onboarding", "true"))
        }
        val viewModel = createTestViewModel()
        runBlocking { viewModel.awaitInitialized() }

        composeTestRule.setContent {
            ThemePickerModal(
                viewModel = viewModel,
                onClose = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("theme_filter_all")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("theme_studio_motion_toggle")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("hero_favorite_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun widgetRendersLiquidGlassRimBitmapsAcrossAllThemeCategories() = runBlocking {
        val bitmap = HabitAppWidgetProvider.createGlassCardBitmap(
            widthPx = 320,
            heightPx = 180,
            cornerRadiusPx = 22f,
            fillColor = AndroidColor.argb(230, 240, 236, 226),
            highlightTopColor = AndroidColor.argb(72, 255, 255, 255),
            highlightBottomColor = AndroidColor.TRANSPARENT,
            strokeColor = AndroidColor.argb(210, 255, 255, 255),
            strokeWidthPx = 2f,
            strokeBottomColor = AndroidColor.argb(80, 120, 120, 120),
            fresnelTopColor = AndroidColor.argb(90, 255, 255, 255)
        )
        assertEquals(320, bitmap.width)
        assertEquals(180, bitmap.height)

        val manager = AppWidgetManager.getInstance(context)
        val shadowManager = Shadows.shadowOf(manager)
        val widgetId = shadowManager.createWidget(HabitAppWidgetProvider::class.java, R.layout.widget_habit_today)
        kotlinx.coroutines.delay(200)

        val db = AppDatabase.getDatabase(context)
        db.trackerDao().deleteAllTrackers()
        db.trackerDao().insertTracker(Tracker(id = "walk", title = "Walk", icon = "🌱"))

        val categories = listOf(
            "revolutionary_cream", // light
            "matte_black",         // dark
            "frosted_glacier",     // glass
            "matrix",              // retro
            "royal_gold_vip"       // vip
        )
        val now = LocalDateTime.of(2026, 11, 14, 10, 0)
        categories.forEach { themeId ->
            db.habitDao().insertPreference(PreferenceEntry("selected_theme", themeId))
            HabitAppWidgetProvider.performWidgetUpdate(context, manager, intArrayOf(widgetId), db, now)
            val rendered = shadowManager.getViewFor(widgetId)
            val expectedTitleColor = ThemeStyles.resolveArgbPalette(themeId).textPrimary
            assertEquals(expectedTitleColor, rendered.findViewById<TextView>(R.id.widget_habit_title).currentTextColor)
            assertTrue(rendered.findViewById<ImageView>(R.id.widget_bg_image).drawable != null)
        }
    }
}
