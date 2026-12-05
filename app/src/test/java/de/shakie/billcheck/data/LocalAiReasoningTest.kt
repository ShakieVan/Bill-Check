package de.shakie.billcheck.data

import java.net.URL
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAiReasoningTest {
    // ---- reading the server's answer --------------------------------------------------------

    @Test
    fun `qwen 4 is found by its loaded alias and by its key`() {
        val byAlias = parseLocalAiReasoningOptions(MODELS, "qwen4-35b-a3b")
        val byKey = parseLocalAiReasoningOptions(MODELS, "qwen/qwen4-35b-a3b")

        assertEquals(listOf("off", "low", "high", "xhigh"), byAlias?.options)
        assertEquals("high", byAlias?.serverDefault)
        assertEquals(byAlias, byKey)
    }

    @Test
    fun `qwen 3_8 without a model profile only offers off and on`() {
        val options = parseLocalAiReasoningOptions(MODELS, "qwen3.8-27b")

        assertEquals(listOf("off", "on"), options?.options)
        assertEquals("on", options?.serverDefault)
        assertEquals("off", options?.lowest)
    }

    @Test
    fun `qwen 3_8 with its model profile offers off and its three levels`() {
        val options = parseLocalAiReasoningOptions(MODELS, "qwen/qwen3.8-27b")

        assertEquals(listOf("off", "low", "medium", "xhigh"), options?.options)
        assertEquals("off", options?.lowest)
        assertEquals("xhigh", options?.serverDefault)
        // A variant name finds the same entry.
        assertEquals(options, parseLocalAiReasoningOptions(MODELS, "qwen/qwen3.8-27b@q8_0"))
    }

    @Test
    fun `a model that only knows off and on keeps exactly these two entries`() {
        val options = parseLocalAiReasoningOptions(MODELS, "google/gemma-4-26b-a4b@q4_k_m")

        assertEquals(listOf("off", "on"), options?.options)
        assertEquals("on", options?.serverDefault)
    }

    @Test
    fun `on is not offered next to concrete levels`() {
        val options = localAiReasoningOptionsOf(listOf("on", "high", "off", "low"), "on")

        assertEquals(listOf("off", "low", "high"), options?.options)
        // The default named a setting that is not offered, so it is not kept either.
        assertNull(options?.serverDefault)
    }

    @Test
    fun `levels are ordered from the lowest to the highest whatever the server order`() {
        val options = localAiReasoningOptionsOf(
            listOf("xhigh", " low ", "off", "minimal", "high", "medium", "low"),
            null,
        )

        assertEquals(listOf("off", "minimal", "low", "medium", "high", "xhigh"), options?.options)
    }

    @Test
    fun `settings the chat endpoint cannot express are left out`() {
        assertEquals(
            listOf("off", "low"),
            localAiReasoningOptionsOf(listOf("off", "max", "low", "auto"), null)?.options,
        )
        assertNull(localAiReasoningOptionsOf(listOf("max"), "max"))
    }

    @Test
    fun `missing model information yields no options`() {
        // Not listed at all, listed without reasoning settings, and listed with an empty list.
        assertNull(parseLocalAiReasoningOptions(MODELS, "not-installed"))
        assertNull(parseLocalAiReasoningOptions(MODELS, "text-embedding-nomic-embed-text-v1.5"))
        assertNull(parseLocalAiReasoningOptions(MODELS, "no-reasoning-llm"))
        assertNull(parseLocalAiReasoningOptions(MODELS, "empty-reasoning-llm"))
        assertNull(parseLocalAiReasoningOptions(MODELS, " "))
        // The OpenAI-compatible list and broken answers carry no reasoning settings.
        assertNull(parseLocalAiReasoningOptions("""{"data":[{"id":"qwen4-35b-a3b"}]}""", "qwen4-35b-a3b"))
        assertNull(parseLocalAiReasoningOptions("<html>502 Bad Gateway</html>", "qwen4-35b-a3b"))
        assertNull(parseLocalAiReasoningOptions("", "qwen4-35b-a3b"))
    }

    @Test
    fun `reported settings map to the reasoning_effort of the chat endpoint`() {
        assertEquals("none", localAiReasoningEffort("off"))
        assertEquals("none", localAiReasoningEffort("none"))
        assertEquals("low", localAiReasoningEffort("low"))
        assertEquals("medium", localAiReasoningEffort("Medium"))
        assertEquals("xhigh", localAiReasoningEffort("xhigh"))
        assertEquals("high", localAiReasoningEffort("on"))
        assertNull(localAiReasoningEffort("max"))
    }

    // ---- which choice applies ---------------------------------------------------------------

    @Test
    fun `the lowest level is preselected and never the model default`() {
        val qwen4 = LocalAiReasoningOptions(listOf("off", "low", "high", "xhigh"), serverDefault = "high")
        val withoutOff = LocalAiReasoningOptions(listOf("low", "medium", "xhigh"), serverDefault = "medium")

        assertEquals("off", resolveLocalAiReasoningChoice(qwen4, saved = null, legacyReasoningOn = false))
        assertEquals("low", resolveLocalAiReasoningChoice(withoutOff, saved = null, legacyReasoningOn = false))
    }

    @Test
    fun `a saved choice is kept while the model offers it`() {
        val options = LocalAiReasoningOptions(listOf("off", "low", "high", "xhigh"), serverDefault = "high")

        assertEquals("xhigh", resolveLocalAiReasoningChoice(options, saved = "xhigh", legacyReasoningOn = false))
        // Off stays off even though the model itself would default to a higher level.
        assertEquals("off", resolveLocalAiReasoningChoice(options, saved = "off", legacyReasoningOn = true))
    }

    @Test
    fun `changing to a model without the saved level falls back to its lowest level`() {
        val memory = LocalAiReasoningMemory()
        memory.rememberOptions(SERVER, "qwen4-35b-a3b", parseLocalAiReasoningOptions(MODELS, "qwen4-35b-a3b"))
        memory.rememberSelection(SERVER, "qwen4-35b-a3b", "xhigh")
        val qwen38 = parseLocalAiReasoningOptions(MODELS, "qwen3.8-27b")!!
        memory.rememberOptions(SERVER, "qwen3.8-27b", qwen38)

        // The other model has no choice of its own yet: it starts at its lowest level ...
        assertEquals(
            "off",
            resolveLocalAiReasoningChoice(qwen38, memory.entry(SERVER, "qwen3.8-27b")?.selected, false),
        )
        // ... and so does a model whose profile no longer offers what was saved for it.
        assertEquals("off", resolveLocalAiReasoningChoice(qwen38, saved = "xhigh", legacyReasoningOn = false))
        // Qwen 3.8 with its profile knows "xhigh" but not the "high" of Qwen 4.
        val qwen38Profile = parseLocalAiReasoningOptions(MODELS, "qwen/qwen3.8-27b")!!
        assertEquals("off", resolveLocalAiReasoningChoice(qwen38Profile, saved = "high", legacyReasoningOn = false))
        assertEquals("xhigh", resolveLocalAiReasoningChoice(qwen38Profile, saved = "xhigh", legacyReasoningOn = false))
        // The first model keeps its own choice for when it is selected again.
        assertEquals("xhigh", memory.entry(SERVER, "qwen4-35b-a3b")?.selected)
    }

    @Test
    fun `the former switch applies only where nothing was saved for the model`() {
        val levels = LocalAiReasoningOptions(listOf("off", "low", "high", "xhigh"))
        val onOff = LocalAiReasoningOptions(listOf("off", "on"))
        val withoutHigh = LocalAiReasoningOptions(listOf("off", "low", "medium"))

        assertEquals("high", resolveLocalAiReasoningChoice(levels, saved = null, legacyReasoningOn = true))
        assertEquals("on", resolveLocalAiReasoningChoice(onOff, saved = null, legacyReasoningOn = true))
        assertEquals("off", resolveLocalAiReasoningChoice(withoutHigh, saved = null, legacyReasoningOn = true))
        assertEquals("low", resolveLocalAiReasoningChoice(levels, saved = "low", legacyReasoningOn = true))
    }

    @Test
    fun `single receipts are sent without reasoning until a level is saved`() {
        assertEquals("none", localAiReceiptReasoningEffort(saved = null, legacyReasoningOn = false))
        assertEquals("high", localAiReceiptReasoningEffort(saved = null, legacyReasoningOn = true))
        assertEquals("none", localAiReceiptReasoningEffort(saved = "off", legacyReasoningOn = true))
        assertEquals("xhigh", localAiReceiptReasoningEffort(saved = "xhigh", legacyReasoningOn = false))
        assertEquals("high", localAiReceiptReasoningEffort(saved = "on", legacyReasoningOn = false))
        // A saved value that the chat endpoint cannot express never switches reasoning on.
        assertEquals("none", localAiReceiptReasoningEffort(saved = "max", legacyReasoningOn = true))
    }

    // ---- what is remembered -----------------------------------------------------------------

    @Test
    fun `choices are remembered per server and model`() {
        val memory = LocalAiReasoningMemory()
        memory.rememberOptions(SERVER, "qwen4-35b-a3b", LocalAiReasoningOptions(listOf("off", "low"), "off"))
        memory.rememberSelection(SERVER, "qwen4-35b-a3b", "low")
        memory.rememberSelection("https://other.example.com/v1", "qwen4-35b-a3b", "off")

        val restored = LocalAiReasoningMemory(memory.encode())

        assertEquals(
            LocalAiReasoningEntry(options = listOf("off", "low"), serverDefault = "off", selected = "low"),
            restored.entry("$SERVER/", " qwen4-35b-a3b "),
        )
        assertEquals("off", restored.entry("https://other.example.com/v1", "qwen4-35b-a3b")?.selected)
        assertNull(restored.entry(SERVER, "qwen3.8-27b"))
    }

    @Test
    fun `forgetting the options keeps the saved choice`() {
        val memory = LocalAiReasoningMemory()
        memory.rememberOptions(SERVER, "qwen4-35b-a3b", LocalAiReasoningOptions(listOf("off", "low")))
        memory.rememberSelection(SERVER, "qwen4-35b-a3b", "low")

        memory.rememberOptions(SERVER, "qwen4-35b-a3b", null)

        assertEquals(LocalAiReasoningEntry(selected = "low"), memory.entry(SERVER, "qwen4-35b-a3b"))
        // A model about which nothing at all is known leaves no entry behind.
        memory.rememberOptions(SERVER, "unknown-model", null)
        assertNull(memory.entry(SERVER, "unknown-model"))
    }

    @Test
    fun `unreadable memory starts empty`() {
        assertNull(LocalAiReasoningMemory("not json").entry(SERVER, "qwen4-35b-a3b"))
        assertEquals("{}", LocalAiReasoningMemory(null).encode())
    }

    // ---- asking the server ------------------------------------------------------------------

    @Test
    fun `native model list address keeps a proxy prefix in front of v1`() {
        assertEquals(
            "https://ai.example.com/api/v1/models",
            localAiNativeModelsUrl("https://ai.example.com/v1/"),
        )
        assertEquals(
            "https://chat.example.com:8443/api/api/v1/models",
            localAiNativeModelsUrl("https://chat.example.com:8443/api/v1"),
        )
        assertEquals(
            "https://ai.example.com/api/v1/models",
            localAiNativeModelsUrl("https://ai.example.com"),
        )
    }

    @Test
    fun `catalog asks the native endpoint with the configured authentication`() = runTest {
        val requested = mutableListOf<URL>()
        lateinit var connection: FakeHttpConnection
        val catalog = LocalAiReasoningCatalog { url ->
            requested += url
            FakeHttpConnection(url, 200, MODELS).also { connection = it }
        }

        val options = catalog.query(
            LocalAiSettings(
                baseUrl = "https://ai.example.com/v1",
                model = "qwen4-35b-a3b",
                authType = LocalAiAuthType.BASIC,
                username = "lmstudio",
            ),
            "secret",
        )

        assertEquals(listOf(URL("https://ai.example.com/api/v1/models")), requested)
        assertEquals("Basic bG1zdHVkaW86c2VjcmV0", connection.requestHeaders["Authorization"])
        assertEquals(listOf("off", "low", "high", "xhigh"), options?.options)
        assertTrue(connection.disconnected)
    }

    @Test
    fun `catalog reports an endpoint that refuses the request as an error`() = runTest {
        lateinit var connection: FakeHttpConnection
        val catalog = LocalAiReasoningCatalog { url ->
            FakeHttpConnection(url, 404, "Not Found").also { connection = it }
        }

        val failure = runCatching {
            catalog.query(
                LocalAiSettings(
                    baseUrl = "https://ai.example.com/v1",
                    model = "qwen4-35b-a3b",
                    authType = LocalAiAuthType.BEARER,
                ),
                "token-value",
            )
        }.exceptionOrNull()

        assertEquals("HTTP 404", failure?.message)
        assertTrue(connection.disconnected)
    }

    private companion object {
        const val SERVER = "https://ai.example.com/v1"

        /**
         * Shaped like the answer of LM Studio's GET /api/v1/models. "qwen/qwen4-35b-a3b" and
         * "qwen/qwen3.8-27b" carry the reasoning settings a server reported on 05.12.2026 with
         * the official model profiles; "qwen3.8-27b" is what the same server reported for Qwen 3.8
         * before its profile was installed.
         */
        val MODELS = """
            {
              "models": [
                {
                  "type": "llm",
                  "publisher": "qwen",
                  "key": "qwen/qwen4-35b-a3b",
                  "display_name": "Qwen4 35B A3B",
                  "loaded_instances": [
                    {"id": "qwen4-35b-a3b", "config": {"context_length": 65536, "parallel": 1}}
                  ],
                  "capabilities": {
                    "vision": true,
                    "trained_for_tool_use": true,
                    "reasoning": {"allowed_options": ["off", "low", "high", "xhigh", "on"], "default": "high"}
                  },
                  "variants": ["qwen/qwen4-35b-a3b@q4_k_m"]
                },
                {
                  "type": "llm",
                  "publisher": "lmstudio-community",
                  "key": "qwen3.8-27b",
                  "loaded_instances": [],
                  "capabilities": {
                    "vision": true,
                    "trained_for_tool_use": true,
                    "reasoning": {"allowed_options": ["off", "on"], "default": "on"}
                  }
                },
                {
                  "type": "llm",
                  "publisher": "qwen",
                  "key": "qwen/qwen3.8-27b",
                  "loaded_instances": [],
                  "capabilities": {
                    "vision": true,
                    "trained_for_tool_use": true,
                    "reasoning": {"allowed_options": ["off", "low", "medium", "xhigh", "on"], "default": "xhigh"}
                  },
                  "variants": ["qwen/qwen3.8-27b@q8_0"]
                },
                {
                  "type": "llm",
                  "publisher": "google",
                  "key": "google/gemma-4-26b-a4b",
                  "loaded_instances": [],
                  "capabilities": {
                    "vision": true,
                    "trained_for_tool_use": true,
                    "reasoning": {"allowed_options": ["off", "on"], "default": "on"}
                  },
                  "variants": ["google/gemma-4-26b-a4b@q4_k_m"],
                  "selected_variant": "google/gemma-4-26b-a4b@q4_k_m"
                },
                {
                  "type": "llm",
                  "publisher": "example",
                  "key": "no-reasoning-llm",
                  "loaded_instances": [],
                  "capabilities": {"vision": false, "trained_for_tool_use": false}
                },
                {
                  "type": "llm",
                  "publisher": "example",
                  "key": "empty-reasoning-llm",
                  "loaded_instances": [],
                  "capabilities": {"vision": false, "reasoning": {"allowed_options": [], "default": null}}
                },
                {
                  "type": "embedding",
                  "publisher": "gaianet",
                  "key": "text-embedding-nomic-embed-text-v1.5",
                  "loaded_instances": []
                }
              ]
            }
        """.trimIndent()
    }
}
