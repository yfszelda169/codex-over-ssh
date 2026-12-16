package com.codex.remote.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.codex.remote.AppViewModel
import com.codex.remote.BuildConfig
import com.codex.remote.i18n.ProvideAppLanguage
import com.codex.remote.ui.screens.ConnectionsScreen
import com.codex.remote.ui.screens.OnboardingScreen
import com.codex.remote.ui.screens.SettingsScreen
import com.codex.remote.ui.screens.RemoteSettingsScreen
import com.codex.remote.ui.screens.StartupFailureScreen
import com.codex.remote.ui.screens.StartupSplashScreen
import com.codex.remote.ui.screens.UpdateDialog
import com.codex.remote.ui.screens.WorkspaceScreen
import com.codex.remote.ui.theme.CodexRemoteTheme
import com.codex.remote.ui.theme.ProvideFontScale
import kotlinx.coroutines.delay

@Composable
fun CodexRemoteApp(viewModel: AppViewModel) {
    val state by viewModel.state.collectAsState()
    val showConnections = state.showConnections || (state.activeConnection == null && !state.showSettings)
    var splashMinimumElapsed by remember { mutableStateOf(false) }
    LaunchedEffect(state.startupAttempt) {
        splashMinimumElapsed = false
        delay(500)
        splashMinimumElapsed = true
    }
    val checkingStartupConnection = state.isRestoringLastConnection
    val hasCachedConversation = state.selectedThreadId != null && state.timeline.isNotEmpty()

    CodexRemoteTheme(themeMode = state.themeMode) {
        ProvideFontScale(state.fontSettings.interfaceScale) {
            ProvideAppLanguage(state.appLanguage) {
            if (!state.initialStateLoaded ||
                (checkingStartupConnection && !hasCachedConversation) ||
                (!splashMinimumElapsed && !hasCachedConversation)
            ) {
            StartupSplashScreen(
                checkingConnection = checkingStartupConnection,
                host = state.activeConnection?.host,
            )
        } else if (state.showOnboarding && !state.onboardingCompleted) {
            OnboardingScreen(
                state = state,
                onDraftChange = viewModel::updateOnboardingDraft,
                onStepChange = viewModel::setOnboardingStep,
                onSubmitConnection = viewModel::submitOnboardingConnection,
                onRetryConnection = viewModel::retryOnboardingConnection,
                onEditConnection = viewModel::editOnboardingConnection,
                onComplete = viewModel::completeOnboarding,
                onSetDataSaverMode = viewModel::setDataSaverMode,
                onSaveCustomDataSaver = viewModel::saveCustomDataSaverSettings,
                onNavigateRoot = viewModel::navigateRootPicker,
                onChooseRoot = viewModel::chooseRootDirectory,
                onTrustHostKey = viewModel::trustPendingHostKey,
                onRejectHostKey = viewModel::rejectPendingHostKey,
            )
        } else if (state.startupFailure && !hasCachedConversation) {
            StartupFailureScreen(
                state = state,
                onCheckConnectionSettings = viewModel::openStartupConnectionSettings,
                onRetry = viewModel::retryStartupConnection,
            )
        } else if (state.showRemoteSettings) {
            RemoteSettingsScreen(
                state = state,
                onBack = viewModel::closeRemoteSettings,
                onReload = viewModel::loadRemoteSettings,
                onSave = viewModel::saveRemoteSettings,
                onReloadMcp = viewModel::reloadMcpServers,
                onSaveMcpConfigs = { configs, onSuccess ->
                    viewModel.saveMcpServerConfigs(configs, onSuccess)
                },
                onClearMcpConfigError = viewModel::clearMcpConfigError,
                onDismissNotice = viewModel::clearNotice,
            )
        } else if (showConnections) {
            ConnectionsScreen(
                state = state,
                onBack = { viewModel.showConnections(false) },
                onAdd = { viewModel.editConnection() },
                onEdit = viewModel::editConnection,
                onDelete = viewModel::deleteConnection,
                onConnect = viewModel::connect,
                onSave = viewModel::saveConnection,
                onCloseEditor = viewModel::closeEditor,
                onDismissNotice = viewModel::clearNotice,
            )
        } else if (state.showSettings) {
            SettingsScreen(
                state = state,
                onBack = viewModel::closeSettings,
                onOpenConnections = { viewModel.showConnections(true) },
                onOpenRootPicker = viewModel::openRootPicker,
                onNavigateRootPicker = viewModel::navigateRootPicker,
                onChooseRoot = viewModel::chooseRootDirectory,
                onCloseRootPicker = viewModel::closeRootPicker,
                onOpenRemoteSettings = viewModel::openRemoteSettings,
                onCheckUpdate = viewModel::checkForUpdatesFromSettings,
                onSaveFontSettings = viewModel::saveFontSettings,
                onSetThemeMode = viewModel::setThemeMode,
                onSetDataSaverMode = viewModel::setDataSaverMode,
                onSetSshKeepAliveSeconds = viewModel::setSshKeepAliveSeconds,
                onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                onSetShowThinkingProcess = viewModel::setShowThinkingProcess,
                onSaveCustomDataSaverSettings = viewModel::saveCustomDataSaverSettings,
                onSetPermissionMode = viewModel::setPermissionMode,
                onSetAppLanguage = viewModel::setAppLanguage,
            )
        } else {
            WorkspaceScreen(
            state = state,
            onOpenConnections = { viewModel.showConnections(true) },
            onReconnect = viewModel::reconnectActiveConnection,
            onNewThread = viewModel::newThread,
            onSelectThread = viewModel::selectThread,
            onLoadOlderHistory = viewModel::loadOlderHistory,
            onRenameThread = viewModel::renameThread,
            onArchiveThread = viewModel::archiveThread,
            onLoadArchivedThreads = viewModel::loadArchivedThreads,
            onUnarchiveThread = viewModel::unarchiveThread,
            onDeleteArchivedThread = viewModel::deleteArchivedThread,
            onSetThreadPinned = viewModel::setThreadPinned,
            onSend = viewModel::sendMessage,
            onComposerSubmissionRestored = viewModel::clearFailedComposerSubmission,
            onStop = viewModel::interruptTurn,
            onCompactThread = viewModel::compactThread,
            onForkThread = viewModel::forkThread,
            onStartReview = viewModel::startReview,
            onRunInit = viewModel::runInit,
            onLoadMcpStatus = viewModel::loadMcpStatus,
            onStartTerminal = viewModel::startTerminal,
            onStopTerminal = viewModel::stopTerminal,
            onClearTerminal = viewModel::clearTerminalOutput,
            onSendTerminalInput = viewModel::sendTerminalInput,
            onResizeTerminal = viewModel::resizeTerminal,
            onReloadMcpServers = viewModel::reloadMcpServers,
            onStartMcpLogin = viewModel::startMcpLogin,
            onReadMcpResource = viewModel::readMcpResource,
            onCallMcpTool = viewModel::callMcpTool,
            onClearMcpResult = viewModel::clearMcpResult,
            onReloadSkills = viewModel::reloadSkills,
            onLoadPluginCatalog = { viewModel.loadPluginCatalog() },
            onSetSkillEnabled = viewModel::setSkillEnabled,
            onInstallPlugin = viewModel::installPlugin,
            onUninstallPlugin = viewModel::uninstallPlugin,
            onMcpAuthorizationHandled = viewModel::clearMcpAuthorizationUrl,
            onSubmitFeedback = viewModel::submitFeedback,
            onSetGoal = viewModel::setThreadGoal,
            onSetGoalStatus = viewModel::setThreadGoalStatus,
            onClearGoal = viewModel::clearThreadGoal,
            onShowStatus = viewModel::showConnectionStatus,
            onSetModel = viewModel::setModel,
            onSetReasoningEffort = viewModel::setReasoningEffort,
            onSetServiceTier = viewModel::setServiceTier,
            onSetCollaborationMode = viewModel::setCollaborationMode,
            onSetPermissionProfile = viewModel::setPermissionProfile,
            onSetPermissionMode = viewModel::setPermissionMode,
            onLoadRemoteDirectory = viewModel::loadRemoteDirectory,
            onClearRemoteDirectory = viewModel::clearRemoteDirectory,
            onOpenProjectPicker = viewModel::openProjectPicker,
            onNavigateProjectPicker = viewModel::navigateProjectPicker,
            onChooseProjectDirectory = viewModel::chooseProjectDirectory,
            onCreateProjectFolder = viewModel::createProjectFolder,
            onClearProjectFolderCreateError = viewModel::clearProjectFolderCreateError,
            onLeaveProject = viewModel::leaveProject,
            onCloseProjectPicker = viewModel::closeProjectPicker,
            onSwitchConnection = viewModel::connect,
            onOpenSettings = viewModel::openSettings,
            onStartLogin = viewModel::startRemoteLogin,
            onCancelLogin = viewModel::cancelRemoteLogin,
            onApproval = viewModel::respondToApproval,
            onTrustHostKey = viewModel::trustPendingHostKey,
            onRejectHostKey = viewModel::rejectPendingHostKey,
            onDismissNotice = viewModel::clearNotice,
            onFetchRemoteAsset = viewModel::requestRemoteAsset,
            onLoadComposerCatalog = viewModel::loadComposerCatalogIfNeeded,
            onSearchRemoteFiles = viewModel::searchRemoteFiles,
            onOpenChanges = viewModel::loadChanges,
            onClearChanges = viewModel::clearChanges,
            onStageChangedFile = viewModel::stageChangedFile,
            onUnstageChangedFile = viewModel::unstageChangedFile,
            onStageAllChanges = viewModel::stageAllChanges,
            onRevertChangedFile = viewModel::revertChangedFile,
            onCommitChanges = viewModel::commitChanges,
            onInboundShareConsumed = viewModel::consumeInboundShare,
            onDiscardPendingSubmission = viewModel::discardPendingComposerSubmission,
            onEditUserMessage = viewModel::editUserMessage,
            onComposerEditHandled = viewModel::clearComposerEditRequest,
        )
            }
            }
            if (state.showUpdateDialog) {
                state.availableUpdate?.let { update ->
                    UpdateDialog(
                        update = update,
                        currentVersion = BuildConfig.VERSION_NAME,
                        downloading = state.isUpdateDownloading,
                        progress = state.updateDownloadProgress,
                        readyToInstall = state.isUpdateReadyToInstall,
                        error = state.updateError,
                        onDismiss = viewModel::dismissUpdateDialog,
                        onDownloadOrInstall = viewModel::downloadOrInstallUpdate,
                        onCancelDownload = viewModel::cancelUpdateDownload,
                    )
                }
            }
        }
    }
}
