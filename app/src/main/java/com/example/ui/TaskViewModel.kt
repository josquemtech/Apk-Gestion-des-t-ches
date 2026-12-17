package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
import com.example.data.ProjectCollaborator
import com.example.data.ProjectFolder
import com.example.data.RecurrenceRule
import com.example.data.SubTask
import com.example.data.TaskActivity
import com.example.data.TaskAttachment
import com.example.data.TaskComment
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.data.TaskRepository
import com.example.data.TaskStatus
import com.example.data.TaskTemplate
import com.example.data.UserPreferencesRepository
import com.example.data.UserSettings
import com.example.i18n.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

data class TaskScreenControls(
    val activeView: WorkspaceView = WorkspaceView.LIST,
    val searchQuery: String = "",
    val filter: TaskFilter = TaskFilter.ALL,
    val selectedProjectId: String? = null,
    val selectedTag: String? = null,
    val sort: TaskSort = TaskSort.PRIORITY,
    val selectedTaskId: String? = null,
    val selectedCalendarDayMs: Long = startOfTodayEpochMs()
)

data class SyncBadgeState(
    val hasPendingWrites: Boolean = false,
    val isFromCache: Boolean = false
)

enum class PomodoroPhase(val labelFr: String, val durationSeconds: Int) {
    FOCUS("Focus", 25 * 60),
    SHORT_BREAK("Pause courte", 5 * 60),
    LONG_BREAK("Pause longue", 15 * 60)
}

data class PomodoroState(
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val remainingSeconds: Int = PomodoroPhase.FOCUS.durationSeconds,
    val isRunning: Boolean = false,
    val linkedTaskId: String? = null,
    val completedSessions: Int = 0
)

sealed interface SnackbarEvent {
    data class Message(val text: String) : SnackbarEvent
    data class TaskDeleted(val task: TaskItem, val text: String) : SnackbarEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModel(
    private val repository: TaskRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val currentUserId: String?,
    private val scheduleReminder: (String, String, Long?, Long?, Long?) -> Unit,
    private val cancelReminder: (String) -> Unit
) : ViewModel() {

    private val _controls = MutableStateFlow(TaskScreenControls())
    val controls: StateFlow<TaskScreenControls> = _controls.asStateFlow()

    private val _editorState = MutableStateFlow(TaskEditorState())
    val editorState: StateFlow<TaskEditorState> = _editorState.asStateFlow()

    private val _accountGateDraft = MutableStateFlow<PendingTaskDraft?>(null)
    val accountGateDraft: StateFlow<PendingTaskDraft?> = _accountGateDraft.asStateFlow()

    private val _syncBadge = MutableStateFlow(SyncBadgeState())
    val syncBadge: StateFlow<SyncBadgeState> = _syncBadge.asStateFlow()

    private val _pomodoro = MutableStateFlow(PomodoroState())
    val pomodoro: StateFlow<PomodoroState> = _pomodoro.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    val userSettings: StateFlow<UserSettings> = prefsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserSettings()
        )

    val tasksState: StateFlow<UiState<List<TaskItem>>> = if (currentUserId == null) {
        MutableStateFlow<UiState<List<TaskItem>>>(UiState.Success(emptyList())).asStateFlow()
    } else {
        repository.observeTasksWithSync(currentUserId)
            .map<_, UiState<List<TaskItem>>> { snap ->
                _syncBadge.value = SyncBadgeState(
                    hasPendingWrites = snap.hasPendingWrites,
                    isFromCache = snap.isFromCache
                )
                UiState.Success(snap.tasks)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing tasks", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Impossible de synchroniser les tâches."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    }

    val projects: StateFlow<List<ProjectFolder>> = if (currentUserId == null) {
        MutableStateFlow(emptyList<ProjectFolder>()).asStateFlow()
    } else {
        repository.observeProjects(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing projects", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )
    }

    val templates: StateFlow<List<TaskTemplate>> = if (currentUserId == null) {
        MutableStateFlow(emptyList<TaskTemplate>()).asStateFlow()
    } else {
        repository.observeTemplates(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing templates", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )
    }

    val selectedTaskComments: StateFlow<List<TaskComment>> = if (currentUserId == null) {
        MutableStateFlow(emptyList<TaskComment>()).asStateFlow()
    } else {
        _controls
            .map { it.selectedTaskId }
            .flatMapLatest { taskId ->
                if (taskId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeComments(currentUserId, taskId).catch {
                    if (it is CancellationException) throw it
                    emit(emptyList())
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )
    }

    val selectedTaskActivities: StateFlow<List<TaskActivity>> = if (currentUserId == null) {
        MutableStateFlow(emptyList<TaskActivity>()).asStateFlow()
    } else {
        _controls
            .map { it.selectedTaskId }
            .flatMapLatest { taskId ->
                if (taskId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeActivities(currentUserId, taskId).catch {
                    if (it is CancellationException) throw it
                    emit(emptyList())
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )
    }

    val allTags: StateFlow<List<String>> = tasksState
        .map { state ->
            val items = (state as? UiState.Success)?.data ?: emptyList()
            items.flatMap { it.tags }.distinct().sorted()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val filteredTasks: StateFlow<List<TaskItem>> = combine(
        tasksState,
        _controls
    ) { state, ctrl ->
        val items = (state as? UiState.Success)?.data ?: emptyList()
        applyFiltersAndSort(items, ctrl)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val metrics: StateFlow<TaskDashboardMetrics> = tasksState
        .map { state ->
            val items = (state as? UiState.Success)?.data ?: emptyList()
            computeMetrics(items)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TaskDashboardMetrics()
        )

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val p = _pomodoro.value
                if (p.isRunning) {
                    if (p.remainingSeconds > 1) {
                        _pomodoro.update { it.copy(remainingSeconds = it.remainingSeconds - 1) }
                    } else {
                        val nextPhase = if (p.phase == PomodoroPhase.FOCUS) {
                            val nextSessions = p.completedSessions + 1
                            if (nextSessions % 4 == 0) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                        } else {
                            PomodoroPhase.FOCUS
                        }
                        val nextSessions = if (p.phase == PomodoroPhase.FOCUS) p.completedSessions + 1 else p.completedSessions
                        _pomodoro.update {
                            it.copy(
                                phase = nextPhase,
                                remainingSeconds = nextPhase.durationSeconds,
                                isRunning = false,
                                completedSessions = nextSessions
                            )
                        }
                        _snackbarEvents.tryEmit(
                            SnackbarEvent.Message("Session ${p.phase.labelFr} terminée !")
                        )
                    }
                }
            }
        }
    }

    // Navigation & filters
    fun selectView(view: WorkspaceView) = _controls.update { it.copy(activeView = view) }
    fun updateSearchQuery(query: String) = _controls.update { it.copy(searchQuery = query) }
    fun selectFilter(filter: TaskFilter) = _controls.update { it.copy(filter = filter) }
    fun selectProject(projectId: String?) = _controls.update {
        it.copy(selectedProjectId = projectId)
    }
    fun selectTag(tag: String?) = _controls.update {
        it.copy(selectedTag = if (it.selectedTag == tag) null else tag)
    }
    fun selectSort(sort: TaskSort) = _controls.update { it.copy(sort = sort) }
    fun selectTask(taskId: String?) = _controls.update { it.copy(selectedTaskId = taskId) }
    fun selectCalendarDay(dayStartMs: Long) = _controls.update { it.copy(selectedCalendarDayMs = dayStartMs) }

    // Theme, Notification & Webhook preferences
    fun cycleThemeMode() {
        val current = userSettings.value.themeMode
        val next = when (current) {
            AppThemeMode.SYSTEM -> AppThemeMode.DARK
            AppThemeMode.DARK -> AppThemeMode.LIGHT
            AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
        }
        viewModelScope.launch {
            prefsRepository.setThemeMode(next)
            _snackbarEvents.tryEmit(SnackbarEvent.Message("Thème : ${next.labelFr}"))
        }
    }

    fun saveNotificationSettings(alarmMode: Boolean, sound: Boolean, vibrate: Boolean) {
        viewModelScope.launch {
            prefsRepository.saveNotificationSettings(alarmMode, sound, vibrate)
            _snackbarEvents.tryEmit(
                SnackbarEvent.Message(
                    if (alarmMode) "Notifications mode Alarme activées"
                    else "Notifications standard activées"
                )
            )
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepository.setLanguage(language)
        }
    }

    fun emitNotice(message: String) {
        _snackbarEvents.tryEmit(SnackbarEvent.Message(message))
    }

    fun saveWebhookConfig(url: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.saveWebhookConfig(url, enabled)
            _snackbarEvents.tryEmit(SnackbarEvent.Message("Configuration Webhook enregistrée"))
        }
    }

    fun testWebhook(url: String) {
        viewModelScope.launch {
            val res = repository.dispatchWebhook(url, "webhook.test", "Test de connexion API", "test_id")
            res.onSuccess { code ->
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Webhook OK (HTTP $code)"))
            }.onFailure { err ->
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Erreur Webhook : ${err.localizedMessage}"))
            }
        }
    }

    // Pomodoro controls
    fun togglePomodoroRunning() = _pomodoro.update { it.copy(isRunning = !it.isRunning) }
    fun resetPomodoro() = _pomodoro.update {
        it.copy(isRunning = false, remainingSeconds = it.phase.durationSeconds)
    }
    fun selectPomodoroPhase(phase: PomodoroPhase) = _pomodoro.update {
        it.copy(phase = phase, remainingSeconds = phase.durationSeconds, isRunning = false)
    }
    fun linkPomodoroTask(taskId: String?) = _pomodoro.update { it.copy(linkedTaskId = taskId) }

    // Editor controls
    fun openNewTaskEditor() {
        val defaultProj = _controls.value.selectedProjectId ?: TaskItem.DEFAULT_PROJECT_ID
        _editorState.value = TaskEditorState.forNewTask(defaultProj)
    }

    fun openEditTaskEditor(task: TaskItem) {
        _editorState.value = TaskEditorState.forExistingTask(task)
    }

    fun closeEditor() {
        _editorState.value = TaskEditorState()
    }

    fun updateEditorTitle(v: String) = _editorState.update { it.copy(title = v.take(140), validationError = null) }
    fun updateEditorDescription(v: String) = _editorState.update { it.copy(description = v.take(4000)) }
    fun updateEditorStatus(v: TaskStatus) = _editorState.update { it.copy(status = v) }
    fun updateEditorPriority(v: TaskPriority) = _editorState.update { it.copy(priority = v) }
    fun updateEditorProject(v: String) = _editorState.update { it.copy(projectId = v) }
    fun updateEditorDueDate(v: Long?) = _editorState.update { it.copy(dueDateEpochMs = v) }
    fun updateEditorStartTime(v: Long?) = _editorState.update { it.copy(startTimeMinutes = v) }
    fun updateEditorEndTime(v: Long?) = _editorState.update { it.copy(endTimeMinutes = v) }
    fun updateEditorReminder(v: Long?) = _editorState.update { it.copy(reminderMinutesBefore = v) }
    fun updateEditorRecurrence(v: RecurrenceRule) = _editorState.update { it.copy(recurrence = v) }
    fun updateEditorGitUrl(v: String) = _editorState.update { it.copy(gitUrl = v.take(500)) }
    fun updateEditorMinutes(v: Long) = _editorState.update { it.copy(estimatedMinutes = v.coerceIn(5L, 480L)) }

    fun addEditorTag(rawTag: String) {
        val clean = rawTag.trim().removePrefix("#").take(30)
        if (clean.isEmpty()) return
        _editorState.update { state ->
            if (state.tags.size >= 10 || state.tags.contains(clean)) state
            else state.copy(tags = state.tags + clean)
        }
    }

    fun removeEditorTag(tag: String) = _editorState.update {
        it.copy(tags = it.tags - tag)
    }

    fun addEditorSubtask(title: String) {
        val clean = title.trim().take(120)
        if (clean.isEmpty()) return
        _editorState.update { state ->
            if (state.subtasks.size >= 25) state
            else state.copy(
                subtasks = state.subtasks + SubTask(
                    id = UUID.randomUUID().toString().take(8),
                    title = clean,
                    done = false
                )
            )
        }
    }

    fun toggleEditorSubtask(subtaskId: String) = _editorState.update { state ->
        state.copy(subtasks = state.subtasks.map {
            if (it.id == subtaskId) it.copy(done = !it.done) else it
        })
    }

    fun removeEditorSubtask(subtaskId: String) = _editorState.update { state ->
        state.copy(subtasks = state.subtasks.filterNot { it.id == subtaskId })
    }

    fun addEditorAttachment(name: String, uri: String) {
        val cleanName = name.trim().take(80)
        val cleanUri = uri.trim().take(400)
        if (cleanName.isEmpty() || cleanUri.isEmpty()) return
        _editorState.update { state ->
            if (state.attachments.size >= 10) state
            else state.copy(attachments = state.attachments + TaskAttachment(cleanName, cleanUri))
        }
    }

    fun removeEditorAttachment(att: TaskAttachment) = _editorState.update {
        it.copy(attachments = it.attachments - att)
    }

    fun addEditorAssignee(person: String) {
        val clean = person.trim().take(60)
        if (clean.isEmpty()) return
        _editorState.update { state ->
            if (state.assignees.size >= 10 || state.assignees.contains(clean)) state
            else state.copy(assignees = state.assignees + clean)
        }
    }

    fun removeEditorAssignee(person: String) = _editorState.update {
        it.copy(assignees = it.assignees - person)
    }

    fun dismissAccountGate() {
        _accountGateDraft.value = null
    }

    fun requestAccountForCreation() {
        _accountGateDraft.value = PendingTaskDraft(title = "")
    }

    fun commitPendingDraft(draft: PendingTaskDraft) {
        if (currentUserId == null || draft.title.isBlank()) return
        viewModelScope.launch {
            val res = repository.addTask(
                title = draft.title,
                description = draft.description,
                status = draft.status,
                priority = draft.priority,
                projectId = draft.projectId,
                tags = draft.tags,
                subtasks = draft.subtasks,
                attachments = draft.attachments,
                assignees = draft.assignees,
                dueDateEpochMs = draft.dueDateEpochMs,
                startTimeMinutes = draft.startTimeMinutes,
                endTimeMinutes = draft.endTimeMinutes,
                reminderMinutesBefore = draft.reminderMinutesBefore,
                recurrence = draft.recurrence,
                gitUrl = draft.gitUrl,
                estimatedMinutes = draft.estimatedMinutes
            )
            res.onSuccess { newId ->
                _controls.update { it.copy(selectedTaskId = newId) }
                scheduleReminder(newId, draft.title, draft.dueDateEpochMs, draft.startTimeMinutes, draft.reminderMinutesBefore)
                triggerWebhookIfEnabled("task.created", draft.title, newId)
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Compte créé et tâche enregistrée !"))
            }
        }
    }

    fun saveEditorTask() {
        val form = _editorState.value
        val cleanTitle = form.title.trim()
        if (cleanTitle.isEmpty()) {
            _editorState.update { it.copy(validationError = "Veuillez saisir un titre.") }
            return
        }
        if (currentUserId == null) {
            _accountGateDraft.value = form.toPendingDraft()
            return
        }
        if (form.isSaving) return
        _editorState.update { it.copy(isSaving = true, validationError = null) }

        viewModelScope.launch {
            val editingId = form.editingTaskId
            if (editingId == null) {
                val res = repository.addTask(
                    title = cleanTitle,
                    description = form.description,
                    status = form.status,
                    priority = form.priority,
                    projectId = form.projectId,
                    tags = form.tags,
                    subtasks = form.subtasks,
                    attachments = form.attachments,
                    assignees = form.assignees,
                    dueDateEpochMs = form.dueDateEpochMs,
                    startTimeMinutes = form.startTimeMinutes,
                    endTimeMinutes = form.endTimeMinutes,
                    reminderMinutesBefore = form.reminderMinutesBefore,
                    recurrence = form.recurrence,
                    gitUrl = form.gitUrl,
                    estimatedMinutes = form.estimatedMinutes
                )
                res.fold(
                    onSuccess = { newId ->
                        _editorState.value = TaskEditorState()
                        _controls.update { it.copy(selectedTaskId = newId) }
                        scheduleReminder(newId, cleanTitle, form.dueDateEpochMs, form.startTimeMinutes, form.reminderMinutesBefore)
                        triggerWebhookIfEnabled("task.created", cleanTitle, newId)
                        _snackbarEvents.tryEmit(SnackbarEvent.Message("Tâche créée"))
                    },
                    onFailure = { err ->
                        _editorState.update {
                            it.copy(isSaving = false, validationError = err.localizedMessage ?: "Erreur d'enregistrement.")
                        }
                    }
                )
            } else {
                val res = repository.updateTask(
                    taskId = editingId,
                    title = cleanTitle,
                    description = form.description,
                    status = form.status,
                    priority = form.priority,
                    projectId = form.projectId,
                    tags = form.tags,
                    subtasks = form.subtasks,
                    attachments = form.attachments,
                    assignees = form.assignees,
                    dueDateEpochMs = form.dueDateEpochMs,
                    startTimeMinutes = form.startTimeMinutes,
                    endTimeMinutes = form.endTimeMinutes,
                    reminderMinutesBefore = form.reminderMinutesBefore,
                    recurrence = form.recurrence,
                    gitUrl = form.gitUrl,
                    estimatedMinutes = form.estimatedMinutes
                )
                res.fold(
                    onSuccess = {
                        _editorState.value = TaskEditorState()
                        if (form.status == TaskStatus.DONE || form.status == TaskStatus.CANCELLED) {
                            cancelReminder(editingId)
                        } else {
                            scheduleReminder(editingId, cleanTitle, form.dueDateEpochMs, form.startTimeMinutes, form.reminderMinutesBefore)
                        }
                        _snackbarEvents.tryEmit(SnackbarEvent.Message("Tâche mise à jour"))
                    },
                    onFailure = { err ->
                        _editorState.update {
                            it.copy(isSaving = false, validationError = err.localizedMessage ?: "Erreur de mise à jour.")
                        }
                    }
                )
            }
        }
    }

    fun quickCreateTask(title: String, dueDateEpochMs: Long? = null) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val proj = _controls.value.selectedProjectId ?: TaskItem.DEFAULT_PROJECT_ID
        val initialTags = _controls.value.selectedTag?.let { listOf(it) } ?: emptyList()
        if (currentUserId == null) {
            _accountGateDraft.value = PendingTaskDraft(
                title = clean.take(140),
                projectId = proj,
                tags = initialTags,
                dueDateEpochMs = dueDateEpochMs
            )
            return
        }
        viewModelScope.launch {
            val res = repository.addTask(
                title = clean.take(140),
                projectId = proj,
                tags = initialTags,
                dueDateEpochMs = dueDateEpochMs
            )
            res.onSuccess { newId ->
                _controls.update { it.copy(selectedTaskId = newId) }
                triggerWebhookIfEnabled("task.created", clean, newId)
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Tâche ajoutée"))
            }.onFailure { err ->
                _snackbarEvents.tryEmit(SnackbarEvent.Message(err.localizedMessage ?: "Erreur d'ajout"))
            }
        }
    }

    fun changeTaskStatus(task: TaskItem, newStatus: TaskStatus) {
        viewModelScope.launch {
            val res = repository.updateTaskStatus(task, newStatus)
            res.onSuccess {
                if (newStatus == TaskStatus.DONE || newStatus == TaskStatus.CANCELLED) {
                    cancelReminder(task.id)
                }
                if (newStatus == TaskStatus.DONE) {
                    triggerWebhookIfEnabled("task.completed", task.title, task.id)
                }
                val suffix = if (newStatus == TaskStatus.DONE && task.recurrenceEnum != RecurrenceRule.NONE) {
                    " • Prochaine occurrence planifiée"
                } else ""
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Statut : ${newStatus.labelFr}$suffix"))
            }.onFailure { err ->
                _snackbarEvents.tryEmit(SnackbarEvent.Message(err.localizedMessage ?: "Erreur de statut"))
            }
        }
    }

    fun toggleTaskDoneQuick(task: TaskItem) {
        val next = if (task.statusEnum == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE
        changeTaskStatus(task, next)
    }

    fun toggleTaskSubtask(task: TaskItem, subtaskId: String) {
        val updated = task.subtasks.map {
            if (it.id == subtaskId) it.copy(done = !it.done) else it
        }
        viewModelScope.launch {
            repository.updateSubtasks(task.id, updated)
        }
    }

    fun addSubtaskDirect(task: TaskItem, title: String) {
        val clean = title.trim().take(120)
        if (clean.isEmpty() || task.subtasks.size >= 25) return
        val updated = task.subtasks + SubTask(
            id = UUID.randomUUID().toString().take(8),
            title = clean,
            done = false
        )
        viewModelScope.launch {
            repository.updateSubtasks(task.id, updated)
        }
    }

    fun deleteTask(task: TaskItem) {
        viewModelScope.launch {
            val res = repository.deleteTask(task.id)
            res.onSuccess {
                cancelReminder(task.id)
                if (_controls.value.selectedTaskId == task.id) {
                    _controls.update { it.copy(selectedTaskId = null) }
                }
                _snackbarEvents.tryEmit(SnackbarEvent.TaskDeleted(task, "Tâche supprimée"))
            }
        }
    }

    fun restoreTask(task: TaskItem) {
        viewModelScope.launch {
            repository.addTask(
                title = task.title,
                description = task.description,
                status = task.statusEnum,
                priority = task.priorityEnum,
                projectId = task.projectId,
                tags = task.tags,
                subtasks = task.subtasks,
                attachments = task.attachments,
                assignees = task.assignees,
                dueDateEpochMs = task.dueDateEpochMs,
                startTimeMinutes = task.startTimeMinutes,
                endTimeMinutes = task.endTimeMinutes,
                reminderMinutesBefore = task.reminderMinutesBefore,
                recurrence = task.recurrenceEnum,
                gitUrl = task.gitUrl,
                estimatedMinutes = task.estimatedMinutes
            )
        }
    }

    fun clearCompletedTasks() {
        val items = (tasksState.value as? UiState.Success)?.data ?: return
        val doneIds = items.filter { it.statusEnum == TaskStatus.DONE }.map { it.id }
        if (doneIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteCompletedTasks(doneIds).onSuccess { n ->
                _snackbarEvents.tryEmit(SnackbarEvent.Message("$n tâche(s) archivée(s)"))
            }
        }
    }

    // Comments
    fun postComment(taskId: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addComment(taskId, text)
        }
    }

    // Projects & Collaborators
    fun createProject(name: String, colorHex: String, description: String) {
        if (currentUserId == null) {
            requestAccountForCreation()
            return
        }
        viewModelScope.launch {
            repository.addProject(name, colorHex, description).onSuccess {
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Projet « $name » créé"))
            }
        }
    }

    fun updateProjectCollaborators(projectId: String, collaborators: List<ProjectCollaborator>) {
        viewModelScope.launch {
            repository.updateProjectCollaborators(projectId, collaborators).onSuccess {
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Accès projet mis à jour"))
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId).onSuccess {
                if (_controls.value.selectedProjectId == projectId) {
                    _controls.update { it.copy(selectedProjectId = null) }
                }
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Projet supprimé"))
            }
        }
    }

    // Templates
    fun saveCurrentEditorAsTemplate(templateName: String) {
        if (currentUserId == null) {
            requestAccountForCreation()
            return
        }
        val form = _editorState.value
        if (templateName.isBlank() || form.title.isBlank()) return
        viewModelScope.launch {
            repository.addTemplate(
                name = templateName,
                title = form.title,
                description = form.description,
                priority = form.priority,
                tags = form.tags,
                subtasks = form.subtasks,
                recurrence = form.recurrence,
                estimatedMinutes = form.estimatedMinutes
            ).onSuccess {
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Modèle « $templateName » enregistré"))
            }
        }
    }

    fun createCustomTemplate(
        templateName: String,
        taskTitle: String,
        description: String,
        priority: TaskPriority,
        recurrence: RecurrenceRule,
        checklistLines: String,
        tagsRaw: String,
        estimatedMinutes: Long
    ) {
        if (currentUserId == null) {
            requestAccountForCreation()
            return
        }
        val cleanName = templateName.trim()
        val cleanTitle = taskTitle.trim().ifBlank { cleanName }
        if (cleanName.isBlank()) return
        val subtasks = checklistLines
            .split('\n', ',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(15)
            .map { SubTask(UUID.randomUUID().toString().take(8), it.take(120), false) }
        val tags = tagsRaw
            .split(',', ' ')
            .map { it.trim().removePrefix("#").take(30) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(8)

        viewModelScope.launch {
            repository.addTemplate(
                name = cleanName,
                title = cleanTitle,
                description = description.trim(),
                priority = priority,
                tags = tags,
                subtasks = subtasks,
                recurrence = recurrence,
                estimatedMinutes = estimatedMinutes
            ).onSuccess {
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Modèle « $cleanName » créé"))
            }
        }
    }

    fun createStarterTemplates() {
        if (currentUserId == null) {
            requestAccountForCreation()
            return
        }
        viewModelScope.launch {
            repository.addTemplate(
                name = "Liste de courses",
                title = "Faire les courses de la semaine",
                description = "Acheter les produits frais, fruits et articles du quotidien.",
                priority = TaskPriority.MEDIUM,
                tags = listOf("maison", "courses"),
                subtasks = listOf(
                    SubTask("1", "Fruits et légumes", false),
                    SubTask("2", "Produits ménagers", false)
                ),
                recurrence = RecurrenceRule.WEEKLY,
                estimatedMinutes = 45L
            )
            repository.addTemplate(
                name = "Réunion de suivi",
                title = "Point d'équipe hebdomadaire",
                description = "Passer en revue l'avancement, les questions et les prochaines étapes.",
                priority = TaskPriority.MEDIUM,
                tags = listOf("équipe", "réunion"),
                subtasks = listOf(
                    SubTask("1", "Préparer les points à aborder", false),
                    SubTask("2", "Envoyer le résumé après la réunion", false)
                ),
                recurrence = RecurrenceRule.WEEKLY,
                estimatedMinutes = 45L
            )
            repository.addTemplate(
                name = "Contrôle technique",
                title = "Vérification mensuelle",
                description = "Contrôler les sauvegardes, mises à jour et accès principaux.",
                priority = TaskPriority.HIGH,
                tags = listOf("suivi", "sécurité"),
                subtasks = listOf(
                    SubTask("1", "Vérifier les sauvegardes", false),
                    SubTask("2", "Contrôler les alertes", false)
                ),
                recurrence = RecurrenceRule.MONTHLY,
                estimatedMinutes = 60L
            )
            _snackbarEvents.tryEmit(SnackbarEvent.Message("Modèles ajoutés"))
        }
    }

    fun openEditorFromTemplate(template: TaskTemplate) {
        _editorState.value = TaskEditorState(
            isOpen = true,
            title = template.title,
            description = template.description,
            status = TaskStatus.TODO,
            priority = template.priorityEnum,
            projectId = _controls.value.selectedProjectId ?: TaskItem.DEFAULT_PROJECT_ID,
            tags = template.tags,
            subtasks = template.subtasks.map {
                it.copy(id = UUID.randomUUID().toString().take(8), done = false)
            },
            recurrence = template.recurrenceEnum,
            estimatedMinutes = template.estimatedMinutes.coerceIn(5L, 480L)
        )
    }

    fun applyTemplate(template: TaskTemplate) {
        if (currentUserId == null) {
            _accountGateDraft.value = PendingTaskDraft(
                title = template.title,
                description = template.description,
                priority = template.priorityEnum,
                projectId = _controls.value.selectedProjectId ?: TaskItem.DEFAULT_PROJECT_ID,
                tags = template.tags,
                subtasks = template.subtasks.map {
                    it.copy(id = UUID.randomUUID().toString().take(8), done = false)
                },
                recurrence = template.recurrenceEnum,
                estimatedMinutes = template.estimatedMinutes
            )
            return
        }
        viewModelScope.launch {
            repository.addTask(
                title = template.title,
                description = template.description,
                status = TaskStatus.TODO,
                priority = template.priorityEnum,
                projectId = _controls.value.selectedProjectId ?: TaskItem.DEFAULT_PROJECT_ID,
                tags = template.tags,
                subtasks = template.subtasks.map {
                    it.copy(id = UUID.randomUUID().toString().take(8), done = false)
                },
                recurrence = template.recurrenceEnum,
                estimatedMinutes = template.estimatedMinutes
            ).onSuccess {
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Tâche créée depuis « ${template.name} »"))
            }
        }
    }

    fun deleteTemplate(templateId: String) {
        viewModelScope.launch { repository.deleteTemplate(templateId) }
    }

    // Export / Import
    fun buildJsonExport(): String {
        val items = (tasksState.value as? UiState.Success)?.data ?: emptyList()
        return repository.exportTasksAsJson(items)
    }

    fun buildCsvExport(): String {
        val items = (tasksState.value as? UiState.Success)?.data ?: emptyList()
        return repository.exportTasksAsCsv(items)
    }

    fun importFromRaw(raw: String) {
        if (currentUserId == null) {
            requestAccountForCreation()
            return
        }
        viewModelScope.launch {
            repository.importTasksFromRaw(raw).onSuccess { count ->
                _snackbarEvents.tryEmit(SnackbarEvent.Message("$count tâche(s) importée(s)"))
            }.onFailure { err ->
                _snackbarEvents.tryEmit(SnackbarEvent.Message("Import échoué : ${err.localizedMessage}"))
            }
        }
    }

    private fun triggerWebhookIfEnabled(eventName: String, title: String, taskId: String) {
        val settings = userSettings.value
        if (settings.webhookEnabled && settings.webhookUrl.isNotBlank()) {
            viewModelScope.launch {
                repository.dispatchWebhook(settings.webhookUrl, eventName, title, taskId)
            }
        }
    }

    private fun applyFiltersAndSort(items: List<TaskItem>, ctrl: TaskScreenControls): List<TaskItem> {
        val query = ctrl.searchQuery.trim().lowercase()
        val endToday = endOfTodayEpochMs()

        val filtered = items.filter { task ->
            val matchesQuery = query.isEmpty() ||
                task.title.lowercase().contains(query) ||
                task.description.lowercase().contains(query) ||
                task.tags.any { it.lowercase().contains(query) } ||
                task.subtasks.any { it.title.lowercase().contains(query) } ||
                task.assignees.any { it.lowercase().contains(query) }

            val matchesProject = ctrl.selectedProjectId == null || task.projectId == ctrl.selectedProjectId
            val matchesTag = ctrl.selectedTag == null || task.tags.contains(ctrl.selectedTag)

            val isDoneOrCancelled = task.statusEnum == TaskStatus.DONE || task.statusEnum == TaskStatus.CANCELLED
            val matchesFilter = when (ctrl.filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> !isDoneOrCancelled
                TaskFilter.HIGH_PRIORITY -> !isDoneOrCancelled && task.priorityEnum == TaskPriority.HIGH
                TaskFilter.TODAY -> !isDoneOrCancelled && task.dueDateEpochMs != null && task.dueDateEpochMs <= endToday
                TaskFilter.DONE -> task.statusEnum == TaskStatus.DONE
            }

            matchesQuery && matchesProject && matchesTag && matchesFilter
        }

        return when (ctrl.sort) {
            TaskSort.PRIORITY -> filtered.sortedWith(
                compareBy<TaskItem> { it.statusEnum == TaskStatus.DONE || it.statusEnum == TaskStatus.CANCELLED }
                    .thenByDescending { it.priorityEnum.sortWeight }
                    .thenBy { it.dueDateEpochMs ?: Long.MAX_VALUE }
                    .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
            TaskSort.DUE_DATE -> filtered.sortedWith(
                compareBy<TaskItem> { it.statusEnum == TaskStatus.DONE || it.statusEnum == TaskStatus.CANCELLED }
                    .thenBy { it.dueDateEpochMs ?: Long.MAX_VALUE }
                    .thenByDescending { it.priorityEnum.sortWeight }
            )
            TaskSort.RECENT -> filtered.sortedWith(
                compareBy<TaskItem> { it.statusEnum == TaskStatus.DONE || it.statusEnum == TaskStatus.CANCELLED }
                    .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }
    }

    private fun computeMetrics(items: List<TaskItem>): TaskDashboardMetrics {
        val total = items.size
        val done = items.count { it.statusEnum == TaskStatus.DONE }
        val active = items.count { it.statusEnum != TaskStatus.DONE && it.statusEnum != TaskStatus.CANCELLED }
        val highActive = items.count {
            it.statusEnum != TaskStatus.DONE && it.statusEnum != TaskStatus.CANCELLED &&
                it.priorityEnum == TaskPriority.HIGH
        }
        val startToday = startOfTodayEpochMs()
        val overdue = items.count {
            it.statusEnum != TaskStatus.DONE && it.statusEnum != TaskStatus.CANCELLED &&
                it.dueDateEpochMs != null && it.dueDateEpochMs < startToday
        }
        val remMins = items.filter { it.statusEnum != TaskStatus.DONE && it.statusEnum != TaskStatus.CANCELLED }
            .sumOf { it.estimatedMinutes }
        val doneMins = items.filter { it.statusEnum == TaskStatus.DONE }.sumOf { it.estimatedMinutes }
        val ratio = if (total == 0) 0f else done.toFloat() / total.toFloat()

        return TaskDashboardMetrics(
            totalCount = total,
            completedCount = done,
            activeCount = active,
            highPriorityActiveCount = highActive,
            overdueCount = overdue,
            remainingMinutes = remMins,
            completedMinutes = doneMins,
            completionRatio = ratio,
            byStatus = TaskStatus.entries.associateWith { s -> items.count { it.statusEnum == s } },
            byPriority = TaskPriority.entries.associateWith { p ->
                items.count { it.statusEnum != TaskStatus.DONE && it.statusEnum != TaskStatus.CANCELLED && it.priorityEnum == p }
            }
        )
    }

    private companion object {
        const val TAG = "TaskViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

fun startOfTodayEpochMs(nowMs: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun endOfTodayEpochMs(nowMs: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

fun endOfDayOffsetEpochMs(daysAhead: Int): Long {
    return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, daysAhead)
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}
