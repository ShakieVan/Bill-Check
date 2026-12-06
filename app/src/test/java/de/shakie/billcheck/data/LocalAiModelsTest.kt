package de.shakie.billcheck.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalAiModelsTest {
    // What LM Studio lists while Qwen4 is loaded under an identifier of its own.
    private val openAiIds = listOf(
        "qwen4-35b-a3b",
        "qwen/qwen3.8-27b",
        "qwen/qwen4-35b-a3b",
        "text-embedding-nomic-embed-text-v1.5",
    )

    private val native = """
        {"models":[
          {"type":"llm","key":"qwen/qwen3.8-27b","display_name":"Qwen3.8 27B",
           "quantization":{"name":"Q8_0","bits_per_weight":8},"loaded_instances":[],
           "capabilities":{"vision":true},"variants":["qwen/qwen3.8-27b@q8_0"]},
          {"type":"llm","key":"qwen/qwen4-35b-a3b","display_name":"Qwen4 35B A3B",
           "quantization":{"name":"Q4_K_M","bits_per_weight":4},
           "loaded_instances":[{"id":"qwen4-35b-a3b","config":{"context_length":65536}}],
           "capabilities":{"vision":true},"variants":["qwen/qwen4-35b-a3b@q4_k_m"]},
          {"type":"embedding","key":"text-embedding-nomic-embed-text-v1.5",
           "display_name":"Nomic Embed Text v1.5","quantization":{"name":"Q4_K_M"},
           "loaded_instances":[]}
        ]}
    """.trimIndent()

    @Test
    fun `each language model is offered once, the loaded one first and under its instance id`() {
        assertEquals(
            listOf(
                LocalAiModelChoice("qwen4-35b-a3b", "Qwen4 35B A3B", "Q4_K_M", loaded = true, readsImages = true),
                LocalAiModelChoice("qwen/qwen3.8-27b", "Qwen3.8 27B", "Q8_0", loaded = false, readsImages = true),
            ),
            localAiModelChoices(openAiIds, native),
        )
    }

    @Test
    fun `without the native list every id is offered as it is`() {
        val expected = openAiIds.map { LocalAiModelChoice(id = it) }

        assertEquals(expected, localAiModelChoices(openAiIds, null))
        assertEquals(expected, localAiModelChoices(openAiIds, "<html>not found</html>"))
        assertEquals(expected, localAiModelChoices(openAiIds, """{"data":[{"id":"qwen4-35b-a3b"}]}"""))
    }

    @Test
    fun `a model the chat endpoint does not list is not offered`() {
        // With just-in-time loading switched off the chat endpoint lists loaded models only.
        val choices = localAiModelChoices(listOf("qwen4-35b-a3b"), native)

        assertEquals(listOf("qwen4-35b-a3b"), choices.map { it.id })
    }

    @Test
    fun `every loaded instance of a model is offered`() {
        val twoInstances = """
            {"models":[{"type":"llm","key":"vendor/model","display_name":"Model",
              "loaded_instances":[{"id":"model"},{"id":"model:2"}]}]}
        """.trimIndent()

        val choices = localAiModelChoices(listOf("model", "model:2", "vendor/model"), twoInstances)

        assertEquals(listOf("model", "model:2"), choices.map { it.id })
        assertEquals(listOf(true, true), choices.map { it.loaded })
    }

    @Test
    fun `an id the native list does not know stays selectable without details`() {
        val choices = localAiModelChoices(openAiIds + "served-by-something-else", native)

        assertEquals(LocalAiModelChoice(id = "served-by-something-else"), choices.last())
        assertEquals(3, choices.size)
    }

    @Test
    fun `what the server leaves out stays unknown`() {
        val sparse = """{"models":[{"key":"vendor/plain","display_name":null,"loaded_instances":[]}]}"""

        val choice = localAiModelChoices(listOf("vendor/plain"), sparse).single()

        assertEquals("vendor/plain", choice.id)
        assertNull(choice.displayName)
        assertNull(choice.quantization)
        assertNull(choice.readsImages)
        assertEquals(false, choice.loaded)
    }

    @Test
    fun `a model that cannot read images is still offered and marked`() {
        val textOnly = """
            {"models":[{"type":"llm","key":"vendor/text","display_name":"Text",
              "loaded_instances":[{"id":"vendor/text"}],"capabilities":{"vision":false}}]}
        """.trimIndent()

        val choice = localAiModelChoices(listOf("vendor/text"), textOnly).single()

        assertEquals(false, choice.readsImages)
        assertEquals(true, choice.loaded)
    }

    @Test
    fun `a variant is used when the chat endpoint lists only that name`() {
        val choices = localAiModelChoices(listOf("qwen/qwen3.8-27b@q8_0"), native)

        assertEquals(listOf("qwen/qwen3.8-27b@q8_0"), choices.map { it.id })
        assertEquals("Qwen3.8 27B", choices.single().displayName)
    }
}
