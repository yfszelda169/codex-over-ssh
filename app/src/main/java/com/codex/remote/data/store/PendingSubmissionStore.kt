package com.codex.remote.data.store

import android.content.Context
import com.codex.remote.domain.FailedComposerSubmission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class PendingSubmissionStore(context: Context) {
    private val target = File(context.filesDir, "pending-composer-submission.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun save(submission: FailedComposerSubmission) = withContext(Dispatchers.IO) {
        saveBlocking(submission)
    }

    @Synchronized
    fun saveBlocking(submission: FailedComposerSubmission) {
        target.parentFile?.mkdirs()
        val temporary = File(target.parentFile, "${target.name}.tmp")
        temporary.writeText(
            json.encodeToString(FailedComposerSubmission.serializer(), submission),
        )
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }

    suspend fun load(): FailedComposerSubmission? = withContext(Dispatchers.IO) {
        if (!target.isFile) return@withContext null
        runCatching {
            json.decodeFromString(FailedComposerSubmission.serializer(), target.readText())
        }.getOrNull()
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching { target.delete() }
    }
}
