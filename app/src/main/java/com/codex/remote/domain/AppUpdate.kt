package com.codex.remote.domain

import kotlinx.serialization.Serializable

@Serializable
data class AppUpdateInfo(
    val versionName: String,
    val downloadUrl: String,
    val releaseUrl: String = "",
    val releaseNotes: String = "",
    val assetSizeBytes: Long = 0,
    val digest: String? = null,
    val publishedAt: String = "",
)
