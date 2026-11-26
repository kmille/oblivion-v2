package oblivion.v2.core.guard

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import oblivion.v2.core.deadman.DeadmanConfigStore
import oblivion.v2.core.deadman.DeadmanScheduler
import oblivion.v2.core.guard.detector.PasswordDetector
import oblivion.v2.core.guard.detector.PinDetector
import oblivion.v2.core.log.DeviceState
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog
import oblivion.v2.core.wipe.WipeGateway
import javax.inject.Inject

/**
 * The lock-screen guard ("Wächter"). Watches the lock screen (SystemUI only) and
 * wipes when the duress PIN or the duress password is typed.
 *
 * It is directBootAware and its settings live in device-protected storage, so it
 * also works on a phone that was restarted and not yet unlocked.
 *
 * The service NEVER wipes because it was switched off or removed. (An earlier
 * version treated "accessibility service revoked" as a trigger; it erased phones
 * after app updates, after the system killed the service and after plain user
 * decisions.) If the service is off, the guard is simply inactive, and the app
 * says so.
 */
@AndroidEntryPoint
class GuardAccessibilityService : AccessibilityService() {
    @Inject lateinit var store: GuardConfigStore
    @Inject lateinit var wipeGateway: WipeGateway
    @Inject lateinit var deadmanConfigStore: DeadmanConfigStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var configJob: Job? = null
    private var keyguardManager: KeyguardManager? = null

    private var detectors: List<GuardDetector> = emptyList()
    private var guardActive = false

    // Per lock-screen session, only to prove in the log that events arrive.
    // They never contain what was typed.
    private var sessionEvents = 0
    private var sessionKeyClicks = 0

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    logSession("Bildschirm aus")
                    detectors.forEach(GuardDetector::reset)
                }
                Intent.ACTION_USER_PRESENT -> {
                    logSession("Handy entsperrt")
                    detectors.forEach(GuardDetector::reset)
                    restartInactivityCountdown()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        OLog.event(Feature.GUARD, "Wächter-Dienst startet · ${DeviceState.describe(this)}")
        keyguardManager = getSystemService(KeyguardManager::class.java)
        registerReceiver(
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            },
        )

        // React to settings changes live: no restart needed after the user edits them.
        configJob = store.config
            .onEach { applyConfig(it) }
            .launchIn(scope)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.also {
            it.eventTypes =
                AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED or
                    AccessibilityEvent.TYPE_VIEW_CLICKED or
                    AccessibilityEvent.TYPE_VIEW_LONG_CLICKED
            it.flags =
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                    AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
            // Must stay 0: a higher value merges key presses typed faster than it,
            // and a dropped character means a missed duress code.
            it.notificationTimeout = 0L
            it.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            // Only SystemUI (the lock screen). The guard must never see events of
            // the user's other apps: this is a privacy boundary, not an optimisation.
            it.packageNames = arrayOf(SYSTEMUI_PACKAGE)
        }
        OLog.event(Feature.GUARD, "Wächter-Dienst verbunden, beobachtet nur den Sperrbildschirm")
    }

    override fun onDestroy() {
        super.onDestroy()
        OLog.warn(Feature.GUARD, "Wächter-Dienst wurde beendet: der Wächter ist inaktiv, bis er wieder läuft")
        configJob?.cancel()
        scope.cancel()
        runCatching { unregisterReceiver(screenReceiver) }
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        OLog.warn(Feature.GUARD, "Bedienungshilfe wurde ausgeschaltet oder vom System beendet: der Wächter ist inaktiv")
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !guardActive) return

        // Only the lock screen counts. Once the phone is unlocked nothing is read.
        if (keyguardManager?.isDeviceLocked != true) {
            detectors.forEach(GuardDetector::reset)
            return
        }
        val sourcePackage = event.packageName?.toString()
        if (sourcePackage != null && sourcePackage != SYSTEMUI_PACKAGE) return

        sessionEvents++
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED) sessionKeyClicks++

        for (detector in detectors) {
            // One detector failing must not take the other down: they are
            // independent triggers.
            val matched = runCatching { detector.onEvent(event) }
                .onFailure { OLog.error(Feature.GUARD, "${detector.name}: Fehler bei der Erkennung", it) }
                .getOrDefault(false)
            if (matched) {
                onDuressCodeTyped(detector)
                return
            }
        }
    }

    private fun onDuressCodeTyped(detector: GuardDetector) {
        OLog.triggered(Feature.GUARD, "${detector.name} auf dem Sperrbildschirm eingegeben · ${DeviceState.describe(this)}")
        OLog.decideWipe(Feature.GUARD, detector.name)
        wipeGateway.wipeNow(reason = detector.name)
        // Reset so that a second match cannot fire again, in case the system
        // ignored the (irreversible) wipe for some reason.
        detectors.forEach(GuardDetector::reset)
    }

    /**
     * Inactivity Wipe: any real unlock of the phone counts as proof that the
     * owner is present, not only opening Oblivion itself. Otherwise using the
     * phone all day without opening the app would still run the countdown.
     */
    private fun restartInactivityCountdown() {
        try {
            deadmanConfigStore.restartCountdown(reason = "Handy entsperrt")
            DeadmanScheduler.reschedule(applicationContext, reason = "Handy entsperrt")
        } catch (t: Throwable) {
            OLog.error(Feature.DEADMAN, "Countdown konnte beim Entsperren nicht neu gestartet werden", t)
        }
    }

    private fun applyConfig(config: GuardConfig) {
        val next = mutableListOf<GuardDetector>()
        if (config.masterEnabled) {
            if (config.pin.active) {
                next += PinDetector(config.pin.hash, config.pin.salt, config.pin.length)
            }
            if (config.password.active) {
                next += PasswordDetector(
                    config.password.hash,
                    config.password.salt,
                    config.password.length,
                    config.password.prefixHash,
                )
            }
        }
        detectors = next
        guardActive = next.isNotEmpty()

        if (next.isNotEmpty()) {
            OLog.ready(Feature.GUARD, "Aktiv: ${next.joinToString(", ") { it.name }}")
        } else {
            OLog.notReady(Feature.GUARD, "Nichts aktiv (Hauptschalter aus oder kein Code eingestellt)")
        }
    }

    private fun logSession(why: String) {
        if (sessionEvents > 0) {
            OLog.event(
                Feature.GUARD,
                "Sperrbildschirm-Sitzung zu Ende ($why): $sessionEvents Eingaben gesehen, davon $sessionKeyClicks Tasten",
            )
        }
        sessionEvents = 0
        sessionKeyClicks = 0
    }

    private companion object {
        private const val SYSTEMUI_PACKAGE = "com.android.systemui"
    }
}
