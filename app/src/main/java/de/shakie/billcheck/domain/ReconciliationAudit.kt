package de.shakie.billcheck.domain

import de.shakie.billcheck.data.ReceiptEntity
import de.shakie.billcheck.data.ReconciliationWithLines
import java.math.BigInteger

enum class StatementTotalCheck { MATCH, MISMATCH, UNAVAILABLE, CURRENCY_MISMATCH }

data class ReconciliationAudit(
    val recognizedLineCount: Int,
    val recognizedLinesWithoutReceiptCount: Int,
    val receiptsWithoutRecognizedLineCount: Int,
    val invalidMatchCount: Int,
    val ambiguousDateCount: Int,
    val receiptsOutsideRecognizedDateRangeCount: Int,
    val duplicateStatementLineCount: Int,
    val duplicateReceiptCount: Int,
    val nonPositiveAmountCount: Int,
    val statementTotals: Map<String, BigInteger>,
    val receiptTotals: Map<String, BigInteger>,
    val matchedReceiptTotals: Map<String, BigInteger>,
    val declaredTotalMinor: BigInteger?,
    val declaredTotalCurrencyCode: String?,
    val declaredTotalDifferenceMinor: BigInteger?,
    val totalCheck: StatementTotalCheck,
)

object ReconciliationAuditor {
    fun audit(
        reconciliation: ReconciliationWithLines,
        receipts: List<ReceiptEntity>,
    ): ReconciliationAudit {
        val receiptById = receipts.associateBy { it.id }
        val currentMatchedIds = reconciliation.lines.flatMap { it.matches }
            .mapTo(mutableSetOf()) { it.receiptId }
        val effectiveStatuses = reconciliation.lines.map { related ->
            val receipt = related.matches.singleOrNull()?.receiptId?.let(receiptById::get)
            when {
                related.line.acceptedWithoutReceipt -> ReconciliationStatus.ACCEPTED
                receipt != null -> ReconciliationMatcher.suggestedStatus(related.line, receipt)
                else -> related.line.status
            }
        }
        val statementTotals = totalsByCurrency(
            reconciliation.lines.map { it.line.currencyCode to it.line.amountMinor },
        )
        val receiptTotals = totalsByCurrency(
            receipts.map { it.currencyCode to it.amountMinor },
        )
        val matchedReceiptTotals = totalsByCurrency(
            receipts.filter { it.id in currentMatchedIds }
                .map { it.currencyCode to it.amountMinor },
        )
        val declaredMinor = reconciliation.reconciliation.declaredTotalMinor?.let(BigInteger::valueOf)
        val declaredCurrency = reconciliation.reconciliation.declaredTotalCurrencyCode
        val computedDeclaredCurrency = declaredCurrency?.let(statementTotals::get)
        val totalCheck = when {
            declaredMinor == null || declaredCurrency == null -> StatementTotalCheck.UNAVAILABLE
            reconciliation.lines.any {
                !it.line.currencyCode.equals(declaredCurrency, ignoreCase = true)
            } -> StatementTotalCheck.CURRENCY_MISMATCH
            computedDeclaredCurrency == declaredMinor -> StatementTotalCheck.MATCH
            else -> StatementTotalCheck.MISMATCH
        }
        val statementDates = reconciliation.lines.mapNotNull { related ->
            related.line.occurredOn?.let(WallClock::date)
        }
        val minDate = statementDates.minOrNull()
        val maxDate = statementDates.maxOrNull()
        val receiptsOutsideRange = if (minDate == null || maxDate == null) 0 else receipts.count {
            val date = WallClock.date(it.occurredAt)
            date < minDate || date > maxDate
        }
        val statementFingerprints = reconciliation.lines.map { related ->
            listOf(
                related.line.occurredOn?.toString().orEmpty(),
                ReconciliationMatcher.normalizeCheckNumber(related.line.checkNumber),
                related.line.amountMinor.toString(),
                related.line.currencyCode.uppercase(),
            ).joinToString("|")
        }
        val receiptFingerprints = receipts.map { receipt ->
            listOf(
                receipt.occurredAt.toString(),
                ReconciliationMatcher.normalizeCheckNumber(receipt.checkNumber),
                receipt.amountMinor.toString(),
                receipt.currencyCode.uppercase(),
            ).joinToString("|")
        }
        return ReconciliationAudit(
            recognizedLineCount = reconciliation.lines.size,
            recognizedLinesWithoutReceiptCount = reconciliation.lines.count {
                it.matches.isEmpty() && !it.line.acceptedWithoutReceipt
            },
            receiptsWithoutRecognizedLineCount = receipts.count { it.id !in currentMatchedIds },
            invalidMatchCount = reconciliation.lines.indices.count { index ->
                reconciliation.lines[index].matches.isNotEmpty() &&
                    effectiveStatuses[index] == ReconciliationStatus.NOT_FOUND
            },
            ambiguousDateCount = reconciliation.lines.count { it.line.dateAmbiguous },
            receiptsOutsideRecognizedDateRangeCount = receiptsOutsideRange,
            duplicateStatementLineCount = duplicateExcess(statementFingerprints),
            duplicateReceiptCount = duplicateExcess(receiptFingerprints),
            nonPositiveAmountCount = reconciliation.lines.count { it.line.amountMinor <= 0 } +
                receipts.count { it.amountMinor <= 0 },
            statementTotals = statementTotals,
            receiptTotals = receiptTotals,
            matchedReceiptTotals = matchedReceiptTotals,
            declaredTotalMinor = declaredMinor,
            declaredTotalCurrencyCode = declaredCurrency,
            declaredTotalDifferenceMinor = if (declaredMinor != null && computedDeclaredCurrency != null) {
                declaredMinor.subtract(computedDeclaredCurrency)
            } else null,
            totalCheck = totalCheck,
        )
    }

    /**
     * What the hotel charges beyond the receipts, per currency; positive means the hotel charges
     * more. Lines accepted as known are left out. Receipts count when they are linked to this
     * statement or, when the statement has dates, fall inside its date range, so an interim
     * statement is not compared with receipts from after its end.
     */
    fun chargedBeyondReceipts(
        reconciliation: ReconciliationWithLines,
        receipts: List<ReceiptEntity>,
    ): Map<String, BigInteger> {
        val matchedIds = reconciliation.lines.flatMap { it.matches }.mapTo(mutableSetOf()) { it.receiptId }
        val dates = reconciliation.lines.mapNotNull { related -> related.line.occurredOn?.let(WallClock::date) }
        val first = dates.minOrNull()
        val last = dates.maxOrNull()
        val receiptsInScope = receipts.filter { receipt ->
            receipt.id in matchedIds || first == null || last == null ||
                WallClock.date(receipt.occurredAt) in first..last
        }
        val charged = totalsByCurrency(
            reconciliation.lines.filterNot { it.line.acceptedWithoutReceipt }
                .map { it.line.currencyCode to it.line.amountMinor },
        )
        val covered = totalsByCurrency(receiptsInScope.map { it.currencyCode to it.amountMinor })
        return (charged.keys + covered.keys).associateWith { currency ->
            (charged[currency] ?: BigInteger.ZERO).subtract(covered[currency] ?: BigInteger.ZERO)
        }
    }

    private fun totalsByCurrency(values: List<Pair<String, Long>>): Map<String, BigInteger> = values
        .groupBy { it.first.uppercase() }
        .mapValues { (_, entries) ->
            entries.fold(BigInteger.ZERO) { total, (_, value) -> total.add(BigInteger.valueOf(value)) }
        }

    private fun duplicateExcess(values: List<String>): Int = values.groupingBy { it }.eachCount()
        .values.sumOf { count -> (count - 1).coerceAtLeast(0) }
}
