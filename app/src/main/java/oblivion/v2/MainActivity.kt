package oblivion.v2

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.AndroidEntryPoint
import oblivion.v2.core.auth.BiometricAuthState
import oblivion.v2.core.locale.LocaleHelper
import oblivion.v2.ui.auth.BiometricGate
import oblivion.v2.ui.nav.AppNavHost
import oblivion.v2.ui.theme.OblivionTheme
import javax.inject.Inject

/**
 * The app's only activity (single-activity architecture): a Compose NavHost
 * with Dashboard, Guard, Dead Man's Switch, Scheduled Wipe.
 *
 * Security:
 *  - [BiometricGate]: the whole UI sits behind a biometric / device-credential
 *    prompt with a 1-minute inactivity timeout.
 *  - Screenshots and screen mirroring (e.g. scrcpy) are deliberately ALLOWED, for
 *    demos. The window is not FLAG_SECURE, so the app-switcher preview shows the
 *    screen too. To forbid capture again, set FLAG_SECURE in onCreate.
 *
 * Extends [FragmentActivity] (not ComponentActivity) because
 * `androidx.biometric.BiometricPrompt` needs a Fragment internally.
 *
 * Note: this activity deliberately does NOT check whether the accessibility
 * service or the device admin were revoked, and never wipes because of it.
 * The dashboard just shows a warning.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var authState: BiometricAuthState

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        authState.invalidate()

        enableEdgeToEdge()
        setContent {
            OblivionTheme {
                BiometricGate(authState = authState) {
                    AppNavHost()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        authState.checkStillValid()
    }
}
