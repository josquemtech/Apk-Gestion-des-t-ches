package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.ProjectFolder
import com.example.data.RecurrenceRule
import com.example.data.TaskActivity
import com.example.data.TaskComment
import com.example.data.TaskItem
import com.example.data.TaskStatus
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.SageSuccess
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailBottomSheet(
    task: TaskItem,
    projects: List<ProjectFolder>,
    comments: List<TaskComment>,
    activities: List<TaskActivity>,
    onChangeStatus: (TaskStatus) -> Unit,
    onToggleSubtask: (String) -> Unit,
    onAddSubtask: (String) -> Unit,
    onPostComment: (String) -> Unit,
    onStartFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                }
            }
            TaskDetailContent(
                task = task,
                projects = projects,
                comments = comments,
                activities = activities,
                onChangeStatus = onChangeStatus,
                onToggleSubtask = onToggleSubtask,
                onAddSubtask = onAddSubtask,
                onPostComment = onPostComment,
                onStartFocus = onStartFocus,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
    }
}

@Composable
fun TaskDetailPane(
    selectedTask: TaskItem?,
    projects: List<ProjectFolder>,
    comments: List<TaskComment>,
    activities: List<TaskActivity>,
    metrics: TaskDashboardMetrics,
    onChangeStatus: (TaskItem, TaskStatus) -> Unit,
    onToggleSubtask: (TaskItem, String) -> Unit,
    onAddSubtask: (TaskItem, String) -> Unit,
    onPostComment: (String, String) -> Unit,
    onStartFocus: (TaskItem) -> Unit,
    onEdit: (TaskItem) -> Unit,
    onDelete: (TaskItem) -> Unit,
    onNewTask: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (selectedTask == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Page de tâche",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Sélectionnez une tâche pour ouvrir sa fiche Notion : propriétés, Markdown, sous-tâches, commentaires, historique et Git.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Charge restante", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDurationFr(metrics.remainingMinutes), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Terminées", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${metrics.completedCount} / ${metrics.totalCount}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Button(onClick = onNewTask, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Nouvelle page de tâche")
                }
            }
        } else {
            Box(modifier = Modifier.padding(20.dp)) {
                TaskDetailContent(
                    task = selectedTask,
                    projects = projects,
                    comments = comments,
                    activities = activities,
                    onChangeStatus = { onChangeStatus(selectedTask, it) },
                    onToggleSubtask = { onToggleSubtask(selectedTask, it) },
                    onAddSubtask = { onAddSubtask(selectedTask, it) },
                    onPostComment = { onPostComment(selectedTask.id, it) },
                    onStartFocus = { onStartFocus(selectedTask) },
                    onEdit = { onEdit(selectedTask) },
                    onDelete = { onDelete(selectedTask) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskDetailContent(
    task: TaskItem,
    projects: List<ProjectFolder>,
    comments: List<TaskComment>,
    activities: List<TaskActivity>,
    onChangeStatus: (TaskStatus) -> Unit,
    onToggleSubtask: (String) -> Unit,
    onAddSubtask: (String) -> Unit,
    onPostComment: (String) -> Unit,
    onStartFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    var detailTab by remember { mutableIntStateOf(0) }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var newCommentText by remember { mutableStateOf("") }

    val projectName = projects.firstOrNull { it.id == task.projectId }?.name ?: "Général"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Notion-style Page Breadcrumb
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$projectName  /",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "#${task.id.take(8)}",
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = formatDurationFr(task.estimatedMinutes),
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Notion Page Title
        Text(
            text = task.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Notion-style Properties Block
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotionPropertyRow(icon = Icons.Rounded.Flag, label = "Statut") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TaskStatus.entries.forEach { st ->
                            FilterChip(
                                selected = task.statusEnum == st,
                                onClick = { onChangeStatus(st) },
                                label = { Text(st.labelFr) }
                            )
                        }
                    }
                }

                NotionPropertyRow(icon = Icons.Rounded.Flag, label = "Priorité") {
                    Surface(
                        color = priorityContainerColor(task.priorityEnum),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = task.priorityEnum.labelFr,
                            style = MaterialTheme.typography.labelMedium,
                            color = priorityContentColor(task.priorityEnum),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                formatDueDateBadge(task.dueDateEpochMs)?.let { badge ->
                    val timeStr = if (task.startTimeMinutes != null) {
                        val end = task.endTimeMinutes?.let { "–${formatMinutesOfDay(it)}" }.orEmpty()
                        " • ${formatMinutesOfDay(task.startTimeMinutes)}$end"
                    } else ""
                    NotionPropertyRow(icon = Icons.Rounded.CalendarToday, label = "Échéance") {
                        Text(
                            text = "${badge.label}$timeStr",
                            style = MonoMetricStyle,
                            color = if (badge.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (task.reminderMinutesBefore != null) {
                    NotionPropertyRow(icon = Icons.Rounded.Alarm, label = "Alarme") {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = if (task.reminderMinutesBefore == 0L) "À l'heure exacte" else "-${task.reminderMinutesBefore} min avant",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (task.recurrenceEnum != RecurrenceRule.NONE) {
                    NotionPropertyRow(icon = Icons.Rounded.Repeat, label = "Récurrence") {
                        Text(task.recurrenceEnum.labelFr, style = MaterialTheme.typography.bodySmall)
                    }
                }

                parseGitLabel(task.gitUrl)?.let { gitLabel ->
                    NotionPropertyRow(icon = Icons.Rounded.Code, label = "Git") {
                        Surface(
                            onClick = {
                                val raw = task.gitUrl.orEmpty().trim()
                                if (raw.startsWith("http://") || raw.startsWith("https://")) {
                                    try {
                                        uriHandler.openUri(raw)
                                    } catch (_: Exception) {
                                    }
                                }
                            },
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = gitLabel,
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (task.assignees.isNotEmpty()) {
                    NotionPropertyRow(icon = Icons.Rounded.Person, label = "Assignés") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            task.assignees.forEach { person ->
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = person,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (task.tags.isNotEmpty()) {
                    NotionPropertyRow(icon = Icons.AutoMirrored.Rounded.Label, label = "Tags") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            task.tags.forEach { tag ->
                                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "#$tag",
                                        style = MonoMetricStyle,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tabs for Content / Comments / Activity History
        TabRow(selectedTabIndex = detailTab) {
            Tab(
                selected = detailTab == 0,
                onClick = { detailTab = 0 },
                text = { Text("Contenu (${task.subtasks.size})") }
            )
            Tab(
                selected = detailTab == 1,
                onClick = { detailTab = 1 },
                text = { Text("Notes (${comments.size})") }
            )
            Tab(
                selected = detailTab == 2,
                onClick = { detailTab = 2 },
                text = { Text("Historique") }
            )
        }

        when (detailTab) {
            0 -> {
                if (task.description.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(14.dp)) {
                            MarkdownText(markdown = task.description)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Checklist (Sous-tâches)", style = MaterialTheme.typography.titleSmall)
                    task.subtasks.forEach { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onToggleSubtask(sub.id) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (sub.done) SageSuccess else MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (sub.done) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (sub.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newSubtaskTitle,
                            onValueChange = { newSubtaskTitle = it.take(120) },
                            placeholder = { Text("Ajouter une étape…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (newSubtaskTitle.isNotBlank()) {
                                    onAddSubtask(newSubtaskTitle)
                                    newSubtaskTitle = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Ajouter une sous-tâche")
                        }
                    }
                }

                if (task.attachments.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pièces jointes", style = MaterialTheme.typography.titleSmall)
                        task.attachments.forEach { att ->
                            Surface(
                                onClick = {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(att.uri)).apply {
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                    }
                                },
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(att.name, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (comments.isEmpty()) {
                        Text(
                            text = "Aucun commentaire pour l'instant. Lancez la discussion ci-dessous.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        comments.forEach { comment ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(comment.authorName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        comment.createdAt?.toDate()?.let { d ->
                                            Text(
                                                text = SimpleDateFormat("d MMM HH:mm", Locale.FRENCH).format(d),
                                                style = MonoMetricStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(comment.text, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newCommentText,
                            onValueChange = { newCommentText = it.take(1000) },
                            placeholder = { Text("Écrire un commentaire…") },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (newCommentText.isNotBlank()) {
                                    onPostComment(newCommentText)
                                    newCommentText = ""
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Envoyer commentaire")
                        }
                    }
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activities.isEmpty()) {
                        Text("Aucune activité enregistrée.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        activities.forEach { act ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("${act.actorName} • ${act.action}", style = MaterialTheme.typography.bodySmall)
                                    act.createdAt?.toDate()?.let { d ->
                                        Text(
                                            text = SimpleDateFormat("d MMM yyyy à HH:mm", Locale.FRENCH).format(d),
                                            style = MonoMetricStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onStartFocus,
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Focus")
            }
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Modifier")
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("detail_delete_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun NotionPropertyRow(
    icon: ImageVector,
    label: String,
    value: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.width(104.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            value()
        }
    }
}
