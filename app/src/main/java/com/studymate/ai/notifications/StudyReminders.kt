package com.studymate.ai.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.studymate.ai.MainActivity
import com.studymate.ai.R
import com.studymate.ai.data.repository.SettingsRepository
import com.studymate.ai.model.AppSettings
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Schedules one repeating daily reminder with [AlarmManager].
 *
 * A plain alarm is used instead of a background-job library: the app needs one
 * notification per day, and this keeps the build free of extra dependencies.
 * Android drops alarms on reboot, so [BootReceiver] re-arms them, and the
 * settings screen re-arms them on every change.
 */
object ReminderScheduler {

    private const val REQUEST_CODE = 1001
    private const val ACTION_REMIND = "com.studymate.ai.action.STUDY_REMINDER"

    /** Applies [settings]: schedules the alarm, or cancels it when reminders are off. */
    fun sync(context: Context, settings: AppSettings) {
        if (settings.remindersEnabled && settings.anyReminderTypeEnabled) {
            schedule(context, settings.reminderHour, settings.reminderMinute)
        } else {
            cancel(context)
        }
    }

    private fun schedule(context: Context, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = nextOccurrence(hour, minute)
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                AlarmManager.INTERVAL_DAY,
                pendingIntent(context),
            )
        }
    }

    private fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(pendingIntent(context)) }
    }

    /** Today at [hour]:[minute], or tomorrow when that moment has already passed. */
    private fun nextOccurrence(hour: Int, minute: Int): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
    }.timeInMillis

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** True when the app is allowed to post notifications on this Android version. */
    fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
}

/**
 * Fires at the reminder time, re-reads the settings, and posts a notification
 * whose text depends on which reminder types the user left switched on.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val settings = runBlocking {
            runCatching { SettingsRepository(context).settings.first() }.getOrNull()
        } ?: return

        if (!settings.remindersEnabled || !settings.anyReminderTypeEnabled) return
        if (!ReminderScheduler.canPostNotifications(context)) return

        val lines = buildList {
            if (settings.studyReminders) add(context.getString(R.string.reminder_study_line))
            if (settings.quizReminders) add(context.getString(R.string.reminder_quiz_line))
            if (settings.dailyLearningTips) add(context.getString(R.string.reminder_tips_line))
        }
        if (lines.isEmpty()) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
            )
        }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(lines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    private companion object {
        const val CHANNEL_ID = "study_reminders"
        const val NOTIFICATION_ID = 2001
    }
}

/** Re-arms the daily alarm after the phone restarts. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val settings = runBlocking {
            runCatching { SettingsRepository(context).settings.first() }.getOrNull()
        } ?: return
        ReminderScheduler.sync(context, settings)
    }
}
