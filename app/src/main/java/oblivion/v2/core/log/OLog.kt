package oblivion.v2.core.log

import android.content.Context
import android.util.Log
import oblivion.v2.BuildConfig
import java.io.File

/** The areas of the app that write to the log. [label] is what the reader sees. */
enum class Feature(val label: String) {
    APP("App"),
    ADMIN("Geräteadmin"),
    GUARD("Wächter"),
    DEADMAN("Inaktivitäts-Löschung"),
    SCHEDULED("Geplante Löschung"),
    WIPE("Löschung"),
    DEBUG("Test"),
}

/**
 * The Oblivion log ("Protokoll"): one format for every feature, written in
 * plain German so that a non-technical tester can read it.
 *
 * Every line has the same four columns:
 *
 *     15.11. 14:03:12 | Inaktivitäts-Löschung | AUSGELÖST    | Wecker ist abgelaufen · ...
 *     15.11. 14:03:12 | Inaktivitäts-Löschung | ENTSCHEIDUNG | LÖSCHEN – Frist abgelaufen
 *     15.11. 14:03:12 | Löschung              | TESTMODUS    | Das Handy WÜRDE jetzt gelöscht ...
 *       time              area (Feature)          what          details
 *
 * "what" is always one of a small fixed vocabulary (see the functions below),
 * so the same thing always looks the same in every feature:
 *
 *   EINGESCHALTET / AUSGESCHALTET   the user switched the feature on / off
 *   BEREIT / NICHT BEREIT           the timer or detector is really set up / not
 *   AUSGELÖST                       something happened that may lead to a wipe
 *   ENTSCHEIDUNG                    "LÖSCHEN – reason" or "Keine Löschung – reason"
 *   ANGEFORDERT / AUSGEFÜHRT / ...  the wipe itself (area "Löschung")
 *   EREIGNIS                        something worth knowing (restart, unlock, ...)
 *   WARNUNG / FEHLER                something is wrong
 *
 * A normal test run therefore reads like a story:
 * AUSGELÖST -> ENTSCHEIDUNG -> ANGEFORDERT -> (TESTMODUS | AUSGEFÜHRT).
 *
 * Where it goes (debug builds only; release builds write nothing except FEHLER):
 *  - logcat, tag `OBLIVION`:  adb logcat -s OBLIVION
 *  - a file in device-protected storage that survives a restart before the first
 *    unlock; shown in the app under "Test & Protokoll".
 *
 * Never put a PIN, a password or anything typed by the user into a message.
 * Technical developer messages go to [SecLog], not here.
 */
object OLog {
    const val TAG = "OBLIVION"

    enum class Level { INFO, WARN, ERROR }

    private const val FILE_NAME = "oblivion-debug.log"
    private const val MAX_FILE_BYTES = 512 * 1024L
    private const val SEPARATOR = " | "

    @Volatile private var logFile: File? = null
    private val lock = Any()

    /** Call once from Application.onCreate. Only does something in debug builds. */
    fun init(context: Context) {
        if (!BuildConfig.DEBUG) return
        runCatching {
            val deviceProtected = context.applicationContext.createDeviceProtectedStorageContext()
            logFile = File(deviceProtected.filesDir, FILE_NAME)
        }
    }

    // --- The vocabulary -------------------------------------------------------

    fun switchedOn(feature: Feature, details: String = "") = record(feature, "EINGESCHALTET", details)

    fun switchedOff(feature: Feature, details: String = "") = record(feature, "AUSGESCHALTET", details)

    /** The timer / detector is really set up and will react. */
    fun ready(feature: Feature, details: String) = record(feature, "BEREIT", details)

    fun notReady(feature: Feature, details: String) = record(feature, "NICHT BEREIT", details)

    /** Something happened that may lead to a wipe. The decision follows in the next line. */
    fun triggered(feature: Feature, details: String) = record(feature, "AUSGELÖST", details)

    fun decideWipe(feature: Feature, reason: String) =
        record(feature, "ENTSCHEIDUNG", "LÖSCHEN – $reason")

    /** [problem] = true when "no wipe" is NOT the expected outcome (e.g. admin missing). */
    fun decideKeep(feature: Feature, reason: String, problem: Boolean = false) =
        record(feature, "ENTSCHEIDUNG", "Keine Löschung – $reason", if (problem) Level.WARN else Level.INFO)

    fun event(feature: Feature, details: String) = record(feature, "EREIGNIS", details)

    fun warn(feature: Feature, details: String) = record(feature, "WARNUNG", details, Level.WARN)

    /** Errors are also written in release builds (without secrets, of course). */
    fun error(feature: Feature, details: String, t: Throwable? = null) =
        record(feature, "FEHLER", details, Level.ERROR, t)

    /** Free choice of "what" for the few special cases (the wipe stages). */
    fun record(
        feature: Feature,
        what: String,
        details: String = "",
        level: Level = Level.INFO,
        t: Throwable? = null,
    ) {
        if (!BuildConfig.DEBUG && level != Level.ERROR) return

        val message = listOf(feature.label.padEnd(AREA_WIDTH), what.padEnd(WHAT_WIDTH), details)
            .joinToString(SEPARATOR).trimEnd()
        when (level) {
            Level.INFO -> Log.i(TAG, message)
            Level.WARN -> Log.w(TAG, message)
            Level.ERROR -> if (t != null) Log.e(TAG, message, t) else Log.e(TAG, message)
        }
        if (BuildConfig.DEBUG) {
            val suffix = t?.let { " (${it.javaClass.simpleName}: ${it.message})" }.orEmpty()
            appendToFile("${LogText.time(System.currentTimeMillis())}$SEPARATOR$message$suffix")
        }
    }

    // --- The file (debug builds) ---------------------------------------------

    /** The file log, oldest line first. Empty in release builds. */
    fun readFile(): String {
        if (!BuildConfig.DEBUG) return ""
        return runCatching { logFile?.takeIf { it.exists() }?.readText().orEmpty() }.getOrDefault("")
    }

    fun clearFile() {
        if (!BuildConfig.DEBUG) return
        synchronized(lock) { runCatching { logFile?.delete() } }
    }

    private fun appendToFile(line: String) {
        val file = logFile ?: return
        synchronized(lock) {
            runCatching {
                if (file.exists() && file.length() > MAX_FILE_BYTES) {
                    // Keep the newest half; the log must never grow without bound.
                    val newest = file.readText().takeLast((MAX_FILE_BYTES / 2).toInt())
                    file.writeText(newest.substringAfter('\n', newest))
                }
                file.appendText(line + "\n")
            }
        }
    }

    private const val AREA_WIDTH = 21
    private const val WHAT_WIDTH = 12
}
