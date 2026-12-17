package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.TaskItem
import com.example.data.TaskStatus
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.SageSuccess

enum class AppWidgetType(val id: String, val titleFr: String, val descFr: String) {
    AGENDA("agenda", "Agenda du jour", "Planning des tâches avec heures et échéances"),
    PRODUCTIVITY("productivity", "Anneau de Productivité", "Indicateur d'accomplissement journalier"),
    POMODORO("pomodoro", "Chrono Pomodoro", "Minuteur de concentration rapide"),
    QUICK_MEDIA("quick_media", "Capture & Mémos Vocaux", "Caméra, audio et géolocalisation express")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetsDashboardView(
    tasks: List<TaskItem>,
    metrics: TaskDashboardMetrics,
    pomodoro: PomodoroState,
    onTogglePomodoro: () -> Unit,
    onOpenNewTask: () -> Unit,
    onSelectTask: (TaskItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val pinnedWidgets = remember {
        mutableStateListOf(
            AppWidgetType.AGENDA,
            AppWidgetType.PRODUCTIVITY,
            AppWidgetType.POMODORO,
            AppWidgetType.QUICK_MEDIA
        )
    }

    var showAddWidgetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Widgets & Agenda de l'écran", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Épinglez et personnalisez vos widgets d'agenda et d'accès rapide.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { showAddWidgetDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(44.dp).testTag("add_widget_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ajouter un widget")
            }
        }

        if (pinnedWidgets.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Text("Aucun widget épinglé", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = { pinnedWidgets.addAll(AppWidgetType.entries) }) {
                        Text("Restaurer les widgets par défaut")
                    }
                }
            }
        }

        pinnedWidgets.forEach { widgetType ->
            when (widgetType) {
                AppWidgetType.AGENDA -> {
                    AgendaWidgetCard(
                        tasks = tasks,
                        onSelectTask = onSelectTask,
                        onRemove = { pinnedWidgets.remove(widgetType) }
                    )
                }
                AppWidgetType.PRODUCTIVITY -> {
                    ProductivityWidgetCard(
                        metrics = metrics,
                        onRemove = { pinnedWidgets.remove(widgetType) }
                    )
                }
                AppWidgetType.POMODORO -> {
                    PomodoroWidgetCard(
                        pomodoro = pomodoro,
                        onToggle = onTogglePomodoro,
                        onRemove = { pinnedWidgets.remove(widgetType) }
                    )
                }
                AppWidgetType.QUICK_MEDIA -> {
                    QuickMediaWidgetCard(
                        onOpenNewTask = onOpenNewTask,
                        onRemove = { pinnedWidgets.remove(widgetType) }
                    )
                }
            }
        }
    }

    if (showAddWidgetDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAddWidgetDialog = false },
            icon = { Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Ajouter un widget à l'écran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppWidgetType.entries.forEach { wt ->
                        val isPinned = pinnedWidgets.contains(wt)
                        Surface(
                            onClick = {
                                if (!isPinned) pinnedWidgets.add(wt)
                                showAddWidgetDialog = false
                            },
                            color = if (isPinned) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(wt.titleFr, style = MaterialTheme.typography.titleSmall)
                                    Text(wt.descFr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isPinned) {
                                    Text("Épinglé", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                } else {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showAddWidgetDialog = false }) {
                    Text("Fermer")
                }
            }
        )
    }
}

@Composable
private fun AgendaWidgetCard(
    tasks: List<TaskItem>,
    onSelectTask: (TaskItem) -> Unit,
    onRemove: () -> Unit
) {
    val scheduledTasks = tasks.filter { it.statusEnum != TaskStatus.DONE && it.statusEnum != TaskStatus.CANCELLED }.take(4)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Agenda du jour", style = MaterialTheme.typography.titleSmall)
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Retirer widget", modifier = Modifier.size(16.dp))
                }
            }

            if (scheduledTasks.isEmpty()) {
                Text("Aucune tâche planifiée aujourd'hui.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    scheduledTasks.forEach { task ->
                        val timeStr = formatMinutesOfDay(task.startTimeMinutes)
                        Surface(
                            onClick = { onSelectTask(task) },
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (timeStr.isNotEmpty()) {
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = timeStr,
                                                style = MonoMetricStyle,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Surface(color = statusAccentColor(task.statusEnum).copy(alpha = 0.15f), shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = task.statusEnum.labelFr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusAccentColor(task.statusEnum),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductivityWidgetCard(
    metrics: TaskDashboardMetrics,
    onRemove: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                    val pct = (metrics.completionRatio * 100).toInt()
                    androidx.compose.foundation.Canvas(modifier = Modifier.size(54.dp)) {
                        drawArc(
                            color = Color.LightGray.copy(alpha = 0.4f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6.dp.toPx())
                        )
                        drawArc(
                            color = SageSuccess,
                            startAngle = -90f,
                            sweepAngle = metrics.completionRatio * 360f,
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )
                    }
                    Text("$pct%", style = MonoMetricStyle, fontWeight = FontWeight.Bold)
                }

                Column {
                    Text("Productivité du jour", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${metrics.completedCount} / ${metrics.totalCount} accomplies • ${formatDurationFr(metrics.remainingMinutes)} restantes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Retirer widget", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun PomodoroWidgetCard(
    pomodoro: PomodoroState,
    onToggle: () -> Unit,
    onRemove: () -> Unit
) {
    val mins = pomodoro.remainingSeconds / 60
    val secs = pomodoro.remainingSeconds % 60

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = if (pomodoro.isRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (pomodoro.isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column {
                    Text("Focus Pomodoro", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "%02d:%02d • %s".format(mins, secs, pomodoro.phase.labelFr),
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onToggle, modifier = Modifier.height(36.dp)) {
                    Text(if (pomodoro.isRunning) "Pause" else "Démarrer")
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Retirer widget", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun QuickMediaWidgetCard(
    onOpenNewTask: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Capture Caméra, Audio & GPS", style = MaterialTheme.typography.titleSmall)
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Retirer widget", modifier = Modifier.size(16.dp))
                }
            }

            Text(
                "Ajoutez des photos de réalisation de tâche, enregistrez des mémos vocaux ou géolocalisez vos interventions directement.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpenNewTask,
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Photo preuve")
                }
                OutlinedButton(
                    onClick = onOpenNewTask,
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mémo vocal")
                }
                OutlinedButton(
                    onClick = onOpenNewTask,
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("GPS / Lieu")
                }
            }
        }
    }
}
