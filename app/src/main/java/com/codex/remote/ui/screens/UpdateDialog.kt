package com.codex.remote.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.codex.remote.domain.AppUpdateInfo
import com.codex.remote.i18n.Text

@Composable
fun UpdateDialog(
    update: AppUpdateInfo,
    currentVersion: String,
    downloading: Boolean,
    progress: Float?,
    readyToInstall: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onDownloadOrInstall: () -> Unit,
    onCancelDownload: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {
            if (!downloading) onDismiss()
        },
        icon = { Icon(Icons.Outlined.SystemUpdate, contentDescription = null) },
        title = { Text("发现新版本 ${update.versionName}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "当前版本 $currentVersion",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (update.assetSizeBytes > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "安装包 ${formatUpdateBytes(update.assetSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (update.releaseNotes.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text("更新内容", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        update.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (downloading) {
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { progress?.coerceIn(0f, 1f) ?: 0f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        progress?.let { "正在下载 ${(it * 100).toInt()}%" } ?: "正在下载更新…",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else if (readyToInstall) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "更新包已下载。确认安装后，系统会覆盖当前版本并保留数据。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "更新来自 GitHub Releases。若系统未授权，会先打开“安装未知应用”设置。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            if (downloading) {
                TextButton(onClick = onCancelDownload) { Text("取消下载") }
            } else {
                Button(onClick = onDownloadOrInstall) {
                    Text(if (readyToInstall) "安装更新" else "下载并安装")
                }
            }
        },
        dismissButton = if (downloading) {
            null
        } else {
            { TextButton(onClick = onDismiss) { Text("稍后") } }
        },
    )
}

private fun formatUpdateBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> "%.1f GB".format(bytes / (1024f * 1024f * 1024f))
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024f * 1024f))
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024f)
    else -> "$bytes B"
}
