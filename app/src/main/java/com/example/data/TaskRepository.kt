package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.UUID

data class TaskSyncSnapshot(
    val tasks: List<TaskItem>,
    val hasPendingWrites: Boolean,
    val isFromCache: Boolean
)

class TaskRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("L'utilisateur doit être connecté avec Google.")
    }

    private fun currentActorName(): String {
        val user = auth.currentUser
        return user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")
            ?: "Moi"
    }

    fun observeTasksWithSync(userId: String): Flow<TaskSyncSnapshot> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            throw IllegalStateException("Session utilisateur invalide.")
        }
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("tasks")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val tasks = snapshot.toObjects(
                        TaskItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    TaskSyncSnapshot(
                        tasks = tasks,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites(),
                        isFromCache = snapshot.metadata.isFromCache
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProjects(userId: String): Flow<List<ProjectFolder>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) throw IllegalStateException("Session invalide.")
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { it.toObjects(ProjectFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTemplates(userId: String): Flow<List<TaskTemplate>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) throw IllegalStateException("Session invalide.")
        val path = "users/$uid/templates"
        emitAll(
            db.collection("users").document(uid).collection("templates")
                .snapshots()
                .map { it.toObjects(TaskTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeComments(userId: String, taskId: String): Flow<List<TaskComment>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId || taskId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/tasks/$taskId/comments"
        emitAll(
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(TaskComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeActivities(userId: String, taskId: String): Flow<List<TaskActivity>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId || taskId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/tasks/$taskId/activities"
        emitAll(
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .collection("activities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(TaskActivity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addTask(
        title: String,
        description: String = "",
        status: TaskStatus = TaskStatus.TODO,
        priority: TaskPriority = TaskPriority.MEDIUM,
        projectId: String = TaskItem.DEFAULT_PROJECT_ID,
        tags: List<String> = emptyList(),
        subtasks: List<SubTask> = emptyList(),
        attachments: List<TaskAttachment> = emptyList(),
        assignees: List<String> = emptyList(),
        dueDateEpochMs: Long? = null,
        startTimeMinutes: Long? = null,
        endTimeMinutes: Long? = null,
        reminderMinutesBefore: Long? = null,
        recurrence: RecurrenceRule = RecurrenceRule.NONE,
        gitUrl: String? = null,
        estimatedMinutes: Long = 30L
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 140) {
                "Le titre doit contenir entre 1 et 140 caractères."
            }
            val cleanDescription = description.trim().take(4000)
            val cleanProjectId = projectId.trim().ifBlank { TaskItem.DEFAULT_PROJECT_ID }.take(128)
            val cleanTags = tags.map { it.trim().removePrefix("#").take(30) }.filter { it.isNotEmpty() }.distinct().take(10)
            val cleanSubtasks = subtasks.filter { it.title.isNotBlank() }.take(25).map {
                mapOf("id" to it.id.ifBlank { UUID.randomUUID().toString().take(8) }, "title" to it.title.trim().take(120), "done" to it.done)
            }
            val cleanAttachments = attachments.filter { it.name.isNotBlank() && it.uri.isNotBlank() }.take(10).map {
                mapOf("name" to it.name.trim().take(80), "uri" to it.uri.trim().take(400))
            }
            val cleanAssignees = assignees.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(10)
            val safeMinutes = estimatedMinutes.coerceIn(5L, 480L)
            val cleanGitUrl = gitUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("title", cleanTitle)
                put("description", cleanDescription)
                put("status", status.name)
                put("completed", status == TaskStatus.DONE)
                put("priority", priority.name)
                put("projectId", cleanProjectId)
                put("tags", cleanTags)
                put("subtasks", cleanSubtasks)
                put("attachments", cleanAttachments)
                put("assignees", cleanAssignees)
                if (dueDateEpochMs != null && dueDateEpochMs >= 0L) put("dueDateEpochMs", dueDateEpochMs)
                if (startTimeMinutes != null && startTimeMinutes in 0L..1439L) put("startTimeMinutes", startTimeMinutes)
                if (endTimeMinutes != null && endTimeMinutes in 0L..1439L) put("endTimeMinutes", endTimeMinutes)
                if (reminderMinutesBefore != null && reminderMinutesBefore in 0L..10080L) put("reminderMinutesBefore", reminderMinutesBefore)
                put("recurrence", recurrence.name)
                if (cleanGitUrl != null) put("gitUrl", cleanGitUrl)
                put("estimatedMinutes", safeMinutes)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            docRef.set(payload).await()
            logActivityInternal(uid, docRef.id, "Tâche créée (${status.labelFr})")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTaskStatus(task: TaskItem, newStatus: TaskStatus): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("tasks").document(task.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "completed" to (newStatus == TaskStatus.DONE),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, task.id, "Statut modifié → ${newStatus.labelFr}")

            // Spawn next recurring occurrence when marking a recurring task DONE
            if (newStatus == TaskStatus.DONE && task.statusEnum != TaskStatus.DONE && task.recurrenceEnum != RecurrenceRule.NONE) {
                val nextDue = computeNextRecurrenceDueMs(task.dueDateEpochMs, task.recurrenceEnum)
                val resetSubtasks = task.subtasks.map { it.copy(done = false) }
                addTask(
                    title = task.title,
                    description = task.description,
                    status = TaskStatus.TODO,
                    priority = task.priorityEnum,
                    projectId = task.projectId,
                    tags = task.tags,
                    subtasks = resetSubtasks,
                    attachments = task.attachments,
                    assignees = task.assignees,
                    dueDateEpochMs = nextDue,
                    startTimeMinutes = task.startTimeMinutes,
                    endTimeMinutes = task.endTimeMinutes,
                    reminderMinutesBefore = task.reminderMinutesBefore,
                    recurrence = task.recurrenceEnum,
                    gitUrl = task.gitUrl,
                    estimatedMinutes = task.estimatedMinutes
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSubtasks(taskId: String, subtasks: List<SubTask>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            val cleanSubtasks = subtasks.filter { it.title.isNotBlank() }.take(25).map {
                mapOf("id" to it.id.ifBlank { UUID.randomUUID().toString().take(8) }, "title" to it.title.trim().take(120), "done" to it.done)
            }
            docRef.update(
                mapOf(
                    "subtasks" to cleanSubtasks,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        taskId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        projectId: String,
        tags: List<String>,
        subtasks: List<SubTask>,
        attachments: List<TaskAttachment>,
        assignees: List<String>,
        dueDateEpochMs: Long?,
        startTimeMinutes: Long?,
        endTimeMinutes: Long?,
        reminderMinutesBefore: Long?,
        recurrence: RecurrenceRule,
        gitUrl: String?,
        estimatedMinutes: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 140)
            val cleanDescription = description.trim().take(4000)
            val cleanProjectId = projectId.trim().ifBlank { TaskItem.DEFAULT_PROJECT_ID }.take(128)
            val cleanTags = tags.map { it.trim().removePrefix("#").take(30) }.filter { it.isNotEmpty() }.distinct().take(10)
            val cleanSubtasks = subtasks.filter { it.title.isNotBlank() }.take(25).map {
                mapOf("id" to it.id.ifBlank { UUID.randomUUID().toString().take(8) }, "title" to it.title.trim().take(120), "done" to it.done)
            }
            val cleanAttachments = attachments.filter { it.name.isNotBlank() && it.uri.isNotBlank() }.take(10).map {
                mapOf("name" to it.name.trim().take(80), "uri" to it.uri.trim().take(400))
            }
            val cleanAssignees = assignees.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(10)
            val safeMinutes = estimatedMinutes.coerceIn(5L, 480L)
            val cleanGitUrl = gitUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path

            val updates = mapOf<String, Any>(
                "title" to cleanTitle,
                "description" to cleanDescription,
                "status" to status.name,
                "completed" to (status == TaskStatus.DONE),
                "priority" to priority.name,
                "projectId" to cleanProjectId,
                "tags" to cleanTags,
                "subtasks" to cleanSubtasks,
                "attachments" to cleanAttachments,
                "assignees" to cleanAssignees,
                "dueDateEpochMs" to (if (dueDateEpochMs != null && dueDateEpochMs >= 0L) dueDateEpochMs else FieldValue.delete()),
                "startTimeMinutes" to (if (startTimeMinutes != null && startTimeMinutes in 0L..1439L) startTimeMinutes else FieldValue.delete()),
                "endTimeMinutes" to (if (endTimeMinutes != null && endTimeMinutes in 0L..1439L) endTimeMinutes else FieldValue.delete()),
                "reminderMinutesBefore" to (if (reminderMinutesBefore != null && reminderMinutesBefore in 0L..10080L) reminderMinutesBefore else FieldValue.delete()),
                "recurrence" to recurrence.name,
                "gitUrl" to (cleanGitUrl ?: FieldValue.delete()),
                "estimatedMinutes" to safeMinutes,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            logActivityInternal(uid, taskId, "Détails de la tâche mis à jour")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCompletedTasks(taskIds: List<String>): Result<Int> {
        var batchPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val cleanIds = taskIds.filter { it.isNotBlank() }.distinct()
            if (cleanIds.isEmpty()) return Result.success(0)
            val tasksCol = db.collection("users").document(uid).collection("tasks")
            batchPath = tasksCol.path
            cleanIds.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(tasksCol.document(id)) }
                batch.commit().await()
            }
            Result.success(cleanIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, batchPath)
            Result.failure(e)
        }
    }

    suspend fun addComment(taskId: String, text: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId/comments"
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(1000)
            require(clean.isNotEmpty() && taskId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("tasks").document(taskId)
                .collection("comments").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to currentActorName().take(100),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, taskId, "Commentaire ajouté")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun logActivityInternal(uid: String, taskId: String, action: String) {
        try {
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .collection("activities").document()
                .set(
                    mapOf(
                        "userId" to uid,
                        "actorName" to currentActorName().take(100),
                        "action" to action.take(240),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("TaskActivity", "Non-fatal activity log error: ${e.message}")
        }
    }

    suspend fun addProject(name: String, colorHex: String, description: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty())
            val ref = db.collection("users").document(uid).collection("projects").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "colorHex" to colorHex.ifBlank { "#0F5C6E" }.take(9),
                    "description" to description.trim().take(300),
                    "collaborators" to emptyList<Map<String, String>>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProjectCollaborators(
        projectId: String,
        collaborators: List<ProjectCollaborator>
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            path = ref.path
            val payload = collaborators.filter { it.email.isNotBlank() }.take(20).map {
                mapOf("email" to it.email.trim().take(120), "role" to it.roleEnum.name)
            }
            ref.update(
                mapOf(
                    "collaborators" to payload,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("projects").document(projectId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addTemplate(
        name: String,
        title: String,
        description: String,
        priority: TaskPriority,
        tags: List<String>,
        subtasks: List<SubTask>,
        recurrence: RecurrenceRule,
        estimatedMinutes: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanTitle = title.trim().take(140)
            require(cleanName.isNotEmpty() && cleanTitle.isNotEmpty())
            val ref = db.collection("users").document(uid).collection("templates").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "title" to cleanTitle,
                    "description" to description.trim().take(2000),
                    "priority" to priority.name,
                    "tags" to tags.map { it.trim().take(30) }.filter { it.isNotEmpty() }.take(10),
                    "subtasks" to subtasks.take(25).map {
                        mapOf("id" to it.id.ifBlank { UUID.randomUUID().toString().take(8) }, "title" to it.title.trim().take(120), "done" to false)
                    },
                    "recurrence" to recurrence.name,
                    "estimatedMinutes" to estimatedMinutes.coerceIn(5L, 480L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTemplate(templateId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/templates/$templateId"
        return try {
            val uid = requireUserId()
            require(templateId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("templates").document(templateId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun dispatchWebhook(
        webhookUrl: String,
        eventName: String,
        taskTitle: String,
        taskId: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = webhookUrl.trim()
            require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "URL de webhook invalide (http/https requis)."
            }
            val payload = JSONObject().apply {
                put("event", eventName)
                put("taskId", taskId)
                put("title", taskTitle)
                put("timestamp", System.currentTimeMillis())
                put("source", "gestionnaire-de-taches-android")
            }.toString()

            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) Result.success(code)
            else Result.failure(IllegalStateException("Webhook HTTP $code"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportTasksAsJson(tasks: List<TaskItem>): String {
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("description", t.description)
                    put("status", t.status)
                    put("priority", t.priority)
                    put("projectId", t.projectId)
                    put("tags", JSONArray(t.tags))
                    put("subtasks", JSONArray(t.subtasks.map { s ->
                        JSONObject().put("title", s.title).put("done", s.done)
                    }))
                    put("assignees", JSONArray(t.assignees))
                    t.dueDateEpochMs?.let { put("dueDateEpochMs", it) }
                    t.gitUrl?.let { put("gitUrl", it) }
                    put("recurrence", t.recurrence)
                    put("estimatedMinutes", t.estimatedMinutes)
                }
            )
        }
        return JSONObject().put("version", 1).put("tasks", arr).toString(2)
    }

    fun exportTasksAsCsv(tasks: List<TaskItem>): String {
        val sb = StringBuilder("title,description,status,priority,projectId,tags,estimatedMinutes,gitUrl\n")
        tasks.forEach { t ->
            fun esc(s: String) = "\"" + s.replace("\"", "\"\"").replace("\n", "\\n") + "\""
            sb.append(esc(t.title)).append(',')
                .append(esc(t.description)).append(',')
                .append(esc(t.status)).append(',')
                .append(esc(t.priority)).append(',')
                .append(esc(t.projectId)).append(',')
                .append(esc(t.tags.joinToString(";"))).append(',')
                .append(t.estimatedMinutes).append(',')
                .append(esc(t.gitUrl ?: ""))
                .append('\n')
        }
        return sb.toString()
    }

    suspend fun importTasksFromRaw(rawContent: String): Result<Int> {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Fichier vide."))
        var count = 0
        return try {
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                val arr = if (trimmed.startsWith("{")) {
                    JSONObject(trimmed).optJSONArray("tasks") ?: JSONArray()
                } else {
                    JSONArray(trimmed)
                }
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title", obj.optString("name", "")).trim()
                    if (title.isEmpty()) continue
                    val desc = obj.optString("description", obj.optString("desc", ""))
                    val status = TaskStatus.fromRaw(obj.optString("status", "TODO").uppercase())
                    val priority = TaskPriority.fromRaw(obj.optString("priority", "MEDIUM").uppercase())
                    val tagsArr = obj.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArr != null) {
                            for (j in 0 until tagsArr.length()) add(tagsArr.optString(j))
                        }
                    }
                    val est = obj.optLong("estimatedMinutes", 30L).coerceIn(5L, 480L)
                    val git = obj.optString("gitUrl", "").takeIf { it.isNotBlank() }
                    val res = addTask(
                        title = title,
                        description = desc,
                        status = status,
                        priority = priority,
                        tags = tags,
                        gitUrl = git,
                        estimatedMinutes = est
                    )
                    if (res.isSuccess) count++
                }
            } else {
                // CSV (compatible with our export as well as Trello/Jira CSV headers)
                val lines = trimmed.lines().filter { it.isNotBlank() }
                if (lines.size < 2) return Result.failure(IllegalArgumentException("CSV sans lignes de données."))
                val headers = parseCsvLine(lines.first()).map { it.lowercase().trim() }
                val titleIdx = headers.indexOfFirst { it in listOf("title", "titre", "name", "summary", "card name") }.coerceAtLeast(0)
                val descIdx = headers.indexOfFirst { it in listOf("description", "desc", "notes") }
                val statusIdx = headers.indexOfFirst { it in listOf("status", "statut", "list name") }
                val prioIdx = headers.indexOfFirst { it in listOf("priority", "priorité", "priorite") }
                val tagsIdx = headers.indexOfFirst { it in listOf("tags", "labels", "étiquettes") }

                for (line in lines.drop(1)) {
                    val cols = parseCsvLine(line)
                    val title = cols.getOrNull(titleIdx)?.trim().orEmpty()
                    if (title.isEmpty()) continue
                    val desc = cols.getOrNull(descIdx)?.replace("\\n", "\n").orEmpty()
                    val statusRaw = cols.getOrNull(statusIdx)?.uppercase().orEmpty()
                    val status = when {
                        "DONE" in statusRaw || "TERMIN" in statusRaw -> TaskStatus.DONE
                        "PROGRESS" in statusRaw || "COURS" in statusRaw -> TaskStatus.IN_PROGRESS
                        "HOLD" in statusRaw || "ATTENTE" in statusRaw -> TaskStatus.ON_HOLD
                        else -> TaskStatus.TODO
                    }
                    val prioRaw = cols.getOrNull(prioIdx)?.uppercase().orEmpty()
                    val prio = when {
                        "HIGH" in prioRaw || "HAUT" in prioRaw || "URG" in prioRaw -> TaskPriority.HIGH
                        "LOW" in prioRaw || "BASS" in prioRaw -> TaskPriority.LOW
                        else -> TaskPriority.MEDIUM
                    }
                    val tags = cols.getOrNull(tagsIdx)
                        ?.split(";", ",")
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() }
                        .orEmpty()

                    val res = addTask(
                        title = title,
                        description = desc,
                        status = status,
                        priority = prio,
                        tags = tags
                    )
                    if (res.isSuccess) count++
                }
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    cur.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                result.add(cur.toString())
                cur.clear()
            } else {
                cur.append(c)
            }
            i++
        }
        result.add(cur.toString())
        return result
    }

    private fun computeNextRecurrenceDueMs(currentDueMs: Long?, rule: RecurrenceRule): Long {
        val base = currentDueMs ?: System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = base }
        when (rule) {
            RecurrenceRule.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RecurrenceRule.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RecurrenceRule.MONTHLY -> cal.add(Calendar.MONTH, 1)
            RecurrenceRule.NONE -> Unit
        }
        return cal.timeInMillis
    }
}
