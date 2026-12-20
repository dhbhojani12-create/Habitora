package com.habitora.app.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId

/**
 * Reads how long the phone was used, using Android's Usage Access permission.
 * Everything stays on-device; nothing is uploaded.
 */
class ScreenTimeReader(private val context: Context) {

    fun hasPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Minutes of screen use since midnight, or null without permission. */
    fun minutesToday(): Int? {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        return minutesBetween(start, System.currentTimeMillis())
    }

    /** Minutes of screen use on a full past [date], or null if unavailable. */
    fun minutesForDay(date: LocalDate): Int? {
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return minutesBetween(start, end)
    }

    @Suppress("DEPRECATION")
    private fun minutesBetween(start: Long, end: Long): Int? {
        if (!hasPermission()) return null
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = manager.queryEvents(start, end) ?: return null

        val ignored = launcherPackages() + context.packageName
        // Activity resume (1) / pause (2): same values as MOVE_TO_FOREGROUND / MOVE_TO_BACKGROUND.
        val resumedAt = HashMap<String, Long>()
        var totalMs = 0L
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg in ignored) continue
            val key = pkg + "/" + (event.className ?: "")
            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> resumedAt[key] = event.timeStamp
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    val from = resumedAt.remove(key)
                    if (from != null) totalMs += (event.timeStamp - from).coerceAtLeast(0)
                }
            }
        }
        // Anything still open counts up to the end of the window (or now).
        val cap = minOf(end, System.currentTimeMillis())
        resumedAt.values.forEach { totalMs += (cap - it).coerceAtLeast(0) }
        return (totalMs / 60_000).toInt()
    }

    private fun launcherPackages(): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return context.packageManager.queryIntentActivities(home, 0)
            .map { it.activityInfo.packageName }
            .toSet()
    }

    companion object {
        fun settingsIntent(context: Context): Intent =
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        fun format(minutes: Int): String {
            val m = minutes.coerceAtLeast(0)
            return when {
                m < 60 -> "${m}m"
                m % 60 == 0 -> "${m / 60}h"
                else -> "${m / 60}h ${m % 60}m"
            }
        }
    }
}
