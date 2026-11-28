package de.shakie.billcheck.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Receipt and statement dates are wall-clock values as printed on paper. They are stored as the
 * epoch milliseconds of that local date-time read as UTC ("floating time"), so an entry keeps
 * its printed day and time wherever the phone travels.
 *
 * Never convert `ReceiptEntity.occurredAt` or `StatementLineEntity.occurredOn` with the device
 * time zone. Real instants such as `createdAt` or `updatedAt` are not wall-clock values.
 */
object WallClock {
    fun toMillis(dateTime: LocalDateTime): Long = dateTime.toInstant(ZoneOffset.UTC).toEpochMilli()

    fun toMillis(date: LocalDate): Long = toMillis(date.atStartOfDay())

    fun dateTime(millis: Long): LocalDateTime =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC)

    fun date(millis: Long): LocalDate = dateTime(millis).toLocalDate()

    /** The current local date and time of the device as a wall-clock value. */
    fun now(zoneId: ZoneId = ZoneId.systemDefault()): Long = toMillis(LocalDateTime.now(zoneId))

    /**
     * Converts a real instant into the wall-clock value it shows in [zoneId]. Used for data
     * written before schema 9, which stored instants, and for instants used as a date fallback.
     */
    fun fromInstant(instantMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        toMillis(LocalDateTime.ofInstant(Instant.ofEpochMilli(instantMillis), zoneId))

    /**
     * Converts a statement date written before schema 9. Those were always local midnights of
     * the zone the phone was in at entry. Read in another zone they sit a few hours before or
     * after midnight, so the nearest midnight restores the printed calendar day.
     */
    fun fromLegacyStatementDate(instantMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        toMillis(
            LocalDateTime.ofInstant(Instant.ofEpochMilli(instantMillis), zoneId)
                .plusHours(12)
                .toLocalDate(),
        )
}
