package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.ui.theme.CobaltPrimaryLight
import com.example.ui.theme.SageSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun priorityAccentColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> MaterialTheme.colorScheme.primary
    TaskPriority.MEDIUM -> MaterialTheme.colorScheme.secondary
    TaskPriority.LOW -> MaterialTheme.colorScheme.outline
}

@Composable
fun priorityContainerColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> MaterialTheme.colorScheme.primaryContainer
    TaskPriority.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer
    TaskPriority.LOW -> MaterialTheme.colorScheme.surfaceContainerHigh
}

@Composable
fun priorityContentColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> MaterialTheme.colorScheme.onPrimaryContainer
    TaskPriority.MEDIUM -> MaterialTheme.colorScheme.onSecondaryContainer
    TaskPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun statusAccentColor(status: TaskStatus): Color = when (status) {
    TaskStatus.TODO -> MaterialTheme.colorScheme.secondary
    TaskStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
    TaskStatus.ON_HOLD -> MaterialTheme.colorScheme.tertiary
    TaskStatus.DONE -> SageSuccess
    TaskStatus.CANCELLED -> MaterialTheme.colorScheme.outline
}

fun statusIcon(status: TaskStatus): ImageVector = when (status) {
    TaskStatus.TODO -> Icons.Rounded.RadioButtonUnchecked
    TaskStatus.IN_PROGRESS -> Icons.Rounded.PlayCircle
    TaskStatus.ON_HOLD -> Icons.Rounded.PauseCircle
    TaskStatus.DONE -> Icons.Rounded.CheckCircle
    TaskStatus.CANCELLED -> Icons.Rounded.Cancel
}

fun formatDurationFr(minutes: Long): String {
    val hours = minutes / 60
    val rem = minutes % 60
    return when {
        hours > 0 && rem > 0 -> "${hours}h ${rem}m"
        hours > 0 -> "${hours}h"
        else -> "$rem min"
    }
}

fun formatMinutesOfDay(minutes: Long?): String {
    if (minutes == null) return ""
    val h = (minutes / 60).toInt().coerceIn(0, 23)
    val m = (minutes % 60).toInt().coerceIn(0, 59)
    return "%02d:%02d".format(h, m)
}

fun parseGitLabel(gitUrl: String?): String? {
    val raw = gitUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val lower = raw.lowercase()
    return when {
        "github.com" in lower && "/pull/" in lower -> "GitHub PR #${raw.substringAfter("/pull/").substringBefore("/")}"
        "github.com" in lower && "/commit/" in lower -> "Commit ${raw.substringAfter("/commit/").take(7)}"
        "gitlab" in lower && "/merge_requests/" in lower -> "GitLab MR !${raw.substringAfter("/merge_requests/").substringBefore("/")}"
        "gitlab" in lower -> "GitLab"
        "github.com" in lower -> "GitHub"
        else -> "Git"
    }
}

fun parseHexColorSafe(hex: String, fallback: Color = CobaltPrimaryLight): Color {
    return try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        if (clean.length == 6) Color(0xFF000000L or value) else Color(value)
    } catch (_: Exception) {
        fallback
    }
}

data class DueDateBadge(
    val label: String,
    val isOverdue: Boolean,
    val isToday: Boolean
)

fun formatDueDateBadge(dueEpochMs: Long?): DueDateBadge? {
    if (dueEpochMs == null) return null
    val startToday = startOfTodayEpochMs()
    val endToday = endOfTodayEpochMs()
    val endTomorrow = endOfDayOffsetEpochMs(1)

    return when {
        dueEpochMs < startToday -> DueDateBadge("En retard", isOverdue = true, isToday = false)
        dueEpochMs <= endToday -> DueDateBadge("Aujourd'hui", isOverdue = false, isToday = true)
        dueEpochMs <= endTomorrow -> DueDateBadge("Demain", isOverdue = false, isToday = false)
        else -> {
            val sdf = SimpleDateFormat("d MMM", Locale.FRENCH)
            DueDateBadge(sdf.format(Date(dueEpochMs)), isOverdue = false, isToday = false)
        }
    }
}
