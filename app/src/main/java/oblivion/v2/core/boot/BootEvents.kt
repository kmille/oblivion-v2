package oblivion.v2.core.boot

import android.content.Intent

/** The system broadcasts after which the timed triggers must be set up again. */
object BootEvents {
    /** Plain-German description, or null if [action] is not one of the restart / update events. */
    fun describe(action: String?): String? = when (action) {
        Intent.ACTION_LOCKED_BOOT_COMPLETED -> "Handy gestartet (noch nicht entsperrt)"
        Intent.ACTION_BOOT_COMPLETED -> "Handy gestartet und entsperrt"
        Intent.ACTION_MY_PACKAGE_REPLACED -> "App wurde aktualisiert"
        else -> null
    }
}
