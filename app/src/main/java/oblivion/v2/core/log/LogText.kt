package oblivion.v2.core.log

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Turns timestamps and durations into the plain German wording used in the log. */
object LogText {
    /** `15.11. 14:03:12` */
    fun time(ms: Long): String =
        SimpleDateFormat("dd.MM. HH:mm:ss", Locale.GERMANY).format(Date(ms))

    /** `2 Tg. 3 Std. 5 Min.`, `3 Std. 5 Min.`, `5 Min. 10 Sek.` or `40 Sek.` */
    fun duration(ms: Long): String {
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(ms.coerceAtLeast(0))
        val days = totalSeconds / 86_400
        val hours = (totalSeconds % 86_400) / 3_600
        val minutes = (totalSeconds % 3_600) / 60
        val seconds = totalSeconds % 60
        return when {
            days > 0 -> "$days Tg. $hours Std. $minutes Min."
            hours > 0 -> "$hours Std. $minutes Min."
            minutes > 0 -> "$minutes Min. $seconds Sek."
            else -> "$seconds Sek."
        }
    }

    /** `15.11. 14:03:12 (in 2 Std. 0 Min.)` or `... (schon seit 5 Min. 3 Sek. abgelaufen)` */
    fun timeWithDistance(targetMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val delta = targetMs - nowMs
        return if (delta >= 0) "${time(targetMs)} (in ${duration(delta)})"
        else "${time(targetMs)} (schon seit ${duration(-delta)} abgelaufen)"
    }
}
