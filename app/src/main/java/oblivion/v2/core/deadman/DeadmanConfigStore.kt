package oblivion.v2.core.deadman

import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.LogText
import oblivion.v2.core.log.OLog
import oblivion.v2.core.log.SecLog
import oblivion.v2.core.prefs.SecurePrefs

class DeadmanConfigStore(private val securePrefs: SecurePrefs) {
    private val prefs get() = securePrefs.prefs

    private val _config = MutableStateFlow(load())
    val config: StateFlow<DeadmanConfig> = _config.asStateFlow()

    fun load(): DeadmanConfig = DeadmanConfig(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        intervalMs = prefs.getLong(KEY_INTERVAL_MS, DeadmanConfig.DEFAULT_INTERVAL_MS),
        lastUnlockMs = prefs.getLong(KEY_LAST_UNLOCK_MS, 0L),
    )

    /**
     * Switches the Inactivity Wipe on with the given interval and starts the
     * countdown NOW, in one step.
     *
     * Interval and switch are deliberately changed together and never one at a
     * time: a shortened interval applied to an already running countdown can be
     * expired immediately and would wipe the phone on the spot.
     */
    fun activate(intervalMs: Long) {
        try {
            val safeInterval = intervalMs.coerceIn(DeadmanConfig.MIN_INTERVAL_MS, DeadmanConfig.MAX_INTERVAL_MS)
            prefs.edit {
                putBoolean(KEY_ENABLED, true)
                putLong(KEY_INTERVAL_MS, safeInterval)
                putLong(KEY_LAST_UNLOCK_MS, System.currentTimeMillis())
            }
            _config.value = load()
            OLog.switchedOn(
                Feature.DEADMAN,
                "Zeitraum ${safeInterval / 3_600_000} Std., Löschung am ${LogText.timeWithDistance(_config.value.deadlineMs)}",
            )
        } catch (t: Throwable) {
            SecLog.e(TAG, "activate threw", t)
        }
    }

    fun deactivate() {
        try {
            prefs.edit { putBoolean(KEY_ENABLED, false) }
            _config.value = load()
            OLog.switchedOff(Feature.DEADMAN)
        } catch (t: Throwable) {
            SecLog.e(TAG, "deactivate threw", t)
        }
    }

    /** The owner unlocked the phone (or opened Oblivion): the countdown starts again. */
    fun restartCountdown(reason: String) {
        try {
            prefs.edit { putLong(KEY_LAST_UNLOCK_MS, System.currentTimeMillis()) }
            _config.value = load()
            if (_config.value.enabled) {
                OLog.event(
                    Feature.DEADMAN,
                    "$reason: Countdown startet neu, Löschung frühestens am ${LogText.time(_config.value.deadlineMs)}",
                )
            }
        } catch (t: Throwable) {
            SecLog.e(TAG, "restartCountdown threw", t)
        }
    }

    private companion object {
        private const val TAG = "DeadmanConfigStore"
        private const val KEY_ENABLED = "deadman.enabled"
        private const val KEY_INTERVAL_MS = "deadman.interval_ms"

        // Name kept from earlier versions so existing settings survive an update.
        private const val KEY_LAST_UNLOCK_MS = "deadman.last_checkin_ms"
    }
}
