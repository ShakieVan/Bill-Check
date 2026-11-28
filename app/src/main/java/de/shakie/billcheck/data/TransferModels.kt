package de.shakie.billcheck.data

import de.shakie.billcheck.domain.WallClock
import java.time.ZoneId

/** Version 3 stores receipt and statement dates as wall-clock values, see [WallClock]. */
const val TRANSFER_FORMAT_VERSION = 3

/** Last version whose receipt and statement dates were instants of the exporting device. */
const val LEGACY_INSTANT_TRANSFER_FORMAT_VERSION = 2

data class TransferPackage(
    val formatVersion: Int = TRANSFER_FORMAT_VERSION,
    val exportedAt: Long,
    val trips: List<TransferTrip>,
)

/**
 * Converts the dates of an export written before [TRANSFER_FORMAT_VERSION]. The original time
 * zone was never stored, so the importing device's zone is the best available reading.
 */
internal fun TransferPackage.withLegacyInstantsAsWallClock(
    zoneId: ZoneId = ZoneId.systemDefault(),
): TransferPackage = copy(
    formatVersion = TRANSFER_FORMAT_VERSION,
    trips = trips.map { trip ->
        trip.copy(
            receipts = trip.receipts.map { receipt ->
                receipt.copy(occurredAt = WallClock.fromInstant(receipt.occurredAt, zoneId))
            },
            reconciliations = trip.reconciliations.map { reconciliation ->
                reconciliation.copy(
                    lines = reconciliation.lines.map { line ->
                        line.copy(
                            occurredOn = line.occurredOn?.let {
                                WallClock.fromLegacyStatementDate(it, zoneId)
                            },
                        )
                    },
                )
            },
        )
    },
)

data class TransferTrip(
    val id: String,
    val name: String,
    val homeCurrencyCode: String,
    val defaultTipMinor: Long,
    val defaultTipCurrencyCode: String,
    val defaultTipSelected: Boolean,
    val imageStorageMode: String,
    val createdAt: Long,
    val currencies: List<TransferTripCurrency>,
    val receipts: List<TransferReceipt>,
    val reconciliations: List<TransferReconciliation>,
)

data class TransferTripCurrency(
    val currencyCode: String,
    val homeToCurrencyRate: String,
    val exchangeRateMode: String,
    val isDefault: Boolean,
)

data class TransferReceipt(
    val id: String,
    val occurredAt: Long,
    val location: String,
    val checkNumber: String,
    val amountMinor: Long,
    val currencyCode: String,
    val exchangeRateSnapshot: String,
    val exactHomeMinor: Long,
    val tipMinor: Long,
    val tipCurrencyCode: String,
    val tipExchangeRateSnapshot: String,
    val imageEntry: String?,
    val imageMimeType: String?,
    val reviewState: String,
    val createdAt: Long,
    val items: List<TransferReceiptItem>,
    val imageSourceUri: String? = null,
)

data class TransferReceiptItem(
    val id: String,
    val sortPosition: Int,
    val name: String,
    val amountMinor: Long,
    val currencyCode: String,
)

data class TransferReconciliation(
    val id: String,
    val title: String,
    val statementImageEntry: String?,
    val statementImageMimeType: String?,
    val createdAt: Long,
    val lines: List<TransferStatementLine>,
    val statementImageSourceUri: String? = null,
    val analysisSummary: String? = null,
    val analysisUpdatedAt: Long? = null,
    val declaredTotalMinor: Long? = null,
    val declaredTotalCurrencyCode: String? = null,
)

data class TransferStatementLine(
    val id: String,
    val occurredOn: Long?,
    val description: String,
    val checkNumber: String,
    val amountMinor: Long,
    val currencyCode: String,
    val status: String,
    val acceptedWithoutReceipt: Boolean,
    val matchedReceiptId: String?,
    val matchedManually: Boolean,
    val aiSuggestedReceiptId: String? = null,
    val aiConfidence: Int? = null,
    val aiReason: String? = null,
    val sourceDateText: String? = null,
    val dateAmbiguous: Boolean = false,
)

data class ImportTripPreview(
    val sourceId: String,
    val name: String,
    val receiptCount: Int,
    val reconciliationCount: Int,
)

data class ImportPreview(
    val format: TransferFormat,
    val trips: List<ImportTripPreview>,
)

enum class TransferFormat { BILL_CHECK, CSV }

enum class ExportFormat { BILL_CHECK, CSV, PDF }
