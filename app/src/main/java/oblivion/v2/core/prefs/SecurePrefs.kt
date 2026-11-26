package oblivion.v2.core.prefs

import android.content.Context
import android.content.SharedPreferences

/**
 * Settings store for every trigger (Guard, Dead Man's Switch, Scheduled Wipe).
 *
 * It lives in **device-protected storage**, which is readable right after a
 * reboot, *before* the first unlock ("Before First Unlock" / Direct Boot). That
 * is the whole point: the triggers must keep working on a phone that was
 * restarted and never unlocked again.
 *
 * Deliberately plain [SharedPreferences], no Keystore / Tink / EncryptedSharedPreferences:
 *  - The credential-encrypted variant cannot be opened before the first unlock.
 *  - The Tink/Keystore chain falls back onto credential-encrypted storage
 *    internally and crashed during Direct Boot.
 *  - Only a salted PBKDF2 hash of the duress PIN, switches and timestamps are
 *    stored here. Never a PIN in clear text.
 *
 * Safety rule: nothing in this class may ever wipe the device. A previous
 * version wiped on "prefs unreadable"; that turned a routine system event
 * (OEM update, backup restore) into an irreversible factory reset.
 */
class SecurePrefs private constructor(val prefs: SharedPreferences) {

    companion object {
        // Name kept from earlier builds so existing settings survive an update.
        private const val FILE_NAME = "oblivion_v2_guard_dp_prefs"

        fun create(context: Context): SecurePrefs {
            val deviceProtected = context.applicationContext.createDeviceProtectedStorageContext()
            return SecurePrefs(deviceProtected.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE))
        }
    }
}
