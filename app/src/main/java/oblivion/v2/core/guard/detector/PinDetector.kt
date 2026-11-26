package oblivion.v2.core.guard.detector

/** Duress PIN: digits typed on the lock screen's number pad. */
class PinDetector(
    expectedHash: String,
    salt: String,
    expectedLength: Int = 0,
) : SecretDetector(
    expectedHash = expectedHash,
    salt = salt,
    expectedLength = expectedLength,
    name = "Notfall-PIN",
    acceptsAnyCharacter = false,
    usesKeypadClicks = true,
)
