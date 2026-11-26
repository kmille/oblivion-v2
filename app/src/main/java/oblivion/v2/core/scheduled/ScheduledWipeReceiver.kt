package oblivion.v2.core.scheduled

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import oblivion.v2.core.log.DeviceState
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.LogText
import oblivion.v2.core.log.OLog
import oblivion.v2.core.wipe.WipeGateway

/**
 * Fires at the planned instant. directBootAware, so it also works on a phone
 * that was restarted and not yet unlocked.
 *
 * Safety: the stored plan is checked first. An alarm without a matching, enabled
 * plan (the user cancelled it, stale alarm) or one delivered clearly before its
 * time never wipes.
 */
class ScheduledWipeReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ScheduledWipeEntryPoint {
        fun wipeGateway(): WipeGateway
        fun scheduledWipeStore(): ScheduledWipeStore
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        OLog.triggered(Feature.SCHEDULED, "Wecker der geplanten Löschung hat geklingelt · ${DeviceState.describe(context)}")

        try {
            val entryPoint = EntryPointAccessors.fromApplication(
                context.applicationContext,
                ScheduledWipeEntryPoint::class.java,
            )
            val store = entryPoint.scheduledWipeStore()
            val config = store.load()

            if (!config.isPlanned) {
                OLog.decideKeep(Feature.SCHEDULED, "es ist keine Löschung geplant (abgebrochen oder alter Wecker)", problem = true)
                return
            }

            val earlyMs = config.wipeAtMs - System.currentTimeMillis()
            if (earlyMs > EARLY_TOLERANCE_MS) {
                OLog.decideKeep(
                    Feature.SCHEDULED,
                    "Wecker kam ${LogText.duration(earlyMs)} zu früh, er wird für ${LogText.time(config.wipeAtMs)} neu gestellt",
                    problem = true,
                )
                ScheduledWipeScheduler.arm(context.applicationContext, config.wipeAtMs)
                return
            }

            val gateway = entryPoint.wipeGateway()
            if (!gateway.isAdminActive()) {
                OLog.decideKeep(Feature.SCHEDULED, "Zeit erreicht, aber der Geräteadmin fehlt – es kann nicht gelöscht werden; der Plan wird verworfen", problem = true)
                store.clear()
                return
            }

            OLog.decideWipe(Feature.SCHEDULED, "geplante Zeit erreicht")
            gateway.wipeNow(reason = "Geplante Löschung")
            store.clear()
        } catch (t: Throwable) {
            OLog.error(Feature.SCHEDULED, "Wecker konnte nicht verarbeitet werden", t)
        }
    }

    companion object {
        const val ACTION_FIRE = "oblivion.v2.action.SCHEDULED_WIPE_FIRE"

        /** Doze can deliver an alarm a little early; anything beyond this is not our alarm. */
        private const val EARLY_TOLERANCE_MS = 60_000L
    }
}
