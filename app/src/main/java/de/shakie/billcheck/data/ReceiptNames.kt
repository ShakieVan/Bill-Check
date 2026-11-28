package de.shakie.billcheck.data

import android.content.Context
import de.shakie.billcheck.R
import de.shakie.billcheck.domain.WallClock
import java.time.format.DateTimeFormatter

private val fallbackDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.uuuu")
private val fallbackTime: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Name shown for a receipt without location, built from its printed date and time. */
fun receiptFallbackName(context: Context, occurredAt: Long): String {
    val dateTime = WallClock.dateTime(occurredAt)
    return context.getString(
        R.string.receipt_untitled,
        dateTime.format(fallbackDate),
        dateTime.format(fallbackTime),
    )
}

/** The location, or the date-and-time based fallback name when no location was entered. */
fun ReceiptEntity.displayName(context: Context): String =
    location.ifBlank { receiptFallbackName(context, occurredAt) }
