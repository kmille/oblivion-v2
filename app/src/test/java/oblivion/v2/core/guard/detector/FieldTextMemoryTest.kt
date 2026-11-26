package oblivion.v2.core.guard.detector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FieldTextMemoryTest {
    private fun memoryAfter(vararg events: String) = FieldTextMemory().apply { events.forEach(::update) }

    @Test
    fun `nur das letzte Zeichen ist je Ereignis lesbar`() {
        assertEquals("abcd", memoryAfter("a", "•b", "••c", "•••d").ending(4, 4))
    }

    @Test
    fun `doppelte Ereignisse und spaetes Verdecken stoeren nicht`() {
        val memory = memoryAfter("•", "a", "a", "••", "•b", "•b", "•••", "••c", "••c", "••••", "•••d", "•••d", "••••")
        assertEquals("abcd", memory.ending(4, 4))
    }

    @Test
    fun `vollstaendig lesbarer Text`() {
        assertEquals("abcd", memoryAfter("a", "ab", "abc", "abcd").ending(4, 4))
    }

    @Test
    fun `zwei Versuche ohne Leer-Ereignis dazwischen werden nicht vermischt`() {
        val memory = memoryAfter("a", "•b", "••c", "•••d")
        memory.update("1")
        memory.update("•2")
        memory.update("••3")
        memory.update("•••4")
        assertEquals("1234", memory.ending(4, 4))
    }

    @Test
    fun `ein altes Zeichen verbindet sich nie mit einem neuen verdeckten`() {
        val memory = memoryAfter("a", "•b", "••c", "•••d")
        memory.update("•") // new attempt, first character only as a dot
        memory.update("•2")
        memory.update("••3")
        memory.update("•••4")
        assertNull(memory.ending(4, 4))
    }

    @Test
    fun `ein nie lesbares Zeichen verhindert den Vergleich`() {
        assertNull(memoryAfter("•", "a", "••", "•b", "••c").ending(4, 4))
    }

    @Test
    fun `Backspace behaelt den Rest und neues Tippen ueberschreibt`() {
        assertEquals("abcd", memoryAfter("a", "•b", "••x", "•b", "••c", "•••d").ending(4, 4))
    }

    @Test
    fun `zu kurz fuer die erwartete Laenge`() {
        assertNull(memoryAfter("a", "•b", "••c").ending(4, 4))
    }

    @Test
    fun `Laenge unbekannt liefert alle vollstaendig bekannten Endungen`() {
        assertEquals(listOf("abcde", "bcde"), memoryAfter("abcde").endings(4))
    }

    @Test
    fun `leeren vergisst alles`() {
        val memory = memoryAfter("abcd")
        memory.clear()
        assertEquals(0, memory.length)
        assertNull(memory.ending(4, 4))
    }

    @Test
    fun `so meldet das Testhandy die Ereignisse - das letzte Zeichen bleibt ein Punkt`() {
        val memory = memoryAfter("•", "a•", "•b•", "••c•")
        assertNull(memory.ending(4, 4))
        assertEquals("abc", memory.endingBeforeLast(3, 3))
    }

    @Test
    fun `endingBeforeLast braucht alle Zeichen davor lesbar`() {
        assertNull(memoryAfter("•", "a•", "••", "••c•").endingBeforeLast(3, 3))
        assertNull(memoryAfter("a•").endingBeforeLast(3, 3))
    }

    @Test
    fun `endingBeforeLast nach einem neuen Versuch ohne Leer-Ereignis`() {
        val memory = memoryAfter("•", "a•", "•b•", "••c•")
        listOf("•", "1•", "•2•", "••3•").forEach(memory::update)
        assertEquals("123", memory.endingBeforeLast(3, 3))
    }
}
