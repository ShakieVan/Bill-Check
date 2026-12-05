package de.shakie.billcheck.data

import de.shakie.billcheck.domain.AiDocumentType
import de.shakie.billcheck.domain.AiExtractionResult
import java.awt.Color
import java.awt.Font
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import javax.imageio.ImageIO
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Talks to a real LM Studio on this computer and is skipped unless the environment variable
 * BILLCHECK_TEST_LM_STUDIO is "1". Uses a drawn receipt only, never private data. The model
 * named in BILLCHECK_TEST_LM_STUDIO_MODEL (default "qwen4-35b-a3b") must be loaded.
 */
class LocalAiReasoningIntegrationTest {
    private val client = HttpClient.newHttpClient()
    private val model = System.getenv("BILLCHECK_TEST_LM_STUDIO_MODEL") ?: "qwen4-35b-a3b"

    @Test
    fun everyReportedReasoningSettingReadsTheSyntheticReceipt() {
        assumeTrue(System.getenv("BILLCHECK_TEST_LM_STUDIO") == "1")
        val listed = client.send(
            HttpRequest.newBuilder(URI("$SERVER/api/v1/models")).timeout(Duration.ofSeconds(30)).GET().build(),
            HttpResponse.BodyHandlers.ofString(),
        )
        assertEquals(200, listed.statusCode())
        val options = parseLocalAiReasoningOptions(listed.body(), model)
        assertNotNull("The server reports no reasoning settings for $model", options)

        val imageBytes = syntheticReceipt()
        for (option in options!!.options) {
            val effort = localAiReasoningEffort(option)!!
            val payload = buildLocalExtractionRequest(
                AiDocumentType.RECEIPT, "EGP", model, "image/png", imageBytes, effort,
            )
            val request = HttpRequest.newBuilder(URI("$SERVER/v1/chat/completions"))
                .timeout(Duration.ofSeconds(240))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            assertEquals("$option is sent as $effort", 200, response.statusCode())
            val message = JSONObject(response.body()).getJSONArray("choices")
                .getJSONObject(0).getJSONObject("message")
            assertEquals(
                "reasoning with $option",
                effort != LOCAL_AI_REASONING_OFF_EFFORT,
                message.optString("reasoning_content", "").isNotBlank(),
            )
            val receipt = parseLocalExtractionResponse(AiDocumentType.RECEIPT, response.body())
            assertTrue(receipt is AiExtractionResult.Receipt)
            assertEquals("77421", (receipt as AiExtractionResult.Receipt).value.checkNumber)
        }
    }

    private fun syntheticReceipt(): ByteArray {
        val image = BufferedImage(600, 440, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        try {
            g.color = Color.WHITE
            g.fillRect(0, 0, image.width, image.height)
            g.color = Color.BLACK
            g.font = Font(Font.MONOSPACED, Font.BOLD, 30)
            listOf(
                "TEST CAFE",
                "CHECK NO. 77421",
                "03 DEC 2026 14:25",
                "1 COFFEE     EGP 125.00",
                "TOTAL        EGP 125.00",
            ).forEachIndexed { index, text -> g.drawString(text, 28, 62 + index * 64) }
        } finally {
            g.dispose()
        }
        return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    }

    private companion object {
        const val SERVER = "http://127.0.0.1:1234"
    }
}
