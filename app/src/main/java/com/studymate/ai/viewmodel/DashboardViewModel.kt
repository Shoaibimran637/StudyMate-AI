package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.local.entity.SubjectEntity
import com.studymate.ai.data.local.entity.TaskEntity
import com.studymate.ai.data.repository.PlannerRepository
import com.studymate.ai.data.repository.ProfileRepository
import com.studymate.ai.model.UserProfile
import com.studymate.ai.utils.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val profile: UserProfile = UserProfile(),
    val dueTodayTasks: List<TaskEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val isLoading: Boolean = true,
) {
    fun subjectName(subjectId: Long?): String? =
        subjects.firstOrNull { it.id == subjectId }?.name
}

/**
 * Feeds the home screen. Today's list includes overdue unfinished work (it is
 * the most urgent) plus anything due today.
 */
class DashboardViewModel(
    private val profileRepository: ProfileRepository,
    private val plannerRepository: PlannerRepository,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        profileRepository.profile,
        plannerRepository.tasks,
        plannerRepository.subjects,
    ) { profile, tasks, subjects ->
        val todayTasks = tasks.filter { task ->
            !task.isDone && task.dueAt != null && DateUtils.dueDay(task.dueAt) <= DateUtils.todayEpochDay()
        }.sortedWith(compareBy({ it.dueAt }, { -it.priority })).take(3)

        DashboardUiState(
            profile = profile,
            dueTodayTasks = todayTasks,
            subjects = subjects,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        viewModelScope.launch {
            profileRepository.refreshDailyState()
            plannerRepository.ensureDefaultSubjects()
        }
    }

    /** Lets the home screen tick off a task without opening the planner. */
    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            plannerRepository.setTaskDone(task, !task.isDone)
        }
    }
}
