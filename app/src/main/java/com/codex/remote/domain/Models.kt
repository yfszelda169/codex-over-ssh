package com.codex.remote.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import com.codex.remote.i18n.AppLanguage
import java.util.Locale
import java.util.UUID

@Serializable
enum class AuthType { PASSWORD, PRIVATE_KEY }

@Serializable
enum class RemotePlatform { AUTO, POSIX, WINDOWS }

@Serializable
data class SavedConnection(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val host: String,
    val port: Int = 22,
    val username: String,
    val authType: AuthType,
    val encryptedPassword: String = "",
    val encryptedPrivateKey: String = "",
    val encryptedPassphrase: String = "",
    val hostKeyFingerprint: String = "",
    val platform: RemotePlatform = RemotePlatform.AUTO,
    val lastUsedAt: Long = 0,
)

data class ConnectionDraft(
    val id: String? = null,
    val name: String = "",
    val host: String = "",
    val port: String = "22",
    val username: String = "",
    val authType: AuthType = AuthType.PASSWORD,
    val password: String = "",
    val privateKey: String = "",
    val passphrase: String = "",
    val hostKeyFingerprint: String = "",
    val clearHostKeyFingerprint: Boolean = false,
    val platform: RemotePlatform = RemotePlatform.AUTO,
)

internal enum class ConnectionDraftIssue {
    CONNECTION_NAME,
    HOST,
    PORT,
    USERNAME,
    PASSWORD,
    PRIVATE_KEY,
}

internal fun ConnectionDraft.validationIssues(existing: SavedConnection? = null): List<ConnectionDraftIssue> = buildList {
    if (name.isBlank()) add(ConnectionDraftIssue.CONNECTION_NAME)
    if (host.isBlank()) add(ConnectionDraftIssue.HOST)
    if (port.toIntOrNull()?.let { it in 1..65535 } != true) add(ConnectionDraftIssue.PORT)
    if (username.isBlank()) add(ConnectionDraftIssue.USERNAME)
    if (authType == AuthType.PASSWORD && password.isBlank() && existing?.encryptedPassword.isNullOrBlank()) {
        add(ConnectionDraftIssue.PASSWORD)
    }
    if (authType == AuthType.PRIVATE_KEY && privateKey.isBlank() && existing?.encryptedPrivateKey.isNullOrBlank()) {
        add(ConnectionDraftIssue.PRIVATE_KEY)
    }
}

data class ConnectionSecrets(
    val password: String = "",
    val privateKey: String = "",
    val passphrase: String = "",
)

@Serializable
data class RemoteThread(
    val id: String,
    val title: String,
    val cwd: String,
    val updatedAt: Long,
    val status: String,
    val isPinned: Boolean = false,
)

internal fun List<RemoteThread>.withoutArchivedThreads(
    archivedThreads: List<RemoteThread>,
): List<RemoteThread> {
    if (archivedThreads.isEmpty()) return this
    val archivedIds = archivedThreads.mapTo(HashSet()) { it.id }
    return filterNot { it.id in archivedIds }
}

data class RemoteProject(
    val id: String,
    val name: String,
    val path: String,
    val threads: List<RemoteThread>,
    val updatedAt: Long,
)

data class RemotePathEntry(
    val name: String,
    val isDirectory: Boolean,
    val isFile: Boolean,
)

data class RemoteSkill(
    val name: String,
    val displayName: String,
    val description: String,
    val path: String,
    val enabled: Boolean,
    val cwds: Set<String>,
)

data class RemotePlugin(
    val id: String,
    val name: String,
    val displayName: String,
    val description: String,
    val marketplace: String,
    val mentionPath: String,
    val enabled: Boolean,
    val installed: Boolean = true,
    val version: String? = null,
    val marketplacePath: String? = null,
    val remoteMarketplaceName: String? = null,
    val availability: String = "AVAILABLE",
)

@Serializable
enum class ComposerMentionKind { SKILL, PLUGIN, FILE }

@Serializable
data class ComposerMention(
    val kind: ComposerMentionKind,
    val name: String,
    val path: String,
    val token: String,
)

internal fun groupThreadsByProject(threads: List<RemoteThread>): List<RemoteProject> = threads
    .groupBy { remoteProjectIdentity(it.cwd) }
    .map { (identity, projectThreads) ->
        val sortedThreads = projectThreads.sortedWith(
            compareByDescending<RemoteThread> { it.isPinned }
                .thenByDescending { it.updatedAt }
                .thenBy { it.id },
        )
        val path = normalizeRemoteProjectPath(sortedThreads.firstOrNull()?.cwd.orEmpty())
        RemoteProject(
            id = identity,
            name = remoteProjectName(path),
            path = path,
            threads = sortedThreads,
            updatedAt = sortedThreads.maxOfOrNull { it.updatedAt } ?: 0,
        )
    }
    .sortedWith(compareByDescending<RemoteProject> { it.updatedAt }.thenBy { it.name.lowercase(Locale.ROOT) })

internal fun normalizeRemoteProjectPath(path: String): String {
    val trimmed = path.trim()
    if (trimmed.isEmpty() || trimmed == "/") return trimmed
    if (trimmed.length == 3 && trimmed[1] == ':' && (trimmed[2] == '\\' || trimmed[2] == '/')) {
        return trimmed
    }
    return trimmed.trimEnd('/', '\\')
}

private fun remoteProjectIdentity(path: String): String {
    val normalized = normalizeRemoteProjectPath(path)
    if (normalized.isEmpty()) return "unknown"
    val windowsPath = normalized.indexOf('\\') >= 0 || (normalized.length >= 2 && normalized[1] == ':')
    val identity = normalized.replace('\\', '/')
    return if (windowsPath) identity.lowercase(Locale.ROOT) else identity
}

private fun remoteProjectName(path: String): String {
    if (path.isEmpty()) return "未知工作区"
    if (path == "/" || (path.length == 3 && path[1] == ':')) return path
    val separator = maxOf(path.lastIndexOf('/'), path.lastIndexOf('\\'))
    return path.substring(separator + 1).ifBlank { path }
}

data class RemoteModel(
    val id: String,
    val displayName: String,
    val description: String,
    val isDefault: Boolean,
    val hidden: Boolean = false,
    val supportedReasoningEfforts: List<ReasoningEffortOption> = emptyList(),
    val defaultReasoningEffort: String? = null,
    val inputModalities: Set<String> = emptySet(),
    val serviceTiers: List<RemoteServiceTier> = emptyList(),
    val defaultServiceTier: String? = null,
)

data class ReasoningEffortOption(
    val value: String,
    val description: String = "",
)

data class RemoteServiceTier(
    val id: String,
    val name: String,
    val description: String = "",
)

data class RemoteCollaborationMode(
    val name: String,
    val mode: String,
    val model: String? = null,
    val reasoningEffort: String? = null,
)

data class RemotePermissionProfile(
    val id: String,
    val description: String,
    val allowed: Boolean,
)

fun List<RemotePermissionProfile>.allowsFullAccessPermission(): Boolean =
    firstOrNull { it.id == ":danger-full-access" }?.allowed ?: true

data class RemoteThreadSettingsSnapshot(
    val model: String?,
    val reasoningEffort: String?,
    val serviceTier: String?,
    val collaborationMode: String?,
    val permissionProfile: String?,
    val approvalPolicy: String?,
    val approvalsReviewer: String?,
)

@Serializable
data class ComposerFileAttachment(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val mimeType: String,
    val localPath: String,
    val sizeBytes: Long,
    val sha256: String = "",
)

@Serializable
data class FailedComposerSubmission(
    val id: String = UUID.randomUUID().toString(),
    val threadId: String?,
    val text: String,
    val mentions: List<ComposerMention>,
    val images: List<ComposerImageAttachment>,
    val files: List<ComposerFileAttachment>,
    val asGoal: Boolean,
)

data class InboundComposerShare(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val uris: List<String> = emptyList(),
)

@Serializable
data class ComposerImageAttachment(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val mimeType: String,
    val dataUrl: String,
    val sizeBytes: Int = 0,
)

data class RemoteServerInfo(
    val userAgent: String,
    val codexHome: String,
    val platformFamily: String,
    val platformOs: String,
    val codexVersion: String,
)

data class RemoteAccount(
    val type: String?,
    val email: String?,
    val planType: String?,
    val requiresOpenaiAuth: Boolean,
) {
    val canRunCodex: Boolean get() = !requiresOpenaiAuth || type != null
}

data class RemoteDeviceLogin(
    val loginId: String,
    val verificationUrl: String,
    val userCode: String,
)

data class RemoteThreadSession(
    val timeline: List<TimelineItem>,
    val model: String?,
    val reasoningEffort: String?,
    val serviceTier: String?,
    val cwd: String,
    val activeTurnId: String? = null,
    val olderHistoryCursor: String? = null,
    val collaborationMode: String? = null,
    val approvalPolicy: String? = null,
    val approvalsReviewer: String? = null,
    val permissionProfile: String? = null,
)

data class RemoteThreadHistoryPage(
    val timeline: List<TimelineItem>,
    val nextCursor: String?,
)

data class StartedRemoteThread(
    val id: String,
    val model: String?,
    val reasoningEffort: String?,
    val serviceTier: String?,
    val cwd: String,
)

data class ForkedRemoteThread(
    val thread: RemoteThread,
    val session: RemoteThreadSession,
)

enum class ReviewTargetKind { UNCOMMITTED_CHANGES, BASE_BRANCH, CUSTOM }

data class StartedRemoteReview(
    val turnId: String,
    val threadId: String,
)

data class RemoteMcpServerStatus(
    val name: String,
    val authStatus: String,
    val toolCount: Int,
    val resourceCount: Int,
    val tools: List<RemoteMcpTool> = emptyList(),
    val resources: List<RemoteMcpResource> = emptyList(),
    val resourceTemplates: List<RemoteMcpResourceTemplate> = emptyList(),
    val serverTitle: String = "",
    val serverVersion: String = "",
)

data class RemoteMcpTool(
    val name: String,
    val title: String,
    val description: String,
    val inputSchema: String,
)

data class RemoteMcpResource(
    val name: String,
    val title: String,
    val uri: String,
    val mimeType: String?,
    val description: String?,
)

data class RemoteMcpResourceTemplate(
    val name: String,
    val title: String,
    val uriTemplate: String,
    val mimeType: String?,
)

data class RemoteMcpResourceContent(
    val uri: String,
    val mimeType: String?,
    val text: String?,
    val blobBase64: String?,
)

data class RemoteTerminalState(
    val processId: String? = null,
    val output: String = "",
    val isRunning: Boolean = false,
    val cwd: String = "",
    val error: String? = null,
    val exitCode: Int? = null,
)

enum class ThreadActivityPhase {
    RUNNING,
    APPROVAL,
    COMPLETED,
    FAILED,
}

data class BackgroundThreadState(
    val threadId: String,
    val timeline: List<TimelineItem> = emptyList(),
    val isTurnRunning: Boolean = false,
    val activeTurnId: String? = null,
    val pendingApproval: ApprovalRequest? = null,
    val tokenUsage: RemoteThreadTokenUsage? = null,
    val phase: ThreadActivityPhase = ThreadActivityPhase.RUNNING,
    val unread: Boolean = false,
    val error: String? = null,
    val updatedAtMs: Long = 0,
)

data class RateLimitWindowSnapshot(
    val usedPercent: Double,
    val windowDurationMinutes: Long?,
    val resetsAt: Long?,
)

data class RemoteRateLimits(
    val limitName: String?,
    val planType: String?,
    val primary: RateLimitWindowSnapshot?,
    val secondary: RateLimitWindowSnapshot?,
    val creditsBalance: String?,
    val creditsUnlimited: Boolean,
)

data class RemoteThreadTokenUsage(
    val totalTokens: Long,
    val inputTokens: Long,
    val outputTokens: Long,
    val modelContextWindow: Long?,
)

data class AppFontSettings(
    val interfaceScale: Float = 1f,
    val threadListScale: Float = 1f,
    val conversationScale: Float = 1f,
    val composerScale: Float = 1f,
) {
    fun normalized(): AppFontSettings = copy(
        interfaceScale = interfaceScale.coerceIn(MIN_SCALE, MAX_SCALE),
        threadListScale = threadListScale.coerceIn(MIN_SCALE, MAX_SCALE),
        conversationScale = conversationScale.coerceIn(MIN_SCALE, MAX_SCALE),
        composerScale = composerScale.coerceIn(MIN_SCALE, MAX_SCALE),
    )

    companion object {
        const val MIN_SCALE = 0.75f
        const val MAX_SCALE = 1.5f
    }
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    companion object {
        fun fromStoredValue(value: String?): AppThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class ThreadGoalStatus {
    ACTIVE,
    PAUSED,
    BLOCKED,
    USAGE_LIMITED,
    BUDGET_LIMITED,
    COMPLETE,
}

data class ThreadGoal(
    val threadId: String,
    val objective: String,
    val status: ThreadGoalStatus,
    val tokenBudget: Long?,
    val tokensUsed: Long,
    val timeUsedSeconds: Long,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
enum class TimelineKind {
    USER,
    AGENT,
    REASONING,
    PLAN,
    COMMAND,
    FILE_CHANGE,
    TOOL,
    REVIEW,
    COMPACTION,
    ERROR,
}

@Serializable
data class TimelineItem(
    val id: String,
    val kind: TimelineKind,
    val title: String = "",
    val body: String = "",
    val status: String = "",
    val expanded: Boolean = false,
    val fileChanges: List<FileChangeSummary> = emptyList(),
    val isGoal: Boolean = false,
    val durationMs: Long? = null,
    val images: List<ComposerImageAttachment> = emptyList(),
    val turnId: String? = null,
)

data class ComposerEditRequest(
    val id: String,
    val threadId: String,
    val text: String,
    val images: List<ComposerImageAttachment> = emptyList(),
)

@Serializable
data class FileChangeSummary(
    val path: String,
    val kind: String,
    val diff: String,
)

enum class ApprovalKind { COMMAND, FILE_CHANGE, PERMISSION, USER_INPUT, UNKNOWN }

enum class PermissionMode { ASK, AUTO_REVIEW, FULL_ACCESS, READ_ONLY }

enum class DataSaverMode { OFF, CELLULAR, ALWAYS, CUSTOM }

@Serializable
enum class DataSaverImagePolicy { NEVER, WIFI_ONLY, ALWAYS }

@Serializable
enum class DataSaverBackgroundPolicy { NEVER, WIFI_ONLY, ALWAYS }

@Serializable
data class CustomDataSaverSettings(
    val threadPageSize: Int = 10,
    val historyTurns: Int = 2,
    val imagePolicy: DataSaverImagePolicy = DataSaverImagePolicy.WIFI_ONLY,
    val confirmLargeFiles: Boolean = true,
    val backgroundPolicy: DataSaverBackgroundPolicy = DataSaverBackgroundPolicy.WIFI_ONLY,
    val metadataCacheDays: Int = 7,
    val uploadFileLimitMb: Int = 50,
) {
    fun normalized(): CustomDataSaverSettings = copy(
        threadPageSize = if (threadPageSize <= 0) 0 else threadPageSize.coerceIn(10, 100),
        historyTurns = historyTurns.coerceIn(1, 5),
        metadataCacheDays = metadataCacheDays.coerceIn(1, 30),
        uploadFileLimitMb = uploadFileLimitMb.coerceIn(1, 200),
    )
}

enum class OnboardingStep {
    WELCOME,
    CONNECTION,
    PREFERENCES,
    CUSTOM_DATA_SAVER,
    REVIEW,
    CONNECTING,
    ROOT,
    COMPLETE,
    FAILURE,
}

data class ApprovalQuestion(
    val id: String,
    val header: String,
    val question: String,
    val options: List<String> = emptyList(),
)

data class ApprovalRequest(
    val requestId: String,
    val requestIdValue: JsonElement? = null,
    val kind: ApprovalKind,
    val title: String,
    val detail: String,
    val rawMethod: String,
    val rawParams: String = "{}",
    val questions: List<ApprovalQuestion> = emptyList(),
)

enum class ConnectionStatus { DISCONNECTED, CONNECTING, CONNECTED, ERROR }

data class AppUiState(
    val savedConnections: List<SavedConnection> = emptyList(),
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val initialStateLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val showOnboarding: Boolean = false,
    val onboardingStep: OnboardingStep = OnboardingStep.WELCOME,
    val onboardingDraft: ConnectionDraft = ConnectionDraft(authType = AuthType.PRIVATE_KEY),
    val onboardingError: String? = null,
    val failedComposerSubmission: FailedComposerSubmission? = null,
    val composerEditRequest: ComposerEditRequest? = null,
    val inboundComposerShare: InboundComposerShare? = null,
    val activeConnection: SavedConnection? = null,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val connectionMessage: String = "",
    val remoteContinuationAvailable: Boolean = false,
    val startupFailure: Boolean = false,
    val startupAttempt: Int = 0,
    val threads: List<RemoteThread> = emptyList(),
    val archivedThreads: List<RemoteThread> = emptyList(),
    val isArchivedThreadsLoading: Boolean = false,
    val archivedThreadsError: String? = null,
    val projects: List<RemoteProject> = emptyList(),
    val skills: List<RemoteSkill> = emptyList(),
    val plugins: List<RemotePlugin> = emptyList(),
    val marketplacePlugins: List<RemotePlugin> = emptyList(),
    val isPluginCatalogLoading: Boolean = false,
    val pluginCatalogError: String? = null,
    val isPluginActionRunning: Boolean = false,
    val fileMatches: List<RemoteFileMatch> = emptyList(),
    val fileSearchQuery: String = "",
    val isFileSearchLoading: Boolean = false,
    val fileSearchError: String? = null,
    val changes: RemoteChanges? = null,
    val changesCwd: String? = null,
    val isChangesLoading: Boolean = false,
    val changesError: String? = null,
    val isGitActionRunning: Boolean = false,
    val gitActionError: String? = null,
    val remoteDirectoryPath: String? = null,
    val remoteDirectoryEntries: List<RemotePathEntry> = emptyList(),
    val isRemoteDirectoryLoading: Boolean = false,
    val remoteDirectoryError: String? = null,
    val isProjectPickerOpen: Boolean = false,
    val projectPickerPath: String? = null,
    val projectPickerEntries: List<RemotePathEntry> = emptyList(),
    val isProjectPickerLoading: Boolean = false,
    val projectPickerError: String? = null,
    val isProjectFolderCreating: Boolean = false,
    val projectFolderCreateError: String? = null,
    val isComposerCatalogLoading: Boolean = false,
    val composerCatalogError: String? = null,
    val composerCatalogCwd: String? = null,
    val composerCatalogUpdatedAtMs: Long = 0,
    val selectedProjectPath: String? = null,
    val selectedThreadId: String? = null,
    val backgroundThreads: Map<String, BackgroundThreadState> = emptyMap(),
    val threadGoal: ThreadGoal? = null,
    val isGoalLoading: Boolean = false,
    val goalError: String? = null,
    val timelineThreadId: String? = null,
    val timeline: List<TimelineItem> = emptyList(),
    val conversationScrollRequestId: Long = 0,
    val remoteAssets: Map<String, RemoteAssetState> = emptyMap(),
    val olderHistoryCursor: String? = null,
    val hasOlderHistory: Boolean = false,
    val isOlderHistoryLoading: Boolean = false,
    val olderHistoryError: String? = null,
    val consumedHistoryCursors: Set<String> = emptySet(),
    val models: List<RemoteModel> = emptyList(),
    val selectedModel: String? = null,
    val selectedReasoningEffort: String? = null,
    val selectedServiceTier: String? = null,
    val collaborationModes: List<RemoteCollaborationMode> = emptyList(),
    val selectedCollaborationMode: String = "default",
    val permissionProfiles: List<RemotePermissionProfile> = emptyList(),
    val selectedPermissionProfile: String? = null,
    val approvalsReviewer: String = "user",
    val remoteServer: RemoteServerInfo? = null,
    val remoteAccount: RemoteAccount? = null,
    val remoteDeviceLogin: RemoteDeviceLogin? = null,
    val isLoginStarting: Boolean = false,
    val mcpServers: List<RemoteMcpServerStatus> = emptyList(),
    val isMcpStatusLoading: Boolean = false,
    val mcpStatusError: String? = null,
    val isMcpConfigSaving: Boolean = false,
    val mcpConfigError: String? = null,
    val mcpResourceContent: RemoteMcpResourceContent? = null,
    val isMcpResourceLoading: Boolean = false,
    val mcpResourceError: String? = null,
    val mcpToolResult: String? = null,
    val isMcpToolCalling: Boolean = false,
    val mcpToolError: String? = null,
    val isMcpLoginStarting: Boolean = false,
    val mcpAuthorizationUrl: String? = null,
    val terminal: RemoteTerminalState = RemoteTerminalState(),
    val isFeedbackSubmitting: Boolean = false,
    val feedbackError: String? = null,
    val rateLimits: RemoteRateLimits? = null,
    val threadTokenUsage: RemoteThreadTokenUsage? = null,
    val todayTokenUsage: DailyTokenUsage = DailyTokenUsage(),
    val isStatusLoading: Boolean = false,
    val statusError: String? = null,
    val approvalPolicy: String = "on-request",
    val isTurnRunning: Boolean = false,
    val activeTurnId: String? = null,
    val reviewThreadId: String? = null,
    val pendingApproval: ApprovalRequest? = null,
    val pendingApprovalThreadId: String? = null,
    val pendingHostKeyFingerprint: String? = null,
    val isRestoringLastConnection: Boolean = true,
    val showConnections: Boolean = false,
    val showSettings: Boolean = false,
    val projectRoot: String = "/Volumes/codexhub",
    val isRootPickerOpen: Boolean = false,
    val rootPickerPath: String? = null,
    val rootPickerEntries: List<RemotePathEntry> = emptyList(),
    val isRootPickerLoading: Boolean = false,
    val rootPickerError: String? = null,
    val showRemoteSettings: Boolean = false,
    val fontSettings: AppFontSettings = AppFontSettings(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dataSaverMode: DataSaverMode = DataSaverMode.CELLULAR,
    val sshKeepAliveSeconds: Int = 30,
    val notificationsEnabled: Boolean = true,
    val showThinkingProcess: Boolean = false,
    val customDataSaverSettings: CustomDataSaverSettings = CustomDataSaverSettings(),
    val isMeteredNetwork: Boolean = false,
    val pinnedThreadIds: Set<String> = emptySet(),
    val remoteConfig: RemoteConfigSnapshot? = null,
    val isRemoteConfigLoading: Boolean = false,
    val isRemoteConfigSaving: Boolean = false,
    val remoteConfigError: String? = null,
    val showConnectionEditor: Boolean = false,
    val editingConnection: SavedConnection? = null,
    val isBusy: Boolean = false,
    val notice: String? = null,
    val availableUpdate: AppUpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isUpdateChecking: Boolean = false,
    val lastUpdateCheckAt: Long = 0,
    val updateCheckError: String? = null,
    val isUpdateDownloading: Boolean = false,
    val updateDownloadProgress: Float? = null,
    val isUpdateReadyToInstall: Boolean = false,
    val updateError: String? = null,
)

val AppUiState.hasActiveThreadRuns: Boolean
    get() = isTurnRunning ||
        backgroundThreads.values.any(BackgroundThreadState::isTurnRunning)

fun AppUiState.threadActivityFor(threadId: String): ThreadActivityPhase? =
    if (threadId == selectedThreadId) {
        when {
            pendingApproval != null -> ThreadActivityPhase.APPROVAL
            isTurnRunning -> ThreadActivityPhase.RUNNING
            else -> null
        }
    } else {
        backgroundThreads[threadId]?.phase
    }

fun AppUiState.threadIsUnread(threadId: String): Boolean =
    threadId != selectedThreadId && backgroundThreads[threadId]?.unread == true

val AppUiState.isDataSaverActive: Boolean
    get() = when (dataSaverMode) {
        DataSaverMode.OFF -> false
        DataSaverMode.CELLULAR -> isMeteredNetwork
        DataSaverMode.ALWAYS -> true
        DataSaverMode.CUSTOM -> isMeteredNetwork
    }

val AppUiState.dataSaverHistoryTurns: Int
    get() = if (dataSaverMode == DataSaverMode.CUSTOM && isDataSaverActive) {
        customDataSaverSettings.normalized().historyTurns
    } else if (isDataSaverActive) {
        2
    } else {
        5
    }

val AppUiState.dataSaverThreadPageSize: Int
    get() = if (dataSaverMode == DataSaverMode.CUSTOM && isDataSaverActive) {
        customDataSaverSettings.normalized().threadPageSize.takeIf { it > 0 } ?: 100
    } else if (isDataSaverActive) {
        10
    } else {
        100
    }

val AppUiState.dataSaverLoadAllThreads: Boolean
    get() = dataSaverMode == DataSaverMode.CUSTOM &&
        isDataSaverActive &&
        customDataSaverSettings.normalized().threadPageSize == 0

val AppUiState.shouldAutoFetchRemoteImages: Boolean
    get() = if (!isDataSaverActive) {
        true
    } else if (dataSaverMode == DataSaverMode.CUSTOM) {
        when (customDataSaverSettings.normalized().imagePolicy) {
            DataSaverImagePolicy.NEVER -> false
            DataSaverImagePolicy.WIFI_ONLY -> !isMeteredNetwork
            DataSaverImagePolicy.ALWAYS -> true
        }
    } else {
        false
    }

internal fun AppUiState.withThreadRenamed(threadId: String, name: String): AppUiState {
    val renamed = threads.map { thread ->
        if (thread.id == threadId) thread.copy(title = name) else thread
    }
    return copy(threads = renamed, projects = groupThreadsByProject(renamed))
}

internal fun AppUiState.withThreadArchived(threadId: String): AppUiState {
    val remaining = threads.filterNot { it.id == threadId }
    val remainingProjects = groupThreadsByProject(remaining)
    val archivedSelectedThread = selectedThreadId == threadId
    val nextProjectPath = selectedProjectPath
        ?.takeIf { path -> remainingProjects.any { it.path == path } }
        ?: remainingProjects.firstOrNull()?.path
    return copy(
        threads = remaining,
        projects = remainingProjects,
        backgroundThreads = backgroundThreads - threadId,
        selectedProjectPath = nextProjectPath,
        selectedThreadId = selectedThreadId.takeUnless { archivedSelectedThread },
        threadGoal = if (archivedSelectedThread) null else threadGoal,
        isGoalLoading = if (archivedSelectedThread) false else isGoalLoading,
        goalError = if (archivedSelectedThread) null else goalError,
        threadTokenUsage = if (archivedSelectedThread) null else threadTokenUsage,
        timeline = if (archivedSelectedThread) emptyList() else timeline,
        olderHistoryCursor = if (archivedSelectedThread) null else olderHistoryCursor,
        hasOlderHistory = if (archivedSelectedThread) false else hasOlderHistory,
        isOlderHistoryLoading = if (archivedSelectedThread) false else isOlderHistoryLoading,
        olderHistoryError = if (archivedSelectedThread) null else olderHistoryError,
        consumedHistoryCursors = if (archivedSelectedThread) emptySet() else consumedHistoryCursors,
    )
}

internal fun mergeTimelineHistory(
    older: List<TimelineItem>,
    newer: List<TimelineItem>,
): List<TimelineItem> {
    val newerById = newer.associateBy(TimelineItem::id)
    val seen = mutableSetOf<String>()
    return buildList(older.size + newer.size) {
        older.forEach { item ->
            if (seen.add(item.id)) add(newerById[item.id] ?: item)
        }
        newer.forEach { item ->
            if (seen.add(item.id)) add(item)
        }
    }
}

internal fun mergeConversationHistory(
    remote: List<TimelineItem>,
    local: List<TimelineItem>,
): List<TimelineItem> {
    if (remote.isEmpty()) return local
    if (local.isEmpty()) return remote
    val remoteIds = remote.mapTo(HashSet()) { it.id }
    val lastOverlapIndex = local.indexOfLast { it.id in remoteIds }
    val localSuffix = if (lastOverlapIndex >= 0) {
        local.drop(lastOverlapIndex + 1)
    } else {
        local
    }
    return remote + localSuffix.filterNot { it.id in remoteIds }
}

internal fun mergeTimelineTail(
    local: List<TimelineItem>,
    remoteTail: List<TimelineItem>,
): List<TimelineItem> {
    if (remoteTail.isEmpty()) return local
    if (local.isEmpty()) return remoteTail
    val remoteIds = remoteTail.mapTo(HashSet()) { it.id }
    val firstOverlapIndex = local.indexOfFirst { it.id in remoteIds }
    if (firstOverlapIndex < 0) {
        val localIds = local.mapTo(HashSet()) { it.id }
        return local + remoteTail.filterNot { it.id in localIds }
    }
    return local.take(firstOverlapIndex) +
        mergeConversationHistory(remoteTail, local.drop(firstOverlapIndex))
}

data class RemoteConfigSnapshot(
    val model: String = "",
    val reasoningEffort: String? = null,
    val approvalPolicy: String = "on-request",
    val sandboxMode: String = "workspace-write",
    val webSearch: Boolean? = null,
    val memories: Boolean = false,
    val mcpServers: Map<String, Boolean> = emptyMap(),
    val mcpServerConfigs: Map<String, RemoteMcpServerConfig> = emptyMap(),
    val plugins: Map<String, Boolean> = emptyMap(),
    val projectCount: Int = 0,
    val replyLanguage: AppLanguage = AppLanguage.SYSTEM,
    val hostInstructions: String? = null,
)
