package de.shakie.billcheck.data

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** `reasoning_effort` that switches reasoning off; what the app sent before the setting existed. */
const val LOCAL_AI_REASONING_OFF_EFFORT = "none"

/** What the former on/off switch sent when it was on. */
private const val LEGACY_REASONING_ON_EFFORT = "high"

/**
 * The reasoning settings a server reports for one model, reduced to those the OpenAI-compatible
 * chat endpoint can express and ordered from the lowest to the highest. The values are kept
 * exactly as the server names them; they are shown like that and never derived from a model name.
 */
data class LocalAiReasoningOptions(
    val options: List<String>,
    val serverDefault: String? = null,
) {
    init {
        require(options.isNotEmpty()) { "At least one reasoning option is required" }
    }

    val lowest: String get() = options.first()
}

/**
 * Maps a reported option to the `reasoning_effort` of `/v1/chat/completions`, or returns null when
 * that endpoint cannot express it. LM Studio accepts none, minimal, low, medium, high and xhigh
 * there, but neither "off" nor "on".
 */
internal fun localAiReasoningEffort(option: String): String? =
    when (val value = option.trim().lowercase(Locale.ROOT)) {
        "off", "none" -> LOCAL_AI_REASONING_OFF_EFFORT
        "minimal", "low", "medium", "high", "xhigh" -> value
        // A model that only knows off and on reasons for every level; "high" was verified.
        "on" -> LEGACY_REASONING_ON_EFFORT
        else -> null
    }

private val REASONING_ORDER = listOf("off", "none", "minimal", "low", "medium", "high", "xhigh", "on")
private val REASONING_LEVELS = setOf("minimal", "low", "medium", "high", "xhigh")

/** Returns null when the server reports nothing the chat endpoint could use. */
internal fun localAiReasoningOptionsOf(
    reported: List<String>,
    serverDefault: String?,
): LocalAiReasoningOptions? {
    val usable = reported.map(String::trim)
        .filter { it.isNotEmpty() && localAiReasoningEffort(it) != null }
        .distinct()
    val hasLevels = usable.any { it.lowercase(Locale.ROOT) in REASONING_LEVELS }
    val shown = usable
        // Next to concrete levels a bare "on" would only be a second name for one of them.
        .filterNot { hasLevels && it.equals("on", ignoreCase = true) }
        .sortedBy { REASONING_ORDER.indexOf(it.lowercase(Locale.ROOT)) }
    if (shown.isEmpty()) return null
    return LocalAiReasoningOptions(shown, serverDefault?.trim()?.takeIf { it in shown })
}

/**
 * Reads the reasoning settings of [model] from the answer of LM Studio's `GET /api/v1/models`.
 * The model is found by a loaded instance's id, by its key or by a variant name, so an alias such
 * as "qwen4-35b-a3b" for "qwen/qwen4-35b-a3b" is recognised. Returns null when the model or its
 * reasoning settings are missing.
 */
internal fun parseLocalAiReasoningOptions(responseBody: String, model: String): LocalAiReasoningOptions? {
    val wanted = model.trim()
    if (wanted.isEmpty()) return null
    val models = runCatching { JSONObject(responseBody).optJSONArray("models") }.getOrNull()
        ?: return null
    val entries = (0 until models.length()).mapNotNull(models::optJSONObject)
    val entry = entries.firstOrNull { wanted in it.strings("loaded_instances", "id") }
        ?: entries.firstOrNull { it.optString("key") == wanted }
        ?: entries.firstOrNull { wanted in it.strings("variants", null) }
        ?: return null
    val reasoning = entry.optJSONObject("capabilities")?.optJSONObject("reasoning") ?: return null
    return localAiReasoningOptionsOf(
        reported = reasoning.strings("allowed_options", null),
        serverDefault = if (reasoning.isNull("default")) null else reasoning.optString("default"),
    )
}

/** Strings of the array [name]; with [field] the array holds objects and that field is read. */
internal fun JSONObject.strings(name: String, field: String?): List<String> {
    val array: JSONArray = optJSONArray(name) ?: return emptyList()
    return (0 until array.length()).mapNotNull { index ->
        val value = if (field == null) {
            array.opt(index) as? String
        } else {
            array.optJSONObject(index)?.opt(field) as? String
        }
        value?.takeIf(String::isNotBlank)
    }
}

/**
 * Address of LM Studio's own model list for a server whose OpenAI-compatible base URL is
 * [baseUrl]. A path in front of `/v1` is kept, so a proxy that serves the API below a prefix
 * still reaches the right endpoint.
 */
internal fun localAiNativeModelsUrl(baseUrl: String): String {
    val uri = URI(normalizeLocalAiBaseUrl(baseUrl))
    val path = uri.rawPath.orEmpty().trimEnd('/')
    val prefix = if (path.endsWith("/v1")) path.removeSuffix("/v1") else ""
    return "${uri.scheme}://${uri.rawAuthority}$prefix/api/v1/models"
}

/** Asks the server which reasoning settings the configured model supports. */
class LocalAiReasoningCatalog(
    private val openConnection: (URL) -> HttpURLConnection = {
        it.openConnection() as HttpURLConnection
    },
) {
    /**
     * Returns null when the server answers but reports no usable reasoning settings for the
     * model. Throws when the endpoint cannot be reached or refuses the request.
     */
    suspend fun query(settings: LocalAiSettings, credential: String): LocalAiReasoningOptions? =
        withContext(Dispatchers.IO) {
            require(settings.model.isNotBlank()) { "Model name is missing" }
            require(credential.isNotBlank()) { "Access credential is missing" }
            val connection = openConnection(URL(localAiNativeModelsUrl(settings.baseUrl)))
            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty(
                    "Authorization",
                    localAiAuthorizationHeader(settings, credential),
                )
                val code = connection.responseCode
                check(code in 200..299) { "HTTP $code" }
                val body = connection.inputStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                parseLocalAiReasoningOptions(body, settings.model)
            } finally {
                connection.disconnect()
            }
        }
}

/** What the app remembers about reasoning for one server and model. */
data class LocalAiReasoningEntry(
    /** The options as last reported; empty when the server could not name any. */
    val options: List<String> = emptyList(),
    val serverDefault: String? = null,
    /** The saved choice, named as the server reported it. */
    val selected: String? = null,
)

/**
 * The remembered reasoning options and choices, one entry per server and model. Kept as one JSON
 * text so that it fits into a single preference value.
 */
internal class LocalAiReasoningMemory(encoded: String? = null) {
    private val entries = linkedMapOf<String, LocalAiReasoningEntry>()

    init {
        val root = encoded?.let { runCatching { JSONObject(it) }.getOrNull() }
        root?.keys()?.forEach { key ->
            val value = root.optJSONObject(key) ?: return@forEach
            entries[key] = LocalAiReasoningEntry(
                options = value.strings(OPTIONS, null),
                serverDefault = (value.opt(DEFAULT) as? String)?.takeIf(String::isNotBlank),
                selected = (value.opt(SELECTED) as? String)?.takeIf(String::isNotBlank),
            )
        }
    }

    fun entry(baseUrl: String, model: String): LocalAiReasoningEntry? =
        entries[localAiReasoningKey(baseUrl, model)]

    /** Stores what the server reported; null forgets the options but keeps the saved choice. */
    fun rememberOptions(baseUrl: String, model: String, options: LocalAiReasoningOptions?) {
        update(baseUrl, model) {
            it.copy(
                options = options?.options.orEmpty(),
                serverDefault = options?.serverDefault,
            )
        }
    }

    fun rememberSelection(baseUrl: String, model: String, selected: String) {
        update(baseUrl, model) { it.copy(selected = selected) }
    }

    fun encode(): String = JSONObject().apply {
        entries.forEach { (key, entry) ->
            put(
                key,
                JSONObject()
                    .put(OPTIONS, JSONArray(entry.options))
                    .put(DEFAULT, entry.serverDefault ?: JSONObject.NULL)
                    .put(SELECTED, entry.selected ?: JSONObject.NULL),
            )
        }
    }.toString()

    private fun update(
        baseUrl: String,
        model: String,
        change: (LocalAiReasoningEntry) -> LocalAiReasoningEntry,
    ) {
        val key = localAiReasoningKey(baseUrl, model)
        val changed = change(entries[key] ?: LocalAiReasoningEntry())
        if (changed == LocalAiReasoningEntry()) entries.remove(key) else entries[key] = changed
    }

    private companion object {
        const val OPTIONS = "options"
        const val DEFAULT = "default"
        const val SELECTED = "selected"
    }
}

/** Identifies one model on one server; neither a trailing slash nor surrounding blanks matter. */
internal fun localAiReasoningKey(baseUrl: String, model: String): String =
    "${baseUrl.trim().trimEnd('/')}\n${model.trim()}"

/**
 * The choice to preselect for [options]: the saved one while the model still offers it, otherwise
 * the lowest level. A saved choice is never replaced by the model's own default. [legacyReasoningOn]
 * is the former on/off switch, used only where nothing was saved for the model yet.
 */
internal fun resolveLocalAiReasoningChoice(
    options: LocalAiReasoningOptions,
    saved: String?,
    legacyReasoningOn: Boolean,
): String {
    saved?.takeIf { it in options.options }?.let { return it }
    if (saved == null && legacyReasoningOn) {
        options.options.firstOrNull { localAiReasoningEffort(it) == LEGACY_REASONING_ON_EFFORT }
            ?.let { return it }
    }
    return options.lowest
}

/** The setting in effect for a model whose options are unknown, or null for no reasoning. */
internal fun localAiReasoningInEffect(saved: String?, legacyReasoningOn: Boolean): String? =
    saved ?: LEGACY_REASONING_ON_EFFORT.takeIf { legacyReasoningOn }

/**
 * The `reasoning_effort` for single receipts: the saved choice of the model, otherwise what the
 * app sent before, i.e. no reasoning unless the former switch was on.
 */
internal fun localAiReceiptReasoningEffort(saved: String?, legacyReasoningOn: Boolean): String =
    saved?.let(::localAiReasoningEffort)
        ?: if (saved == null && legacyReasoningOn) LEGACY_REASONING_ON_EFFORT else LOCAL_AI_REASONING_OFF_EFFORT
