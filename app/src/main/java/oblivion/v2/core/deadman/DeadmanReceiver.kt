package oblivion.v2.core.deadman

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
 * Fires when the Inactivity Wipe reaches its deadline. Declared directBootAware,
 * so it also runs on a phone that was restarted and not yet unlocked.
 *
 * Safety: the settings are checked again here. A stale or early alarm (the owner
 * unlocked in the meantime, Doze nudged it) never wipes; it sets the alarm again
 * for the real deadline.
 */
class DeadmanReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DeadmanReceiverEntryPoint {
        fun deadmanConfigStore(): DeadmanConfigStore
        fun wipeGateway(): WipeGateway
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        OLog.triggered(Feature.DEADMAN, "Wecker der Inaktivitäts-Löschung hat geklingelt · ${DeviceState.describe(context)}")

        try {
            val entryPoint = EntryPointAccessors.fromApplication(
                context.applicationContext,
                DeadmanReceiverEntryPoint::class.java,
            )
            val config = entryPoint.deadmanConfigStore().load()

            if (!config.isReady()) {
                OLog.decideKeep(Feature.DEADMAN, "der Schalter ist aus")
                return
            }
            if (!config.isExpired()) {
                OLog.decideKeep(
                    Feature.DEADMAN,
                    "Frist noch nicht erreicht (noch ${LogText.duration(config.remainingMs())}), Wecker wird neu gestellt",
                )
                DeadmanScheduler.reschedule(context.applicationContext, reason = "Wecker zu früh")
                return
            }

            val gateway = entryPoint.wipeGateway()
            if (!gateway.isAdminActive()) {
                OLog.decideKeep(Feature.DEADMAN, "Frist abgelaufen, aber der Geräteadmin fehlt – es kann nicht gelöscht werden", problem = true)
                return
            }

            OLog.decideWipe(Feature.DEADMAN, "Frist abgelaufen (Wecker)")
            gateway.wipeNow(reason = "Inaktivitäts-Frist (Wecker)")
        } catch (t: Throwable) {
            OLog.error(Feature.DEADMAN, "Wecker konnte nicht verarbeitet werden", t)
        }
    }

    companion object {
        const val ACTION_FIRE = "oblivion.v2.action.DEADMAN_FIRE"
    }
}
