package oblivion.v2.core.scheduled

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import oblivion.v2.core.alarm.AlarmArmer
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog

/**
 * Sets / removes the one-shot alarm of the Scheduled Wipe. The alarm survives
 * Doze and battery saver (see [AlarmArmer]); it does NOT survive a restart or an
 * app update by itself, which is why [ScheduledWipeBootReceiver] sets it again.
 */
object ScheduledWipeScheduler {
    private const val REQUEST_CODE = 0xDEAD_C0DE.toInt()

    fun arm(context: Context, wipeAtMs: Long) {
        val appContext = context.applicationContext
        AlarmArmer.arm(appContext, Feature.SCHEDULED, wipeAtMs, buildPendingIntent(appContext))
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        AlarmArmer.cancel(appContext, Feature.SCHEDULED, buildPendingIntent(appContext))
    }

    /**
     * Brings the alarm in line with what is stored. Used after a restart, after
     * an app update and at process start.
     *
     * @param reason who asked, in plain German (goes to the log)
     * @param armOverdue when false (process start), a plan that is already in the
     *        past is left alone, so an alarm that just woke the process does not
     *        schedule itself again.
     */
    fun rearmFromStore(context: Context, store: ScheduledWipeStore, reason: String, armOverdue: Boolean = true) {
        val config = store.load()
        if (!config.isPlanned) {
            OLog.notReady(Feature.SCHEDULED, "$reason: keine Löschung geplant")
            return
        }
        val inFuture = config.wipeAtMs > System.currentTimeMillis()
        if (inFuture || armOverdue) {
            arm(context, config.wipeAtMs)
        } else {
            OLog.warn(Feature.SCHEDULED, "$reason: geplante Zeit ist schon vorbei; Wecker wird hier nicht neu gestellt")
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ScheduledWipeReceiver::class.java).apply {
            action = ScheduledWipeReceiver.ACTION_FIRE
            setPackage(context.packageName)
        }
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
