package oblivion.v2.core.debug

import android.content.Context
import oblivion.v2.BuildConfig
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog

/**
 * Test mode ("dry run") for DEBUG builds only.
 *
 * With the switch on, every trigger runs completely normally -- detection,
 * decisions, timers, logging -- except that the very last step, the actual
 * DevicePolicyManager.wipeData() call, is replaced by a log line. This lets you
 * test all triggers (including restart / Before-First-Unlock cases) and just
 * read the log, instead of resetting the phone after every test.
 *
 * SAFETY: in release builds [isDryRun] is a constant `false`; the switch does
 * not exist and nothing stored in the preferences can switch the wipe off.
 */
object DebugMode {
    private const val FILE_NAME = "oblivion_v2_debug_dp_prefs"
    private const val KEY_DRY_RUN = "debug.dry_run"

    /** `true` only in debug builds. The UI hides the switch otherwise. */
    val available: Boolean get() = BuildConfig.DEBUG

    fun isDryRun(context: Context): Boolean {
        if (!BuildConfig.DEBUG) return false
        return runCatching { prefs(context).getBoolean(KEY_DRY_RUN, false) }.getOrDefault(false)
    }

    fun setDryRun(context: Context, value: Boolean) {
        if (!BuildConfig.DEBUG) return
        runCatching { prefs(context).edit().putBoolean(KEY_DRY_RUN, value).apply() }
        if (value) OLog.switchedOn(Feature.DEBUG, "Testmodus: Löschungen werden nur protokolliert, nicht ausgeführt")
        else OLog.switchedOff(Feature.DEBUG, "Testmodus aus: Löschungen sind wieder ECHT")
    }

    private fun prefs(context: Context) =
        context.applicationContext.createDeviceProtectedStorageContext()
            .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
}
