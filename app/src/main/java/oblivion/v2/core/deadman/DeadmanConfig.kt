package oblivion.v2.core.deadman

import java.util.concurrent.TimeUnit

/**
 * Inactivity Wipe: the phone is wiped when it has not been unlocked for
 * [intervalMs]. Every unlock restarts the countdown ([lastUnlockMs]).
 */
data class DeadmanConfig(
    val enabled: Boolean = false,
    val intervalMs: Long = DEFAULT_INTERVAL_MS,
    /** Start of the running countdown: the last unlock (or the moment it was switched on). */
    val lastUnlockMs: Long = 0L,
) {
    /** Absolute wall-clock instant of the wipe. */
    val deadlineMs: Long get() = lastUnlockMs + intervalMs

    /** Switched on, a countdown is running and the interval is valid. */
    fun isReady(): Boolean = enabled && lastUnlockMs > 0 && intervalMs >= MIN_INTERVAL_MS

    fun remainingMs(nowMs: Long = System.currentTimeMillis()): Long =
        if (lastUnlockMs == 0L) intervalMs else deadlineMs - nowMs

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        isReady() && remainingMs(nowMs) <= 0

    companion object {
        val MIN_INTERVAL_MS: Long = TimeUnit.HOURS.toMillis(1)
        val MAX_INTERVAL_MS: Long = TimeUnit.DAYS.toMillis(60)
        val DEFAULT_INTERVAL_MS: Long = TimeUnit.HOURS.toMillis(48)
    }
}
