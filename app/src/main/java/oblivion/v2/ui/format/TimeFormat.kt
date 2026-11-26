package oblivion.v2.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import oblivion.v2.R
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

/** Date and time in the format of the chosen app language, e.g. `15.11.26, 14:03`. */
fun formatDateTime(ms: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ms))

/** A remaining time such as `2 T 3 Std 5 Min`, `3h 5m` or `5m` (words come from the language files). */
@Composable
fun formatDuration(ms: Long): String {
    val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(ms)
    val days = totalMinutes / (60 * 24)
    val hours = (totalMinutes / 60) % 24
    val minutes = totalMinutes % 60
    return when {
        days > 0 -> stringResource(R.string.duration_days_hours_minutes, days, hours, minutes)
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes}m"
    }
}
