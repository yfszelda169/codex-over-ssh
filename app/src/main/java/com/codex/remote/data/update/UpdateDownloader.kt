package com.codex.remote.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.codex.remote.BuildConfig
import com.codex.remote.domain.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

internal class UpdateDownloader(
    private val context: Context,
) {
    suspend fun download(
        update: AppUpdateInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        if (!update.downloadUrl.startsWith(PHONE_RELEASE_DOWNLOAD_PREFIX, ignoreCase = true)) {
            throw UpdateException("更新包来源不是 Codex over SSH 的 GitHub Releases")
        }
        val directory = File(context.cacheDir, UPDATE_CACHE_DIRECTORY).apply { mkdirs() }
        directory.listFiles()?.forEach { old -> old.delete() }
        val safeVersion = update.versionName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        val target = File(directory, "codex-$safeVersion-update.apk")
        val partial = File(directory, "${target.name}.${System.nanoTime()}.part")
        partial.delete()

        val connection = URL(update.downloadUrl).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 20_000
            connection.readTimeout = 60_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/octet-stream")
            connection.setRequestProperty("User-Agent", "Codex-over-SSH-Android")
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                throw UpdateException("下载更新失败（HTTP $status）")
            }
            val contentLength = connection.contentLengthLong
            val expectedSize = update.assetSizeBytes.takeIf { it > 0 } ?: contentLength
            if (expectedSize > MAX_UPDATE_BYTES) {
                throw UpdateException("更新包大小异常，已停止下载")
            }
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastPercent = -1
            connection.inputStream.use { input ->
                partial.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        currentCoroutineContext().ensureActive()
                        if (count == 0) continue
                        downloaded += count
                        if (downloaded > MAX_UPDATE_BYTES) {
                            throw UpdateException("更新包大小异常，已停止下载")
                        }
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        if (expectedSize > 0) {
                            val percent = ((downloaded * 100) / expectedSize).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress((downloaded.toFloat() / expectedSize).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            if (expectedSize > 0 && downloaded != expectedSize) {
                throw UpdateException("更新包下载不完整，请重试")
            }
            currentCoroutineContext().ensureActive()
            val expectedDigest = update.digest
                ?.substringAfter("sha256:", "")
                ?.trim()
                ?.lowercase()
                ?.takeIf { it.length == 64 }
            if (expectedDigest != null) {
                val actualDigest = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
                if (actualDigest != expectedDigest) {
                    throw UpdateException("更新包校验失败，请重新下载")
                }
            }
            currentCoroutineContext().ensureActive()
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            validateApk(target)
            target
        } catch (error: Throwable) {
            partial.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun validateApk(file: File) {
        val packageManager = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = packageManager.getPackageArchiveInfo(file.absolutePath, flags)
            ?: throw UpdateException("下载内容不是有效的安装包")
        if (archiveInfo.packageName != context.packageName) {
            throw UpdateException("更新包应用标识不匹配，已阻止安装")
        }
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }
        if (versionCode <= BuildConfig.VERSION_CODE) {
            throw UpdateException("更新包版本不高于当前版本，已阻止安装")
        }
        val installedInfo = packageManager.getPackageInfo(context.packageName, flags)
        val archiveSigners = signerDigests(archiveInfo)
        val installedSigners = signerDigests(installedInfo)
        if (archiveSigners.isEmpty() ||
            installedSigners.isEmpty() ||
            archiveSigners != installedSigners
        ) {
            throw UpdateException("更新包签名与当前应用不一致，已阻止安装")
        }
    }

    @Suppress("DEPRECATION")
    private fun signerDigests(info: PackageInfo): Set<String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            val signatures = signingInfo.apkContentsSigners ?: return emptySet()
            return signatures.mapTo(linkedSetOf()) { signature ->
                sha256Hex(signature.toByteArray())
            }
        }
        val signatures = info.signatures ?: return emptySet()
        return signatures.mapTo(linkedSetOf()) { signature ->
            sha256Hex(signature.toByteArray())
        }
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte) }

    private companion object {
        const val UPDATE_CACHE_DIRECTORY = "updates"
        const val MAX_UPDATE_BYTES = 512L * 1024L * 1024L
        const val DOWNLOAD_BUFFER_BYTES = 256 * 1024
        const val PHONE_RELEASE_DOWNLOAD_PREFIX =
            "https://github.com/yfszelda169/codex-over-ssh/releases/download/"
    }
}
