package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.local.entity.SubjectEntity
import com.studymate.ai.data.local.entity.TaskEntity
import com.studymate.ai.data.repository.PlannerRepository
import com.studymate.ai.data.repository.ProfileRepository
import com.studymate.ai.model.TaskPriority
import com.studymate.ai.utils.AppConstants
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TimerPhase { FOCUS, BREAK }

/** One-off messages shown as snackbars by the planner screen. */
sealed interface PlannerEvent {
    data class FocusComplete(val minutes: Int) : PlannerEvent
    data object BreakComplete : PlannerEvent
    data object SubjectAdded : PlannerEvent
    data object SubjectDuplicate : PlannerEvent
}

data class PlannerUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val selectedSubjectId: Long? = null,
    val timerPhase: TimerPhase = TimerPhase.FOCUS,
    val timerSecondsRemaining: Int = AppConstants.FOCUS_DURATION_SECONDS,
    val isTimerRunning: Boolean = false,
) {
    val focusDurationSeconds: Int
        get() = if (timerPhase == TimerPhase.FOCUS) {
            AppConstants.FOCUS_DURATION_SECONDS
        } else {
            AppConstants.BREAK_DURATION_SECONDS
        }

    val timerProgress: Float
        get() = if (focusDurationSeconds == 0) 0f
        else (1f - timerSecondsRemaining.toFloat() / focusDurationSeconds).coerceIn(0f, 1f)

    val visibleTasks: List<TaskEntity>
        get() = selectedSubjectId?.let { id -> tasks.filter { it.subjectId == id } } ?: tasks

    val completedCount: Int get() = tasks.count { it.isDone }
}

/**
 * Handles planner data and a 25/5 pomodoro timer. The timer stops when the
 * ViewModel is cleared; a completed focus session is logged to the profile so
 * the dashboard streak and daily goal update immediately.
 */
class PlannerViewModel(
    private val plannerRepository: PlannerRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlannerUiState())
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    private val _events = Channel<PlannerEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            plannerRepository.tasks.collect { tasks ->
                _uiState.update { it.copy(tasks = tasks) }
            }
        }
        viewModelScope.launch {
            plannerRepository.subjects.collect { subjects ->
                _uiState.update { it.copy(subjects = subjects) }
            }
        }
        viewModelScope.launch {
            plannerRepository.ensureDefaultSubjects()
            profileRepository.refreshDailyState()
        }
    }

    // ---------- Tasks ----------

    fun addTask(
        title: String,
        subjectId: Long?,
        dueAt: Long?,
        priority: Int = TaskPriority.MEDIUM,
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            plannerRepository.addTask(title, subjectId, dueAt, priority)
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            plannerRepository.setTaskDone(task, !task.isDone)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            plannerRepository.deleteTask(task)
        }
    }

    fun onSubjectFilterChange(subjectId: Long?) {
        _uiState.update { it.copy(selectedSubjectId = subjectId) }
    }

    /** Adds a subject from the dialog and reports the result via [events]. */
    fun addSubject(name: String, colorArgb: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val added = plannerRepository.addSubject(name, colorArgb)
            _events.send(if (added) PlannerEvent.SubjectAdded else PlannerEvent.SubjectDuplicate)
        }
    }

    // ---------- Pomodoro ----------

    fun toggleTimer() {
        if (_uiState.value.isTimerRunning) pauseTimer() else startTimer()
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update {
            it.copy(
                isTimerRunning = false,
                timerPhase = TimerPhase.FOCUS,
                timerSecondsRemaining = AppConstants.FOCUS_DURATION_SECONDS,
            )
        }
    }

    private fun startTimer() {
        if (_uiState.value.isTimerRunning) return
        _uiState.update { it.copy(isTimerRunning = true) }
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                val state = _uiState.value
                if (!state.isTimerRunning) break
                if (state.timerSecondsRemaining > 1) {
                    _uiState.update {
                        it.copy(timerSecondsRemaining = it.timerSecondsRemaining - 1)
                    }
                } else {
                    finishPhase(state.timerPhase)
                    break
                }
            }
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(isTimerRunning = false) }
    }

    private suspend fun finishPhase(finishedPhase: TimerPhase) {
        if (finishedPhase == TimerPhase.FOCUS) {
            val minutes = AppConstants.FOCUS_DURATION_SECONDS / 60
            plannerRepository.recordFocusSession(minutes)
            _uiState.update {
                it.copy(
                    isTimerRunning = false,
                    timerPhase = TimerPhase.BREAK,
                    timerSecondsRemaining = AppConstants.BREAK_DURATION_SECONDS,
                )
            }
            _events.send(PlannerEvent.FocusComplete(minutes))
        } else {
            _uiState.update {
                it.copy(
                    isTimerRunning = false,
                    timerPhase = TimerPhase.FOCUS,
                    timerSecondsRemaining = AppConstants.FOCUS_DURATION_SECONDS,
                )
            }
            _events.send(PlannerEvent.BreakComplete)
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
