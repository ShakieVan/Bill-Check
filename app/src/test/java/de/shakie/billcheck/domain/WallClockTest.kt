package de.shakie.billcheck.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

class WallClockTest {
    private val cairo = ZoneId.of("Africa/Cairo")
    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `stored date and time do not depend on the device time zone`() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone(cairo))
            val stored = WallClock.toMillis(LocalDateTime.of(2026, 8, 10, 19, 42))
            val storedDay = WallClock.toMillis(LocalDate.of(2026, 8, 10))

            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))

            assertEquals(LocalDateTime.of(2026, 8, 10, 19, 42), WallClock.dateTime(stored))
            assertEquals(LocalDate.of(2026, 8, 10), WallClock.date(storedDay))
            assertEquals(LocalDateTime.of(2026, 8, 10, 0, 0), WallClock.dateTime(storedDay))
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun `an instant becomes the wall clock value of the given zone`() {
        val instant = LocalDateTime.of(2026, 8, 10, 19, 42).atZone(cairo).toInstant().toEpochMilli()

        assertEquals(
            LocalDateTime.of(2026, 8, 10, 19, 42),
            WallClock.dateTime(WallClock.fromInstant(instant, cairo)),
        )
        assertEquals(
            LocalDateTime.of(2026, 8, 10, 18, 42),
            WallClock.dateTime(WallClock.fromInstant(instant, berlin)),
        )
    }

    @Test
    fun `legacy statement dates return to their printed day from any zone`() {
        val enteredInCairo = LocalDate.of(2026, 8, 10).atStartOfDay(cairo).toInstant().toEpochMilli()
        val enteredInBerlin = LocalDate.of(2026, 8, 10).atStartOfDay(berlin).toInstant().toEpochMilli()
        val expected = WallClock.toMillis(LocalDate.of(2026, 8, 10))

        // Read west of the entry zone the old value showed the evening before.
        assertEquals(expected, WallClock.fromLegacyStatementDate(enteredInCairo, berlin))
        // Read east of it the old value showed the early morning of the same day.
        assertEquals(expected, WallClock.fromLegacyStatementDate(enteredInBerlin, cairo))
        assertEquals(expected, WallClock.fromLegacyStatementDate(enteredInBerlin, berlin))
    }
}
