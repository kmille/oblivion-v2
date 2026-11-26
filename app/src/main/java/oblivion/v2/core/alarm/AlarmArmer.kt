package oblivion.v2.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.LogText
import oblivion.v2.core.log.OLog

/**
 * Arms the wall-clock alarms of the two timed triggers (Inactivity Wipe,
 * Scheduled Wipe) in one place, so both behave and log identically.
 *
 *  - `setExactAndAllowWhileIdle(RTC_WAKEUP)`: fires on the exact instant, also in
 *    Doze and in battery-saver mode, wakes the CPU, works before the first unlock.
 *  - If the exact-alarm permission is missing (Android 12+ can refuse it), it
 *    falls back to `setAndAllowWhileIdle`: possibly a few minutes late, but still
 *    armed. "Late" beats "never".
 */
object AlarmArmer {
    enum class Result { EXACT, INEXACT_FALLBACK, FAILED }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun arm(context: Context, feature: Feature, atMs: Long, pendingIntent: PendingIntent): Result {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        if (alarmManager == null) {
            OLog.error(feature, "Wecker kann nicht gestellt werden (kein AlarmManager)")
            return Result.FAILED
        }
        return try {
            val result = if (canScheduleExact(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pendingIntent)
                Result.EXACT
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pendingIntent)
                Result.INEXACT_FALLBACK
            }
            OLog.ready(feature, "Wecker gestellt für ${LogText.timeWithDistance(atMs)}")
            if (result == Result.INEXACT_FALLBACK) {
                OLog.warn(feature, "Genaue Wecker sind nicht erlaubt: Auslösung kann einige Minuten zu spät kommen")
            }
            result
        } catch (t: Throwable) {
            OLog.error(feature, "Wecker konnte nicht gestellt werden", t)
            Result.FAILED
        }
    }

    /** Removes the alarm. Silent on purpose; the caller logs why. */
    fun cancel(context: Context, feature: Feature, pendingIntent: PendingIntent) {
        try {
            context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent)
        } catch (t: Throwable) {
            OLog.error(feature, "Wecker konnte nicht entfernt werden", t)
        }
    }
}
