package oblivion.v2.core.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64

class PinHasherTest {
    private fun legacySha256(saltB64: String, pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(Base64.getDecoder().decode(saltB64))
        return Base64.getEncoder().encodeToString(md.digest(pin.toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun `the salt is 32 bytes`() {
        assertEquals(32, Base64.getDecoder().decode(PinHasher.newSalt()).size)
    }

    @Test
    fun `two consecutive salts differ`() {
        assertNotEquals(PinHasher.newSalt(), PinHasher.newSalt())
    }

    @Test
    fun `the current hash uses the self-describing pbkdf2 format`() {
        val hash = PinHasher.hash("1234", PinHasher.newSalt())
        val parts = hash.split('$')
        assertEquals(3, parts.size)
        assertEquals("pbkdf2", parts[0])
        assertEquals(PinHasher.PBKDF2_ITERATIONS.toString(), parts[1])
        assertTrue(parts[2].isNotEmpty())
    }

    @Test
    fun `verify accepts the right pin in the current format`() {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash("482913", salt)
        assertTrue(PinHasher.verify("482913", hash, salt))
    }

    @Test
    fun `verify rejects a wrong pin`() {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash("482913", salt)
        assertFalse(PinHasher.verify("482914", hash, salt))
        assertFalse(PinHasher.verify("48291", hash, salt))
        assertFalse(PinHasher.verify("4829130", hash, salt))
        assertFalse(PinHasher.verify("", hash, salt))
    }

    @Test
    fun `verify rejects the right pin with another salt`() {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash("482913", salt)
        assertFalse(PinHasher.verify("482913", hash, PinHasher.newSalt()))
    }

    @Test
    fun `verify still accepts legacy SHA-256 hashes`() {
        val salt = PinHasher.newSalt()
        val legacy = legacySha256(salt, "1234")
        assertTrue(PinHasher.verify("1234", legacy, salt))
        assertFalse(PinHasher.verify("1235", legacy, salt))
    }

    @Test
    fun `the legacy format is detected as such`() {
        val salt = PinHasher.newSalt()
        assertTrue(PinHasher.isLegacyFormat(legacySha256(salt, "1234")))
        assertFalse(PinHasher.isLegacyFormat(PinHasher.hash("1234", salt)))
    }

    @Test
    fun `verify never throws on corrupted input`() {
        val salt = PinHasher.newSalt()
        assertFalse(PinHasher.verify("1234", "pbkdf2\$notanumber\$abc", salt))
        assertFalse(PinHasher.verify("1234", "pbkdf2\$0\$abc", salt))
        assertFalse(PinHasher.verify("1234", "pbkdf2\$-1\$abc", salt))
        assertFalse(PinHasher.verify("1234", "anything", salt))
        assertFalse(PinHasher.verify("1234", PinHasher.hash("1234", salt), "not base64!"))
        assertFalse(PinHasher.verify("1234", "", salt))
        assertFalse(PinHasher.verify("1234", "abc", ""))
    }
}
