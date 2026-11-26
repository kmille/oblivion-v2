package oblivion.v2.core.deadman

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.LogText
import oblivion.v2.core.log.OLog
import oblivion.v2.core.wipe.WipeGateway

/**
 * Coarse safety net: about every 15 minutes it checks whether the Inactivity
 * Wipe deadline has passed and wipes if so. The exact alarm ([DeadmanReceiver])
 * is the primary mechanism; this worker only matters if a phone maker's battery
 * manager killed that alarm. It also re-arms the alarm if it went missing.
 *
 * Silent: no notification. Uses the Hilt EntryPoint pattern instead of the full
 * hilt-work integration.
 */
class DeadmanWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DeadmanEntryPoint {
        fun deadmanConfigStore(): DeadmanConfigStore
        fun wipeGateway(): WipeGateway
    }

    override suspend fun doWork(): Result {
        return try {
            val entryPoint = EntryPointAccessors.fromApplication(applicationContext, DeadmanEntryPoint::class.java)
            val config = entryPoint.deadmanConfigStore().load()

            if (!config.isReady()) return Result.success()

            OLog.event(Feature.DEADMAN, "Hintergrund-Prüfung: noch ${LogText.duration(config.remainingMs())} bis zur Frist")

            if (!config.isExpired()) {
                // Cheap self-healing: make sure the exact alarm is still set.
                DeadmanScheduler.reschedule(applicationContext, reason = "Hintergrund-Prüfung")
                return Result.success()
            }

            OLog.triggered(Feature.DEADMAN, "Hintergrund-Prüfung stellt fest: Frist ist abgelaufen")
            if (!entryPoint.wipeGateway().isAdminActive()) {
                OLog.decideKeep(Feature.DEADMAN, "Frist abgelaufen, aber der Geräteadmin fehlt – es kann nicht gelöscht werden", problem = true)
                return Result.success()
            }
            OLog.decideWipe(Feature.DEADMAN, "Frist abgelaufen (Hintergrund-Prüfung)")
            entryPoint.wipeGateway().wipeNow(reason = "Inaktivitäts-Frist (Hintergrund-Prüfung)")
            Result.success()
        } catch (t: Throwable) {
            OLog.error(Feature.DEADMAN, "Hintergrund-Prüfung fehlgeschlagen", t)
            Result.retry()
        }
    }
}
