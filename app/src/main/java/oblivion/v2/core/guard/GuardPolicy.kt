package oblivion.v2.core.guard

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog
import oblivion.v2.core.wipe.WipeGateway

/**
 * Earlier versions could ask Android to wipe the phone after N wrong unlock
 * attempts. That function was removed, but the limit is a SYSTEM setting: if it
 * was ever switched on, it would still be in force and the phone would still
 * wipe itself after N wrong entries, with no switch left in the app to turn it
 * off. So the old limit is removed whenever the app starts and whenever the
 * device-admin right is granted.
 */
object GuardPolicy {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface GuardPolicyEntryPoint {
        fun wipeGateway(): WipeGateway
    }

    fun removeOldFailedAttemptsLimit(context: Context) {
        try {
            EntryPointAccessors.fromApplication(context.applicationContext, GuardPolicyEntryPoint::class.java)
                .wipeGateway()
                .removeOldFailedAttemptsLimit()
        } catch (t: Throwable) {
            OLog.error(Feature.GUARD, "Altes Fehlversuch-Limit konnte nicht geprüft werden", t)
        }
    }
}
