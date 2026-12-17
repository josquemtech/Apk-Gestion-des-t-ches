package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TaskStatus(val labelFr: String) {
    TODO("À faire"),
    IN_PROGRESS("En cours"),
    ON_HOLD("En attente"),
    DONE("Terminé"),
    CANCELLED("Annulé");

    companion object {
        fun fromRaw(raw: String): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: TODO
    }
}

enum class TaskPriority(val labelFr: String, val sortWeight: Int) {
    HIGH("Haute", 3),
    MEDIUM("Moyenne", 2),
    LOW("Basse", 1);

    companion object {
        fun fromRaw(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class RecurrenceRule(val labelFr: String) {
    NONE("Aucune"),
    DAILY("Quotidienne"),
    WEEKLY("Hebdomadaire"),
    MONTHLY("Mensuelle");

    companion object {
        fun fromRaw(raw: String): RecurrenceRule =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ProjectRole(val labelFr: String) {
    ADMIN("Admin"),
    MEMBER("Membre"),
    VIEWER("Lecteur seul");

    companion object {
        fun fromRaw(raw: String): ProjectRole =
            entries.firstOrNull { it.name == raw } ?: MEMBER
    }
}

@Keep
@IgnoreExtraProperties
data class SubTask(
    val id: String = "",
    val title: String = "",
    val done: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class TaskAttachment(
    val name: String = "",
    val uri: String = ""
)

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = TaskStatus.TODO.name,
    val completed: Boolean = false,
    val priority: String = TaskPriority.MEDIUM.name,
    val projectId: String = DEFAULT_PROJECT_ID,
    val tags: List<String> = emptyList(),
    val subtasks: List<SubTask> = emptyList(),
    val attachments: List<TaskAttachment> = emptyList(),
    val assignees: List<String> = emptyList(),
    val dueDateEpochMs: Long? = null,
    val startTimeMinutes: Long? = null,
    val endTimeMinutes: Long? = null,
    val reminderMinutesBefore: Long? = null,
    val recurrence: String = RecurrenceRule.NONE.name,
    val gitUrl: String? = null,
    val estimatedMinutes: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: TaskStatus
        get() = TaskStatus.fromRaw(status)

    val priorityEnum: TaskPriority
        get() = TaskPriority.fromRaw(priority)

    val recurrenceEnum: RecurrenceRule
        get() = RecurrenceRule.fromRaw(recurrence)

    companion object {
        const val DEFAULT_PROJECT_ID = "general"
    }
}

@Keep
@IgnoreExtraProperties
data class TaskComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorName: String = "",
    val action: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectCollaborator(
    val email: String = "",
    val role: String = ProjectRole.MEMBER.name
) {
    val roleEnum: ProjectRole
        get() = ProjectRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class ProjectFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#0F5C6E",
    val description: String = "",
    val collaborators: List<ProjectCollaborator> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskTemplate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val tags: List<String> = emptyList(),
    val subtasks: List<SubTask> = emptyList(),
    val recurrence: String = RecurrenceRule.NONE.name,
    val estimatedMinutes: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val priorityEnum: TaskPriority
        get() = TaskPriority.fromRaw(priority)

    val recurrenceEnum: RecurrenceRule
        get() = RecurrenceRule.fromRaw(recurrence)
}
