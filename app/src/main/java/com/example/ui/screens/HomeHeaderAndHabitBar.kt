@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.HabitStats
import com.example.ui.TrackerConfig
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.springPressScale
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val ROUTINE_FILTER_LABELS = mapOf(
    "all" to "✨ All",
    "morning" to "🌅 Morning",
    "afternoon" to "☀️ Afternoon",
    "evening" to "🌙 Evening"
)

@Composable
fun HomeHeaderRow(
    habitIcon: String,
    habitTitle: String,
    activeTracker: TrackerConfig,
    stats: HabitStats,
    freezeDate: String?,
    primaryColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    appFont: FontFamily,
    showSupporterBadge: Boolean = false,
    cardBgColor: Color = Color.Unspecified,
    onFreezeClick: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    val accentText = palette.accentOnSurface
    val iconShape = RoundedCornerShape(16.dp)
    val badgeShape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = iconShape,
                        ambientColor = palette.ambientShadow,
                        spotColor = palette.ambientShadow
                    )
                    .clip(iconShape)
                    .liquidGlassSurface(
                        shape = iconShape,
                        palette = palette,
                        tier = LiquidGlassTier.ELEVATED,
                        overrideFill = primaryColor.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = habitIcon,
                    fontSize = 22.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = habitTitle,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.2).sp,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (showSupporterBadge) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(primaryColor.copy(alpha = 0.16f))
                                .border(0.6.dp, primaryColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("supporter_emblem_badge")
                        ) {
                            Text(
                                text = "⭐",
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                Text(
                    fontFamily = appFont,
                    text = when (activeTracker.timeOfDay) {
                        "morning" -> "🌅 Morning Routine"
                        "afternoon" -> "☀️ Afternoon Routine"
                        "evening" -> "🌙 Evening Routine"
                        else -> if (activeTracker.targetCount > 1) "Daily Target · ${activeTracker.targetCount}" else "Daily Tracker"
                    },
                    fontSize = 11.5.sp,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val isFrozen = freezeDate != null
        val streakText = when {
            activeTracker.type == "bad" -> "🛡️ ${stats.currentStreak}d clean"
            activeTracker.type == "misc" -> "📊 ${stats.thisMonthCount} logs"
            isFrozen -> "🧊 ${stats.currentStreak}d"
            else -> "🔥 ${stats.currentStreak}d"
        }

        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = badgeShape,
                    ambientColor = palette.ambientShadow,
                    spotColor = palette.ambientShadow
                )
                .clip(badgeShape)
                .liquidGlassSurface(
                    shape = badgeShape,
                    palette = palette,
                    tier = LiquidGlassTier.ELEVATED,
                    overrideFill = if (isFrozen) primaryColor.copy(alpha = 0.24f) else palette.elevatedGlassSurface
                )
                .border(
                    width = if (isFrozen) 1.dp else 0.75.dp,
                    color = primaryColor.copy(alpha = if (isFrozen) 0.65f else 0.30f),
                    shape = badgeShape
                )
                .springPressScale(enabled = !reducedMotion, pressedScale = 0.95f)
                .clickable { onFreezeClick() }
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("home_freeze_badge"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = streakText,
                color = accentText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = appFont,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DemoTrackerBannerCard(
    themeConfig: HomeThemeConfig,
    onDismiss: () -> Unit,
    onClearDemo: () -> Unit
) {
    val palette = LocalEtchaPalette.current
    val onAccent = themeConfig.onPrimaryColor

    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("demo_tracker_banner")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(themeConfig.primaryColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🌱", fontSize = 18.sp)
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Sample Demo Tracker Loaded",
                        fontFamily = themeConfig.appFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = themeConfig.textColor
                    )
                    Text(
                        text = "\"Morning Walk\" is preloaded with 45 days of organic logs, natural rest gaps, moods & notes so you can explore charts and the heatmap right away.",
                        fontFamily = themeConfig.appFont,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = themeConfig.secondaryTextColor
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onClearDemo,
                    shape = DesignTokens.ControlShape,
                    border = BorderStroke(0.8.dp, themeConfig.borderColor),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 44.dp)
                        .testTag("demo_clear_button")
                ) {
                    Text(
                        text = "Clear Demo Data",
                        fontFamily = themeConfig.appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeConfig.textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = themeConfig.primaryColor,
                        contentColor = onAccent
                    ),
                    shape = DesignTokens.ControlShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 44.dp)
                        .testTag("demo_dismiss_button")
                ) {
                    Text(
                        text = "Got It",
                        fontFamily = themeConfig.appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = onAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Pure helper to safely reorder trackers by their stable string IDs, ignoring clicks/drops on
 * non-habit header/trailing items in the LazyRow.
 */
fun reorderTrackersByKey(
    current: List<TrackerConfig>,
    fromKey: Any?,
    toKey: Any?
): List<TrackerConfig> {
    val fromId = fromKey as? String ?: return current
    val toId = toKey as? String ?: return current
    val fromIdx = current.indexOfFirst { it.id == fromId }
    val toIdx = current.indexOfFirst { it.id == toId }
    if (fromIdx == -1 || toIdx == -1 || fromIdx == toIdx) return current
    return current.toMutableList().apply {
        add(toIdx, removeAt(fromIdx))
    }
}

@Composable
fun HomeHabitBar(
    trackers: List<TrackerConfig>,
    selectedTrackerId: String,
    selectedRoutineFilter: String,
    archivedCount: Int,
    primaryColor: Color,
    cardBgColor: Color,
    borderColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    appFont: FontFamily,
    onFilterChange: (String) -> Unit,
    onSelectTracker: (String) -> Unit,
    onLongClickTracker: (TrackerConfig) -> Unit,
    onAddTrackerClick: () -> Unit,
    onOpenArchivedClick: () -> Unit,
    onReorder: (List<TrackerConfig>) -> Unit
) {
    val palette = LocalEtchaPalette.current
    val reducedMotion = LocalReducedMotion.current
    val lazyListState = rememberLazyListState()
    var currentTrackers by remember(trackers) { mutableStateOf(trackers) }
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        currentTrackers = reorderTrackersByKey(currentTrackers, from.key, to.key)
    }
    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging && currentTrackers != trackers) {
            onReorder(currentTrackers)
        }
    }

    val displayTrackers = remember(currentTrackers, selectedRoutineFilter) {
        if (selectedRoutineFilter == "all") currentTrackers
        else currentTrackers.filter { it.timeOfDay == selectedRoutineFilter }
    }

    val accentText = palette.accentOnSurface
    val chipShape = RoundedCornerShape(15.dp)

    LazyRow(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "routine_filter_pill") {
            val isFiltered = selectedRoutineFilter != "all"
            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(chipShape)
                    .liquidGlassSurface(
                        shape = chipShape,
                        palette = palette,
                        tier = if (isFiltered) LiquidGlassTier.ELEVATED else LiquidGlassTier.SUBTLE,
                        overrideFill = if (isFiltered) primaryColor.copy(alpha = 0.20f) else palette.subtleGlassSurface
                    )
                    .then(
                        if (isFiltered) Modifier.border(1.dp, primaryColor.copy(alpha = 0.65f), chipShape)
                        else Modifier
                    )
                    .springPressScale(enabled = !reducedMotion, pressedScale = 0.95f)
                    .clickable {
                        val next = when (selectedRoutineFilter) {
                            "all" -> "morning"
                            "morning" -> "afternoon"
                            "afternoon" -> "evening"
                            else -> "all"
                        }
                        onFilterChange(next)
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ROUTINE_FILTER_LABELS[selectedRoutineFilter] ?: "✨ All",
                    fontFamily = appFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isFiltered) accentText else secondaryTextColor,
                    maxLines = 1
                )
            }
        }

        items(displayTrackers, key = { it.id }) { tracker ->
            ReorderableItem(reorderableState, key = tracker.id) {
                val isSelected = tracker.id == selectedTrackerId
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .longPressDraggableHandle()
                        .clip(chipShape)
                        .liquidGlassSurface(
                            shape = chipShape,
                            palette = palette,
                            tier = if (isSelected) LiquidGlassTier.ELEVATED else LiquidGlassTier.SUBTLE,
                            overrideFill = if (isSelected) primaryColor.copy(alpha = 0.18f) else palette.glassSurface
                        )
                        .then(
                            if (isSelected) Modifier.border(1.4.dp, primaryColor.copy(alpha = 0.68f), chipShape)
                            else Modifier
                        )
                        .combinedClickable(
                            onClick = { onSelectTracker(tracker.id) },
                            onLongClick = { onLongClickTracker(tracker) }
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(text = tracker.icon, fontSize = 14.sp)
                        Text(
                            text = tracker.title,
                            color = if (isSelected) accentText else secondaryTextColor,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = appFont,
                            maxLines = 1
                        )
                        if (tracker.reminderEnabled) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Reminder active at ${tracker.reminderTime}",
                                tint = if (isSelected) accentText else secondaryTextColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "add_tracker_btn") {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                    .size(40.dp)
                    .clip(chipShape)
                    .liquidGlassSurface(
                        shape = chipShape,
                        palette = palette,
                        tier = LiquidGlassTier.SUBTLE
                    )
                    .springPressScale(enabled = !reducedMotion, pressedScale = 0.94f)
                    .clickable { onAddTrackerClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Tracker",
                    tint = secondaryTextColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (archivedCount > 0) {
            item(key = "archived_badge") {
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(chipShape)
                        .liquidGlassSurface(
                            shape = chipShape,
                            palette = palette,
                            tier = LiquidGlassTier.SUBTLE
                        )
                        .clickable { onOpenArchivedClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(text = "📦", fontSize = 12.sp)
                        Text(
                            text = "Archived ($archivedCount)",
                            fontFamily = appFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = secondaryTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
