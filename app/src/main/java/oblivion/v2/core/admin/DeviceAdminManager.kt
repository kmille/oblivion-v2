package oblivion.v2.core.admin

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/** Thin wrapper around the device-admin part of [DevicePolicyManager]. */
class DeviceAdminManager(private val context: Context) {
    private val policyManager = context.getSystemService(DevicePolicyManager::class.java)
    private val adminComponent by lazy { ComponentName(context, DeviceAdminReceiver::class.java) }

    fun isActive(): Boolean = policyManager?.isAdminActive(adminComponent) ?: false

    /** Erases the device. Only [oblivion.v2.core.wipe.WipeGateway] may call this. */
    fun wipeData() {
        var flags = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            flags = flags or DevicePolicyManager.WIPE_SILENTLY
        }
        policyManager?.wipeData(flags)
    }

    fun makeRequestIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
}
