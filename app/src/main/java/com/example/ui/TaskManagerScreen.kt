package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewKanban
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.AppThemeMode
import com.example.data.ProjectFolder
import com.example.data.TaskItem
import com.example.data.TaskRepository
import com.example.data.TaskStatus
import com.example.data.UserPreferencesRepository
import com.example.data.UserSettings
import com.example.export.TaskPdfExporter
import com.example.i18n.LanguagePickerDialog
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.notifications.TaskReminderScheduler
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.SageSuccess
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskManagerScreen(
    currentUserId: String?,
    initialPendingTask: PendingTaskDraft? = null,
    onConsumePendingTask: () -> Unit = {},
    onAuthSuccessWithDraft: (PendingTaskDraft) -> Unit = {},
    onExitToWelcome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TaskViewModel = viewModel(
        key = currentUserId ?: "guest",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TaskViewModel(
                    repository = TaskRepository(db),
                    prefsRepository = UserPreferencesRepository(app),
                    currentUserId = currentUserId,
                    scheduleReminder = { id, title, due, start, rem ->
                        TaskReminderScheduler.scheduleReminder(app, id, title, due, start, rem)
                    },
                    cancelReminder = { id ->
                        TaskReminderScheduler.cancelReminder(app, id)
                    }
                )
            }
        }
    )

    LaunchedEffect(currentUserId, initialPendingTask) {
        if (currentUserId != null && initialPendingTask != null) {
            viewModel.commitPendingDraft(initialPendingTask)
            onConsumePendingTask()
        }
    }

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val filteredTasks by viewModel.filteredTasks.collectAsStateWithLifecycle()
    val controls by viewModel.controls.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    val comments by viewModel.selectedTaskComments.collectAsStateWithLifecycle()
    val activities by viewModel.selectedTaskActivities.collectAsStateWithLifecycle()
    val syncBadge by viewModel.syncBadge.collectAsStateWithLifecycle()
    val pomodoro by viewModel.pomodoro.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val accountGateDraft by viewModel.accountGateDraft.collectAsStateWithLifecycle()

    var showCompactDetailSheet by remember { mutableStateOf(false) }
    var showPomodoroSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAppInfoDialog by remember { mutableStateOf(false) }
    var showWidgetsDashboardDialog by remember { mutableStateOf(false) }
    var toolsInitialTab by remember { mutableIntStateOf(0) }
    var sidebarExpandedOnWide by remember { mutableStateOf(true) }
    var isCreatingAccountInDialog by remember { mutableStateOf(false) }
    var accountDialogError by remember { mutableStateOf<String?>(null) }

    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val searchFocusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }
    val isOnline = rememberIsNetworkOnline(context)

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            when (event) {
                is SnackbarEvent.Message -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is SnackbarEvent.TaskDeleted -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = "Restaurer",
                        duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.restoreTask(event.task)
                    }
                }
            }
        }
    }

    val currentUser = Firebase.auth.currentUser
    val allTasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val selectedTask = allTasks.firstOrNull { it.id == controls.selectedTaskId }

    BackHandler(
        enabled = drawerState.isOpen ||
            showCompactDetailSheet ||
            showPomodoroSheet ||
            showNotificationsSheet ||
            showToolsSheet ||
            controls.searchQuery.isNotEmpty() ||
            controls.activeView != WorkspaceView.LIST ||
            currentUserId == null
    ) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            showCompactDetailSheet -> showCompactDetailSheet = false
            showPomodoroSheet -> showPomodoroSheet = false
            showNotificationsSheet -> showNotificationsSheet = false
            showToolsSheet -> showToolsSheet = false
            controls.searchQuery.isNotEmpty() -> viewModel.updateSearchQuery("")
            controls.activeView != WorkspaceView.LIST -> viewModel.selectView(WorkspaceView.LIST)
            currentUserId == null -> onExitToWelcome()
        }
    }

    val activeProjectName = when (controls.selectedProjectId) {
        null -> strings.allTasks
        TaskItem.DEFAULT_PROJECT_ID -> strings.generalProject
        else -> projects.firstOrNull { it.id == controls.selectedProjectId }?.name ?: "Projet"
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    TaskPdfExporter.writeTasksPdf(
                        outputStream = out,
                        tasks = filteredTasks.ifEmpty { allTasks },
                        projects = projects,
                        workspaceTitle = activeProjectName,
                        language = currentLanguage
                    )
                }
                viewModel.emitNotice(strings.exportPdfSuccess)
            } catch (e: Exception) {
                viewModel.emitNotice("Erreur PDF : ${e.localizedMessage ?: "Échec"}")
            }
        }
    }

    val triggerPdfExport: () -> Unit = {
        val exportList = filteredTasks.ifEmpty { allTasks }
        if (exportList.isEmpty()) {
            viewModel.emitNotice(strings.exportPdfEmpty)
        } else {
            pdfExportLauncher.launch("liste_taches.pdf")
        }
    }

    val openToolsTab: (Int) -> Unit = { tab ->
        toolsInitialTab = tab
        showToolsSheet = true
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    keyEvent.isCtrlPressed && keyEvent.key == Key.N -> {
                        viewModel.openNewTaskEditor()
                        true
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.K -> {
                        try {
                            searchFocusRequester.requestFocus()
                        } catch (_: Exception) {
                        }
                        true
                    }
                    keyEvent.isCtrlPressed && keyEvent.key == Key.F -> {
                        showPomodoroSheet = true
                        true
                    }
                    keyEvent.isAltPressed && keyEvent.key == Key.One -> {
                        viewModel.selectView(WorkspaceView.LIST)
                        true
                    }
                    keyEvent.isAltPressed && keyEvent.key == Key.Two -> {
                        viewModel.selectView(WorkspaceView.KANBAN)
                        true
                    }
                    keyEvent.isAltPressed && keyEvent.key == Key.Three -> {
                        viewModel.selectView(WorkspaceView.CALENDAR)
                        true
                    }
                    keyEvent.isAltPressed && keyEvent.key == Key.Four -> {
                        viewModel.selectView(WorkspaceView.ANALYTICS)
                        true
                    }
                    else -> false
                }
            }
    ) {
        val isWideLayout = maxWidth >= 760.dp

        val openTaskSelection: (TaskItem) -> Unit = { task ->
            viewModel.selectTask(task.id)
            if (!isWideLayout) {
                showCompactDetailSheet = true
            }
        }

        val sidebarContent: @Composable (onItemSelected: () -> Unit) -> Unit = { closeDrawer ->
            NotionWorkspaceSidebar(
                isGuest = currentUserId == null,
                email = currentUser?.email,
                controls = controls,
                allTasks = allTasks,
                projects = projects,
                pomodoro = pomodoro,
                userSettings = userSettings,
                isOnline = isOnline,
                syncBadge = syncBadge,
                onSelectView = { v ->
                    viewModel.selectView(v)
                    closeDrawer()
                },
                onSelectProject = { projId ->
                    viewModel.selectProject(projId)
                    if (controls.activeView == WorkspaceView.ANALYTICS) {
                        viewModel.selectView(WorkspaceView.LIST)
                    }
                    closeDrawer()
                },
                onFocusSearch = {
                    closeDrawer()
                    try {
                        searchFocusRequester.requestFocus()
                    } catch (_: Exception) {
                    }
                },
                onOpenPomodoro = {
                    closeDrawer()
                    showPomodoroSheet = true
                },
                onOpenNotifications = {
                    closeDrawer()
                    showNotificationsSheet = true
                },
                onOpenToolsTab = { tab ->
                    closeDrawer()
                    openToolsTab(tab)
                },
                onExportPdf = {
                    closeDrawer()
                    triggerPdfExport()
                },
                onOpenLanguagePicker = {
                    closeDrawer()
                    showLanguageDialog = true
                },
                onOpenAppInfo = {
                    closeDrawer()
                    showAppInfoDialog = true
                },
                onCycleTheme = viewModel::cycleThemeMode,
                onCreateAccount = {
                    closeDrawer()
                    viewModel.requestAccountForCreation()
                },
                onSignOut = {
                    closeDrawer()
                    signOut(credentialManager, scope)
                }
            )
        }

        val mainWorkspaceContent: @Composable (onToggleSidebar: () -> Unit) -> Unit = { onToggleSidebar ->
            val fabInteraction = remember { MutableInteractionSource() }
            val fabIconRotate by animateFloatAsState(
                targetValue = if (editorState.isOpen) 45f else 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "fab_plus_rotate"
            )
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (controls.activeView != WorkspaceView.ANALYTICS) {
                        ExtendedFloatingActionButton(
                            onClick = { viewModel.openNewTaskEditor() },
                            interactionSource = fabInteraction,
                            icon = {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.rotate(fabIconRotate)
                                )
                            },
                            text = { Text(strings.newTask) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .animatedPressScale(fabInteraction)
                                .testTag("fab_new_task")
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideLayout && sidebarExpandedOnWide) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .width(264.dp)
                                .fillMaxHeight()
                        ) {
                            sidebarContent {}
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = if (isWideLayout) 20.dp else 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight()
                        ) {
                            NotionTopBreadcrumbBar(
                                isGuest = currentUserId == null,
                                activeProjectName = activeProjectName,
                                activeView = controls.activeView,
                                displayName = currentUser?.displayName,
                                email = currentUser?.email,
                                photoUrl = currentUser?.photoUrl?.toString(),
                                isOnline = isOnline,
                                syncBadge = syncBadge,
                                userSettings = userSettings,
                                pomodoro = pomodoro,
                                onToggleSidebar = onToggleSidebar,
                                onExportPdf = triggerPdfExport,
                                onOpenNotifications = { showNotificationsSheet = true },
                                onOpenPomodoro = { showPomodoroSheet = true },
                                onCycleTheme = viewModel::cycleThemeMode,
                                onCreateAccount = { viewModel.requestAccountForCreation() },
                                onExitToWelcome = onExitToWelcome,
                                onSignOut = { signOut(credentialManager, scope) }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            WorkspaceMainFeed(
                                activeProjectName = activeProjectName,
                                activeView = controls.activeView,
                                tasksState = tasksState,
                                filteredTasks = filteredTasks,
                                projects = projects,
                                allTags = allTags,
                                controls = controls,
                                metrics = metrics,
                                pomodoro = pomodoro,
                                onTogglePomodoro = { viewModel.togglePomodoroRunning() },
                                isWideLayout = isWideLayout,
                                searchFocusRequester = searchFocusRequester,
                                onSelectView = viewModel::selectView,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectProject = viewModel::selectProject,
                                onSelectTag = viewModel::selectTag,
                                onSelectSort = viewModel::selectSort,
                                onSelectCalendarDay = viewModel::selectCalendarDay,
                                onSelectTask = openTaskSelection,
                                onChangeStatus = viewModel::changeTaskStatus,
                                onToggleComplete = viewModel::toggleTaskDoneQuick,
                                onEditTask = viewModel::openEditTaskEditor,
                                onDeleteTask = viewModel::deleteTask,
                                onQuickCreate = viewModel::quickCreateTask,
                                onOpenNewTask = viewModel::openNewTaskEditor,
                                onClearCompleted = viewModel::clearCompletedTasks,
                                onResetFilters = {
                                    viewModel.updateSearchQuery("")
                                    viewModel.selectFilter(TaskFilter.ALL)
                                    viewModel.selectProject(null)
                                    viewModel.selectTag(null)
                                }
                            )
                        }

                        if (isWideLayout && controls.activeView != WorkspaceView.ANALYTICS) {
                            TaskDetailPane(
                                selectedTask = selectedTask,
                                projects = projects,
                                comments = comments,
                                activities = activities,
                                metrics = metrics,
                                onChangeStatus = viewModel::changeTaskStatus,
                                onToggleSubtask = viewModel::toggleTaskSubtask,
                                onAddSubtask = viewModel::addSubtaskDirect,
                                onPostComment = viewModel::postComment,
                                onStartFocus = { task ->
                                    viewModel.linkPomodoroTask(task.id)
                                    showPomodoroSheet = true
                                },
                                onEdit = viewModel::openEditTaskEditor,
                                onDelete = viewModel::deleteTask,
                                onNewTask = viewModel::openNewTaskEditor,
                                modifier = Modifier
                                    .weight(0.85f)
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isWideLayout) {
            mainWorkspaceContent {
                sidebarExpandedOnWide = !sidebarExpandedOnWide
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.width(292.dp)
                    ) {
                        sidebarContent {
                            scope.launch { drawerState.close() }
                        }
                    }
                }
            ) {
                mainWorkspaceContent {
                    scope.launch { drawerState.open() }
                }
            }
        }
    }

    if (showCompactDetailSheet && selectedTask != null) {
        TaskDetailBottomSheet(
            task = selectedTask,
            projects = projects,
            comments = comments,
            activities = activities,
            onChangeStatus = { newStatus -> viewModel.changeTaskStatus(selectedTask, newStatus) },
            onToggleSubtask = { subId -> viewModel.toggleTaskSubtask(selectedTask, subId) },
            onAddSubtask = { subTitle -> viewModel.addSubtaskDirect(selectedTask, subTitle) },
            onPostComment = { text -> viewModel.postComment(selectedTask.id, text) },
            onStartFocus = {
                viewModel.linkPomodoroTask(selectedTask.id)
                showCompactDetailSheet = false
                showPomodoroSheet = true
            },
            onEdit = {
                showCompactDetailSheet = false
                viewModel.openEditTaskEditor(selectedTask)
            },
            onDelete = {
                showCompactDetailSheet = false
                viewModel.deleteTask(selectedTask)
            },
            onDismiss = { showCompactDetailSheet = false }
        )
    }

    if (editorState.isOpen) {
        TaskEditorBottomSheet(
            editorState = editorState,
            projects = projects,
            templates = templates,
            onLoadTemplate = viewModel::openEditorFromTemplate,
            onTitleChange = viewModel::updateEditorTitle,
            onDescriptionChange = viewModel::updateEditorDescription,
            onStatusChange = viewModel::updateEditorStatus,
            onPriorityChange = viewModel::updateEditorPriority,
            onProjectChange = viewModel::updateEditorProject,
            onAddTag = viewModel::addEditorTag,
            onRemoveTag = viewModel::removeEditorTag,
            onAddSubtask = viewModel::addEditorSubtask,
            onRemoveSubtask = viewModel::removeEditorSubtask,
            onAddAttachment = viewModel::addEditorAttachment,
            onRemoveAttachment = viewModel::removeEditorAttachment,
            onAddAssignee = viewModel::addEditorAssignee,
            onRemoveAssignee = viewModel::removeEditorAssignee,
            onDueDateChange = viewModel::updateEditorDueDate,
            onStartTimeChange = viewModel::updateEditorStartTime,
            onEndTimeChange = viewModel::updateEditorEndTime,
            onReminderChange = viewModel::updateEditorReminder,
            onRecurrenceChange = viewModel::updateEditorRecurrence,
            onGitUrlChange = viewModel::updateEditorGitUrl,
            onEstimatedMinutesChange = viewModel::updateEditorMinutes,
            onSaveAsTemplate = viewModel::saveCurrentEditorAsTemplate,
            onSave = viewModel::saveEditorTask,
            onDismiss = viewModel::closeEditor
        )
    }

    if (showPomodoroSheet) {
        PomodoroBottomSheet(
            pomodoro = pomodoro,
            tasks = allTasks,
            onToggleRun = viewModel::togglePomodoroRunning,
            onReset = viewModel::resetPomodoro,
            onSelectPhase = viewModel::selectPomodoroPhase,
            onSelectTask = viewModel::linkPomodoroTask,
            onDismiss = { showPomodoroSheet = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationAlarmBottomSheet(
            userSettings = userSettings,
            onSaveNotificationSettings = viewModel::saveNotificationSettings,
            onTestAlarmFeedback = viewModel::emitNotice,
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = currentLanguage,
            onSelectLanguage = viewModel::setLanguage,
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showToolsSheet) {
        ToolsAndSettingsBottomSheet(
            projects = projects,
            templates = templates,
            tasksForExport = filteredTasks.ifEmpty { allTasks },
            activeWorkspaceName = activeProjectName,
            userSettings = userSettings,
            userEmail = currentUser?.email,
            initialTab = toolsInitialTab,
            onCreateProject = viewModel::createProject,
            onUpdateCollaborators = viewModel::updateProjectCollaborators,
            onDeleteProject = viewModel::deleteProject,
            onApplyTemplate = { tpl ->
                viewModel.applyTemplate(tpl)
                showToolsSheet = false
            },
            onOpenEditorFromTemplate = { tpl ->
                showToolsSheet = false
                viewModel.openEditorFromTemplate(tpl)
            },
            onCreateCustomTemplate = viewModel::createCustomTemplate,
            onCreateStarterTemplates = viewModel::createStarterTemplates,
            onDeleteTemplate = viewModel::deleteTemplate,
            onBuildJsonExport = viewModel::buildJsonExport,
            onBuildCsvExport = viewModel::buildCsvExport,
            onImportRaw = viewModel::importFromRaw,
            onSaveWebhook = viewModel::saveWebhookConfig,
            onTestWebhook = viewModel::testWebhook,
            onExportNotice = viewModel::emitNotice,
            onDismiss = { showToolsSheet = false }
        )
    }

    if (showAppInfoDialog) {
        AlertDialog(
            onDismissRequest = { showAppInfoDialog = false },
            icon = { Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Informations de l'application") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gestionnaire de Tâches v2.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Application professionnelle de gestion de tâches, d'agenda et de productivité avec support cloud Firestore, mode hors-ligne, mémos vocaux et export PDF.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            showAppInfoDialog = false
                            showWidgetsDashboardDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ouvrir le Tableau Widgets & Agenda")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppInfoDialog = false }) {
                    Text("Fermer")
                }
            }
        )
    }

    if (showWidgetsDashboardDialog) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showWidgetsDashboardDialog = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(16.dp)
            ) {
                WidgetsDashboardView(
                    tasks = allTasks,
                    metrics = metrics,
                    pomodoro = pomodoro,
                    onTogglePomodoro = { viewModel.togglePomodoroRunning() },
                    onOpenNewTask = {
                        showWidgetsDashboardDialog = false
                        viewModel.openNewTaskEditor()
                    },
                    onSelectTask = { task ->
                        showWidgetsDashboardDialog = false
                        viewModel.selectTask(task.id)
                    }
                )
            }
        }
    }

    accountGateDraft?.let { pendingDraft ->
        AlertDialog(
            onDismissRequest = {
                if (!isCreatingAccountInDialog) {
                    accountDialogError = null
                    viewModel.dismissAccountGate()
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.account_required_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.account_required_message),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!accountDialogError.isNullOrBlank()) {
                        Text(
                            text = accountDialogError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        accountDialogError = null
                        isCreatingAccountInDialog = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isCreatingAccountInDialog = false
                                viewModel.dismissAccountGate()
                                viewModel.closeEditor()
                                onAuthSuccessWithDraft(pendingDraft)
                            },
                            onAuthError = { msg ->
                                isCreatingAccountInDialog = false
                                accountDialogError = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isCreatingAccountInDialog = false
                            }
                        )
                    },
                    enabled = !isCreatingAccountInDialog,
                    modifier = Modifier.testTag("gate_create_account_button")
                ) {
                    if (isCreatingAccountInDialog) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.action_create_account))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        accountDialogError = null
                        viewModel.dismissAccountGate()
                    },
                    enabled = !isCreatingAccountInDialog
                ) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun NotionWorkspaceSidebar(
    isGuest: Boolean,
    email: String?,
    controls: TaskScreenControls,
    allTasks: List<TaskItem>,
    projects: List<ProjectFolder>,
    pomodoro: PomodoroState,
    userSettings: UserSettings,
    isOnline: Boolean,
    syncBadge: SyncBadgeState,
    onSelectView: (WorkspaceView) -> Unit,
    onSelectProject: (String?) -> Unit,
    onFocusSearch: () -> Unit,
    onOpenPomodoro: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenToolsTab: (Int) -> Unit,
    onExportPdf: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onCycleTheme: () -> Unit,
    onCreateAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val itemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
        unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Workspace Switcher Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.appTitle.firstOrNull()?.uppercase() ?: "G",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.workspaceName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isGuest -> strings.guestMode
                        !isOnline || syncBadge.isFromCache -> strings.offlineLabel
                        else -> email ?: strings.onlineLabel
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Quick Search bar trigger
        val quickSearchInt = remember { MutableInteractionSource() }
        Surface(
            onClick = onFocusSearch,
            interactionSource = quickSearchInt,
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .animatedPressScale(quickSearchInt)
                .padding(vertical = 2.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Ctrl+K",
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "VUES",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )

        WorkspaceView.entries.forEach { view ->
            NavigationDrawerItem(
                label = { Text(view.localizedLabel(strings), style = MaterialTheme.typography.labelLarge) },
                selected = controls.activeView == view,
                onClick = { onSelectView(view) },
                icon = {
                    Icon(
                        imageVector = workspaceViewIcon(view),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                badge = if (view == WorkspaceView.LIST) {
                    { Text("${allTasks.size}", style = MonoMetricStyle) }
                } else null,
                colors = itemColors,
                modifier = Modifier.height(48.dp)
            )
        }

        NavigationDrawerItem(
            label = { Text("Infos de l'application", style = MaterialTheme.typography.labelLarge) },
            selected = false,
            onClick = onOpenAppInfo,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            colors = itemColors,
            modifier = Modifier.height(48.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PAGES & PROJETS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        NavigationDrawerItem(
            label = { Text(strings.allTasks, style = MaterialTheme.typography.bodyMedium) },
            selected = controls.selectedProjectId == null && controls.activeView != WorkspaceView.ANALYTICS,
            onClick = { onSelectProject(null) },
            icon = { Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp)) },
            badge = { Text("${allTasks.size}", style = MonoMetricStyle) },
            colors = itemColors,
            modifier = Modifier.height(48.dp)
        )

        NavigationDrawerItem(
            label = { Text(strings.generalProject, style = MaterialTheme.typography.bodyMedium) },
            selected = controls.selectedProjectId == TaskItem.DEFAULT_PROJECT_ID,
            onClick = { onSelectProject(TaskItem.DEFAULT_PROJECT_ID) },
            icon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp)) },
            badge = {
                Text(
                    "${allTasks.count { it.projectId == TaskItem.DEFAULT_PROJECT_ID }}",
                    style = MonoMetricStyle
                )
            },
            colors = itemColors,
            modifier = Modifier.height(48.dp)
        )

        projects.forEach { proj ->
            NavigationDrawerItem(
                label = {
                    Text(
                        proj.name,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                selected = controls.selectedProjectId == proj.id,
                onClick = { onSelectProject(proj.id) },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(parseHexColorSafe(proj.colorHex))
                    )
                },
                badge = {
                    Text(
                        "${allTasks.count { it.projectId == proj.id }}",
                        style = MonoMetricStyle
                    )
                },
                colors = itemColors,
                modifier = Modifier.height(48.dp)
            )
        }

        NavigationDrawerItem(
            label = { Text("Gérer les projets", style = MaterialTheme.typography.bodyMedium) },
            selected = false,
            onClick = { onOpenToolsTab(1) },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = itemColors,
            modifier = Modifier.height(48.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "OUTILS & PARAMÈTRES",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )

        NavigationDrawerItem(
            label = { Text(strings.notificationsAlarm, style = MaterialTheme.typography.bodyMedium) },
            selected = false,
            onClick = onOpenNotifications,
            icon = { Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp)) },
            badge = {
                Text(
                    if (userSettings.alarmModeEnabled) "Alarme" else "Std",
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            colors = itemColors,
            modifier = Modifier.height(48.dp).testTag("sidebar_alarm_item")
        )

        NavigationDrawerItem(
            label = { Text(strings.focusPomodoro, style = MaterialTheme.typography.bodyMedium) },
            selected = false,
            onClick = onOpenPomodoro,
            icon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) },
            badge = if (pomodoro.isRunning) {
                {
                    val m = pomodoro.remainingSeconds / 60
                    val s = pomodoro.remainingSeconds % 60
                    Text("%02d:%02d".format(m, s), style = MonoMetricStyle, color = MaterialTheme.colorScheme.primary)
                }
            } else null,
            colors = itemColors,
            modifier = Modifier.height(48.dp)
        )

        NavigationDrawerItem(
            label = { Text(strings.templatesLabel, style = MaterialTheme.typography.bodyMedium) },
            selected = false,
            onClick = { onOpenToolsTab(0) },
            icon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = itemColors,
            modifier = Modifier.height(48.dp)
        )

        NavigationDrawerItem(
            label = { Text(strings.exportPdf, style = MaterialTheme.typography.bodyMedium) },
            selected = false,
            onClick = onExportPdf,
            icon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp)) },
            badge = { Text("PDF", style = MonoMetricStyle, color = MaterialTheme.colorScheme.primary) },
            colors = itemColors,
            modifier = Modifier.height(48.dp).testTag("sidebar_export_pdf_item")
        )

        NavigationDrawerItem(
            label = { Text("Import / Export & API", style = MaterialTheme.typography.bodyMedium) },
            selected = false,
            onClick = { onOpenToolsTab(2) },
            icon = { Icon(Icons.Rounded.Api, contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = itemColors,
            modifier = Modifier.height(48.dp)
        )

        NavigationDrawerItem(
            label = { Text("${strings.languageLabel} : ${lang.nativeName}", style = MaterialTheme.typography.bodyMedium) },
            selected = false,
            onClick = onOpenLanguagePicker,
            icon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp)) },
            badge = { Text(lang.badge, style = MonoMetricStyle, color = MaterialTheme.colorScheme.primary) },
            colors = itemColors,
            modifier = Modifier.height(48.dp).testTag("sidebar_language_item")
        )

        NavigationDrawerItem(
            label = { Text("${strings.themeLabel} : ${userSettings.themeMode.labelFr}", style = MaterialTheme.typography.bodyMedium) },
            selected = false,
            onClick = onCycleTheme,
            icon = {
                Icon(
                    imageVector = when (userSettings.themeMode) {
                        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                        AppThemeMode.DARK -> Icons.Rounded.DarkMode
                        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            colors = itemColors,
            modifier = Modifier.height(48.dp)
        )

        if (isGuest) {
            NavigationDrawerItem(
                label = { Text(strings.createAccount, style = MaterialTheme.typography.labelLarge) },
                selected = false,
                onClick = onCreateAccount,
                icon = {
                    Icon(
                        Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = itemColors,
                modifier = Modifier.height(48.dp)
            )
        } else {
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.action_sign_out), style = MaterialTheme.typography.bodyMedium) },
                selected = false,
                onClick = onSignOut,
                icon = {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = itemColors,
                modifier = Modifier.height(48.dp)
            )
        }
    }
}

@Composable
private fun NotionTopBreadcrumbBar(
    isGuest: Boolean,
    activeProjectName: String,
    activeView: WorkspaceView,
    displayName: String?,
    email: String?,
    photoUrl: String?,
    isOnline: Boolean,
    syncBadge: SyncBadgeState,
    userSettings: UserSettings,
    pomodoro: PomodoroState,
    onToggleSidebar: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPomodoro: () -> Unit,
    onCycleTheme: () -> Unit,
    onCreateAccount: () -> Unit,
    onExitToWelcome: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    val firstName = if (isGuest) "Visiteur" else displayName?.trim()?.substringBefore(" ")?.takeIf { it.isNotEmpty() } ?: "Expert"

    val syncLabel: String
    val syncColor: androidx.compose.ui.graphics.Color
    val syncIcon: androidx.compose.ui.graphics.vector.ImageVector
    when {
        isGuest -> {
            syncLabel = strings.guestMode
            syncColor = MaterialTheme.colorScheme.secondary
            syncIcon = Icons.Rounded.PersonOutline
        }
        !isOnline || syncBadge.isFromCache -> {
            syncLabel = strings.offlineLabel
            syncColor = MaterialTheme.colorScheme.tertiary
            syncIcon = Icons.Rounded.CloudOff
        }
        syncBadge.hasPendingWrites -> {
            syncLabel = strings.syncingLabel
            syncColor = MaterialTheme.colorScheme.primary
            syncIcon = Icons.Rounded.CloudSync
        }
        else -> {
            syncLabel = strings.onlineLabel
            syncColor = SageSuccess
            syncIcon = Icons.Rounded.CloudDone
        }
    }

    val themeIcon = when (userSettings.themeMode) {
        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
        AppThemeMode.DARK -> Icons.Rounded.DarkMode
        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
    }

    // Corresponding micro-animations for header action buttons
    val pulseTransition = rememberInfiniteTransition(label = "header_pulse")
    val bellTilt by pulseTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarm_bell_tilt"
    )
    val timerPulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pomodoro_pulse"
    )
    val themeRotation by animateFloatAsState(
        targetValue = when (userSettings.themeMode) {
            AppThemeMode.LIGHT -> 0f
            AppThemeMode.DARK -> 180f
            AppThemeMode.SYSTEM -> 90f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "theme_icon_spin"
    )

    val menuBtnInt = remember { MutableInteractionSource() }
    val pdfBtnInt = remember { MutableInteractionSource() }
    val notifBtnInt = remember { MutableInteractionSource() }
    val pomoBtnInt = remember { MutableInteractionSource() }
    val themeBtnInt = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleSidebar,
                interactionSource = menuBtnInt,
                modifier = Modifier
                    .animatedPressScale(menuBtnInt)
                    .testTag("sidebar_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Menu espace de travail",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$activeProjectName / ${activeView.localizedLabel(strings)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = syncIcon,
                        contentDescription = syncLabel,
                        tint = syncColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = syncLabel,
                        style = MonoMetricStyle,
                        color = syncColor
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onExportPdf,
                interactionSource = pdfBtnInt,
                modifier = Modifier
                    .animatedPressScale(pdfBtnInt)
                    .testTag("header_export_pdf_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = strings.exportPdf,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onOpenNotifications,
                interactionSource = notifBtnInt,
                modifier = Modifier
                    .animatedPressScale(notifBtnInt)
                    .testTag("notifications_header_button")
            ) {
                Icon(
                    imageVector = if (userSettings.alarmModeEnabled) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Outlined.Notifications
                    },
                    contentDescription = strings.notificationsAlarm,
                    tint = if (userSettings.alarmModeEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = if (userSettings.alarmModeEnabled) Modifier.rotate(bellTilt) else Modifier
                )
            }

            IconButton(
                onClick = onOpenPomodoro,
                interactionSource = pomoBtnInt,
                modifier = Modifier
                    .animatedPressScale(pomoBtnInt)
                    .testTag("pomodoro_header_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = strings.focusPomodoro,
                    tint = if (pomodoro.isRunning) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = if (pomodoro.isRunning) Modifier.scale(timerPulse) else Modifier
                )
            }

            IconButton(
                onClick = onCycleTheme,
                interactionSource = themeBtnInt,
                modifier = Modifier
                    .animatedPressScale(themeBtnInt)
                    .testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = themeIcon,
                    contentDescription = "${strings.themeLabel} (${userSettings.themeMode.labelFr})",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(themeRotation)
                )
            }

            Box {
                Surface(
                    onClick = { menuExpanded = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("user_profile_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!isGuest && !photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = stringResource(R.string.cd_user_avatar),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else if (isGuest) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = stringResource(R.string.action_create_account),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = firstName.first().uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (isGuest) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_create_account)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onCreateAccount()
                            },
                            modifier = Modifier.testTag("menu_create_account")
                        )
                        DropdownMenuItem(
                            text = { Text("Retour à l'accueil") },
                            onClick = {
                                menuExpanded = false
                                onExitToWelcome()
                            }
                        )
                    } else {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Text(
                                text = displayName ?: "Compte Google",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_sign_out)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSignOut()
                            },
                            modifier = Modifier.testTag("sign_out_menu_item")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceMainFeed(
    activeProjectName: String,
    activeView: WorkspaceView,
    tasksState: UiState<List<TaskItem>>,
    filteredTasks: List<TaskItem>,
    projects: List<ProjectFolder>,
    allTags: List<String>,
    controls: TaskScreenControls,
    metrics: TaskDashboardMetrics,
    pomodoro: PomodoroState,
    onTogglePomodoro: () -> Unit,
    isWideLayout: Boolean,
    searchFocusRequester: FocusRequester,
    onSelectView: (WorkspaceView) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (TaskFilter) -> Unit,
    onSelectProject: (String?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onSelectSort: (TaskSort) -> Unit,
    onSelectCalendarDay: (Long) -> Unit,
    onSelectTask: (TaskItem) -> Unit,
    onChangeStatus: (TaskItem, TaskStatus) -> Unit,
    onToggleComplete: (TaskItem) -> Unit,
    onEditTask: (TaskItem) -> Unit,
    onDeleteTask: (TaskItem) -> Unit,
    onQuickCreate: (String, Long?) -> Unit,
    onOpenNewTask: () -> Unit,
    onClearCompleted: () -> Unit,
    onResetFilters: () -> Unit
) {
    when (tasksState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Synchronisation de vos pages…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is UiState.Error -> {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Erreur de synchronisation",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = tasksState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        is UiState.Success -> {
            if (activeView == WorkspaceView.ANALYTICS) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NotionPageHeaderBlock(
                        title = "Analytique de l'espace",
                        subtitle = "${metrics.completedCount}/${metrics.totalCount} terminées • ${formatDurationFr(metrics.remainingMinutes)} restantes",
                        activeView = activeView,
                        onSelectView = onSelectView
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    ) {
                        AnalyticsWorkspace(
                            metrics = metrics,
                            onClearCompleted = onClearCompleted
                        )
                    }
                }
            } else {
                var sortMenuExpanded by remember { mutableStateOf(false) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    item(key = "notion_page_header") {
                        NotionPageHeaderBlock(
                            title = activeProjectName,
                            subtitle = "${filteredTasks.size} tâche(s) affichée(s) • ${metrics.activeCount} active(s)",
                            activeView = activeView,
                            onSelectView = onSelectView
                        )
                    }

                    if (activeView == WorkspaceView.LIST) {
                        item(key = "hero_card") {
                            DailyProgressHeroCard(metrics = metrics)
                        }
                        item(key = "quick_add_bar") {
                            QuickAddTaskBar(onQuickAdd = onQuickCreate)
                        }
                    }

                    item(key = "search_and_sort") {
                        val strings = LocalAppStrings.current
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = controls.searchQuery,
                                onValueChange = onSearchChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(searchFocusRequester)
                                    .testTag("search_tasks_input"),
                                placeholder = {
                                    Text(
                                        text = strings.searchPlaceholder,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    if (controls.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchChange("") }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.cd_clear_search)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                )
                            )

                            Box {
                                Surface(
                                    onClick = { sortMenuExpanded = true },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("sort_menu_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = "Trier",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = controls.sort.labelFr,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    TaskSort.entries.forEach { sortOption ->
                                        DropdownMenuItem(
                                            text = { Text("Trier : ${sortOption.labelFr}") },
                                            onClick = {
                                                onSelectSort(sortOption)
                                                sortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tag filter strip (only when tags exist)
                    if (allTags.isNotEmpty()) {
                        item(key = "tag_chips") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(allTags, key = { it }) { tag ->
                                    FilterChip(
                                        selected = controls.selectedTag == tag,
                                        onClick = { onSelectTag(tag) },
                                        label = { Text("#$tag", style = MonoMetricStyle) }
                                    )
                                }
                            }
                        }
                    }

                    // Status filter chips
                    item(key = "filter_chips") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(TaskFilter.entries) { filterOption ->
                                val selected = controls.filter == filterOption
                                val chipInt = remember { MutableInteractionSource() }
                                FilterChip(
                                    selected = selected,
                                    interactionSource = chipInt,
                                    onClick = { onSelectFilter(filterOption) },
                                    label = { Text(filterOption.labelFr) },
                                    modifier = Modifier
                                        .scale(rememberSelectionBounceScale(selected))
                                        .animatedPressScale(chipInt)
                                        .testTag("filter_chip_${filterOption.name}")
                                )
                            }
                        }
                    }

                    when (activeView) {
                        WorkspaceView.KANBAN -> {
                            item(key = "kanban_board") {
                                KanbanBoardView(
                                    tasks = filteredTasks,
                                    selectedTaskId = controls.selectedTaskId,
                                    onSelectTask = onSelectTask,
                                    onMoveStatus = onChangeStatus
                                )
                            }
                        }

                        WorkspaceView.CALENDAR -> {
                            item(key = "calendar_view") {
                                CalendarScheduleView(
                                    tasks = filteredTasks,
                                    selectedDayStartMs = controls.selectedCalendarDayMs,
                                    onSelectDay = onSelectCalendarDay,
                                    onSelectTask = onSelectTask
                                )
                            }
                        }

                        WorkspaceView.LIST -> {
                            if (filteredTasks.isEmpty()) {
                                item(key = "empty_state") {
                                    EmptyTasksView(
                                        hasSearchOrFilter = controls.searchQuery.isNotBlank() ||
                                            controls.filter != TaskFilter.ALL ||
                                            controls.selectedProjectId != null ||
                                            controls.selectedTag != null,
                                        onCreateTask = onOpenNewTask,
                                        onResetFilters = onResetFilters
                                    )
                                }
                            } else {
                                items(
                                    items = filteredTasks,
                                    key = { it.id }
                                ) { task ->
                                    val projectName = if (task.projectId == TaskItem.DEFAULT_PROJECT_ID) {
                                        null
                                    } else {
                                        projects.firstOrNull { it.id == task.projectId }?.name
                                    }
                                    TaskCard(
                                        task = task,
                                        projectName = projectName,
                                        isSelected = isWideLayout && controls.selectedTaskId == task.id,
                                        onSelect = { onSelectTask(task) },
                                        onToggleComplete = { onToggleComplete(task) },
                                        onEdit = { onEditTask(task) },
                                        onDelete = { onDeleteTask(task) },
                                        modifier = Modifier.animateItem()
                                    )
                                }

                                // Inline "+ Nouvelle tâche" database row at bottom
                                item(key = "notion_inline_new_row") {
                                    val strings = LocalAppStrings.current
                                    val inlineAddInt = remember { MutableInteractionSource() }
                                    Surface(
                                        onClick = onOpenNewTask,
                                        interactionSource = inlineAddInt,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = MaterialTheme.shapes.medium,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .animatedPressScale(inlineAddInt)
                                            .testTag("notion_inline_add_row")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = strings.newDatabasePage,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        WorkspaceView.ANALYTICS -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun NotionPageHeaderBlock(
    title: String,
    subtitle: String,
    activeView: WorkspaceView,
    onSelectView: (WorkspaceView) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MonoMetricStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Inline database view switcher tabs with selection bounce & press scale
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(WorkspaceView.entries) { view ->
                val selected = activeView == view
                val tabInt = remember { MutableInteractionSource() }
                Surface(
                    onClick = { onSelectView(view) },
                    interactionSource = tabInt,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .scale(rememberSelectionBounceScale(selected))
                        .animatedPressScale(tabInt)
                        .testTag("view_tab_${view.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = workspaceViewIcon(view),
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = view.localizedLabel(strings),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun rememberIsNetworkOnline(context: Context): Boolean {
    val connectivityManager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    var isOnline by remember {
        mutableStateOf(
            connectivityManager?.let { cm ->
                val active = cm.activeNetwork ?: return@let false
                val caps = cm.getNetworkCapabilities(active) ?: return@let false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } ?: true
        )
    }

    DisposableEffect(connectivityManager) {
        if (connectivityManager == null) {
            return@DisposableEffect onDispose {}
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isOnline = true
            }

            override fun onLost(network: Network) {
                val active = connectivityManager.activeNetwork
                val caps = active?.let { connectivityManager.getNetworkCapabilities(it) }
                isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }
        }
        try {
            connectivityManager.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                connectivityManager.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }
    return isOnline
}

private fun workspaceViewIcon(view: WorkspaceView) = when (view) {
    WorkspaceView.LIST -> Icons.AutoMirrored.Rounded.FormatListBulleted
    WorkspaceView.KANBAN -> Icons.Rounded.ViewKanban
    WorkspaceView.CALENDAR -> Icons.Rounded.CalendarMonth
    WorkspaceView.ANALYTICS -> Icons.Rounded.Analytics
}
