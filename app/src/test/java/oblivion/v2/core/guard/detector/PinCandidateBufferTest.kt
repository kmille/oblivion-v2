package oblivion.v2.core.guard.detector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinCandidateBufferTest {
    private fun bufferOf(digits: String, maxLength: Int = 64) =
        PinCandidateBuffer(maxLength).apply { digits.forEach { append(it) } }

    @Test
    fun `the duress pin still matches after one failed attempt`() {
        val buffer = bufferOf("1111" + "1234")
        assertEquals(listOf("1234"), buffer.candidates(exactLength = 4, minLength = 4))
    }

    @Test
    fun `the duress pin still matches after several failed attempts`() {
        val buffer = bufferOf("1111" + "2222" + "9999" + "1234")
        assertEquals(listOf("1234"), buffer.candidates(exactLength = 4, minLength = 4))
    }

    @Test
    fun `no candidate until the expected length is reached`() {
        assertTrue(bufferOf("123").candidates(exactLength = 4, minLength = 4).isEmpty())
    }

    @Test
    fun `unknown length returns all suffixes from longest to shortest`() {
        assertEquals(
            listOf("123456", "23456", "3456", "456"),
            bufferOf("123456").candidates(exactLength = 0, minLength = 3),
        )
    }

    @Test
    fun `unknown length respects the minimum length`() {
        assertTrue(bufferOf("12").candidates(exactLength = 0, minLength = 4).isEmpty())
    }

    @Test
    fun `delete removes the last digit`() {
        val buffer = bufferOf("12345")
        buffer.deleteLast()
        assertEquals(listOf("1234"), buffer.candidates(exactLength = 4, minLength = 4))
    }

    @Test
    fun `delete on an empty buffer does not throw`() {
        val buffer = PinCandidateBuffer()
        buffer.deleteLast()
        assertEquals(0, buffer.length)
    }

    @Test
    fun `clear discards the current input`() {
        val buffer = bufferOf("1234")
        buffer.clear()
        assertEquals(0, buffer.length)
        assertTrue(buffer.candidates(exactLength = 4, minLength = 4).isEmpty())
    }

    @Test
    fun `the window slides from the left beyond the maximum size`() {
        val buffer = bufferOf("123456", maxLength = 4)
        assertEquals(4, buffer.length)
        assertEquals(listOf("3456"), buffer.candidates(exactLength = 4, minLength = 4))
    }

    @Test
    fun `the sliding window keeps a recent duress pin`() {
        val buffer = bufferOf("9".repeat(80) + "1234")
        assertEquals(listOf("1234"), buffer.candidates(exactLength = 4, minLength = 4))
    }

    @Test
    fun `truncate realigns the buffer to the cursor`() {
        val buffer = bufferOf("123456")
        buffer.truncateTo(4)
        assertEquals(listOf("1234"), buffer.candidates(exactLength = 4, minLength = 4))
    }

    @Test
    fun `truncate beyond the current size changes nothing`() {
        val buffer = bufferOf("1234")
        buffer.truncateTo(10)
        assertEquals(4, buffer.length)
    }

    @Test
    fun `an expected length below the minimum yields no candidate`() {
        assertTrue(bufferOf("123456").candidates(exactLength = 2, minLength = 4).isEmpty())
    }

    @Test
    fun `candidatesOf liefert die letzten Zeichen eines beliebigen Textes`() {
        assertEquals(listOf("abcd"), PinCandidateBuffer.candidatesOf("xyabcd", exactLength = 4, minLength = 4))
        assertTrue(PinCandidateBuffer.candidatesOf("abc", exactLength = 4, minLength = 4).isEmpty())
    }
}
