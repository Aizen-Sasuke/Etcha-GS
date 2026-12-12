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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.CloudBackupSnapshot
import com.example.ui.HabitViewModel
import com.example.ui.ResolvedThemePalette
import com.example.ui.ThemeStyles
import com.example.ui.components.LiquidAmbientBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassDialog
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTier
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.rememberIsSystemReducedMotion
import com.example.worker.AutoBackupScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val AUTO_BACKUP_CADENCE_OPTIONS = listOf(
    AutoBackupScheduler.CADENCE_OFF to "Off",
    AutoBackupScheduler.CADENCE_DAILY to "Daily",
    AutoBackupScheduler.CADENCE_WEEKLY to "Weekly"
)

@Composable
fun CloudBackupModal(
    viewModel: HabitViewModel,
    onClose: () -> Unit,
    onOpenDonate: () -> Unit = {}
) {
    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val autoBackupCadence by viewModel.autoBackupCadence.collectAsStateWithLifecycle()
    val lastBackup by viewModel.lastCloudBackupTime.collectAsStateWithLifecycle()
    val snapshots by viewModel.cloudBackupSnapshots.collectAsStateWithLifecycle()
    val ambientMotionEnabled by viewModel.ambientMotionEnabled.collectAsStateWithLifecycle()

    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val systemReducedMotion = rememberIsSystemReducedMotion()
    val reducedMotion = LocalReducedMotion.current || systemReducedMotion || !ambientMotionEnabled

    val primaryColor = palette.primary
    val onPrimaryColor = palette.onPrimary
    val accentTextColor = palette.accentOnSurface
    val appFont = ThemeStyles.getSelectedFontFamily(selectedFont)
    val textColor = palette.textPrimary
    val secondaryTextColor = palette.textSecondary

    var isBackingUp by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var snapshotToRestore by remember { mutableStateOf<CloudBackupSnapshot?>(null) }
    val jsonBackupController = rememberJsonBackupController(
        viewModel = viewModel,
        onStatus = { statusMessage = it }
    )

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val scope = rememberCoroutineScope()
    val closeAndDismiss = {
        if (reducedMotion) {
            onClose()
        } else {
            visible = false
            scope.launch {
                delay(180)
                onClose()
            }
        }
    }

    BackHandler(enabled = visible) { closeAndDismiss() }

    Dialog(
        onDismissRequest = { closeAndDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalEtchaPalette provides palette,
            LocalReducedMotion provides reducedMotion
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = if (reducedMotion) EnterTransition.None else slideInVertically { it } + fadeIn(tween(240)),
                exit = if (reducedMotion) ExitTransition.None else slideOutVertically { it } + fadeOut(tween(180)),
                modifier = Modifier.fillMaxSize()
            ) {
                LiquidAmbientBackdrop(
                    selectedTheme = selectedTheme,
                    customPrimaryHex = customHex,
                    customBackgroundHex = customBgHex,
                    animateMotion = !reducedMotion,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .height(56.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { closeAndDismiss() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = textColor)
                            }
                            Text(
                                text = "Local Snapshots & Backup",
                                fontFamily = appFont,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )
                            IconButton(
                                onClick = {
                                    isBackingUp = true
                                    viewModel.performCloudBackup { _, msg ->
                                        isBackingUp = false
                                        statusMessage = msg
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Create Snapshot", tint = accentTextColor)
                            }
                        }

                        val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = DesignTokens.ScreenHorizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.SectionSpacing),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp + navBarBottomInset)
                        ) {
                            item(key = "storage_info") {
                                LiquidGlassCard(
                                    palette = palette,
                                    tier = LiquidGlassTier.SUBTLE,
                                    shape = DesignTokens.CardShape,
                                    contentPadding = PaddingValues(DesignTokens.CardPadding),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(primaryColor.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("💾", fontSize = 20.sp)
                                        }
                                        Column {
                                            Text(
                                                text = "Local Storage & Snapshots",
                                                fontFamily = appFont,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textColor
                                            )
                                            Text(
                                                text = "All data is stored private and offline on this device",
                                                fontFamily = appFont,
                                                fontSize = 12.sp,
                                                color = secondaryTextColor
                                            )
                                        }
                                    }
                                }
                            }

                            statusMessage?.let { msg ->
                                item(key = "status_banner") {
                                    LiquidGlassCard(
                                        palette = palette,
                                        tier = LiquidGlassTier.SUBTLE,
                                        overrideFill = primaryColor.copy(alpha = 0.16f),
                                        shape = DesignTokens.ControlShape,
                                        contentPadding = PaddingValues(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(msg, fontFamily = appFont, fontSize = 12.sp, color = textColor, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { statusMessage = null }, modifier = Modifier.size(48.dp)) {
                                                Text("✕", fontSize = 13.sp, color = secondaryTextColor)
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "snapshot_actions") {
                                LiquidGlassCard(
                                    palette = palette,
                                    tier = LiquidGlassTier.CARD,
                                    shape = DesignTokens.CardShape,
                                    contentPadding = PaddingValues(DesignTokens.CardPadding),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Column {
                                            Text("Last Snapshot", fontFamily = appFont, fontSize = 12.sp, color = secondaryTextColor)
                                            Text(
                                                text = lastBackup ?: "No snapshot created yet",
                                                fontFamily = appFont,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textColor
                                            )
                                        }

                                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f), thickness = 0.5.dp)

                                        Button(
                                            onClick = {
                                                isBackingUp = true
                                                viewModel.performCloudBackup { _, msg ->
                                                    isBackingUp = false
                                                    statusMessage = msg
                                                }
                                            },
                                            enabled = !isBackingUp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = onPrimaryColor),
                                            shape = DesignTokens.ControlShape
                                        ) {
                                            if (isBackingUp) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = onPrimaryColor, strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Saving snapshot...", fontFamily = appFont, fontSize = 13.sp)
                                            } else {
                                                Text("💾 Create Device Restore Point", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                        }

                                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f), thickness = 0.5.dp)

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Automatic Periodic Backups",
                                                fontFamily = appFont,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textColor
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                AUTO_BACKUP_CADENCE_OPTIONS.forEach { (key, label) ->
                                                    val isSel = autoBackupCadence == key
                                                    LiquidGlassPill(
                                                        selected = isSel,
                                                        palette = palette,
                                                        shape = RoundedCornerShape(10.dp),
                                                        onClick = {
                                                            viewModel.setAutoBackupCadence(key)
                                                            statusMessage = "Automatic backups set to $label."
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 9.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("modal_autobackup_$key")
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            fontFamily = appFont,
                                                            fontSize = 12.sp,
                                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSel) onPrimaryColor else secondaryTextColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "snapshots_header") {
                                Text(
                                    text = "SAVED RESTORE POINTS",
                                    fontFamily = appFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = secondaryTextColor,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }

                            if (snapshots.isEmpty()) {
                                item(key = "snapshots_empty") {
                                    LiquidGlassCard(
                                        palette = palette,
                                        tier = LiquidGlassTier.SUBTLE,
                                        shape = DesignTokens.CardShape,
                                        contentPadding = PaddingValues(20.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No saved restore points found yet.\nTap 'Create Device Restore Point' to create a local snapshot.",
                                            fontFamily = appFont,
                                            fontSize = 12.sp,
                                            color = secondaryTextColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            } else {
                                items(snapshots, key = { it.id }) { snap ->
                                    SnapshotItemCard(
                                        snap = snap,
                                        palette = palette,
                                        appFont = appFont,
                                        onRestoreClick = { snapshotToRestore = snap },
                                        onDeleteClick = { viewModel.deleteCloudSnapshot(snap.id) }
                                    )
                                }
                            }

                            item(key = "json_header") {
                                Text(
                                    text = "FULL PORTABLE JSON BACKUP",
                                    fontFamily = appFont,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = secondaryTextColor,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }

                            item(key = "json_buttons") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { jsonBackupController.openExport() },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        shape = DesignTokens.ControlShape,
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Text("📄 Export JSON", fontFamily = appFont, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = textColor)
                                    }

                                    OutlinedButton(
                                        onClick = { jsonBackupController.openImportPaste() },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        shape = DesignTokens.ControlShape,
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Text("📂 Import JSON", fontFamily = appFont, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = textColor)
                                    }
                                }
                            }
                        }
                    }

                    snapshotToRestore?.let { snap ->
                        LiquidGlassDialog(
                            onDismissRequest = { snapshotToRestore = null },
                            palette = palette,
                            title = {
                                Text("Restore from Local Snapshot?", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textColor)
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        snapshotToRestore = null
                                        viewModel.restoreFromCloudSnapshot(snap) { ok ->
                                            statusMessage = if (ok) "Successfully restored from ${snap.displayDate}" else "Restore failed"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = onPrimaryColor),
                                    shape = DesignTokens.ControlShape,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Confirm Restore", fontFamily = appFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { snapshotToRestore = null },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Cancel", fontFamily = appFont, color = secondaryTextColor, fontSize = 12.sp)
                                }
                            }
                        ) {
                            Text(
                                "This will restore your habits (${snap.totalTrackers} habits, ${snap.totalEntries} entries) to the state saved on ${snap.displayDate}.\n\nExisting local data will be restored.",
                                fontFamily = appFont,
                                fontSize = 13.sp,
                                color = textColor
                            )
                        }
                    }

                    JsonBackupDialogsHost(
                        controller = jsonBackupController,
                        selectedTheme = selectedTheme,
                        primaryColor = primaryColor,
                        cardBgColor = palette.modalSurface,
                        borderColor = palette.border,
                        textColor = textColor,
                        secondaryTextColor = secondaryTextColor,
                        appFont = appFont,
                        onStatus = { statusMessage = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun SnapshotItemCard(
    snap: CloudBackupSnapshot,
    palette: ResolvedThemePalette,
    appFont: FontFamily,
    onRestoreClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    LiquidGlassCard(
        palette = palette,
        tier = LiquidGlassTier.CARD,
        shape = DesignTokens.CardShape,
        contentPadding = PaddingValues(DesignTokens.CardPadding),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(snap.displayDate, fontFamily = appFont, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Text("Device: ${snap.deviceName}", fontFamily = appFont, fontSize = 11.sp, color = palette.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onRestoreClick, modifier = Modifier.size(48.dp)) {
                        Text("📥", fontSize = 18.sp)
                    }
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Snapshot", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(DesignTokens.SmallBadgeRadius))
                        .background(palette.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("${snap.totalTrackers} Habits", fontFamily = appFont, fontSize = 10.sp, color = palette.accentOnSurface, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(DesignTokens.SmallBadgeRadius))
                        .background(palette.textSecondary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("${snap.totalEntries} Total Logs", fontFamily = appFont, fontSize = 10.sp, color = palette.textPrimary)
                }
            }
        }
    }
}
