package oblivion.v2.core.guard.detector

/**
 * Duress password: letters, digits and symbols typed on the keyboard of a
 * password lock screen. Detected from the text field only, which requires
 * Android's "Show passwords" setting (see [SecretDetector]).
 *
 * The LAST character cannot be read (see [SecretConfig.prefixHash]), so the password
 * is recognised by all characters but the last, followed by any key press.
 */
class PasswordDetector(
    expectedHash: String,
    salt: String,
    expectedLength: Int = 0,
    expectedPrefixHash: String = "",
) : SecretDetector(
    expectedHash = expectedHash,
    salt = salt,
    expectedLength = expectedLength,
    expectedPrefixHash = expectedPrefixHash,
    name = "Notfall-Passwort",
    acceptsAnyCharacter = true,
    usesKeypadClicks = false,
)
