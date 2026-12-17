package com.example.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.ProjectFolder
import com.example.data.TaskItem
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.ui.formatDurationFr
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TaskPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN_X

    fun writeTasksPdf(
        outputStream: OutputStream,
        tasks: List<TaskItem>,
        projects: List<ProjectFolder>,
        workspaceTitle: String,
        language: AppLanguage
    ) {
        val strings = stringsFor(language)
        val document = PdfDocument()

        val headerBgPaint = Paint().apply { color = Color.rgb(29, 78, 216) } // Blue 700
        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(219, 234, 254)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val cardBgPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val dividerPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(37, 99, 235)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9f
        }

        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val dueFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val generatedAt = dateFormat.format(Date())

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        fun drawHeader(c: Canvas, isFirstPage: Boolean) {
            val bannerHeight = if (isFirstPage) 82f else 50f
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), bannerHeight, headerBgPaint)
            c.drawText(
                "${strings.appTitle} — $workspaceTitle",
                MARGIN_X,
                30f,
                headerTitlePaint
            )
            if (isFirstPage) {
                val doneCount = tasks.count { it.statusEnum == TaskStatus.DONE }
                val summary = "${tasks.size} tâches • $doneCount terminées • $generatedAt"
                c.drawText(summary, MARGIN_X, 54f, headerSubPaint)
            }
        }

        fun drawFooter(c: Canvas, num: Int) {
            c.drawLine(MARGIN_X, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 36f, dividerPaint)
            c.drawText(strings.appTitle, MARGIN_X, PAGE_HEIGHT - 20f, footerPaint)
            c.drawText("Page $num", PAGE_WIDTH - MARGIN_X - 42f, PAGE_HEIGHT - 20f, footerPaint)
        }

        drawHeader(canvas, true)
        var cursorY = 104f

        tasks.forEachIndexed { index, task ->
            val projectName = if (task.projectId == TaskItem.DEFAULT_PROJECT_ID) {
                strings.generalProject
            } else {
                projects.firstOrNull { it.id == task.projectId }?.name ?: strings.generalProject
            }
            val descLines = wrapText(task.description.replace("\n", " ").trim(), bodyPaint, CONTENT_WIDTH - 24f).take(3)
            val cardHeight = 48f + (if (descLines.isNotEmpty()) descLines.size * 13f + 6f else 0f) +
                (if (task.subtasks.isNotEmpty() || task.tags.isNotEmpty()) 14f else 0f)

            if (cursorY + cardHeight > PAGE_HEIGHT - 48f) {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                drawHeader(canvas, false)
                cursorY = 70f
            }

            canvas.drawRoundRect(
                MARGIN_X,
                cursorY,
                PAGE_WIDTH - MARGIN_X,
                cursorY + cardHeight,
                8f,
                8f,
                cardBgPaint
            )

            // Priority bar on left
            val barPaint = Paint().apply {
                color = when (task.priorityEnum) {
                    TaskPriority.HIGH -> Color.rgb(220, 38, 38)
                    TaskPriority.MEDIUM -> Color.rgb(37, 99, 235)
                    TaskPriority.LOW -> Color.rgb(22, 163, 74)
                }
            }
            canvas.drawRect(MARGIN_X, cursorY + 4f, MARGIN_X + 4f, cursorY + cardHeight - 4f, barPaint)

            var innerY = cursorY + 18f
            val statusStr = strings.statusLabel(task.statusEnum, language)
            val prioStr = strings.priorityLabel(task.priorityEnum, language)
            val titleLines = wrapText("${index + 1}. ${task.title}", titlePaint, CONTENT_WIDTH - 24f).take(1)
            canvas.drawText(titleLines.firstOrNull().orEmpty(), MARGIN_X + 12f, innerY, titlePaint)
            innerY += 15f

            val duePart = task.dueDateEpochMs?.let { " • ${dueFormat.format(Date(it))}" } ?: ""
            val metaLine = "$statusStr  |  $prioStr  |  $projectName$duePart  •  ${formatDurationFr(task.estimatedMinutes)}"
            canvas.drawText(metaLine, MARGIN_X + 12f, innerY, metaPaint)
            innerY += 14f

            descLines.forEach { line ->
                canvas.drawText(line, MARGIN_X + 12f, innerY, bodyPaint)
                innerY += 13f
            }

            if (task.subtasks.isNotEmpty() || task.tags.isNotEmpty()) {
                val subsText = if (task.subtasks.isNotEmpty()) {
                    val done = task.subtasks.count { it.done }
                    "Checklist: $done/${task.subtasks.size}   "
                } else ""
                val tagsText = if (task.tags.isNotEmpty()) {
                    task.tags.joinToString(" ") { "#$it" }
                } else ""
                canvas.drawText((subsText + tagsText).take(90), MARGIN_X + 12f, innerY, bodyPaint)
            }

            cursorY += cardHeight + 10f
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)

        document.writeTo(outputStream)
        document.close()
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "${current} $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
