package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ProjectCollaborator
import com.example.data.ProjectFolder
import com.example.data.ProjectRole
import com.example.data.RecurrenceRule
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.data.TaskTemplate
import com.example.data.UserSettings
import com.example.export.TaskPdfExporter
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.notifications.TaskReminderScheduler
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.SageSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroBottomSheet(
    pomodoro: PomodoroState,
    tasks: List<TaskItem>,
    onToggleRun: () -> Unit,
    onReset: () -> Unit,
    onSelectPhase: (PomodoroPhase) -> Unit,
    onSelectTask: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val mins = pomodoro.remainingSeconds / 60
    val secs = pomodoro.remainingSeconds % 60
    val progress = pomodoro.remainingSeconds.toFloat() / pomodoro.phase.durationSeconds.toFloat().coerceAtLeast(1f)
    val linkedTask = tasks.firstOrNull { it.id == pomodoro.linkedTaskId }

    val toggleInt = remember { MutableInteractionSource() }
    val resetInt = remember { MutableInteractionSource() }
    val iconScale by animateFloatAsState(
        targetValue = if (pomodoro.isRunning) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pomodoro_btn_icon"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Mode Focus Pomodoro", style = MaterialTheme.typography.headlineSmall)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PomodoroPhase.entries.forEach { ph ->
                    val selected = pomodoro.phase == ph
                    val phInt = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = selected,
                        interactionSource = phInt,
                        onClick = { onSelectPhase(ph) },
                        label = { Text(ph.labelFr) },
                        modifier = Modifier
                            .scale(rememberSelectionBounceScale(selected))
                            .animatedPressScale(phInt)
                    )
                }
            }

            if (linkedTask != null) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = "Tâche : ${linkedTask.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                val ringColor = if (pomodoro.phase == PomodoroPhase.FOCUS) {
                    MaterialTheme.colorScheme.primary
                } else {
                    SageSuccess
                }
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                Canvas(modifier = Modifier.size(180.dp)) {
                    val stroke = 12.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${pomodoro.completedSessions} session(s)",
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onToggleRun,
                    interactionSource = toggleInt,
                    modifier = Modifier
                        .height(48.dp)
                        .animatedPressScale(toggleInt)
                ) {
                    Icon(
                        imageVector = if (pomodoro.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.scale(iconScale)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (pomodoro.isRunning) "Pause" else "Démarrer")
                }
                OutlinedButton(
                    onClick = onReset,
                    interactionSource = resetInt,
                    modifier = Modifier
                        .height(48.dp)
                        .animatedPressScale(resetInt)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Réinitialiser")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ToolsAndSettingsBottomSheet(
    projects: List<ProjectFolder>,
    templates: List<TaskTemplate>,
    tasksForExport: List<TaskItem>,
    activeWorkspaceName: String,
    userSettings: UserSettings,
    userEmail: String?,
    initialTab: Int = 0,
    onCreateProject: (String, String, String) -> Unit,
    onUpdateCollaborators: (String, List<ProjectCollaborator>) -> Unit,
    onDeleteProject: (String) -> Unit,
    onApplyTemplate: (TaskTemplate) -> Unit,
    onOpenEditorFromTemplate: (TaskTemplate) -> Unit,
    onCreateCustomTemplate: (
        templateName: String,
        taskTitle: String,
        description: String,
        priority: TaskPriority,
        recurrence: RecurrenceRule,
        checklistLines: String,
        tagsRaw: String,
        estimatedMinutes: Long
    ) -> Unit,
    onCreateStarterTemplates: () -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onBuildJsonExport: () -> String,
    onBuildCsvExport: () -> String,
    onImportRaw: (String) -> Unit,
    onSaveWebhook: (String, Boolean) -> Unit,
    onTestWebhook: (String) -> Unit,
    onExportNotice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Modèles, 1=Projets/Rôles, 2=API/Export, 3=Sécurité/Clavier

    val exportPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    TaskPdfExporter.writeTasksPdf(
                        outputStream = out,
                        tasks = tasksForExport,
                        projects = projects,
                        workspaceTitle = activeWorkspaceName,
                        language = lang
                    )
                }
                onExportNotice(strings.exportPdfSuccess)
            } catch (e: Exception) {
                onExportNotice("Erreur PDF : ${e.localizedMessage ?: "Échec"}")
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(onBuildJsonExport().toByteArray(Charsets.UTF_8))
            }
            onExportNotice("Export JSON enregistré")
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(onBuildCsvExport().toByteArray(Charsets.UTF_8))
            }
            onExportNotice("Export CSV enregistré")
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                onImportRaw(content)
            }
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(strings.toolsAndSettings, style = MaterialTheme.typography.headlineSmall)

            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Modèles") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Projets") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Export / API") })
                Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("Sécurité") })
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        var showCustomForm by remember { mutableStateOf(false) }
                        var tplName by remember { mutableStateOf("") }
                        var tplTitle by remember { mutableStateOf("") }
                        var tplDesc by remember { mutableStateOf("") }
                        var tplPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
                        var tplRecurrence by remember { mutableStateOf(RecurrenceRule.NONE) }
                        var tplChecklist by remember { mutableStateOf("") }
                        var tplTags by remember { mutableStateOf("") }

                        val toggleBuilderInt = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = { showCustomForm = !showCustomForm },
                            interactionSource = toggleBuilderInt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .animatedPressScale(toggleBuilderInt)
                                .testTag("toggle_custom_template_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.createCustomTemplate)
                        }

                        AnimatedVisibility(visible = showCustomForm) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Nouveau modèle personnalisé", style = MaterialTheme.typography.titleSmall)
                                    OutlinedTextField(
                                        value = tplName,
                                        onValueChange = { tplName = it.take(80) },
                                        label = { Text("Nom du modèle *") },
                                        placeholder = { Text(strings.templateNameHint) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = tplTitle,
                                        onValueChange = { tplTitle = it.take(140) },
                                        label = { Text("Titre de tâche par défaut") },
                                        placeholder = { Text(strings.simpleTitleExample) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = tplDesc,
                                        onValueChange = { tplDesc = it.take(500) },
                                        label = { Text(strings.descriptionLabel) },
                                        placeholder = { Text(strings.simpleDescriptionExample) },
                                        minLines = 2,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = tplChecklist,
                                        onValueChange = { tplChecklist = it.take(400) },
                                        label = { Text("Étapes / sous-tâches (séparées par virgule)") },
                                        placeholder = { Text("Ex. : Vérifier la liste, Appeler le client") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = tplTags,
                                        onValueChange = { tplTags = it.take(80) },
                                        label = { Text("Tags (optionnel)") },
                                        placeholder = { Text("Ex. : maison, travail") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TaskPriority.entries.forEach { pr ->
                                            FilterChip(
                                                selected = tplPriority == pr,
                                                onClick = { tplPriority = pr },
                                                label = { Text(strings.priorityLabel(pr, lang)) }
                                            )
                                        }
                                    }

                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        RecurrenceRule.entries.forEach { rec ->
                                            FilterChip(
                                                selected = tplRecurrence == rec,
                                                onClick = { tplRecurrence = rec },
                                                label = { Text(strings.recurrenceLabel(rec, lang)) }
                                            )
                                        }
                                    }

                                    val saveTplInt = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = {
                                            if (tplName.isNotBlank()) {
                                                onCreateCustomTemplate(
                                                    tplName,
                                                    tplTitle,
                                                    tplDesc,
                                                    tplPriority,
                                                    tplRecurrence,
                                                    tplChecklist,
                                                    tplTags,
                                                    30L
                                                )
                                                tplName = ""
                                                tplTitle = ""
                                                tplDesc = ""
                                                tplChecklist = ""
                                                tplTags = ""
                                                showCustomForm = false
                                            }
                                        },
                                        enabled = tplName.isNotBlank(),
                                        interactionSource = saveTplInt,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .animatedPressScale(saveTplInt)
                                    ) {
                                        Text("Enregistrer ce modèle")
                                    }
                                }
                            }
                        }

                        if (templates.isEmpty()) {
                            Text(
                                "Créez vos propres modèles selon vos besoins ou ajoutez des exemples prêts à l'emploi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val starterInt = remember { MutableInteractionSource() }
                            Button(
                                onClick = onCreateStarterTemplates,
                                interactionSource = starterInt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .animatedPressScale(starterInt)
                            ) {
                                Text("Ajouter des modèles de départ")
                            }
                        } else {
                            templates.forEach { tpl ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tpl.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${tpl.title} • ${strings.recurrenceLabel(tpl.recurrenceEnum, lang)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer modèle")
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onOpenEditorFromTemplate(tpl) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Personnaliser")
                                            }
                                            Button(
                                                onClick = { onApplyTemplate(tpl) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Text("Créer")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        var projName by remember { mutableStateOf("") }
                        var projDesc by remember { mutableStateOf("") }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = projName,
                                onValueChange = { projName = it.take(60) },
                                label = { Text("Nouveau projet") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (projName.isNotBlank()) {
                                        onCreateProject(projName, "#2563EB", projDesc)
                                        projName = ""
                                        projDesc = ""
                                    }
                                },
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Créer projet")
                            }
                        }

                        projects.forEach { proj ->
                            var inviteEmail by remember { mutableStateOf("") }
                            var inviteRole by remember { mutableStateOf(ProjectRole.MEMBER) }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(proj.name, style = MaterialTheme.typography.titleSmall)
                                        IconButton(onClick = { onDeleteProject(proj.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer projet")
                                        }
                                    }
                                    if (proj.collaborators.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            proj.collaborators.forEach { col ->
                                                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                                                    Text(
                                                        text = "${col.email} (${col.roleEnum.labelFr})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = inviteEmail,
                                            onValueChange = { inviteEmail = it.take(100) },
                                            placeholder = { Text("collaborateur@domaine.fr") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(onClick = {
                                            if (inviteEmail.isNotBlank()) {
                                                val updated = proj.collaborators + ProjectCollaborator(inviteEmail.trim(), inviteRole.name)
                                                onUpdateCollaborators(proj.id, updated)
                                                inviteEmail = ""
                                            }
                                        }) { Text("Inviter") }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ProjectRole.entries.forEach { role ->
                                            FilterChip(
                                                selected = inviteRole == role,
                                                onClick = { inviteRole = role },
                                                label = { Text(role.labelFr) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        Text("Import / Export de données", style = MaterialTheme.typography.titleSmall)
                        val pdfBtnInt = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                if (tasksForExport.isEmpty()) {
                                    onExportNotice(strings.exportPdfEmpty)
                                } else {
                                    exportPdfLauncher.launch("liste_taches.pdf")
                                }
                            },
                            interactionSource = pdfBtnInt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .animatedPressScale(pdfBtnInt)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.exportPdf)
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val jsonInt = remember { MutableInteractionSource() }
                            val csvInt = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { exportJsonLauncher.launch("taches_backup.json") },
                                interactionSource = jsonInt,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .animatedPressScale(jsonInt)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                            OutlinedButton(
                                onClick = { exportCsvLauncher.launch("taches_export.csv") },
                                interactionSource = csvInt,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .animatedPressScale(csvInt)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export CSV")
                            }
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "*/*")) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Importer JSON / CSV (Trello, Jira)")
                        }

                        HorizontalDivider()

                        var webhookUrl by remember(userSettings.webhookUrl) { mutableStateOf(userSettings.webhookUrl) }
                        var webhookEnabled by remember(userSettings.webhookEnabled) { mutableStateOf(userSettings.webhookEnabled) }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Api, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("API Ouverte & Webhook (Zapier / Make / n8n)", style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedTextField(
                            value = webhookUrl,
                            onValueChange = { webhookUrl = it },
                            textStyle = MonoCodeStyle,
                            label = { Text("URL Endpoint Webhook POST") },
                            placeholder = { Text("https://hooks.zapier.com/...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text("Activer les webhooks automatiques", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = webhookEnabled, onCheckedChange = { webhookEnabled = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSaveWebhook(webhookUrl, webhookEnabled) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Sauvegarder") }
                            OutlinedButton(
                                onClick = { onTestWebhook(webhookUrl) },
                                enabled = webhookUrl.isNotBlank(),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Tester POST") }
                        }
                    }

                    else -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, tint = SageSuccess)
                                    Text("Sécurité & Localisation", style = MaterialTheme.typography.titleSmall)
                                }
                                Text("Compte Google SSO : ${userEmail ?: "Connecté"}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Base Cloud Firestore : ${context.getString(R.string.firestore_database_id)}",
                                    style = MonoMetricStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Persistance hors-ligne activée : vos modifications restent disponibles sans réseau et se synchronisent automatiquement.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Raccourcis clavier (Clavier physique)", style = MaterialTheme.typography.titleSmall)
                                }
                                Text("• Ctrl+N : ${strings.newTask}", style = MaterialTheme.typography.bodySmall)
                                Text("• Ctrl+K : Rechercher", style = MaterialTheme.typography.bodySmall)
                                Text("• Alt+1 / 2 / 3 / 4 : ${strings.viewList} / ${strings.viewBoard} / ${strings.viewCalendar} / ${strings.viewAnalytics}", style = MaterialTheme.typography.bodySmall)
                                Text("• Ctrl+F : ${strings.focusPomodoro}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationAlarmBottomSheet(
    userSettings: UserSettings,
    onSaveNotificationSettings: (alarmMode: Boolean, sound: Boolean, vibrate: Boolean) -> Unit,
    onTestAlarmFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var alarmMode by remember(userSettings.alarmModeEnabled) { mutableStateOf(userSettings.alarmModeEnabled) }
    var soundEnabled by remember(userSettings.alarmSoundEnabled) { mutableStateOf(userSettings.alarmSoundEnabled) }
    var vibrateEnabled by remember(userSettings.alarmVibrateEnabled) { mutableStateOf(userSettings.alarmVibrateEnabled) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val canExactAlarms = TaskReminderScheduler.canScheduleExactAlarms(context)
    val testAlarmInt = remember { MutableInteractionSource() }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Notifications & Mode Alarme", style = MaterialTheme.typography.headlineSmall)
            }

            Text(
                text = "Recevez une alarme sonore et vibrante avec boutons Arrêter et Répéter (+10 min) avant vos échéances.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Mode Alarme critique", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Priorité maximale et réveil à l'heure exacte",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = alarmMode,
                            onCheckedChange = {
                                alarmMode = it
                                onSaveNotificationSettings(it, soundEnabled, vibrateEnabled)
                            }
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Sonnerie d'alarme", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Utilise la sonnerie alarme du système",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = soundEnabled,
                            enabled = alarmMode,
                            onCheckedChange = {
                                soundEnabled = it
                                onSaveNotificationSettings(alarmMode, it, vibrateEnabled)
                            }
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Vibration", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Séquence de vibration prolongée",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = vibrateEnabled,
                            enabled = alarmMode,
                            onCheckedChange = {
                                vibrateEnabled = it
                                onSaveNotificationSettings(alarmMode, soundEnabled, it)
                            }
                        )
                    }
                }
            }

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                OutlinedButton(
                    onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Autoriser les notifications système")
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarms) {
                OutlinedButton(
                    onClick = {
                        try {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Autoriser les alarmes exactes (Android)")
                }
            }

            Button(
                onClick = {
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        TaskReminderScheduler.triggerTestAlarm(
                            context = context,
                            alarmMode = alarmMode,
                            soundEnabled = soundEnabled,
                            vibrateEnabled = vibrateEnabled
                        )
                        onTestAlarmFeedback(
                            if (alarmMode) "Alarme de test déclenchée !" else "Notification de test envoyée !"
                        )
                    }
                },
                interactionSource = testAlarmInt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .animatedPressScale(testAlarmInt)
            ) {
                Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tester l'alarme maintenant")
            }
        }
    }
}
