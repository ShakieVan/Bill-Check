package de.shakie.billcheck.data

import org.json.JSONObject

/**
 * One model of a server as the settings offer it. Everything but [id] is null when the server did
 * not say; nothing is derived from the model's name.
 */
data class LocalAiModelChoice(
    /** What is sent as `model`: the id of a loaded instance, otherwise the model's key. */
    val id: String,
    val displayName: String? = null,
    /** The quantisation as the server names it, e.g. "Q4_K_M". */
    val quantization: String? = null,
    val loaded: Boolean? = null,
    val readsImages: Boolean? = null,
)

/**
 * The models to choose from. [openAiIds], the answer of `GET /v1/models`, decides what the chat
 * endpoint accepts at all. [nativeBody], the answer of LM Studio's `GET /api/v1/models`, only adds
 * what is known about these ids: one entry per model instead of one per name, whether it is loaded
 * and whether it reads images. Models of another kind, such as embedding models, are left out.
 * Without [nativeBody] every id is offered as it is.
 *
 * A loaded model is offered under the id of its loaded instance, so that choosing it can never
 * make the server load a second copy under the model's key. Loaded models come first.
 */
internal fun localAiModelChoices(openAiIds: List<String>, nativeBody: String?): List<LocalAiModelChoice> {
    val ids = openAiIds.map(String::trim).filter(String::isNotEmpty).distinct()
    val models = nativeBody?.let { runCatching { JSONObject(it).optJSONArray("models") }.getOrNull() }
    val entries = models?.let { (0 until it.length()).mapNotNull(models::optJSONObject) }.orEmpty()
    if (entries.isEmpty()) return ids.map { LocalAiModelChoice(id = it) }

    val described = mutableListOf<LocalAiModelChoice>()
    val explained = mutableSetOf<String>()
    for (entry in entries) {
        val key = (entry.opt("key") as? String).orEmpty()
        val instances = entry.strings("loaded_instances", "id")
        val names = instances + key + entry.strings("variants", null)
        explained += names
        val type = (entry.opt("type") as? String).orEmpty()
        if (type.isNotEmpty() && type != "llm") continue
        val loadedIds = instances.filter { it in ids }
        // A model that is not loaded is requested by its key, or by a variant if only that is listed.
        val requestable = loadedIds.ifEmpty { listOfNotNull(names.firstOrNull { it in ids }) }
        requestable.forEach { id ->
            described += LocalAiModelChoice(
                id = id,
                displayName = (entry.opt("display_name") as? String)?.takeIf(String::isNotBlank),
                quantization = (entry.optJSONObject("quantization")?.opt("name") as? String)
                    ?.takeIf(String::isNotBlank),
                loaded = instances.isNotEmpty(),
                readsImages = entry.optJSONObject("capabilities")?.opt("vision") as? Boolean,
            )
        }
    }
    val unexplained = ids.filterNot { it in explained }.map { LocalAiModelChoice(id = it) }
    return described.sortedByDescending { it.loaded == true } + unexplained
}
