package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ResolvedThemePalette
import com.example.ui.TrackerConfig
import com.example.ui.VacationPauseHelper
import com.example.ui.VacationPauseState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTier
import com.example.worker.AutoBackupScheduler
import com.example.worker.HabitQuickSettingsTileService
import java.time.LocalDate

private val AUTO_BACKUP_OPTIONS = listOf(
    AutoBackupScheduler.CADENCE_OFF to "Off",
    AutoBackupScheduler.CADENCE_DAILY to "Daily",
    AutoBackupScheduler.CADENCE_WEEKLY to "Weekly"
)

@Composable
fun PrefBackupCsvSection(
    context: Context,
    lastBackupTime: String?,
    autoBackupCadence: String,
    selectedTrackerId: String,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onManageSnapshots: () -> Unit,
    onExportCsv: (String?) -> Unit,
    onSetAutoBackupCadence: (String) -> Unit
) {
    val neutralStroke = palette.border.copy(alpha = 0.45f)
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("💾", fontSize = 18.sp)
                }
                Column {
                    Text(
                        text = "Local Snapshots & Backup",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lastBackupTime != null) "Last snapshot: $lastBackupTime" else "Offline restore points & portable JSON export/import",
                        color = palette.textSecondary,
                        fontFamily = appFont,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    shape = DesignTokens.ControlShape,
                    border = BorderStroke(0.8.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                ) {
                    Text(
                        "📄 Export JSON",
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onImportJson,
                    shape = DesignTokens.ControlShape,
                    border = BorderStroke(0.8.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                ) {
                    Text(
                        "📂 Import JSON",
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = onManageSnapshots,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                shape = DesignTokens.ControlShape,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    text = "💾 Manage Snapshots & Restore Points",
                    fontFamily = appFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = neutralStroke, thickness = 0.5.dp)

            Text(
                text = "Spreadsheet CSV Export",
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontFamily = appFont,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onExportCsv(null) },
                    shape = DesignTokens.ControlShape,
                    border = BorderStroke(0.8.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .testTag("pref_export_csv_all")
                ) {
                    Text(
                        "📊 CSV (All Habits)",
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { onExportCsv(selectedTrackerId.takeIf { it.isNotBlank() }) },
                    shape = DesignTokens.ControlShape,
                    border = BorderStroke(0.8.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .testTag("pref_export_csv_active")
                ) {
                    Text(
                        "📋 CSV (Active Habit)",
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = neutralStroke, thickness = 0.5.dp)

            Text(
                text = "Automatic Periodic Backups",
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontFamily = appFont,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AUTO_BACKUP_OPTIONS.forEach { (cadenceKey, cadenceLabel) ->
                    val isSel = autoBackupCadence == cadenceKey
                    LiquidGlassPill(
                        selected = isSel,
                        palette = palette,
                        shape = RoundedCornerShape(10.dp),
                        onClick = {
                            onSetAutoBackupCadence(cadenceKey)
                            Toast.makeText(context, "Automatic backups: $cadenceLabel", Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pref_autobackup_$cadenceKey")
                    ) {
                        Text(
                            text = cadenceLabel,
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) palette.onPrimary else palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PrefVacationSection(
    vacationState: VacationPauseState,
    effectiveToday: LocalDate,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onOpenVacationDialog: () -> Unit
) {
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        onClick = onOpenVacationDialog,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pref_vacation_mode_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Text(text = "🌴", fontSize = 20.sp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Vacation & Rest Mode",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Status: ${VacationPauseHelper.formatVacationSummary(vacationState, effectiveToday)} · Protects streaks & pauses alerts",
                        color = palette.textSecondary,
                        fontFamily = appFont,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Configure Vacation Mode",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PrefQuickTileSection(
    context: Context,
    activeTrackers: List<TrackerConfig>,
    selectedTrackerId: String,
    quickTileTrackerId: String?,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onSelectQuickTileTracker: (String?) -> Unit
) {
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pref_quick_tile_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "⚡", fontSize = 20.sp)
                Column {
                    Text(
                        text = "Quick Settings Shade Tile",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "1-tap habit check-in directly from your Android Quick Settings shade",
                        color = palette.textSecondary,
                        fontFamily = appFont,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val autoSelected = quickTileTrackerId.isNullOrBlank()
                LiquidGlassPill(
                    selected = autoSelected,
                    palette = palette,
                    shape = RoundedCornerShape(10.dp),
                    onClick = { onSelectQuickTileTracker(null) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Auto (Selected)",
                        fontFamily = appFont,
                        fontSize = 12.sp,
                        fontWeight = if (autoSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (autoSelected) palette.onPrimary else palette.textSecondary
                    )
                }

                activeTrackers.filter { it.type != "bad" }.forEach { tr ->
                    val isSel = quickTileTrackerId == tr.id
                    LiquidGlassPill(
                        selected = isSel,
                        palette = palette,
                        shape = RoundedCornerShape(10.dp),
                        onClick = { onSelectQuickTileTracker(tr.id) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "${tr.icon} ${tr.title}",
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) palette.onPrimary else palette.textPrimary
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val chosen = activeTrackers.find { it.id == quickTileTrackerId }
                        ?: activeTrackers.find { it.id == selectedTrackerId }
                    val label = chosen?.let { "${it.icon} ${it.title}" } ?: "Habit Check-In"
                    HabitQuickSettingsTileService.requestPinTile(context, label) { msg ->
                        (context as? Activity)?.runOnUiThread {
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        } ?: Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary.copy(alpha = 0.16f),
                    contentColor = palette.accentOnSurface
                ),
                border = BorderStroke(0.5.dp, palette.primary.copy(alpha = 0.4f)),
                shape = DesignTokens.ControlShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pref_pin_quick_tile_button")
            ) {
                Text(
                    text = "⚡ Add Tile to Quick Settings",
                    fontFamily = appFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PrefArchivedSection(
    archivedCount: Int,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onOpenArchivedSheet: () -> Unit
) {
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("📦", fontSize = 18.sp)
                }
                Column {
                    Text(
                        text = "Archived Habits",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (archivedCount > 0) "$archivedCount retired habit(s) · History preserved" else "No habits currently archived",
                        color = palette.textSecondary,
                        fontFamily = appFont,
                        fontSize = 11.sp
                    )
                }
            }

            Button(
                onClick = onOpenArchivedSheet,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary.copy(alpha = 0.16f),
                    contentColor = palette.accentOnSurface
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                border = BorderStroke(0.5.dp, palette.primary.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "📦 View & Manage Archived Habits ($archivedCount)",
                    fontFamily = appFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PrefSupporterSection(
    isSupporter: Boolean,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onOpenDonate: () -> Unit
) {
    LiquidGlassCard(
        palette = palette,
        tier = if (isSupporter) LiquidGlassTier.ELEVATED else LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = if (isSupporter) "💖" else "✨", fontSize = 20.sp)
                Column {
                    Text(
                        text = if (isSupporter) "Supporter Edition Active ✨" else "Supporter Edition & Bonus Vault",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isSupporter) "Bonus themes & freeze vault unlocked locally" else "Unlock bonus themes & extra streak freezes (100% offline & free)",
                        color = palette.textSecondary,
                        fontFamily = appFont,
                        fontSize = 11.sp
                    )
                }
            }

            Button(
                onClick = onOpenDonate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSupporter) palette.primary.copy(alpha = 0.16f) else palette.primary,
                    contentColor = if (isSupporter) palette.accentOnSurface else palette.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (isSupporter) "💖 View Supporter Vault & Perks" else "✨ Explore Supporter Edition & Vault",
                    fontFamily = appFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PrefGuideDemoSection(
    isDemoTrackerLoaded: Boolean,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onOpenOnboarding: () -> Unit,
    onToggleDemoTracker: () -> Unit
) {
    val neutralStroke = palette.border.copy(alpha = 0.45f)
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(onClick = onOpenOnboarding)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.subtleGlassSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "💡", fontSize = 16.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "App Tutorial & Guide",
                        color = palette.textPrimary,
                        fontSize = 14.5.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Replay the feature walkthrough and tips",
                        color = palette.textSecondary,
                        fontFamily = appFont,
                        fontSize = 11.5.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "View Guide",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        HorizontalDivider(color = neutralStroke, thickness = 0.5.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(onClick = onToggleDemoTracker)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.subtleGlassSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🌱", fontSize = 16.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isDemoTrackerLoaded) "Clear Sample Demo Tracker" else "Load Sample Demo Tracker",
                        color = palette.textPrimary,
                        fontSize = 14.5.sp,
                        fontFamily = appFont,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isDemoTrackerLoaded) "Remove preloaded \"Morning Walk\" sample logs" else "Add \"Morning Walk\" with 45 days of organic logs",
                        color = palette.textSecondary,
                        fontFamily = appFont,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Toggle Demo Tracker",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
