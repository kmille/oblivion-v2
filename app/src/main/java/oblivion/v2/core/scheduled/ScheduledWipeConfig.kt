package oblivion.v2.core.scheduled

/** A single wipe planned for one exact date and time. */
data class ScheduledWipeConfig(
    val enabled: Boolean = false,
    val wipeAtMs: Long = 0L,
) {
    val isPlanned: Boolean get() = enabled && wipeAtMs > 0L

    fun remainingMs(nowMs: Long = System.currentTimeMillis()): Long =
        if (!enabled) 0L else wipeAtMs - nowMs
}
