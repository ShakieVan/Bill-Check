package de.shakie.billcheck.data

import android.content.Context

enum class LocalAiAuthType {
    BASIC,
    BEARER,
}

data class LocalAiSettings(
    val baseUrl: String = DEFAULT_LOCAL_AI_BASE_URL,
    val model: String = DEFAULT_LOCAL_AI_MODEL,
    val authType: LocalAiAuthType = LocalAiAuthType.BASIC,
    val username: String = DEFAULT_LOCAL_AI_USERNAME,
    val hasCredential: Boolean = false,
)

class LocalAiSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val credentialStore = ApiKeyStore(context)

    fun read(): LocalAiSettings = LocalAiSettings(
        baseUrl = preferences.getString(BASE_URL, DEFAULT_LOCAL_AI_BASE_URL)
            ?: DEFAULT_LOCAL_AI_BASE_URL,
        model = preferences.getString(MODEL, DEFAULT_LOCAL_AI_MODEL) ?: DEFAULT_LOCAL_AI_MODEL,
        authType = runCatching {
            LocalAiAuthType.valueOf(
                preferences.getString(AUTH_TYPE, LocalAiAuthType.BASIC.name)
                    ?: LocalAiAuthType.BASIC.name,
            )
        }.getOrDefault(LocalAiAuthType.BASIC),
        username = preferences.getString(USERNAME, DEFAULT_LOCAL_AI_USERNAME)
            ?: DEFAULT_LOCAL_AI_USERNAME,
        hasCredential = credentialStore.hasLocalAiCredential(),
    )

    fun save(settings: LocalAiSettings, newCredential: String?) {
        newCredential?.takeIf(String::isNotBlank)?.let(credentialStore::setLocalAiCredential)
        preferences.edit()
            .putString(BASE_URL, settings.baseUrl.trim().trimEnd('/'))
            .putString(MODEL, settings.model.trim())
            .putString(AUTH_TYPE, settings.authType.name)
            .putString(USERNAME, settings.username.trim())
            .apply()
    }

    fun credential(): String? = credentialStore.getLocalAiCredential()

    fun clearCredential() = credentialStore.clearLocalAiCredential()

    /** What is remembered about reasoning for [model] on the server [baseUrl], if anything. */
    fun reasoningEntry(baseUrl: String, model: String): LocalAiReasoningEntry? =
        reasoningMemory().entry(baseUrl, model)

    /** Stores what the server reported; null forgets the options but keeps the saved choice. */
    fun rememberReasoningOptions(baseUrl: String, model: String, options: LocalAiReasoningOptions?) {
        writeReasoningMemory { it.rememberOptions(baseUrl, model, options) }
    }

    fun saveReasoningChoice(baseUrl: String, model: String, selected: String) {
        writeReasoningMemory { it.rememberSelection(baseUrl, model, selected) }
    }

    /**
     * True when the on/off switch of an earlier development build was on. It only decides what
     * applies to a model for which no choice has been saved yet.
     */
    fun legacyReasoningOn(): Boolean =
        runCatching { preferences.getBoolean(LEGACY_RECEIPT_REASONING, false) }.getOrDefault(false)

    /** The `reasoning_effort` sent with single receipts for [model] on the configured server. */
    fun receiptReasoningEffort(model: String): String = localAiReceiptReasoningEffort(
        saved = reasoningEntry(read().baseUrl, model)?.selected,
        legacyReasoningOn = legacyReasoningOn(),
    )

    private fun reasoningMemory() = LocalAiReasoningMemory(preferences.getString(REASONING, null))

    private fun writeReasoningMemory(change: (LocalAiReasoningMemory) -> Unit) {
        val memory = reasoningMemory().also(change)
        preferences.edit().putString(REASONING, memory.encode()).apply()
    }

    private companion object {
        const val PREFERENCES = "local_ai_settings"
        const val BASE_URL = "base_url"
        const val MODEL = "model"
        const val AUTH_TYPE = "auth_type"
        const val USERNAME = "username"
        const val REASONING = "reasoning_by_server_and_model"
        const val LEGACY_RECEIPT_REASONING = "receipt_reasoning"
    }
}

// No server is preset: address, model and user name are entered in the settings.
const val DEFAULT_LOCAL_AI_BASE_URL = ""
const val DEFAULT_LOCAL_AI_MODEL = ""
const val DEFAULT_LOCAL_AI_USERNAME = ""
