package oblivion.v2.feature.deadman

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import oblivion.v2.core.deadman.DeadmanConfig
import oblivion.v2.core.deadman.DeadmanConfigStore
import oblivion.v2.core.deadman.DeadmanScheduler
import oblivion.v2.core.wipe.WipeGateway
import java.util.concurrent.TimeUnit
import javax.inject.Inject

enum class IntervalUnit(val millisPerUnit: Long) {
    HOURS(TimeUnit.HOURS.toMillis(1)),
    DAYS(TimeUnit.DAYS.toMillis(1)),
}

@HiltViewModel
class DeadmanViewModel @Inject constructor(
    app: Application,
    private val store: DeadmanConfigStore,
    private val wipeGateway: WipeGateway,
) : AndroidViewModel(app) {
    val config: StateFlow<DeadmanConfig> = store.config

    fun isAdminActive(): Boolean = wipeGateway.isAdminActive()

    /** The interval in milliseconds, or null if [value] is outside the allowed range. */
    fun intervalMillis(unit: IntervalUnit, value: Long?): Long? {
        if (value == null || value <= 0) return null
        val millis = value * unit.millisPerUnit
        return millis.takeIf { it in DeadmanConfig.MIN_INTERVAL_MS..DeadmanConfig.MAX_INTERVAL_MS }
    }

    /**
     * Switches the Inactivity Wipe on (or applies a new interval) and starts a
     * fresh countdown. Interval and switch change together on purpose, see
     * [DeadmanConfigStore.activate].
     */
    fun activate(intervalMillis: Long) {
        store.activate(intervalMillis)
        DeadmanScheduler.reschedule(getApplication(), reason = "Eingestellt in der App")
    }

    fun deactivate() {
        store.deactivate()
        DeadmanScheduler.reschedule(getApplication(), reason = "Eingestellt in der App")
    }

    /** Unit and number to show in the input field for the stored interval. */
    fun initialDraft(config: DeadmanConfig): Pair<IntervalUnit, Long> {
        val days = TimeUnit.MILLISECONDS.toDays(config.intervalMs)
        return if (config.intervalMs % IntervalUnit.DAYS.millisPerUnit == 0L && days >= 1) {
            IntervalUnit.DAYS to days
        } else {
            IntervalUnit.HOURS to TimeUnit.MILLISECONDS.toHours(config.intervalMs).coerceAtLeast(1L)
        }
    }

    fun valueFor(unit: IntervalUnit, config: DeadmanConfig): Long =
        (config.intervalMs / unit.millisPerUnit).coerceAtLeast(1L)
}
