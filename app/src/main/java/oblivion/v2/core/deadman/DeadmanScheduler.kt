package oblivion.v2.core.deadman

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.UserManager
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import oblivion.v2.core.alarm.AlarmArmer
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.LogText
import oblivion.v2.core.log.OLog
import java.util.concurrent.TimeUnit

/**
 * Schedules the Inactivity Wipe in two layers:
 *
 *  1. An EXACT alarm at the deadline (last unlock + interval). It makes the wipe
 *     land on time and works in Doze, in battery-saver mode and before the first
 *     unlock (the receivers are directBootAware, the settings live in
 *     device-protected storage).
 *  2. A periodic WorkManager job (every 15 min) as a coarse safety net for phone
 *     makers that kill exact alarms. WorkManager does not run before the first
 *     unlock; layer 1 covers that window.
 *
 * [reschedule] is the single entry point: it reads the current settings and sets
 * up or removes both layers. Call it after every change and on restart / update.
 */
object DeadmanScheduler {
    private const val UNIQUE_WORK_NAME = "oblivion.deadman.periodic"
    private const val REQUEST_CODE = 0x0DEA_D000

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DeadmanSchedulerEntryPoint {
        fun deadmanConfigStore(): DeadmanConfigStore
    }

    /**
     * @param reason who asked, in plain German (goes to the log)
     * @param armOverdue when false, a deadline that is already over is NOT armed
     *        again. Used at process start so that an alarm which just woke the
     *        process does not schedule itself a second time.
     */
    fun reschedule(context: Context, reason: String, armOverdue: Boolean = true) {
        val appContext = context.applicationContext
        val config = try {
            EntryPointAccessors.fromApplication(appContext, DeadmanSchedulerEntryPoint::class.java)
                .deadmanConfigStore()
                .load()
        } catch (t: Throwable) {
            OLog.error(Feature.DEADMAN, "Einstellungen konnten nicht gelesen werden ($reason)", t)
            return
        }

        if (!config.isReady()) {
            OLog.notReady(Feature.DEADMAN, "$reason: Schalter ist aus, kein Wecker nötig")
            cancel(appContext)
            return
        }

        OLog.event(
            Feature.DEADMAN,
            "$reason: Frist prüfen – Löschung am ${LogText.timeWithDistance(config.deadlineMs)}, wenn bis dahin nicht entsperrt wird",
        )
        scheduleWorker(appContext)
        if (config.deadlineMs > System.currentTimeMillis() || armOverdue) {
            AlarmArmer.arm(appContext, Feature.DEADMAN, config.deadlineMs, buildPendingIntent(appContext))
        } else {
            OLog.warn(Feature.DEADMAN, "Frist ist schon abgelaufen; Wecker wird hier nicht neu gestellt")
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        AlarmArmer.cancel(appContext, Feature.DEADMAN, buildPendingIntent(appContext))
        try {
            WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        } catch (t: Throwable) {
            // Expected before the first unlock: WorkManager is not available yet.
            OLog.event(Feature.DEADMAN, "Hintergrund-Prüfung konnte nicht entfernt werden (vor dem ersten Entsperren normal)")
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DeadmanReceiver::class.java).apply {
            action = DeadmanReceiver.ACTION_FIRE
            setPackage(context.packageName)
        }
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun scheduleWorker(context: Context) {
        val unlocked = runCatching { context.getSystemService(UserManager::class.java)?.isUserUnlocked }
            .getOrNull() != false
        if (!unlocked) {
            // Before the first unlock WorkManager cannot run yet; it is set up
            // again by the BOOT_COMPLETED broadcast after the unlock.
            OLog.event(Feature.DEADMAN, "Hintergrund-Prüfung noch nicht möglich (vor dem ersten Entsperren); der Wecker deckt diese Zeit ab")
            return
        }
        try {
            val request = PeriodicWorkRequestBuilder<DeadmanWorker>(15, TimeUnit.MINUTES)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
            OLog.ready(Feature.DEADMAN, "Hintergrund-Prüfung alle 15 Min. eingerichtet (Absicherung zum Wecker)")
        } catch (t: Throwable) {
            OLog.error(Feature.DEADMAN, "Hintergrund-Prüfung konnte nicht eingerichtet werden", t)
        }
    }
}
