package oblivion.v2.core.deadman

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import oblivion.v2.core.boot.BootEvents
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog

/**
 * Sets the Inactivity Wipe up again after a restart or an app update.
 *
 * Alarms do not survive a restart, and they are dropped when the app is updated.
 * directBootAware: it runs on LOCKED_BOOT_COMPLETED, i.e. before the first
 * unlock. The time the phone was off still counts, because the deadline is an
 * absolute wall-clock instant, not a countdown. A deadline that passed while the
 * phone was off fires immediately (the alarm is armed in the past).
 */
class DeadmanBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val description = BootEvents.describe(intent.action) ?: return
        OLog.event(Feature.DEADMAN, description)
        try {
            DeadmanScheduler.reschedule(context.applicationContext, reason = description)
        } catch (t: Throwable) {
            OLog.error(Feature.DEADMAN, "Neustart: Einrichtung fehlgeschlagen", t)
        }
    }
}
