package de.shakie.billcheck.data

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Reads the model lists of a real LM Studio on this computer and is skipped unless the environment
 * variable BILLCHECK_TEST_LM_STUDIO is "1". Sends no images and no chat request, so nothing is
 * loaded on the server. The model named in BILLCHECK_TEST_LM_STUDIO_MODEL (default
 * "qwen4-35b-a3b") must be loaded.
 */
class LocalAiModelsIntegrationTest {
    private val client = HttpClient.newHttpClient()
    private val model = System.getenv("BILLCHECK_TEST_LM_STUDIO_MODEL") ?: "qwen4-35b-a3b"

    @Test
    fun theLoadedModelIsOfferedOnceWithWhatTheServerReports() {
        assumeTrue(System.getenv("BILLCHECK_TEST_LM_STUDIO") == "1")
        val data = JSONObject(get("/v1/models")).getJSONArray("data")
        val ids = (0 until data.length()).map { data.getJSONObject(it).getString("id") }

        val choices = localAiModelChoices(ids, get("/api/v1/models"))
        println("ids of the chat endpoint: $ids")
        choices.forEach(::println)

        val loaded = choices.filter { it.loaded == true }
        assertEquals("the loaded model is offered exactly once", 1, loaded.count { it.id == model })
        assertEquals("loaded models come first", loaded, choices.take(loaded.size))
        assertEquals("no id is offered twice", choices.map { it.id }.distinct(), choices.map { it.id })
        assertTrue("only ids the chat endpoint lists are offered", choices.all { it.id in ids })
        assertEquals(true, loaded.first { it.id == model }.readsImages)
        assertTrue("the server names the model", !loaded.first { it.id == model }.displayName.isNullOrBlank())
    }

    private fun get(path: String): String {
        val response = client.send(
            HttpRequest.newBuilder(URI("$SERVER$path")).timeout(Duration.ofSeconds(30)).GET().build(),
            HttpResponse.BodyHandlers.ofString(),
        )
        assertEquals(path, 200, response.statusCode())
        return response.body()
    }

    private companion object {
        const val SERVER = "http://127.0.0.1:1234"
    }
}
