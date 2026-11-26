package oblivion.v2.core.guard

/**
 * Safety rules for choosing a duress code: it must never fire while the owner types the
 * real PIN or password.
 */
object DuressCodeRules {
    /**
     * True when typing the REAL PIN / password would trigger the duress code.
     *
     * - PIN: fires when its digits are the last digits typed, so the real PIN must not end
     *   with it (real 981234 / duress 1234).
     * - Password: the last character cannot be read, so it fires when all characters but
     *   the last are typed and any key follows. The real password must therefore not
     *   contain that beginning followed by at least one more character.
     */
    fun conflictsWithRealSecret(isPassword: Boolean, secret: String, realSecret: String): Boolean {
        if (secret.isEmpty() || realSecret.isEmpty()) return false
        if (realSecret.endsWith(secret)) return true
        if (!isPassword) return false

        val beginning = secret.dropLast(1)
        var at = realSecret.indexOf(beginning)
        while (at >= 0) {
            if (at + beginning.length < realSecret.length) return true
            at = realSecret.indexOf(beginning, at + 1)
        }
        return false
    }
}
