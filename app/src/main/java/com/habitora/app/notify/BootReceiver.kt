package com.habitora.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.habitora.app.HabitoraApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Alarms are cleared on reboot, so re-arm every habit reminder. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as HabitoraApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.reminderScheduler.rescheduleAll(app.repository.activeHabits())
            } finally {
                pending.finish()
            }
        }
    }
}
