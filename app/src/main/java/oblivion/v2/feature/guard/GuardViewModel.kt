package oblivion.v2.feature.guard

import android.app.Application
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import androidx.lifecycle.AndroidViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import oblivion.v2.core.guard.DuressCodeRules
import oblivion.v2.core.guard.GuardAccessibilityService
import oblivion.v2.core.guard.GuardConfig
import oblivion.v2.core.guard.GuardConfigStore
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog
import oblivion.v2.core.system.SystemCheckHelper
import javax.inject.Inject

@HiltViewModel
class GuardViewModel @Inject constructor(
    app: Application,
    private val store: GuardConfigStore,
    private val systemCheck: SystemCheckHelper,
) : AndroidViewModel(app) {
    val config: StateFlow<GuardConfig> = store.config

    private val _accessibilityEnabled = MutableStateFlow(computeAccessibilityEnabled())
    val accessibilityEnabled: StateFlow<Boolean> = _accessibilityEnabled.asStateFlow()

    private val _showPasswordOk = MutableStateFlow(systemCheck.isShowPasswordEnabled())

    /** Android's "Show passwords" setting; only the duress PASSWORD needs it. */
    val showPasswordOk: StateFlow<Boolean> = _showPasswordOk.asStateFlow()

    fun refreshRuntimeState() {
        _accessibilityEnabled.value = computeAccessibilityEnabled()
        _showPasswordOk.value = systemCheck.isShowPasswordEnabled()
    }

    // --- Switches --------------------------------------------------------------

    fun setMasterEnabled(enabled: Boolean) {
        store.save(config.value.copy(masterEnabled = enabled))
    }

    fun setPinEnabled(enabled: Boolean) {
        val current = config.value
        if (enabled && !current.pin.configured) return
        store.save(current.copy(pin = current.pin.copy(enabled = enabled)))
    }

    fun setPasswordEnabled(enabled: Boolean) {
        val current = config.value
        if (enabled && !current.password.configured) return
        store.save(current.copy(password = current.password.copy(enabled = enabled)))
    }

    // --- Duress PIN / password -----------------------------------------------

    enum class Kind { PIN, PASSWORD }

    enum class SaveResult {
        SAVED,
        CLEARED,
        TOO_SHORT,

        /** The duress code equals, or is the ending of, the real unlock PIN / password. */
        ENDS_REAL_SECRET,

        /** The field for the real unlock PIN / password was left empty. */
        REAL_SECRET_MISSING,
    }

    /**
     * Saves a duress PIN or password; an empty [secret] removes it.
     *
     * Safety check against accidental wipes: the guard compares the LAST characters
     * typed on the lock screen with the duress code. If the duress code is the
     * ending of the real PIN (real 981234, duress 1234), every normal unlock would
     * wipe the phone. So the user types the real PIN / password once. It is only
     * compared here: never stored, never logged.
     */
    fun saveSecret(kind: Kind, secret: String, realSecret: String): SaveResult {
        if (secret.isEmpty()) {
            setSecret(kind, "")
            return SaveResult.CLEARED
        }
        if (secret.length < GuardConfig.MIN_SECRET_LENGTH) return SaveResult.TOO_SHORT
        if (realSecret.isEmpty()) return SaveResult.REAL_SECRET_MISSING
        if (DuressCodeRules.conflictsWithRealSecret(isPassword = kind == Kind.PASSWORD, secret, realSecret)) {
            OLog.warn(Feature.GUARD, "${kind.label} abgelehnt: sie würde beim normalen Entsperren auslösen (Überschneidung mit der echten PIN / dem echten Passwort)")
            return SaveResult.ENDS_REAL_SECRET
        }
        setSecret(kind, secret)
        return SaveResult.SAVED
    }

    private fun setSecret(kind: Kind, secret: String) = when (kind) {
        Kind.PIN -> store.setPin(secret)
        Kind.PASSWORD -> store.setPassword(secret)
    }

    private val Kind.label: String get() = if (this == Kind.PIN) "Notfall-PIN" else "Notfall-Passwort"

    // --- Accessibility service state ----------------------------------------

    fun openAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun computeAccessibilityEnabled(): Boolean {
        val context = getApplication<Application>()

        val enabledServices = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        }.getOrNull().orEmpty()
        val ourService = "${context.packageName}/${GuardAccessibilityService::class.java.name}"
        val splitter = TextUtils.SimpleStringSplitter(':').apply { setString(enabledServices) }
        while (splitter.hasNext()) {
            if (splitter.next().equals(ourService, ignoreCase = true)) return true
        }

        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        if (!manager.isEnabled) return false
        return manager.getEnabledAccessibilityServiceList(0).orEmpty().any {
            it.resolveInfo?.serviceInfo?.packageName == context.packageName
        }
    }
}
