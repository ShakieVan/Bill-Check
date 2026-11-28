package de.shakie.billcheck

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import de.shakie.billcheck.data.BatchReceiptImportEntity
import de.shakie.billcheck.data.BatchReceiptImportStatus
import de.shakie.billcheck.data.ReceiptEntity
import de.shakie.billcheck.data.ReceiptReviewState
import de.shakie.billcheck.data.ReceiptWithItems
import de.shakie.billcheck.ui.theme.BillCheckTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BatchReceiptUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun cameraIsTheMainActionAndOtherCaptureWaysSitInTheMenu() {
        var camera = false
        var multiple = false
        compose.setContent {
            BillCheckTheme(darkTheme = false) {
                ReceiptCaptureButtons(
                    onCamera = { camera = true },
                    onGallery = {},
                    onBatchGallery = { multiple = true },
                    onBrowseFolders = {},
                    onManual = {},
                )
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onNodeWithContentDescription(context.getString(R.string.take_photo)).performClick()
        compose.onNodeWithText(context.getString(R.string.manual_entry)).assertDoesNotExist()
        compose.onNodeWithContentDescription(context.getString(R.string.more_capture_options))
            .performClick()
        compose.onNodeWithText(context.getString(R.string.capture_menu_gallery)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.browse_folders)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.manual_entry)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.capture_menu_multiple)).performClick()

        assertTrue(camera)
        assertTrue(multiple)
    }

    @Test
    fun failedBatchImageCanBeRetriedIndividually() {
        var retried: String? = null
        val item = batchItem(BatchReceiptImportStatus.FAILED, "Server nicht erreichbar")
        compose.setContent {
            BillCheckTheme(darkTheme = false) {
                BatchReceiptImportCard(
                    items = listOf(item),
                    onRetry = { retried = it },
                    onCancel = {},
                    onDismiss = {},
                )
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onNodeWithText(context.getString(R.string.batch_processing)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.retry)).performClick()

        assertEquals(item.id, retried)
    }

    @Test
    fun automaticallyCreatedSuspiciousReceiptIsVisiblyMarked() {
        val receipt = receipt().copy(
            reviewState = ReceiptReviewState.required(listOf("CURRENCY_NOT_AVAILABLE=USD")),
        )
        compose.setContent {
            BillCheckTheme(darkTheme = false) {
                ReceiptCard(
                    receiptWithItems = ReceiptWithItems(receipt, emptyList()),
                    homeCurrencyCode = "EUR",
                    onDelete = {},
                    onOpenImage = {},
                    onEdit = {},
                )
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onNodeWithText(
            context.getString(R.string.receipt_currency_needs_review, "USD"),
        ).assertIsDisplayed()
    }

    private fun batchItem(status: String, message: String?) = BatchReceiptImportEntity(
        id = "item",
        batchId = "batch",
        tripId = "trip",
        sortPosition = 0,
        imageUri = "content://image",
        status = status,
        message = message,
        createdAt = 0,
        updatedAt = 0,
    )

    private fun receipt() = ReceiptEntity(
        id = "receipt",
        tripId = "trip",
        occurredAt = 0,
        location = "Sultana",
        checkNumber = "5595",
        amountMinor = 15_595,
        currencyCode = "EGP",
        exchangeRateSnapshot = "55.5",
        exactHomeMinor = 281,
        tipMinor = 0,
        tipCurrencyCode = "EUR",
        tipExchangeRateSnapshot = "1",
        imageUri = null,
        reviewState = ReceiptReviewState.CONFIRMED,
        createdAt = 0,
    )
}
