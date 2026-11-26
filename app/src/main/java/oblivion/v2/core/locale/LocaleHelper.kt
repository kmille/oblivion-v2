package oblivion.v2.core.locale

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import java.util.Locale

/**
 * In-app language: German by default, switchable to English or French.
 *
 * The choice is stored by the app (not taken from the phone's system language),
 * so a freshly installed app always starts in German. [wrap] is applied in
 * MainActivity.attachBaseContext; [apply] stores a new choice and recreates the
 * activity so the whole UI is redrawn in the new language.
 *
 * Resource folders: values/ = German (default), values-en/ = English,
 * values-fr/ = French.
 */
object LocaleHelper {
    const val DEFAULT_LANGUAGE = "de"

    /** Code + the language's own name (never translated). */
    val SUPPORTED: List<Pair<String, String>> = listOf(
        "de" to "Deutsch",
        "en" to "English",
        "fr" to "Français",
    )

    private const val FILE_NAME = "oblivion_v2_ui_prefs"
    private const val KEY_LANGUAGE = "ui.language"

    fun current(context: Context): String {
        val stored = runCatching {
            context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE).getString(KEY_LANGUAGE, null)
        }.getOrNull()
        return if (SUPPORTED.any { it.first == stored }) stored!! else DEFAULT_LANGUAGE
    }

    /** Returns a context whose resources use the app's chosen language. */
    fun wrap(base: Context): Context {
        val locale = Locale(current(base))
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    /** Stores the language and redraws the screen in it. */
    fun apply(context: Context, language: String) {
        if (SUPPORTED.none { it.first == language }) return
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, language).apply()
        findActivity(context)?.recreate()
    }

    private fun findActivity(context: Context): Activity? {
        var c: Context? = context
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return c as? Activity
    }
}
