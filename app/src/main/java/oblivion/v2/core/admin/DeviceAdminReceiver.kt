package oblivion.v2.core.admin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import oblivion.v2.R
import oblivion.v2.core.guard.GuardPolicy
import oblivion.v2.core.locale.LocaleHelper
import oblivion.v2.core.log.Feature
import oblivion.v2.core.log.OLog

/**
 * Device-admin callbacks. They log and warn; they NEVER wipe.
 *
 * Earlier versions wiped the phone from [onDisableRequested], i.e. as soon as
 * someone turned the admin off in Settings. That erased the phone in a perfectly
 * legitimate situation (owner switching Oblivion off, uninstalling, installing a
 * test build) and was removed on purpose. Without the admin right the triggers
 * simply cannot wipe any more; the dashboard shows a warning in that case.
 */
class DeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        OLog.switchedOn(Feature.ADMIN, "Recht „Geräteadministrator“ erteilt")
        GuardPolicy.removeOldFailedAttemptsLimit(context)
        super.onEnabled(context, intent)
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        OLog.warn(Feature.ADMIN, "Das Recht wird gerade entzogen – es wird dabei NICHT gelöscht")
        val localized = runCatching { LocaleHelper.wrap(context) }.getOrDefault(context)
        return localized.getString(R.string.admin_disable_warning)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        OLog.switchedOff(Feature.ADMIN, "Recht entzogen – kein Auslöser kann mehr löschen, bis es wieder erteilt wird")
        super.onDisabled(context, intent)
    }
}
