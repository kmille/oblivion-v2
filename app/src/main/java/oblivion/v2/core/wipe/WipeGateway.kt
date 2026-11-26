package oblivion.v2.core.wipe

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import oblivion.v2.core.admin.DeviceAdminManager
import oblivion.v2.core.admin.DeviceAdminReceiver
import oblivion.v2.core.debug.DebugMode
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog

/**
 * The one and only place that may erase the device. Every trigger calls
 * [wipeNow] with a [reason]; the actual call is
 * [DeviceAdminManager.wipeData] (DevicePolicyManager.wipeData, silent on Android 10+).
 *
 * Nothing else in the app may wipe: that keeps the log complete (every attempt
 * writes ANGEFORDERT plus its outcome) and makes the debug-only test mode reliable.
 */
class WipeGateway(context: Context) {
    private val appContext = context.applicationContext
    private val admin = DeviceAdminManager(appContext)

    private val devicePolicyManager: DevicePolicyManager?
        get() = appContext.getSystemService(DevicePolicyManager::class.java)

    fun isAdminActive(): Boolean = admin.isActive()

    fun requestAdminIntent() = admin.makeRequestIntent()

    fun adminComponentName(): ComponentName =
        ComponentName(appContext, DeviceAdminReceiver::class.java)

    // --- Old "wipe after N wrong entries" limit (function removed) --------------

    /**
     * Removes a "wipe after N wrong unlock attempts" limit that an earlier version
     * may have set. It is a system setting that outlives the app, so it would keep
     * wiping the phone with no switch left to turn it off. Does nothing (and logs
     * nothing) when no limit is set.
     */
    fun removeOldFailedAttemptsLimit() {
        val policyManager = devicePolicyManager ?: return
        val component = adminComponentName()
        if (!policyManager.isAdminActive(component)) return
        try {
            if (policyManager.getMaximumFailedPasswordsForWipe(component) == 0) return
            policyManager.setMaximumFailedPasswordsForWipe(component, 0)
            OLog.event(Feature.GUARD, "Altes Fehlversuch-Limit einer früheren Version bei Android entfernt (diese Funktion gibt es nicht mehr)")
        } catch (t: Throwable) {
            OLog.error(Feature.GUARD, "Altes Fehlversuch-Limit konnte nicht entfernt werden", t)
        }
    }

    // --- The wipe -----------------------------------------------------------

    /**
     * IRREVERSIBLE. Single entry point for every trigger.
     *
     * [reason] is a short German label that appears in the log ("Notfall-PIN",
     * "Inaktivitäts-Frist", ...). No secrets.
     *
     * [WipeResult.Called] does not prove the phone was erased: on success the
     * process is normally killed before the value can be used. It only means
     * Android accepted the command without an error.
     */
    fun wipeNow(reason: String): WipeResult {
        val policyManager = devicePolicyManager
        val component = adminComponentName()
        val adminActive = policyManager?.isAdminActive(component) ?: false
        val dryRun = DebugMode.isDryRun(appContext)

        OLog.record(
            Feature.WIPE,
            "ANGEFORDERT",
            "Grund: $reason · Geräteadmin: ${if (adminActive) "ja" else "NEIN"} · Testmodus: ${if (dryRun) "JA" else "nein"}",
        )

        if (policyManager == null) {
            OLog.error(Feature.WIPE, "NICHT AUSGEFÜHRT: Android-Dienst für Geräteverwaltung fehlt")
            return WipeResult.NoDpm
        }
        if (!adminActive) {
            OLog.record(
                Feature.WIPE, "NICHT AUSGEFÜHRT",
                "Geräteadmin fehlt – es wurde nichts gelöscht",
                OLog.Level.WARN,
            )
            return WipeResult.NotAdmin(component.flattenToShortString())
        }
        if (dryRun) {
            // Debug builds only: DebugMode.isDryRun() is a constant false in release.
            OLog.record(
                Feature.WIPE, "TESTMODUS",
                "Das Handy WÜRDE jetzt gelöscht – es wurde NICHTS gelöscht",
                OLog.Level.WARN,
            )
            return WipeResult.DryRun
        }

        return try {
            OLog.record(Feature.WIPE, "AUSFÜHRUNG", "Löschbefehl wird JETZT an Android gesendet")
            admin.wipeData()
            OLog.record(Feature.WIPE, "AUSGEFÜHRT", "Android hat den Befehl ohne Fehler angenommen")
            WipeResult.Called
        } catch (t: Throwable) {
            OLog.error(Feature.WIPE, "FEHLGESCHLAGEN: Android hat den Löschbefehl abgelehnt", t)
            WipeResult.Error(t.javaClass.simpleName, t.message ?: "(keine Meldung)")
        }
    }

    sealed class WipeResult {
        object NoDpm : WipeResult()

        object Called : WipeResult()

        /** Debug test mode: the wipe was logged but deliberately not executed. */
        object DryRun : WipeResult()

        data class NotAdmin(val expected: String) : WipeResult()

        data class Error(val type: String, val message: String) : WipeResult()
    }
}
