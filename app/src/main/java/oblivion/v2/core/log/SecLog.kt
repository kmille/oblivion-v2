package oblivion.v2.core.log

import android.util.Log
import oblivion.v2.BuildConfig

/**
 * Developer messages (technical detail, stack traces). They are NOT part of the
 * readable Oblivion log ([OLog]) and are neither shown in the app nor written
 * to its log file; they only go to logcat under their own tag, `OblivionDev`.
 *
 * Debug / info / warn calls compile away in release builds, so a release APK
 * leaves nothing in logcat for a forensic tool to pick up. Errors are kept so
 * that crash reports stay usable, which means error messages must NEVER carry
 * a PIN, a password or a phone number.
 */
object SecLog {
    const val DEV_TAG = "OblivionDev"

    inline fun d(tag: String, msg: String) {
        if (BuildConfig.DEBUG) Log.d(DEV_TAG, "[$tag] $msg")
    }

    inline fun i(tag: String, msg: String) {
        if (BuildConfig.DEBUG) Log.i(DEV_TAG, "[$tag] $msg")
    }

    inline fun w(tag: String, msg: String) {
        if (BuildConfig.DEBUG) Log.w(DEV_TAG, "[$tag] $msg")
    }

    inline fun w(tag: String, msg: String, t: Throwable) {
        if (BuildConfig.DEBUG) Log.w(DEV_TAG, "[$tag] $msg", t)
    }

    inline fun e(tag: String, msg: String) {
        Log.e(DEV_TAG, "[$tag] $msg")
    }

    inline fun e(tag: String, msg: String, t: Throwable) {
        Log.e(DEV_TAG, "[$tag] $msg", t)
    }
}
