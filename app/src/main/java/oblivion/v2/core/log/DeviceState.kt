package oblivion.v2.core.log

import android.content.Context
import android.os.PowerManager
import android.os.UserManager
import oblivion.v2.core.alarm.AlarmArmer

/**
 * One plain-language sentence about the conditions a trigger ran under, attached
 * to the important log lines. It proves from the log alone in which situation a
 * feature worked:
 *
 *   "Handy: noch nicht entsperrt seit Neustart"   = Before First Unlock (BFU)
 *   "Handy: entsperrt"                            = After First Unlock (AFU)
 *   "Energiesparmodus: an"                        = battery saver is on
 *   "Ruhezustand: an"                             = Doze (idle mode) is on
 */
object DeviceState {
    fun describe(context: Context): String = runCatching {
        val userManager = context.getSystemService(UserManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)

        val phone = when (userManager?.isUserUnlocked) {
            true -> "entsperrt"
            false -> "noch nicht entsperrt seit Neustart"
            null -> "unbekannt"
        }
        fun onOff(value: Boolean?) = when (value) {
            true -> "an"
            false -> "aus"
            null -> "?"
        }
        fun yesNo(value: Boolean?) = when (value) {
            true -> "ja"
            false -> "nein"
            null -> "?"
        }

        "Handy: $phone · Energiesparmodus: ${onOff(power?.isPowerSaveMode)} · " +
            "Ruhezustand: ${onOff(power?.isDeviceIdleMode)} · " +
            "Akku-Ausnahme: ${yesNo(power?.isIgnoringBatteryOptimizations(context.packageName))} · " +
            "genaue Wecker: ${yesNo(AlarmArmer.canScheduleExact(context))}"
    }.getOrDefault("Zustand unbekannt")
}
