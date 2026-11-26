package oblivion.v2.core.guard.detector

/**
 * What the guard has learned about the text of the lock screen's password field.
 *
 * Every text event of that field carries the WHOLE current text: characters that are
 * readable (Android's "Show passwords") and dots for the rest. Counting key presses
 * from that is fragile, because events can arrive twice, a character can be readable
 * only in one event, and after a wrong attempt the system may clear the field without
 * sending an event. So this class remembers, per POSITION in the field, which character
 * was seen readable, and [ending] only returns text when every position of the
 * requested ending is known.
 *
 * Free of Android types so it can be unit tested (see FieldTextMemoryTest).
 */
class FieldTextMemory(private val maskChar: Char = '•') {
    private val known = ArrayList<Char?>()

    /** Number of characters the field has right now. */
    val length: Int get() = known.size

    fun clear() {
        known.clear()
    }

    /** Feeds the complete current text of the field (readable characters and dots). */
    fun update(text: String) {
        // One character less = backspace, the rest stays valid. Much shorter than
        // before = the field was cleared and a new attempt started: forget everything,
        // otherwise a stale character could combine with a new, hidden one.
        if (known.size - text.length > 1) known.clear()
        while (known.size > text.length) known.removeAt(known.size - 1)
        while (known.size < text.length) known.add(null)

        text.forEachIndexed { index, char ->
            if (char != maskChar) {
                known[index] = char
            }
        }
    }

    /** The last [length] characters of the field, or null while any of them was never readable. */
    fun ending(length: Int, minLength: Int): String? {
        if (length < minLength || length > known.size) return null
        val result = StringBuilder(length)
        for (index in known.size - length until known.size) result.append(known[index] ?: return null)
        return result.toString()
    }

    /**
     * The [length] characters directly BEFORE the newest (last) character, or null while
     * any of them was never readable. On the lock screen the newest character is still a
     * dot while the ones before it are already readable.
     */
    fun endingBeforeLast(length: Int, minLength: Int): String? {
        if (length < minLength || length > known.size - 1) return null
        val result = StringBuilder(length)
        for (index in known.size - 1 - length until known.size - 1) result.append(known[index] ?: return null)
        return result.toString()
    }

    /** All fully known endings from the whole field down to [minLength] (for settings without a stored length). */
    fun endings(minLength: Int): List<String> =
        (known.size downTo minLength).mapNotNull { ending(it, minLength) }
}
