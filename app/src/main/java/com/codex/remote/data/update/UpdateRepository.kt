package com.codex.remote.data.update

import android.content.Context
import com.codex.remote.domain.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.net.HttpURLConnection
import java.net.URL

internal class UpdateException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

internal object GitHubReleaseParser {
    private val json = Json { ignoreUnknownKeys = true }
    private val phoneReleaseAsset = Regex(
        """^codex-(\d+(?:\.\d+)*)-release\.apk$""",
        RegexOption.IGNORE_CASE,
    )
    private val numericVersion = Regex("""\d+(?:\.\d+)*""")

    fun latestUpdate(
        payload: String,
        currentVersionName: String,
    ): AppUpdateInfo? {
        val releases = runCatching {
            json.parseToJsonElement(payload).jsonArray
        }.getOrElse { throw UpdateException("GitHub 返回了无法识别的更新数据", it) }
        var best: AppUpdateInfo? = null
        releases.forEach { element ->
            val release = element.jsonObject
            if (release["draft"]?.jsonPrimitive?.booleanOrNull == true) return@forEach
            if (release["prerelease"]?.jsonPrimitive?.booleanOrNull == true) return@forEach
            val releaseUrl = release["html_url"]?.jsonPrimitive?.content.orEmpty()
            val notes = release["body"]?.jsonPrimitive?.content.orEmpty()
            val publishedAt = release["published_at"]?.jsonPrimitive?.content.orEmpty()
            release["assets"]?.jsonArray.orEmpty().forEach { assetElement ->
                val asset = assetElement.jsonObject
                val name = asset["name"]?.jsonPrimitive?.content.orEmpty()
                val version = phoneReleaseAsset.matchEntire(name)?.groupValues?.getOrNull(1)
                    ?.removePrefix("v")
                    ?.takeIf(String::isNotBlank)
                    ?: return@forEach
                val downloadUrl = asset["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
                if (!downloadUrl.startsWith(PHONE_RELEASE_DOWNLOAD_PREFIX, ignoreCase = true)) {
                    return@forEach
                }
                val candidate = AppUpdateInfo(
                    versionName = version,
                    downloadUrl = downloadUrl,
                    releaseUrl = releaseUrl,
                    releaseNotes = notes,
                    assetSizeBytes = asset["size"]?.jsonPrimitive?.longOrNull ?: 0,
                    digest = asset["digest"]?.jsonPrimitive?.content
                        ?.takeIf(String::isNotBlank),
                    publishedAt = publishedAt,
                )
                if (compareVersions(candidate.versionName, currentVersionName) > 0 &&
                    (best == null || compareVersions(candidate.versionName, best!!.versionName) > 0)
                ) {
                    best = candidate
                }
            }
        }
        return best
    }

    fun compareVersions(left: String, right: String): Int {
        val leftParts = numericVersion.find(left)?.value
            ?.split('.')
            ?.mapNotNull(String::toIntOrNull)
            .orEmpty()
        val rightParts = numericVersion.find(right)?.value
            ?.split('.')
            ?.mapNotNull(String::toIntOrNull)
            .orEmpty()
        val size = maxOf(leftParts.size, rightParts.size)
        for (index in 0 until size) {
            val result = (leftParts.getOrNull(index) ?: 0)
                .compareTo(rightParts.getOrNull(index) ?: 0)
            if (result != 0) return result
        }
        return 0
    }

    private const val PHONE_RELEASE_DOWNLOAD_PREFIX =
        "https://github.com/yfszelda169/codex-over-ssh/releases/download/"
}

internal class UpdateRepository(context: Context) {
    private val preferences = context.getSharedPreferences("codex_remote_updates", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun shouldCheck(nowMs: Long, currentVersionName: String): Boolean =
        preferences.getString(KEY_LAST_CHECKED_VERSION, null) != currentVersionName ||
            nowMs - preferences.getLong(KEY_LAST_ATTEMPT_AT, 0L) >= CHECK_INTERVAL_MS

    fun lastSuccessfulCheckAt(): Long = preferences.getLong(KEY_LAST_SUCCESS_AT, 0L)

    fun markAttempt(nowMs: Long, currentVersionName: String) {
        preferences.edit()
            .putLong(KEY_LAST_ATTEMPT_AT, nowMs)
            .putString(KEY_LAST_CHECKED_VERSION, currentVersionName)
            .apply()
    }

    fun cachedUpdate(currentVersionName: String): AppUpdateInfo? {
        val cached = preferences.getString(KEY_UPDATE_JSON, null)
            ?.let { value ->
                runCatching {
                    json.decodeFromString(AppUpdateInfo.serializer(), value)
                }.getOrNull()
            }
        if (cached == null ||
            GitHubReleaseParser.compareVersions(cached.versionName, currentVersionName) <= 0
        ) {
            clearAvailableUpdate()
            return null
        }
        return cached
    }

    fun saveSuccessfulCheck(nowMs: Long, currentVersionName: String, update: AppUpdateInfo?) {
        val editor = preferences.edit()
            .putLong(KEY_LAST_SUCCESS_AT, nowMs)
            .putLong(KEY_LAST_ATTEMPT_AT, nowMs)
            .putString(KEY_LAST_CHECKED_VERSION, currentVersionName)
        if (update == null) {
            editor.remove(KEY_UPDATE_JSON)
        } else {
            editor.putString(
                KEY_UPDATE_JSON,
                json.encodeToString(AppUpdateInfo.serializer(), update),
            )
        }
        editor.apply()
    }

    suspend fun fetchLatest(currentVersionName: String): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val connection = URL(RELEASES_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("User-Agent", "Codex-over-SSH-Android")
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                throw UpdateException("GitHub 更新服务暂时不可用（HTTP $status）")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            GitHubReleaseParser.latestUpdate(body, currentVersionName)
        } catch (error: UpdateException) {
            throw error
        } catch (error: Throwable) {
            throw UpdateException("无法连接 GitHub 检查更新", error)
        } finally {
            connection.disconnect()
        }
    }

    private fun clearAvailableUpdate() {
        preferences.edit().remove(KEY_UPDATE_JSON).apply()
    }

    private companion object {
        const val KEY_LAST_SUCCESS_AT = "last_success_at"
        const val KEY_LAST_ATTEMPT_AT = "last_attempt_at"
        const val KEY_LAST_CHECKED_VERSION = "last_checked_version"
        const val KEY_UPDATE_JSON = "available_update"
        const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        const val RELEASES_URL =
            "https://api.github.com/repos/yfszelda169/codex-over-ssh/releases?per_page=30"
    }
}
