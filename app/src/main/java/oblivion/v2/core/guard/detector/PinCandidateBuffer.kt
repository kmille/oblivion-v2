package oblivion.v2.core.guard.detector

/**
 * Buffer of the last characters typed on the lock screen, deliberately free of
 * Android types so it can be unit tested (see PinCandidateBufferTest).
 *
 * Why suffixes rather than the whole buffer: the buffer is only cleared on
 * screen-off or a *successful* unlock, never after a failed attempt. Comparing
 * the whole buffer therefore meant that one mistyped attempt ("1111") left its
 * typed in front of the duress PIN ("1234" -> "11111234") and the secret could
 * never match again until the screen went off. On a tool whose only job is to
 * fire under duress -- where fumbling an attempt is precisely what happens --
 * that made the trigger dead when it mattered.
 *
 * Matching the trailing characters instead means "the last N characters you typed are
 * the secret", which is the documented behaviour (fires on the last keypress,
 * no need to press validate) and survives any number of failed attempts.
 *
 * Trade-off: a duress code that is a *suffix* of the real PIN / password (real
 * "981234", duress "1234") fires on every normal unlock. The app therefore
 * refuses to save such a code (see GuardViewModel.saveSecret).
 */
class PinCandidateBuffer(private val maxLength: Int = DEFAULT_MAX_LENGTH) {
    private val typed = StringBuilder()

    val length: Int get() = typed.length

    // Slides the window instead of growing without bound. Dropping from the
    // front is safe because only trailing typed can form a candidate.
    fun append(c: Char) {
        if (typed.length >= maxLength) typed.deleteCharAt(0)
        typed.append(c)
    }

    fun deleteLast() {
        if (typed.isNotEmpty()) typed.deleteCharAt(typed.length - 1)
    }

    fun clear() {
        typed.setLength(0)
    }

    fun truncateTo(size: Int) {
        if (size in 0 until typed.length) typed.setLength(size)
    }

    /**
     * @param exactLength length of the stored secret, or 0 when unknown.
     *
     * Knowing the length yields a single candidate per keypress, which is what
     * keeps the cost to one PBKDF2 derivation. exactLength is 0 only for
     * configurations written before the length was persisted; those still use
     * the cheap legacy SHA-256, so scanning every suffix is affordable there.
     */
    fun candidates(exactLength: Int, minLength: Int): List<String> =
        candidatesOf(typed.toString(), exactLength, minLength)

    companion object {
        const val DEFAULT_MAX_LENGTH: Int = 64

        /** Same rule as [candidates], for any text (e.g. the complete readable text of a field). */
        fun candidatesOf(text: String, exactLength: Int, minLength: Int): List<String> {
            if (text.length < minLength) return emptyList()
            if (exactLength > 0) {
                if (exactLength < minLength || text.length < exactLength) return emptyList()
                return listOf(text.substring(text.length - exactLength))
            }
            return (text.length downTo minLength).map { text.substring(text.length - it) }
        }
    }
}
