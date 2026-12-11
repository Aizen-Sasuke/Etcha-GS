package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ui.BackupImportMode
import com.example.ui.BackupParseResult
import com.example.ui.BackupPreview
import com.example.ui.HabitViewModel

@Stable
class JsonBackupFlowController(
    private val viewModel: HabitViewModel,
    private val onStatus: (String) -> Unit
) {
    var showExportDialog by mutableStateOf(false)
    var exportJsonText by mutableStateOf("")
    var exportHabitCount by mutableIntStateOf(0)
    var exportEntryCount by mutableIntStateOf(0)

    var showImportDialog by mutableStateOf(false)
    var importJsonInput by mutableStateOf("")
    var importError by mutableStateOf<String?>(null)
    var pendingPreview by mutableStateOf<BackupPreview?>(null)
    var isApplyingImport by mutableStateOf(false)

    fun openExport() {
        viewModel.prepareFullExportJson { json, habits, entries ->
            exportJsonText = json
            exportHabitCount = habits
            exportEntryCount = entries
            showExportDialog = true
        }
    }

    fun openImportPaste() {
        importJsonInput = ""
        importError = null
        pendingPreview = null
        showImportDialog = true
    }

    fun validateAndPreview(rawJson: String) {
        when (val result = viewModel.previewBackupImport(rawJson)) {
            is BackupParseResult.Valid -> {
                importError = null
                showImportDialog = false
                pendingPreview = result.preview
            }
            is BackupParseResult.Error -> {
                importError = result.message
                showImportDialog = true
            }
        }
    }

    fun applyImport(mode: BackupImportMode) {
        val preview = pendingPreview ?: return
        isApplyingImport = true
        viewModel.applyBackupImport(preview, mode) { _, message ->
            isApplyingImport = false
            pendingPreview = null
            onStatus(message)
        }
    }
}

@Composable
fun rememberJsonBackupController(
    viewModel: HabitViewModel,
    onStatus: (String) -> Unit
): JsonBackupFlowController {
    return remember(viewModel) { JsonBackupFlowController(viewModel, onStatus) }
}
