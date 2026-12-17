package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.UserPreferencesRepository
import java.util.Calendar

private const val CHANNEL_STANDARD_ID = "task_reminders_standard_v2"
private const val CHANNEL_STANDARD_NAME = "Rappels de tâches"
private const val CHANNEL_ALARM_ID = "task_alarms_v2_channel"
private const val CHANNEL_ALARM_NAME = "Alarmes de tâches"

private const val EXTRA_TASK_ID = "extra_task_id"
private const val EXTRA_TASK_TITLE = "extra_task_title"
private const val EXTRA_TASK_SUBTITLE = "extra_task_subtitle"
private const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

private const val ACTION_STOP_ALARM = "com.example.ACTION_STOP_ALARM"
private const val ACTION_SNOOZE_10M = "com.example.ACTION_SNOOZE_10M"

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        val title = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Échéance de tâche"
        val subtitle = intent.getStringExtra(EXTRA_TASK_SUBTITLE) ?: "Une tâche arrive bientôt à échéance."
        val (alarmMode, soundEnabled, vibrateEnabled) = UserPreferencesRepository.readAlarmPrefsSync(context)

        TaskReminderScheduler.postNotification(
            context = context,
            taskId = taskId,
            title = title,
            subtitle = subtitle,
            alarmMode = alarmMode,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled
        )
    }
}

class TaskAlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (notifId != 0) {
            manager.cancel(notifId)
        }

        if (intent.action == ACTION_SNOOZE_10M) {
            val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
            val title = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Rappel de tâche"
            val snoozeAtMs = System.currentTimeMillis() + 10 * 60_000L
            TaskReminderScheduler.scheduleExactTrigger(
                context = context,
                taskId = taskId,
                title = title,
                subtitle = "Alarme répétée (+10 min)",
                triggerAtMs = snoozeAtMs
            )
        }
    }
}

fun ensureNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val standardChannel = NotificationChannel(
            CHANNEL_STANDARD_ID,
            CHANNEL_STANDARD_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications standard pour vos rappels de tâches."
        }
        manager.createNotificationChannel(standardChannel)

        val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM_ID,
            CHANNEL_ALARM_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications critiques avec sonnerie type alarme et vibration."
            setSound(alarmSoundUri, alarmAudioAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 800)
            enableLights(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(alarmChannel)
    }
}

object TaskReminderScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun triggerTestAlarm(
        context: Context,
        alarmMode: Boolean,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean
    ) {
        postNotification(
            context = context,
            taskId = "test_alarm_${System.currentTimeMillis()}",
            title = if (alarmMode) "Alarme de test active" else "Rappel de test",
            subtitle = if (alarmMode) {
                "Notification mode Alarme prête pour vos échéances."
            } else {
                "Notification standard prête pour vos échéances."
            },
            alarmMode = alarmMode,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled
        )
    }

    fun postNotification(
        context: Context,
        taskId: String,
        title: String,
        subtitle: String,
        alarmMode: Boolean,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannels(context)
        val notifId = taskId.hashCode().let { if (it == 0) 1001 else it }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, TaskAlarmActionReceiver::class.java).apply {
            action = ACTION_STOP_ALARM
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, TaskAlarmActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_10M
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (alarmMode) CHANNEL_ALARM_ID else CHANNEL_STANDARD_ID
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(if (alarmMode) "⏰ $title" else title)
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (alarmMode) {
            builder
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(0, "Arrêter", stopPendingIntent)
                .addAction(0, "Répéter 10 min", snoozePendingIntent)

            if (soundEnabled) {
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                builder.setSound(alarmUri)
            } else {
                builder.setSilent(true)
            }
            if (vibrateEnabled) {
                builder.setVibrate(longArrayOf(0, 600, 300, 600, 300, 800))
            }
        } else {
            builder.setPriority(NotificationCompat.PRIORITY_DEFAULT)
        }

        val notification = builder.build()
        if (alarmMode && soundEnabled) {
            notification.flags = notification.flags or Notification.FLAG_INSISTENT
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notifId, notification)
    }

    fun scheduleReminder(
        context: Context,
        taskId: String,
        title: String,
        dueDateEpochMs: Long?,
        startTimeMinutes: Long?,
        reminderMinutesBefore: Long?
    ) {
        if (taskId.isBlank() || dueDateEpochMs == null || reminderMinutesBefore == null) {
            cancelReminder(context, taskId)
            return
        }

        val triggerAtMs = computeTriggerMillis(dueDateEpochMs, startTimeMinutes, reminderMinutesBefore)
        if (triggerAtMs <= System.currentTimeMillis()) {
            cancelReminder(context, taskId)
            return
        }

        val subtitle = if (reminderMinutesBefore == 0L) {
            "Échéance atteinte maintenant"
        } else {
            "Alarme prévue : échéance dans $reminderMinutesBefore min"
        }

        scheduleExactTrigger(context, taskId, title, subtitle, triggerAtMs)
    }

    fun scheduleExactTrigger(
        context: Context,
        taskId: String,
        title: String,
        subtitle: String,
        triggerAtMs: Long
    ) {
        ensureNotificationChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(
            context = context,
            taskId = taskId,
            title = title,
            subtitle = subtitle
        )

        val (alarmMode, _, _) = UserPreferencesRepository.readAlarmPrefsSync(context)

        try {
            if (alarmMode && canScheduleExactAlarms(context)) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMs, showIntent),
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            }
        } catch (se: SecurityException) {
            Log.w("TaskReminder", "Exact alarm not permitted, falling back: ${se.message}")
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            } catch (_: Exception) {
            }
        } catch (e: Exception) {
            Log.w("TaskReminder", "Unable to schedule reminder: ${e.message}")
        }
    }

    fun cancelReminder(context: Context, taskId: String) {
        if (taskId.isBlank()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context, taskId, "", "")
        alarmManager.cancel(pendingIntent)
    }

    private fun computeTriggerMillis(
        dueDateEpochMs: Long,
        startTimeMinutes: Long?,
        reminderMinutesBefore: Long
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dueDateEpochMs
            if (startTimeMinutes != null) {
                set(Calendar.HOUR_OF_DAY, (startTimeMinutes / 60).toInt().coerceIn(0, 23))
                set(Calendar.MINUTE, (startTimeMinutes % 60).toInt().coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
        return cal.timeInMillis - (reminderMinutesBefore * 60_000L)
    }

    private fun buildPendingIntent(
        context: Context,
        taskId: String,
        title: String,
        subtitle: String
    ): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
            putExtra(EXTRA_TASK_SUBTITLE, subtitle)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
