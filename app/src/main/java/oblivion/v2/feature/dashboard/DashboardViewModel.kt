package oblivion.v2.feature.dashboard

import android.app.Application
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import oblivion.v2.core.alarm.AlarmArmer
import oblivion.v2.core.deadman.DeadmanConfig
import oblivion.v2.core.deadman.DeadmanConfigStore
import oblivion.v2.core.debug.DebugMode
import oblivion.v2.core.guard.GuardConfig
import oblivion.v2.core.guard.GuardConfigStore
import oblivion.v2.core.scheduled.ScheduledWipeConfig
import oblivion.v2.core.scheduled.ScheduledWipeStore
import oblivion.v2.core.system.SystemCheckHelper
import oblivion.v2.core.wipe.WipeGateway
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    app: Application,
    private val wipeGateway: WipeGateway,
    private val systemCheck: SystemCheckHelper,
    guardStore: GuardConfigStore,
    deadmanStore: DeadmanConfigStore,
    scheduledStore: ScheduledWipeStore,
) : AndroidViewModel(app) {
    val guardConfig: StateFlow<GuardConfig> = guardStore.config
    val deadmanConfig: StateFlow<DeadmanConfig> = deadmanStore.config
    val scheduledConfig: StateFlow<ScheduledWipeConfig> = scheduledStore.config

    private val _adminActive = MutableStateFlow(wipeGateway.isAdminActive())
    val adminActive: StateFlow<Boolean> = _adminActive.asStateFlow()

    private val _pinPrivacyOk = MutableStateFlow(systemCheck.isEnhancedPinPrivacyDisabled())
    val pinPrivacyOk: StateFlow<Boolean> = _pinPrivacyOk.asStateFlow()

    private val _batteryOk = MutableStateFlow(isBatteryOptimizationIgnored())
    /** `true` when Oblivion is exempt from battery optimisation (recommended). */
    val batteryOk: StateFlow<Boolean> = _batteryOk.asStateFlow()

    private val _exactAlarmOk = MutableStateFlow(AlarmArmer.canScheduleExact(app))
    val exactAlarmOk: StateFlow<Boolean> = _exactAlarmOk.asStateFlow()

    private val _dryRun = MutableStateFlow(DebugMode.isDryRun(app))
    /** Debug builds only: wipes are logged instead of executed. */
    val dryRun: StateFlow<Boolean> = _dryRun.asStateFlow()

    private fun isBatteryOptimizationIgnored(): Boolean = runCatching {
        val app = getApplication<Application>()
        app.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(app.packageName) ?: true
    }.getOrDefault(true)

    fun refreshAdminState() {
        _batteryOk.value = isBatteryOptimizationIgnored()
        _exactAlarmOk.value = AlarmArmer.canScheduleExact(getApplication())
        _dryRun.value = DebugMode.isDryRun(getApplication())
        _adminActive.value = wipeGateway.isAdminActive()
        _pinPrivacyOk.value = systemCheck.isEnhancedPinPrivacyDisabled()
    }

    fun requestAdminIntent() = wipeGateway.requestAdminIntent()

    val adminComponentName: String =
        wipeGateway.adminComponentName().flattenToShortString()
}
