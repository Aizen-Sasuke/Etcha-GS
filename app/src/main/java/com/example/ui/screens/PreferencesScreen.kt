package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ShareCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.HabitViewModel
import com.example.ui.ThemeStyles
import com.example.ui.TrackerConfig
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.rememberFloatingContentBottomPadding
import com.example.worker.ReminderManager
import java.io.File

@Composable
fun PreferencesScreen(
    viewModel: HabitViewModel,
    modifier: Modifier = Modifier,
    isTwoPane: Boolean = false
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setRemindersEnabled(true)
            ReminderManager.scheduleReminder(context, viewModel.reminderTime.value)
        }
    }

    val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val customHex by viewModel.customPrimaryColor.collectAsStateWithLifecycle()
    val customBgHex by viewModel.customBackgroundColor.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val calendarCellShapeName by viewModel.calendarCellShape.collectAsStateWithLifecycle()
    val checkmarkStyleName by viewModel.checkmarkStyle.collectAsStateWithLifecycle()
    val ambientMotionEnabled by viewModel.ambientMotionEnabled.collectAsStateWithLifecycle()

    val palette = remember(selectedTheme, customHex, customBgHex) {
        ThemeStyles.resolvePalette(selectedTheme, customHex, customBgHex)
    }
    val modalBgColor = palette.modalSurface
    val borderColor = palette.border
    val primaryColor = palette.primary
    val appFont = ThemeStyles.getSelectedFontFamily(selectedFont)
    val textColor = palette.textPrimary
    val secondaryTextColor = palette.textSecondary

    val reminderTime by viewModel.reminderTime.collectAsStateWithLifecycle()
    val remindersEnabled by viewModel.remindersEnabled.collectAsStateWithLifecycle()
    val dayRolloverHour by viewModel.dayRolloverHour.collectAsStateWithLifecycle()
    val celebrationsEnabled by viewModel.celebrationsEnabled.collectAsStateWithLifecycle()
    val isSupporter by viewModel.isSupporter.collectAsStateWithLifecycle()
    val isDemoTrackerLoaded by viewModel.isDemoTrackerLoaded.collectAsStateWithLifecycle()

    var showTimeDialog by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showFontPicker by remember { mutableStateOf(false) }
    var showDonateDialog by remember { mutableStateOf(false) }
    var showOnboardingDialog by remember { mutableStateOf(false) }
    var showCloudBackupModal by remember { mutableStateOf(false) }
    var showArchivedHabitsSheet by remember { mutableStateOf(false) }
    var showVacationDialog by remember { mutableStateOf(false) }
    var trackerToDeletePermanently by remember { mutableStateOf<TrackerConfig?>(null) }

    val jsonBackupController = rememberJsonBackupController(
        viewModel = viewModel,
        onStatus = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
    )

    val archivedTrackers by viewModel.archivedTrackers.collectAsStateWithLifecycle()
    val activeTrackers by viewModel.trackers.collectAsStateWithLifecycle()
    val selectedTrackerId by viewModel.selectedTrackerId.collectAsStateWithLifecycle()
    val customReminderCount = remember(activeTrackers) { activeTrackers.count { it.reminderEnabled } }
    val lastBackupTime by viewModel.lastCloudBackupTime.collectAsStateWithLifecycle()
    val vacationState by viewModel.vacationState.collectAsStateWithLifecycle()
    val autoBackupCadence by viewModel.autoBackupCadence.collectAsStateWithLifecycle()
    val quickTileTrackerId by viewModel.quickTileTrackerId.collectAsStateWithLifecycle()
    val effectiveToday = remember(dayRolloverHour) { ReminderManager.getEffectiveToday(dayRolloverHour) }

    val shareCsvExport: (String?) -> Unit = { filterTrackerId ->
        viewModel.prepareCsvExport(filterTrackerId) { csvContent, filename ->
            try {
                val outFile = File(context.cacheDir, filename)
                outFile.writeText(csvContent)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val shareIntent = ShareCompat.IntentBuilder(context)
                    .setType("text/csv")
                    .setStream(uri)
                    .setSubject(filename)
                    .setChooserTitle("Export Habit CSV")
                    .createChooserIntent()
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(shareIntent)
            } catch (_: Exception) {
                clipboardManager.setText(AnnotatedString(csvContent))
                Toast.makeText(context, "CSV copied to clipboard ($filename).", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val listBottomClearance = rememberFloatingContentBottomPadding()

    CompositionLocalProvider(LocalEtchaPalette provides palette) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isTwoPane) 760.dp else 640.dp)
                    .align(Alignment.TopCenter)
                    .testTag("preferences_lazy_column"),
                contentPadding = PaddingValues(top = 12.dp, bottom = listBottomClearance),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "pref_header") {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Preferences",
                            fontFamily = appFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                            color = textColor
                        )
                        Text(
                            text = "Themes, schedule rules, notifications & offline backups",
                            fontFamily = appFont,
                            fontSize = 12.sp,
                            color = secondaryTextColor
                        )
                    }
                }

                item(key = "pref_appearance") {
                    PrefAppearanceSection(
                        selectedTheme = selectedTheme,
                        selectedFont = selectedFont,
                        ambientMotionEnabled = ambientMotionEnabled,
                        customHex = customHex,
                        customBgHex = customBgHex,
                        palette = palette,
                        appFont = appFont,
                        onOpenThemePicker = { showThemePicker = true },
                        onOpenFontPicker = { showFontPicker = true },
                        onToggleAmbientMotion = { viewModel.setAmbientMotionEnabled(it) },
                        onCustomPrimaryHex = { viewModel.setCustomPrimaryColorHex(it) },
                        onCustomBackgroundHex = { viewModel.setCustomBackgroundColorHex(it) }
                    )
                }

                item(key = "pref_calendar_visuals") {
                    PrefCalendarVisualsSection(
                        calendarCellShapeName = calendarCellShapeName,
                        checkmarkStyleName = checkmarkStyleName,
                        palette = palette,
                        appFont = appFont,
                        onSelectCellShape = { viewModel.setCalendarCellShape(it) },
                        onSelectCheckmarkStyle = { viewModel.setCheckmarkStyle(it) }
                    )
                }

                item(key = "pref_behavior") {
                    PrefBehaviorSection(
                        dayRolloverHour = dayRolloverHour,
                        celebrationsEnabled = celebrationsEnabled,
                        palette = palette,
                        appFont = appFont,
                        onSelectRolloverHour = { viewModel.setDayRolloverHour(it) },
                        onToggleCelebrations = { viewModel.setCelebrationsEnabled(it) }
                    )
                }

                item(key = "pref_reminders") {
                    PrefRemindersSection(
                        context = context,
                        remindersEnabled = remindersEnabled,
                        reminderTime = reminderTime,
                        customReminderCount = customReminderCount,
                        permissionLauncher = permissionLauncher,
                        palette = palette,
                        appFont = appFont,
                        onSetRemindersEnabled = { viewModel.setRemindersEnabled(it) },
                        onOpenTimeDialog = { showTimeDialog = true }
                    )
                }

                item(key = "pref_backup_csv") {
                    PrefBackupCsvSection(
                        context = context,
                        lastBackupTime = lastBackupTime,
                        autoBackupCadence = autoBackupCadence,
                        selectedTrackerId = selectedTrackerId,
                        palette = palette,
                        appFont = appFont,
                        onExportJson = { jsonBackupController.openExport() },
                        onImportJson = { jsonBackupController.openImportPaste() },
                        onManageSnapshots = { showCloudBackupModal = true },
                        onExportCsv = shareCsvExport,
                        onSetAutoBackupCadence = { viewModel.setAutoBackupCadence(it) }
                    )
                }

                item(key = "pref_vacation") {
                    PrefVacationSection(
                        vacationState = vacationState,
                        effectiveToday = effectiveToday,
                        palette = palette,
                        appFont = appFont,
                        onOpenVacationDialog = { showVacationDialog = true }
                    )
                }

                item(key = "pref_quick_tile") {
                    PrefQuickTileSection(
                        context = context,
                        activeTrackers = activeTrackers,
                        selectedTrackerId = selectedTrackerId,
                        quickTileTrackerId = quickTileTrackerId,
                        palette = palette,
                        appFont = appFont,
                        onSelectQuickTileTracker = { viewModel.setQuickTileTrackerId(it) }
                    )
                }

                item(key = "pref_archived") {
                    PrefArchivedSection(
                        archivedCount = archivedTrackers.size,
                        palette = palette,
                        appFont = appFont,
                        onOpenArchivedSheet = { showArchivedHabitsSheet = true }
                    )
                }

                item(key = "pref_supporter") {
                    PrefSupporterSection(
                        isSupporter = isSupporter,
                        palette = palette,
                        appFont = appFont,
                        onOpenDonate = { showDonateDialog = true }
                    )
                }

                item(key = "pref_guide_demo") {
                    PrefGuideDemoSection(
                        isDemoTrackerLoaded = isDemoTrackerLoaded,
                        palette = palette,
                        appFont = appFont,
                        onOpenOnboarding = { showOnboardingDialog = true },
                        onToggleDemoTracker = {
                            if (isDemoTrackerLoaded) {
                                viewModel.clearDemoTracker()
                                Toast.makeText(context, "Demo tracker cleared.", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.loadDemoTracker()
                                Toast.makeText(context, "Sample Demo Tracker loaded!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }

            if (showTimeDialog) {
                GlobalReminderTimeDialog(
                    initialTime = reminderTime,
                    palette = palette,
                    appFont = appFont,
                    onDismiss = { showTimeDialog = false },
                    onSave = { formatted ->
                        viewModel.setReminderTime(formatted)
                        if (remindersEnabled) {
                            ReminderManager.scheduleReminder(context, formatted)
                        }
                        Toast.makeText(context, "Reminder time updated to $formatted!", Toast.LENGTH_SHORT).show()
                        showTimeDialog = false
                    }
                )
            }

            if (showThemePicker) {
                ThemePickerModal(
                    viewModel = viewModel,
                    onClose = { showThemePicker = false },
                    onOpenDonate = { showDonateDialog = true }
                )
            }
            if (showFontPicker) {
                FontPickerModal(
                    viewModel = viewModel,
                    onClose = { showFontPicker = false }
                )
            }
            if (showDonateDialog) {
                DonateModal(
                    viewModel = viewModel,
                    onDismiss = { showDonateDialog = false }
                )
            }
            if (showOnboardingDialog) {
                OnboardingModal(
                    viewModel = viewModel,
                    onDismiss = { showOnboardingDialog = false }
                )
            }
            if (showCloudBackupModal) {
                CloudBackupModal(
                    viewModel = viewModel,
                    onClose = { showCloudBackupModal = false },
                    onOpenDonate = { showDonateDialog = true }
                )
            }

            JsonBackupDialogsHost(
                controller = jsonBackupController,
                selectedTheme = selectedTheme,
                primaryColor = primaryColor,
                cardBgColor = modalBgColor,
                borderColor = borderColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                appFont = appFont,
                onStatus = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
            )

            ArchivedHabitsSheet(
                visible = showArchivedHabitsSheet,
                onDismiss = { showArchivedHabitsSheet = false },
                archivedTrackers = archivedTrackers,
                onUnarchive = { id -> viewModel.unarchiveTracker(id) },
                onDeletePermanently = { id ->
                    trackerToDeletePermanently = archivedTrackers.find { it.id == id }
                },
                appFont = appFont,
                primaryColor = primaryColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                cardBgColor = modalBgColor,
                borderColor = borderColor
            )

            DeleteTrackerDialog(
                tracker = trackerToDeletePermanently,
                onDismiss = { trackerToDeletePermanently = null },
                onConfirm = { id -> viewModel.deleteTracker(id) },
                appFont = appFont,
                primaryColor = primaryColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                cardBgColor = modalBgColor,
                borderColor = borderColor
            )

            GlobalVacationDialog(
                visible = showVacationDialog,
                today = effectiveToday,
                currentVacation = vacationState,
                onDismiss = { showVacationDialog = false },
                onApplyVacation = { enabled, start, end ->
                    viewModel.setGlobalVacation(enabled, start, end)
                },
                appFont = appFont,
                primaryColor = primaryColor,
                textColor = textColor,
                secondaryTextColor = secondaryTextColor,
                cardBgColor = modalBgColor,
                borderColor = borderColor
            )
        }
    }
}
