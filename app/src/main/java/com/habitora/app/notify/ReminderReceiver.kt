package com.habitora.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.habitora.app.HabitoraApp
import com.habitora.app.MainActivity
import com.habitora.app.R
import com.habitora.app.domain.Streaks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

object Notifications {
    const val CHANNEL_ID = "habit_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.channel_reminders_desc) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1)
        if (habitId < 0) return
        val app = context.applicationContext as HabitoraApp
        val pending = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_DONE -> {
                        app.repository.markDone(habitId, LocalDate.now().toEpochDay())
                        NotificationManagerCompat.from(context).cancel(habitId.toInt())
                    }
                    ACTION_SHOW -> show(context, app, habitId)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun show(context: Context, app: HabitoraApp, habitId: Long) {
        val habit = app.repository.getHabit(habitId) ?: return
        if (!habit.reminderEnabled || habit.archived) return

        // Always queue tomorrow's reminder first so a skipped notification never ends the chain.
        app.reminderScheduler.schedule(habit)

        val today = LocalDate.now()
        if (!Streaks.isScheduled(habit, today)) return

        // Skip the nudge if already finished today.
        val done = app.repository.isDone(habitId, today.toEpochDay())
        if (done) return

        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return

        Notifications.ensureChannel(context)

        val openApp = PendingIntent.getActivity(
            context,
            habitId.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val doneIntent = PendingIntent.getBroadcast(
            context,
            habitId.toInt() + DONE_REQUEST_OFFSET,
            Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_DONE
                putExtra(EXTRA_HABIT_ID, habitId)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val text = if (habit.note.isNotBlank()) habit.note else "Time for your habit — keep the streak going."
        val notification = NotificationCompat.Builder(context, Notifications.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("${habit.emoji} ${habit.name}")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .addAction(0, "Mark done", doneIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(habitId.toInt(), notification)
    }

    companion object {
        const val ACTION_SHOW = "com.habitora.app.action.SHOW_REMINDER"
        const val ACTION_DONE = "com.habitora.app.action.MARK_DONE"
        const val EXTRA_HABIT_ID = "habit_id"
        private const val DONE_REQUEST_OFFSET = 1_000_000
    }
}
