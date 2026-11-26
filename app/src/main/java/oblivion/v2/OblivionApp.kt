package oblivion.v2

import android.app.Application
import android.app.NotificationManager
import android.os.Build
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import oblivion.v2.BuildConfig
import oblivion.v2.core.deadman.DeadmanScheduler
import oblivion.v2.core.guard.GuardPolicy
import oblivion.v2.core.log.DeviceState
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog
import oblivion.v2.core.scheduled.ScheduledWipeScheduler
import oblivion.v2.core.scheduled.ScheduledWipeStore

/**
 * Process start. This also runs when the system starts the app in the
 * background (alarm, boot) -- including before the first unlock -- so nothing
 * here may need credential-encrypted storage or the UI.
 */
@HiltAndroidApp
class OblivionApp : Application() {
    override fun onCreate() {
        super.onCreate()
        OLog.init(this)
        installCrashLogger()
        OLog.event(
            Feature.APP,
            "App-Prozess gestartet · Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${DeviceState.describe(this)}",
        )
        removeObsoleteNotificationChannels()
        syncTriggersWithSettings()
    }

    /**
     * Debug builds: writes an app crash into the Oblivion log (with the top of the
     * stack trace), so a tester can read it in "Test & Protokoll" without adb.
     */
    private fun installCrashLogger() {
        if (!BuildConfig.DEBUG) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val frames = error.stackTrace.take(6).joinToString(" ← ") { "${it.fileName}:${it.lineNumber}" }
                OLog.error(
                    Feature.APP,
                    "ABSTURZ der App: ${error.javaClass.simpleName}: ${error.message} · $frames",
                    error,
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /**
     * Belt and braces: whenever the process starts, make sure the timers are in
     * line with the settings and that no old failed-attempts limit is left in the
     * system. (Restart and app update are covered by the boot receivers; this
     * catches the rest.) Overdue deadlines are NOT armed again here, see `armOverdue`.
     */
    private fun syncTriggersWithSettings() {
        try {
            val entryPoint = EntryPointAccessors.fromApplication(this, AppEntryPoint::class.java)
            DeadmanScheduler.reschedule(this, reason = "App-Start", armOverdue = false)
            ScheduledWipeScheduler.rearmFromStore(
                this, entryPoint.scheduledWipeStore(), reason = "App-Start", armOverdue = false,
            )
            GuardPolicy.removeOldFailedAttemptsLimit(this)
        } catch (t: Throwable) {
            OLog.error(Feature.APP, "Auslöser konnten beim App-Start nicht abgeglichen werden", t)
        }
    }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AppEntryPoint {
        fun scheduledWipeStore(): ScheduledWipeStore
    }

    /** Channels of removed features (USB kill, voice wipe); harmless if absent. */
    private fun removeObsoleteNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        listOf(
            "oblivion.usb_kill", "oblivion.usb_kill.v2", "oblivion.usb_kill.v3",
            "oblivion.usb_kill.v4", "oblivion.voice_kill.v1", "oblivion.voice_kill.v2",
        ).forEach { runCatching { nm.deleteNotificationChannel(it) } }
    }
}
