package com.example.ui

import com.example.data.RecurrenceRule
import com.example.data.SubTask
import com.example.data.TaskAttachment
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.data.TaskStatus

import com.example.i18n.AppStrings

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class WorkspaceView(val labelFr: String) {
    LIST("Liste"),
    KANBAN("Tableau"),
    CALENDAR("Calendrier"),
    WIDGETS("Widgets & Agenda"),
    ANALYTICS("Analytique");

    fun localizedLabel(strings: AppStrings): String = when (this) {
        LIST -> strings.viewList
        KANBAN -> strings.viewBoard
        CALENDAR -> strings.viewCalendar
        WIDGETS -> "Widgets & Agenda"
        ANALYTICS -> strings.viewAnalytics
    }
}

enum class TaskFilter(val labelFr: String) {
    ALL("Toutes"),
    ACTIVE("Actives"),
    HIGH_PRIORITY("Haute prio"),
    TODAY("Aujourd'hui"),
    DONE("Terminées")
}

enum class TaskSort(val labelFr: String) {
    PRIORITY("Priorité"),
    DUE_DATE("Échéance"),
    RECENT("Récentes")
}

data class PendingTaskDraft(
    val title: String = "",
    val description: String = "",
    val status: TaskStatus = TaskStatus.TODO,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val projectId: String = TaskItem.DEFAULT_PROJECT_ID,
    val tags: List<String> = emptyList(),
    val subtasks: List<SubTask> = emptyList(),
    val attachments: List<TaskAttachment> = emptyList(),
    val assignees: List<String> = emptyList(),
    val dueDateEpochMs: Long? = null,
    val startTimeMinutes: Long? = null,
    val endTimeMinutes: Long? = null,
    val reminderMinutesBefore: Long? = null,
    val recurrence: RecurrenceRule = RecurrenceRule.NONE,
    val gitUrl: String = "",
    val estimatedMinutes: Long = 30L
)

data class TaskEditorState(
    val isOpen: Boolean = false,
    val editingTaskId: String? = null,
    val title: String = "",
    val description: String = "",
    val status: TaskStatus = TaskStatus.TODO,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val projectId: String = TaskItem.DEFAULT_PROJECT_ID,
    val tags: List<String> = emptyList(),
    val subtasks: List<SubTask> = emptyList(),
    val attachments: List<TaskAttachment> = emptyList(),
    val assignees: List<String> = emptyList(),
    val dueDateEpochMs: Long? = null,
    val startTimeMinutes: Long? = null,
    val endTimeMinutes: Long? = null,
    val reminderMinutesBefore: Long? = null,
    val recurrence: RecurrenceRule = RecurrenceRule.NONE,
    val gitUrl: String = "",
    val estimatedMinutes: Long = 30L,
    val isSaving: Boolean = false,
    val validationError: String? = null
) {
    fun toPendingDraft(): PendingTaskDraft = PendingTaskDraft(
        title = title.trim(),
        description = description,
        status = status,
        priority = priority,
        projectId = projectId,
        tags = tags,
        subtasks = subtasks,
        attachments = attachments,
        assignees = assignees,
        dueDateEpochMs = dueDateEpochMs,
        startTimeMinutes = startTimeMinutes,
        endTimeMinutes = endTimeMinutes,
        reminderMinutesBefore = reminderMinutesBefore,
        recurrence = recurrence,
        gitUrl = gitUrl,
        estimatedMinutes = estimatedMinutes
    )

    companion object {
        fun forNewTask(defaultProjectId: String = TaskItem.DEFAULT_PROJECT_ID): TaskEditorState =
            TaskEditorState(
                isOpen = true,
                projectId = defaultProjectId
            )

        fun forExistingTask(task: TaskItem): TaskEditorState =
            TaskEditorState(
                isOpen = true,
                editingTaskId = task.id,
                title = task.title,
                description = task.description,
                status = task.statusEnum,
                priority = task.priorityEnum,
                projectId = task.projectId.ifBlank { TaskItem.DEFAULT_PROJECT_ID },
                tags = task.tags,
                subtasks = task.subtasks,
                attachments = task.attachments,
                assignees = task.assignees,
                dueDateEpochMs = task.dueDateEpochMs,
                startTimeMinutes = task.startTimeMinutes,
                endTimeMinutes = task.endTimeMinutes,
                reminderMinutesBefore = task.reminderMinutesBefore,
                recurrence = task.recurrenceEnum,
                gitUrl = task.gitUrl.orEmpty(),
                estimatedMinutes = task.estimatedMinutes.coerceIn(5L, 480L)
            )
    }
}

data class TaskDashboardMetrics(
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val activeCount: Int = 0,
    val highPriorityActiveCount: Int = 0,
    val overdueCount: Int = 0,
    val remainingMinutes: Long = 0L,
    val completedMinutes: Long = 0L,
    val completionRatio: Float = 0f,
    val byStatus: Map<TaskStatus, Int> = emptyMap(),
    val byPriority: Map<TaskPriority, Int> = emptyMap()
)
