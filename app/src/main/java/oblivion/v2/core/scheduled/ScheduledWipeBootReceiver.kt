package oblivion.v2.core.scheduled

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import oblivion.v2.core.boot.BootEvents
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog

/**
 * Sets the Scheduled Wipe up again after a restart or an app update (alarms are
 * forgotten in both cases). directBootAware: it runs on LOCKED_BOOT_COMPLETED,
 * before the first unlock. If the planned time passed while the phone was off,
 * the alarm is armed in the past and fires immediately.
 */
class ScheduledWipeBootReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootEntryPoint {
        fun scheduledWipeStore(): ScheduledWipeStore
    }

    override fun onReceive(context: Context, intent: Intent) {
        val description = BootEvents.describe(intent.action) ?: return
        OLog.event(Feature.SCHEDULED, description)
        try {
            val entryPoint = EntryPointAccessors.fromApplication(context.applicationContext, BootEntryPoint::class.java)
            ScheduledWipeScheduler.rearmFromStore(context, entryPoint.scheduledWipeStore(), reason = description)
        } catch (t: Throwable) {
            OLog.error(Feature.SCHEDULED, "Neustart: Einrichtung fehlgeschlagen", t)
        }
    }
}
