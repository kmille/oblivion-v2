package oblivion.v2.core.guard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DuressCodeRulesTest {
    @Test
    fun `PIN die das Ende der echten PIN ist`() {
        assertTrue(DuressCodeRules.conflictsWithRealSecret(false, "1234", "981234"))
        assertTrue(DuressCodeRules.conflictsWithRealSecret(false, "1234", "1234"))
    }

    @Test
    fun `PIN die nicht am Ende steht ist erlaubt`() {
        assertFalse(DuressCodeRules.conflictsWithRealSecret(false, "1234", "123498"))
        assertFalse(DuressCodeRules.conflictsWithRealSecret(false, "5555", "981234"))
    }

    @Test
    fun `Passwort mit gleichem Anfang und einem weiteren Zeichen ist ein Konflikt`() {
        assertTrue(DuressCodeRules.conflictsWithRealSecret(true, "abcd", "abcX"))
        assertTrue(DuressCodeRules.conflictsWithRealSecret(true, "abcd", "abcdefg"))
        assertTrue(DuressCodeRules.conflictsWithRealSecret(true, "abcd", "xxabcyy"))
    }

    @Test
    fun `Passwort bei dem der Anfang ganz am Ende steht loest nicht aus`() {
        assertFalse(DuressCodeRules.conflictsWithRealSecret(true, "abcd", "1234"))
        assertFalse(DuressCodeRules.conflictsWithRealSecret(true, "abcd", "xxabc"))
    }

    @Test
    fun `leere Eingaben sind kein Konflikt`() {
        assertFalse(DuressCodeRules.conflictsWithRealSecret(true, "", "abc"))
        assertFalse(DuressCodeRules.conflictsWithRealSecret(true, "abcd", ""))
    }
}
