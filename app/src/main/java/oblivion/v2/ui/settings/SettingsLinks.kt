package oblivion.v2.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Opens system settings pages that Oblivion cannot change by itself. */
object SettingsLinks {
    private const val SETTINGS_HIGHLIGHT_KEY = ":settings:fragment_args_key"
    private const val SHOW_PASSWORD_KEY = "show_password"

    /**
     * Opens the Android setting "Show passwords" and asks the Settings app to scroll
     * to it and highlight it (extra `:settings:fragment_args_key` = the setting's
     * internal key `show_password`).
     *
     * There is no public intent for this single switch, and its place depends on the
     * Android version and the phone maker (Security on older versions, Privacy on
     * newer ones). So: first the Privacy page, then the Security page, then the main
     * Settings page. The highlight is a best effort and is ignored where unsupported.
     */
    fun openShowPassword(context: Context) {
        val pages = listOf(Settings.ACTION_PRIVACY_SETTINGS, Settings.ACTION_SECURITY_SETTINGS, Settings.ACTION_SETTINGS)
        for (action in pages) {
            val intent = Intent(action)
                .putExtra(SETTINGS_HIGHLIGHT_KEY, SHOW_PASSWORD_KEY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
    }

    /**
     * Opens Oblivion's own "App info" page. On Android 13+ an app installed outside
     * the Play Store has its accessibility switch greyed out ("restricted setting")
     * until the user opens the menu (three dots) of this page and chooses
     * "Allow restricted settings".
     */
    fun openAppInfo(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
