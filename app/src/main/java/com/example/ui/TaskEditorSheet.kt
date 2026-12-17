package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ProjectFolder
import com.example.data.RecurrenceRule
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.TaskTemplate
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.MonoCodeStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorBottomSheet(
    editorState: TaskEditorState,
    projects: List<ProjectFolder>,
    templates: List<TaskTemplate>,
    onLoadTemplate: (TaskTemplate) -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onStatusChange: (TaskStatus) -> Unit,
    onPriorityChange: (TaskPriority) -> Unit,
    onProjectChange: (String) -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onAddSubtask: (String) -> Unit,
    onRemoveSubtask: (String) -> Unit,
    onAddAttachment: (String, String) -> Unit,
    onRemoveAttachment: (com.example.data.TaskAttachment) -> Unit,
    onAddAssignee: (String) -> Unit,
    onRemoveAssignee: (String) -> Unit,
    onDueDateChange: (Long?) -> Unit,
    onStartTimeChange: (Long?) -> Unit,
    onEndTimeChange: (Long?) -> Unit,
    onReminderChange: (Long?) -> Unit,
    onRecurrenceChange: (RecurrenceRule) -> Unit,
    onGitUrlChange: (String) -> Unit,
    onEstimatedMinutesChange: (Long) -> Unit,
    onSaveAsTemplate: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showMarkdownPreview by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var pickingStartTime by remember { mutableStateOf<Boolean?>(null) }
    var showTemplateDialog by remember { mutableStateOf(false) }

    var tagDraft by remember { mutableStateOf("") }
    var subtaskDraft by remember { mutableStateOf("") }
    var assigneeDraft by remember { mutableStateOf("") }

    val saveInteraction = remember { MutableInteractionSource() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            onAddAttachment("Preuve_photo_$timestamp.jpg", "content://camera_capture/$timestamp")
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            } ?: uri.lastPathSegment ?: "Document"
            onAddAttachment(fileName, uri.toString())
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editorState.editingTaskId == null) strings.newTask else strings.editTask,
                    style = MaterialTheme.typography.headlineSmall
                )
                Row {
                    if (editorState.title.isNotBlank()) {
                        IconButton(onClick = { showTemplateDialog = true }) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = strings.saveAsTemplate)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                    }
                }
            }

            if (editorState.editingTaskId == null && templates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.useTemplate, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(templates, key = { it.id }) { tpl ->
                            val chipInteraction = remember { MutableInteractionSource() }
                            AssistChip(
                                onClick = { onLoadTemplate(tpl) },
                                interactionSource = chipInteraction,
                                leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(tpl.name) },
                                modifier = Modifier.animatedPressScale(chipInteraction)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = editorState.title,
                onValueChange = onTitleChange,
                label = { Text(strings.titleLabel) },
                placeholder = { Text(strings.simpleTitleExample) },
                singleLine = true,
                isError = editorState.validationError != null && editorState.title.isBlank(),
                supportingText = {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(editorState.validationError ?: "")
                        Text("${editorState.title.length}/140")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            // Description with optional Markdown preview
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.descriptionLabel, style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { showMarkdownPreview = !showMarkdownPreview }) {
                        Text(if (showMarkdownPreview) "Éditer" else "Aperçu")
                    }
                }
                if (showMarkdownPreview) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(12.dp)) {
                            if (editorState.description.isBlank()) {
                                Text("Aperçu vide", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                MarkdownText(editorState.description)
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = editorState.description,
                        onValueChange = onDescriptionChange,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        placeholder = { Text(strings.simpleDescriptionExample) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_description_input")
                    )
                }
            }

            // Status & Priority with selection bounce animation
            Text("Statut", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskStatus.entries.forEach { st ->
                    val selected = editorState.status == st
                    val interaction = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = selected,
                        onClick = { onStatusChange(st) },
                        interactionSource = interaction,
                        label = { Text(strings.statusLabel(st, lang)) },
                        modifier = Modifier
                            .scale(rememberSelectionBounceScale(selected))
                            .animatedPressScale(interaction)
                    )
                }
            }

            Text("Priorité", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { pr ->
                    val selected = editorState.priority == pr
                    val interaction = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = selected,
                        onClick = { onPriorityChange(pr) },
                        interactionSource = interaction,
                        label = { Text(strings.priorityLabel(pr, lang)) },
                        modifier = Modifier
                            .scale(rememberSelectionBounceScale(selected))
                            .animatedPressScale(interaction)
                    )
                }
            }

            // Project Selector
            Text("Projet / Dossier", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val generalSelected = editorState.projectId == TaskItem.DEFAULT_PROJECT_ID
                val generalInt = remember { MutableInteractionSource() }
                FilterChip(
                    selected = generalSelected,
                    onClick = { onProjectChange(TaskItem.DEFAULT_PROJECT_ID) },
                    interactionSource = generalInt,
                    label = { Text(strings.generalProject) },
                    modifier = Modifier
                        .scale(rememberSelectionBounceScale(generalSelected))
                        .animatedPressScale(generalInt)
                )
                projects.forEach { proj ->
                    val selected = editorState.projectId == proj.id
                    val projInt = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = selected,
                        onClick = { onProjectChange(proj.id) },
                        interactionSource = projInt,
                        label = { Text(proj.name) },
                        modifier = Modifier
                            .scale(rememberSelectionBounceScale(selected))
                            .animatedPressScale(projInt)
                    )
                }
            }

            // Tags
            Text("Étiquettes (#tags)", style = MaterialTheme.typography.titleSmall)
            if (editorState.tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    editorState.tags.forEach { tag ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveTag(tag) },
                            label = { Text("#$tag") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tagDraft,
                    onValueChange = { tagDraft = it.take(30) },
                    placeholder = { Text("Ex. : urgent, maison, travail") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (tagDraft.isNotBlank()) {
                        onAddTag(tagDraft)
                        tagDraft = ""
                    }
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Ajouter tag")
                }
            }

            // Subtasks
            Text("Sous-tâches (Checklist)", style = MaterialTheme.typography.titleSmall)
            editorState.subtasks.forEach { sub ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("• ${sub.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onRemoveSubtask(sub.id) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Retirer", modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subtaskDraft,
                    onValueChange = { subtaskDraft = it.take(120) },
                    placeholder = { Text("Ex. : Étape 1 à vérifier…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (subtaskDraft.isNotBlank()) {
                        onAddSubtask(subtaskDraft)
                        subtaskDraft = ""
                    }
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Ajouter sous-tâche")
                }
            }

            // Due Date, Start/End Time & Reminder
            val formattedDate = editorState.dueDateEpochMs?.let {
                SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(it))
            } ?: "Aucune"
            Text("Date, heures & alarme ($formattedDate)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = editorState.dueDateEpochMs == null, onClick = { onDueDateChange(null) }, label = { Text("Sans date") })
                FilterChip(selected = false, onClick = { onDueDateChange(endOfTodayEpochMs()) }, label = { Text("Aujourd'hui") })
                FilterChip(selected = false, onClick = { onDueDateChange(endOfDayOffsetEpochMs(1)) }, label = { Text("Demain") })
                FilterChip(
                    selected = false,
                    onClick = { showDatePicker = true },
                    leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.viewCalendar) }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { pickingStartTime = true },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(editorState.startTimeMinutes?.let { "Début : ${formatMinutesOfDay(it)}" } ?: "Heure début")
                }
                OutlinedButton(
                    onClick = { pickingStartTime = false },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(editorState.endTimeMinutes?.let { "Fin : ${formatMinutesOfDay(it)}" } ?: "Heure fin")
                }
            }

            Text("Alarme / Rappel avant échéance", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = listOf(null to "Aucun", 0L to "À l'heure", 5L to "5 min", 15L to "15 min", 60L to "1 heure", 1440L to "1 jour")
                options.forEach { (mins, label) ->
                    val selected = editorState.reminderMinutesBefore == mins
                    val remInt = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = selected,
                        interactionSource = remInt,
                        onClick = {
                            if (mins != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            onReminderChange(mins)
                        },
                        label = { Text(label) },
                        modifier = Modifier
                            .scale(rememberSelectionBounceScale(selected))
                            .animatedPressScale(remInt)
                    )
                }
            }

            // Recurrence
            Text("Récurrence", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RecurrenceRule.entries.forEach { rule ->
                    val selected = editorState.recurrence == rule
                    val recInt = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = selected,
                        interactionSource = recInt,
                        onClick = { onRecurrenceChange(rule) },
                        label = { Text(strings.recurrenceLabel(rule, lang)) },
                        modifier = Modifier
                            .scale(rememberSelectionBounceScale(selected))
                            .animatedPressScale(recInt)
                    )
                }
            }

            // Camera Photo, Audio Voice Memo & GPS Location permissions & quick actions
            Text("Permissions & Preuves (Caméra, Micro, GPS)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) {
                            cameraLauncher.launch()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Preuve photo")
                }

                OutlinedButton(
                    onClick = {
                        val hasAudio = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasAudio) {
                            onAddAttachment("Memo_vocal_${System.currentTimeMillis()}.3gp", "content://audio_memo/recorded")
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mémo vocal")
                }

                OutlinedButton(
                    onClick = {
                        val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (hasLoc) {
                            onAddTag("gps_geolocalise")
                        } else {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    },
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lieu GPS")
                }
            }

            // Git Link & Attachments & Assignees
            OutlinedTextField(
                value = editorState.gitUrl,
                onValueChange = onGitUrlChange,
                textStyle = MonoCodeStyle,
                label = { Text("Lien utile / Git (optionnel)") },
                placeholder = { Text("https://…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pièces jointes (${editorState.attachments.size})", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(
                    onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Joindre fichier")
                }
            }
            editorState.attachments.forEach { att ->
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(att.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onRemoveAttachment(att) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Supprimer pièce jointe", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Assignees
            Text("Assignés", style = MaterialTheme.typography.titleSmall)
            if (editorState.assignees.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    editorState.assignees.forEach { person ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveAssignee(person) },
                            label = { Text(person) },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = assigneeDraft,
                    onValueChange = { assigneeDraft = it.take(60) },
                    placeholder = { Text("Nom ou email…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (assigneeDraft.isNotBlank()) {
                        onAddAssignee(assigneeDraft)
                        assigneeDraft = ""
                    }
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Assigner")
                }
            }

            // Estimated duration
            Text("Durée estimée", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15L, 30L, 45L, 60L, 120L).forEach { mins ->
                    val selected = editorState.estimatedMinutes == mins
                    val durInt = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = selected,
                        interactionSource = durInt,
                        onClick = { onEstimatedMinutesChange(mins) },
                        leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        label = { Text(formatDurationFr(mins)) },
                        modifier = Modifier
                            .scale(rememberSelectionBounceScale(selected))
                            .animatedPressScale(durInt)
                    )
                }
            }

            Button(
                onClick = onSave,
                enabled = !editorState.isSaving,
                interactionSource = saveInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .animatedPressScale(saveInteraction)
                    .testTag("editor_save_button")
            ) {
                if (editorState.isSaving) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Enregistrement…")
                } else {
                    Text(if (editorState.editingTaskId == null) strings.saveTask else strings.updateTask)
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = editorState.dueDateEpochMs ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDueDateChange(endOfTodayEpochMs(it)) }
                    showDatePicker = false
                }) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuler") }
            }
        ) { DatePicker(state = state) }
    }

    pickingStartTime?.let { isStart ->
        val timeState = rememberTimePickerState(initialHour = if (isStart) 9 else 10, initialMinute = 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingStartTime = null },
            confirmButton = {
                TextButton(onClick = {
                    val mins = timeState.hour * 60L + timeState.minute
                    if (isStart) onStartTimeChange(mins) else onEndTimeChange(mins)
                    pickingStartTime = null
                }) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartTime = null }) { Text("Annuler") }
            },
            text = { TimePicker(state = timeState) }
        )
    }

    if (showTemplateDialog) {
        var tplName by remember { mutableStateOf(editorState.title.take(40)) }
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            title = { Text(strings.saveAsTemplate) },
            text = {
                OutlinedTextField(
                    value = tplName,
                    onValueChange = { tplName = it.take(80) },
                    label = { Text("Nom du modèle") },
                    placeholder = { Text(strings.templateNameHint) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tplName.isNotBlank()) {
                        onSaveAsTemplate(tplName)
                        showTemplateDialog = false
                    }
                }) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateDialog = false }) { Text("Annuler") }
            }
        )
    }
}
