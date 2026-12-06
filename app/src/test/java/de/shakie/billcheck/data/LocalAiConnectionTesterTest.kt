package de.shakie.billcheck.data

import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAiConnectionTesterTest {
    @Test
    fun basicAuthenticationLoadsConfiguredModel() = runTest {
        val connection = FakeHttpConnection(
            URL("https://ai.example.com/v1/models"),
            200,
            """{"data":[{"id":"qwen3.8-27b-q8"}]}""",
        )
        val tester = LocalAiConnectionTester { connection }

        val result = tester.test(
            LocalAiSettings(
                baseUrl = "https://ai.example.com/v1/",
                model = "qwen3.8-27b-q8",
                authType = LocalAiAuthType.BASIC,
                username = "lmstudio",
            ),
            "secret",
        )

        assertTrue(result.configuredModelAvailable)
        assertEquals(listOf("qwen3.8-27b-q8"), result.availableModels)
        assertEquals("Basic bG1zdHVkaW86c2VjcmV0", connection.requestHeaders["Authorization"])
        assertTrue(connection.disconnected)
    }

    @Test
    fun bearerAuthenticationReportsMissingConfiguredModel() = runTest {
        val connection = FakeHttpConnection(
            URL("https://ai.example.com/v1/models"),
            200,
            """{"data":[{"id":"another-model"}]}""",
        )
        val tester = LocalAiConnectionTester { connection }

        val result = tester.test(
            LocalAiSettings(
                baseUrl = "https://ai.example.com/v1",
                model = "configured-model",
                authType = LocalAiAuthType.BEARER,
            ),
            "token-value",
        )

        assertFalse(result.configuredModelAvailable)
        assertEquals("Bearer token-value", connection.requestHeaders["Authorization"])
    }

    @Test
    fun listsTheModelsBeforeOneIsEntered() = runTest {
        val tester = LocalAiConnectionTester {
            FakeHttpConnection(it, 200, """{"data":[{"id":"model-a"},{"id":"model-b"}]}""")
        }

        val result = tester.test(
            LocalAiSettings(baseUrl = "https://ai.example.com/v1", model = "", authType = LocalAiAuthType.BEARER),
            "token-value",
        )

        assertFalse(result.configuredModelAvailable)
        assertEquals(listOf("model-a", "model-b"), result.models.map { it.id })
        assertTrue(result.offers(" model-b "))
        assertFalse(result.offers(""))
        assertFalse(result.offers("model-c"))
    }

    @Test
    fun describesTheModelsWithTheNativeListOfTheSameServer() = runTest {
        val requested = mutableListOf<FakeHttpConnection>()
        val tester = LocalAiConnectionTester { url ->
            val body = if (url.path == "/lm/api/v1/models") {
                """{"models":[
                    {"type":"llm","key":"vendor/model-a","display_name":"Model A",
                     "loaded_instances":[{"id":"model-a"}],"capabilities":{"vision":true}},
                    {"type":"embedding","key":"embedder","loaded_instances":[]}
                ]}"""
            } else {
                """{"data":[{"id":"model-a"},{"id":"vendor/model-a"},{"id":"embedder"}]}"""
            }
            FakeHttpConnection(url, 200, body).also(requested::add)
        }

        val result = tester.test(
            LocalAiSettings(
                baseUrl = "https://ai.example.com/lm/v1",
                model = "model-a",
                authType = LocalAiAuthType.BASIC,
                username = "lmstudio",
            ),
            "secret",
        )

        assertEquals(
            listOf("https://ai.example.com/lm/v1/models", "https://ai.example.com/lm/api/v1/models"),
            requested.map { it.url.toString() },
        )
        assertTrue(requested.all { it.requestHeaders["Authorization"] == "Basic bG1zdHVkaW86c2VjcmV0" })
        assertTrue(requested.all { it.disconnected })
        assertTrue(result.configuredModelAvailable)
        assertEquals(
            listOf(LocalAiModelChoice("model-a", "Model A", loaded = true, readsImages = true)),
            result.models,
        )
        // The chat endpoint's own list is kept for judging a hand-typed identifier.
        assertTrue(result.offers("vendor/model-a"))
    }

    @Test
    fun aRefusedNativeListLeavesThePlainModelList() = runTest {
        val tester = LocalAiConnectionTester { url ->
            if (url.path.endsWith("/api/v1/models")) {
                FakeHttpConnection(url, 403, "Forbidden")
            } else {
                FakeHttpConnection(url, 200, """{"data":[{"id":"model-a"}]}""")
            }
        }

        val result = tester.test(
            LocalAiSettings(baseUrl = "https://ai.example.com/v1", model = "model-a", authType = LocalAiAuthType.BEARER),
            "token-value",
        )

        assertTrue(result.configuredModelAvailable)
        assertEquals(listOf(LocalAiModelChoice(id = "model-a")), result.models)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnencryptedRemoteServerUrl() {
        normalizeLocalAiBaseUrl("http://ai.example.com/v1")
    }
}

internal class FakeHttpConnection(
    url: URL,
    private val status: Int,
    private val responseBody: String,
) : HttpURLConnection(url) {
    val requestHeaders = mutableMapOf<String, String>()
    var disconnected = false

    override fun setRequestProperty(key: String, value: String) {
        requestHeaders[key] = value
    }

    override fun getResponseCode(): Int = status

    override fun getInputStream(): InputStream =
        ByteArrayInputStream(responseBody.toByteArray(Charsets.UTF_8))

    override fun getErrorStream(): InputStream? = null

    override fun disconnect() {
        disconnected = true
    }

    override fun usingProxy(): Boolean = false

    override fun connect() = Unit
}
