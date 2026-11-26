package oblivion.v2.core.guard

/**
 * One duress code: a PIN (digits) or a password (any characters) that, when typed
 * on the lock screen, wipes the phone. Only a salted PBKDF2 hash is stored,
 * never the code itself.
 */
data class SecretConfig(
    val enabled: Boolean = false,
    val hash: String = "",
    val salt: String = "",
    /** Number of characters; lets the detector check exactly one candidate per key press. */
    val length: Int = 0,
    /**
     * Hash of the code WITHOUT its last character. Only the duress password uses it:
     * on the lock screen Android shows a typed character as a dot at first and makes it
     * readable only in the event of the NEXT key press, so the last character of a
     * password can never be read. The guard therefore recognises the password by all
     * characters but the last, plus any final key press.
     */
    val prefixHash: String = "",
) {
    val configured: Boolean get() = hash.isNotEmpty() && salt.isNotEmpty()

    /** Switched on AND actually set up. */
    val active: Boolean get() = enabled && configured
}

/**
 * Settings of the lock-screen guard ("Wächter"): a duress PIN and a duress
 * password.
 *
 * Two functions of earlier versions are gone on purpose: the "length trap" (wipe
 * on ANY PIN of a given length) and "wipe after N wrong entries". Both could
 * erase a phone by accident.
 */
data class GuardConfig(
    val masterEnabled: Boolean = false,
    val pin: SecretConfig = SecretConfig(),
    val password: SecretConfig = SecretConfig(),
) {
    /** True when at least one duress code would actually react. */
    val anythingActive: Boolean
        get() = masterEnabled && (pin.active || password.active)

    companion object {
        /** Shortest PIN / password the detector accepts. */
        const val MIN_SECRET_LENGTH: Int = 4
    }
}
