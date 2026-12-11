package com.example.ui

import com.example.data.HabitEntry
import com.example.data.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

internal class HabitViewModelFocusHelper(
    private val scope: CoroutineScope,
    private val awaitInit: suspend () -> Unit,
    private val repository: HabitRepository,
    private val effectiveTodayProvider: () -> LocalDate,
    private val onWidgetUpdate: () -> Unit
) {
    private val _focusSession = MutableStateFlow(FocusSessionState())
    val focusSession: StateFlow<FocusSessionState> = _focusSession.asStateFlow()

    suspend fun restoreSavedSession() {
        val savedFocusJson = repository.getPreference(FocusSessionState.PREF_KEY_ACTIVE_FOCUS_SESSION)
        FocusSessionState.fromPersistedJson(savedFocusJson)?.let { restored ->
            _focusSession.value = restored
        }
    }

    private fun persistFocusSession(state: FocusSessionState) {
        scope.launch(Dispatchers.IO) {
            val serialized = if (state.isActiveOrPaused) state.toPersistedJson() else ""
            repository.setPreference(FocusSessionState.PREF_KEY_ACTIVE_FOCUS_SESSION, serialized)
        }
    }

    fun openFocusSheet(tracker: TrackerConfig) {
        val current = _focusSession.value
        val next = if (current.isActiveOrPaused && current.trackerId == tracker.id) {
            current.copy(isSheetVisible = true)
        } else {
            FocusSessionState(
                isSheetVisible = true,
                trackerId = tracker.id,
                trackerTitle = tracker.title,
                trackerIcon = tracker.icon,
                mode = FocusMode.POMODORO,
                phase = FocusPhase.IDLE,
                targetDurationMinutes = tracker.defaultFocusMinutes.coerceIn(5, 180),
                breakDurationMinutes = 5,
                completedPomodoroCycles = 0,
                startedAtEpochMs = 0L,
                accumulatedElapsedMs = 0L
            )
        }
        _focusSession.value = next
    }

    fun dismissFocusSheet() {
        _focusSession.value = _focusSession.value.copy(isSheetVisible = false)
    }

    fun setFocusMode(mode: FocusMode) {
        val current = _focusSession.value
        if (current.isRunning) return
        val next = current.copy(
            mode = mode,
            phase = FocusPhase.IDLE,
            startedAtEpochMs = 0L,
            accumulatedElapsedMs = 0L
        )
        _focusSession.value = next
        persistFocusSession(next)
    }

    fun setFocusDurationMinutes(minutes: Int) {
        val current = _focusSession.value
        if (current.isRunning) return
        val next = current.copy(
            targetDurationMinutes = minutes.coerceIn(1, 180),
            phase = FocusPhase.IDLE,
            startedAtEpochMs = 0L,
            accumulatedElapsedMs = 0L
        )
        _focusSession.value = next
        persistFocusSession(next)
    }

    fun startOrResumeFocus() {
        val current = _focusSession.value
        if (current.trackerId.isBlank() || current.isRunning) return
        val nextPhase = if (current.phase == FocusPhase.BREAK_PAUSED) {
            FocusPhase.BREAK_RUNNING
        } else {
            FocusPhase.FOCUS_RUNNING
        }
        val next = current.copy(phase = nextPhase, startedAtEpochMs = System.currentTimeMillis())
        _focusSession.value = next
        persistFocusSession(next)
    }

    fun pauseFocus() {
        val current = _focusSession.value
        if (!current.isRunning) return
        val elapsed = current.elapsedMillis(System.currentTimeMillis())
        val nextPhase = if (current.phase == FocusPhase.BREAK_RUNNING) {
            FocusPhase.BREAK_PAUSED
        } else {
            FocusPhase.FOCUS_PAUSED
        }
        val next = current.copy(
            phase = nextPhase,
            startedAtEpochMs = 0L,
            accumulatedElapsedMs = elapsed
        )
        _focusSession.value = next
        persistFocusSession(next)
    }

    fun resetFocus() {
        val next = _focusSession.value.copy(
            phase = FocusPhase.IDLE,
            startedAtEpochMs = 0L,
            accumulatedElapsedMs = 0L
        )
        _focusSession.value = next
        persistFocusSession(next)
    }

    fun completeFocusAndLog(manualElapsedMinutes: Int? = null, onLogged: ((Int) -> Unit)? = null) {
        val current = _focusSession.value
        if (current.trackerId.isBlank()) return
        val nowMs = System.currentTimeMillis()
        val elapsedMins = manualElapsedMinutes ?: if (current.isBreakPhase) {
            current.targetDurationMinutes
        } else {
            val ms = current.elapsedMillis(nowMs)
            ((ms + 30_000L) / 60_000L).toInt().coerceAtLeast(1)
        }

        scope.launch(Dispatchers.IO) {
            awaitInit()
            val tracker = repository.getTrackerById(current.trackerId)
            if (tracker != null && !tracker.isArchived) {
                val todayStr = effectiveTodayProvider().toString()
                val existing = repository.getEntriesForTrackerAndDate(tracker.id, todayStr)
                val sessionNote = "Focused ${elapsedMins}m"
                if (existing.isEmpty()) {
                    repository.insertEntry(
                        HabitEntry(
                            dateString = todayStr,
                            count = 1,
                            trackerId = tracker.id,
                            notes = sessionNote
                        )
                    )
                } else {
                    val last = existing.last()
                    val mergedNotes = if (last.notes.isNullOrBlank()) {
                        sessionNote
                    } else {
                        "${last.notes} · $sessionNote"
                    }
                    repository.insertEntry(last.copy(count = last.count + 1, notes = mergedNotes))
                }
                onWidgetUpdate()
            }
            repository.setPreference(FocusSessionState.PREF_KEY_ACTIVE_FOCUS_SESSION, "")
            withContext(Dispatchers.Main) {
                val next = if (current.mode == FocusMode.POMODORO && !current.isBreakPhase) {
                    current.copy(
                        phase = FocusPhase.BREAK_RUNNING,
                        completedPomodoroCycles = current.completedPomodoroCycles + 1,
                        startedAtEpochMs = System.currentTimeMillis(),
                        accumulatedElapsedMs = 0L,
                        lastCompletedLoggedMinutes = elapsedMins
                    )
                } else {
                    current.copy(
                        phase = FocusPhase.COMPLETED,
                        startedAtEpochMs = 0L,
                        accumulatedElapsedMs = 0L,
                        lastCompletedLoggedMinutes = elapsedMins
                    )
                }
                _focusSession.value = next
                if (next.isRunning) {
                    persistFocusSession(next)
                }
                onLogged?.invoke(elapsedMins)
            }
        }
    }
}
