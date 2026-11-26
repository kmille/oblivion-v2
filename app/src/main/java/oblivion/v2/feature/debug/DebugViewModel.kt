package oblivion.v2.feature.debug

import android.app.Application
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import oblivion.v2.core.deadman.DeadmanConfig
import oblivion.v2.core.deadman.DeadmanConfigStore
import oblivion.v2.core.guard.GuardConfig
import oblivion.v2.core.guard.GuardConfigStore
import oblivion.v2.core.scheduled.ScheduledWipeConfig
import oblivion.v2.core.scheduled.ScheduledWipeStore
import oblivion.v2.core.wipe.WipeGateway
import javax.inject.Inject

/** Snapshot of everything the "current state" card shows. */
data class DebugState(
    val adminActive: Boolean,
    val guard: GuardConfig,
    val deadman: DeadmanConfig,
    val scheduled: ScheduledWipeConfig,
    val batteryExempt: Boolean,
)

@HiltViewModel
class DebugViewModel @Inject constructor(
    app: Application,
    private val guardStore: GuardConfigStore,
    private val deadmanStore: DeadmanConfigStore,
    private val scheduledStore: ScheduledWipeStore,
    private val wipeGateway: WipeGateway,
) : AndroidViewModel(app) {

    fun snapshot(): DebugState {
        val app = getApplication<Application>()
        val batteryExempt = runCatching {
            app.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(app.packageName)
        }.getOrNull() ?: false
        return DebugState(
            adminActive = wipeGateway.isAdminActive(),
            guard = guardStore.load(),
            deadman = deadmanStore.load(),
            scheduled = scheduledStore.load(),
            batteryExempt = batteryExempt,
        )
    }
}
