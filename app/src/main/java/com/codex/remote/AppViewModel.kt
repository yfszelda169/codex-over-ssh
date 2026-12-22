package com.codex.remote

import android.app.Application
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.codex.remote.data.rpc.AppServerEvent
import com.codex.remote.data.rpc.CodexRpcClient
import com.codex.remote.data.network.MeteredNetworkMonitor
import com.codex.remote.data.ssh.RemoteFileTooLargeException
import com.codex.remote.data.ssh.RemotePathAlreadyExistsException
import com.codex.remote.data.ssh.SshAppServerTransportFactory
import com.codex.remote.data.ssh.UnknownHostKeyException
import com.codex.remote.data.store.ConnectionStore
import com.codex.remote.data.store.CachedConversation
import com.codex.remote.data.store.ConversationCacheStore
import com.codex.remote.data.store.PendingSubmissionStore
import com.codex.remote.data.store.TokenUsageStore
import com.codex.remote.data.update.UpdateDownloader
import com.codex.remote.data.update.UpdateException
import com.codex.remote.data.update.UpdateRepository
import com.codex.remote.domain.RemoteConfigSnapshot
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.Serializable
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.AppFontSettings
import com.codex.remote.domain.AppThemeMode
import com.codex.remote.domain.ApprovalKind
import com.codex.remote.domain.BackgroundThreadState
import com.codex.remote.domain.ConnectionDraft
import com.codex.remote.domain.ConnectionStatus
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.domain.OnboardingStep
import com.codex.remote.domain.ComposerMention
import com.codex.remote.domain.ComposerMentionKind
import com.codex.remote.domain.ComposerImageAttachment
import com.codex.remote.domain.ComposerFileAttachment
import com.codex.remote.domain.ComposerEditRequest
import com.codex.remote.domain.FailedComposerSubmission
import com.codex.remote.domain.InboundComposerShare
import com.codex.remote.domain.PermissionMode
import com.codex.remote.domain.RemoteCollaborationMode
import com.codex.remote.domain.RemoteProject
import com.codex.remote.domain.RemoteAccount
import com.codex.remote.domain.RemoteAsset
import com.codex.remote.domain.RemoteAssetState
import com.codex.remote.domain.RemoteModel
import com.codex.remote.domain.RemoteMcpServerConfig
import com.codex.remote.domain.RemotePathEntry
import com.codex.remote.domain.RemotePlatform
import com.codex.remote.domain.RemotePlugin
import com.codex.remote.domain.RemoteServerInfo
import com.codex.remote.domain.RemoteSkill
import com.codex.remote.domain.RemoteTerminalState
import com.codex.remote.domain.RemoteThread
import com.codex.remote.domain.ReviewTargetKind
import com.codex.remote.domain.SavedConnection
import com.codex.remote.domain.TimelineItem
import com.codex.remote.domain.TimelineKind
import com.codex.remote.domain.ThreadGoalStatus
import com.codex.remote.domain.ThreadActivityPhase
import com.codex.remote.domain.groupThreadsByProject
import com.codex.remote.domain.mergeConversationHistory
import com.codex.remote.domain.mergeTimelineHistory
import com.codex.remote.domain.mergeTimelineTail
import com.codex.remote.domain.composerToken
import com.codex.remote.domain.containsComposerToken
import com.codex.remote.domain.withThreadArchived
import com.codex.remote.domain.withThreadRenamed
import com.codex.remote.domain.withoutArchivedThreads
import com.codex.remote.domain.isDataSaverActive
import com.codex.remote.domain.hasActiveThreadRuns
import com.codex.remote.domain.remoteAssetMimeType
import com.codex.remote.domain.remoteFileDisplayName
import com.codex.remote.domain.dataSaverLoadAllThreads
import com.codex.remote.domain.dataSaverHistoryTurns
import com.codex.remote.domain.dataSaverThreadPageSize
import com.codex.remote.domain.validationIssues
import com.codex.remote.i18n.AppLanguage
import com.codex.remote.i18n.AppLanguageRuntime
import com.codex.remote.i18n.mergeHostLanguageInstructions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.EOFException
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.ClosedChannelException
import java.util.UUID
import java.io.File
import java.security.MessageDigest
import javax.net.ssl.SSLException

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val store = ConnectionStore(application)
    private val conversationCache = ConversationCacheStore(application)
    private val pendingSubmissionStore = PendingSubmissionStore(application)
    private val tokenUsageStore = TokenUsageStore(application)
    private val updateRepository = UpdateRepository(application)
    private val updateDownloader = UpdateDownloader(application)
    private val transportFactory = SshAppServerTransportFactory(application)
    private val notifier = RemoteNotifier(application)
    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()
    private val networkMonitor = MeteredNetworkMonitor(application) { metered ->
        _state.update { it.copy(isMeteredNetwork = metered) }
    }

    private var rpc: CodexRpcClient? = null
    private var eventJob: Job? = null
    private var reconnectRestore: ReconnectRestore? = null
    private val sessionApprovalOverrides = SessionApprovalOverrides()
    private var backgroundThreadReleaseJob: Job? = null
    private var releasedThreadSubscriptionId: String? = null
    private val pendingTurnSyncJobs = mutableMapOf<String, Job>()
    private var selectedThreadRefreshJob: Job? = null
    private var selectedThreadSyncJob: Job? = null
    private var lastSelectedThreadRefreshAtMs = 0L
    private var didLoadInitialState = false
    private var activeTurnStartedAtMs: Long? = null
    private var activeTurnUserItemId: String? = null
    private var refreshThreadsJob: Job? = null
    private var accountModelsCache: AccountModelsCache? = null
    private var lastCachedTimeline: List<TimelineItem>? = null
    private var lastCacheWriteAtMs = 0L
    private var fileSearchJob: Job? = null
    private var changesJob: Job? = null
    private var terminalJob: Job? = null
    private var handledInitialResume = false
    private val connectMutex = Mutex()
    private var connectJob: Job? = null
    private var connectionGeneration = 0L
    private var appInForeground = true
    private var backgroundedAtMs: Long? = null
    private var pendingNotificationThreadId: String? = null
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var downloadedUpdateFile: File? = null
    private var pendingUpdateInstall = false
    private var pendingForegroundInstall = false
    private var updateInstallerLaunched = false

    init {
        refreshTodayTokenUsage()
        val cachedUpdate = updateRepository.cachedUpdate(BuildConfig.VERSION_NAME)
        _state.update {
            it.copy(
                availableUpdate = cachedUpdate,
                lastUpdateCheckAt = updateRepository.lastSuccessfulCheckAt(),
            )
        }
        checkForUpdates(manual = false)
        viewModelScope.launch(Dispatchers.IO) {
            val pending = runCatching { pendingSubmissionStore.load() }.getOrNull()
            if (pending != null) {
                _state.update { state ->
                    if (state.failedComposerSubmission == null) {
                        state.copy(failedComposerSubmission = pending)
                    } else {
                        state
                    }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { conversationCache.prune() }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _state.collect { state ->
                val connectionId = state.activeConnection?.id ?: return@collect
                val threadId = state.selectedThreadId ?: return@collect
                if (state.timelineThreadId != threadId || state.timeline.isEmpty()) return@collect
                if (state.timeline == lastCachedTimeline) return@collect
                val now = SystemClock.elapsedRealtime()
                if (state.isTurnRunning && now - lastCacheWriteAtMs < CACHE_WRITE_INTERVAL_MS) {
                    return@collect
                }
                runCatching { saveConversationSnapshot(state, connectionId, threadId) }
                    .onSuccess {
                        lastCachedTimeline = state.timeline
                        lastCacheWriteAtMs = now
                    }
            }
        }
        viewModelScope.launch {
            store.projectRoot.collect { root ->
                if (!root.isNullOrBlank()) {
                    _state.update { it.copy(projectRoot = root) }
                }
            }
        }
        viewModelScope.launch {
            store.fontSettings.collect { settings ->
                _state.update { it.copy(fontSettings = settings) }
            }
        }
        viewModelScope.launch {
            store.themeMode.collect { mode ->
                _state.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            store.appLanguage.collect { language ->
                AppLanguageRuntime.selection = language
                _state.update { it.copy(appLanguage = language) }
            }
        }
        viewModelScope.launch {
            store.dataSaverMode.collect { mode ->
                _state.update { it.copy(dataSaverMode = mode) }
            }
        }
        viewModelScope.launch {
            store.sshKeepAliveSeconds.collect { seconds ->
                _state.update { it.copy(sshKeepAliveSeconds = seconds) }
            }
        }
        viewModelScope.launch {
            store.notificationsEnabled.collect { enabled ->
                _state.update { it.copy(notificationsEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            store.showThinkingProcess.collect { enabled ->
                _state.update { it.copy(showThinkingProcess = enabled) }
            }
        }
        viewModelScope.launch {
            store.customDataSaverSettings.collect { settings ->
                _state.update { it.copy(customDataSaverSettings = settings) }
            }
        }
        viewModelScope.launch {
            store.pinnedThreadIds.collect { threadIds ->
                _state.update { it.copy(pinnedThreadIds = threadIds) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cacheDir = getApplication<Application>().cacheDir
            val cutoff = System.currentTimeMillis() - LOCAL_CACHE_RETENTION_DAYS * DAY_MILLIS
            pruneCacheDirectory(File(cacheDir, "remote-files"), cutoff)
            pruneCacheDirectory(File(cacheDir, "composer-files"), cutoff)
        }
        viewModelScope.launch {
            combine(store.connections, store.onboardingCompleted) { connections, completed ->
                connections.sortedByDescending { it.lastUsedAt } to completed
            }.collect { (connections, storedOnboardingCompleted) ->
                val firstSnapshot = !didLoadInitialState
                didLoadInitialState = true
                val shouldMigrateCompletedOnboarding =
                    firstSnapshot && connections.isNotEmpty() && !storedOnboardingCompleted
                val onboardingCompleted = storedOnboardingCompleted || shouldMigrateCompletedOnboarding
                val shouldShowOnboarding =
                    firstSnapshot && connections.isEmpty() && !storedOnboardingCompleted
                val connectionToRestore = if (firstSnapshot) {
                    connections.lastUsedConnectionOrNull()
                } else {
                    null
                }
                val restoreConnection = connectionToRestore?.takeIf { _state.value.activeConnection == null }
                if (shouldMigrateCompletedOnboarding) {
                    viewModelScope.launch {
                        runCatching { store.saveOnboardingCompleted(true) }
                    }
                }
                _state.update { current ->
                    val refreshedActive = current.activeConnection?.let { active ->
                        connections.firstOrNull { it.id == active.id } ?: active
                    }
                    current.copy(
                        savedConnections = connections,
                        initialStateLoaded = true,
                        onboardingCompleted = current.onboardingCompleted || onboardingCompleted,
                        showOnboarding = current.showOnboarding || shouldShowOnboarding,
                        onboardingStep = if (shouldShowOnboarding) {
                            OnboardingStep.WELCOME
                        } else {
                            current.onboardingStep
                        },
                        activeConnection = restoreConnection ?: refreshedActive,
                        connectionStatus = if (restoreConnection != null) {
                            ConnectionStatus.CONNECTING
                        } else {
                            current.connectionStatus
                        },
                        connectionMessage = if (restoreConnection != null) {
                            "正在连接 ${restoreConnection.host}…"
                        } else {
                            current.connectionMessage
                        },
                        isRestoringLastConnection = restoreConnection != null,
                        startupFailure = if (restoreConnection != null) false else current.startupFailure,
                    )
                }
                restoreConnection?.let(::probeStartupConnection)
            }
        }
    }

    fun showConnections(show: Boolean = true) = _state.update {
        it.copy(showConnections = show, showConnectionEditor = false, editingConnection = null)
    }

    fun openSettings() {
        _state.update {
            it.copy(showSettings = true, showConnections = false, showConnectionEditor = false, editingConnection = null)
        }
        refreshPermissionProfiles()
        refreshTodayTokenUsage()
    }

    fun closeSettings() = _state.update {
        it.copy(showSettings = false, showConnections = false, showConnectionEditor = false, editingConnection = null)
    }

    private fun refreshTodayTokenUsage() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { tokenUsageStore.today() }
                .onSuccess { usage ->
                    _state.update { it.copy(todayTokenUsage = usage) }
                }
        }
    }

    fun saveFontSettings(settings: AppFontSettings) {
        val normalized = settings.normalized()
        _state.update { it.copy(fontSettings = normalized) }
        viewModelScope.launch { runCatching { store.saveFontSettings(normalized) } }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _state.update { it.copy(themeMode = mode) }
        viewModelScope.launch { runCatching { store.saveThemeMode(mode) } }
    }

    fun setAppLanguage(language: AppLanguage) {
        AppLanguageRuntime.selection = language
        _state.update { it.copy(appLanguage = language) }
        viewModelScope.launch { runCatching { store.saveAppLanguage(language) } }
    }

    fun setDataSaverMode(mode: DataSaverMode) {
        _state.update { it.copy(dataSaverMode = mode) }
        viewModelScope.launch { store.saveDataSaverMode(mode) }
    }

    fun setSshKeepAliveSeconds(seconds: Int) {
        val normalized = seconds.coerceIn(15, 120)
        _state.update { it.copy(sshKeepAliveSeconds = normalized) }
        viewModelScope.launch { store.saveSshKeepAliveSeconds(normalized) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        _state.update { it.copy(notificationsEnabled = enabled) }
        viewModelScope.launch { store.saveNotificationsEnabled(enabled) }
    }

    fun setShowThinkingProcess(enabled: Boolean) {
        _state.update { it.copy(showThinkingProcess = enabled) }
        viewModelScope.launch { runCatching { store.saveShowThinkingProcess(enabled) } }
    }

    fun saveCustomDataSaverSettings(settings: CustomDataSaverSettings) {
        val normalized = settings.normalized()
        _state.update {
            it.copy(
                customDataSaverSettings = normalized,
                dataSaverMode = DataSaverMode.CUSTOM,
            )
        }
        viewModelScope.launch {
            store.saveCustomDataSaverSettings(normalized)
            store.saveDataSaverMode(DataSaverMode.CUSTOM)
        }
    }

    fun updateOnboardingDraft(draft: ConnectionDraft) = _state.update {
        it.copy(onboardingDraft = draft, onboardingError = null)
    }

    fun setOnboardingStep(step: OnboardingStep) = _state.update {
        it.copy(onboardingStep = step, onboardingError = null)
    }

    fun submitOnboardingConnection() {
        val draft = _state.value.onboardingDraft
        if (draft.validationIssues().isNotEmpty()) {
            _state.update {
                it.copy(
                    onboardingStep = OnboardingStep.CONNECTION,
                    onboardingError = "请先补全并检查 SSH 连接信息。",
                )
            }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isBusy = true,
                    onboardingStep = OnboardingStep.CONNECTING,
                    onboardingError = null,
                    startupFailure = false,
                    connectionMessage = "正在连接 ${draft.host}…",
                )
            }
            runCatching { store.save(draft) }
                .onSuccess { saved ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            onboardingDraft = it.onboardingDraft.copy(id = saved.id),
                        )
                    }
                    connect(saved)
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            onboardingStep = OnboardingStep.REVIEW,
                            onboardingError = friendlyError(error),
                            connectionStatus = ConnectionStatus.ERROR,
                            connectionMessage = friendlyError(error),
                        )
                    }
                    tryOpenPendingNotificationThread()
                }
        }
    }

    fun retryOnboardingConnection() {
        val connection = _state.value.activeConnection
            ?: _state.value.savedConnections.lastUsedConnectionOrNull()
            ?: _state.value.savedConnections.lastOrNull()
        if (connection == null) {
            _state.update {
                it.copy(onboardingStep = OnboardingStep.CONNECTION, onboardingError = null)
            }
            return
        }
        _state.update {
            it.copy(
                onboardingStep = OnboardingStep.CONNECTING,
                onboardingError = null,
                startupFailure = false,
            )
        }
        connect(connection)
    }

    fun editOnboardingConnection() {
        disconnectInternal(clearActive = false)
        _state.update {
            it.copy(
                showOnboarding = true,
                onboardingStep = OnboardingStep.CONNECTION,
                onboardingError = null,
                startupFailure = false,
            )
        }
    }

    fun completeOnboarding() {
        _state.update {
            it.copy(
                showOnboarding = false,
                onboardingCompleted = true,
                onboardingStep = OnboardingStep.COMPLETE,
                onboardingDraft = ConnectionDraft(authType = com.codex.remote.domain.AuthType.PRIVATE_KEY),
                onboardingError = null,
                showConnections = false,
                showSettings = false,
                showConnectionEditor = false,
                editingConnection = null,
                isBusy = false,
            )
        }
        viewModelScope.launch {
            runCatching { store.saveOnboardingCompleted(true) }
        }
    }

    fun editConnection(connection: SavedConnection? = null) = _state.update {
        it.copy(showConnections = true, showConnectionEditor = true, editingConnection = connection, notice = null)
    }

    fun closeEditor() = _state.update { it.copy(showConnectionEditor = false, editingConnection = null) }

    fun saveConnection(draft: ConnectionDraft, connectAfterSave: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, notice = null) }
            runCatching {
                store.save(draft, _state.value.editingConnection)
            }.onSuccess { saved ->
                _state.update {
                    it.copy(
                        isBusy = false,
                        showConnectionEditor = false,
                        editingConnection = null,
                        showConnections = !connectAfterSave,
                    )
                }
                if (connectAfterSave) connect(saved)
            }.onFailure(::showError)
        }
    }

    fun deleteConnection(connection: SavedConnection) {
        viewModelScope.launch {
            if (_state.value.activeConnection?.id == connection.id) disconnect()
            store.delete(connection.id)
        }
    }

    fun connect(connection: SavedConnection) {
        launchConnect(connection, fromStartup = false)
    }

    private fun launchConnect(
        connection: SavedConnection,
        fromStartup: Boolean,
        afterConnect: (() -> Unit)? = null,
    ) {
        val generation = ++connectionGeneration
        backgroundThreadReleaseJob?.cancel()
        backgroundThreadReleaseJob = null
        releasedThreadSubscriptionId = null
        connectJob?.cancel()
        connectJob = viewModelScope.launch {
            connectInternal(connection, fromStartup, generation)
            if (generation == connectionGeneration &&
                _state.value.connectionStatus == ConnectionStatus.CONNECTED
            ) {
                afterConnect?.invoke()
            }
        }
    }

    private suspend fun connectInternal(
        connection: SavedConnection,
        fromStartup: Boolean,
        generation: Long,
    ) {
        connectMutex.withLock {
            if (generation != connectionGeneration) return@withLock
            connectInternalLocked(connection, fromStartup, generation)
        }
    }

    private suspend fun connectInternalLocked(
        connection: SavedConnection,
        fromStartup: Boolean,
        generation: Long,
    ) {
        val previousState = _state.value
        if (previousState.activeConnection?.id != connection.id) {
            sessionApprovalOverrides.clear()
        }
        val inheritedRestore = reconnectRestore?.takeIf { it.connectionId == connection.id }
        val selectionRestore = inheritedRestore ?: if (previousState.activeConnection?.id == connection.id) {
            previousState.selectedThreadId?.let { threadId ->
                ReconnectRestore(
                    connectionId = connection.id,
                    thread = previousState.threads.firstOrNull { it.id == threadId },
                    projectPath = previousState.selectedProjectPath,
                    threadId = threadId,
                    timeline = if (previousState.timelineThreadId == threadId) {
                        previousState.timeline
                    } else {
                        emptyList()
                    },
                    timelineThreadId = previousState.timelineThreadId
                        ?.takeIf { it == threadId },
                )
            }
        } else {
            null
        }
        reconnectRestore = selectionRestore
        if (generation != connectionGeneration) return
        disconnectInternal(clearActive = false)
        ConnectionKeepAliveService.start(getApplication())
        val restoredThreads = listOfNotNull(selectionRestore?.thread)
            val persistedDataSaverMode = runCatching { store.dataSaverMode.first() }
                .getOrDefault(_state.value.dataSaverMode)
            _state.update {
                it.copy(
                    activeConnection = connection,
                    connectionStatus = ConnectionStatus.CONNECTING,
                    connectionMessage = "正在连接 ${connection.host}…",
                    remoteContinuationAvailable = false,
                    dataSaverMode = persistedDataSaverMode,
                    showConnections = false,
                    showSettings = false,
                    timeline = selectionRestore?.timeline.orEmpty(),
                    timelineThreadId = selectionRestore?.timelineThreadId ?: selectionRestore?.threadId,
                    remoteAssets = emptyMap(),
                    olderHistoryCursor = null,
                    hasOlderHistory = false,
                    isOlderHistoryLoading = false,
                    olderHistoryError = null,
                    consumedHistoryCursors = emptySet(),
                    threads = restoredThreads,
                    archivedThreads = emptyList(),
                    isArchivedThreadsLoading = false,
                    archivedThreadsError = null,
                    projects = groupThreadsByProject(restoredThreads),
                    skills = emptyList(),
                    plugins = emptyList(),
                    fileMatches = emptyList(),
                    fileSearchQuery = "",
                    isFileSearchLoading = false,
                    fileSearchError = null,
                    terminal = RemoteTerminalState(),
                    changes = null,
                    changesCwd = null,
                    isChangesLoading = false,
                    changesError = null,
                    isComposerCatalogLoading = false,
                    composerCatalogError = null,
                    composerCatalogCwd = null,
                    composerCatalogUpdatedAtMs = 0,
                    selectedProjectPath = selectionRestore?.projectPath,
                    selectedThreadId = selectionRestore?.threadId,
                    threadGoal = null,
                    isGoalLoading = false,
                    goalError = null,
                    models = emptyList(),
                    selectedModel = null,
                    selectedReasoningEffort = null,
                    selectedServiceTier = null,
                    collaborationModes = emptyList(),
                    selectedCollaborationMode = "default",
                    permissionProfiles = emptyList(),
                    selectedPermissionProfile = null,
                    approvalsReviewer = "user",
                    remoteServer = null,
                    remoteAccount = null,
                    remoteDeviceLogin = null,
                    isLoginStarting = false,
                    mcpServers = emptyList(),
                    isMcpStatusLoading = false,
                    mcpStatusError = null,
                    isMcpLoginStarting = false,
                    mcpAuthorizationUrl = null,
                    isFeedbackSubmitting = false,
                    feedbackError = null,
                    rateLimits = null,
                    threadTokenUsage = null,
                    isStatusLoading = false,
                    statusError = null,
                    pendingHostKeyFingerprint = null,
                    notice = null,
                    onboardingStep = if (it.showOnboarding) {
                        OnboardingStep.CONNECTING
                    } else {
                        it.onboardingStep
                    },
                    onboardingError = if (it.showOnboarding) null else it.onboardingError,
                    isRestoringLastConnection = fromStartup,
                    startupFailure = false,
                    startupAttempt = if (fromStartup) it.startupAttempt + 1 else it.startupAttempt,
                )
            }
            if (generation != connectionGeneration) return
            val dataSaverActive = _state.value.isDataSaverActive
            val loadAllThreads = _state.value.dataSaverLoadAllThreads
            val dataSaverPageSize = _state.value.dataSaverThreadPageSize
            runCatching {
                val secrets = withContext(Dispatchers.IO) { store.decrypt(connection) }
                val transport = transportFactory.open(
                    connection = connection,
                    secrets = secrets,
                    keepAliveIntervalSeconds = _state.value.sshKeepAliveSeconds,
                )
                if (generation != connectionGeneration) {
                    transport.close()
                    return
                }
                val client = CodexRpcClient(transport)
                if (generation != connectionGeneration) {
                    client.close()
                    return
                }
                rpc = client
                observeEvents(client)
                val server = withTimeout(20_000) { client.initialize() }
                val cachedMetadata = accountModelsCache?.takeIf { cached ->
                    cached.connectionId == connection.id &&
                        SystemClock.elapsedRealtime() - cached.cachedAtMs <= ACCOUNT_MODEL_CACHE_MS
                }
                val account = cachedMetadata?.account
                    ?: withTimeout(20_000) { client.readAccount() }
                val models = cachedMetadata?.models
                    ?: withTimeout(30_000) { client.listModels() }
                if (cachedMetadata == null) {
                    accountModelsCache = AccountModelsCache(
                        connectionId = connection.id,
                        account = account,
                        models = models,
                        cachedAtMs = SystemClock.elapsedRealtime(),
                    )
                }
                val threads = withTimeout(60_000) {
                    client.listThreads(
                        firstPageOnly = dataSaverActive && !loadAllThreads,
                        pageSize = dataSaverPageSize,
                    )
                }
                val collaborationModes = runCatching {
                    withTimeout(20_000) { client.listCollaborationModes() }
                }.getOrDefault(emptyList())
                val permissionProfiles = runCatching {
                    withTimeout(20_000) { client.listPermissionProfiles(null) }
                }.getOrDefault(emptyList())
                store.recordUsed(connection.id)
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching {
                        withTimeout(10_000) {
                            client.cleanupRemoteUploads(server.codexHome, REMOTE_UPLOAD_RETENTION_DAYS)
                        }
                    }
                }
                ConnectionBootstrap(
                    server = server,
                    account = account,
                    models = models,
                    threads = threads,
                    archivedThreads = emptyList(),
                    collaborationModes = collaborationModes,
                    permissionProfiles = permissionProfiles,
                    continuesAfterDisconnect = transport.continuesAfterDisconnect,
                )
            }.onSuccess { bootstrap ->
                if (generation != connectionGeneration) return@onSuccess
                val projects = groupThreadsByProject(bootstrap.threads)
                val selectedModel = bootstrap.models.firstOrNull { model -> model.isDefault }
                    ?: bootstrap.models.firstOrNull()
                val restore = reconnectRestore?.takeIf { it.connectionId == connection.id }
                _state.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.CONNECTED,
                        connectionMessage = connectionSummary(
                            projects.size,
                            bootstrap.threads.size,
                            bootstrap.server.codexVersion,
                        ),
                        remoteContinuationAvailable = bootstrap.continuesAfterDisconnect,
                        models = bootstrap.models,
                        selectedModel = selectedModel?.id,
                        selectedReasoningEffort = selectedModel?.preferredReasoningEffort(),
                        selectedServiceTier = selectedModel?.defaultServiceTier,
                        collaborationModes = bootstrap.collaborationModes,
                        selectedCollaborationMode = bootstrap.collaborationModes
                            .firstOrNull { mode -> mode.mode == "default" }?.mode ?: "default",
                        permissionProfiles = bootstrap.permissionProfiles,
                        selectedPermissionProfile = null,
                        remoteServer = bootstrap.server,
                        remoteAccount = bootstrap.account,
                        threads = bootstrap.threads,
                        archivedThreads = bootstrap.archivedThreads,
                        projects = projects,
                        skills = emptyList(),
                        plugins = emptyList(),
                        fileMatches = emptyList(),
                        fileSearchQuery = "",
                        isFileSearchLoading = false,
                        fileSearchError = null,
                        changes = null,
                        changesCwd = null,
                        isChangesLoading = false,
                        changesError = null,
                        isComposerCatalogLoading = false,
                        composerCatalogError = null,
                        composerCatalogCwd = null,
                        composerCatalogUpdatedAtMs = 0,
                        selectedProjectPath = restore?.projectPath,
                        selectedThreadId = restore?.threadId,
                        timelineThreadId = restore?.timelineThreadId ?: restore?.threadId,
                        isRestoringLastConnection = false,
                        startupFailure = false,
                        onboardingStep = if (it.showOnboarding) {
                            OnboardingStep.ROOT
                        } else {
                            it.onboardingStep
                        },
                        onboardingError = null,
                    )
                }
                reconnectRestore = null
                if (restore != null) {
                    val targetThread = restore.thread
                        ?: restore.threadId?.let { threadId ->
                            bootstrap.threads.firstOrNull { it.id == threadId }
                        }
                    targetThread?.let(::selectThread)
                        ?: restore.projectPath?.takeIf(String::isNotBlank)?.let { projectPath ->
                        _state.update { it.copy(selectedProjectPath = projectPath) }
                    }
                }
                tryOpenPendingNotificationThread()
                startSelectedThreadSync()
                if (_state.value.showOnboarding) {
                    openOnboardingRootPicker()
                }
            }.onFailure { error ->
                if (generation != connectionGeneration) return@onFailure
                rpc?.close()
                rpc = null
                ConnectionKeepAliveService.stop(getApplication())
                val unknownHostKey = generateSequence(error) { it.cause }
                    .filterIsInstance<UnknownHostKeyException>()
                    .firstOrNull()
                if (unknownHostKey != null) {
                    _state.update {
                        it.copy(
                            connectionStatus = ConnectionStatus.ERROR,
                            connectionMessage = "请先确认 SSH 主机指纹",
                            pendingHostKeyFingerprint = unknownHostKey.fingerprint,
                            isRestoringLastConnection = false,
                            startupFailure = false,
                        )
                    }
                } else {
                    _state.update { state ->
                        val onboarding = state.showOnboarding
                        state.copy(
                            connectionStatus = ConnectionStatus.ERROR,
                            connectionMessage = friendlyError(error),
                            notice = if (onboarding) null else friendlyError(error),
                            isRestoringLastConnection = false,
                            startupFailure = fromStartup && !onboarding,
                            onboardingStep = if (onboarding) {
                                OnboardingStep.FAILURE
                            } else {
                                state.onboardingStep
                            },
                            onboardingError = if (onboarding) friendlyError(error) else state.onboardingError,
                        )
                    }
                }
            }
    }

    fun retryStartupConnection() {
        val connection = _state.value.activeConnection
            ?: _state.value.savedConnections.lastUsedConnectionOrNull()
            ?: return
        _state.update {
            it.copy(
                isRestoringLastConnection = true,
                startupFailure = false,
                connectionStatus = ConnectionStatus.CONNECTING,
                connectionMessage = "正在重新连接 ${connection.host}…",
            )
        }
        probeStartupConnection(connection)
    }

    fun reconnectActiveConnection() {
        val snapshot = _state.value
        val connection = snapshot.activeConnection
            ?: snapshot.savedConnections.lastUsedConnectionOrNull()
        if (connection == null) {
            showConnections(true)
            return
        }
        val previousRestore = reconnectRestore?.takeIf { it.connectionId == connection.id }
        reconnectRestore = ReconnectRestore(
            connectionId = connection.id,
            thread = snapshot.threads.firstOrNull { it.id == snapshot.selectedThreadId }
                ?: previousRestore?.thread,
            projectPath = snapshot.selectedProjectPath ?: previousRestore?.projectPath,
            threadId = snapshot.selectedThreadId ?: previousRestore?.threadId,
            timeline = if (snapshot.timelineThreadId == snapshot.selectedThreadId) {
                snapshot.timeline
            } else {
                previousRestore?.timeline.orEmpty()
            },
            timelineThreadId = snapshot.timelineThreadId ?: previousRestore?.timelineThreadId,
        )
        _state.update {
            it.copy(
                connectionStatus = ConnectionStatus.CONNECTING,
                connectionMessage = "正在重新连接 ${connection.host}…",
                notice = null,
                startupFailure = false,
            )
        }
        connect(connection)
    }

    private fun probeStartupConnection(connection: SavedConnection) {
        viewModelScope.launch {
            val selection = runCatching { conversationCache.loadSelection() }.getOrNull()
            val cached = selection
                ?.takeIf { it.connectionId == connection.id }
                ?.threadId
                ?.let { threadId ->
                    runCatching { conversationCache.load(connection.id, threadId) }.getOrNull()
                }
            _state.update {
                val restored = if (cached != null && it.selectedThreadId == null) {
                    it.copy(
                        threads = listOf(cached.thread),
                        projects = groupThreadsByProject(listOf(cached.thread)),
                        selectedThreadId = cached.threadId,
                        timelineThreadId = cached.threadId,
                        selectedProjectPath = cached.projectPath,
                        timeline = cached.timeline,
                        olderHistoryCursor = cached.olderHistoryCursor,
                        hasOlderHistory = cached.hasOlderHistory,
                    )
                } else {
                    it
                }
                restored.copy(
                    activeConnection = connection,
                    isRestoringLastConnection = true,
                    startupFailure = false,
                    startupAttempt = it.startupAttempt + 1,
                    connectionStatus = ConnectionStatus.CONNECTING,
                    connectionMessage = "正在检查 ${connection.host}…",
                    pendingHostKeyFingerprint = null,
                )
            }
            runCatching {
                val secrets = withContext(Dispatchers.IO) { store.decrypt(connection) }
                withTimeout(10_000) { transportFactory.probe(connection, secrets) }
            }.onSuccess {
                _state.update { state ->
                    if (state.activeConnection?.id != connection.id) return@update state
                    state.copy(
                        isRestoringLastConnection = false,
                        startupFailure = false,
                    )
                }
                if (_state.value.activeConnection?.id == connection.id) {
                    launchConnect(connection, fromStartup = false)
                }
            }.onFailure { error ->
                val unknownHostKey = generateSequence(error) { it.cause }
                    .filterIsInstance<UnknownHostKeyException>()
                    .firstOrNull()
                _state.update { state ->
                    if (state.activeConnection?.id != connection.id) return@update state
                    state.copy(
                        isRestoringLastConnection = false,
                        startupFailure = unknownHostKey == null,
                        connectionStatus = ConnectionStatus.ERROR,
                        connectionMessage = friendlyError(error),
                        pendingHostKeyFingerprint = unknownHostKey?.fingerprint,
                    )
                }
                if (unknownHostKey != null) {
                    launchConnect(connection, fromStartup = false)
                }
            }
        }
    }

    fun openStartupConnectionSettings() {
        val connection = _state.value.activeConnection
            ?: _state.value.savedConnections.lastUsedConnectionOrNull()
        _state.update {
            it.copy(
                startupFailure = false,
                isRestoringLastConnection = false,
                showConnections = true,
                showConnectionEditor = connection != null,
                editingConnection = connection,
                notice = null,
            )
        }
    }

    fun trustPendingHostKey() {
        val connection = _state.value.activeConnection ?: return
        val fingerprint = _state.value.pendingHostKeyFingerprint ?: return
        viewModelScope.launch {
            store.recordFingerprint(connection.id, fingerprint)
            _state.update { it.copy(pendingHostKeyFingerprint = null) }
            connect(connection.copy(hostKeyFingerprint = fingerprint))
        }
    }

    fun rejectPendingHostKey() = _state.update { state ->
        state.copy(
            pendingHostKeyFingerprint = null,
            connectionStatus = ConnectionStatus.ERROR,
            connectionMessage = "已取消未验证主机的连接",
            onboardingStep = if (state.showOnboarding) {
                OnboardingStep.REVIEW
            } else {
                state.onboardingStep
            },
            onboardingError = if (state.showOnboarding) {
                "已取消未验证主机的连接。可以检查指纹后重新连接。"
            } else {
                state.onboardingError
            },
        )
    }

    fun disconnect() {
        connectionGeneration++
        connectJob?.cancel()
        connectJob = null
        viewModelScope.launch {
            disconnectInternal(clearActive = true)
            ConnectionKeepAliveService.stop(getApplication())
        }
    }

    private fun disconnectInternal(clearActive: Boolean) {
        if (clearActive) reconnectRestore = null
        refreshThreadsJob?.cancel()
        refreshThreadsJob = null
        selectedThreadSyncJob?.cancel()
        selectedThreadSyncJob = null
        eventJob?.cancel()
        eventJob = null
        fileSearchJob?.cancel()
        fileSearchJob = null
        changesJob?.cancel()
        changesJob = null
        terminalJob?.cancel()
        terminalJob = null
        rpc?.close()
        rpc = null
        _state.update {
            it.copy(
                activeConnection = if (clearActive) null else it.activeConnection,
                connectionStatus = ConnectionStatus.DISCONNECTED,
                connectionMessage = "",
                remoteContinuationAvailable = false,
                threads = if (clearActive) emptyList() else it.threads,
                archivedThreads = if (clearActive) emptyList() else it.archivedThreads,
                isArchivedThreadsLoading = false,
                archivedThreadsError = null,
                projects = if (clearActive) emptyList() else it.projects,
                skills = emptyList(),
                plugins = emptyList(),
                fileMatches = emptyList(),
                fileSearchQuery = "",
                isFileSearchLoading = false,
                fileSearchError = null,
                terminal = RemoteTerminalState(),
                changes = null,
                changesCwd = null,
                isChangesLoading = false,
                changesError = null,
                composerCatalogError = null,
                composerCatalogCwd = null,
                composerCatalogUpdatedAtMs = 0,
                selectedProjectPath = if (clearActive) null else it.selectedProjectPath,
                selectedThreadId = null,
                timelineThreadId = null,
                threadGoal = null,
                isGoalLoading = false,
                goalError = null,
                timeline = emptyList(),
                olderHistoryCursor = null,
                hasOlderHistory = false,
                isOlderHistoryLoading = false,
                olderHistoryError = null,
                consumedHistoryCursors = emptySet(),
                models = emptyList(),
                selectedModel = null,
                selectedReasoningEffort = null,
                selectedServiceTier = null,
                collaborationModes = emptyList(),
                selectedCollaborationMode = "default",
                permissionProfiles = emptyList(),
                selectedPermissionProfile = null,
                approvalsReviewer = "user",
                remoteServer = null,
                remoteAccount = null,
                remoteDeviceLogin = null,
                isLoginStarting = false,
                mcpServers = emptyList(),
                isMcpStatusLoading = false,
                mcpStatusError = null,
                isMcpLoginStarting = false,
                mcpAuthorizationUrl = null,
                isFeedbackSubmitting = false,
                feedbackError = null,
                rateLimits = null,
                threadTokenUsage = null,
                isStatusLoading = false,
                statusError = null,
                isTurnRunning = false,
                activeTurnId = null,
                reviewThreadId = null,
                pendingApproval = null,
                pendingApprovalThreadId = null,
                pendingHostKeyFingerprint = null,
            )
        }
    }

    fun newThread() {
        _state.update { state ->
            if (state.remoteAccount?.canRunCodex != true) {
                state.copy(notice = "请先登录远端 Codex")
            } else {
                state.stashSelectedThreadRuntime().copy(
                    selectedThreadId = null,
                    timelineThreadId = null,
                    reviewThreadId = null,
                    threadGoal = null,
                    isGoalLoading = false,
                    goalError = null,
                    threadTokenUsage = null,
                    timeline = emptyList(),
                    olderHistoryCursor = null,
                    hasOlderHistory = false,
                    isOlderHistoryLoading = false,
                    olderHistoryError = null,
                    consumedHistoryCursors = emptySet(),
                    isTurnRunning = false,
                    activeTurnId = null,
                    pendingApproval = null,
                    pendingApprovalThreadId = null,
                    selectedCollaborationMode = state.defaultCollaborationMode(),
                )
            }
        }
        _state.value.activeConnection?.id?.let { connectionId ->
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    conversationCache.saveSelection(
                        connectionId = connectionId,
                        threadId = null,
                        projectPath = _state.value.selectedProjectPath,
                    )
                }
            }
        }
    }

    fun leaveProject() {
        _state.update { state ->
            state.stashSelectedThreadRuntime().copy(
                selectedProjectPath = null,
                selectedThreadId = null,
                timelineThreadId = null,
                threadGoal = null,
                isGoalLoading = false,
                goalError = null,
                threadTokenUsage = null,
                timeline = emptyList(),
                olderHistoryCursor = null,
                hasOlderHistory = false,
                isOlderHistoryLoading = false,
                olderHistoryError = null,
                consumedHistoryCursors = emptySet(),
                isProjectPickerOpen = false,
                projectPickerPath = null,
                projectPickerEntries = emptyList(),
                projectPickerError = null,
                isProjectPickerLoading = false,
                isProjectFolderCreating = false,
                projectFolderCreateError = null,
                isTurnRunning = false,
                activeTurnId = null,
                pendingApproval = null,
                pendingApprovalThreadId = null,
                selectedCollaborationMode = state.defaultCollaborationMode(),
                notice = "已切换为不在项目中，新会话将保存到默认位置",
            )
        }
        _state.value.activeConnection?.id?.let { connectionId ->
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    conversationCache.saveSelection(connectionId, threadId = null, projectPath = null)
                }
            }
        }
    }

    fun selectThread(thread: RemoteThread) {
        if (_state.value.activeConnection == null) return
        if (_state.value.archivedThreads.any { it.id == thread.id }) {
            _state.update { it.copy(notice = "该会话已归档，请从“已归档任务”中恢复后再打开") }
            return
        }
        val client = rpc ?: return
        if (_state.value.selectedThreadId != thread.id) {
            _state.update { it.stashSelectedThreadRuntime() }
        }
        viewModelScope.launch {
            val connectionId = _state.value.activeConnection?.id ?: return@launch
            val projectPath = _state.value.projects
                .firstOrNull { project -> project.threads.any { it.id == thread.id } }
                ?.path
                ?: thread.cwd
            val cached = withContext(Dispatchers.IO) {
                runCatching { conversationCache.load(connectionId, thread.id) }.getOrNull()
            }
            val background = _state.value.backgroundThreads[thread.id]
            val seedTimeline = mergeConversationHistory(
                cached?.timeline.orEmpty(),
                mergeConversationHistory(
                    background?.timeline.orEmpty(),
                    if (_state.value.timelineThreadId == thread.id) _state.value.timeline else emptyList(),
                ),
            )
            _state.update { state ->
                val threads = if (state.threads.any { it.id == thread.id }) {
                    state.threads
                } else {
                    listOf(thread) + state.threads
                }
                val groupedProjects = groupThreadsByProject(threads)
                state.copy(
                    threads = threads,
                    projects = groupedProjects + state.projects.filterNot { project ->
                        groupedProjects.any { it.path == project.path }
                    },
                    selectedProjectPath = projectPath,
                    selectedThreadId = thread.id,
                    backgroundThreads = state.backgroundThreads - thread.id,
                    threadGoal = null,
                    isGoalLoading = true,
                    goalError = null,
                    threadTokenUsage = background?.tokenUsage,
                    timeline = seedTimeline,
                    timelineThreadId = thread.id,
                    olderHistoryCursor = null,
                    hasOlderHistory = false,
                    isOlderHistoryLoading = false,
                    olderHistoryError = null,
                    consumedHistoryCursors = emptySet(),
                    isBusy = true,
                    isTurnRunning = background?.isTurnRunning == true ||
                        thread.status.isRemoteThreadActive(),
                    activeTurnId = background?.activeTurnId,
                    pendingApproval = background?.pendingApproval,
                    pendingApprovalThreadId = background?.pendingApproval?.let { thread.id },
                    reviewThreadId = null,
                )
            }
            val historyItemsView = if (_state.value.isDataSaverActive) "summary" else "full"
            val session = runCatching {
                retryThreadWriterLock(thread.id) {
                    if (_state.value.isDataSaverActive) {
                        client.resumeThread(
                            thread.id,
                            thread.cwd,
                            historyPageSize = _state.value.dataSaverHistoryTurns,
                            itemsView = historyItemsView,
                        )
                    } else {
                        client.resumeThread(thread.id, thread.cwd, itemsView = historyItemsView)
                    }
                }
            }
                .getOrElse { error ->
                    if (error is CancellationException) return@launch
                    _state.update { state ->
                        if (state.selectedThreadId == thread.id) state.copy(isGoalLoading = false) else state
                    }
                    showError(error)
                    return@launch
                }
            _state.update { state ->
                if (state.selectedThreadId != thread.id) return@update state
                val model = state.models.firstOrNull { it.id == session.model }
                val localTimeline = if (state.timelineThreadId == thread.id) {
                    state.timeline
                } else {
                    seedTimeline
                }
                state.copy(
                    timeline = mergeConversationHistory(session.timeline, localTimeline),
                    timelineThreadId = thread.id,
                    olderHistoryCursor = session.olderHistoryCursor,
                    hasOlderHistory = session.olderHistoryCursor != null,
                    isOlderHistoryLoading = false,
                    olderHistoryError = null,
                    consumedHistoryCursors = emptySet(),
                    isBusy = false,
                    isTurnRunning = session.activeTurnId != null,
                    activeTurnId = session.activeTurnId,
                    selectedModel = model?.id ?: state.selectedModel,
                    selectedReasoningEffort = session.reasoningEffort
                        ?.takeIf { effort -> model?.supports(effort) == true }
                        ?: model?.preferredReasoningEffort()
                        ?: state.selectedReasoningEffort,
                    selectedServiceTier = session.serviceTier
                        ?.takeIf { tier -> model?.serviceTiers?.any { it.id == tier } == true }
                        ?: model?.defaultServiceTier,
                    selectedCollaborationMode = session.collaborationMode
                        ?.takeIf { mode -> state.collaborationModes.any { it.mode == mode } }
                        ?: state.defaultCollaborationMode(),
                    selectedPermissionProfile = session.permissionProfile,
                    approvalPolicy = session.approvalPolicy ?: state.approvalPolicy,
                    approvalsReviewer = session.approvalsReviewer ?: state.approvalsReviewer,
                )
            }
            runCatching {
                conversationCache.saveSelection(
                    connectionId = connectionId,
                    threadId = thread.id,
                    projectPath = projectPath,
                )
            }
            lastCachedTimeline = null
            runCatching { persistCurrentConversation() }
            runCatching { client.getThreadGoal(thread.id) }
                .onSuccess { goal ->
                    _state.update { state ->
                        if (state.selectedThreadId == thread.id) {
                            state.copy(
                                threadGoal = goal,
                                isGoalLoading = false,
                                goalError = null,
                            )
                        } else {
                            state
                        }
                    }
                }
                .onFailure { error ->
                    _state.update { state ->
                        if (state.selectedThreadId == thread.id) {
                            if (error.isUnsupportedRpcMethod("thread/goal/get")) {
                                state.copy(
                                    threadGoal = null,
                                    isGoalLoading = false,
                                    goalError = null,
                                )
                            } else {
                                state.copy(
                                    threadGoal = null,
                                    isGoalLoading = false,
                                    goalError = friendlyGoalError(error),
                                )
                            }
                        } else {
                            state
                        }
                    }
                }
        }
    }

    private suspend fun <T> retryThreadWriterLock(
        threadId: String,
        block: suspend () -> T,
    ): T {
        var attempt = 0
        while (true) {
            if (_state.value.selectedThreadId != threadId) {
                throw CancellationException("thread selection changed")
            }
            try {
                val result = block()
                _state.update { state ->
                    if (state.selectedThreadId == threadId &&
                        state.notice?.startsWith(THREAD_LOCK_NOTICE_PREFIX) == true
                    ) {
                        state.copy(notice = null)
                    } else {
                        state
                    }
                }
                return result
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                if (!error.isThreadWriterLockConflict() || attempt >= THREAD_LOCK_RETRY_DELAYS_MS.size) {
                    throw error
                }
                val delayMs = THREAD_LOCK_RETRY_DELAYS_MS[attempt]
                attempt += 1
                _state.update { state ->
                    if (state.selectedThreadId == threadId) {
                        state.copy(
                            notice = "$THREAD_LOCK_NOTICE_PREFIX（$attempt/${THREAD_LOCK_RETRY_DELAYS_MS.size}）",
                        )
                    } else {
                        state
                    }
                }
                delay(delayMs)
            }
        }
    }

    fun loadOlderHistory() {
        val client = rpc ?: return
        val snapshot = _state.value
        val threadId = snapshot.selectedThreadId ?: return
        val cursor = snapshot.olderHistoryCursor ?: return
        if (!snapshot.hasOlderHistory || snapshot.isOlderHistoryLoading || snapshot.isBusy) return
        if (cursor in snapshot.consumedHistoryCursors) {
            _state.update {
                it.copy(
                    olderHistoryCursor = null,
                    hasOlderHistory = false,
                    olderHistoryError = "远端返回了重复的历史游标，已停止继续加载",
                )
            }
            return
        }

        _state.update { state ->
            if (state.selectedThreadId == threadId && state.olderHistoryCursor == cursor) {
                state.copy(isOlderHistoryLoading = true, olderHistoryError = null)
            } else {
                state
            }
        }
        viewModelScope.launch {
            val consumedCursors = snapshot.consumedHistoryCursors + cursor
            val historyItemsView = if (_state.value.isDataSaverActive) "summary" else "full"
            runCatching {
                val page = if (_state.value.isDataSaverActive) {
                    client.loadOlderThreadHistory(
                        threadId,
                        cursor,
                        historyPageSize = _state.value.dataSaverHistoryTurns,
                        itemsView = historyItemsView,
                    )
                } else {
                    client.loadOlderThreadHistory(
                        threadId,
                        cursor,
                        itemsView = historyItemsView,
                    )
                }
                page.let { page ->
                    page.copy(
                        nextCursor = CodexRpcClient.checkedNextHistoryCursor(
                            returnedCursor = page.nextCursor,
                            consumedCursors = consumedCursors,
                        ),
                    )
                }
            }.onSuccess { page ->
                _state.update { state ->
                    if (state.selectedThreadId != threadId || state.olderHistoryCursor != cursor) {
                        return@update state
                    }
                    state.copy(
                        timeline = mergeTimelineHistory(page.timeline, state.timeline),
                        olderHistoryCursor = page.nextCursor,
                        hasOlderHistory = page.nextCursor != null,
                        isOlderHistoryLoading = false,
                        olderHistoryError = null,
                        consumedHistoryCursors = consumedCursors,
                    )
                }
            }.onFailure { error ->
                val repeatedCursor = error.message.orEmpty().contains("nextCursor", ignoreCase = true)
                _state.update { state ->
                    if (state.selectedThreadId != threadId || state.olderHistoryCursor != cursor) {
                        return@update state
                    }
                    state.copy(
                        olderHistoryCursor = if (repeatedCursor) null else state.olderHistoryCursor,
                        hasOlderHistory = if (repeatedCursor) false else state.hasOlderHistory,
                        isOlderHistoryLoading = false,
                        olderHistoryError = friendlyError(error),
                        consumedHistoryCursors = if (repeatedCursor) {
                            consumedCursors
                        } else {
                            state.consumedHistoryCursors
                        },
                    )
                }
            }
        }
    }

    fun sendMessage(
        text: String,
        selectedMentions: List<ComposerMention> = emptyList(),
        attachments: List<ComposerImageAttachment> = emptyList(),
        fileAttachments: List<ComposerFileAttachment> = emptyList(),
        asGoal: Boolean = false,
    ) {
        val prompt = text.trim()
        if (prompt.isEmpty() && attachments.isEmpty() && fileAttachments.isEmpty()) return
        fun restoreDraft(notice: String) {
            val pending = FailedComposerSubmission(
                threadId = _state.value.selectedThreadId,
                text = text,
                mentions = selectedMentions,
                images = attachments,
                files = fileAttachments,
                asGoal = asGoal,
            )
            _state.update {
                it.copy(
                    notice = notice,
                    failedComposerSubmission = pending,
                )
            }
            runCatching { pendingSubmissionStore.saveBlocking(pending) }
        }
        if (_state.value.activeConnection == null) {
            restoreDraft("请先选择并连接远端主机")
            return
        }
        val client = rpc
        if (client == null) {
            val connection = _state.value.activeConnection ?: return
            val snapshot = _state.value
            reconnectRestore = ReconnectRestore(
                connectionId = connection.id,
                thread = snapshot.threads.firstOrNull { it.id == snapshot.selectedThreadId },
                projectPath = snapshot.selectedProjectPath,
                threadId = snapshot.selectedThreadId,
                timeline = if (snapshot.timelineThreadId == snapshot.selectedThreadId) {
                    snapshot.timeline
                } else {
                    emptyList()
                },
                timelineThreadId = snapshot.timelineThreadId,
            )
            restoreDraft("连接已断开，正在自动重连…")
            launchConnect(connection, fromStartup = false) {
                _state.update { it.copy(notice = "已重连，请重新发送消息") }
            }
            return
        }
        val currentState = _state.value
        if (currentState.remoteAccount?.canRunCodex != true) {
            restoreDraft("远端 Codex 尚未登录")
            return
        }
        if (asGoal && prompt.isEmpty()) {
            restoreDraft("目标需要包含文字内容")
            return
        }
        if (asGoal && currentState.isTurnRunning) {
            restoreDraft("当前任务运行期间不能设置 Goal")
            return
        }
        val selectedModel = currentState.selectedModel
        if (selectedModel == null) {
            restoreDraft("远端没有返回可用模型")
            return
        }
        val selectedReasoningEffort = currentState.selectedReasoningEffort
        val selectedServiceTier = currentState.selectedServiceTier
        val approvalPolicy = currentState.approvalPolicy
        val approvalsReviewer = currentState.approvalsReviewer
        val permissionProfile = currentState.selectedPermissionProfile
        val collaborationMode = currentState.collaborationModes
            .firstOrNull { it.mode == currentState.selectedCollaborationMode }
        val cwd = currentState.threads.firstOrNull { it.id == currentState.selectedThreadId }
            ?.cwd
            ?.takeIf { it.isNotBlank() }
            ?: currentState.selectedProjectPath?.takeIf { it.isNotBlank() }
            ?: currentState.projectRoot
        val mentions = resolveComposerMentions(prompt, cwd, selectedMentions, currentState)
        val steeringThreadId = currentState.selectedThreadId.takeIf { currentState.isTurnRunning }
        val steeringTurnId = currentState.activeTurnId.takeIf { currentState.isTurnRunning }
        if (currentState.isTurnRunning &&
            steeringThreadId != null &&
            steeringTurnId == null
        ) {
            val pending = FailedComposerSubmission(
                threadId = steeringThreadId,
                text = text,
                mentions = selectedMentions,
                images = attachments,
                files = fileAttachments,
                asGoal = asGoal,
            )
            runCatching { pendingSubmissionStore.saveBlocking(pending) }
            _state.update {
                it.copy(notice = "正在同步运行中的任务，完成后会自动发送")
            }
            pendingTurnSyncJobs.remove(steeringThreadId)?.cancel()
            pendingTurnSyncJobs[steeringThreadId] = viewModelScope.launch {
                val ready = waitForTurnSync(steeringThreadId)
                pendingTurnSyncJobs.remove(steeringThreadId)
                if (_state.value.selectedThreadId != steeringThreadId || !ready) {
                    _state.update {
                        it.copy(
                            failedComposerSubmission = pending,
                            notice = "任务状态同步超时，内容已保存为草稿",
                        )
                    }
                    return@launch
                }
                sendMessage(text, selectedMentions, attachments, fileAttachments, asGoal)
            }
            return
        }
        if (currentState.isTurnRunning && (steeringThreadId == null || steeringTurnId == null)) {
            restoreDraft("正在恢复运行中的任务，请稍后重试")
            return
        }
        val uploadPlan = fileAttachments.takeIf { it.isNotEmpty() }?.let { files ->
            val remoteBase = currentState.remoteServer?.codexHome
                ?.takeIf(String::isNotBlank)
                ?: cwd
            if (remoteBase.isBlank()) {
                restoreDraft("请先选择项目目录，再上传文件")
                return
            }
            UploadPlan(
                files = files.mapIndexed { index, attachment ->
                    val directory = remoteUploadDirectory(remoteBase, attachment.sha256)
                    UploadFilePlan(
                        attachment = attachment,
                        remoteDirectory = directory,
                        remotePath = "${directory.trimEnd('/', '\\')}/${safeRemoteUploadName(index, attachment.displayName)}",
                    )
                },
            )
        }
        val promptForTurn = uploadPlan?.let {
            promptWithUploadedFiles(prompt, it.files.map { file -> file.attachment to file.remotePath })
        } ?: prompt
        var submissionThreadId = currentState.selectedThreadId
        viewModelScope.launch {
            val localItemId = "local-${UUID.randomUUID()}"
            val userItem = TimelineItem(
                id = localItemId,
                kind = TimelineKind.USER,
                body = promptForTurn,
                isGoal = asGoal,
                images = attachments,
            )
            if (!asGoal && steeringThreadId == null) {
                activeTurnUserItemId = localItemId
                activeTurnStartedAtMs = null
                ConnectionKeepAliveService.setTurnActive(getApplication(), active = true)
            }
            _state.update {
                it.copy(
                    timeline = it.timeline + userItem,
                    isTurnRunning = if (asGoal) it.isTurnRunning else true,
                    isGoalLoading = if (asGoal) true else it.isGoalLoading,
                    goalError = if (asGoal) null else it.goalError,
                    notice = null,
                )
            }
            runCatching {
                if (uploadPlan != null) {
                    _state.update {
                        it.copy(notice = "正在上传 ${uploadPlan.files.size} 个文件…")
                    }
                    val uploadLimitBytes =
                        currentState.customDataSaverSettings.normalized().uploadFileLimitMb * 1024L * 1024L
                    uploadPlan.files.forEach { file ->
                        val remoteName = file.remotePath.substringAfterLast('/').substringAfterLast('\\')
                        val alreadyUploaded = runCatching {
                            client.readRemoteFileMetadata(file.remotePath).isFile
                        }.getOrDefault(false)
                        if (!alreadyUploaded) {
                            client.uploadRemoteFile(
                                localFile = File(file.attachment.localPath),
                                remoteDirectory = file.remoteDirectory,
                                remoteName = remoteName,
                                maxBytes = uploadLimitBytes,
                            )
                        }
                    }
                    _state.update { state ->
                        if (state.activeConnection?.id != currentState.activeConnection?.id) {
                            state
                        } else {
                            state.copy(notice = null)
                        }
                    }
                }
                if (steeringThreadId != null && steeringTurnId != null) {
                    client.steerTurn(
                        threadId = steeringThreadId,
                        expectedTurnId = steeringTurnId,
                        text = promptForTurn,
                        mentions = mentions,
                        attachments = attachments,
                    )
                    return@runCatching
                }
                val threadId = _state.value.selectedThreadId ?: client.startThread(
                    cwd = cwd,
                    model = selectedModel,
                    serviceTier = selectedServiceTier,
                    approvalPolicy = approvalPolicy,
                    approvalsReviewer = approvalsReviewer,
                    permissionProfile = permissionProfile,
                ).let { started ->
                    submissionThreadId = started.id
                    currentState.activeConnection?.id?.let { connectionId ->
                        runCatching {
                            tokenUsageStore.registerThread(
                                connectionId = connectionId,
                                threadId = started.id,
                            )
                        }
                    }
                    _state.update {
                        it.copy(
                            selectedThreadId = started.id,
                            timelineThreadId = started.id,
                            selectedModel = started.model ?: it.selectedModel,
                            selectedReasoningEffort = selectedReasoningEffort
                                ?: started.reasoningEffort
                                ?: it.selectedReasoningEffort,
                            selectedServiceTier = started.serviceTier ?: it.selectedServiceTier,
                        )
                    }
                    started.id
                }
                if (_state.value.selectedThreadId == threadId &&
                    _state.value.threads.none { it.id == threadId }
                ) {
                    val newThread = RemoteThread(
                        id = threadId,
                        title = prompt.take(80).ifBlank { "新会话" },
                        cwd = cwd,
                        updatedAt = System.currentTimeMillis() / 1000,
                        isPinned = false,
                        status = "active",
                    )
                    _state.update { state ->
                        val threads = (listOf(newThread) + state.threads).distinctBy { it.id }
                        state.copy(threads = threads, projects = groupThreadsByProject(threads))
                    }
                }
                if (asGoal) {
                    val goal = client.setThreadGoal(
                        threadId = threadId,
                        objective = promptForTurn,
                        status = ThreadGoalStatus.ACTIVE,
                    )
                    _state.update { state ->
                        if (state.selectedThreadId == threadId) {
                            state.copy(threadGoal = goal, isGoalLoading = false, goalError = null)
                        } else {
                            state
                        }
                    }
                    return@runCatching
                }
                val startedTurnId = client.startTurn(
                    threadId = threadId,
                    text = promptForTurn,
                    cwd = cwd,
                    model = selectedModel,
                    reasoningEffort = selectedReasoningEffort,
                    serviceTier = selectedServiceTier,
                    approvalPolicy = approvalPolicy,
                    approvalsReviewer = approvalsReviewer,
                    permissionProfile = permissionProfile,
                    collaborationMode = collaborationMode,
                    mentions = mentions,
                    attachments = attachments,
                )
                if (startedTurnId != null) {
                    _state.update { state ->
                        if (state.selectedThreadId == threadId) {
                            val timeline = state.timeline.map { item ->
                                if (
                                    item.kind == TimelineKind.USER &&
                                    item.turnId == null &&
                                    (item.id == localItemId || item.id == activeTurnUserItemId)
                                ) {
                                    item.copy(turnId = startedTurnId)
                                } else {
                                    item
                                }
                            }
                            state.copy(
                                timeline = timeline,
                                activeTurnId = startedTurnId,
                                isTurnRunning = true,
                                reviewThreadId = null,
                            )
                        } else {
                            state
                        }
                    }
                }
            }.onSuccess {
                fileAttachments.forEach { attachment ->
                    runCatching { File(attachment.localPath).delete() }
                }
                _state.update { it.copy(failedComposerSubmission = null) }
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching { pendingSubmissionStore.clear() }
                }
                if (steeringThreadId != null) {
                    _state.update { it.copy(notice = "已追加到当前运行中的任务") }
                }
            }.onFailure { error ->
                Log.w("CodexRemote", "Unable to send message", error)
                val missingThread = error.isMissingThreadFailure() &&
                    submissionThreadId != null &&
                    submissionThreadId == _state.value.selectedThreadId
                val failedSubmission = FailedComposerSubmission(
                    threadId = submissionThreadId,
                    text = text,
                    mentions = selectedMentions,
                    images = attachments,
                    files = fileAttachments,
                    asGoal = asGoal,
                )
                val submissionToPersist = if (missingThread) {
                    failedSubmission.copy(threadId = null)
                } else {
                    failedSubmission
                }
                runCatching { pendingSubmissionStore.saveBlocking(submissionToPersist) }
                _state.update {
                    if (missingThread) {
                        val remainingThreads = it.threads.filterNot { thread -> thread.id == submissionThreadId }
                        it.copy(
                            threads = remainingThreads,
                            projects = groupThreadsByProject(remainingThreads),
                            selectedThreadId = null,
                            timelineThreadId = null,
                            threadGoal = null,
                            isGoalLoading = false,
                            goalError = null,
                            threadTokenUsage = null,
                            timeline = emptyList(),
                            olderHistoryCursor = null,
                            hasOlderHistory = false,
                            isOlderHistoryLoading = false,
                            olderHistoryError = null,
                            consumedHistoryCursors = emptySet(),
                            isTurnRunning = false,
                            activeTurnId = null,
                            reviewThreadId = null,
                            pendingApproval = null,
                            pendingApprovalThreadId = null,
                            failedComposerSubmission = submissionToPersist,
                        )
                    } else {
                        it.copy(
                            timeline = it.timeline.filterNot { item -> item.id == localItemId },
                            timelineThreadId = if (it.timeline.size <= 1) null else it.timelineThreadId,
                            isTurnRunning = if (asGoal) it.isTurnRunning else steeringThreadId != null,
                            activeTurnId = if (asGoal || steeringThreadId != null) it.activeTurnId else null,
                            isGoalLoading = if (asGoal) false else it.isGoalLoading,
                            goalError = if (asGoal) friendlyGoalError(error) else it.goalError,
                            failedComposerSubmission = submissionToPersist,
                        )
                    }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    if (missingThread) {
                        val connectionId = currentState.activeConnection?.id
                        val staleThreadId = submissionThreadId
                        if (connectionId != null && staleThreadId != null) {
                            runCatching { conversationCache.delete(connectionId, staleThreadId) }
                            runCatching {
                                conversationCache.saveSelection(
                                    connectionId = connectionId,
                                    threadId = null,
                                    projectPath = _state.value.selectedProjectPath,
                                )
                            }
                        }
                    }
                }
                if (!asGoal && steeringThreadId == null) {
                    ConnectionKeepAliveService.setTurnActive(
                        getApplication(),
                        _state.value.hasActiveThreadRuns,
                    )
                }
                if (missingThread) {
                    _state.update {
                        it.copy(notice = "远端会话已不存在，已切换到新任务；原内容已保留")
                    }
                } else if (error.isConnectionFailure()) {
                    markConnectionLost(error)
                } else if (asGoal) {
                    _state.update {
                        it.copy(notice = "设置目标失败：${friendlyGoalError(error)}")
                    }
                } else {
                    showError(error)
                }
            }
        }
    }

    private fun startSelectedThreadSync() {
        selectedThreadSyncJob?.cancel()
        selectedThreadSyncJob = viewModelScope.launch {
            while (true) {
                delay(SELECTED_THREAD_SYNC_INTERVAL_MS)
                syncSelectedThreadFromRemote()
            }
        }
    }

    private suspend fun syncSelectedThreadFromRemote() {
        val state = _state.value
        if (!appInForeground ||
            state.connectionStatus != ConnectionStatus.CONNECTED ||
            state.isBusy ||
            state.isOlderHistoryLoading
        ) {
            return
        }
        val threadId = state.selectedThreadId ?: return
        if (state.timelineThreadId != threadId) return
        val localThread = state.threads.firstOrNull { it.id == threadId } ?: return
        val client = rpc ?: return
        val remoteThread = runCatching {
            withTimeout(SELECTED_THREAD_SYNC_TIMEOUT_MS) { client.readThread(threadId) }
        }.getOrNull() ?: return
        val remoteActive = remoteThread.status.isRemoteThreadActive()
        if (!remoteActive && remoteThread.updatedAt <= localThread.updatedAt) return
        val itemsView = if (state.isDataSaverActive) "summary" else "full"
        val remoteTail = runCatching {
            withTimeout(SELECTED_THREAD_SYNC_TIMEOUT_MS) {
                client.loadLatestThreadTail(threadId, itemsView = itemsView)
            }
        }.getOrNull() ?: return
        _state.update { current ->
            if (current.selectedThreadId != threadId || current.timelineThreadId != threadId) {
                return@update current
            }
            val threads = current.threads.map { thread ->
                if (thread.id == threadId) remoteThread else thread
            }
            val groupedProjects = groupThreadsByProject(threads)
            current.copy(
                threads = threads,
                projects = groupedProjects + current.projects.filterNot { project ->
                    groupedProjects.any { grouped -> grouped.path == project.path }
                },
                timeline = mergeTimelineTail(current.timeline, remoteTail),
                isTurnRunning = remoteActive,
                activeTurnId = if (remoteActive) current.activeTurnId else null,
                reviewThreadId = if (remoteActive) current.reviewThreadId else null,
            )
        }
    }

    private fun scheduleSelectedThreadRefresh() {
        if (!appInForeground) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastSelectedThreadRefreshAtMs < REMOTE_THREAD_REFRESH_COOLDOWN_MS) return
        selectedThreadRefreshJob?.cancel()
        selectedThreadRefreshJob = viewModelScope.launch {
            delay(REMOTE_THREAD_REFRESH_DEBOUNCE_MS)
            val state = _state.value
            val threadId = state.selectedThreadId ?: return@launch
            if (state.connectionStatus != ConnectionStatus.CONNECTED ||
                state.isBusy ||
                state.isTurnRunning ||
                state.pendingApproval != null
            ) {
                return@launch
            }
            val thread = state.threads.firstOrNull { it.id == threadId } ?: return@launch
            lastSelectedThreadRefreshAtMs = SystemClock.elapsedRealtime()
            selectThread(thread)
        }
    }

    private suspend fun waitForTurnSync(threadId: String): Boolean {
        val deadline = SystemClock.elapsedRealtime() + TURN_SYNC_TIMEOUT_MS
        while (SystemClock.elapsedRealtime() < deadline) {
            val state = _state.value
            if (state.selectedThreadId != threadId) return false
            if (!state.isTurnRunning || state.activeTurnId != null) return true
            delay(150)
        }
        return false
    }

    fun clearFailedComposerSubmission() = _state.update {
        it.copy(failedComposerSubmission = null)
    }

    fun editUserMessage(item: TimelineItem) {
        val client = rpc
        val snapshot = _state.value
        val threadId = snapshot.selectedThreadId
        if (client == null || threadId == null) {
            _state.update { it.copy(notice = "当前未连接，无法编辑已发送消息") }
            return
        }
        if (item.kind != TimelineKind.USER) return
        if (snapshot.isTurnRunning) {
            _state.update { it.copy(notice = "请先停止当前任务，再编辑消息") }
            return
        }
        if (snapshot.timelineThreadId != threadId) {
            _state.update { it.copy(notice = "会话仍在加载，请稍后再编辑消息") }
            return
        }
        val turnId = item.turnId?.takeIf(String::isNotBlank)
        if (turnId == null) {
            _state.update { it.copy(notice = "这条消息缺少轮次信息，暂时无法编辑") }
            return
        }
        val itemIndex = snapshot.timeline.indexOfFirst { it.id == item.id }
        if (itemIndex < 0) return
        val userMessagesInTurn = snapshot.timeline.count { candidate ->
            candidate.kind == TimelineKind.USER && candidate.turnId == turnId
        }
        if (userMessagesInTurn > 1) {
            _state.update { it.copy(notice = "追加消息暂不支持单独编辑") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, notice = "正在恢复到这条消息…") }
            runCatching {
                retryThreadWriterLock(threadId) {
                    client.revertThread(threadId = threadId, beforeTurnId = turnId)
                }
            }.onSuccess {
                _state.update { state ->
                    if (state.selectedThreadId != threadId) return@update state
                    val timeline = state.timeline.takeWhile { current -> current.id != item.id }
                    state.copy(
                        timeline = timeline,
                        timelineThreadId = threadId,
                        isBusy = false,
                        isTurnRunning = false,
                        activeTurnId = null,
                        reviewThreadId = null,
                        pendingApproval = null,
                        pendingApprovalThreadId = null,
                        notice = "已恢复到这条消息，可修改后重新发送；文件变更不会回滚",
                        composerEditRequest = ComposerEditRequest(
                            id = "edit-${UUID.randomUUID()}",
                            threadId = threadId,
                            text = item.body,
                            images = item.images,
                        ),
                    )
                }
                lastCachedTimeline = null
                runCatching { persistCurrentConversation() }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = error.message.orEmpty()
                val unsupported = error.isUnsupportedRpcMethod("thread/revert") ||
                    message.contains("thread/revert only supports paginated", ignoreCase = true) ||
                    message.contains("ephemeral threads do not support thread/revert", ignoreCase = true)
                if (unsupported) {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            notice = "当前 Codex 版本或会话不支持编辑已发送消息，请更新 Codex 后重试",
                        )
                    }
                } else {
                    showError(error)
                }
            }
        }
    }

    fun clearComposerEditRequest() = _state.update { state ->
        if (state.composerEditRequest == null) state else state.copy(composerEditRequest = null)
    }

    fun discardPendingComposerSubmission() {
        _state.update {
            it.copy(
                failedComposerSubmission = null,
                notice = "已丢弃待重试的消息",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { pendingSubmissionStore.clear() }
        }
    }

    fun renameThread(thread: RemoteThread, name: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val client = rpc ?: return
        viewModelScope.launch {
            runCatching { client.renameThread(thread.id, trimmedName) }
                .onSuccess { _state.update { it.withThreadRenamed(thread.id, trimmedName) } }
                .onFailure(::showError)
        }
    }

    fun archiveThread(thread: RemoteThread) {
        val client = rpc ?: return
        if (_state.value.isTurnRunning && _state.value.selectedThreadId == thread.id) {
            _state.update { it.copy(notice = "请先停止当前任务，再归档会话") }
            return
        }
        viewModelScope.launch {
            runCatching { client.archiveThread(thread.id) }
                .onSuccess {
                    _state.update { state ->
                        state.withThreadArchived(thread.id).copy(
                            archivedThreads = (listOf(thread) + state.archivedThreads)
                                .distinctBy { it.id }
                                .sortedByDescending { it.updatedAt },
                        )
                    }
                }
                .onFailure(::showError)
        }
    }

    fun loadArchivedThreads() {
        val client = rpc ?: return
        val firstPageOnly = _state.value.isDataSaverActive && !_state.value.dataSaverLoadAllThreads
        val pageSize = _state.value.dataSaverThreadPageSize
        viewModelScope.launch {
            _state.update { it.copy(isArchivedThreadsLoading = true, archivedThreadsError = null) }
            runCatching {
                client.listArchivedThreads(
                    firstPageOnly = firstPageOnly,
                    pageSize = pageSize,
                )
            }
                .onSuccess { archived ->
                    _state.update { state ->
                        val archivedIds = archived.mapTo(mutableSetOf()) { it.id }
                        val selectedArchivedId = state.selectedThreadId?.takeIf { it in archivedIds }
                        val base = if (selectedArchivedId == null) {
                            state
                        } else {
                            state.withThreadArchived(selectedArchivedId)
                        }
                        val threads = base.threads.withoutArchivedThreads(archived)
                        base.copy(
                            threads = threads,
                            projects = groupThreadsByProject(threads),
                            archivedThreads = archived,
                            isArchivedThreadsLoading = false,
                            archivedThreadsError = null,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isArchivedThreadsLoading = false,
                            archivedThreadsError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun unarchiveThread(thread: RemoteThread) {
        val client = rpc ?: return
        viewModelScope.launch {
            runCatching { client.unarchiveThread(thread.id) }
                .onSuccess { restored ->
                    _state.update { state ->
                        val threads = (listOf(restored) + state.threads).distinctBy { it.id }
                        state.copy(
                            threads = threads,
                            projects = groupThreadsByProject(threads),
                            archivedThreads = state.archivedThreads.filterNot { it.id == restored.id },
                            notice = "任务已恢复",
                        )
                    }
                }
                .onFailure(::showError)
        }
    }

    fun deleteArchivedThread(thread: RemoteThread) {
        val client = rpc ?: return
        viewModelScope.launch {
            runCatching { client.deleteThread(thread.id) }
                .onSuccess {
                    _state.update { state ->
                        state.copy(
                            archivedThreads = state.archivedThreads.filterNot { it.id == thread.id },
                            notice = "任务已永久删除",
                        )
                    }
                }
                .onFailure(::showError)
        }
    }

    fun setThreadPinned(thread: RemoteThread, isPinned: Boolean) {
        val updatedIds = _state.value.pinnedThreadIds.toMutableSet().apply {
            if (isPinned) add(thread.id) else remove(thread.id)
        }
        _state.update { it.copy(pinnedThreadIds = updatedIds) }
        viewModelScope.launch { runCatching { store.savePinnedThreadIds(updatedIds) } }
    }

    fun compactThread() {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId ?: run {
            _state.update { it.copy(notice = "新任务还没有可压缩的上下文") }
            return
        }
        if (_state.value.isTurnRunning) {
            _state.update { it.copy(notice = "任务运行期间不能压缩上下文") }
            return
        }
        viewModelScope.launch {
            runCatching { client.compactThread(threadId) }
                .onSuccess { _state.update { it.copy(notice = "正在压缩任务上下文") } }
                .onFailure(::showError)
        }
    }

    fun forkThread() {
        val client = rpc ?: return
        val snapshot = _state.value
        val threadId = snapshot.selectedThreadId ?: run {
            _state.update { it.copy(notice = "请先打开一个远端任务再继续到新任务") }
            return
        }
        if (snapshot.isTurnRunning) {
            _state.update { it.copy(notice = "请先停止当前任务，再继续到新任务") }
            return
        }
        val cwd = snapshot.threads.firstOrNull { it.id == threadId }?.cwd
            ?.takeIf(String::isNotBlank) ?: snapshot.selectedProjectPath.orEmpty()
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, notice = null) }
            runCatching {
                client.forkThread(
                    threadId = threadId,
                    cwd = cwd,
                    model = snapshot.selectedModel,
                    serviceTier = snapshot.selectedServiceTier,
                    approvalPolicy = snapshot.approvalPolicy,
                    approvalsReviewer = snapshot.approvalsReviewer,
                    permissionProfile = snapshot.selectedPermissionProfile,
                )
            }.onSuccess { forked ->
                _state.update { state ->
                    val threads = (listOf(forked.thread) + state.threads).distinctBy { it.id }
                    val model = state.models.firstOrNull { it.id == forked.session.model }
                    state.copy(
                        threads = threads,
                        projects = groupThreadsByProject(threads),
                        selectedProjectPath = forked.thread.cwd.ifBlank { state.selectedProjectPath.orEmpty() },
                        selectedThreadId = forked.thread.id,
                        timelineThreadId = forked.thread.id,
                        threadGoal = null,
                        isGoalLoading = false,
                        goalError = null,
                        threadTokenUsage = null,
                        timeline = forked.session.timeline,
                        olderHistoryCursor = forked.session.olderHistoryCursor,
                        hasOlderHistory = forked.session.olderHistoryCursor != null,
                        isOlderHistoryLoading = false,
                        olderHistoryError = null,
                        consumedHistoryCursors = emptySet(),
                        selectedModel = model?.id ?: state.selectedModel,
                        selectedReasoningEffort = forked.session.reasoningEffort
                            ?.takeIf { effort -> model?.supports(effort) == true }
                            ?: model?.preferredReasoningEffort()
                            ?: state.selectedReasoningEffort,
                        selectedServiceTier = forked.session.serviceTier
                            ?.takeIf { tier -> model?.serviceTiers?.any { it.id == tier } == true }
                            ?: model?.defaultServiceTier,
                        selectedCollaborationMode = forked.session.collaborationMode
                            ?.takeIf { mode -> state.collaborationModes.any { it.mode == mode } }
                            ?: state.defaultCollaborationMode(),
                        selectedPermissionProfile = forked.session.permissionProfile,
                        approvalPolicy = forked.session.approvalPolicy ?: state.approvalPolicy,
                        approvalsReviewer = forked.session.approvalsReviewer ?: state.approvalsReviewer,
                        isBusy = false,
                        notice = "已继续到新的远端任务",
                    )
                }
                _state.value.activeConnection?.id?.let { connectionId ->
                    viewModelScope.launch(Dispatchers.IO) {
                        runCatching {
                            conversationCache.saveSelection(
                                connectionId = connectionId,
                                threadId = forked.thread.id,
                                projectPath = forked.thread.cwd.ifBlank {
                                    _state.value.selectedProjectPath.orEmpty()
                                },
                            )
                        }
                    }
                }
            }.onFailure(::showError)
        }
    }

    fun startReview(targetKind: ReviewTargetKind, targetValue: String = "") {
        val client = rpc ?: return
        val snapshot = _state.value
        val threadId = snapshot.selectedThreadId ?: run {
            _state.update { it.copy(notice = "请先打开一个远端任务再开始代码审查") }
            return
        }
        if (snapshot.isTurnRunning) {
            _state.update { it.copy(notice = "当前任务仍在运行，暂时不能开始代码审查") }
            return
        }
        if (targetKind != ReviewTargetKind.UNCOMMITTED_CHANGES && targetValue.isBlank()) {
            _state.update { it.copy(notice = "请填写审查目标") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isTurnRunning = true, notice = null) }
            runCatching { client.startReview(threadId, targetKind, targetValue) }
                .onSuccess { review ->
                    _state.update { state ->
                        state.copy(
                            isTurnRunning = true,
                            activeTurnId = review.turnId,
                            reviewThreadId = review.threadId.takeIf { it != state.selectedThreadId },
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isTurnRunning = false, activeTurnId = null, reviewThreadId = null)
                    }
                    showError(error)
                }
        }
    }

    fun runInit() {
        val client = rpc ?: return
        val snapshot = _state.value
        if (snapshot.isTurnRunning) {
            _state.update { it.copy(notice = "当前任务仍在运行，暂时不能执行 /init") }
            return
        }
        val cwd = snapshot.threads.firstOrNull { it.id == snapshot.selectedThreadId }?.cwd
            ?.takeIf(String::isNotBlank)
            ?: snapshot.selectedProjectPath?.takeIf(String::isNotBlank)
            ?: run {
                _state.update { it.copy(notice = "请先选择一个远端项目") }
                return
            }
        viewModelScope.launch {
            val agentsPath = remoteChildPath(cwd, "AGENTS.md")
            runCatching { client.remotePathExists(agentsPath) }
                .onSuccess { exists ->
                    if (exists) {
                        _state.update { it.copy(notice = "AGENTS.md 已存在，已跳过 /init 以避免覆盖") }
                    } else {
                        sendMessage(INIT_PROMPT)
                    }
                }
                .onFailure(::showError)
        }
    }

    fun loadMcpStatus() {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId
        viewModelScope.launch {
            _state.update { it.copy(isMcpStatusLoading = true, mcpStatusError = null) }
            runCatching { client.listMcpServerStatuses(threadId) }
                .onSuccess { servers ->
                    _state.update {
                        it.copy(mcpServers = servers, isMcpStatusLoading = false, mcpStatusError = null)
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            mcpServers = emptyList(),
                            isMcpStatusLoading = false,
                            mcpStatusError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun reloadMcpServers() {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId
        viewModelScope.launch {
            _state.update { it.copy(isMcpStatusLoading = true, mcpStatusError = null) }
            runCatching {
                client.reloadMcpServers()
                client.listMcpServerStatuses(threadId)
            }.onSuccess { servers ->
                _state.update {
                    it.copy(mcpServers = servers, isMcpStatusLoading = false, mcpStatusError = null)
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(isMcpStatusLoading = false, mcpStatusError = friendlyError(error))
                }
            }
        }
    }

    fun startMcpLogin(serverName: String) {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId
        viewModelScope.launch {
            _state.update { it.copy(isMcpLoginStarting = true, mcpStatusError = null) }
            runCatching { client.startMcpOauthLogin(serverName, threadId) }
                .onSuccess { authorizationUrl ->
                    _state.update {
                        it.copy(
                            isMcpLoginStarting = false,
                            mcpAuthorizationUrl = authorizationUrl,
                            notice = "请在浏览器中完成 $serverName 授权",
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isMcpLoginStarting = false, mcpStatusError = friendlyError(error))
                    }
                }
        }
    }

    fun clearMcpAuthorizationUrl() = _state.update { it.copy(mcpAuthorizationUrl = null) }

    fun loadPluginCatalog(forceRefetch: Boolean = true) {
        val client = rpc ?: return
        val cwds = pluginCwds()
        viewModelScope.launch {
            _state.update { it.copy(isPluginCatalogLoading = true, pluginCatalogError = null) }
            runCatching { client.listMarketplacePlugins(cwds, forceRefetch) }
                .onSuccess { catalog ->
                    _state.update {
                        it.copy(
                            marketplacePlugins = catalog,
                            isPluginCatalogLoading = false,
                            pluginCatalogError = null,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isPluginCatalogLoading = false,
                            pluginCatalogError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun installPlugin(plugin: RemotePlugin) {
        val client = rpc ?: return
        val cwds = pluginCwds()
        viewModelScope.launch {
            _state.update { it.copy(isPluginActionRunning = true, pluginCatalogError = null) }
            runCatching {
                client.installPlugin(plugin)
                client.listInstalledPlugins(cwds) to client.listMarketplacePlugins(cwds, true)
            }.onSuccess { (installed, catalog) ->
                _state.update {
                    it.copy(
                        plugins = installed,
                        marketplacePlugins = catalog,
                        isPluginActionRunning = false,
                        notice = "已安装 ${plugin.displayName}",
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isPluginActionRunning = false,
                        pluginCatalogError = friendlyError(error),
                    )
                }
            }
        }
    }

    fun uninstallPlugin(plugin: RemotePlugin) {
        val client = rpc ?: return
        val cwds = pluginCwds()
        viewModelScope.launch {
            _state.update { it.copy(isPluginActionRunning = true, pluginCatalogError = null) }
            runCatching {
                client.uninstallPlugin(plugin.id)
                client.listInstalledPlugins(cwds) to client.listMarketplacePlugins(cwds, true)
            }.onSuccess { (installed, catalog) ->
                _state.update {
                    it.copy(
                        plugins = installed,
                        marketplacePlugins = catalog,
                        isPluginActionRunning = false,
                        notice = "已卸载 ${plugin.displayName}",
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isPluginActionRunning = false,
                        pluginCatalogError = friendlyError(error),
                    )
                }
            }
        }
    }

    fun setSkillEnabled(skill: RemoteSkill, enabled: Boolean) {
        val client = rpc ?: return
        viewModelScope.launch {
            runCatching { client.setSkillEnabled(skill, enabled) }
                .onSuccess { effective ->
                    _state.update { state ->
                        state.copy(
                            skills = state.skills.map { item ->
                                if (item.name == skill.name && item.path == skill.path) {
                                    item.copy(enabled = effective)
                                } else {
                                    item
                                }
                            },
                            notice = "${skill.displayName} 已${if (effective) "启用" else "停用"}",
                        )
                    }
                }
                .onFailure { error ->
                    _state.update { it.copy(notice = friendlyError(error)) }
                }
        }
    }

    private fun pluginCwds(): List<String> = listOfNotNull(
        _state.value.threads.firstOrNull { it.id == _state.value.selectedThreadId }?.cwd,
        _state.value.selectedProjectPath,
        _state.value.projectRoot,
    ).filter(String::isNotBlank).distinct()

    fun readMcpResource(server: String, uri: String) {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isMcpResourceLoading = true,
                    mcpResourceError = null,
                    mcpResourceContent = null,
                )
            }
            runCatching { client.readMcpResource(server, uri, threadId) }
                .onSuccess { content ->
                    _state.update {
                        it.copy(
                            isMcpResourceLoading = false,
                            mcpResourceError = null,
                            mcpResourceContent = content,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMcpResourceLoading = false,
                            mcpResourceError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun callMcpTool(server: String, tool: String, argumentsText: String) {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId
        if (threadId.isNullOrBlank()) {
            _state.update { it.copy(mcpToolError = "请先打开一个会话再调用 MCP 工具") }
            return
        }
        val arguments = runCatching {
            Json.parseToJsonElement(argumentsText.ifBlank { "{}" }).jsonObject
        }.getOrElse { error ->
            _state.update {
                it.copy(mcpToolError = "参数必须是 JSON 对象：${error.message.orEmpty()}")
            }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isMcpToolCalling = true,
                    mcpToolError = null,
                    mcpToolResult = null,
                )
            }
            runCatching { client.callMcpTool(server, tool, arguments, threadId) }
                .onSuccess { result ->
                    _state.update {
                        it.copy(
                            isMcpToolCalling = false,
                            mcpToolError = null,
                            mcpToolResult = result,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isMcpToolCalling = false,
                            mcpToolError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun clearMcpResult() = _state.update {
        it.copy(
            mcpResourceContent = null,
            mcpResourceError = null,
            mcpToolResult = null,
            mcpToolError = null,
        )
    }

    fun startTerminal() {
        val client = rpc ?: return
        val snapshot = _state.value
        if (snapshot.terminal.isRunning) return
        val cwd = snapshot.threads.firstOrNull { it.id == snapshot.selectedThreadId }?.cwd
            ?: snapshot.selectedProjectPath
            ?: snapshot.projectRoot
        if (cwd.isBlank()) {
            _state.update {
                it.copy(terminal = it.terminal.copy(error = "当前没有可用的工作目录"))
            }
            return
        }
        val processId = "terminal-${UUID.randomUUID()}"
        val command = when (snapshot.activeConnection?.platform) {
            RemotePlatform.WINDOWS -> listOf("powershell.exe", "-NoLogo", "-NoProfile")
            else -> listOf("/bin/sh")
        }
        terminalJob?.cancel()
        _state.update {
            it.copy(
                terminal = RemoteTerminalState(
                    processId = processId,
                    cwd = cwd,
                    isRunning = true,
                ),
            )
        }
        terminalJob = viewModelScope.launch {
            runCatching {
                client.runTerminalSession(
                    processId = processId,
                    cwd = cwd,
                    command = command,
                    cols = 100,
                    rows = 30,
                )
            }.onSuccess { result ->
                _state.update { state ->
                    if (state.terminal.processId != processId) {
                        state
                    } else {
                        val finalOutput = buildString {
                            append(result.stdout)
                            append(result.stderr)
                        }
                        state.copy(
                            terminal = state.terminal.copy(
                                output = appendTerminalOutput(state.terminal.output, finalOutput),
                                isRunning = false,
                                exitCode = result.exitCode,
                            ),
                        )
                    }
                }
            }.onFailure { error ->
                _state.update { state ->
                    if (state.terminal.processId != processId) {
                        state
                    } else {
                        state.copy(
                            terminal = state.terminal.copy(
                                isRunning = false,
                                error = friendlyError(error),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun sendTerminalInput(text: String) {
        val client = rpc ?: return
        val processId = _state.value.terminal.processId ?: return
        if (!_state.value.terminal.isRunning) return
        viewModelScope.launch {
            runCatching {
                client.writeTerminalInput(processId, text.toByteArray(Charsets.UTF_8))
            }.onFailure { error ->
                _state.update {
                    it.copy(terminal = it.terminal.copy(error = friendlyError(error)))
                }
            }
        }
    }

    fun resizeTerminal(cols: Int, rows: Int) {
        val client = rpc ?: return
        val snapshot = _state.value
        val processId = snapshot.terminal.processId ?: return
        if (!snapshot.terminal.isRunning) return
        viewModelScope.launch {
            runCatching { client.resizeTerminalSession(processId, cols, rows) }
        }
    }

    fun stopTerminal() {
        val client = rpc ?: return
        val processId = _state.value.terminal.processId ?: return
        terminalJob?.cancel()
        terminalJob = null
        _state.update {
            it.copy(terminal = it.terminal.copy(isRunning = false))
        }
        viewModelScope.launch {
            runCatching { client.terminateTerminalSession(processId) }
        }
    }

    fun clearTerminalOutput() {
        _state.update { it.copy(terminal = it.terminal.copy(output = "")) }
    }

    fun submitFeedback(classification: String, reason: String) {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId
        viewModelScope.launch {
            _state.update { it.copy(isFeedbackSubmitting = true, feedbackError = null) }
            runCatching { client.submitFeedback(classification, reason, threadId) }
                .onSuccess { feedbackId ->
                    _state.update {
                        it.copy(
                            isFeedbackSubmitting = false,
                            feedbackError = null,
                            notice = if (feedbackId.isBlank()) {
                                "反馈已提交"
                            } else {
                                "反馈已提交：$feedbackId"
                            },
                        )
                    }
                }
                .onFailure { error ->
                    val message = friendlyError(error)
                    _state.update {
                        it.copy(isFeedbackSubmitting = false, feedbackError = message, notice = message)
                    }
                }
        }
    }

    fun showGoalRequirement() = _state.update {
        it.copy(notice = "请先发送第一条消息创建远端任务，再使用 /goal 设置 Goal")
    }

    fun setThreadGoal(objective: String) {
        val trimmedObjective = objective.trim()
        if (trimmedObjective.isEmpty()) {
            _state.update { it.copy(goalError = "目标不能为空") }
            return
        }
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId ?: run {
            showGoalRequirement()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isGoalLoading = true, goalError = null) }
            runCatching {
                client.setThreadGoal(
                    threadId = threadId,
                    objective = trimmedObjective,
                    status = ThreadGoalStatus.ACTIVE,
                )
            }.onSuccess { goal ->
                _state.update { state ->
                    if (state.selectedThreadId == threadId) {
                        state.copy(threadGoal = goal, isGoalLoading = false, goalError = null)
                    } else {
                        state
                    }
                }
            }.onFailure { error ->
                updateGoalFailure(threadId, "设置目标失败", error)
            }
        }
    }

    fun setThreadGoalStatus(status: ThreadGoalStatus) {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId ?: run {
            showGoalRequirement()
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isGoalLoading = true, goalError = null) }
            runCatching { client.setThreadGoal(threadId = threadId, status = status) }
                .onSuccess { goal ->
                    _state.update { state ->
                        if (state.selectedThreadId == threadId) {
                            state.copy(threadGoal = goal, isGoalLoading = false, goalError = null)
                        } else {
                            state
                        }
                    }
                }
                .onFailure { error ->
                    updateGoalFailure(threadId, "更新目标失败", error)
                }
        }
    }

    fun clearThreadGoal() {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId ?: return
        viewModelScope.launch {
            _state.update { it.copy(isGoalLoading = true, goalError = null) }
            runCatching { client.clearThreadGoal(threadId) }
                .onSuccess {
                    _state.update { state ->
                        if (state.selectedThreadId == threadId) {
                            state.copy(threadGoal = null, isGoalLoading = false, goalError = null)
                        } else {
                            state
                        }
                    }
                }
                .onFailure { error ->
                    updateGoalFailure(threadId, "清除目标失败", error)
                }
        }
    }

    fun showConnectionStatus() {
        val client = rpc ?: return
        viewModelScope.launch {
            _state.update { it.copy(isStatusLoading = true, statusError = null) }
            runCatching { client.readRateLimits() }
                .onSuccess { limits ->
                    _state.update {
                        it.copy(rateLimits = limits, isStatusLoading = false, statusError = null)
                    }
                }
                .onFailure { error ->
                    _state.update { state ->
                        if (error.isUnsupportedRpcMethod("account/rateLimits/read")) {
                            state.copy(rateLimits = null, isStatusLoading = false, statusError = null)
                        } else {
                            val message = generateSequence(error) { it.cause }
                                .mapNotNull { it.message }
                                .firstOrNull { it.isNotBlank() }
                                .orEmpty()
                            if (message.contains("authentication required", ignoreCase = true) ||
                                message.contains("rate limits", ignoreCase = true) ||
                                message.contains("not logged in", ignoreCase = true)
                            ) {
                                state.copy(
                                    rateLimits = null,
                                    isStatusLoading = false,
                                    statusError = "当前模型通道无官方额度信息（使用自定义网关时属正常现象）。",
                                )
                            } else {
                                state.copy(isStatusLoading = false, statusError = friendlyError(error))
                            }
                        }
                    }
                }
        }
    }

    fun interruptTurn() {
        val client = rpc ?: return
        val threadId = _state.value.selectedThreadId ?: return
        val turnId = _state.value.activeTurnId
        if (turnId == null) {
            _state.update { it.copy(notice = "正在同步当前任务，请稍后再试停止") }
            return
        }
        viewModelScope.launch {
            runCatching { client.interruptTurn(threadId, turnId) }.onFailure(::showError)
        }
    }

    fun respondToApproval(decision: String, answers: Map<String, List<String>> = emptyMap()) {
        val approval = _state.value.pendingApproval ?: return
        val approvalThreadId = _state.value.pendingApprovalThreadId
        val client = rpc ?: return
        viewModelScope.launch {
            runCatching { client.respondToApproval(approval, decision, answers) }
                .onSuccess {
                    if (decision == "acceptForSession" && approvalThreadId != null) {
                        sessionApprovalOverrides.remember(approvalThreadId, approval.kind)
                    }
                    _state.update {
                        it.copy(
                            pendingApproval = null,
                            pendingApprovalThreadId = null,
                        )
                    }
                }
                .onFailure(::showError)
        }
    }

    fun startRemoteLogin() {
        val client = rpc ?: return
        if (_state.value.isLoginStarting || _state.value.remoteDeviceLogin != null) return
        viewModelScope.launch {
            _state.update { it.copy(isLoginStarting = true, notice = null) }
            runCatching { client.startDeviceLogin() }
                .onSuccess { login ->
                    _state.update { it.copy(remoteDeviceLogin = login, isLoginStarting = false) }
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoginStarting = false) }
                    showError(error)
                }
        }
    }

    fun cancelRemoteLogin() {
        val login = _state.value.remoteDeviceLogin ?: return
        val client = rpc ?: return
        _state.update { it.copy(remoteDeviceLogin = null, isLoginStarting = false) }
        viewModelScope.launch {
            runCatching { client.cancelLogin(login.loginId) }.onFailure(::showError)
        }
    }

    fun setModel(modelId: String) = _state.update { state ->
        val model = state.models.firstOrNull { it.id == modelId } ?: return@update state
        state.copy(
            selectedModel = model.id,
            selectedReasoningEffort = model.preferredReasoningEffort(),
            selectedServiceTier = model.defaultServiceTier,
        )
    }

    fun setReasoningEffort(effort: String) = _state.update { state ->
        val model = state.models.firstOrNull { it.id == state.selectedModel }
        if (model?.supports(effort) == true) state.copy(selectedReasoningEffort = effort) else state
    }

    fun setServiceTier(serviceTier: String?) = _state.update { state ->
        val model = state.models.firstOrNull { it.id == state.selectedModel } ?: return@update state
        if (serviceTier == null || model.serviceTiers.any { it.id == serviceTier }) {
            state.copy(selectedServiceTier = serviceTier)
        } else {
            state
        }
    }

    fun setCollaborationMode(mode: String) = _state.update { state ->
        if (state.collaborationModes.any { it.mode == mode }) {
            state.copy(
                selectedCollaborationMode = mode,
                notice = if (mode == "plan") "已切换到计划模式" else null,
            )
        } else {
            state.copy(notice = "远端 Codex 没有提供 $mode 模式")
        }
    }

    fun setPermissionProfile(profileId: String?) = _state.update { state ->
        if (profileId == null || profileId in BUILT_IN_PERMISSION_PROFILES ||
            state.permissionProfiles.any { it.id == profileId && it.allowed }
        ) {
            state.copy(selectedPermissionProfile = profileId)
        } else {
            state
        }
    }

    private fun refreshPermissionProfiles() {
        val client = rpc ?: return
        val connectionId = _state.value.activeConnection?.id
        viewModelScope.launch {
            runCatching { client.listPermissionProfiles(null) }
                .onSuccess { profiles ->
                    _state.update { state ->
                        if (state.activeConnection?.id == connectionId) {
                            state.copy(permissionProfiles = profiles)
                        } else {
                            state
                        }
                    }
                }
        }
    }

    fun setPermissionMode(mode: PermissionMode) = _state.update { state ->
        when (mode) {
            PermissionMode.ASK -> state.copy(
                selectedPermissionProfile = ":workspace",
                approvalPolicy = "on-request",
                approvalsReviewer = "user",
            )
            PermissionMode.AUTO_REVIEW -> state.copy(
                selectedPermissionProfile = ":workspace",
                approvalPolicy = "on-request",
                approvalsReviewer = "auto_review",
            )
            PermissionMode.FULL_ACCESS -> state.copy(
                selectedPermissionProfile = ":danger-full-access",
                approvalPolicy = "never",
                approvalsReviewer = "user",
            )
            PermissionMode.READ_ONLY -> state.copy(
                selectedPermissionProfile = ":read-only",
                approvalPolicy = "on-request",
                approvalsReviewer = "user",
            )
        }
    }
    fun loadRemoteDirectory(path: String) {
        val client = rpc ?: return
        if (path.isBlank()) return
        _state.update {
            it.copy(
                remoteDirectoryPath = path,
                remoteDirectoryEntries = emptyList(),
                isRemoteDirectoryLoading = true,
                remoteDirectoryError = null,
            )
        }
        viewModelScope.launch {
            runCatching { client.readRemoteDirectory(path) }
                .onSuccess { entries ->
                    _state.update { state ->
                        if (state.remoteDirectoryPath != path) return@update state
                        state.copy(
                            remoteDirectoryEntries = entries.sortedWith(
                                compareBy<RemotePathEntry> { !it.isDirectory }
                                    .thenBy { it.name.lowercase() },
                            ),
                            isRemoteDirectoryLoading = false,
                            remoteDirectoryError = null,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update { state ->
                        if (state.remoteDirectoryPath != path) return@update state
                        state.copy(
                            remoteDirectoryEntries = emptyList(),
                            isRemoteDirectoryLoading = false,
                            remoteDirectoryError = friendlyError(error),
                        )
                    }
                }
        }
    }
    fun clearRemoteDirectory() = _state.update {
        it.copy(
            remoteDirectoryPath = null,
            remoteDirectoryEntries = emptyList(),
            isRemoteDirectoryLoading = false,
            remoteDirectoryError = null,
        )
    }

    fun openProjectPicker() {
        val client = rpc ?: return
        val safeStart = _state.value.projectRoot
        _state.update {
            it.copy(
                isProjectPickerOpen = true,
                projectPickerPath = safeStart,
                projectPickerEntries = emptyList(),
                projectPickerError = null,
                isProjectFolderCreating = false,
                projectFolderCreateError = null,
            )
        }
        navigateProjectPicker(safeStart)
    }

    fun navigateProjectPicker(path: String) {
        val client = rpc ?: return
        if (!remotePathWithinRoot(_state.value.projectRoot, path)) {
            _state.update { it.copy(projectPickerError = "只能在根目录内浏览") }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(projectPickerPath = path, isProjectPickerLoading = true, projectPickerError = null)
            }
            runCatching { client.readRemoteDirectory(path) }
                .onSuccess { entries ->
                    _state.update { state ->
                        if (state.projectPickerPath != path) return@update state
                        state.copy(
                            projectPickerEntries = entries.filter { it.isDirectory && !it.name.startsWith(".") }
                                .sortedBy { it.name.lowercase() },
                            isProjectPickerLoading = false,
                            projectPickerError = null,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update { state ->
                        if (state.projectPickerPath != path) return@update state
                        state.copy(
                            projectPickerEntries = emptyList(),
                            isProjectPickerLoading = false,
                            projectPickerError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun chooseProjectDirectory(path: String) {
        val root = _state.value.projectRoot
        if (!remotePathWithinRoot(root, path)) {
            _state.update { it.copy(notice = "只能在根目录内选择目录") }
            return
        }
        _state.update { state ->
            val existing = state.projects.firstOrNull { it.path == path }
            val projects = if (existing != null) {
                state.projects
            } else {
                val name = path.trimEnd('/').substringAfterLast('/').ifBlank { path }
                state.projects + RemoteProject(
                    id = path,
                    name = name,
                    path = path,
                    threads = emptyList(),
                    updatedAt = System.currentTimeMillis() / 1000,
                )
            }
            state.copy(
                isProjectPickerOpen = false,
                projectPickerPath = null,
                projectPickerEntries = emptyList(),
                projectPickerError = null,
                isProjectFolderCreating = false,
                projectFolderCreateError = null,
                projects = projects,
                selectedProjectPath = path,
                selectedThreadId = null,
                timelineThreadId = null,
                timeline = emptyList(),
                threadGoal = null,
                isGoalLoading = false,
                goalError = null,
                threadTokenUsage = null,
                olderHistoryCursor = null,
                hasOlderHistory = false,
                isOlderHistoryLoading = false,
                olderHistoryError = null,
                consumedHistoryCursors = emptySet(),
                showConnections = false,
                notice = "已选择项目目录：" + path.removePrefix(root).trimStart('/').ifBlank { root },
            )
        }
        _state.value.activeConnection?.id?.let { connectionId ->
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    conversationCache.saveSelection(connectionId, threadId = null, projectPath = path)
                }
            }
        }
    }

    fun createProjectFolder(rawName: String) {
        val client = rpc ?: return
        val name = rawName.trim()
        val validationError = projectFolderNameError(name)
        if (validationError != null) {
            _state.update { it.copy(projectFolderCreateError = validationError) }
            return
        }
        val state = _state.value
        val root = state.projectRoot
        val parent = state.projectPickerPath ?: root
        if (!remotePathWithinRoot(root, parent)) {
            _state.update { it.copy(projectFolderCreateError = "只能在根目录内创建项目文件夹") }
            return
        }
        val target = remoteChildPath(parent, name)
        if (!remotePathWithinRoot(root, target)) {
            _state.update { it.copy(projectFolderCreateError = "项目文件夹必须位于根目录内") }
            return
        }
        if (state.projectPickerEntries.any { it.name == name }) {
            _state.update { it.copy(projectFolderCreateError = "同名项目文件夹已存在") }
            return
        }
        _state.update {
            it.copy(
                isProjectFolderCreating = true,
                projectFolderCreateError = null,
            )
        }
        viewModelScope.launch {
            runCatching { client.createRemoteDirectory(target) }
                .onSuccess {
                    _state.update { current ->
                        if (!current.isProjectPickerOpen) return@update current
                        current.copy(
                            isProjectFolderCreating = false,
                            projectFolderCreateError = null,
                        )
                    }
                    if (_state.value.isProjectPickerOpen) navigateProjectPicker(target)
                }
                .onFailure { error ->
                    _state.update { current ->
                        current.copy(
                            isProjectFolderCreating = false,
                            projectFolderCreateError = when (error) {
                                is RemotePathAlreadyExistsException -> "同名项目文件夹已存在"
                                else -> friendlyError(error)
                            },
                        )
                    }
                }
        }
    }

    fun clearProjectFolderCreateError() = _state.update {
        it.copy(projectFolderCreateError = null)
    }

    fun closeProjectPicker() = _state.update {
        it.copy(
            isProjectPickerOpen = false,
            projectPickerPath = null,
            projectPickerEntries = emptyList(),
            projectPickerError = null,
            isProjectPickerLoading = false,
            isProjectFolderCreating = false,
            projectFolderCreateError = null,
        )
    }

    fun openRootPicker() {
        val client = rpc ?: return
        val start = _state.value.projectRoot.trimEnd('/').ifBlank { "/" }
        _state.update {
            it.copy(
                isRootPickerOpen = true,
                rootPickerPath = start,
                rootPickerEntries = emptyList(),
                rootPickerError = null,
            )
        }
        navigateRootPicker(start)
    }

    private fun openOnboardingRootPicker() {
        val client = rpc ?: return
        val start = onboardingRootStartPath(_state.value.projectRoot)
        _state.update {
            it.copy(
                isRootPickerOpen = true,
                rootPickerPath = start,
                rootPickerEntries = emptyList(),
                rootPickerError = null,
                isRootPickerLoading = false,
            )
        }
        navigateRootPicker(start)
    }

    fun navigateRootPicker(path: String) {
        val client = rpc ?: return
        if (!path.startsWith("/")) return
        viewModelScope.launch {
            _state.update {
                it.copy(rootPickerPath = path, isRootPickerLoading = true, rootPickerError = null)
            }
            runCatching { client.readRemoteDirectory(path) }
                .onSuccess { entries ->
                    _state.update { state ->
                        if (state.rootPickerPath != path) return@update state
                        state.copy(
                            rootPickerEntries = entries.filter { it.isDirectory && !it.name.startsWith(".") }
                                .sortedBy { it.name.lowercase() },
                            isRootPickerLoading = false,
                            rootPickerError = null,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update { state ->
                        if (state.rootPickerPath != path) return@update state
                        state.copy(
                            rootPickerEntries = emptyList(),
                            isRootPickerLoading = false,
                            rootPickerError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun chooseRootDirectory(path: String) {
        val normalized = path.trim().trimEnd('/').ifBlank { "/" }
        if (!normalized.startsWith("/")) return
        _state.update { state ->
            val keepProject = state.selectedProjectPath?.takeIf { remotePathWithinRoot(normalized, it) }
            state.copy(
                projectRoot = normalized,
                isRootPickerOpen = false,
                rootPickerPath = null,
                rootPickerEntries = emptyList(),
                rootPickerError = null,
                isRootPickerLoading = false,
                selectedProjectPath = keepProject,
                notice = if (state.showOnboarding) null else "根目录已设为 $normalized",
                onboardingStep = if (state.showOnboarding) {
                    OnboardingStep.COMPLETE
                } else {
                    state.onboardingStep
                },
                onboardingError = null,
            )
        }
        viewModelScope.launch { runCatching { store.saveProjectRoot(normalized) } }
    }

    fun closeRootPicker() = _state.update {
        it.copy(
            isRootPickerOpen = false,
            rootPickerPath = null,
            rootPickerEntries = emptyList(),
            rootPickerError = null,
            isRootPickerLoading = false,
        )
    }

    fun openRemoteSettings() {
        _state.update { it.copy(showRemoteSettings = true) }
        loadRemoteSettings()
    }

    fun closeRemoteSettings() = _state.update {
        it.copy(showRemoteSettings = false, remoteConfigError = null)
    }

    fun loadRemoteSettings() {
        val client = rpc ?: return
        viewModelScope.launch {
            _state.update { it.copy(isRemoteConfigLoading = true, remoteConfigError = null) }
            runCatching {
                client.readRemoteConfig(_state.value.selectedProjectPath ?: _state.value.projectRoot)
            }.onSuccess { snapshot ->
                _state.update {
                    it.copy(
                        remoteConfig = snapshot,
                        isRemoteConfigLoading = false,
                        remoteConfigError = null,
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isRemoteConfigLoading = false,
                        remoteConfigError = friendlyError(error),
                    )
                }
            }
        }
    }

    fun saveRemoteSettings(snapshot: RemoteConfigSnapshot) {
        val client = rpc ?: return
        val baseline = _state.value.remoteConfig ?: return
        val edits = buildList {
            if (snapshot.model != baseline.model) add("model" to JsonPrimitive(snapshot.model))
            if (snapshot.reasoningEffort != baseline.reasoningEffort) {
                add(
                    "model_reasoning_effort" to
                        (snapshot.reasoningEffort?.let(::JsonPrimitive) ?: JsonNull),
                )
            }
            if (snapshot.approvalPolicy != baseline.approvalPolicy) {
                add("approval_policy" to JsonPrimitive(snapshot.approvalPolicy))
            }
            if (snapshot.sandboxMode != baseline.sandboxMode) {
                add("sandbox_mode" to JsonPrimitive(snapshot.sandboxMode))
            }
            if (snapshot.webSearch != baseline.webSearch) {
                add(
                    "web_search" to
                        (snapshot.webSearch?.let(::JsonPrimitive) ?: JsonNull),
                )
            }
            if (snapshot.memories != baseline.memories) {
                add("features.memories" to JsonPrimitive(snapshot.memories))
            }
            if (snapshot.replyLanguage != baseline.replyLanguage) {
                val instructions = mergeHostLanguageInstructions(
                    baseline.hostInstructions,
                    snapshot.replyLanguage,
                )
                add("instructions" to (instructions?.let(::JsonPrimitive) ?: JsonNull))
            }
            snapshot.mcpServers.forEach { (name, enabled) ->
                val original = baseline.mcpServers[name]
                if (original != null && original != enabled && '.' !in name) {
                    add("mcp_servers.$name.enabled" to JsonPrimitive(enabled))
                }
            }
            snapshot.plugins.forEach { (id, enabled) ->
                val original = baseline.plugins[id]
                if (original != null && original != enabled && '.' !in id) {
                    add("plugins.$id.enabled" to JsonPrimitive(enabled))
                }
            }
        }
        if (edits.isEmpty()) {
            _state.update { it.copy(notice = "没有需要保存的修改") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isRemoteConfigSaving = true, remoteConfigError = null) }
            runCatching { client.writeRemoteConfig(edits) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            remoteConfig = snapshot,
                            isRemoteConfigSaving = false,
                            notice = "远端设置已保存（仅影响新会话）",
                        )
                    }
                    loadRemoteSettings()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isRemoteConfigSaving = false,
                            remoteConfigError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun clearNotice() = _state.update { it.copy(notice = null) }

    fun acceptInboundShare(text: String, uris: List<String>) {
        val normalizedUris = uris.filter(String::isNotBlank).distinct()
        if (text.isBlank() && normalizedUris.isEmpty()) return
        _state.update { state ->
            val hasConnection = state.activeConnection != null
            state.copy(
                inboundComposerShare = InboundComposerShare(
                    text = text.trim(),
                    uris = normalizedUris,
                ),
                showConnections = if (hasConnection) false else state.showConnections,
                showSettings = if (hasConnection) false else state.showSettings,
                showRemoteSettings = if (hasConnection) false else state.showRemoteSettings,
                showOnboarding = if (hasConnection) false else state.showOnboarding,
            )
        }
    }

    fun consumeInboundShare(id: String) {
        _state.update { state ->
            if (state.inboundComposerShare?.id == id) {
                state.copy(inboundComposerShare = null)
            } else {
                state
            }
        }
    }

    fun openThreadFromNotification(threadId: String) {
        if (threadId.isBlank()) return
        pendingNotificationThreadId = threadId
        notifier.clearThread(threadId)
        _state.update {
            it.copy(
                showConnections = false,
                showSettings = false,
                showRemoteSettings = false,
                showOnboarding = false,
            )
        }
        tryOpenPendingNotificationThread()
    }

    private fun tryOpenPendingNotificationThread() {
        val threadId = pendingNotificationThreadId ?: return
        if (rpc == null) return
        val thread = _state.value.threads.firstOrNull { it.id == threadId } ?: return
        pendingNotificationThreadId = null
        if (_state.value.selectedThreadId == threadId) return
        selectThread(thread)
    }

    fun requestRemoteAsset(remotePath: String, asImage: Boolean) {
        val normalized = remotePath.trim()
        if (normalized.isBlank()) return
        val client = rpc
        if (client == null) {
            _state.update { it.copy(notice = "SSH 尚未连接，无法取回远端文件") }
            return
        }
        val existing = _state.value.remoteAssets[normalized]
        if (existing?.isLoading == true || existing?.asset != null) return

        val connectionId = _state.value.activeConnection?.id
        _state.update { state ->
            state.copy(
                remoteAssets = state.remoteAssets + (
                    normalized to RemoteAssetState(isLoading = true)
                    ),
            )
        }
        viewModelScope.launch {
            val application = getApplication<Application>()
            val destination = withContext(Dispatchers.IO) { remoteAssetCacheFile(application, normalized) }
            val metadataFile = remoteAssetMetadataFile(destination)
            val cachedMetadata = withContext(Dispatchers.IO) {
                readRemoteAssetMetadata(metadataFile)
            }
            val maxBytes = if (asImage) MAX_REMOTE_IMAGE_BYTES else MAX_REMOTE_FILE_BYTES
            val remoteMetadataResult = runCatching {
                withTimeout(REMOTE_ASSET_METADATA_TIMEOUT_MS) {
                    client.readRemoteFileMetadata(normalized)
                }
            }
            val remoteMetadata = remoteMetadataResult.getOrNull()?.takeIf { it.isFile }
            val metadataReliable = remoteMetadata != null &&
                remoteMetadata.size >= 0L &&
                remoteMetadata.modifiedAtMs > 0L
            val metadataError = remoteMetadataResult.exceptionOrNull()
            val remoteMissing = metadataError?.message.orEmpty().let { message ->
                message.contains("no such file", ignoreCase = true) ||
                    message.contains("does not exist", ignoreCase = true) ||
                    message.contains("cannot find", ignoreCase = true) ||
                    message.contains("not found", ignoreCase = true)
            }
            val cacheDays = _state.value.customDataSaverSettings
                .normalized()
                .metadataCacheDays
                .coerceAtLeast(1)
            val cacheFresh = cachedMetadata?.verifiedAtMs?.let { verifiedAt ->
                System.currentTimeMillis() - verifiedAt <= cacheDays * DAY_MILLIS
            } == true
            val cacheIdentityMatches = cachedMetadata != null &&
                cachedMetadata.connectionId == connectionId.orEmpty() &&
                cachedMetadata.remotePath == normalized
            val cachedFileUsable = destination.isFile &&
                destination.length() > 0L &&
                cacheIdentityMatches
            val metadataMatches = metadataReliable &&
                cachedMetadata?.size == remoteMetadata?.size &&
                cachedMetadata?.modifiedAtMs == remoteMetadata?.modifiedAtMs
            val reusedCache = cachedFileUsable &&
                (metadataMatches || (!metadataReliable && cacheFresh && !remoteMissing))
            val result = if (reusedCache) {
                Result.success(
                    RemoteAsset(
                        remotePath = normalized,
                        localPath = destination.absolutePath,
                        displayName = remoteFileDisplayName(normalized),
                        mimeType = remoteAssetMimeType(normalized),
                    ),
                )
            } else {
                runCatching {
                    withTimeout(REMOTE_ASSET_TIMEOUT_MS) {
                        client.downloadRemoteFile(normalized, destination, maxBytes)
                    }
                    RemoteAsset(
                        remotePath = normalized,
                        localPath = destination.absolutePath,
                        displayName = remoteFileDisplayName(normalized),
                        mimeType = remoteAssetMimeType(normalized),
                    )
                }
            }
            if (result.isSuccess && (!reusedCache || metadataReliable)) {
                runCatching {
                    writeRemoteAssetMetadata(
                        metadataFile = metadataFile,
                        metadata = RemoteAssetCacheMetadata(
                            connectionId = connectionId.orEmpty(),
                            remotePath = normalized,
                            size = remoteMetadata?.size ?: destination.length(),
                            modifiedAtMs = remoteMetadata?.modifiedAtMs
                                ?: cachedMetadata?.modifiedAtMs
                                ?: 0L,
                            verifiedAtMs = System.currentTimeMillis(),
                        ),
                    )
                }
            }
            _state.update { state ->
                if (connectionId != null && state.activeConnection?.id != connectionId) return@update state
                val next = state.remoteAssets.toMutableMap()
                result.fold(
                    onSuccess = { asset ->
                        next[normalized] = RemoteAssetState(asset = asset)
                    },
                    onFailure = { error ->
                        if (!cachedFileUsable) {
                            runCatching { destination.delete() }
                            runCatching { metadataFile.delete() }
                        }
                        Log.w("CodexRemote", "Unable to fetch remote asset $normalized", error)
                        next[normalized] = RemoteAssetState(error = friendlyRemoteAssetError(error))
                    },
                )
                state.copy(remoteAssets = next)
            }
        }
    }

    private fun observeEvents(client: CodexRpcClient) {
        eventJob?.cancel()
        eventJob = viewModelScope.launch {
            client.events.collect { event ->
                when (event) {
                    is AppServerEvent.ItemUpsert -> {
                        if (!handleBackgroundItemUpsert(event.threadId, event.item)) {
                            upsertItem(event.threadId, event.item)
                        }
                    }
                    is AppServerEvent.AgentDelta -> {
                        if (!appendBackgroundDelta(event.threadId, event.itemId, event.delta, TimelineKind.AGENT)) {
                            appendDelta(event.threadId, event.itemId, event.delta, TimelineKind.AGENT)
                        }
                    }
                    is AppServerEvent.PlanDelta -> {
                        if (!appendBackgroundDelta(event.threadId, event.itemId, event.delta, TimelineKind.PLAN)) {
                            appendDelta(event.threadId, event.itemId, event.delta, TimelineKind.PLAN)
                        }
                    }
                    is AppServerEvent.ReasoningDelta -> {
                        if (!appendBackgroundDelta(event.threadId, event.itemId, event.delta, TimelineKind.REASONING)) {
                            appendDelta(event.threadId, event.itemId, event.delta, TimelineKind.REASONING)
                        }
                    }
                    is AppServerEvent.OutputDelta -> {
                        if (!appendBackgroundDelta(event.threadId, event.itemId, event.delta, TimelineKind.COMMAND)) {
                            appendDelta(event.threadId, event.itemId, event.delta, TimelineKind.COMMAND)
                        }
                    }
                    is AppServerEvent.TurnRunning -> {
                        if (handleBackgroundTurnRunning(event)) return@collect
                        if (!_state.value.acceptsThreadEvent(event.threadId)) return@collect
                        val wasRunning = _state.value.isTurnRunning
                        ConnectionKeepAliveService.setTurnActive(
                            getApplication(),
                            event.running ||
                                _state.value.backgroundThreads.values.any(BackgroundThreadState::isTurnRunning),
                        )
                        if (event.running) {
                            if (activeTurnStartedAtMs == null) {
                                activeTurnStartedAtMs = SystemClock.elapsedRealtime()
                            }
                            if (activeTurnUserItemId == null) {
                                activeTurnUserItemId = _state.value.timeline
                                    .lastOrNull { it.kind == TimelineKind.USER }
                                    ?.id
                            }
                        }
                        val durationMs = if (!event.running) {
                            activeTurnStartedAtMs?.let {
                                (SystemClock.elapsedRealtime() - it).coerceAtLeast(0)
                            }
                        } else {
                            null
                        }
                        val completedUserItemId = activeTurnUserItemId
                        _state.update { state ->
                            val timeline = if (event.running) {
                                if (event.turnId != null && activeTurnUserItemId != null) {
                                    state.timeline.map { item ->
                                        if (item.id == activeTurnUserItemId && item.turnId == null) {
                                            item.copy(turnId = event.turnId)
                                        } else {
                                            item
                                        }
                                    }
                                } else {
                                    state.timeline
                                }
                            } else {
                                state.timeline
                                    .map { item ->
                                        if (durationMs != null && item.id == completedUserItemId) {
                                            item.copy(durationMs = durationMs)
                                        } else {
                                            item
                                        }
                                    }
                                    .withRunningItemsCompleted()
                            }
                            state.copy(
                                isTurnRunning = event.running,
                                activeTurnId = if (event.running) event.turnId else null,
                                reviewThreadId = if (event.running) state.reviewThreadId else null,
                                pendingApproval = if (
                                    !event.running && state.pendingApprovalThreadId == event.threadId
                                ) {
                                    null
                                } else {
                                    state.pendingApproval
                                },
                                pendingApprovalThreadId = if (
                                    !event.running && state.pendingApprovalThreadId == event.threadId
                                ) {
                                    null
                                } else {
                                    state.pendingApprovalThreadId
                                },
                                timeline = timeline,
                            )
                        }
                        if (!event.running) {
                            activeTurnStartedAtMs = null
                            activeTurnUserItemId = null
                            val state = _state.value
                            if (wasRunning && !appInForeground && state.notificationsEnabled) {
                                val threadTitle = state.threads
                                    .firstOrNull { it.id == event.threadId }
                                    ?.title
                                    ?: state.timeline
                                        .lastOrNull { it.kind == TimelineKind.USER }
                                        ?.body
                                        ?.lineSequence()
                                        ?.firstOrNull()
                                        .orEmpty()
                                val summary = state.timeline
                                    .lastOrNull { it.kind == TimelineKind.AGENT }
                                    ?.body
                                    .orEmpty()
                                val notificationThreadId = event.threadId
                                    ?.takeIf { id -> state.threads.any { it.id == id } }
                                    ?: state.selectedThreadId
                                notificationThreadId?.let { threadId ->
                                    notifier.notifyTurnComplete(
                                        threadId = threadId,
                                        threadTitle = state.threads
                                            .firstOrNull { it.id == threadId }
                                            ?.title
                                            ?: threadTitle.orEmpty(),
                                        summary = summary,
                                        language = state.appLanguage,
                                    )
                                }
                            }
                            refreshThreads()
                            viewModelScope.launch(Dispatchers.IO) {
                                runCatching { persistCurrentConversation() }
                            }
                        }
                    }
                    is AppServerEvent.Approval -> {
                        val accepted = _state.value.acceptsThreadEvent(event.threadId)
                        if (!accepted && handleBackgroundApproval(event, client)) return@collect
                        if (accepted) {
                            if (sessionApprovalOverrides.shouldAutoApprove(event.threadId, event.request.kind)) {
                                viewModelScope.launch {
                                    runCatching {
                                        client.respondToApproval(event.request, decision = "accept")
                                    }.onFailure { error ->
                                        _state.update { state ->
                                            state.copy(
                                                pendingApproval = event.request,
                                                pendingApprovalThreadId = event.threadId,
                                                notice = friendlyError(error),
                                            )
                                        }
                                    }
                                }
                            } else {
                                _state.update { state ->
                                    state.copy(
                                        pendingApproval = event.request,
                                        pendingApprovalThreadId = event.threadId,
                                    )
                                }
                                val state = _state.value
                                if (!appInForeground && state.notificationsEnabled) {
                                    val threadTitle = state.threads
                                        .firstOrNull { it.id == event.threadId }
                                        ?.title
                                        .orEmpty()
                                    event.threadId?.let { threadId ->
                                        notifier.notifyApprovalRequired(
                                            threadId = threadId,
                                            threadTitle = threadTitle,
                                            detail = listOf(event.request.title, event.request.detail)
                                                .filterNotNull()
                                                .filter(String::isNotBlank)
                                                .joinToString("\n"),
                                            language = state.appLanguage,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    AppServerEvent.AccountChanged -> refreshRemoteAccount()
                    AppServerEvent.ThreadsChanged -> {
                        refreshThreads()
                        scheduleSelectedThreadRefresh()
                    }
                    AppServerEvent.SkillsChanged -> {
                        if (_state.value.composerCatalogCwd != null) {
                            refreshComposerCatalog(forceReload = true)
                        }
                    }
                    is AppServerEvent.GoalUpdated -> _state.update { state ->
                        if (state.selectedThreadId == event.threadId) {
                            state.copy(threadGoal = event.goal, isGoalLoading = false, goalError = null)
                        } else {
                            state
                        }
                    }
                    is AppServerEvent.GoalCleared -> {
                        _state.update { state ->
                            if (state.selectedThreadId == event.threadId) {
                                state.copy(threadGoal = null, isGoalLoading = false, goalError = null)
                            } else {
                                state
                            }
                        }
                    }
                    is AppServerEvent.TokenUsageUpdated -> {
                        val connectionId = _state.value.activeConnection?.id
                        val todayUsage = connectionId?.let { id ->
                            runCatching {
                                tokenUsageStore.record(
                                    connectionId = id,
                                    threadId = event.threadId,
                                    usage = event.usage,
                                )
                            }.getOrNull()
                        }
                        _state.update { state ->
                            state.copy(
                                threadTokenUsage = if (state.selectedThreadId == event.threadId) {
                                    event.usage
                                } else {
                                    state.threadTokenUsage
                                },
                                backgroundThreads = state.backgroundThreads[event.threadId]?.let { background ->
                                    state.backgroundThreads + (
                                        event.threadId to background.copy(
                                            tokenUsage = event.usage,
                                            updatedAtMs = System.currentTimeMillis(),
                                        )
                                        )
                                } ?: state.backgroundThreads,
                                todayTokenUsage = todayUsage ?: state.todayTokenUsage,
                            )
                        }
                    }
                    is AppServerEvent.RateLimitsUpdated -> _state.update {
                        it.copy(rateLimits = event.rateLimits, isStatusLoading = false, statusError = null)
                    }
                    is AppServerEvent.ContextCompacted -> {
                        if (_state.value.selectedThreadId == event.threadId) {
                            _state.update { state ->
                                val marker = TimelineItem(
                                    id = "compaction-${UUID.randomUUID()}",
                                    kind = TimelineKind.COMPACTION,
                                    title = "上下文已压缩",
                                )
                                state.copy(timeline = state.timeline + marker, notice = "任务上下文已压缩")
                            }
                        } else {
                            handleBackgroundContextCompacted(event.threadId)
                        }
                    }
                    is AppServerEvent.McpLoginCompleted -> {
                        _state.update {
                            it.copy(
                                isMcpLoginStarting = false,
                                notice = if (event.success) {
                                    "${event.name} 授权完成"
                                } else {
                                    event.error ?: "${event.name} 授权未完成"
                                },
                            )
                        }
                        if (event.success) reloadMcpServers()
                    }
                    is AppServerEvent.TerminalOutput -> _state.update { state ->
                        if (state.terminal.processId != event.processId) {
                            state
                        } else {
                            state.copy(
                                terminal = state.terminal.copy(
                                    output = appendTerminalOutput(state.terminal.output, event.text),
                                ),
                            )
                        }
                    }
                    is AppServerEvent.ThreadSettingsUpdated -> _state.update { state ->
                        if (state.selectedThreadId != event.threadId) return@update state
                        val model = state.models.firstOrNull { it.id == event.settings.model }
                        state.copy(
                            selectedModel = model?.id ?: state.selectedModel,
                            selectedReasoningEffort = event.settings.reasoningEffort
                                ?.takeIf { effort -> model?.supports(effort) == true }
                                ?: state.selectedReasoningEffort,
                            selectedServiceTier = event.settings.serviceTier,
                            selectedCollaborationMode = event.settings.collaborationMode
                                ?.takeIf { mode -> state.collaborationModes.any { it.mode == mode } }
                                ?: state.selectedCollaborationMode,
                            selectedPermissionProfile = event.settings.permissionProfile,
                            approvalPolicy = event.settings.approvalPolicy ?: state.approvalPolicy,
                            approvalsReviewer = event.settings.approvalsReviewer ?: state.approvalsReviewer,
                        )
                    }
                    is AppServerEvent.LoginCompleted -> {
                        if (event.success) {
                            _state.update { it.copy(remoteDeviceLogin = null, isLoginStarting = false) }
                            refreshRemoteAccount()
                        } else {
                            _state.update {
                                it.copy(
                                    remoteDeviceLogin = null,
                                    isLoginStarting = false,
                                    notice = event.error?.let(::localizedErrorMessage) ?: "远端 Codex 登录失败",
                                )
                            }
                        }
                    }
                    is AppServerEvent.Failure -> {
                        if (event.fatal) {
                            client.close()
                            if (rpc === client) rpc = null
                            ConnectionKeepAliveService.setTurnActive(getApplication(), active = false)
                            ConnectionKeepAliveService.stop(getApplication())
                            _state.update { state ->
                                state.copy(
                                    connectionStatus = ConnectionStatus.ERROR,
                                    connectionMessage = localizedErrorMessage(event.message),
                                    notice = localizedErrorMessage(event.message),
                                    pendingApproval = null,
                                    pendingApprovalThreadId = null,
                                    isTurnRunning = false,
                                    activeTurnId = null,
                                    reviewThreadId = null,
                                    timeline = state.timeline.withRunningItemsCompleted(),
                                    isBusy = false,
                                    isComposerCatalogLoading = false,
                                    isRestoringLastConnection = false,
                                    startupFailure = false,
                                )
                            }
                            viewModelScope.launch(Dispatchers.IO) {
                                runCatching { persistCurrentConversation() }
                            }
                        } else {
                            if (handleBackgroundFailure(event)) return@collect
                            _state.update { state ->
                                when {
                                    event.threadId == null -> state.copy(notice = localizedErrorMessage(event.message))
                                    state.acceptsThreadEvent(event.threadId) -> state.copy(
                                        notice = localizedErrorMessage(event.message),
                                        isTurnRunning = false,
                                        activeTurnId = null,
                                        reviewThreadId = null,
                                        pendingApproval = null,
                                        pendingApprovalThreadId = null,
                                        timeline = state.timeline.withRunningItemsCompleted(),
                                    )
                                    else -> state
                                }
                            }
                        }
                    }
                    is AppServerEvent.Warning -> _state.update {
                        it.copy(notice = localizedErrorMessage(event.message))
                    }
                    is AppServerEvent.Diagnostic -> {
                        if (event.message.contains("not found", ignoreCase = true) ||
                            event.message.contains("not recognized", ignoreCase = true)
                        ) {
                            _state.update { it.copy(notice = localizedErrorMessage(event.message)) }
                        }
                    }
                }
            }
        }
    }

    private fun refreshRemoteAccount() {
        val client = rpc ?: return
        viewModelScope.launch {
            runCatching {
                val account = client.readAccount()
                val models = client.listModels()
                account to models
            }.onSuccess { (account, models) ->
                _state.value.activeConnection?.id?.let { connectionId ->
                    accountModelsCache = AccountModelsCache(
                        connectionId = connectionId,
                        account = account,
                        models = models,
                        cachedAtMs = SystemClock.elapsedRealtime(),
                    )
                }
                _state.update { state ->
                    val selected = models.firstOrNull { it.id == state.selectedModel }
                        ?: models.firstOrNull { it.isDefault }
                        ?: models.firstOrNull()
                    val effort = state.selectedReasoningEffort
                        ?.takeIf { selected?.supports(it) == true }
                        ?: selected?.preferredReasoningEffort()
                    val serviceTier = state.selectedServiceTier
                        ?.takeIf { tier -> selected?.serviceTiers?.any { it.id == tier } == true }
                        ?: selected?.defaultServiceTier
                    state.copy(
                        remoteAccount = account,
                        models = models,
                        selectedModel = selected?.id,
                        selectedReasoningEffort = effort,
                        selectedServiceTier = serviceTier,
                    )
                }
            }.onFailure(::showError)
        }
    }

    private fun updateGoalFailure(
        threadId: String,
        action: String,
        error: Throwable,
        loading: Boolean = false,
    ) {
        val message = friendlyGoalError(error)
        _state.update { state ->
            if (state.selectedThreadId == threadId) {
                state.copy(
                    isGoalLoading = loading,
                    goalError = message,
                    notice = "$action: $message",
                )
            } else {
                state
            }
        }
    }

    private fun friendlyGoalError(error: Throwable): String {
        val message = generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .firstOrNull { it.isNotBlank() }
            ?: error::class.java.simpleName
        return when {
            message.contains("goals feature is disabled", ignoreCase = true) ->
                "远端 Codex 未启用 Goals；请在远端 config.toml 的 [features] 下设置 goals = true 后重连"
            message.contains("ephemeral thread does not support goals", ignoreCase = true) ->
                "该任务尚未持久化，发送第一条消息后才能设置 Goal"
            error.isUnsupportedRpcMethod("thread/goal/get") ||
                error.isUnsupportedRpcMethod("thread/goal/set") ||
                error.isUnsupportedRpcMethod("thread/goal/clear") ->
                "远端 Codex 版本不支持 Goal，请先更新远端 Codex"
            message.contains("method not found", ignoreCase = true) ||
                message.contains("unknown method", ignoreCase = true) ->
                "远端 Codex 版本不支持 Goal，请先更新远端 Codex"
            else -> friendlyError(error)
        }
    }

    private fun handleBackgroundItemUpsert(threadId: String?, item: TimelineItem): Boolean {
        if (threadId == null) return false
        var handled = false
        _state.update { state ->
            if (state.selectedThreadId == threadId) return@update state
            val background = state.backgroundThreads[threadId] ?: return@update state
            handled = true
            val timeline = background.timeline
            val index = timeline.indexOfFirst { it.id == item.id }
            val localUserIndex = if (item.kind == TimelineKind.USER) {
                timeline.indexOfLast {
                    it.id.startsWith("local-") &&
                        it.kind == TimelineKind.USER &&
                        it.body == item.body
                }
            } else {
                -1
            }
            val nextTimeline = when {
                index >= 0 -> timeline.toMutableList().also { it[index] = item }
                localUserIndex >= 0 -> timeline.toMutableList().also { it[localUserIndex] = item }
                else -> timeline + item
            }.takeLast(MAX_BACKGROUND_TIMELINE_ITEMS)
            state.copy(
                backgroundThreads = state.backgroundThreads + (
                    threadId to background.copy(
                        timeline = nextTimeline,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    ),
            )
        }
        return handled
    }

    private fun appendBackgroundDelta(
        threadId: String?,
        itemId: String,
        delta: String,
        kind: TimelineKind,
    ): Boolean {
        if (threadId == null) return false
        var handled = false
        _state.update { state ->
            if (state.selectedThreadId == threadId) return@update state
            val background = state.backgroundThreads[threadId] ?: return@update state
            handled = true
            val index = background.timeline.indexOfFirst { it.id == itemId }
            val timeline = if (index < 0) {
                background.timeline + TimelineItem(
                    id = itemId,
                    kind = kind,
                    body = delta,
                    status = "inProgress",
                )
            } else {
                background.timeline.toMutableList().also { items ->
                    val item = items[index]
                    items[index] = item.copy(body = item.body + delta)
                }
            }.takeLast(MAX_BACKGROUND_TIMELINE_ITEMS)
            state.copy(
                backgroundThreads = state.backgroundThreads + (
                    threadId to background.copy(
                        timeline = timeline,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    ),
            )
        }
        return handled
    }

    private fun handleBackgroundTurnRunning(event: AppServerEvent.TurnRunning): Boolean {
        val threadId = event.threadId ?: return false
        var handled = false
        var wasRunning = false
        _state.update { state ->
            if (state.selectedThreadId == threadId) return@update state
            val background = state.backgroundThreads[threadId] ?: return@update state
            handled = true
            wasRunning = background.isTurnRunning
            val updated = background.copy(
                isTurnRunning = event.running,
                activeTurnId = if (event.running) event.turnId ?: background.activeTurnId else null,
                pendingApproval = if (event.running) background.pendingApproval else null,
                phase = if (event.running) {
                    ThreadActivityPhase.RUNNING
                } else {
                    ThreadActivityPhase.COMPLETED
                },
                unread = !event.running,
                error = null,
                timeline = if (event.running) {
                    background.timeline
                } else {
                    background.timeline.withRunningItemsCompleted()
                },
                updatedAtMs = System.currentTimeMillis(),
            )
            state.copy(backgroundThreads = state.backgroundThreads + (threadId to updated))
        }
        if (!handled) return false
        ConnectionKeepAliveService.setTurnActive(
            getApplication(),
            _state.value.hasActiveThreadRuns,
        )
        if (!event.running && wasRunning) {
            val state = _state.value
            if (state.notificationsEnabled) {
                val background = state.backgroundThreads[threadId]
                notifier.notifyTurnComplete(
                    threadId = threadId,
                    threadTitle = state.threads.firstOrNull { it.id == threadId }?.title.orEmpty(),
                    summary = background?.timeline
                        ?.lastOrNull { it.kind == TimelineKind.AGENT }
                        ?.body
                        .orEmpty(),
                    language = state.appLanguage,
                )
            }
            refreshThreads()
            persistBackgroundConversation(threadId)
        }
        return true
    }

    private fun handleBackgroundApproval(
        event: AppServerEvent.Approval,
        client: CodexRpcClient,
    ): Boolean {
        val threadId = event.threadId ?: return false
        if (_state.value.backgroundThreads[threadId] == null) return false
        if (sessionApprovalOverrides.shouldAutoApprove(threadId, event.request.kind)) {
            viewModelScope.launch {
                runCatching { client.respondToApproval(event.request, decision = "accept") }
                    .onFailure { error ->
                        _state.update { it.copy(notice = friendlyError(error)) }
                    }
            }
            return true
        }
        _state.update { state ->
            val background = state.backgroundThreads[threadId] ?: return@update state
            state.copy(
                backgroundThreads = state.backgroundThreads + (
                    threadId to background.copy(
                        pendingApproval = event.request,
                        phase = ThreadActivityPhase.APPROVAL,
                        unread = true,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    ),
            )
        }
        val state = _state.value
        if (state.notificationsEnabled) {
            notifier.notifyApprovalRequired(
                threadId = threadId,
                threadTitle = state.threads.firstOrNull { it.id == threadId }?.title.orEmpty(),
                detail = listOf(event.request.title, event.request.detail)
                    .filter(String::isNotBlank)
                    .joinToString("\n"),
                language = state.appLanguage,
            )
        }
        return true
    }

    private fun handleBackgroundFailure(event: AppServerEvent.Failure): Boolean {
        val threadId = event.threadId ?: return false
        var handled = false
        _state.update { state ->
            if (state.selectedThreadId == threadId) return@update state
            val background = state.backgroundThreads[threadId] ?: return@update state
            handled = true
            state.copy(
                backgroundThreads = state.backgroundThreads + (
                    threadId to background.copy(
                        isTurnRunning = false,
                        activeTurnId = null,
                        pendingApproval = null,
                        phase = ThreadActivityPhase.FAILED,
                        unread = true,
                        error = localizedErrorMessage(event.message),
                        timeline = background.timeline.withRunningItemsCompleted(),
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    ),
            )
        }
        if (!handled) return false
        ConnectionKeepAliveService.setTurnActive(
            getApplication(),
            _state.value.hasActiveThreadRuns,
        )
        val state = _state.value
        if (state.notificationsEnabled) {
            notifier.notifyTurnComplete(
                threadId = threadId,
                threadTitle = state.threads.firstOrNull { it.id == threadId }?.title.orEmpty(),
                summary = localizedErrorMessage(event.message),
                language = state.appLanguage,
            )
        }
        persistBackgroundConversation(threadId)
        return true
    }

    private fun handleBackgroundContextCompacted(threadId: String): Boolean {
        var handled = false
        _state.update { state ->
            if (state.selectedThreadId == threadId) return@update state
            val background = state.backgroundThreads[threadId] ?: return@update state
            handled = true
            val marker = TimelineItem(
                id = "background-compaction-${UUID.randomUUID()}",
                kind = TimelineKind.COMPACTION,
                title = "上下文已压缩",
            )
            state.copy(
                backgroundThreads = state.backgroundThreads + (
                    threadId to background.copy(
                        timeline = (background.timeline + marker).takeLast(MAX_BACKGROUND_TIMELINE_ITEMS),
                        updatedAtMs = System.currentTimeMillis(),
                    )
                    ),
            )
        }
        return handled
    }

    private fun persistBackgroundConversation(threadId: String) {
        val state = _state.value
        val connectionId = state.activeConnection?.id ?: return
        val background = state.backgroundThreads[threadId] ?: return
        val snapshot = state.copy(
            selectedThreadId = threadId,
            timelineThreadId = threadId,
            timeline = background.timeline,
            threadTokenUsage = background.tokenUsage,
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { saveConversationSnapshot(snapshot, connectionId, threadId) }
        }
    }

    private fun upsertItem(threadId: String?, item: TimelineItem) = _state.update { state ->
        if (!state.acceptsThreadEvent(threadId)) return@update state
        val incoming = if (item.turnId == null && state.isTurnRunning && !state.activeTurnId.isNullOrBlank()) {
            item.copy(turnId = state.activeTurnId)
        } else {
            item
        }
        val index = state.timeline.indexOfFirst { it.id == incoming.id }
        val localUserIndex = if (incoming.kind == TimelineKind.USER) {
            state.timeline.indexOfLast { it.id.startsWith("local-") && it.kind == TimelineKind.USER && it.body == incoming.body }
        } else -1
        val previous = when {
            index >= 0 -> state.timeline[index]
            localUserIndex >= 0 -> state.timeline[localUserIndex]
            else -> null
        }
        val merged = if (incoming.kind == TimelineKind.USER && previous != null) {
            var next = incoming
            if (next.turnId == null && previous.turnId != null) {
                next = next.copy(turnId = previous.turnId)
            }
            if (previous.durationMs != null) {
                next = next.copy(durationMs = previous.durationMs)
            }
            if (next.images.isEmpty() && previous.images.isNotEmpty()) {
                next = next.copy(images = previous.images)
            }
            next
        } else {
            incoming
        }
        if (incoming.kind == TimelineKind.USER && previous != null && activeTurnUserItemId == previous.id) {
            activeTurnUserItemId = merged.id
        }
        if (index < 0 && localUserIndex >= 0) {
            state.copy(timeline = state.timeline.toMutableList().also { it[localUserIndex] = merged })
        } else if (index < 0) state.copy(timeline = state.timeline + merged)
        else state.copy(timeline = state.timeline.toMutableList().also { it[index] = merged })
    }

    private fun appendDelta(threadId: String?, id: String, delta: String, kind: TimelineKind) = _state.update { state ->
        if (!state.acceptsThreadEvent(threadId)) return@update state
        val index = state.timeline.indexOfFirst { it.id == id }
        if (index < 0) {
            state.copy(
                timeline = state.timeline + TimelineItem(
                    id = id,
                    kind = kind,
                    body = delta,
                    status = "inProgress",
                    turnId = state.activeTurnId.takeIf { state.isTurnRunning },
                ),
            )
        } else {
            state.copy(timeline = state.timeline.toMutableList().also { items ->
                val current = items[index]
                items[index] = current.copy(body = current.body + delta)
            })
        }
    }

    private fun refreshThreads() {
        val client = rpc ?: return
        if (_state.value.activeConnection == null) return
        val firstPageOnly = _state.value.isDataSaverActive && !_state.value.dataSaverLoadAllThreads
        val pageSize = _state.value.dataSaverThreadPageSize
        refreshThreadsJob?.cancel()
        refreshThreadsJob = viewModelScope.launch {
            delay(350)
            runCatching {
                client.listThreads(
                    firstPageOnly = firstPageOnly,
                    pageSize = pageSize,
                )
            }
                .onSuccess { fetchedThreads ->
                    _state.update { state ->
                        val refreshedThreads = if (firstPageOnly) {
                            mergeRemoteThreads(fetchedThreads, state.threads)
                        } else {
                            fetchedThreads
                        }
                        val archivedIds = state.archivedThreads.mapTo(mutableSetOf()) { it.id }
                        val threads = refreshedThreads.withoutArchivedThreads(state.archivedThreads)
                        val projects = groupThreadsByProject(threads)
                        val mergedProjects = state.selectedProjectPath
                            ?.takeIf { path -> projects.none { it.path == path } }
                            ?.let { path ->
                                val pending = state.projects.firstOrNull { it.path == path }
                                if (pending != null) projects + pending else projects
                            } ?: projects
                        val selectedPath = state.selectedProjectPath
                            ?.takeIf { path -> mergedProjects.any { it.path == path } }
                        val selectedThreadId = state.selectedThreadId
                            ?.takeIf { id -> id !in archivedIds }
                            ?.takeIf { id ->
                                threads.any { it.id == id } ||
                                    (state.timeline.isNotEmpty() && state.threads.any { it.id == id })
                            }
                            ?: state.selectedThreadId?.takeIf { id ->
                                id !in archivedIds &&
                                    state.isTurnRunning &&
                                    state.timeline.any { it.id.startsWith("local-") }
                            }
                        val mergedThreads = if (selectedThreadId != null && threads.none { it.id == selectedThreadId }) {
                            val pending = state.threads.firstOrNull {
                                it.id == selectedThreadId && it.id !in archivedIds
                            }
                            if (pending != null) (listOf(pending) + threads).distinctBy { it.id } else threads
                        } else {
                            threads
                        }
                        val remoteIdle = mergedThreads
                            .firstOrNull { it.id == selectedThreadId }
                            ?.status
                            ?.contains("idle", ignoreCase = true) == true &&
                            state.pendingApproval == null
                        state.copy(
                            threads = mergedThreads,
                            projects = groupThreadsByProject(mergedThreads).let { grouped ->
                                val extra = mergedProjects.filter { p -> grouped.none { it.path == p.path } }
                                grouped + extra
                            },
                            selectedProjectPath = selectedPath,
                            selectedThreadId = selectedThreadId,
                            timelineThreadId = if (selectedThreadId == null) null else state.timelineThreadId,
                            threadGoal = if (selectedThreadId == null) null else state.threadGoal,
                            isGoalLoading = if (selectedThreadId == null) false else state.isGoalLoading,
                            goalError = if (selectedThreadId == null) null else state.goalError,
                            threadTokenUsage = if (selectedThreadId == null) null else state.threadTokenUsage,
                            isTurnRunning = if (remoteIdle) false else state.isTurnRunning,
                            activeTurnId = if (remoteIdle) null else state.activeTurnId,
                            pendingApproval = if (remoteIdle) null else state.pendingApproval,
                            pendingApprovalThreadId = if (remoteIdle) null else state.pendingApprovalThreadId,
                            reviewThreadId = if (remoteIdle) null else state.reviewThreadId,
                            timeline = if (selectedThreadId == null && state.selectedThreadId != null) {
                                emptyList()
                            } else {
                                state.timeline
                            },
                            olderHistoryCursor = if (selectedThreadId == null) null else state.olderHistoryCursor,
                            hasOlderHistory = if (selectedThreadId == null) false else state.hasOlderHistory,
                            isOlderHistoryLoading = if (selectedThreadId == null) false else state.isOlderHistoryLoading,
                            olderHistoryError = if (selectedThreadId == null) null else state.olderHistoryError,
                            consumedHistoryCursors = if (selectedThreadId == null) emptySet() else state.consumedHistoryCursors,
                            connectionMessage = connectionSummary(
                                projects.size,
                                threads.size,
                                state.remoteServer?.codexVersion.orEmpty(),
                            ),
                        )
                    }
                }
        }
    }

    private suspend fun loadComposerCatalog(
        client: CodexRpcClient,
        cwds: List<String>,
        forceReload: Boolean = false,
    ): ComposerCatalog {
        val distinctCwds = cwds.distinct()
        val skills = runCatching {
            withTimeout(45_000) { client.listSkills(distinctCwds, forceReload) }
        }
        val plugins = runCatching {
            withTimeout(45_000) { client.listInstalledPlugins(distinctCwds) }
        }
        val errors = listOfNotNull(
            skills.exceptionOrNull()?.message?.let { "Skills: $it" },
            plugins.exceptionOrNull()?.message?.let { "Plugins: $it" },
        )
        return ComposerCatalog(
            skills = skills.getOrDefault(emptyList()),
            plugins = plugins.getOrDefault(emptyList()),
            error = errors.takeIf { it.isNotEmpty() }?.joinToString(" · "),
        )
    }

    fun loadComposerCatalogIfNeeded() {
        val state = _state.value
        if (state.isComposerCatalogLoading) return
        val cwd = state.composerCatalogCwdForRequest()
        val cacheFresh = SystemClock.elapsedRealtime() - state.composerCatalogUpdatedAtMs <=
            COMPOSER_CATALOG_CACHE_MS
        if (state.composerCatalogCwd == cwd && state.composerCatalogError == null && cacheFresh) return
        refreshComposerCatalog()
    }

    fun searchRemoteFiles(query: String) {
        val normalizedQuery = query.trim()
        val client = rpc
        val cwd = _state.value.composerCatalogCwdForRequest()
        fileSearchJob?.cancel()
        if (normalizedQuery.isBlank() || cwd.isBlank() || client == null) {
            _state.update {
                it.copy(
                    fileMatches = emptyList(),
                    fileSearchQuery = normalizedQuery,
                    isFileSearchLoading = false,
                    fileSearchError = null,
                )
            }
            return
        }
        _state.update {
            it.copy(
                fileSearchQuery = normalizedQuery,
                isFileSearchLoading = true,
                fileSearchError = null,
            )
        }
        fileSearchJob = viewModelScope.launch {
            try {
                val matches = withTimeout(15_000) {
                    client.fuzzyFileSearch(cwd, normalizedQuery)
                }
                _state.update { state ->
                    if (state.fileSearchQuery != normalizedQuery) {
                        state
                    } else {
                        state.copy(
                            fileMatches = matches,
                            isFileSearchLoading = false,
                            fileSearchError = null,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.update { state ->
                    if (state.fileSearchQuery != normalizedQuery) {
                        state
                    } else {
                        state.copy(
                            fileMatches = emptyList(),
                            isFileSearchLoading = false,
                            fileSearchError = friendlyError(error),
                        )
                    }
                }
            }
        }
    }

    fun loadChanges() {
        val state = _state.value
        val client = rpc
        val cwd = state.composerCatalogCwdForRequest()
        changesJob?.cancel()
        if (client == null || state.selectedThreadId == null || cwd.isBlank()) {
            _state.update {
                it.copy(
                    changes = null,
                    changesCwd = cwd.takeIf(String::isNotBlank),
                    isChangesLoading = false,
                    changesError = "当前任务没有可读取的工作目录",
                    isGitActionRunning = false,
                    gitActionError = null,
                )
            }
            return
        }
        _state.update {
            it.copy(
                changesCwd = cwd,
                isChangesLoading = true,
                changesError = null,
                gitActionError = null,
            )
        }
        changesJob = viewModelScope.launch {
            try {
                val changes = withTimeout(30_000) { client.readRemoteChanges(cwd) }
                _state.update { current ->
                    if (current.changesCwd != cwd) {
                        current
                    } else {
                        current.copy(
                            changes = changes,
                            isChangesLoading = false,
                            changesError = null,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.update { current ->
                    if (current.changesCwd != cwd) {
                        current
                    } else {
                        current.copy(
                            changes = null,
                            isChangesLoading = false,
                            changesError = friendlyError(error),
                        )
                    }
                }
            }
        }
    }

    fun clearChanges() {
        changesJob?.cancel()
        changesJob = null
        _state.update {
            it.copy(
                changes = null,
                changesCwd = null,
                isChangesLoading = false,
                changesError = null,
                isGitActionRunning = false,
                gitActionError = null,
            )
        }
    }

    fun stageChangedFile(path: String) {
        runGitAction("已暂存 $path") { client, cwd ->
            client.stageGitPath(cwd, path)
        }
    }

    fun unstageChangedFile(path: String) {
        runGitAction("已取消暂存 $path") { client, cwd ->
            client.unstageGitPath(cwd, path)
        }
    }

    fun stageAllChanges() {
        runGitAction("已暂存全部变更") { client, cwd ->
            client.stageAllGitChanges(cwd)
        }
    }

    fun revertChangedFile(path: String, untracked: Boolean) {
        runGitAction("已撤销 $path 的变更") { client, cwd ->
            client.revertGitPath(cwd, path, untracked)
        }
    }

    fun commitChanges(message: String) {
        val commitMessage = message.trim()
        if (commitMessage.isBlank()) {
            _state.update { it.copy(gitActionError = "请输入提交说明") }
            return
        }
        val client = rpc
        val cwd = _state.value.changesCwd
            ?: _state.value.composerCatalogCwdForRequest()
        if (client == null || cwd.isBlank()) {
            _state.update { it.copy(gitActionError = "当前任务没有可用的 Git 工作目录") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isGitActionRunning = true, gitActionError = null) }
            runCatching { client.commitGitChanges(cwd, commitMessage) }
                .onSuccess { output ->
                    val summary = output.lineSequence()
                        .map(String::trim)
                        .firstOrNull(String::isNotBlank)
                        ?: "Git 提交成功"
                    _state.update {
                        it.copy(
                            isGitActionRunning = false,
                            gitActionError = null,
                            notice = summary,
                        )
                    }
                    loadChanges()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isGitActionRunning = false,
                            gitActionError = friendlyError(error),
                        )
                    }
                }
        }
    }

    private fun runGitAction(
        successMessage: String,
        action: suspend (CodexRpcClient, String) -> Unit,
    ) {
        val client = rpc
        val cwd = _state.value.changesCwd
            ?: _state.value.composerCatalogCwdForRequest()
        if (client == null || cwd.isBlank()) {
            _state.update { it.copy(gitActionError = "当前任务没有可用的 Git 工作目录") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isGitActionRunning = true, gitActionError = null) }
            runCatching { action(client, cwd) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isGitActionRunning = false,
                            gitActionError = null,
                            notice = successMessage,
                        )
                    }
                    loadChanges()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isGitActionRunning = false,
                            gitActionError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun reloadSkills() {
        refreshComposerCatalog(forceReload = true)
    }

    private fun refreshComposerCatalog(forceReload: Boolean = false) {
        val client = rpc ?: return
        val cwd = _state.value.composerCatalogCwdForRequest()
        val cwds = listOf(cwd)
        _state.update { it.copy(isComposerCatalogLoading = true, composerCatalogError = null) }
        viewModelScope.launch {
            val catalog = loadComposerCatalog(client, cwds, forceReload)
            _state.update {
                it.copy(
                    skills = catalog.skills,
                    plugins = catalog.plugins,
                    isComposerCatalogLoading = false,
                    composerCatalogError = catalog.error,
                    composerCatalogCwd = if (catalog.error == null) cwd else null,
                    composerCatalogUpdatedAtMs = if (catalog.error == null) {
                        SystemClock.elapsedRealtime()
                    } else {
                        0L
                    },
                )
            }
        }
    }

    fun saveMcpServerConfigs(
        configs: Map<String, RemoteMcpServerConfig>,
        onSuccess: () -> Unit = {},
    ) {
        val client = rpc
        if (client == null) {
            _state.update { it.copy(mcpConfigError = "当前未连接远端，请重新连接后再试。") }
            return
        }
        val payload = buildJsonObject {
            configs.values.sortedBy { it.name.lowercase() }.forEach { config ->
                put(config.name, config.toJson())
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(isMcpConfigSaving = true, mcpConfigError = null) }
            runCatching {
                client.writeRemoteConfig(listOf("mcp_servers" to payload))
            }.onSuccess {
                _state.update {
                    it.copy(
                        isMcpConfigSaving = false,
                        mcpConfigError = null,
                        notice = "MCP 配置已保存，正在刷新",
                    )
                }
                onSuccess()
                loadRemoteSettings()
                if (_state.value.selectedThreadId != null) loadMcpStatus()
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isMcpConfigSaving = false,
                        mcpConfigError = friendlyError(error),
                    )
                }
            }
        }
    }

    fun clearMcpConfigError() {
        _state.update { it.copy(mcpConfigError = null) }
    }

    fun checkForUpdatesFromSettings() {
        checkForUpdates(manual = true)
    }

    private fun openUpdateDialog() {
        if (_state.value.availableUpdate == null) {
            checkForUpdates(manual = true)
            return
        }
        _state.update {
            it.copy(
                showUpdateDialog = true,
                updateError = null,
            )
        }
    }

    fun dismissUpdateDialog() {
        if (_state.value.isUpdateDownloading) return
        _state.update { it.copy(showUpdateDialog = false) }
    }

    fun downloadOrInstallUpdate() {
        val snapshot = _state.value
        val update = snapshot.availableUpdate ?: return
        if (snapshot.isUpdateReadyToInstall && downloadedUpdateFile?.isFile == true) {
            installPreparedUpdate()
            return
        }
        if (snapshot.isUpdateDownloading) return
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isUpdateDownloading = true,
                    updateDownloadProgress = 0f,
                    isUpdateReadyToInstall = false,
                    updateError = null,
                    notice = null,
                )
            }
            updateInstallerLaunched = false
            runCatching {
                updateDownloader.download(update) { progress ->
                    _state.update { it.copy(updateDownloadProgress = progress) }
                }
            }.onSuccess { file ->
                if (!isActive) return@onSuccess
                downloadedUpdateFile = file
                _state.update {
                    it.copy(
                        isUpdateDownloading = false,
                        updateDownloadProgress = 1f,
                        isUpdateReadyToInstall = true,
                        updateError = null,
                        notice = "更新包已下载，正在打开安装程序",
                    )
                }
                if (appInForeground) {
                    installPreparedUpdate()
                } else {
                    pendingForegroundInstall = true
                    _state.update {
                        it.copy(notice = "更新包已下载，返回应用后继续安装")
                    }
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = friendlyUpdateError(error)
                _state.update {
                    it.copy(
                        isUpdateDownloading = false,
                        updateDownloadProgress = null,
                        isUpdateReadyToInstall = false,
                        updateError = message,
                        notice = message,
                    )
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        downloadedUpdateFile = null
        pendingForegroundInstall = false
        updateInstallerLaunched = false
        _state.update {
            it.copy(
                isUpdateDownloading = false,
                updateDownloadProgress = null,
                isUpdateReadyToInstall = false,
                updateError = null,
                notice = "已取消下载更新",
            )
        }
    }

    private fun checkForUpdates(manual: Boolean) {
        if (updateCheckJob?.isActive == true) return
        val now = System.currentTimeMillis()
        if (!manual && !updateRepository.shouldCheck(now, BuildConfig.VERSION_NAME)) return
        updateCheckJob = viewModelScope.launch {
            updateRepository.markAttempt(now, BuildConfig.VERSION_NAME)
            if (manual) {
                _state.update {
                    it.copy(
                        isUpdateChecking = true,
                        updateCheckError = null,
                    )
                }
            }
            runCatching {
                updateRepository.fetchLatest(BuildConfig.VERSION_NAME)
            }.onSuccess { update ->
                updateRepository.saveSuccessfulCheck(now, BuildConfig.VERSION_NAME, update)
                _state.update { state ->
                    val changed = state.availableUpdate?.downloadUrl != update?.downloadUrl
                    state.copy(
                        availableUpdate = update,
                        showUpdateDialog = if (manual && update != null) true else state.showUpdateDialog,
                        isUpdateChecking = false,
                        lastUpdateCheckAt = now,
                        updateCheckError = null,
                        isUpdateDownloading = if (changed) false else state.isUpdateDownloading,
                        updateDownloadProgress = if (changed) null else state.updateDownloadProgress,
                        isUpdateReadyToInstall = if (changed) false else state.isUpdateReadyToInstall,
                        updateError = if (changed) null else state.updateError,
                        notice = if (manual && update == null) {
                            "当前已是最新版本（${BuildConfig.VERSION_NAME}）"
                        } else {
                            state.notice
                        },
                    )
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val message = friendlyUpdateError(error)
                if (manual) {
                    _state.update {
                        it.copy(
                            isUpdateChecking = false,
                            updateCheckError = message,
                            notice = message,
                        )
                    }
                }
            }
        }
    }

    private fun installPreparedUpdate() {
        val app = getApplication<Application>()
        val file = downloadedUpdateFile?.takeIf { it.isFile } ?: return
        if (!app.packageManager.canRequestPackageInstalls()) {
            pendingForegroundInstall = false
            pendingUpdateInstall = true
            _state.update {
                it.copy(
                    updateError = null,
                    notice = "请允许 Codex over SSH 安装更新，返回后会继续安装",
                )
            }
            val settings = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${app.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { app.startActivity(settings) }.onFailure { error ->
                pendingUpdateInstall = false
                _state.update {
                    it.copy(updateError = friendlyUpdateError(error))
                }
            }
            return
        }
        pendingUpdateInstall = false
        runCatching {
            val uri = FileProvider.getUriForFile(
                app,
                "${app.packageName}.files",
                file,
            )
            val installer = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(installer)
            updateInstallerLaunched = true
            pendingForegroundInstall = false
        }.onFailure { error ->
            _state.update {
                it.copy(updateError = friendlyUpdateError(error))
            }
        }
    }

    private fun resumePendingUpdateInstall() {
        if (!pendingUpdateInstall) return
        val app = getApplication<Application>()
        pendingUpdateInstall = false
        pendingForegroundInstall = false
        if (app.packageManager.canRequestPackageInstalls()) {
            installPreparedUpdate()
        } else {
            _state.update {
                it.copy(updateError = "未授予安装更新权限，更新尚未安装")
            }
        }
    }

    private fun friendlyUpdateError(error: Throwable): String {
        val chain = generateSequence(error) { it.cause }
        return when {
            chain.any { it is UnknownHostException } ->
                "无法连接 GitHub，请检查网络后重试"
            chain.any { it is SocketTimeoutException } ->
                "连接 GitHub 超时，请稍后重试"
            chain.any { it is SSLException } ->
                "GitHub 安全连接失败，请检查网络代理"
            error is UpdateException ->
                error.message ?: "更新失败，请重试"
            error is IOException ->
                "下载更新失败，请检查网络后重试"
            error is SecurityException ->
                "没有安装更新权限，请在系统设置中允许"
            else ->
                "更新失败，请稍后重试"
        }
    }

    private fun markConnectionLost(error: Throwable) {
        eventJob?.cancel()
        eventJob = null
        selectedThreadSyncJob?.cancel()
        selectedThreadSyncJob = null
        rpc?.close()
        rpc = null
        ConnectionKeepAliveService.setTurnActive(getApplication(), active = false)
        ConnectionKeepAliveService.stop(getApplication())
        val message = friendlyError(error)
        _state.update { state ->
            state.copy(
                connectionStatus = ConnectionStatus.ERROR,
                connectionMessage = message,
                notice = message,
                pendingApproval = null,
                pendingApprovalThreadId = null,
                isTurnRunning = false,
                activeTurnId = null,
                reviewThreadId = null,
                timeline = state.timeline.withRunningItemsCompleted(),
                isBusy = false,
                isComposerCatalogLoading = false,
                isRestoringLastConnection = false,
                startupFailure = false,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { persistCurrentConversation() }
        }
    }

    fun onAppBackgrounded() {
        appInForeground = false
        backgroundedAtMs = SystemClock.elapsedRealtime()
        selectedThreadRefreshJob?.cancel()
        selectedThreadRefreshJob = null
        selectedThreadSyncJob?.cancel()
        selectedThreadSyncJob = null
        val state = _state.value
        if (state.connectionStatus == ConnectionStatus.CONNECTED) {
            ConnectionKeepAliveService.start(getApplication())
        }
        backgroundThreadReleaseJob?.cancel()
        backgroundThreadReleaseJob = null
        val releaseThreadId = state.selectedThreadId
        val releaseConnectionId = state.activeConnection?.id
        val client = rpc
        if (releaseThreadId != null &&
            releaseConnectionId != null &&
            client != null &&
            state.connectionStatus == ConnectionStatus.CONNECTED &&
            state.remoteContinuationAvailable
        ) {
            backgroundThreadReleaseJob = viewModelScope.launch {
                delay(BACKGROUND_THREAD_RELEASE_DELAY_MS)
                if (appInForeground) return@launch
                val current = _state.value
                if (current.selectedThreadId != releaseThreadId ||
                    current.activeConnection?.id != releaseConnectionId
                ) {
                    return@launch
                }
                releasedThreadSubscriptionId = releaseThreadId
                runCatching { client.unsubscribeThread(releaseThreadId) }
                    .onFailure { Log.w("CodexRemote", "Unable to release thread subscription", it) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { persistCurrentConversation() }
        }
    }

    fun onAppResumed() {
        backgroundThreadReleaseJob?.cancel()
        backgroundThreadReleaseJob = null
        appInForeground = true
        val backgroundDurationMs = backgroundedAtMs?.let {
            SystemClock.elapsedRealtime() - it
        } ?: 0L
        backgroundedAtMs = null
        _state.value.selectedThreadId?.let(notifier::clearThread)
        checkForUpdates(manual = false)
        resumePendingUpdateInstall()
        if (pendingForegroundInstall &&
            _state.value.isUpdateReadyToInstall &&
            !updateInstallerLaunched
        ) {
            pendingForegroundInstall = false
            installPreparedUpdate()
        }
        if (!handledInitialResume) {
            handledInitialResume = true
            return
        }
        val state = _state.value
        if (state.connectionStatus == ConnectionStatus.CONNECTED) {
            startSelectedThreadSync()
        }
        val releasedThreadId = releasedThreadSubscriptionId
        val shouldRefreshConversation =
            releasedThreadId != null || backgroundDurationMs >= BACKGROUND_REFRESH_THRESHOLD_MS
        if (shouldRefreshConversation) {
            _state.update {
                it.copy(conversationScrollRequestId = it.conversationScrollRequestId + 1)
            }
        }
        val refreshThreadId = releasedThreadId ?: state.selectedThreadId
        if (shouldRefreshConversation &&
            refreshThreadId != null &&
            state.selectedThreadId == refreshThreadId &&
            state.connectionStatus == ConnectionStatus.CONNECTED &&
            !state.isRestoringLastConnection &&
            !state.showConnections &&
            !state.showSettings &&
            !state.showOnboarding
        ) {
            releasedThreadSubscriptionId = null
            val thread = state.threads.firstOrNull { it.id == refreshThreadId }
            if (thread != null) {
                selectThread(thread)
                return
            }
        }
        if (releasedThreadId != null) {
            releasedThreadSubscriptionId = null
        }
        if (state.connectionStatus != ConnectionStatus.ERROR ||
            state.activeConnection == null ||
            state.isRestoringLastConnection ||
            state.showConnections ||
            state.showSettings ||
            state.showOnboarding
        ) {
            return
        }
        reconnectActiveConnection()
    }

    private suspend fun persistCurrentConversation() {
        val state = _state.value
        val connectionId = state.activeConnection?.id ?: return
        val threadId = state.selectedThreadId ?: return
        if (state.timelineThreadId != threadId || state.timeline.isEmpty()) return
        saveConversationSnapshot(state, connectionId, threadId)
        lastCachedTimeline = state.timeline
        lastCacheWriteAtMs = SystemClock.elapsedRealtime()
    }

    private suspend fun saveConversationSnapshot(
        state: AppUiState,
        connectionId: String,
        threadId: String,
    ) {
        val thread = state.threads.firstOrNull { it.id == threadId }
            ?: RemoteThread(
                id = threadId,
                title = "",
                cwd = state.selectedProjectPath.orEmpty(),
                updatedAt = 0,
                status = "idle",
            )
        conversationCache.save(
            CachedConversation(
                connectionId = connectionId,
                threadId = threadId,
                thread = thread,
                projectPath = state.selectedProjectPath?.takeIf(String::isNotBlank) ?: thread.cwd,
                timeline = state.timeline,
                olderHistoryCursor = state.olderHistoryCursor,
                hasOlderHistory = state.hasOlderHistory,
                savedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    private fun showError(error: Throwable) {
        if (error.isConnectionFailure()) {
            markConnectionLost(error)
            return
        }
        _state.update { it.copy(isBusy = false, notice = friendlyError(error)) }
    }

    private fun friendlyError(error: Throwable): String {
        val message = generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .firstOrNull { it.isNotBlank() }
            ?: error::class.java.simpleName
        return localizedErrorMessage(message)
    }

    private fun friendlyRemoteAssetError(error: Throwable): String {
        val message = generateSequence(error) { it.cause }
            .mapNotNull { it.message }
            .firstOrNull { it.isNotBlank() }
            ?: error::class.java.simpleName
        return when {
            error is RemoteFileTooLargeException -> error.message ?: "远端文件过大"
            message.contains("no such file", ignoreCase = true) ||
                message.contains("does not exist", ignoreCase = true) -> "远端文件不存在"
            message.contains("permission denied", ignoreCase = true) -> "没有权限读取远端文件"
            message.contains("no such subsystem", ignoreCase = true) ||
                message.contains("sftp", ignoreCase = true) &&
                message.contains("unsupported", ignoreCase = true) -> "远端 SSH 未启用 SFTP"
            else -> friendlyError(error)
        }
    }

    override fun onCleared() {
        connectionGeneration++
        connectJob?.cancel()
        connectJob = null
        networkMonitor.close()
        rpc?.close()
        ConnectionKeepAliveService.stop(getApplication())
        super.onCleared()
    }
}

private const val CACHE_WRITE_INTERVAL_MS = 900L
private const val MAX_REMOTE_IMAGE_BYTES = 30L * 1024 * 1024
private const val MAX_REMOTE_FILE_BYTES = 200L * 1024 * 1024
private const val REMOTE_ASSET_TIMEOUT_MS = 120_000L
private const val REMOTE_ASSET_METADATA_TIMEOUT_MS = 8_000L
private const val REMOTE_UPLOAD_RETENTION_DAYS = 7
private const val LOCAL_CACHE_RETENTION_DAYS = 7L
private const val DAY_MILLIS = 24L * 60L * 60L * 1000L
private const val ACCOUNT_MODEL_CACHE_MS = 10L * 60L * 1000L
private const val COMPOSER_CATALOG_CACHE_MS = 10L * 60L * 1000L
private const val THREAD_LOCK_NOTICE_PREFIX = "会话正被另一个客户端占用，正在等待释放"
private val THREAD_LOCK_RETRY_DELAYS_MS = longArrayOf(3_000L, 5_000L, 8_000L, 10_000L)
private const val BACKGROUND_THREAD_RELEASE_DELAY_MS = 15_000L
private const val BACKGROUND_REFRESH_THRESHOLD_MS = 2_000L
private const val TURN_SYNC_TIMEOUT_MS = 15_000L
private const val REMOTE_THREAD_REFRESH_DEBOUNCE_MS = 600L
private const val REMOTE_THREAD_REFRESH_COOLDOWN_MS = 2_500L
private const val SELECTED_THREAD_SYNC_INTERVAL_MS = 4_000L
private const val SELECTED_THREAD_SYNC_TIMEOUT_MS = 15_000L

internal fun pruneCacheDirectory(root: File, cutoffMillis: Long) {
    if (!root.isDirectory) return
    root.listFiles()?.forEach { entry ->
        if (entry.isDirectory) {
            entry.listFiles()?.forEach { child ->
                if (child.lastModified() < cutoffMillis) child.delete()
            }
            if (entry.listFiles().isNullOrEmpty()) entry.delete()
        } else if (entry.lastModified() < cutoffMillis) {
            entry.delete()
        }
    }
}

internal fun remoteAssetCacheFile(application: Application, remotePath: String): File {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(remotePath.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> (byte.toInt() and 0xff).toString(16).padStart(2, '0') }
    val directory = File(File(application.cacheDir, "remote-files"), digest).apply { mkdirs() }
    return File(directory, remoteAssetCacheName(remotePath))
}

@Serializable
private data class RemoteAssetCacheMetadata(
    val connectionId: String,
    val remotePath: String,
    val size: Long,
    val modifiedAtMs: Long,
    val verifiedAtMs: Long,
)

private val remoteAssetCacheJson = Json { ignoreUnknownKeys = true }

private fun remoteAssetMetadataFile(destination: File): File =
    File(destination.parentFile, "${destination.name}.meta")

private fun readRemoteAssetMetadata(file: File): RemoteAssetCacheMetadata? = runCatching {
    remoteAssetCacheJson.decodeFromString(
        RemoteAssetCacheMetadata.serializer(),
        file.readText(Charsets.UTF_8),
    )
}.getOrNull()

private fun writeRemoteAssetMetadata(
    metadataFile: File,
    metadata: RemoteAssetCacheMetadata,
) {
    metadataFile.parentFile?.mkdirs()
    metadataFile.writeText(
        remoteAssetCacheJson.encodeToString(RemoteAssetCacheMetadata.serializer(), metadata),
        Charsets.UTF_8,
    )
}

internal fun remoteAssetCacheName(remotePath: String): String =
    remoteFileDisplayName(remotePath)
        .replace(Regex("""[\\/:*?"<>|\s]+"""), "_")
        .trim('_', '.')
        .takeLast(96)
        .ifBlank { "remote-file" }

private data class ConnectionBootstrap(
    val server: RemoteServerInfo,
    val account: RemoteAccount,
    val models: List<RemoteModel>,
    val threads: List<RemoteThread>,
    val archivedThreads: List<RemoteThread>,
    val collaborationModes: List<RemoteCollaborationMode>,
    val permissionProfiles: List<com.codex.remote.domain.RemotePermissionProfile>,
    val continuesAfterDisconnect: Boolean,
)

private data class AccountModelsCache(
    val connectionId: String,
    val account: RemoteAccount,
    val models: List<RemoteModel>,
    val cachedAtMs: Long,
)

private data class UploadPlan(
    val files: List<UploadFilePlan>,
)

private data class UploadFilePlan(
    val attachment: ComposerFileAttachment,
    val remoteDirectory: String,
    val remotePath: String,
)

private data class ReconnectRestore(
    val connectionId: String,
    val thread: RemoteThread?,
    val projectPath: String?,
    val threadId: String? = thread?.id,
    val timeline: List<TimelineItem> = emptyList(),
    val timelineThreadId: String? = thread?.id,
)

internal fun AppUiState.stashSelectedThreadRuntime(): AppUiState {
    val threadId = selectedThreadId ?: return this
    if (!isTurnRunning && pendingApproval == null) return this
    val snapshot = BackgroundThreadState(
        threadId = threadId,
        timeline = if (timelineThreadId == threadId) {
            timeline.takeLast(MAX_BACKGROUND_TIMELINE_ITEMS)
        } else {
            emptyList()
        },
        isTurnRunning = isTurnRunning,
        activeTurnId = activeTurnId,
        pendingApproval = pendingApproval,
        tokenUsage = threadTokenUsage,
        phase = if (pendingApproval != null) {
            ThreadActivityPhase.APPROVAL
        } else {
            ThreadActivityPhase.RUNNING
        },
        unread = false,
        error = backgroundThreads[threadId]?.error,
        updatedAtMs = System.currentTimeMillis(),
    )
    val next = LinkedHashMap(backgroundThreads)
    next.remove(threadId)
    next[threadId] = snapshot
    while (next.size > MAX_BACKGROUND_THREADS) {
        next.remove(next.keys.first())
    }
    return copy(backgroundThreads = next)
}

private const val MAX_BACKGROUND_THREADS = 4
private const val MAX_BACKGROUND_TIMELINE_ITEMS = 240

internal class SessionApprovalOverrides {
    private val approvedKeys = mutableSetOf<String>()

    fun remember(threadId: String, kind: ApprovalKind) {
        if (kind.isSessionScopedApproval()) {
            approvedKeys += key(threadId, kind)
        }
    }

    fun shouldAutoApprove(threadId: String?, kind: ApprovalKind): Boolean =
        threadId != null &&
            kind.isSessionScopedApproval() &&
            key(threadId, kind) in approvedKeys

    fun clear() {
        approvedKeys.clear()
    }

    private fun key(threadId: String, kind: ApprovalKind): String = "$threadId:${kind.name}"

    private fun ApprovalKind.isSessionScopedApproval(): Boolean =
        this == ApprovalKind.COMMAND || this == ApprovalKind.FILE_CHANGE
}

internal fun AppUiState.acceptsThreadEvent(threadId: String?): Boolean =
    threadId != null && (threadId == selectedThreadId || threadId == reviewThreadId)

internal const val PROJECT_PICKER_ROOT = "/Volumes/codexhub"

internal fun onboardingRootStartPath(projectRoot: String): String {
    val normalized = projectRoot.trim().trimEnd('/').ifBlank { "/" }
    if (normalized == "/") return "/"
    return normalized.substringBeforeLast('/', "").ifBlank { "/" }
}

internal fun remotePathWithinRoot(root: String, path: String): Boolean {
    val normalizedRoot = root.trimEnd('/')
    val normalizedPath = path.trim().trimEnd('/')
    return normalizedPath == normalizedRoot || normalizedPath.startsWith("$normalizedRoot/")
}

internal fun List<SavedConnection>.lastUsedConnectionOrNull(): SavedConnection? =
    maxByOrNull(SavedConnection::lastUsedAt)?.takeIf { it.lastUsedAt > 0 }

internal fun Throwable.isUnsupportedRpcMethod(method: String): Boolean =
    generateSequence(this) { it.cause }.any { error ->
        val message = error.message.orEmpty()
        (error as? com.codex.remote.data.rpc.RpcException)?.code == -32601 ||
            (message.contains(method, ignoreCase = true) &&
                listOf("unsupported method", "method not found", "unknown method", "not implemented")
                    .any { marker -> message.contains(marker, ignoreCase = true) })
    }

internal fun Throwable.isConnectionFailure(): Boolean =
    generateSequence(this) { it.cause }.any { error ->
        val message = error.message.orEmpty()
        error is EOFException ||
            error is SocketException ||
            error is ClosedChannelException ||
            listOf(
                "not connected",
                "connection abort",
                "connection reset",
                "connection is closed",
                "channel is closed",
                "channel closed",
                "broken pipe",
                "connection lost",
                "socket closed",
                "session is down",
                "transport is closed",
            ).any { marker -> message.contains(marker, ignoreCase = true) }
    }

internal fun Throwable.isThreadWriterLockConflict(): Boolean {
    return generateSequence(this) { it.cause }
        .mapNotNull { it.message }
        .any(::isThreadLockConflictMessage)
}

internal fun Throwable.isMissingThreadFailure(): Boolean =
    generateSequence(this) { it.cause }.any { error ->
        val message = error.message.orEmpty()
        listOf(
            "thread not found",
            "conversation not found",
            "session not found",
        ).any { marker -> message.contains(marker, ignoreCase = true) }
    }

private data class ComposerCatalog(
    val skills: List<com.codex.remote.domain.RemoteSkill>,
    val plugins: List<com.codex.remote.domain.RemotePlugin>,
    val error: String?,
)

internal fun resolveComposerMentions(
    prompt: String,
    cwd: String,
    selectedMentions: List<ComposerMention>,
    state: AppUiState,
): List<ComposerMention> {
    val selected = selectedMentions.filter { prompt.containsComposerToken(it.token) }
    val skills = state.skills
        .filter { skill -> skill.enabled && (skill.cwds.isEmpty() || cwd in skill.cwds) }
        .filter { prompt.containsComposerToken(it.composerToken()) }
        .map { skill ->
            ComposerMention(ComposerMentionKind.SKILL, skill.name, skill.path, skill.composerToken())
        }
    val plugins = state.plugins
        .filter { it.enabled && prompt.containsComposerToken(it.composerToken()) }
        .map { plugin ->
            ComposerMention(ComposerMentionKind.PLUGIN, plugin.displayName, plugin.mentionPath, plugin.composerToken())
        }
    return (selected + skills + plugins).distinctBy { "${it.kind}:${it.path}" }
}

private fun RemoteModel.supports(effort: String): Boolean =
    supportedReasoningEfforts.any { it.value == effort }

private fun RemoteModel.preferredReasoningEffort(): String? =
    defaultReasoningEffort?.takeIf(::supports)
        ?: supportedReasoningEfforts.firstOrNull()?.value

private fun AppUiState.composerCatalogCwdForRequest(): String =
    threads.firstOrNull { it.id == selectedThreadId }
        ?.cwd
        ?.takeIf(String::isNotBlank)
        ?: selectedProjectPath?.takeIf(String::isNotBlank)
        ?: projectRoot.takeIf(String::isNotBlank)
        ?: "/"

private fun AppUiState.defaultCollaborationMode(): String =
    collaborationModes.firstOrNull { it.mode == "default" }?.mode
        ?: collaborationModes.firstOrNull()?.mode
        ?: "default"

private fun String.isActiveTimelineStatus(): Boolean =
    equals("inProgress", ignoreCase = true) ||
        equals("in_progress", ignoreCase = true) ||
        equals("running", ignoreCase = true) ||
    equals("started", ignoreCase = true)

internal fun List<TimelineItem>.withRunningItemsCompleted(): List<TimelineItem> = map { item ->
    if (item.status.isActiveTimelineStatus()) item.copy(status = "completed") else item
}

private fun String.isRemoteThreadActive(): Boolean =
    equals("active", ignoreCase = true) || equals("inProgress", ignoreCase = true)

private fun connectionSummary(projects: Int, threads: Int, codexVersion: String): String = buildString {
    if (codexVersion.isNotBlank()) append("Codex $codexVersion")
}

internal fun remoteUploadDirectory(base: String, contentHash: String = ""): String {
    val separator = if ('\\' in base && '/' !in base) '\\' else '/'
    val directoryName = contentHash
        .takeIf(String::isNotBlank)
        ?.take(32)
        ?: UUID.randomUUID().toString()
    return base.trimEnd('/', '\\') + separator + "remote-uploads" + separator + directoryName
}

internal fun safeRemoteUploadName(index: Int, displayName: String): String {
    val safe = displayName
        .replace(Regex("""[\\/:*?"<>|\p{Cntrl}]+"""), "_")
        .trim('_', '.', ' ')
        .takeLast(120)
        .ifBlank { "file" }
    return "${(index + 1).toString().padStart(2, '0')}-$safe"
}

internal fun promptWithUploadedFiles(
    prompt: String,
    files: List<Pair<ComposerFileAttachment, String>>,
): String = buildString {
    if (prompt.isNotBlank()) {
        append(prompt)
        append("\n\n")
    }
    append("已从 Android 上传以下文件：")
    files.forEach { (attachment, remotePath) ->
        append("\n- ")
        append(attachment.displayName)
        append(": ")
        append(remotePath)
    }
    append("\n请使用远端文件工具读取这些文件。")
}

internal fun remoteChildPath(root: String, child: String): String {
    val separator = if ('\\' in root && '/' !in root) '\\' else '/'
    val normalizedRoot = root.trimEnd('/', '\\')
    return if (normalizedRoot.isEmpty() && separator == '/') "/$child" else "$normalizedRoot$separator$child"
}

internal fun mergeRemoteThreads(
    fresh: List<RemoteThread>,
    existing: List<RemoteThread>,
): List<RemoteThread> {
    val freshIds = fresh.mapTo(HashSet()) { it.id }
    return (fresh + existing.filterNot { it.id in freshIds })
        .distinctBy { it.id }
        .sortedByDescending(RemoteThread::updatedAt)
}

internal fun appendTerminalOutput(existing: String, delta: String): String {
    if (delta.isEmpty()) return existing
    val combined = existing + delta
    return if (combined.length > 300_000) combined.takeLast(300_000) else combined
}

internal fun projectFolderNameError(rawName: String): String? {
    val name = rawName.trim()
    return when {
        name.isBlank() -> "请输入文件夹名称"
        name == "." || name == ".." -> "文件夹名称不能是 . 或 .."
        name.startsWith('.') -> "文件夹名称不能以 . 开头"
        name.endsWith('.') -> "文件夹名称不能以 . 结尾"
        name.length > 128 -> "文件夹名称不能超过 128 个字符"
        name.any { it.code < 32 } -> "文件夹名称不能包含控制字符"
        name.any { it in "<>:\"/\\|?*" } -> "文件夹名称不能包含 < > : \" / \\ | ? *"
        else -> null
    }
}

private val INIT_PROMPT = """
    Generate a file named AGENTS.md that serves as a contributor guide for this repository.
    Produce a clear, concise, and well-structured document with descriptive headings and actionable explanations.

    Requirements:
    - Title the document "Repository Guidelines".
    - Use Markdown headings for structure and keep the document around 200-400 words.
    - Describe project structure, build/test commands, coding style, testing guidelines, and commit/PR conventions.
    - Keep guidance specific to this repository and include concise examples where useful.
    - Add other relevant sections such as security, configuration, architecture, or agent instructions when appropriate.
""".trimIndent()

private val BUILT_IN_PERMISSION_PROFILES = setOf(":workspace", ":danger-full-access", ":read-only")
