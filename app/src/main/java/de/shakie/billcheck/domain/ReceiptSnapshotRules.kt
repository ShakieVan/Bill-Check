package de.shakie.billcheck.domain

data class TipSnapshot(
    val minor: Long,
    val currencyCode: String,
)

object ReceiptSnapshotRules {
    fun tipForEdit(
        existingTipMinor: Long,
        existingTipCurrencyCode: String,
        currentDefaultTipMinor: Long,
        currentDefaultTipCurrencyCode: String,
        selected: Boolean,
        /** Amount typed in the editor; keeps the currency rule below. Null = keep or default. */
        enteredTipMinor: Long? = null,
    ): TipSnapshot = when {
        !selected -> TipSnapshot(0, existingTipCurrencyCode)
        existingTipMinor > 0 -> TipSnapshot(enteredTipMinor ?: existingTipMinor, existingTipCurrencyCode)
        else -> TipSnapshot(enteredTipMinor ?: currentDefaultTipMinor, currentDefaultTipCurrencyCode)
    }
}
