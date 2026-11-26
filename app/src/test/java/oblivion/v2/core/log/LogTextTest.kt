package oblivion.v2.core.log

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class LogTextTest {
    @Test
    fun `duration shows days hours and minutes`() {
        val ms = TimeUnit.DAYS.toMillis(2) + TimeUnit.HOURS.toMillis(3) + TimeUnit.MINUTES.toMillis(5)
        assertEquals("2 Tg. 3 Std. 5 Min.", LogText.duration(ms))
    }

    @Test
    fun `duration under a day shows hours and minutes`() {
        assertEquals("3 Std. 0 Min.", LogText.duration(TimeUnit.HOURS.toMillis(3)))
    }

    @Test
    fun `duration under an hour shows minutes and seconds`() {
        assertEquals("5 Min. 10 Sek.", LogText.duration(TimeUnit.MINUTES.toMillis(5) + 10_000))
    }

    @Test
    fun `duration under a minute shows seconds and never goes negative`() {
        assertEquals("40 Sek.", LogText.duration(40_000))
        assertEquals("0 Sek.", LogText.duration(-5_000))
    }

    @Test
    fun `timeWithDistance says whether the time is ahead or already over`() {
        val now = 1_000_000_000_000L
        assertEquals(true, LogText.timeWithDistance(now + 60_000, now).endsWith("(in 1 Min. 0 Sek.)"))
        assertEquals(true, LogText.timeWithDistance(now - 60_000, now).endsWith("(schon seit 1 Min. 0 Sek. abgelaufen)"))
    }
}
