package oblivion.v2.feature.scheduled

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import oblivion.v2.core.alarm.AlarmArmer
import oblivion.v2.core.scheduled.ScheduledWipeConfig
import oblivion.v2.core.scheduled.ScheduledWipeScheduler
import oblivion.v2.core.scheduled.ScheduledWipeStore
import oblivion.v2.core.wipe.WipeGateway
import javax.inject.Inject

@HiltViewModel
class ScheduledWipeViewModel @Inject constructor(
    app: Application,
    private val store: ScheduledWipeStore,
    private val wipeGateway: WipeGateway,
) : AndroidViewModel(app) {
    val config: StateFlow<ScheduledWipeConfig> = store.config

    fun isAdminActive(): Boolean = wipeGateway.isAdminActive()

    fun canScheduleExactAlarms(): Boolean = AlarmArmer.canScheduleExact(getApplication())

    /** Plans the wipe. Refused without the device-admin right or for a time in the past. */
    fun arm(wipeAtMs: Long) {
        if (wipeAtMs <= System.currentTimeMillis() || !isAdminActive()) return
        store.saveArmed(wipeAtMs)
        ScheduledWipeScheduler.arm(getApplication(), wipeAtMs)
    }

    /** Cancels the plan. The screen only calls this after a successful biometric / PIN check. */
    fun disarmAfterAuth() {
        ScheduledWipeScheduler.cancel(getApplication())
        store.clear()
    }
}
