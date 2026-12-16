package com.codex.remote.data.store

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.codex.remote.data.security.SecretCipher
import com.codex.remote.domain.AppFontSettings
import com.codex.remote.domain.AppThemeMode
import com.codex.remote.domain.AuthType
import com.codex.remote.domain.ConnectionDraft
import com.codex.remote.domain.ConnectionSecrets
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.domain.SavedConnection
import com.codex.remote.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.IOException
import java.util.UUID

private val Context.connectionDataStore by preferencesDataStore(name = "codex_remote_connections")

class ConnectionStore(
    private val context: Context,
    private val cipher: SecretCipher = SecretCipher(),
) {
    private val key = stringPreferencesKey("connections_v1")
    private val projectRootKey = stringPreferencesKey("project_root")
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val interfaceFontScaleKey = floatPreferencesKey("font_scale_interface")
    private val threadListFontScaleKey = floatPreferencesKey("font_scale_thread_list")
    private val conversationFontScaleKey = floatPreferencesKey("font_scale_conversation")
    private val composerFontScaleKey = floatPreferencesKey("font_scale_composer")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dataSaverModeKey = stringPreferencesKey("data_saver_mode")
    private val sshKeepAliveSecondsKey = intPreferencesKey("ssh_keep_alive_seconds")
    private val notificationsEnabledKey = booleanPreferencesKey("notifications_enabled")
    private val showThinkingProcessKey = booleanPreferencesKey("show_thinking_process")
    private val customDataSaverSettingsKey = stringPreferencesKey("custom_data_saver_settings")
    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
    private val pinnedThreadIdsKey = stringSetPreferencesKey("pinned_thread_ids")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val serializer = ListSerializer(SavedConnection.serializer())

    val connections: Flow<List<SavedConnection>> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            preferences[key]?.let { encoded ->
                runCatching { json.decodeFromString(serializer, encoded) }.getOrDefault(emptyList())
            } ?: emptyList()
        }

    val onboardingCompleted: Flow<Boolean> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences -> preferences[onboardingCompletedKey] ?: false }

    suspend fun saveOnboardingCompleted(completed: Boolean) {
        context.connectionDataStore.edit { preferences ->
            preferences[onboardingCompletedKey] = completed
        }
    }

    val projectRoot: Flow<String?> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences -> preferences[projectRootKey] }

    val appLanguage: Flow<AppLanguage> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences -> AppLanguage.fromWire(preferences[appLanguageKey]) }

    suspend fun saveProjectRoot(path: String) {
        context.connectionDataStore.edit { preferences -> preferences[projectRootKey] = path }
    }

    suspend fun saveAppLanguage(language: AppLanguage) {
        context.connectionDataStore.edit { preferences ->
            preferences[appLanguageKey] = language.wireValue
        }
    }

    val fontSettings: Flow<AppFontSettings> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            AppFontSettings(
                interfaceScale = preferences[interfaceFontScaleKey] ?: 1f,
                threadListScale = preferences[threadListFontScaleKey] ?: 1f,
                conversationScale = preferences[conversationFontScaleKey] ?: 1f,
                composerScale = preferences[composerFontScaleKey] ?: 1f,
            ).normalized()
        }

    suspend fun saveFontSettings(settings: AppFontSettings) {
        val normalized = settings.normalized()
        context.connectionDataStore.edit { preferences ->
            preferences[interfaceFontScaleKey] = normalized.interfaceScale
            preferences[threadListFontScaleKey] = normalized.threadListScale
            preferences[conversationFontScaleKey] = normalized.conversationScale
            preferences[composerFontScaleKey] = normalized.composerScale
        }
    }

    val themeMode: Flow<AppThemeMode> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            AppThemeMode.fromStoredValue(preferences[themeModeKey])
        }

    suspend fun saveThemeMode(mode: AppThemeMode) {
        context.connectionDataStore.edit { preferences ->
            preferences[themeModeKey] = mode.name
        }
    }

    val dataSaverMode: Flow<DataSaverMode> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            preferences[dataSaverModeKey]
                ?.let { stored -> DataSaverMode.entries.firstOrNull { it.name == stored } }
                ?: DataSaverMode.CELLULAR
        }

    suspend fun saveDataSaverMode(mode: DataSaverMode) {
        context.connectionDataStore.edit { preferences ->
            preferences[dataSaverModeKey] = mode.name
        }
    }

    val sshKeepAliveSeconds: Flow<Int> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            (preferences[sshKeepAliveSecondsKey] ?: DEFAULT_SSH_KEEP_ALIVE_SECONDS)
                .coerceIn(MIN_SSH_KEEP_ALIVE_SECONDS, MAX_SSH_KEEP_ALIVE_SECONDS)
        }

    suspend fun saveSshKeepAliveSeconds(seconds: Int) {
        context.connectionDataStore.edit { preferences ->
            preferences[sshKeepAliveSecondsKey] = seconds.coerceIn(
                MIN_SSH_KEEP_ALIVE_SECONDS,
                MAX_SSH_KEEP_ALIVE_SECONDS,
            )
        }
    }

    val notificationsEnabled: Flow<Boolean> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences -> preferences[notificationsEnabledKey] ?: true }

    suspend fun saveNotificationsEnabled(enabled: Boolean) {
        context.connectionDataStore.edit { preferences ->
            preferences[notificationsEnabledKey] = enabled
        }
    }

    val showThinkingProcess: Flow<Boolean> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences -> preferences[showThinkingProcessKey] ?: false }

    suspend fun saveShowThinkingProcess(enabled: Boolean) {
        context.connectionDataStore.edit { preferences ->
            preferences[showThinkingProcessKey] = enabled
        }
    }

    val customDataSaverSettings: Flow<CustomDataSaverSettings> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences ->
            preferences[customDataSaverSettingsKey]
                ?.let { encoded ->
                    runCatching {
                        json.decodeFromString(CustomDataSaverSettings.serializer(), encoded)
                    }.getOrNull()
                }
                ?.normalized()
                ?: CustomDataSaverSettings()
        }

    suspend fun saveCustomDataSaverSettings(settings: CustomDataSaverSettings) {
        val normalized = settings.normalized()
        context.connectionDataStore.edit { preferences ->
            preferences[customDataSaverSettingsKey] =
                json.encodeToString(CustomDataSaverSettings.serializer(), normalized)
        }
    }

    val pinnedThreadIds: Flow<Set<String>> = context.connectionDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences -> preferences[pinnedThreadIdsKey] ?: emptySet() }

    suspend fun savePinnedThreadIds(threadIds: Set<String>) {
        context.connectionDataStore.edit { preferences ->
            preferences[pinnedThreadIdsKey] = threadIds
        }
    }

    suspend fun save(draft: ConnectionDraft, original: SavedConnection? = null): SavedConnection {
        val port = draft.port.toIntOrNull()?.takeIf { it in 1..65535 }
            ?: error("SSH 端口必须在 1 到 65535 之间")
        require(draft.name.isNotBlank()) { "请输入连接名称" }
        require(draft.host.isNotBlank()) { "请输入 SSH 主机" }
        require(draft.username.isNotBlank()) { "请输入用户名" }

        val saved = SavedConnection(
            id = draft.id ?: original?.id ?: UUID.randomUUID().toString(),
            name = draft.name.trim(),
            host = draft.host.trim(),
            port = port,
            username = draft.username.trim(),
            authType = draft.authType,
            encryptedPassword = encryptOrKeep(draft.password, original?.encryptedPassword),
            encryptedPrivateKey = encryptOrKeep(draft.privateKey, original?.encryptedPrivateKey),
            encryptedPassphrase = encryptOrKeep(draft.passphrase, original?.encryptedPassphrase),
            hostKeyFingerprint = if (draft.clearHostKeyFingerprint) ""
                else draft.hostKeyFingerprint.ifBlank { original?.hostKeyFingerprint.orEmpty() },
            platform = draft.platform,
            lastUsedAt = original?.lastUsedAt ?: 0,
        )
        if (saved.authType == AuthType.PASSWORD && saved.encryptedPassword.isBlank()) {
            error("请输入 SSH 密码")
        }
        if (saved.authType == AuthType.PRIVATE_KEY && saved.encryptedPrivateKey.isBlank()) {
            error("请粘贴 OpenSSH 或 PEM 私钥")
        }

        update { current -> current.filterNot { it.id == saved.id } + saved }
        return saved
    }

    suspend fun delete(id: String) = update { current -> current.filterNot { it.id == id } }

    suspend fun recordFingerprint(id: String, fingerprint: String) = update { current ->
        current.map { if (it.id == id) it.copy(hostKeyFingerprint = fingerprint) else it }
    }

    suspend fun recordUsed(id: String) = update { current ->
        current.map { if (it.id == id) it.copy(lastUsedAt = System.currentTimeMillis()) else it }
    }

    fun decrypt(connection: SavedConnection): ConnectionSecrets = ConnectionSecrets(
        password = cipher.decrypt(connection.encryptedPassword),
        privateKey = cipher.decrypt(connection.encryptedPrivateKey),
        passphrase = cipher.decrypt(connection.encryptedPassphrase),
    )

    private fun encryptOrKeep(plain: String, existing: String?): String =
        if (plain.isNotEmpty()) cipher.encrypt(plain) else existing.orEmpty()

    private suspend fun update(transform: (List<SavedConnection>) -> List<SavedConnection>) {
        context.connectionDataStore.edit { preferences ->
            val current = preferences[key]?.let {
                runCatching { json.decodeFromString(serializer, it) }.getOrDefault(emptyList())
            } ?: emptyList()
            preferences[key] = json.encodeToString(serializer, transform(current))
        }
    }
}

internal const val MIN_SSH_KEEP_ALIVE_SECONDS = 15
internal const val MAX_SSH_KEEP_ALIVE_SECONDS = 120
internal const val DEFAULT_SSH_KEEP_ALIVE_SECONDS = 30
