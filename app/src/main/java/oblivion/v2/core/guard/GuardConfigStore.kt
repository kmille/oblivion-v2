package oblivion.v2.core.guard

import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import oblivion.v2.core.crypto.PinHasher
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog
import oblivion.v2.core.prefs.SecurePrefs

class GuardConfigStore(private val securePrefs: SecurePrefs) {
    private val prefs get() = securePrefs.prefs

    private val _config = MutableStateFlow(read())
    val config: StateFlow<GuardConfig> = _config.asStateFlow()

    fun load(): GuardConfig = _config.value

    fun save(config: GuardConfig) {
        val before = _config.value
        prefs.edit {
            putBoolean(K_MASTER_ENABLED, config.masterEnabled)
            write(PIN_KEYS, config.pin)
            write(PASSWORD_KEYS, config.password)
        }
        _config.value = config
        logChanges(before, config)
    }

    /** Stores a new duress PIN; an empty [pin] removes it. */
    fun setPin(pin: String) {
        save(load().copy(pin = hashed(pin)))
    }

    /** Stores a new duress password; an empty [password] removes it. */
    fun setPassword(password: String) {
        save(load().copy(password = hashed(password, withPrefix = true)))
    }

    private fun hashed(secret: String, withPrefix: Boolean = false): SecretConfig {
        if (secret.isEmpty()) return SecretConfig()
        val salt = PinHasher.newSalt()
        return SecretConfig(
            enabled = true,
            hash = PinHasher.hash(secret, salt),
            salt = salt,
            length = secret.length,
            prefixHash = if (withPrefix) PinHasher.hash(secret.dropLast(1), salt) else "",
        )
    }

    private fun read() = GuardConfig(
        masterEnabled = prefs.getBoolean(K_MASTER_ENABLED, false),
        pin = readSecret(PIN_KEYS),
        password = readSecret(PASSWORD_KEYS),
    )

    private fun readSecret(keys: SecretKeys) = SecretConfig(
        enabled = prefs.getBoolean(keys.enabled, false),
        hash = prefs.getString(keys.hash, "").orEmpty(),
        salt = prefs.getString(keys.salt, "").orEmpty(),
        length = prefs.getInt(keys.length, 0),
        prefixHash = prefs.getString(keys.prefixHash, "").orEmpty(),
    )

    private fun android.content.SharedPreferences.Editor.write(keys: SecretKeys, secret: SecretConfig) {
        putBoolean(keys.enabled, secret.enabled)
        putString(keys.hash, secret.hash)
        putString(keys.salt, secret.salt)
        putInt(keys.length, secret.length)
        putString(keys.prefixHash, secret.prefixHash)
    }

    /** Logs what changed. Never the codes themselves: only "set / removed" and the length. */
    private fun logChanges(before: GuardConfig, now: GuardConfig) {
        if (before.masterEnabled != now.masterEnabled) {
            if (now.masterEnabled) OLog.switchedOn(Feature.GUARD, "Hauptschalter")
            else OLog.switchedOff(Feature.GUARD, "Hauptschalter")
        }
        logSecretChange("Notfall-PIN", "Ziffern", before.pin, now.pin)
        logSecretChange("Notfall-Passwort", "Zeichen", before.password, now.password)
    }

    private fun logSecretChange(name: String, unit: String, before: SecretConfig, now: SecretConfig) {
        when {
            before.hash != now.hash && now.configured -> OLog.event(Feature.GUARD, "$name gespeichert (${now.length} $unit)")
            before.hash != now.hash -> OLog.event(Feature.GUARD, "$name entfernt")
            before.enabled != now.enabled ->
                OLog.event(Feature.GUARD, "$name ${if (now.enabled) "eingeschaltet" else "ausgeschaltet"}")
        }
    }

    private class SecretKeys(
        val enabled: String,
        val hash: String,
        val salt: String,
        val length: String,
        val prefixHash: String,
    )

    private companion object {
        private const val K_MASTER_ENABLED = "guard.master_enabled"

        // Key names are kept from earlier versions so existing settings survive an
        // update ("type_a" = the PIN, "emergency" = the second code, now the password).
        private val PIN_KEYS = SecretKeys(
            "guard.type_a.enabled", "guard.type_a.hash", "guard.type_a.salt", "guard.type_a.length", "guard.type_a.prefix_hash",
        )
        private val PASSWORD_KEYS = SecretKeys(
            "guard.emergency.enabled", "guard.emergency.hash", "guard.emergency.salt", "guard.emergency.length", "guard.emergency.prefix_hash",
        )
    }
}
