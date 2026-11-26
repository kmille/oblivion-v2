package oblivion.v2.core.guard.detector

import android.view.accessibility.AccessibilityEvent
import oblivion.v2.core.crypto.PinHasher
import oblivion.v2.core.guard.GuardConfig
import oblivion.v2.core.guard.GuardDetector
import oblivion.v2.core.log.SecLog

/**
 * Shared engine of the two "type a code on the lock screen" detectors
 * ([PinDetector] and [PasswordDetector]).
 *
 * Two detection paths run side by side because neither is reliable alone:
 *
 *   CLICK  (PIN only) TYPE_VIEW_CLICKED on each key of the lock screen's number
 *          pad; the digit is read from the key's contentDescription. Fires on the
 *          last key press, without pressing "OK".
 *   TEXT   TYPE_VIEW_TEXT_CHANGED of the lock screen's input field: the newly
 *          typed character is read from the text. Needed for passwords (typed
 *          with the keyboard, no number-pad clicks) and as fallback for phones
 *          whose number pad sends no usable clicks. Android only reveals the
 *          characters when "Show passwords" is switched on; otherwise the field
 *          reports dots and nothing can be detected.
 *
 * The password path does NOT count key presses. Every text event carries the whole
 * current field text (readable characters and dots), so the detector keeps a
 * position-indexed memory of the characters it has seen readable and compares the
 * ending of the field once all positions of the expected length are known. That
 * stays correct when events arrive twice, when a character is only readable in the
 * event of the next key press, and when the system clears the field after a wrong
 * attempt WITHOUT sending an event (a shorter text than before starts a new attempt).
 *
 * Android shows a typed character as a dot and makes it readable only in the event of the
 * NEXT key press, so the last character of a password can never be read. The password is
 * therefore also checked as "all characters but the last" against a second, stored hash
 * ([oblivion.v2.core.guard.SecretConfig.prefixHash]); any final key press then completes it.
 *
 * @param expectedLength length of the code, 0 when unknown (older settings).
 * @param acceptsAnyCharacter false = digits only (PIN), true = any character (password).
 * @param usesKeypadClicks whether the CLICK path is used.
 */
abstract class SecretDetector(
    private val expectedHash: String,
    private val salt: String,
    private val expectedLength: Int,
    private val expectedPrefixHash: String = "",
    final override val name: String,
    private val acceptsAnyCharacter: Boolean,
    private val usesKeypadClicks: Boolean,
) : GuardDetector {
    private val clickBuffer = PinCandidateBuffer(MAX_BUFFER)
    private val textBuffer = PinCandidateBuffer(MAX_BUFFER)
    private var textPosition = 0

    // Password path: what is known about the field text, per position (see FieldTextMemory).
    private val fieldMemory = FieldTextMemory(MASKED_CHAR)

    final override fun onEvent(event: AccessibilityEvent): Boolean = when (event.eventType) {
        AccessibilityEvent.TYPE_VIEW_CLICKED,
        AccessibilityEvent.TYPE_VIEW_LONG_CLICKED ->
            usesKeypadClicks && handleClick(event)

        AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED,
        AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED -> handleText(event)

        else -> false
    }

    final override fun reset() {
        clickBuffer.clear()
        textBuffer.clear()
        textPosition = 0
        fieldMemory.clear()
    }

    private fun handleClick(event: AccessibilityEvent): Boolean {
        val description = event.contentDescription?.toString()?.lowercase()?.trim().orEmpty()
        if (description.isEmpty()) return false

        return when (description) {
            KEY_DELETE -> {
                if (event.eventType == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED) clickBuffer.clear()
                else clickBuffer.deleteLast()
                false
            }
            KEY_OK, KEY_ENTER -> matches(clickBuffer, "Klick/Bestätigen")
            else -> {
                val key = description.firstOrNull() ?: return false
                if (!key.isDigit()) return false
                clickBuffer.append(key)
                matches(clickBuffer, "Klick")
            }
        }
    }

    private fun handleText(event: AccessibilityEvent): Boolean {
        val text = event.text?.firstOrNull()?.toString()
        if (text.isNullOrEmpty()) {
            // Field was emptied (new attempt): start over.
            textBuffer.clear()
            textPosition = 0
            fieldMemory.clear()
            return false
        }
        if (acceptsAnyCharacter) return handlePasswordText(text)

        // PIN fallback (digits only): follow the cursor position.
        if (textPosition > text.length) {
            // A character was deleted.
            if (textPosition > 0) {
                textPosition--
                textBuffer.truncateTo(textPosition)
            }
            return false
        }

        val typed = text.elementAtOrNull(textPosition) ?: return false
        if (typed == MASKED_CHAR || !typed.isDigit()) return false

        if (textBuffer.length < MAX_BUFFER) textBuffer.append(typed)
        textPosition++

        return matches(textBuffer, "Text")
    }

    /**
     * Password path, see the class comment and [FieldTextMemory].
     */
    private fun handlePasswordText(text: String): Boolean {
        fieldMemory.update(text)

        val candidates = if (expectedLength > 0) {
            listOfNotNull(fieldMemory.ending(expectedLength, GuardConfig.MIN_SECRET_LENGTH))
        } else {
            fieldMemory.endings(GuardConfig.MIN_SECRET_LENGTH)
        }
        if (matchesAny(candidates, "Text")) return true

        // The newest character is still a dot (it becomes readable only with the next key
        // press), so compare the characters BEFORE it with the stored prefix hash.
        if (expectedPrefixHash.isNotEmpty() && expectedLength > 1) {
            val prefix = fieldMemory.endingBeforeLast(expectedLength - 1, GuardConfig.MIN_SECRET_LENGTH - 1)
            if (prefix != null && PinHasher.verify(prefix, expectedPrefixHash, salt)) {
                SecLog.d(name, "match via prefix")
                return true
            }
        }
        return false
    }

    // Exactly one PBKDF2 calculation per key press when the length is known; only
    // legacy settings (cheap SHA-256) fall back to checking every ending.
    private fun matches(buffer: PinCandidateBuffer, path: String): Boolean =
        matchesAny(buffer.candidates(expectedLength, GuardConfig.MIN_SECRET_LENGTH), path)

    private fun matchesAny(candidates: List<String>, path: String): Boolean {
        if (expectedHash.isEmpty() || salt.isEmpty()) return false
        for (candidate in candidates) {
            if (PinHasher.verify(candidate, expectedHash, salt)) {
                SecLog.d(name, "match via $path")
                return true
            }
        }
        return false
    }

    private companion object {
        private const val MASKED_CHAR: Char = '•'
        private const val MAX_BUFFER: Int = PinCandidateBuffer.DEFAULT_MAX_LENGTH
        private const val KEY_DELETE = "delete"
        private const val KEY_OK = "ok"
        private const val KEY_ENTER = "enter"
    }
}
