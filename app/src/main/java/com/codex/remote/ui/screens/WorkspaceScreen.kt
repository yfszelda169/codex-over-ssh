package com.codex.remote.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.text.method.LinkMovementMethod
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.TypedValue
import android.webkit.MimeTypeMap
import android.media.MediaPlayer
import android.widget.MediaController
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image as ComposeImage
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import com.codex.remote.i18n.Text
import com.codex.remote.i18n.LocalLanguageTranslator
import com.codex.remote.i18n.AppLanguageRuntime
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.codex.remote.domain.AppUiState
import com.codex.remote.remotePathWithinRoot
import com.codex.remote.domain.ApprovalKind
import com.codex.remote.domain.ConnectionStatus
import com.codex.remote.domain.allowsFullAccessPermission
import com.codex.remote.domain.ComposerMention
import com.codex.remote.domain.ComposerMentionKind
import com.codex.remote.domain.ComposerImageAttachment
import com.codex.remote.domain.ComposerFileAttachment
import com.codex.remote.domain.ComposerTriggerKind
import com.codex.remote.domain.FileChangeSummary
import com.codex.remote.domain.PermissionMode
import com.codex.remote.domain.RemoteAsset
import com.codex.remote.domain.RemoteAssetState
import com.codex.remote.domain.RemoteFileReference
import com.codex.remote.domain.RemoteImageReference
import com.codex.remote.domain.RemotePlatform
import com.codex.remote.domain.RemotePlugin
import com.codex.remote.domain.RemoteProject
import com.codex.remote.domain.RemoteSkill
import com.codex.remote.domain.RemoteDeviceLogin
import com.codex.remote.domain.RemoteThreadTokenUsage
import com.codex.remote.domain.RemoteThread
import com.codex.remote.domain.ReviewTargetKind
import com.codex.remote.domain.SavedConnection
import com.codex.remote.domain.ThreadActivityPhase
import com.codex.remote.domain.TimelineItem
import com.codex.remote.domain.TimelineKind
import com.codex.remote.domain.ThreadGoal
import com.codex.remote.domain.ThreadGoalStatus
import com.codex.remote.domain.composerToken
import com.codex.remote.domain.composerFileToken
import com.codex.remote.domain.findComposerTrigger
import com.codex.remote.domain.isDataSaverActive
import com.codex.remote.domain.shouldAutoFetchRemoteImages
import com.codex.remote.domain.threadActivityFor
import com.codex.remote.domain.threadIsUnread
import com.codex.remote.domain.remoteFileReferences
import com.codex.remote.domain.remoteHomePath
import com.codex.remote.domain.remoteImageReferences
import com.codex.remote.domain.replaceComposerTrigger
import com.codex.remote.domain.rewriteRemoteImageSources
import com.codex.remote.ui.layout.hasPermanentSidebar
import com.codex.remote.ui.layout.responsiveLayoutMode
import com.codex.remote.ui.layout.sidebarWidth
import com.codex.remote.ui.theme.LocalConversationFontScale
import com.codex.remote.ui.theme.LocalUserMessageColors
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSpacing
import com.codex.remote.ui.theme.MonoText
import com.codex.remote.ui.theme.ProvideFontScale
import io.noties.markwon.Markwon
import io.noties.markwon.ext.latex.JLatexMathPlugin
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.image.glide.GlideImagesPlugin
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.text.DateFormat
import java.util.Date

private data class RemoteAssetUiContext(
    val basePath: String = "",
    val homePath: String? = null,
    val platform: RemotePlatform = RemotePlatform.AUTO,
    val assets: Map<String, RemoteAssetState> = emptyMap(),
    val autoFetchImages: Boolean = true,
    val dataSaverActive: Boolean = false,
    val onFetch: (String, Boolean) -> Unit = { _, _ -> },
    val onOpenFile: (RemoteFileReference) -> Unit = {},
)

private val LocalRemoteAssetUiContext = staticCompositionLocalOf { RemoteAssetUiContext() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    state: AppUiState,
    onOpenConnections: () -> Unit,
    onReconnect: () -> Unit,
    onNewThread: () -> Unit,
    onSelectThread: (RemoteThread) -> Unit,
    onLoadOlderHistory: () -> Unit,
    onRenameThread: (RemoteThread, String) -> Unit,
    onArchiveThread: (RemoteThread) -> Unit,
    onLoadArchivedThreads: () -> Unit,
    onUnarchiveThread: (RemoteThread) -> Unit,
    onDeleteArchivedThread: (RemoteThread) -> Unit,
    onSetThreadPinned: (RemoteThread, Boolean) -> Unit,
    onSend: (String, List<ComposerMention>, List<ComposerImageAttachment>, List<ComposerFileAttachment>, Boolean) -> Unit,
    onComposerSubmissionRestored: () -> Unit,
    onStop: () -> Unit,
    onCompactThread: () -> Unit,
    onForkThread: () -> Unit,
    onStartReview: (ReviewTargetKind, String) -> Unit,
    onRunInit: () -> Unit,
    onLoadMcpStatus: () -> Unit,
    onStartTerminal: () -> Unit = {},
    onStopTerminal: () -> Unit = {},
    onClearTerminal: () -> Unit = {},
    onSendTerminalInput: (String) -> Unit = {},
    onResizeTerminal: (Int, Int) -> Unit = { _, _ -> },
    onReloadMcpServers: () -> Unit,
    onStartMcpLogin: (String) -> Unit,
    onReadMcpResource: (String, String) -> Unit = { _, _ -> },
    onCallMcpTool: (String, String, String) -> Unit = { _, _, _ -> },
    onClearMcpResult: () -> Unit = {},
    onReloadSkills: () -> Unit = {},
    onLoadPluginCatalog: () -> Unit = {},
    onSetSkillEnabled: (RemoteSkill, Boolean) -> Unit = { _, _ -> },
    onInstallPlugin: (RemotePlugin) -> Unit = {},
    onUninstallPlugin: (RemotePlugin) -> Unit = {},
    onMcpAuthorizationHandled: () -> Unit,
    onSubmitFeedback: (String, String) -> Unit,
    onSetGoal: (String) -> Unit,
    onSetGoalStatus: (ThreadGoalStatus) -> Unit,
    onClearGoal: () -> Unit,
    onShowStatus: () -> Unit,
    onSetModel: (String) -> Unit,
    onSetReasoningEffort: (String) -> Unit,
    onSetServiceTier: (String?) -> Unit,
    onSetCollaborationMode: (String) -> Unit,
    onSetPermissionProfile: (String?) -> Unit,
    onSetPermissionMode: (PermissionMode) -> Unit,
    onLoadRemoteDirectory: (String) -> Unit,
    onClearRemoteDirectory: () -> Unit,
    onOpenProjectPicker: () -> Unit,
    onNavigateProjectPicker: (String) -> Unit,
    onChooseProjectDirectory: (String) -> Unit,
    onCreateProjectFolder: (String) -> Unit,
    onClearProjectFolderCreateError: () -> Unit,
    onLeaveProject: () -> Unit,
    onCloseProjectPicker: () -> Unit,
    onSwitchConnection: (SavedConnection) -> Unit,
    onStartLogin: () -> Unit,
    onCancelLogin: () -> Unit,
    onOpenSettings: () -> Unit,
    onApproval: (String, Map<String, List<String>>) -> Unit,
    onTrustHostKey: () -> Unit,
    onRejectHostKey: () -> Unit,
    onDismissNotice: () -> Unit,
    onFetchRemoteAsset: (String, Boolean) -> Unit,
    onLoadComposerCatalog: () -> Unit = {},
    onSearchRemoteFiles: (String) -> Unit = {},
    onOpenChanges: () -> Unit = {},
    onClearChanges: () -> Unit = {},
    onStageChangedFile: (String) -> Unit = {},
    onUnstageChangedFile: (String) -> Unit = {},
    onStageAllChanges: () -> Unit = {},
    onRevertChangedFile: (String, Boolean) -> Unit = { _, _ -> },
    onCommitChanges: (String) -> Unit = {},
    onInboundShareConsumed: (String) -> Unit = {},
    onDiscardPendingSubmission: () -> Unit = {},
    onEditUserMessage: (TimelineItem) -> Unit = {},
    onComposerEditHandled: () -> Unit = {},
) {
    val drawerState = androidx.compose.material3.rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var renameTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var archiveTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showArchivedTasks by rememberSaveable { mutableStateOf(false) }
    var deleteArchivedTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val renameTarget = renameTargetId?.let { id ->
        state.threads.firstOrNull { it.id == id }
    }
    val archiveTarget = archiveTargetId?.let { id ->
        state.threads.firstOrNull { it.id == id }
            ?: state.archivedThreads.firstOrNull { it.id == id }
    }
    val deleteArchivedTarget = deleteArchivedTargetId?.let { id ->
        state.archivedThreads.firstOrNull { it.id == id }
    }
    LaunchedEffect(state.mcpAuthorizationUrl) {
        val authorizationUrl = state.mcpAuthorizationUrl ?: return@LaunchedEffect
        try {
            runCatching { uriHandler.openUri(authorizationUrl) }
        } finally {
            onMcpAuthorizationHandled()
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hideComposerIme = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    LaunchedEffect(drawerState.targetValue) {
        if (drawerState.targetValue == DrawerValue.Open) hideComposerIme()
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures(onTap = { focusManager.clearFocus() })
        },
    ) {
        val layoutMode = responsiveLayoutMode(maxWidth)
        if (layoutMode.hasPermanentSidebar) {
            Row(Modifier.fillMaxSize()) {
                ProvideFontScale(
                    state.fontSettings.threadListScale / state.fontSettings.interfaceScale,
                ) {
                    WorkspaceSidebar(
                        state = state,
                        modifier = Modifier.width(layoutMode.sidebarWidth).fillMaxHeight(),
                        onNewThread = onNewThread,
                        onOpenProjectPicker = onOpenProjectPicker,
                        onSelectThread = onSelectThread,
                        onRenameThread = { renameTargetId = it.id },
                        onArchiveThread = { archiveTargetId = it.id },
                        onSetThreadPinned = onSetThreadPinned,
                        onOpenArchivedTasks = {
                            showArchivedTasks = true
                            onLoadArchivedThreads()
                        },
                        onOpenSettings = onOpenSettings,
                    )
                }
                HorizontalDivider(Modifier.fillMaxHeight().width(1.dp))
                WorkspaceContent(
                    state = state,
                    showMenu = false,
                    onMenu = {},
                    onSend = onSend,
                    onLoadComposerCatalog = onLoadComposerCatalog,
                    onSearchRemoteFiles = onSearchRemoteFiles,
                    onOpenChanges = onOpenChanges,
                    onClearChanges = onClearChanges,
                    onStageChangedFile = onStageChangedFile,
                    onUnstageChangedFile = onUnstageChangedFile,
                    onStageAllChanges = onStageAllChanges,
                    onRevertChangedFile = onRevertChangedFile,
                    onCommitChanges = onCommitChanges,
                    onInboundShareConsumed = onInboundShareConsumed,
                    onDiscardPendingSubmission = onDiscardPendingSubmission,
                    onEditUserMessage = onEditUserMessage,
                    onComposerEditHandled = onComposerEditHandled,
                    onComposerSubmissionRestored = onComposerSubmissionRestored,
                    onReconnect = onReconnect,
                    onStop = onStop,
                    onLoadOlderHistory = onLoadOlderHistory,
                    onCompactThread = onCompactThread,
                    onForkThread = onForkThread,
                    onStartReview = onStartReview,
                    onRunInit = onRunInit,
                    onLoadMcpStatus = onLoadMcpStatus,
                    onStartTerminal = onStartTerminal,
                    onStopTerminal = onStopTerminal,
                    onClearTerminal = onClearTerminal,
                    onSendTerminalInput = onSendTerminalInput,
                    onResizeTerminal = onResizeTerminal,
                    onReloadMcpServers = onReloadMcpServers,
                    onStartMcpLogin = onStartMcpLogin,
                    onReadMcpResource = onReadMcpResource,
                    onCallMcpTool = onCallMcpTool,
                    onClearMcpResult = onClearMcpResult,
                    onReloadSkills = onReloadSkills,
                    onLoadPluginCatalog = onLoadPluginCatalog,
                    onSetSkillEnabled = onSetSkillEnabled,
                    onInstallPlugin = onInstallPlugin,
                    onUninstallPlugin = onUninstallPlugin,
                    onSubmitFeedback = onSubmitFeedback,
                    onSetGoal = onSetGoal,
                    onSetGoalStatus = onSetGoalStatus,
                    onClearGoal = onClearGoal,
                    onShowStatus = onShowStatus,
                    onNewThread = onNewThread,
                    onRenameCurrentThread = { state.selectedThreadId?.let { renameTargetId = it } },
                    onArchiveCurrentThread = { state.selectedThreadId?.let { archiveTargetId = it } },
                    onSetModel = onSetModel,
                    onSetReasoningEffort = onSetReasoningEffort,
                    onSetServiceTier = onSetServiceTier,
                    onSetCollaborationMode = onSetCollaborationMode,
                    onSetPermissionProfile = onSetPermissionProfile,
                    onSetPermissionMode = onSetPermissionMode,
                    onLoadRemoteDirectory = onLoadRemoteDirectory,
                    onClearRemoteDirectory = onClearRemoteDirectory,
                    onOpenProjectPicker = onOpenProjectPicker,
                    onSwitchConnection = onSwitchConnection,
                    onStartLogin = onStartLogin,
                    onOpenConnections = onOpenConnections,
                    onDismissNotice = onDismissNotice,
                    onFetchRemoteAsset = onFetchRemoteAsset,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(304.dp).statusBarsPadding(),
                        drawerContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        ProvideFontScale(
                            state.fontSettings.threadListScale / state.fontSettings.interfaceScale,
                        ) {
                            WorkspaceSidebar(
                                state = state,
                                modifier = Modifier.fillMaxSize(),
                                applyStatusBarInset = false,
                                onNewThread = {
                                    onNewThread()
                                    scope.launch { drawerState.close() }
                                },
                                onOpenProjectPicker = {
                                    onOpenProjectPicker()
                                    scope.launch { drawerState.close() }
                                },
                                onSelectThread = {
                                    onSelectThread(it)
                                    scope.launch { drawerState.close() }
                                },
                                onRenameThread = { renameTargetId = it.id },
                                onArchiveThread = { archiveTargetId = it.id },
                                onSetThreadPinned = onSetThreadPinned,
                                onOpenArchivedTasks = {
                                    showArchivedTasks = true
                                    onLoadArchivedThreads()
                                    scope.launch { drawerState.close() }
                                },
                                onOpenSettings = {
                                    scope.launch { drawerState.close() }
                                    onOpenSettings()
                                },
                            )
                        }
                    }
                },
            ) {
                WorkspaceContent(
                    state = state,
                    showMenu = true,
                    onMenu = {
                        hideComposerIme()
                        scope.launch { drawerState.open() }
                    },
                    onSend = onSend,
                    onLoadComposerCatalog = onLoadComposerCatalog,
                    onSearchRemoteFiles = onSearchRemoteFiles,
                    onOpenChanges = onOpenChanges,
                    onClearChanges = onClearChanges,
                    onStageChangedFile = onStageChangedFile,
                    onUnstageChangedFile = onUnstageChangedFile,
                    onStageAllChanges = onStageAllChanges,
                    onRevertChangedFile = onRevertChangedFile,
                    onCommitChanges = onCommitChanges,
                    onInboundShareConsumed = onInboundShareConsumed,
                    onDiscardPendingSubmission = onDiscardPendingSubmission,
                    onEditUserMessage = onEditUserMessage,
                    onComposerEditHandled = onComposerEditHandled,
                    onComposerSubmissionRestored = onComposerSubmissionRestored,
                    onReconnect = onReconnect,
                    onStop = onStop,
                    onLoadOlderHistory = onLoadOlderHistory,
                    onCompactThread = onCompactThread,
                    onForkThread = onForkThread,
                    onStartReview = onStartReview,
                    onRunInit = onRunInit,
                    onLoadMcpStatus = onLoadMcpStatus,
                    onStartTerminal = onStartTerminal,
                    onStopTerminal = onStopTerminal,
                    onClearTerminal = onClearTerminal,
                    onSendTerminalInput = onSendTerminalInput,
                    onResizeTerminal = onResizeTerminal,
                    onReloadMcpServers = onReloadMcpServers,
                    onStartMcpLogin = onStartMcpLogin,
                    onReadMcpResource = onReadMcpResource,
                    onCallMcpTool = onCallMcpTool,
                    onClearMcpResult = onClearMcpResult,
                    onReloadSkills = onReloadSkills,
                    onLoadPluginCatalog = onLoadPluginCatalog,
                    onSetSkillEnabled = onSetSkillEnabled,
                    onInstallPlugin = onInstallPlugin,
                    onUninstallPlugin = onUninstallPlugin,
                    onSubmitFeedback = onSubmitFeedback,
                    onSetGoal = onSetGoal,
                    onSetGoalStatus = onSetGoalStatus,
                    onClearGoal = onClearGoal,
                    onShowStatus = onShowStatus,
                    onNewThread = onNewThread,
                    onRenameCurrentThread = { state.selectedThreadId?.let { renameTargetId = it } },
                    onArchiveCurrentThread = { state.selectedThreadId?.let { archiveTargetId = it } },
                    onSetModel = onSetModel,
                    onSetReasoningEffort = onSetReasoningEffort,
                    onSetServiceTier = onSetServiceTier,
                    onSetCollaborationMode = onSetCollaborationMode,
                    onSetPermissionProfile = onSetPermissionProfile,
                    onSetPermissionMode = onSetPermissionMode,
                    onLoadRemoteDirectory = onLoadRemoteDirectory,
                    onClearRemoteDirectory = onClearRemoteDirectory,
                    onOpenProjectPicker = onOpenProjectPicker,
                    onSwitchConnection = onSwitchConnection,
                    onStartLogin = onStartLogin,
                    onOpenConnections = onOpenConnections,
                    onDismissNotice = onDismissNotice,
                    onFetchRemoteAsset = onFetchRemoteAsset,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (!layoutMode.hasPermanentSidebar) {
                Box(
                    Modifier.fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(MaterialTheme.colorScheme.background),
                )
            }
        }
    }

    state.pendingApproval?.let { approval ->
        ApprovalDialog(
            approval = approval,
            onDecision = onApproval,
        )
    }
    if (state.isProjectPickerOpen) {
        ProjectPickerDialog(
            state = state,
            onNavigate = onNavigateProjectPicker,
            onChoose = onChooseProjectDirectory,
            onCreateFolder = onCreateProjectFolder,
            onClearCreateError = onClearProjectFolderCreateError,
            onLeaveProject = onLeaveProject,
            onDismiss = onCloseProjectPicker,
        )
    }
    state.pendingHostKeyFingerprint?.let { fingerprint ->
        HostKeyConfirmationDialog(
            host = state.activeConnection?.let { "${it.host}:${it.port}" }.orEmpty(),
            fingerprint = fingerprint,
            onTrust = onTrustHostKey,
            onReject = onRejectHostKey,
        )
    }
    state.remoteDeviceLogin?.let { login ->
        RemoteDeviceLoginDialog(
            login = login,
            onOpen = { uriHandler.openUri(login.verificationUrl) },
            onCancel = onCancelLogin,
        )
    }
    renameTarget?.let { thread ->
        RenameThreadDialog(
            thread = thread,
            onDismiss = { renameTargetId = null },
            onRename = { name ->
                onRenameThread(thread, name)
                renameTargetId = null
            },
        )
    }
    archiveTarget?.let { thread ->
        ArchiveThreadDialog(
            thread = thread,
            onDismiss = { archiveTargetId = null },
            onArchive = {
                onArchiveThread(thread)
                archiveTargetId = null
            },
        )
    }
    if (showArchivedTasks) {
        ProvideFontScale(
            state.fontSettings.threadListScale / state.fontSettings.interfaceScale,
        ) {
            ArchivedTasksDialog(
                state = state,
                onDismiss = { showArchivedTasks = false },
                onRefresh = onLoadArchivedThreads,
                onUnarchive = onUnarchiveThread,
                onDelete = { deleteArchivedTargetId = it.id },
            )
        }
    }
    deleteArchivedTarget?.let { thread ->
        DeleteArchivedThreadDialog(
            thread = thread,
            onDismiss = { deleteArchivedTargetId = null },
            onDelete = {
                onDeleteArchivedThread(thread)
                deleteArchivedTargetId = null
            },
        )
    }
}

@Composable
private fun WorkspaceSidebar(
    state: AppUiState,
    modifier: Modifier,
    applyStatusBarInset: Boolean = true,
    onNewThread: () -> Unit,
    onOpenProjectPicker: () -> Unit,
    onSelectThread: (RemoteThread) -> Unit,
    onRenameThread: (RemoteThread) -> Unit,
    onArchiveThread: (RemoteThread) -> Unit,
    onSetThreadPinned: (RemoteThread, Boolean) -> Unit,
    onOpenArchivedTasks: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var searchQuery by rememberSaveable(state.activeConnection?.id) { mutableStateOf("") }
    val filteredThreads = remember(state.threads, searchQuery) {
        val query = searchQuery.trim()
        val sorted = state.threads.distinctBy { it.id }.sortedByDescending { it.updatedAt }
        if (query.isEmpty()) sorted
        else sorted.filter { it.title.contains(query, true) || it.cwd.contains(query, true) }
    }
    val pinnedThreads = filteredThreads.filter { it.id in state.pinnedThreadIds }
    val recentThreads = filteredThreads.filterNot { it.id in state.pinnedThreadIds }
    val sidebarModifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    Column(
        if (applyStatusBarInset) sidebarModifier.statusBarsPadding() else sidebarModifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(9.dp))
            Text("Codex", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
        SidebarAction(Icons.Outlined.Add, "新任务", onNewThread)
        SidebarAction(Icons.Outlined.FolderOpen, "打开项目目录", onOpenProjectPicker)
        SidebarAction(Icons.Outlined.Archive, "已归档任务", onOpenArchivedTasks)
        CompactSearchField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = "搜索任务",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        )
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
            if (filteredThreads.isEmpty()) {
                item(key = "empty-projects") {
                    Text(
                        if (searchQuery.isBlank()) "未找到 Codex 会话" else "无匹配任务",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (pinnedThreads.isNotEmpty()) {
                item(key = "pinned-header") { SidebarSectionLabel("置顶") }
                items(pinnedThreads, key = { "pinned-${it.id}" }) { thread ->
                    ThreadSidebarRow(
                        thread = thread,
                        selected = thread.id == state.selectedThreadId,
                        onSelect = { onSelectThread(thread) },
                        onRename = { onRenameThread(thread) },
                        onArchive = { onArchiveThread(thread) },
                        isPinned = thread.id in state.pinnedThreadIds,
                        onSetPinned = { onSetThreadPinned(thread, it) },
                        activityPhase = state.threadActivityFor(thread.id)
                            ?: thread.status.takeIf {
                                thread.id != state.selectedThreadId &&
                                    it.contains("active", true)
                            }
                                ?.let { ThreadActivityPhase.RUNNING },
                        unread = state.threadIsUnread(thread.id),
                    )
                }
            }
            if (recentThreads.isNotEmpty()) {
                item(key = "recent-header") { SidebarSectionLabel("最近") }
                items(recentThreads, key = { "recent-${it.id}" }) { thread ->
                    ThreadSidebarRow(
                        thread = thread,
                        selected = thread.id == state.selectedThreadId,
                        onSelect = { onSelectThread(thread) },
                        onRename = { onRenameThread(thread) },
                        onArchive = { onArchiveThread(thread) },
                        isPinned = thread.id in state.pinnedThreadIds,
                        onSetPinned = { onSetThreadPinned(thread, it) },
                        activityPhase = state.threadActivityFor(thread.id)
                            ?: thread.status.takeIf {
                                thread.id != state.selectedThreadId &&
                                    it.contains("active", true)
                            }
                                ?.let { ThreadActivityPhase.RUNNING },
                        unread = state.threadIsUnread(thread.id),
                    )
                }
            }
        }
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Computer, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(state.activeConnection?.name ?: "远程主机", style = MaterialTheme.typography.labelLarge)
                Text(
                    state.activeConnection?.let { "${it.username}@${it.host}" }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    state.remoteAccount?.let { account ->
                    account.email ?: account.planType ?: account.type
                        ?: if (account.canRunCodex) "自定义模型通道" else "需要登录 Codex"
                    }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.remoteAccount?.canRunCodex == false) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.Settings, contentDescription = "连接设置", modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun CompactSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.Search,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(7.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                )
            }
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "清除搜索", modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun ThreadSidebarRow(
    thread: RemoteThread,
    selected: Boolean,
    isPinned: Boolean,
    activityPhase: ThreadActivityPhase?,
    unread: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onArchive: () -> Unit,
    onSetPinned: (Boolean) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(CodexRadius.small))
            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
            .clickable(onClick = onSelect)
            .padding(start = 10.dp, end = 3.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                thread.title,
                modifier = Modifier.testTag("sidebar-thread-title-${thread.id}"),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                formatThreadTime(thread.updatedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (activityPhase != null) {
            ThreadActivityBadge(activityPhase, unread)
            Spacer(Modifier.width(5.dp))
        }
        if (isPinned) {
            Icon(
                Icons.Outlined.PushPin,
                contentDescription = "已置顶",
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(4.dp))
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "任务操作", modifier = Modifier.size(17.dp))
            }
            ThreadActionsMenu(
                expanded = menuOpen,
                onDismiss = { menuOpen = false },
                onRename = {
                    menuOpen = false
                    onRename()
                },
                onArchive = {
                    menuOpen = false
                    onArchive()
                },
                isPinned = isPinned,
                onSetPinned = {
                    menuOpen = false
                    onSetPinned(it)
                },
            )
        }
    }
}

@Composable
private fun ThreadActivityBadge(phase: ThreadActivityPhase, unread: Boolean) {
    val (label, color) = when (phase) {
        ThreadActivityPhase.RUNNING -> "运行中" to MaterialTheme.colorScheme.primary
        ThreadActivityPhase.APPROVAL -> "待审批" to MaterialTheme.colorScheme.tertiary
        ThreadActivityPhase.COMPLETED -> "已完成" to MaterialTheme.colorScheme.primary
        ThreadActivityPhase.FAILED -> "失败" to MaterialTheme.colorScheme.error
    }
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(5.dp),
    ) {
        Text(
            if (unread && phase == ThreadActivityPhase.COMPLETED) "$label · 未读" else label,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun ThreadActionsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onArchive: () -> Unit,
    onCompact: (() -> Unit)? = null,
    compactEnabled: Boolean = true,
    onFork: (() -> Unit)? = null,
    onChanges: (() -> Unit)? = null,
    onReview: (() -> Unit)? = null,
    isPinned: Boolean? = null,
    onSetPinned: (Boolean) -> Unit = {},
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
                text = { Text("重命名") },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
            onClick = onRename,
        )
        onCompact?.let { compact ->
            DropdownMenuItem(
                text = { Text("压缩上下文") },
                leadingIcon = { Icon(Icons.Outlined.Compress, contentDescription = null) },
                enabled = compactEnabled,
                onClick = compact,
            )
        }
        onFork?.let { fork ->
            DropdownMenuItem(
                text = { Text("分叉任务") },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.CallSplit, contentDescription = null) },
                onClick = fork,
            )
        }
        onChanges?.let { changes ->
            DropdownMenuItem(
                text = { Text("查看 Changes") },
                leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null) },
                onClick = changes,
            )
        }
        onReview?.let { review ->
            DropdownMenuItem(
                text = { Text("审查变更") },
                leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null) },
                onClick = review,
            )
        }
        if (isPinned != null) {
            DropdownMenuItem(
                text = { Text(if (isPinned) "取消置顶" else "置顶") },
                leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                onClick = { onSetPinned(!isPinned) },
            )
        }
        DropdownMenuItem(
                text = { Text("归档") },
            leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
            onClick = onArchive,
        )
    }
}

@Composable
private fun SidebarAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(CodexRadius.small))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SidebarSectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, top = 10.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceContent(
    state: AppUiState,
    showMenu: Boolean,
    onMenu: () -> Unit,
    onSend: (String, List<ComposerMention>, List<ComposerImageAttachment>, List<ComposerFileAttachment>, Boolean) -> Unit,
    onLoadComposerCatalog: () -> Unit,
    onSearchRemoteFiles: (String) -> Unit,
    onOpenChanges: () -> Unit,
    onClearChanges: () -> Unit,
    onStageChangedFile: (String) -> Unit,
    onUnstageChangedFile: (String) -> Unit,
    onStageAllChanges: () -> Unit,
    onRevertChangedFile: (String, Boolean) -> Unit,
    onCommitChanges: (String) -> Unit,
    onInboundShareConsumed: (String) -> Unit,
    onDiscardPendingSubmission: () -> Unit,
    onEditUserMessage: (TimelineItem) -> Unit,
    onComposerEditHandled: () -> Unit,
    onComposerSubmissionRestored: () -> Unit,
    onReconnect: () -> Unit,
    onStop: () -> Unit,
    onLoadOlderHistory: () -> Unit,
    onCompactThread: () -> Unit,
    onForkThread: () -> Unit,
    onStartReview: (ReviewTargetKind, String) -> Unit,
    onRunInit: () -> Unit,
    onLoadMcpStatus: () -> Unit,
    onReloadMcpServers: () -> Unit,
    onStartMcpLogin: (String) -> Unit,
    onReadMcpResource: (String, String) -> Unit,
    onCallMcpTool: (String, String, String) -> Unit,
    onClearMcpResult: () -> Unit,
    onReloadSkills: () -> Unit,
    onLoadPluginCatalog: () -> Unit,
    onSetSkillEnabled: (RemoteSkill, Boolean) -> Unit,
    onInstallPlugin: (RemotePlugin) -> Unit,
    onUninstallPlugin: (RemotePlugin) -> Unit,
    onSubmitFeedback: (String, String) -> Unit,
    onSetGoal: (String) -> Unit,
    onSetGoalStatus: (ThreadGoalStatus) -> Unit,
    onClearGoal: () -> Unit,
    onShowStatus: () -> Unit,
    onNewThread: () -> Unit,
    onRenameCurrentThread: () -> Unit,
    onArchiveCurrentThread: () -> Unit,
    onSetModel: (String) -> Unit,
    onSetReasoningEffort: (String) -> Unit,
    onSetServiceTier: (String?) -> Unit,
    onSetCollaborationMode: (String) -> Unit,
    onSetPermissionProfile: (String?) -> Unit,
    onSetPermissionMode: (PermissionMode) -> Unit,
    onLoadRemoteDirectory: (String) -> Unit,
    onClearRemoteDirectory: () -> Unit,
    onOpenProjectPicker: () -> Unit,
    onSwitchConnection: (SavedConnection) -> Unit,
    onStartLogin: () -> Unit,
    onOpenConnections: () -> Unit,
    onDismissNotice: () -> Unit,
    onFetchRemoteAsset: (String, Boolean) -> Unit,
    onStartTerminal: () -> Unit,
    onStopTerminal: () -> Unit,
    onClearTerminal: () -> Unit,
    onSendTerminalInput: (String) -> Unit,
    onResizeTerminal: (Int, Int) -> Unit,
    modifier: Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val translator = LocalLanguageTranslator.current
    var showGoalEditor by rememberSaveable(state.selectedThreadId) { mutableStateOf(false) }
    var pendingGoalObjective by rememberSaveable(state.selectedThreadId) { mutableStateOf<String?>(null) }
    var showReviewDialog by rememberSaveable(state.selectedThreadId) { mutableStateOf(false) }
    var showChanges by rememberSaveable(state.selectedThreadId) { mutableStateOf(false) }
    var showTerminal by rememberSaveable { mutableStateOf(false) }
    var showMcpDialog by rememberSaveable { mutableStateOf(false) }
    var showSkillsPlugins by rememberSaveable { mutableStateOf(false) }
    var showStatusDialog by rememberSaveable { mutableStateOf(false) }
    var showFeedbackDialog by rememberSaveable { mutableStateOf(false) }
    var selectedRemoteFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRemoteFileLabel by rememberSaveable { mutableStateOf("") }
    val selectedRemoteFile = selectedRemoteFilePath?.let { RemoteFileReference(it, selectedRemoteFileLabel) }
    val conversationKey = state.selectedThreadId ?: "project:${state.selectedProjectPath.orEmpty()}"
    val conversationListState = rememberSaveable(conversationKey, saver = LazyListState.Saver) {
        LazyListState()
    }
    var followLatest by rememberSaveable(conversationKey) { mutableStateOf(true) }
    var hasPositionedConversation by rememberSaveable(conversationKey) { mutableStateOf(false) }
    val currentThread = state.threads.firstOrNull { it.id == state.selectedThreadId }
    val hasCachedTimeline = state.selectedThreadId != null && state.timeline.isNotEmpty()
    val remoteAssetUi = RemoteAssetUiContext(
        basePath = currentThread?.cwd ?: state.selectedProjectPath.orEmpty(),
        homePath = remoteHomePath(state.remoteServer?.codexHome),
        platform = state.activeConnection?.platform ?: RemotePlatform.AUTO,
        assets = state.remoteAssets,
        autoFetchImages = state.shouldAutoFetchRemoteImages,
        dataSaverActive = state.isDataSaverActive,
        onFetch = onFetchRemoteAsset,
        onOpenFile = { reference ->
            selectedRemoteFilePath = reference.remotePath
            selectedRemoteFileLabel = reference.label
            onFetchRemoteAsset(reference.remotePath, false)
        },
    )
    val canCompose = state.connectionStatus == ConnectionStatus.CONNECTED &&
        state.remoteAccount?.canRunCodex == true &&
        state.models.isNotEmpty()
    LaunchedEffect(state.notice) {
        state.notice?.let {
            snackbarHostState.showSnackbar(translator.translate(it))
            onDismissNotice()
        }
    }
    val currentSnackbar = snackbarHostState.currentSnackbarData
    val contentFocusManager = LocalFocusManager.current
    val contentKeyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(state.threadGoal?.objective, state.isGoalLoading, state.goalError) {
        val pending = pendingGoalObjective ?: return@LaunchedEffect
        if (!state.isGoalLoading && state.goalError == null && state.threadGoal?.objective == pending) {
            showGoalEditor = false
            pendingGoalObjective = null
        }
    }
    CompositionLocalProvider(LocalRemoteAssetUiContext provides remoteAssetUi) {
        Scaffold(
        modifier = modifier.pointerInput(currentSnackbar) {
            detectTapGestures(onTap = {
                currentSnackbar?.dismiss()
                contentFocusManager.clearFocus(force = true)
                contentKeyboardController?.hide()
            })
        },
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                modifier = Modifier.statusBarsPadding(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showMenu) {
                            IconButton(onClick = onMenu) { Icon(Icons.Outlined.Menu, contentDescription = "打开会话") }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                currentThread?.title
                                    ?: state.projects.firstOrNull { it.path == state.selectedProjectPath }?.name
                                    ?: state.activeConnection?.name.orEmpty(),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ConnectionIndicator(state)
                        }
                        if (state.connectionStatus == ConnectionStatus.CONNECTED || currentThread != null) {
                            val connected = state.connectionStatus == ConnectionStatus.CONNECTED
                            ThreadHeaderOverflow(
                                onOpenSkillsPlugins = if (connected) {
                                    { showSkillsPlugins = true }
                                } else {
                                    null
                                },
                                onOpenMcp = if (connected) {
                                    {
                                        showMcpDialog = true
                                        onLoadMcpStatus()
                                    }
                                } else {
                                    null
                                },
                                onOpenTerminal = if (connected) {
                                    { showTerminal = true }
                                } else {
                                    null
                                },
                                onRename = currentThread?.let { { onRenameCurrentThread() } },
                                onCompact = currentThread?.let { { onCompactThread() } },
                                compactEnabled = !state.isTurnRunning,
                                onFork = currentThread?.let { { onForkThread() } },
                                onChanges = currentThread?.let {
                                    {
                                        showChanges = true
                                        onOpenChanges()
                                    }
                                },
                                onReview = currentThread?.let { { showReviewDialog = true } },
                                onArchive = currentThread?.let { { onArchiveCurrentThread() } },
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        },
    ) { padding ->
        when (state.connectionStatus) {
            ConnectionStatus.CONNECTING -> if (hasCachedTimeline) {
                CachedConversationState(
                    state = state,
                    listState = conversationListState,
                    followLatest = followLatest,
                    onFollowLatestChange = { followLatest = it },
                    hasPositionedConversation = hasPositionedConversation,
                    onConversationPositioned = { hasPositionedConversation = true },
                    onLoadOlderHistory = onLoadOlderHistory,
                    onEditUserMessage = onEditUserMessage,
                    message = state.connectionMessage.ifBlank { "正在重新连接…" },
                    actionLabel = "重新连接",
                    onAction = onReconnect,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            } else ConnectionState(
                icon = null,
        title = "正在通过 SSH 连接",
                detail = state.connectionMessage,
                loading = true,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
            ConnectionStatus.ERROR -> if (hasCachedTimeline) {
                CachedConversationState(
                    state = state,
                    listState = conversationListState,
                    followLatest = followLatest,
                    onFollowLatestChange = { followLatest = it },
                    hasPositionedConversation = hasPositionedConversation,
                    onConversationPositioned = { hasPositionedConversation = true },
                    onLoadOlderHistory = onLoadOlderHistory,
                    onEditUserMessage = onEditUserMessage,
                    message = "连接失败，正在显示本地缓存",
                    actionLabel = "重新连接",
                    onAction = onReconnect,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            } else ConnectionState(
                icon = Icons.Outlined.ErrorOutline,
        title = "连接失败",
                detail = state.connectionMessage,
                loading = false,
                action = onReconnect,
                actionLabel = "重新连接",
                secondaryAction = onOpenConnections,
                secondaryActionLabel = "连接列表",
                modifier = Modifier.fillMaxSize().padding(padding),
            )
            ConnectionStatus.CONNECTED -> when {
                state.remoteAccount?.canRunCodex != true -> RemoteAuthenticationState(
                    loading = state.isLoginStarting,
                    onLogin = onStartLogin,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
                state.models.isEmpty() -> ConnectionState(
                    icon = Icons.Outlined.ErrorOutline,
        title = "无远程模型",
                    detail = "远端 app-server 没有返回可用模型。请检查远端 Codex 版本和模型提供方配置。",
                    loading = false,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
                else -> Column(Modifier.fillMaxSize().padding(padding)) {
                    CompositionLocalProvider(
                        LocalConversationFontScale provides state.fontSettings.conversationScale,
                    ) {
                        ProvideFontScale(
                            state.fontSettings.conversationScale / state.fontSettings.interfaceScale,
                        ) {
                            Conversation(
                                state = state,
                                listState = conversationListState,
                                followLatest = followLatest,
                                onFollowLatestChange = { followLatest = it },
                                hasPositionedConversation = hasPositionedConversation,
                                onConversationPositioned = { hasPositionedConversation = true },
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                onLoadOlderHistory = onLoadOlderHistory,
                                onEditUserMessage = onEditUserMessage,
                            )
                        }
                    }
                    if (canCompose) {
                        ProvideFontScale(
                            state.fontSettings.composerScale / state.fontSettings.interfaceScale,
                        ) {
                            Composer(
                                state = state,
                                onSend = onSend,
                                onLoadComposerCatalog = onLoadComposerCatalog,
                                onSearchRemoteFiles = onSearchRemoteFiles,
                                onInboundShareConsumed = onInboundShareConsumed,
                                onDiscardPendingSubmission = onDiscardPendingSubmission,
                                onComposerSubmissionRestored = onComposerSubmissionRestored,
                                onComposerEditHandled = onComposerEditHandled,
                                onStop = onStop,
                                onCompactThread = onCompactThread,
                                onForkThread = onForkThread,
                                onOpenReview = {
                                    if (state.selectedThreadId == null) {
                                        onStartReview(ReviewTargetKind.UNCOMMITTED_CHANGES, "")
                                    } else {
                                        showReviewDialog = true
                                    }
                                },
                                onRunInit = onRunInit,
                                onOpenMcpStatus = {
                                    showMcpDialog = true
                                    onLoadMcpStatus()
                                },
                                onOpenFeedback = { showFeedbackDialog = true },
                                onEditGoal = { showGoalEditor = true },
                                onSetGoalStatus = onSetGoalStatus,
                                onClearGoal = onClearGoal,
                                onShowStatus = {
                                    showStatusDialog = true
                                    onShowStatus()
                                },
                                onNewThread = onNewThread,
                                onRenameCurrentThread = onRenameCurrentThread,
                                onArchiveCurrentThread = onArchiveCurrentThread,
                                onSetModel = onSetModel,
                                onSetReasoningEffort = onSetReasoningEffort,
                                onSetServiceTier = onSetServiceTier,
                                onSetCollaborationMode = onSetCollaborationMode,
                                onSetPermissionProfile = onSetPermissionProfile,
                                onSetPermissionMode = onSetPermissionMode,
                                onLoadRemoteDirectory = onLoadRemoteDirectory,
                                onClearRemoteDirectory = onClearRemoteDirectory,
                                onOpenProjectPicker = onOpenProjectPicker,
                                onSwitchConnection = onSwitchConnection,
                                onOpenConnections = onOpenConnections,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            ConnectionStatus.DISCONNECTED -> if (hasCachedTimeline) {
                CachedConversationState(
                    state = state,
                    listState = conversationListState,
                    followLatest = followLatest,
                    onFollowLatestChange = { followLatest = it },
                    hasPositionedConversation = hasPositionedConversation,
                    onConversationPositioned = { hasPositionedConversation = true },
                    onLoadOlderHistory = onLoadOlderHistory,
                    onEditUserMessage = onEditUserMessage,
                    message = "连接已断开，正在显示本地缓存",
                    actionLabel = "重新连接",
                    onAction = onReconnect,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            } else ConnectionState(
                icon = Icons.Outlined.Computer,
        title = "已断开",
                detail = state.activeConnection?.name.orEmpty(),
                loading = false,
                action = onReconnect,
                actionLabel = "重新连接",
                secondaryAction = onOpenConnections,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
        }
    }
    selectedRemoteFile?.let { reference ->
        RemoteFileDialog(
            reference = reference,
            state = state.remoteAssets[reference.remotePath],
            onRetry = { onFetchRemoteAsset(reference.remotePath, false) },
            onDismiss = {
                selectedRemoteFilePath = null
                selectedRemoteFileLabel = ""
            },
        )
    }
    if (showGoalEditor) {
        GoalEditorDialog(
            initialObjective = state.threadGoal?.objective.orEmpty(),
            isSaving = state.isGoalLoading,
            error = state.goalError,
            onDismiss = {
                showGoalEditor = false
                pendingGoalObjective = null
            },
            onSave = { objective ->
                pendingGoalObjective = objective.trim()
                onSetGoal(objective)
            },
        )
    }
    if (showReviewDialog) {
        ReviewDialog(
            onDismiss = { showReviewDialog = false },
            onStart = { kind, value ->
                showReviewDialog = false
                onStartReview(kind, value)
            },
        )
    }
    if (showChanges) {
        ChangesDialog(
            state = state,
            onDismiss = {
                showChanges = false
                onClearChanges()
            },
            onRefresh = onOpenChanges,
            onStartReview = onStartReview,
            onStage = onStageChangedFile,
            onUnstage = onUnstageChangedFile,
            onStageAll = onStageAllChanges,
            onRevert = onRevertChangedFile,
            onCommit = onCommitChanges,
        )
    }
    if (showTerminal) {
        TerminalDialog(
            state = state,
            onClose = { showTerminal = false },
            onStart = onStartTerminal,
            onStop = onStopTerminal,
            onClear = onClearTerminal,
            onSend = onSendTerminalInput,
            onResize = onResizeTerminal,
        )
    }
    if (showSkillsPlugins) {
        SkillsPluginsDialog(
            state = state,
            onDismiss = { showSkillsPlugins = false },
            onReloadSkills = onReloadSkills,
            onLoadPluginCatalog = onLoadPluginCatalog,
            onSetSkillEnabled = onSetSkillEnabled,
            onInstallPlugin = onInstallPlugin,
            onUninstallPlugin = onUninstallPlugin,
        )
    }
    if (showMcpDialog) {
        McpBrowserDialog(
            state = state,
            onDismiss = {
                showMcpDialog = false
                onClearMcpResult()
            },
            onRefresh = onReloadMcpServers,
            onLogin = onStartMcpLogin,
            onReadResource = onReadMcpResource,
            onCallTool = onCallMcpTool,
            onClearResult = onClearMcpResult,
        )
    }
    if (showStatusDialog) {
        RemoteStatusDialog(state = state, onDismiss = { showStatusDialog = false })
    }
    if (showFeedbackDialog) {
        FeedbackDialog(
            isSubmitting = state.isFeedbackSubmitting,
            error = state.feedbackError,
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { classification, reason ->
                showFeedbackDialog = false
                onSubmitFeedback(classification, reason)
            },
        )
    }
}

@Composable
private fun CachedConversationState(
    state: AppUiState,
    listState: LazyListState,
    followLatest: Boolean,
    onFollowLatestChange: (Boolean) -> Unit,
    hasPositionedConversation: Boolean,
    onConversationPositioned: () -> Unit,
    onLoadOlderHistory: () -> Unit,
    onEditUserMessage: (TimelineItem) -> Unit = {},
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Surface(color = MaterialTheme.colorScheme.errorContainer) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = message,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
        CompositionLocalProvider(
            LocalConversationFontScale provides state.fontSettings.conversationScale,
        ) {
            ProvideFontScale(
                state.fontSettings.conversationScale / state.fontSettings.interfaceScale,
            ) {
                Conversation(
                    state = state,
                    listState = listState,
                    followLatest = followLatest,
                    onFollowLatestChange = onFollowLatestChange,
                    hasPositionedConversation = hasPositionedConversation,
                    onConversationPositioned = onConversationPositioned,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    onLoadOlderHistory = onLoadOlderHistory,
                    onEditUserMessage = onEditUserMessage,
                )
            }
        }
    }
}

@Composable
private fun ThreadHeaderOverflow(
    onOpenSkillsPlugins: (() -> Unit)?,
    onOpenMcp: (() -> Unit)?,
    onOpenTerminal: (() -> Unit)?,
    onRename: (() -> Unit)?,
    onCompact: (() -> Unit)?,
    compactEnabled: Boolean,
    onFork: (() -> Unit)?,
    onChanges: (() -> Unit)?,
    onReview: (() -> Unit)?,
    onArchive: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("thread-header-actions"),
        ) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "任务操作")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            onOpenSkillsPlugins?.let { open ->
                DropdownMenuItem(
                    text = { Text("Skills 与插件") },
                    leadingIcon = { Icon(Icons.Outlined.Extension, contentDescription = null) },
                    onClick = {
                        expanded = false
                        open()
                    },
                )
            }
            onOpenMcp?.let { open ->
                DropdownMenuItem(
                    text = { Text("MCP") },
                    leadingIcon = { Icon(Icons.Outlined.Hub, contentDescription = null) },
                    onClick = {
                        expanded = false
                        open()
                    },
                )
            }
            onOpenTerminal?.let { open ->
                DropdownMenuItem(
                    text = { Text("终端") },
                    leadingIcon = { Icon(Icons.Outlined.Terminal, contentDescription = null) },
                    onClick = {
                        expanded = false
                        open()
                    },
                )
            }
            val hasToolItems = onOpenSkillsPlugins != null || onOpenMcp != null || onOpenTerminal != null
            val hasThreadItems = onRename != null || onCompact != null || onFork != null ||
                onChanges != null || onReview != null || onArchive != null
            if (hasToolItems && hasThreadItems) {
                HorizontalDivider(Modifier.padding(horizontal = 12.dp))
            }
            onRename?.let { rename ->
                DropdownMenuItem(
                    text = { Text("重命名") },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = {
                        expanded = false
                        rename()
                    },
                )
            }
            onCompact?.let { compact ->
                DropdownMenuItem(
                    text = { Text("压缩上下文") },
                    leadingIcon = { Icon(Icons.Outlined.Compress, contentDescription = null) },
                    enabled = compactEnabled,
                    onClick = {
                        expanded = false
                        compact()
                    },
                )
            }
            onFork?.let { fork ->
                DropdownMenuItem(
                    text = { Text("分叉任务") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.CallSplit, contentDescription = null) },
                    onClick = {
                        expanded = false
                        fork()
                    },
                )
            }
            onChanges?.let { changes ->
                DropdownMenuItem(
                    text = { Text("查看 Changes") },
                    leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null) },
                    onClick = {
                        expanded = false
                        changes()
                    },
                )
            }
            onReview?.let { review ->
                DropdownMenuItem(
                    text = { Text("审查变更") },
                    leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null) },
                    onClick = {
                        expanded = false
                        review()
                    },
                )
            }
            onArchive?.let { archive ->
                DropdownMenuItem(
                    text = { Text("归档") },
                    leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                    onClick = {
                        expanded = false
                        archive()
                    },
                )
            }
        }
    }
}

@Composable
private fun ConnectionIndicator(state: AppUiState) {
    var showContinuationHelp by remember { mutableStateOf(false) }
    val canExplainContinuation = state.connectionStatus == ConnectionStatus.CONNECTED &&
        state.remoteServer != null &&
        !state.remoteContinuationAvailable
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = when (state.connectionStatus) {
            ConnectionStatus.CONNECTED -> Color(0xFF30D158)
            ConnectionStatus.ERROR -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(
            state.activeConnection?.host.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (canExplainContinuation) {
            Spacer(Modifier.width(2.dp))
            IconButton(
                onClick = { showContinuationHelp = true },
                modifier = Modifier.size(24.dp),
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = "了解断线后继续运行",
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (showContinuationHelp) {
        ContinuationHelpDialog(onDismiss = { showContinuationHelp = false })
    }
}

@Composable
private fun ContinuationHelpDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("让任务在断线后继续") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "当前连接使用普通模式。手机锁屏、断网或 SSH 超时后，正在运行的任务会随连接中断。",
                )
                Text(
                    "如果 Codex 主机启用了常驻后台服务，任务会在主机上继续运行；重新连接后仍能看到进度和最终结果。",
                )
                Text(
                    "把下面这段话发给你的 Codex 主机：",
                    style = MaterialTheme.typography.labelLarge,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    SelectionContainer {
                        Text(
                            CONTINUATION_HOST_PROMPT,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Text(
                    "目前会自动识别 macOS 和 Linux 主机上的常驻服务；不会替你安装或启动任何服务。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("知道了") }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(CONTINUATION_HOST_PROMPT))
                    Toast.makeText(
                        context,
                        AppLanguageRuntime.translate(context, "已复制，可以发给主机上的 Codex"),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            ) {
                Text("复制给主机的话")
            }
        },
    )
}

private const val CONTINUATION_HOST_PROMPT =
    "请在我的 Codex 主机上启用常驻 app-server daemon，保留现有配置，不要升级 Codex。启用后，手机断线时任务仍能继续运行。"

internal data class TimelinePresentationItem(
    val item: TimelineItem,
    val sourceItemIds: List<String>,
    val processItems: List<TimelinePresentationItem> = emptyList(),
    val isActiveProcess: Boolean = false,
)

private data class HistoryScrollAnchor(val itemId: String, val itemOffset: Int)

internal fun groupConsecutiveCommands(timeline: List<TimelineItem>): List<TimelinePresentationItem> = buildList {
    var index = 0
    while (index < timeline.size) {
        val item = timeline[index]
        if (item.kind != TimelineKind.COMMAND) {
            add(TimelinePresentationItem(item, listOf(item.id)))
            index++
            continue
        }
        var end = index + 1
        while (end < timeline.size && timeline[end].kind == TimelineKind.COMMAND) end++
        val commands = timeline.subList(index, end)
        if (commands.size == 1) {
            add(TimelinePresentationItem(item, listOf(item.id)))
        } else {
            val status = when {
                commands.any { it.status.isTimelineItemRunning() } -> "inProgress"
                commands.any { it.status.equals("failed", ignoreCase = true) } -> "failed"
                else -> "completed"
            }
            val body = commands.mapIndexed { commandIndex, command ->
                buildString {
                    append(commandIndex + 1)
                    append(". ")
        append(command.title.ifBlank { "命令" })
                    if (command.body.isNotBlank()) {
                        append('\n')
                        append(command.body.trimEnd())
                    }
                }
            }.joinToString("\n\n")
            add(
                TimelinePresentationItem(
                    item = TimelineItem(
                        id = "command-group:${commands.first().id}",
                        kind = TimelineKind.COMMAND,
                        title = "运行了多个命令",
                        body = body,
                        status = status,
                    ),
                    sourceItemIds = commands.map(TimelineItem::id),
                ),
            )
        }
        index = end
    }
}

internal fun TimelineKind.isIntermediateProcess(): Boolean = when (this) {
    TimelineKind.REASONING,
    TimelineKind.PLAN,
    TimelineKind.COMMAND,
    TimelineKind.FILE_CHANGE,
    TimelineKind.TOOL,
    TimelineKind.REVIEW,
    TimelineKind.COMPACTION,
    -> true
    TimelineKind.USER,
    TimelineKind.AGENT,
    TimelineKind.ERROR,
    -> false
}

internal fun formatTurnDuration(durationMs: Long?): String? = durationMs?.let { raw ->
    val totalSeconds = (raw / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    if (minutes > 0) "$minutes 分 $seconds 秒" else "$seconds 秒"
}

internal fun buildConversationPresentation(
    timeline: List<TimelineItem>,
    isTurnRunning: Boolean,
    showThinkingProcess: Boolean = false,
): List<TimelinePresentationItem> {
    val grouped = groupConsecutiveCommands(timeline)
    val result = mutableListOf<TimelinePresentationItem>()
    var currentUser: TimelinePresentationItem? = null
    val pending = mutableListOf<TimelinePresentationItem>()

    fun processSummary(
        process: List<TimelinePresentationItem>,
        running: Boolean,
        activeThinking: Boolean,
    ): TimelinePresentationItem {
        val duration = currentUser?.item?.durationMs
        val anchor = currentUser?.item?.id ?: process.first().item.id
        val title = when {
            activeThinking -> "思考中"
            running -> "处理过程"
            else -> formatTurnDuration(duration)?.let { "用时 $it" } ?: "处理过程"
        }
        return TimelinePresentationItem(
            item = TimelineItem(
                id = if (activeThinking) "turn-thinking-$anchor" else "turn-summary-$anchor",
                kind = TimelineKind.TOOL,
                title = title,
                status = if (running) "inProgress" else "completed",
            ),
            sourceItemIds = process.flatMap { it.sourceItemIds },
            processItems = process,
            isActiveProcess = activeThinking,
        )
    }

    fun flushTurn(running: Boolean) {
        val process = pending.filter { it.item.kind.isIntermediateProcess() }
        val finalItems = pending.filterNot { it.item.kind.isIntermediateProcess() }
        if (!showThinkingProcess && running && finalItems.isEmpty() && process.isNotEmpty()) {
            result += processSummary(process, running = true, activeThinking = true)
            pending.clear()
            return
        }
        if (showThinkingProcess && running) {
            result += process
            result += finalItems
            pending.clear()
            return
        }
        if (!showThinkingProcess && running && finalItems.isNotEmpty()) {
            val snapshot = pending.toList()
            val lastOutputIndex = snapshot.indexOfLast { !it.item.kind.isIntermediateProcess() }
            val prefix = snapshot.subList(0, lastOutputIndex + 1)
            val trailing = snapshot.subList(lastOutputIndex + 1, snapshot.size)
            val prefixProcess = prefix.filter { it.item.kind.isIntermediateProcess() }
            val prefixOutputs = prefix.filterNot { it.item.kind.isIntermediateProcess() }
            if (prefixProcess.isNotEmpty()) {
                result += processSummary(prefixProcess, running = true, activeThinking = false)
            }
            result += prefixOutputs
            if (trailing.isNotEmpty()) {
                result += processSummary(trailing, running = true, activeThinking = true)
            }
            pending.clear()
            return
        }
        if (process.isNotEmpty()) {
            result += processSummary(process, running = false, activeThinking = false)
        }
        result += finalItems
        pending.clear()
    }

    grouped.forEach { presentation ->
        if (presentation.item.kind == TimelineKind.USER) {
            flushTurn(false)
            currentUser = presentation
            result += presentation
        } else {
            pending += presentation
        }
    }
    flushTurn(isTurnRunning)
    return result
}

@Composable
private fun Conversation(
    state: AppUiState,
    listState: LazyListState,
    followLatest: Boolean,
    onFollowLatestChange: (Boolean) -> Unit,
    hasPositionedConversation: Boolean,
    onConversationPositioned: () -> Unit,
    modifier: Modifier,
    onLoadOlderHistory: () -> Unit,
    onEditUserMessage: (TimelineItem) -> Unit = {},
) {
    val conversationKey = state.selectedThreadId ?: "project:${state.selectedProjectPath.orEmpty()}"
    val scrollScope = rememberCoroutineScope()
    val presentationTimeline = remember(state.timeline, state.isTurnRunning, state.showThinkingProcess) {
        buildConversationPresentation(state.timeline, state.isTurnRunning, state.showThinkingProcess)
    }
    val showWorkingRow = state.isTurnRunning &&
        presentationTimeline.lastOrNull()?.let { it.item.kind != TimelineKind.AGENT && !it.isActiveProcess } == true
    var pendingHistoryAnchor by remember(conversationKey) { mutableStateOf<HistoryScrollAnchor?>(null) }
    var programmaticScroll by remember(conversationKey) { mutableStateOf(false) }
    var handledScrollRequestId by rememberSaveable(conversationKey) {
        mutableStateOf(state.conversationScrollRequestId)
    }
    val historyHeaderVisible = state.hasOlderHistory ||
        state.isOlderHistoryLoading ||
        state.olderHistoryError != null

    fun visibleHistoryAnchor(): HistoryScrollAnchor? {
        val firstTimelineItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            item.key != HISTORY_CONTROL_KEY &&
                item.key != WORKING_ITEM_KEY &&
                item.key != BOTTOM_SENTINEL_KEY
        } ?: return null
        val itemId = firstTimelineItem.key as? String ?: return null
        val sourceItemId = presentationTimeline
            .firstOrNull { it.item.id == itemId }
            ?.sourceItemIds
            ?.lastOrNull()
            ?: itemId
        return HistoryScrollAnchor(sourceItemId, firstTimelineItem.offset)
    }

    if (state.timeline.isEmpty()) {
        val project = state.projects.firstOrNull { it.path == state.selectedProjectPath }
        Box(modifier, contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        Icons.Outlined.Psychology,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
        if (state.isBusy) "正在加载最近消息" else "我们要构建什么？",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (!state.isBusy) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "当前项目：${project?.name ?: "无"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (project == null || state.connectionStatus != ConnectionStatus.CONNECTED) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        state.connectionMessage,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.hasOlderHistory && !state.isBusy) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onLoadOlderHistory) {
                        Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("加载更早消息")
                    }
                }
            }
        }
        return
    }

    val requestOlderHistory = {
        if (state.hasOlderHistory && !state.isOlderHistoryLoading && pendingHistoryAnchor == null) {
            pendingHistoryAnchor = visibleHistoryAnchor()
            onLoadOlderHistory()
        }
    }

    LaunchedEffect(
        conversationKey,
        presentationTimeline.firstOrNull()?.item?.id,
        presentationTimeline.lastOrNull()?.item?.id,
        hasPositionedConversation,
    ) {
        if (hasPositionedConversation || presentationTimeline.isEmpty()) return@LaunchedEffect
        val leadingItems = if (historyHeaderVisible) 1 else 0
        val workingItems = if (showWorkingRow) 1 else 0
        programmaticScroll = true
        try {
            listState.scrollToAbsoluteBottom(leadingItems + presentationTimeline.size + workingItems)
            onFollowLatestChange(true)
            onConversationPositioned()
        } finally {
            programmaticScroll = false
        }
    }
    LaunchedEffect(listState, conversationKey, hasPositionedConversation) {
        if (!hasPositionedConversation) return@LaunchedEffect
        snapshotFlow {
            listState.isScrollInProgress to listState.canScrollForward
        }.distinctUntilChanged().collect { (isScrolling, canScrollForward) ->
            if (!programmaticScroll && isScrolling) onFollowLatestChange(!canScrollForward)
        }
    }
    LaunchedEffect(listState, conversationKey, hasPositionedConversation, followLatest) {
        if (!hasPositionedConversation || !followLatest) return@LaunchedEffect
        snapshotFlow {
            Triple(
                listState.canScrollForward,
                listState.isScrollInProgress,
                listState.layoutInfo.totalItemsCount,
            )
        }.distinctUntilChanged().collect { (canScrollForward, isScrolling, totalItemsCount) ->
            if (!canScrollForward || isScrolling || programmaticScroll || totalItemsCount == 0) {
                return@collect
            }
            // Markwon's AndroidView can grow after the LazyColumn's first positioning pass.
            withFrameNanos { }
            if (!listState.canScrollForward || listState.isScrollInProgress || programmaticScroll) {
                return@collect
            }
            programmaticScroll = true
            try {
                listState.scrollToAbsoluteBottom(totalItemsCount - 1)
            } finally {
                programmaticScroll = false
            }
        }
    }
    LaunchedEffect(
        listState,
        state.selectedThreadId,
        state.hasOlderHistory,
        state.isOlderHistoryLoading,
        pendingHistoryAnchor,
    ) {
        if (!state.hasOlderHistory || state.isOlderHistoryLoading || pendingHistoryAnchor != null) {
            return@LaunchedEffect
        }
        snapshotFlow { listState.firstVisibleItemIndex to listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (firstVisibleIndex, isScrolling) ->
                if (isScrolling && firstVisibleIndex <= HISTORY_PREFETCH_INDEX) requestOlderHistory()
            }
    }
    LaunchedEffect(
        listState,
        state.selectedThreadId,
        state.isOlderHistoryLoading,
        pendingHistoryAnchor != null,
        presentationTimeline.firstOrNull()?.item?.id,
    ) {
        if (!state.isOlderHistoryLoading || pendingHistoryAnchor == null) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
                item.key != HISTORY_CONTROL_KEY &&
                    item.key != WORKING_ITEM_KEY &&
                    item.key != BOTTOM_SENTINEL_KEY
            }?.let { item -> item.key to item.offset }
        }.distinctUntilChanged().collect {
            visibleHistoryAnchor()?.let { anchor -> pendingHistoryAnchor = anchor }
        }
    }
    LaunchedEffect(
        state.selectedThreadId,
        state.isOlderHistoryLoading,
        state.olderHistoryError,
        presentationTimeline.firstOrNull()?.item?.id,
    ) {
        val anchor = pendingHistoryAnchor ?: return@LaunchedEffect
        if (state.isOlderHistoryLoading) return@LaunchedEffect
        val timelineIndex = presentationTimeline.indexOfFirst { anchor.itemId in it.sourceItemIds }
        if (timelineIndex >= 0) {
            val leadingItems = if (historyHeaderVisible) 1 else 0
            programmaticScroll = true
            try {
                listState.scrollToItem(timelineIndex + leadingItems)
                withFrameNanos { }
                listState.scrollBy(-anchor.itemOffset.toFloat())
            } finally {
                programmaticScroll = false
            }
        }
        pendingHistoryAnchor = null
    }
    LaunchedEffect(
        state.selectedThreadId,
        presentationTimeline.size,
        presentationTimeline.lastOrNull()?.item?.body?.length,
        state.isTurnRunning,
        state.showThinkingProcess,
        historyHeaderVisible,
        pendingHistoryAnchor,
        followLatest,
        hasPositionedConversation,
    ) {
        if (!hasPositionedConversation || presentationTimeline.isEmpty() || !followLatest ||
            state.isOlderHistoryLoading || pendingHistoryAnchor != null
        ) {
            return@LaunchedEffect
        }
        val leadingItems = if (historyHeaderVisible) 1 else 0
        val workingItems = if (showWorkingRow) 1 else 0
        programmaticScroll = true
        try {
            listState.scrollToAbsoluteBottom(leadingItems + presentationTimeline.size + workingItems)
        } finally {
            programmaticScroll = false
        }
    }
    LaunchedEffect(
        state.conversationScrollRequestId,
        presentationTimeline.lastOrNull()?.item?.id,
    ) {
        val requestId = state.conversationScrollRequestId
        if (requestId <= handledScrollRequestId || presentationTimeline.isEmpty()) {
            return@LaunchedEffect
        }
        val leadingItems = if (historyHeaderVisible) 1 else 0
        val workingItems = if (showWorkingRow) 1 else 0
        programmaticScroll = true
        try {
            listState.scrollToAbsoluteBottom(leadingItems + presentationTimeline.size + workingItems)
            onFollowLatestChange(true)
            onConversationPositioned()
            handledScrollRequestId = requestId
        } finally {
            programmaticScroll = false
        }
    }

    Box(modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("conversation-list"),
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        if (historyHeaderVisible) {
            item(key = HISTORY_CONTROL_KEY) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("history-control"),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        state.isOlderHistoryLoading -> CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        state.olderHistoryError != null && state.hasOlderHistory -> TextButton(onClick = requestOlderHistory) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("重试加载更早消息", maxLines = 1)
                        }
                        state.olderHistoryError != null -> Text(
                            "无法继续加载更早消息",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        state.hasOlderHistory -> TextButton(onClick = requestOlderHistory) {
                            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("加载更早消息")
                        }
                    }
                }
            }
        }
            items(presentationTimeline, key = { it.item.id }) { presentation ->
                Box(
                    Modifier.fillMaxWidth().testTag("timeline-item-${presentation.item.id}"),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (presentation.processItems.isNotEmpty()) {
                        TurnProcessSummary(
                            presentation,
                            Modifier.fillMaxWidth().widthIn(max = 820.dp),
                        )
                    } else {
                        TimelineRow(
                            presentation.item,
                            Modifier.fillMaxWidth().widthIn(max = 820.dp),
                            onEditUserMessage = onEditUserMessage,
                        )
                    }
                }
            }
            if (showWorkingRow) {
                item(key = WORKING_ITEM_KEY) {
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            if (state.showThinkingProcess) "运行中" else "思考中",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item(key = BOTTOM_SENTINEL_KEY) {
                Spacer(Modifier.fillMaxWidth().height(1.dp).testTag("conversation-bottom"))
            }
        }
        if (!followLatest) {
            SmallFloatingActionButton(
                onClick = {
                    scrollScope.launch {
                        val lastIndex = listState.layoutInfo.totalItemsCount - 1
                        if (lastIndex >= 0) {
                            programmaticScroll = true
                            try {
                                listState.scrollToAbsoluteBottom(lastIndex, animate = true)
                                onFollowLatestChange(true)
                            } finally {
                                programmaticScroll = false
                            }
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                    .testTag("conversation-bottom-button"),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "回到最新消息")
            }
        }
    }
}

private const val HISTORY_CONTROL_KEY = "history-control"
private const val WORKING_ITEM_KEY = "working"
private const val BOTTOM_SENTINEL_KEY = "bottom-sentinel"
private const val HISTORY_PREFETCH_INDEX = 2

private suspend fun LazyListState.scrollToAbsoluteBottom(lastIndex: Int, animate: Boolean = false) {
    if (lastIndex < 0) return
    if (animate) animateScrollToItem(lastIndex) else scrollToItem(lastIndex)
    var attempts = 0
    var settledFrames = 0
    while (attempts++ < MAX_BOTTOM_SCROLL_STEPS) {
        withFrameNanos { }
        if (!canScrollForward) {
            settledFrames++
            if (settledFrames >= BOTTOM_LAYOUT_SETTLE_FRAMES) return
            continue
        }
        settledFrames = 0
        val layout = layoutInfo
        val viewportHeight = (layout.viewportEndOffset - layout.viewportStartOffset).coerceAtLeast(1)
        scrollBy(viewportHeight.toFloat())
    }
}

private const val MAX_BOTTOM_SCROLL_STEPS = 1_000
private const val BOTTOM_LAYOUT_SETTLE_FRAMES = 8

@Composable
private fun TurnProcessSummary(
    presentation: TimelinePresentationItem,
    modifier: Modifier,
) {
    var expanded by remember(presentation.item.id, presentation.item.status) { mutableStateOf(false) }
    Surface(
        modifier = modifier.animateContentSize().testTag("timeline-turn-summary-${presentation.item.id}"),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (presentation.isActiveProcess) {
                    CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        Icons.Outlined.SmartToy,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    presentation.item.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                    contentDescription = if (expanded) "收起处理过程" else "展开处理过程",
                    modifier = Modifier.size(18.dp),
                )
            }
            if (expanded) {
                HorizontalDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presentation.processItems.forEach { child ->
                        TimelineRow(child.item, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(
    item: TimelineItem,
    modifier: Modifier,
    onEditUserMessage: (TimelineItem) -> Unit = {},
) {
    val translator = LocalLanguageTranslator.current
    when (item.kind) {
        TimelineKind.USER -> {
            val userMessageColors = LocalUserMessageColors.current
            val clipboard = LocalClipboardManager.current
            val context = LocalContext.current
            Column(modifier = modifier, horizontalAlignment = Alignment.End) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(
                        modifier = Modifier.widthIn(max = 620.dp),
                        color = userMessageColors.container,
                        contentColor = userMessageColors.content,
                        shape = RoundedCornerShape(CodexRadius.card),
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                            if (item.images.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item.images.forEach { attachment ->
                                        TimelineImageAttachmentView(attachment)
                                    }
                                }
                            }
                            if (item.body.isNotBlank()) {
                                if (item.images.isNotEmpty()) Spacer(Modifier.height(9.dp))
                                SelectionContainer {
                                    Text(
                                        item.body,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = userMessageColors.content,
                                    )
                                }
                            }
                            if (item.isGoal) {
                                Spacer(Modifier.height(7.dp))
                                Row(
                                    modifier = Modifier.testTag("timeline-goal-${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Outlined.Flag,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = userMessageColors.content.copy(alpha = 0.72f),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        "作为目标发送",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = userMessageColors.content.copy(alpha = 0.72f),
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(item.body))
                            Toast.makeText(context, translator.translate("已复制消息"), Toast.LENGTH_SHORT).show()
                        },
                        enabled = item.body.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.testTag("user-message-copy-${item.id}"),
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("复制消息", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = { onEditUserMessage(item) },
                        enabled = item.turnId != null,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.testTag("user-message-edit-${item.id}"),
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("编辑消息", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        TimelineKind.AGENT -> AgentMessage(item, modifier)
        TimelineKind.REASONING -> ExpandableTool(
            modifier,
            Icons.Outlined.SmartToy,
        item.title.ifBlank { "推理" },
            item.body,
            item.status,
            expansionKey = item.id,
            autoCollapseOnComplete = false,
        )
        TimelineKind.PLAN -> ExpandableTool(
            modifier,
            Icons.AutoMirrored.Outlined.List,
        item.title.ifBlank { "计划" },
            item.body,
            item.status,
            expansionKey = item.id,
            autoCollapseOnComplete = true,
        )
        TimelineKind.COMMAND -> ExpandableTool(
        modifier,
        Icons.Outlined.Terminal,
        if (item.id.startsWith("command-group:")) {
            item.title.ifBlank { "运行了多个命令" }
        } else {
            "运行了一个命令"
        },
        commandBodyForDisplay(
            if (item.id.startsWith("command-group:")) "" else item.title,
            item.body,
        ),
        item.status,
            expansionKey = item.id, mono = true, autoCollapseOnComplete = false,
        )
        TimelineKind.FILE_CHANGE -> FileChangesTool(item, modifier)
        TimelineKind.TOOL -> ExpandableTool(
        modifier, Icons.Outlined.Build, item.title.ifBlank { "工具" }, item.body, item.status,
            expansionKey = item.id, mono = true, autoCollapseOnComplete = false,
        )
        TimelineKind.REVIEW -> ExpandableTool(
        modifier, Icons.Outlined.Code, item.title.ifBlank { "代码审查" }, item.body, item.status,
            expansionKey = item.id, autoCollapseOnComplete = false,
        )
        TimelineKind.COMPACTION -> Row(
            modifier = modifier.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HorizontalDivider(Modifier.weight(1f))
            Icon(
                Icons.Outlined.Compress,
                contentDescription = null,
                modifier = Modifier.padding(horizontal = 8.dp).size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
        item.title.ifBlank { "上下文已压缩" },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(Modifier.weight(1f).padding(start = 8.dp))
        }
        TimelineKind.ERROR -> ExpandableTool(
            modifier, Icons.Outlined.ErrorOutline, item.title.ifBlank { "错误" }, item.body, item.status,
            expansionKey = item.id,
        )
    }
}

@Composable
private fun TimelineImageAttachmentView(attachment: ComposerImageAttachment) {
    var image by remember(attachment.id, attachment.dataUrl) {
        mutableStateOf<ImageBitmap?>(null)
    }
    var showPreview by remember(attachment.id, attachment.dataUrl) {
        mutableStateOf(false)
    }
    LaunchedEffect(attachment.id, attachment.dataUrl) {
        image = withContext(Dispatchers.IO) {
            decodeComposerImageDataUrl(attachment.dataUrl, maxDimension = 1_024)
        }
    }
    val bitmap = image
    if (bitmap != null) {
        ComposeImage(
            bitmap = bitmap,
            contentDescription = attachment.displayName.ifBlank { "图片" },
            modifier = Modifier
                .widthIn(max = 320.dp)
                .heightIn(max = 320.dp)
                .clip(RoundedCornerShape(CodexRadius.card))
                .clickable { showPreview = true }
                .testTag("timeline-image-${attachment.id}"),
            contentScale = ContentScale.Fit,
        )
    } else {
        Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    attachment.displayName.ifBlank { "图片无法显示" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (showPreview) {
        ImagePreviewDialog(
            title = attachment.displayName.ifBlank { "图片" },
            loadImage = {
                decodeComposerImageDataUrl(attachment.dataUrl, maxDimension = 4_096)
            },
            onDismiss = { showPreview = false },
        )
    }
}

private fun decodeComposerImageDataUrl(dataUrl: String, maxDimension: Int): ImageBitmap? = runCatching {
    if (!dataUrl.startsWith("data:image/")) return@runCatching null
    val separator = dataUrl.indexOf(',')
    if (separator < 0 || !dataUrl.substring(0, separator).endsWith(";base64")) {
        return@runCatching null
    }
    val bytes = Base64.decode(dataUrl.substring(separator + 1), Base64.DEFAULT)
    if (bytes.isEmpty()) return@runCatching null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    val bitmap = BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply {
            inSampleSize = composerImageSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        },
    ) ?: return@runCatching null
    bitmap.asImageBitmap()
}.getOrNull()

@Composable
private fun FileChangesTool(item: TimelineItem, modifier: Modifier) {
    var expanded by remember(item.id) { mutableStateOf(false) }
    val counts = item.fileChanges.fold(0 to 0) { total, change ->
        val changeCounts = diffLineCounts(change.diff)
        total.first + changeCounts.first to total.second + changeCounts.second
    }
    val title = when (item.fileChanges.size) {
        0 -> item.title.ifBlank { "文件变更" }
        1 -> item.fileChanges.first().path
        else -> "已编辑 ${item.fileChanges.size} 个文件"
    }
    Surface(
        modifier = modifier.animateContentSize().testTag("file-changes-${item.id}"),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(9.dp))
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (counts.first > 0) {
                    Text(
                        "+${counts.first}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                if (counts.second > 0) {
                    Text("-${counts.second}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(7.dp))
                }
                Icon(
                    if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                    contentDescription = if (expanded) "收起文件修改" else "展开文件修改",
                    modifier = Modifier.size(18.dp),
                )
            }
            if (expanded) {
                HorizontalDivider()
                if (item.fileChanges.isEmpty()) {
                    Text(
        item.body.ifBlank { "无文件详情" },
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        style = MonoText,
                    )
                } else {
                    item.fileChanges.forEachIndexed { index, change ->
                        FileChangeBlock(change)
                        if (index != item.fileChanges.lastIndex) HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun FileChangeBlock(change: FileChangeSummary) {
    val counts = diffLineCounts(change.diff)
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                change.path,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(CodexRadius.small),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Text(
                    change.kind.displayFileChangeKind(),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (counts.first > 0 || counts.second > 0) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "+${counts.first}  -${counts.second}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (change.diff.isNotBlank()) {
            Column(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                change.diff.lineSequence().forEach { line ->
                    val background = when {
                        line.startsWith("+") && !line.startsWith("+++") ->
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        line.startsWith("-") && !line.startsWith("---") ->
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        else -> Color.Transparent
                    }
                    Text(
                        line.ifEmpty { " " },
                        modifier = Modifier.widthIn(min = 680.dp).background(background)
                            .padding(horizontal = 12.dp, vertical = 1.dp),
                        style = MonoText,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

internal fun diffLineCounts(diff: String): Pair<Int, Int> {
    var additions = 0
    var deletions = 0
    diff.lineSequence().forEach { line ->
        when {
            line.startsWith("+") && !line.startsWith("+++") -> additions++
            line.startsWith("-") && !line.startsWith("---") -> deletions++
        }
    }
    return additions to deletions
}

private fun String.displayFileChangeKind(): String = when (lowercase()) {
        "add", "added", "create", "created" -> "新增"
        "delete", "deleted", "remove", "removed" -> "删除"
        "rename", "renamed", "move", "moved" -> "重命名"
        else -> "修改"
}

@Composable
private fun ExpandableTool(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    body: String,
    status: String,
    expansionKey: String,
    mono: Boolean = false,
    autoCollapseOnComplete: Boolean = false,
) {
    var expanded by remember(expansionKey) {
        mutableStateOf(autoCollapseOnComplete && status.isTimelineItemRunning())
    }
    LaunchedEffect(expansionKey, status, autoCollapseOnComplete) {
        if (autoCollapseOnComplete) expanded = status.isTimelineItemRunning()
    }
    Surface(
        modifier = modifier.animateContentSize().testTag("timeline-tool-$expansionKey"),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(9.dp))
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (status.isNotBlank()) Text(status.displayStatus(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Icon(
                    if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                    contentDescription = if (expanded) "收起" else "展开",
                    modifier = Modifier.size(18.dp),
                )
            }
            if (expanded && body.isNotBlank()) {
                HorizontalDivider()
                SelectionContainer {
                    Text(
                        body,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                            .testTag("timeline-tool-body-$expansionKey"),
                        style = if (mono) MonoText else MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

internal fun String.isTimelineItemRunning(): Boolean =
    equals("inProgress", ignoreCase = true) ||
        equals("in_progress", ignoreCase = true) ||
        equals("running", ignoreCase = true) ||
        equals("started", ignoreCase = true)

internal fun isGenericCommandTitle(title: String): Boolean {
    val normalized = title.trim()
    return normalized.isBlank() ||
        normalized.contains("运行了一段代码") ||
        normalized.equals("运行代码", ignoreCase = true) ||
        normalized.equals("run code", ignoreCase = true) ||
        normalized.equals("ran code", ignoreCase = true)
}

internal fun commandBodyForDisplay(title: String, body: String): String = buildString {
    val command = title.trim().takeUnless(::isGenericCommandTitle)
    if (command != null) {
        append("$ ")
        append(command)
    }
    val output = body.trimEnd()
    if (output.isNotBlank()) {
        if (isNotEmpty()) append("\n\n")
        append(output)
    }
}.ifBlank { "（无输出）" }

internal fun String.displayStatus(): String = when {
    isTimelineItemRunning() -> "运行中"
    equals("completed", ignoreCase = true) -> "已完成"
    equals("failed", ignoreCase = true) -> "失败"
    equals("cancelled", ignoreCase = true) || equals("canceled", ignoreCase = true) -> "已取消"
    equals("interrupted", ignoreCase = true) -> "已中断"
    else -> this
}

@Composable
private fun AgentMessage(item: TimelineItem, modifier: Modifier = Modifier) {
    val remoteUi = LocalRemoteAssetUiContext.current
    val imageReferences = remember(item.body, remoteUi.basePath, remoteUi.homePath, remoteUi.platform) {
        remoteImageReferences(item.body, remoteUi.basePath, remoteUi.homePath, remoteUi.platform)
    }
    val fileReferences = remember(item.body, remoteUi.basePath, remoteUi.homePath, remoteUi.platform) {
        remoteFileReferences(item.body, remoteUi.basePath, remoteUi.homePath, remoteUi.platform)
    }
    LaunchedEffect(imageReferences, remoteUi.basePath, remoteUi.homePath, remoteUi.platform) {
        if (remoteUi.autoFetchImages) {
            imageReferences.forEach { reference ->
                val state = remoteUi.assets[reference.remotePath]
                if (state?.asset == null && state?.isLoading != true) {
                    remoteUi.onFetch(reference.remotePath, true)
                }
            }
        }
    }
    val rendered = remember(item.body, remoteUi.assets, remoteUi.basePath, remoteUi.homePath, remoteUi.platform) {
        rewriteRemoteImageSources(
            markdown = item.body,
            basePath = remoteUi.basePath,
            homePath = remoteUi.homePath,
            platform = remoteUi.platform,
        )
    }
    Column(modifier) {
        MarkdownBody(rendered, Modifier.testTag("timeline-agent-${item.id}"))
        if (imageReferences.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                imageReferences.forEach { reference ->
                    RemoteImageAttachment(
                        reference = reference,
                        state = remoteUi.assets[reference.remotePath],
                        onRetry = { remoteUi.onFetch(reference.remotePath, true) },
                    )
                }
            }
        }
        if (fileReferences.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                fileReferences.forEach { reference ->
                    RemoteFileLink(
                        reference = reference,
                        state = remoteUi.assets[reference.remotePath],
                        onClick = { remoteUi.onOpenFile(reference) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteImageAttachment(
    reference: RemoteImageReference,
    state: RemoteAssetState?,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    val dataSaverActive = LocalRemoteAssetUiContext.current.dataSaverActive
    when {
        state?.isLoading == true -> Surface(
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 92.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(11.dp))
                Column {
                    Text(reference.label, style = MaterialTheme.typography.labelLarge)
                    Text(
                        "正在通过 SSH/SFTP 取回远端图片…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        state == null -> Surface(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onRetry),
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Image,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(reference.label, style = MaterialTheme.typography.labelLarge)
                    Text(
                        "点击取回远端图片",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        state.error != null -> Surface(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onRetry),
            shape = RoundedCornerShape(CodexRadius.card),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(reference.label, style = MaterialTheme.typography.labelLarge)
                    Text(
                        "${state.error} · 点击重试",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        state.asset != null -> {
            val asset = state.asset
            var image by remember(asset.localPath, dataSaverActive) { mutableStateOf<ImageBitmap?>(null) }
            var showPreview by remember(asset.localPath) { mutableStateOf(false) }
            LaunchedEffect(asset.localPath, dataSaverActive) {
                image = withContext(Dispatchers.IO) {
                    val maxDimension = if (dataSaverActive) 1_536 else 2_048
                    decodeSampledRemoteImage(asset.localPath, maxDimension)?.asImageBitmap()
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val bitmap = image
                if (bitmap != null) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val ratio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)
                        val previewHeight = (maxWidth / ratio).coerceAtMost(900.dp)
                        ComposeImage(
                            bitmap = bitmap,
                            contentDescription = reference.label,
                            modifier = Modifier.fillMaxWidth().height(previewHeight)
                                .clip(RoundedCornerShape(CodexRadius.card))
                                .clickable { showPreview = true }
                                .testTag("remote-image-${reference.remotePath}"),
                            contentScale = ContentScale.Fit,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        reference.label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = {
                        launchRemoteFile(context, asset, share = true)
                    }) {
                        Text("保存 / 分享")
                    }
                }
            }
            if (showPreview) {
                ImagePreviewDialog(
                    title = reference.label,
                    loadImage = {
                        decodeSampledRemoteImage(asset.localPath, maxDimension = 4_096)?.asImageBitmap()
                    },
                    onDismiss = { showPreview = false },
                    secondaryActionLabel = "保存 / 分享",
                    onSecondaryAction = { launchRemoteFile(context, asset, share = true) },
                )
            }
        }
    }
}

private fun decodeSampledRemoteImage(path: String, maxDimension: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDimension || bounds.outHeight / sampleSize > maxDimension) {
        sampleSize *= 2
    }
    return runCatching {
        BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        )
    }.getOrNull()
}

@Composable
private fun RemoteFileLink(
    reference: RemoteFileReference,
    state: RemoteAssetState?,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
            .testTag("remote-file-${reference.remotePath}"),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                state?.isLoading == true -> CircularProgressIndicator(
                    modifier = Modifier.size(17.dp),
                    strokeWidth = 1.8.dp,
                )
                state?.error != null -> Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
                else -> Icon(
                    Icons.Outlined.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    reference.label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        state?.isLoading == true -> "正在通过 SSH/SFTP 取回…"
                        state?.error != null -> "${state.error} · 点击重试"
                        state?.asset != null -> "已取回 · 点击打开或保存"
                        else -> "点击取回远端文件"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun RemoteFileDialog(
    reference: RemoteFileReference,
    state: RemoteAssetState?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val asset = state?.asset
    var showMediaPreview by remember(asset?.localPath) { mutableStateOf(false) }
    val previewableMedia = asset?.mimeType?.let {
        it.startsWith("audio/") || it.startsWith("video/") || it.startsWith("image/")
    } == true
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
        title = {
            Text(
                reference.label,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    when {
                        state?.isLoading == true -> "正在通过 SSH/SFTP 从远端取回文件…"
                        state?.error != null -> "取回失败：${state.error}"
                        asset != null -> "文件已取回到手机缓存，可以打开或分享保存。"
                        else -> "准备取回远端文件…"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    reference.remotePath,
                    style = MonoText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (state?.error != null) {
                    Button(onClick = onRetry) { Text("重试") }
                } else if (asset != null) {
                    if (previewableMedia) {
                        OutlinedButton(onClick = { showMediaPreview = true }) {
                            Text("预览")
                        }
                    }
                    TextButton(onClick = {
                        launchRemoteFile(context, asset, share = false)
                        onDismiss()
                    }) {
                        Text("打开")
                    }
                    Button(onClick = {
                        launchRemoteFile(context, asset, share = true)
                        onDismiss()
                    }) {
                        Text("分享 / 保存")
                    }
                } else {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
    if (showMediaPreview && asset != null) {
        MediaPreviewDialog(
            asset = asset,
            onDismiss = { showMediaPreview = false },
        )
    }
}

@Composable
private fun MediaPreviewDialog(
    asset: RemoteAsset,
    onDismiss: () -> Unit,
) {
    if (asset.mimeType.startsWith("image/")) {
        ImagePreviewDialog(
            title = asset.displayName,
            loadImage = {
                decodeSampledRemoteImage(asset.localPath, maxDimension = 4_096)?.asImageBitmap()
            },
            onDismiss = onDismiss,
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                asset.displayName,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            when {
                asset.mimeType.startsWith("video/") -> VideoPreview(asset.localPath)
                asset.mimeType.startsWith("audio/") -> AudioPreview(asset.localPath)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}

@Composable
private fun ImagePreviewDialog(
    title: String,
    loadImage: () -> ImageBitmap?,
    onDismiss: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    var bitmap by remember(title) { mutableStateOf<ImageBitmap?>(null) }
    var loading by remember(title) { mutableStateOf(true) }
    var scale by remember(title) { mutableFloatStateOf(1f) }
    var offset by remember(title) { mutableStateOf(Offset.Zero) }
    LaunchedEffect(title) {
        loading = true
        bitmap = withContext(Dispatchers.IO) {
            runCatching { loadImage() }.getOrNull()
        }
        loading = false
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("image-preview"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    TextButton(onClick = onSecondaryAction) {
                        Text(secondaryActionLabel, color = Color.White)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("image-preview-close")) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "关闭图片预览",
                        tint = Color.White,
                    )
                }
            }
            val current = bitmap
            when {
                loading -> CircularProgressIndicator(
                    Modifier.align(Alignment.Center),
                    color = Color.White,
                )
                current == null -> Text(
                    "无法加载图片",
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White,
                )
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 52.dp)
                            .pointerInput(title) {
                                detectTransformGestures { centroid, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                    if (nextScale <= 1.01f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        val maxX = (size.width * (nextScale - 1f)) / 2f
                                        val maxY = (size.height * (nextScale - 1f)) / 2f
                                        val zoomRatio = nextScale / scale
                                        offset = Offset(
                                            x = (offset.x + pan.x + (centroid.x - size.width / 2f) * (zoomRatio - 1f))
                                                .coerceIn(-maxX, maxX),
                                            y = (offset.y + pan.y + (centroid.y - size.height / 2f) * (zoomRatio - 1f))
                                                .coerceIn(-maxY, maxY),
                                        )
                                        scale = nextScale
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ComposeImage(
                            bitmap = current,
                            contentDescription = title,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                                .testTag("image-preview-image"),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPreview(path: String) {
    var videoView by remember(path) { mutableStateOf<VideoView?>(null) }
    AndroidView(
        modifier = Modifier.fillMaxWidth().height(260.dp),
        factory = { context ->
            val view = VideoView(context)
            val controller = MediaController(context).apply {
                setAnchorView(view)
            }
            view.apply {
                setVideoPath(path)
                setMediaController(controller)
                setOnPreparedListener { player ->
                    player.isLooping = false
                    start()
                }
                videoView = this
            }
        },
    )
    val activeVideoView = videoView
    DisposableEffect(activeVideoView) {
        onDispose { activeVideoView?.stopPlayback() }
    }
}

@Composable
private fun AudioPreview(path: String) {
    var player by remember(path) { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember(path) { mutableStateOf(false) }
    var durationMs by remember(path) { mutableStateOf(0) }
    var positionMs by remember(path) { mutableStateOf(0) }
    var playbackError by remember(path) { mutableStateOf<String?>(null) }
    LaunchedEffect(path) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                MediaPlayer().apply {
                    setDataSource(path)
                    prepare()
                }
            }.getOrNull()
        }
        player = loaded
        durationMs = loaded?.duration?.coerceAtLeast(0) ?: 0
        if (loaded == null) playbackError = "无法打开音频文件"
        loaded?.setOnCompletionListener {
            isPlaying = false
            positionMs = durationMs
        }
    }
    LaunchedEffect(isPlaying, player) {
        while (isPlaying) {
            player?.let { positionMs = it.currentPosition }
            delay(400)
        }
    }
    val activePlayer = player
    DisposableEffect(activePlayer) {
        onDispose {
            runCatching { activePlayer?.stop() }
            runCatching { activePlayer?.release() }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        playbackError?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        IconButton(
            enabled = player != null,
            onClick = {
                val current = player ?: return@IconButton
                runCatching {
                    if (isPlaying) {
                        current.pause()
                        positionMs = current.currentPosition
                    } else {
                        current.start()
                    }
                }.onSuccess {
                    playbackError = null
                    isPlaying = !isPlaying
                }.onFailure { error ->
                    playbackError = error.message ?: "音频播放失败"
                    isPlaying = false
                }
            },
        ) {
            Icon(
                if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = if (isPlaying) "暂停" else "播放",
                modifier = Modifier.size(42.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(formatMediaTime(positionMs), style = MaterialTheme.typography.bodySmall)
            Slider(
                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                onValueChange = { value ->
                    positionMs = value.toInt()
                    player?.seekTo(positionMs)
                },
                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                enabled = durationMs > 0,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text(formatMediaTime(durationMs), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun formatMediaTime(milliseconds: Int): String {
    val totalSeconds = milliseconds.coerceAtLeast(0) / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun launchRemoteFile(context: Context, asset: RemoteAsset, share: Boolean) {
    val file = File(asset.localPath)
    if (!file.exists()) {
        Toast.makeText(
            context,
            AppLanguageRuntime.translate(context, "文件缓存已失效，请重新取回"),
            Toast.LENGTH_SHORT,
        ).show()
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val intent = if (share) {
        Intent(Intent.ACTION_SEND).apply {
            type = asset.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(asset.displayName, uri)
        }
    } else {
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, asset.mimeType)
            clipData = ClipData.newRawUri(asset.displayName, uri)
        }
    }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    val chooser = Intent.createChooser(
        intent,
        AppLanguageRuntime.translate(context, if (share) "分享或保存文件" else "打开文件"),
    )
    try {
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            AppLanguageRuntime.translate(context, "手机上找不到可以处理此文件的 App"),
            Toast.LENGTH_LONG,
        ).show()
    }
}

@Composable
private fun MarkdownBody(text: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val conversationFontScale = LocalConversationFontScale.current
    val baseTextSizeSp = remember(context) {
        TextView(context).textSize / context.resources.displayMetrics.scaledDensity
    }
    val bodyTextSizeSp = baseTextSizeSp * conversationFontScale
    val latexTextSize = with(density) { MaterialTheme.typography.bodyLarge.fontSize.toPx() }
    val markwon = remember(context, latexTextSize) {
        Markwon.builder(context)
            .usePlugin(GlideImagesPlugin.create(context))
            .usePlugin(MarkwonInlineParserPlugin.create())
            .usePlugin(JLatexMathPlugin.create(latexTextSize) { builder -> builder.inlinesEnabled(true) })
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .build()
    }
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val rendered = remember(text) { normalizeLatexMarkdown(text) }
    AndroidView(
        factory = { viewContext ->
            TextView(viewContext).apply {
                setTextIsSelectable(true)
                movementMethod = LinkMovementMethod.getInstance()
                includeFontPadding = false
                setLineSpacing(0f, 1.12f)
            }
        },
        update = { textView ->
            textView.setTextColor(textColor)
            textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, bodyTextSizeSp)
            markwon.setMarkdown(textView, rendered)
        },
        modifier = modifier.fillMaxWidth(),
    )
}

internal fun normalizeLatexMarkdown(markdown: String): String {
    if ('$' !in markdown) return markdown
    val output = StringBuilder(markdown.length + 16)
    var index = 0
    var fenceCharacter: Char? = null
    var fenceLength = 0
    var inlineBackticks = 0
    while (index < markdown.length) {
        val character = markdown[index]
        if (character == '`' || character == '~') {
            var runEnd = index + 1
            while (runEnd < markdown.length && markdown[runEnd] == character) runEnd++
            val runLength = runEnd - index
            if (fenceCharacter != null) {
                if (character == fenceCharacter && runLength >= fenceLength) {
                    fenceCharacter = null
                    fenceLength = 0
                }
            } else if (inlineBackticks == 0 && runLength >= 3) {
                fenceCharacter = character
                fenceLength = runLength
            } else if (character == '`') {
                inlineBackticks = when {
                    inlineBackticks == 0 -> runLength
                    inlineBackticks == runLength -> 0
                    else -> inlineBackticks
                }
            }
            output.append(markdown, index, runEnd)
            index = runEnd
            continue
        }
        if (fenceCharacter != null || inlineBackticks > 0 || character != '$' || markdown.isEscapedAt(index)) {
            output.append(character)
            index++
            continue
        }
        if (markdown.startsWith("$$", index)) {
            output.append("$$")
            index += 2
            continue
        }
        if (markdown.getOrNull(index + 1)?.isWhitespace() != false) {
            output.append(character)
            index++
            continue
        }
        var closing = index + 1
        while (closing < markdown.length && markdown[closing] != '\n') {
            if (markdown[closing] == '$' && !markdown.isEscapedAt(closing) &&
                markdown.getOrNull(closing - 1)?.isWhitespace() == false &&
                markdown.getOrNull(closing + 1) != '$'
            ) {
                break
            }
            closing++
        }
        if (closing < markdown.length && markdown[closing] == '$') {
            output.append("$$")
            output.append(markdown, index + 1, closing)
            output.append("$$")
            index = closing + 1
        } else {
            output.append(character)
            index++
        }
    }
    return output.toString()
}

private fun String.isEscapedAt(index: Int): Boolean {
    var slashes = 0
    var cursor = index - 1
    while (cursor >= 0 && this[cursor] == '\\') {
        slashes++
        cursor--
    }
    return slashes % 2 == 1
}

internal fun shouldRestoreFailedSubmission(
    failedThreadId: String?,
    selectedThreadId: String?,
): Boolean = failedThreadId == selectedThreadId

@Composable
private fun Composer(
    state: AppUiState,
    onSend: (String, List<ComposerMention>, List<ComposerImageAttachment>, List<ComposerFileAttachment>, Boolean) -> Unit,
    onLoadComposerCatalog: () -> Unit,
    onSearchRemoteFiles: (String) -> Unit,
    onInboundShareConsumed: (String) -> Unit,
    onDiscardPendingSubmission: () -> Unit,
    onComposerSubmissionRestored: () -> Unit,
    onComposerEditHandled: () -> Unit = {},
    onStop: () -> Unit,
    onCompactThread: () -> Unit,
    onForkThread: () -> Unit,
    onOpenReview: () -> Unit,
    onRunInit: () -> Unit,
    onOpenMcpStatus: () -> Unit,
    onOpenFeedback: () -> Unit,
    onEditGoal: () -> Unit,
    onSetGoalStatus: (ThreadGoalStatus) -> Unit,
    onClearGoal: () -> Unit,
    onShowStatus: () -> Unit,
    onNewThread: () -> Unit,
    onRenameCurrentThread: () -> Unit,
    onArchiveCurrentThread: () -> Unit,
    onSetModel: (String) -> Unit,
    onSetReasoningEffort: (String) -> Unit,
    onSetServiceTier: (String?) -> Unit,
    onSetCollaborationMode: (String) -> Unit,
    onSetPermissionProfile: (String?) -> Unit,
    onSetPermissionMode: (PermissionMode) -> Unit,
    onLoadRemoteDirectory: (String) -> Unit,
    onClearRemoteDirectory: () -> Unit,
    onOpenProjectPicker: () -> Unit,
    onSwitchConnection: (SavedConnection) -> Unit,
    onOpenConnections: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember(state.selectedThreadId) { mutableStateOf(TextFieldValue()) }
    var selectedMentions by remember(state.selectedThreadId) { mutableStateOf(emptyList<ComposerMention>()) }
    var attachments by remember(state.selectedThreadId) { mutableStateOf(emptyList<ComposerImageAttachment>()) }
    var fileAttachments by remember(state.selectedThreadId) { mutableStateOf(emptyList<ComposerFileAttachment>()) }
    var attachmentError by remember(state.selectedThreadId) { mutableStateOf<String?>(null) }
    var mentionKindFilter by remember(state.selectedThreadId) { mutableStateOf<ComposerMentionKind?>(null) }
    var modelSettingsMenu by remember(state.selectedThreadId) { mutableStateOf(false) }
    var modelSettingsPage by remember(state.selectedThreadId) { mutableStateOf(ModelSettingsPage.ROOT) }
    var addMenuOpen by remember(state.selectedThreadId) { mutableStateOf(false) }
    var showRemotePathPicker by remember(state.selectedThreadId) { mutableStateOf(false) }
    var connectionMenuOpen by remember { mutableStateOf(false) }
    var goalModeActive by remember(state.selectedThreadId) { mutableStateOf(false) }
    var dismissedPlanItemId by remember(state.selectedThreadId) { mutableStateOf<String?>(null) }
    var restoredPendingSubmission by remember(state.selectedThreadId) { mutableStateOf(false) }
    var policyMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val composerTranslator = LocalLanguageTranslator.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val composerFocusRequester = remember { FocusRequester() }
    val composerScope = rememberCoroutineScope()
    val uploadFileLimitBytes = state.customDataSaverSettings.normalized().uploadFileLimitMb * 1024L * 1024L
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        composerScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    readComposerImageAttachment(
                        context = context,
                        uri = uri,
                        dataSaver = state.isDataSaverActive,
                    )
                }
            }
            result.onSuccess { attachment ->
                attachments = (attachments + attachment).takeLast(MAX_COMPOSER_IMAGES)
                attachmentError = null
            }.onFailure { error ->
                attachmentError = error.message ?: "无法附加图片"
            }
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        composerScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    readComposerFileAttachment(context, uri, uploadFileLimitBytes)
                }
            }
            result.onSuccess { attachment ->
                val updated = (fileAttachments + attachment).takeLast(MAX_COMPOSER_FILES)
                val keepIds = updated.mapTo(mutableSetOf()) { it.id }
                fileAttachments.filterNot { it.id in keepIds }.forEach { dropped ->
                    runCatching { File(dropped.localPath).delete() }
                }
                fileAttachments = updated
                attachmentError = null
            }.onFailure { error ->
                attachmentError = error.message ?: "无法附加文件"
            }
        }
    }
    LaunchedEffect(state.failedComposerSubmission?.id, state.selectedThreadId) {
        val failed = state.failedComposerSubmission ?: return@LaunchedEffect
        if (!shouldRestoreFailedSubmission(failed.threadId, state.selectedThreadId)) {
            return@LaunchedEffect
        }
        text = TextFieldValue(failed.text)
        selectedMentions = failed.mentions
        attachments = failed.images
        fileAttachments = failed.files
        goalModeActive = failed.asGoal
        restoredPendingSubmission = true
        attachmentError = "发送失败，内容已恢复到输入框，可以直接重试"
        onComposerSubmissionRestored()
    }
    LaunchedEffect(state.composerEditRequest?.id, state.selectedThreadId) {
        val request = state.composerEditRequest ?: return@LaunchedEffect
        if (request.threadId != state.selectedThreadId) return@LaunchedEffect
        text = TextFieldValue(request.text, TextRange(request.text.length))
        selectedMentions = emptyList()
        attachments = request.images
        fileAttachments.forEach { attachment -> runCatching { File(attachment.localPath).delete() } }
        fileAttachments = emptyList()
        goalModeActive = false
        restoredPendingSubmission = false
        attachmentError = null
        onComposerEditHandled()
        withFrameNanos { }
        runCatching { composerFocusRequester.requestFocus() }
        keyboardController?.show()
    }
    val composerMenuProperties = remember { PopupProperties(focusable = false) }
    val selectedModel = state.models.firstOrNull { it.id == state.selectedModel }
    val selectedServiceTier = selectedModel?.serviceTiers?.firstOrNull { it.id == state.selectedServiceTier }
    val supportsImages = selectedModel?.inputModalities?.any { it.equals("image", true) } == true
    val latestCompletedPlan = state.timeline.lastOrNull(TimelineItem::isCompletedPlanForImplementation)
    val showPlanImplementation =
        state.selectedCollaborationMode == "plan" &&
            !state.isTurnRunning &&
            latestCompletedPlan != null &&
            latestCompletedPlan.id != dismissedPlanItemId
    val planForImplementation = latestCompletedPlan.takeIf { showPlanImplementation }
    LaunchedEffect(state.inboundComposerShare?.id, state.selectedThreadId, supportsImages) {
        val share = state.inboundComposerShare ?: return@LaunchedEffect
        val importedImages = mutableListOf<ComposerImageAttachment>()
        val importedFiles = mutableListOf<ComposerFileAttachment>()
        var firstError: String? = null
        withContext(Dispatchers.IO) {
            share.uris.forEach { rawUri ->
                runCatching {
                    val uri = Uri.parse(rawUri)
                    val mimeType = context.contentResolver.getType(uri).orEmpty()
                    if (mimeType.startsWith("image/") && supportsImages) {
                        importedImages += readComposerImageAttachment(
                            context = context,
                            uri = uri,
                            dataSaver = state.isDataSaverActive,
                        )
                    } else {
                        importedFiles += readComposerFileAttachment(
                            context = context,
                            uri = uri,
                            maxBytes = uploadFileLimitBytes,
                        )
                    }
                }.onFailure { error ->
                    if (firstError == null) {
                        firstError = error.message ?: "无法导入分享的文件"
                    }
                }
            }
        }
        if (share.text.isNotBlank()) {
            val existing = text.text.trimEnd()
            val merged = if (existing.isBlank()) {
                share.text
            } else {
                "$existing\n\n${share.text}"
            }
            text = TextFieldValue(merged, TextRange(merged.length))
        }
        if (importedImages.isNotEmpty()) {
            attachments = (attachments + importedImages).takeLast(MAX_COMPOSER_IMAGES)
        }
        if (importedFiles.isNotEmpty()) {
            val updated = (fileAttachments + importedFiles).takeLast(MAX_COMPOSER_FILES)
            val keepIds = updated.mapTo(mutableSetOf()) { it.id }
            fileAttachments.filterNot { it.id in keepIds }.forEach { dropped ->
                runCatching { File(dropped.localPath).delete() }
            }
            fileAttachments = updated
        }
        attachmentError = firstError
        onInboundShareConsumed(share.id)
    }
    val selectedThread = state.threads.firstOrNull { it.id == state.selectedThreadId }
    val cwd = selectedThread?.cwd?.takeIf(String::isNotBlank) ?: state.selectedProjectPath.orEmpty()
    val addMenuSkills = state.skills.filter { it.enabled && (it.cwds.isEmpty() || cwd in it.cwds) }
    val addMenuPlugins = state.plugins.filter { it.enabled }
    val planModeAvailable = state.collaborationModes.any { it.mode == "plan" }
    val trigger = findComposerTrigger(text.text, text.selection.start)
    LaunchedEffect(trigger?.kind, trigger?.query, addMenuOpen, cwd) {
        if (trigger?.kind == ComposerTriggerKind.MENTION || addMenuOpen) {
            onLoadComposerCatalog()
        }
        if (trigger?.kind == ComposerTriggerKind.FILE_MENTION) {
            val query = trigger.query.trim()
            if (query.isBlank()) {
                onSearchRemoteFiles("")
            } else {
                delay(180)
                onSearchRemoteFiles(query)
            }
        }
    }
    val inlineGoalObjective = extractGoalSlashObjective(text.text)?.takeIf(String::isNotBlank)
    val allSlashCommands = (
        desktopSlashCommands(hasThread = state.selectedThreadId != null) +
            selectedModel?.serviceTiers.orEmpty().map { tier ->
                SlashCommand(
                    name = tier.id.lowercase(),
        description = tier.description.ifBlank { "使用 ${tier.name} 服务档位" },
                    icon = Icons.Outlined.SmartToy,
                    action = SlashCommandAction.SERVICE_TIER,
                    value = tier.id,
                )
            }
        ).distinctBy { it.name }
    val slashCommands = allSlashCommands.filter { command ->
        trigger?.kind == ComposerTriggerKind.SLASH_COMMAND &&
            (trigger.query.isBlank() || command.name.contains(trigger.query, ignoreCase = true) ||
                command.description.contains(trigger.query, ignoreCase = true))
    }
    val mentionOptions = if (trigger?.kind == ComposerTriggerKind.MENTION) {
        val query = trigger.query.trim()
        buildList {
            if (mentionKindFilter != ComposerMentionKind.PLUGIN) {
                state.skills.asSequence()
                    .filter { it.enabled && (it.cwds.isEmpty() || cwd in it.cwds) }
                    .filter {
                        query.isEmpty() || it.name.contains(query, true) ||
                            it.displayName.contains(query, true) || it.description.contains(query, true)
                    }
                    .forEach { skill ->
                        add(
                            ComposerMentionOption(
                                kind = ComposerMentionKind.SKILL,
                                title = skill.displayName,
                                name = skill.name,
                                description = skill.description,
                                path = skill.path,
                                token = skill.composerToken(),
                            ),
                        )
                    }
            }
            if (mentionKindFilter != ComposerMentionKind.SKILL) {
                state.plugins.asSequence()
                    .filter { it.enabled }
                    .filter {
                        query.isEmpty() || it.name.contains(query, true) ||
                            it.displayName.contains(query, true) || it.description.contains(query, true)
                    }
                    .forEach { plugin ->
                        add(
                            ComposerMentionOption(
                                kind = ComposerMentionKind.PLUGIN,
                                title = plugin.displayName,
                                name = plugin.displayName,
                                description = plugin.description.ifBlank { plugin.marketplace },
                                path = plugin.mentionPath,
                                token = plugin.composerToken(),
                            ),
                        )
                    }
            }
        }
    } else {
        emptyList()
    }
    val fileOptions = if (trigger?.kind == ComposerTriggerKind.FILE_MENTION) {
        state.fileMatches.map { match ->
            ComposerMentionOption(
                kind = ComposerMentionKind.FILE,
                title = match.fileName,
                name = match.path,
                description = match.path,
                path = match.path,
                token = composerFileToken(match.path),
            )
        }
    } else {
        emptyList()
    }

    fun replaceTrigger(replacement: String) {
        val activeTrigger = trigger ?: return
        val update = replaceComposerTrigger(text.text, activeTrigger, replacement)
        text = TextFieldValue(update.text, TextRange(update.cursor))
    }

    fun insertAtCursor(value: String) {
        val start = minOf(text.selection.start, text.selection.end).coerceIn(0, text.text.length)
        val end = maxOf(text.selection.start, text.selection.end).coerceIn(start, text.text.length)
        val updated = text.text.replaceRange(start, end, value)
        text = TextFieldValue(updated, TextRange(start + value.length))
    }

    fun insertMention(option: ComposerMentionOption) {
        insertAtCursor("${option.token} ")
        selectedMentions = (selectedMentions + ComposerMention(
            kind = option.kind,
            name = option.name,
            path = option.path,
            token = option.token,
        )).distinctBy { "${it.kind}:${it.path}" }
    }

    fun implementPlan(plan: TimelineItem, freshThread: Boolean) {
        dismissedPlanItemId = plan.id
        val prompt = if (freshThread) {
            "Implement this plan in this new task:\n\n${plan.body}"
        } else {
            "Implement the plan."
        }
        if (freshThread) {
            onNewThread()
        } else {
            onSetCollaborationMode("default")
        }
        onSend(prompt, emptyList(), emptyList(), emptyList(), false)
    }

    fun activateGoalMode() {
        goalModeActive = true
        if (state.selectedCollaborationMode == "plan") onSetCollaborationMode("default")
    }

    fun executeSlashCommand(command: SlashCommand) {
        when (command.action) {
            SlashCommandAction.MODEL -> {
                replaceTrigger("")
                modelSettingsPage = ModelSettingsPage.MODEL
                modelSettingsMenu = true
            }
            SlashCommandAction.REASONING -> {
                replaceTrigger("")
                modelSettingsPage = ModelSettingsPage.REASONING
                modelSettingsMenu = true
            }
            SlashCommandAction.SERVICE_TIER -> {
                replaceTrigger("")
                onSetServiceTier(command.value.takeUnless { it == state.selectedServiceTier })
            }
            SlashCommandAction.PLAN_MODE -> {
                replaceTrigger("")
                goalModeActive = false
                onSetCollaborationMode("plan")
            }
            SlashCommandAction.PERMISSIONS -> {
                replaceTrigger("")
                policyMenu = true
            }
            SlashCommandAction.SKILLS -> {
                replaceTrigger("\$")
                mentionKindFilter = ComposerMentionKind.SKILL
            }
            SlashCommandAction.PLUGINS -> {
                replaceTrigger("\$")
                mentionKindFilter = ComposerMentionKind.PLUGIN
            }
            SlashCommandAction.RENAME -> {
                replaceTrigger("")
                onRenameCurrentThread()
            }
            SlashCommandAction.ARCHIVE -> {
                replaceTrigger("")
                onArchiveCurrentThread()
            }
            SlashCommandAction.COMPACT -> {
                replaceTrigger("")
                onCompactThread()
            }
            SlashCommandAction.FORK -> {
                replaceTrigger("")
                onForkThread()
            }
            SlashCommandAction.REVIEW -> {
                replaceTrigger("")
                onOpenReview()
            }
            SlashCommandAction.INIT -> {
                replaceTrigger("")
                onRunInit()
            }
            SlashCommandAction.MCP -> {
                replaceTrigger("")
                onOpenMcpStatus()
            }
            SlashCommandAction.FEEDBACK -> {
                replaceTrigger("")
                onOpenFeedback()
            }
            SlashCommandAction.GOAL -> {
                replaceTrigger("")
                activateGoalMode()
            }
            SlashCommandAction.NEW_TASK -> {
                replaceTrigger("")
                onNewThread()
            }
            SlashCommandAction.STATUS -> {
                replaceTrigger("")
                onShowStatus()
            }
        }
    }

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (trigger != null) {
                ComposerSuggestionPopup(
                    triggerKind = trigger.kind,
                    slashCommands = slashCommands,
                    mentionOptions = mentionOptions,
                    fileOptions = fileOptions,
                    loading = state.isComposerCatalogLoading,
                    error = state.composerCatalogError,
                    fileSearchLoading = state.isFileSearchLoading,
                    fileSearchError = state.fileSearchError,
                    mentionKindFilter = mentionKindFilter,
                    onSlashCommand = ::executeSlashCommand,
                    onMention = { option ->
                        replaceTrigger("${option.token} ")
                        selectedMentions = (selectedMentions + ComposerMention(
                            kind = option.kind,
                            name = option.name,
                            path = option.path,
                            token = option.token,
                        )).distinctBy { "${it.kind}:${it.path}" }
                        mentionKindFilter = null
                    },
                    onFile = { option ->
                        replaceTrigger("${option.token} ")
                        selectedMentions = (selectedMentions + ComposerMention(
                            kind = ComposerMentionKind.FILE,
                            name = option.name,
                            path = option.path,
                            token = option.token,
                        )).distinctBy { "${it.kind}:${it.path}" }
                    },
                )
            }
            planForImplementation?.let { plan ->
                PlanImplementationCard(
                    plan = plan,
                    onImplement = { implementPlan(plan, freshThread = false) },
                    onImplementFresh = { implementPlan(plan, freshThread = true) },
                    onContinuePlanning = { dismissedPlanItemId = plan.id },
                )
            }
            state.threadGoal?.let { goal ->
                GoalBar(
                    goal = goal,
                    loading = state.isGoalLoading,
                    onEdit = onEditGoal,
                    onSetStatus = onSetGoalStatus,
                    onClear = onClearGoal,
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp)
                    .padding(horizontal = CodexSpacing.pageGutter, vertical = 8.dp),
                shape = RoundedCornerShape(CodexRadius.panel),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp,
            ) {
                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    if (state.selectedThreadId == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(CodexRadius.small),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { connectionMenuOpen = true },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Outlined.Computer, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            state.activeConnection?.name ?: "远程主机",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                        )
                                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = connectionMenuOpen,
                                    onDismissRequest = { connectionMenuOpen = false },
                                    modifier = Modifier.widthIn(max = 280.dp),
                                ) {
                                    Text(
                                        "切换服务器",
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    state.savedConnections.forEach { saved ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(saved.name, style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        "${saved.username}@${saved.host}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            },
                                            trailingIcon = if (saved.id == state.activeConnection?.id) {
                                                { Icon(Icons.Outlined.Check, contentDescription = "当前服务器", modifier = Modifier.size(16.dp)) }
                                            } else null,
                                            onClick = {
                                                connectionMenuOpen = false
                                                if (saved.id != state.activeConnection?.id) onSwitchConnection(saved)
                                            },
                                        )
                                    }
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("添加服务器…") },
                                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            connectionMenuOpen = false
                                            onOpenConnections()
                                        },
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(CodexRadius.small),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable(onClick = onOpenProjectPicker),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        state.projects.firstOrNull { it.path == state.selectedProjectPath }?.name
                                            ?: "选择项目",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 160.dp),
                                    )
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    if (attachments.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                .padding(bottom = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            attachments.forEach { attachment ->
                                Surface(
                                    shape = RoundedCornerShape(CodexRadius.small),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Row(
                                        modifier = Modifier.height(30.dp).padding(start = 8.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            if (attachment.sizeBytes > 0) {
                                                "${attachment.displayName} · ${formatAttachmentSize(attachment.sizeBytes.toLong())}"
                                            } else {
                                                attachment.displayName
                                            },
                                            modifier = Modifier.widthIn(max = 140.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        IconButton(
                                            onClick = { attachments = attachments.filterNot { it.id == attachment.id } },
                                            modifier = Modifier.size(28.dp),
                                        ) {
            Icon(Icons.Outlined.Close, contentDescription = "移除图片", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (fileAttachments.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                .padding(bottom = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            fileAttachments.forEach { attachment ->
                                Surface(
                                    shape = RoundedCornerShape(CodexRadius.small),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Row(
                                        modifier = Modifier.height(30.dp).padding(start = 8.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            "${attachment.displayName} · ${formatAttachmentSize(attachment.sizeBytes)}",
                                            modifier = Modifier.widthIn(max = 190.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        IconButton(
                                            onClick = {
                                                fileAttachments = fileAttachments.filterNot { it.id == attachment.id }
                                                runCatching { File(attachment.localPath).delete() }
                                            },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(Icons.Outlined.Close, contentDescription = "移除文件", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    attachmentError?.let { error ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                error,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            if (restoredPendingSubmission) {
                                TextButton(
                                    onClick = {
                                        text = TextFieldValue()
                                        selectedMentions = emptyList()
                                        attachments = emptyList()
                                        fileAttachments.forEach { attachment ->
                                            runCatching { File(attachment.localPath).delete() }
                                        }
                                        fileAttachments = emptyList()
                                        goalModeActive = false
                                        restoredPendingSubmission = false
                                        attachmentError = null
                                        onDiscardPendingSubmission()
                                    },
                                ) {
                                    Text("丢弃")
                                }
                            }
                        }
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { updated ->
                            val previousTrigger = findComposerTrigger(text.text, text.selection.start)
                            val nextTrigger = findComposerTrigger(updated.text, updated.selection.start)
                            text = updated
                            selectedMentions = selectedMentions.filter { updated.text.contains(it.token) }
                            if (nextTrigger?.kind != ComposerTriggerKind.MENTION ||
                                previousTrigger?.kind != ComposerTriggerKind.MENTION
                            ) {
                                mentionKindFilter = null
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .focusRequester(composerFocusRequester)
                            .testTag("composer-input"),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                        minLines = 1,
                        maxLines = 7,
                        enabled = true,
                        decorationBox = { innerTextField ->
                            Box(Modifier.fillMaxWidth()) {
                                if (text.text.isEmpty()) {
                                    Text(
                                        if (goalModeActive) {
                                            "描述你的目标，最好包含可衡量的结果"
                                        } else {
            "向 Codex 提问"
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().height(34.dp).padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ComposerAddMenu(
                                modifier = Modifier.testTag("composer-add"),
                                expanded = addMenuOpen,
                                properties = composerMenuProperties,
                                skills = addMenuSkills.map { skill ->
                                    ComposerMentionOption(
                                        kind = ComposerMentionKind.SKILL,
                                        title = skill.displayName,
                                        name = skill.name,
                                        description = skill.description,
                                        path = skill.path,
                                        token = skill.composerToken(),
                                    )
                                },
                                plugins = addMenuPlugins.map { plugin ->
                                    ComposerMentionOption(
                                        kind = ComposerMentionKind.PLUGIN,
                                        title = plugin.displayName,
                                        name = plugin.displayName,
                                        description = plugin.description.ifBlank { plugin.marketplace },
                                        path = plugin.mentionPath,
                                        token = plugin.composerToken(),
                                    )
                                },
                                canBrowseRemoteFiles = cwd.isNotBlank(),
                                canAttachImage = supportsImages && attachments.size < MAX_COMPOSER_IMAGES,
                                canAttachFile = fileAttachments.size < MAX_COMPOSER_FILES,
                                planModeAvailable = planModeAvailable,
                                onOpen = { addMenuOpen = true },
                                onDismiss = { addMenuOpen = false },
                                onBrowseRemoteFiles = {
                                    addMenuOpen = false
                                    showRemotePathPicker = true
                                    onLoadRemoteDirectory(cwd)
                                },
                                onAttachImage = {
                                    addMenuOpen = false
                                    imagePicker.launch("image/*")
                                },
                                onAttachFile = {
                                    addMenuOpen = false
                                    filePicker.launch(arrayOf("*/*"))
                                },
                                onOpenGoal = {
                                    addMenuOpen = false
                                    activateGoalMode()
                                },
                                onPlanMode = {
                                    addMenuOpen = false
                                    goalModeActive = false
                                    onSetCollaborationMode("plan")
                                },
                                onMention = { option ->
                                    addMenuOpen = false
                                    insertMention(option)
                                },
                            )
                            Box {
                                CompactComposerMenuButton(
                                    modifier = Modifier.testTag("composer-permissions"),
                                    label = permissionModeLabel(state),
                                    maxLabelWidth = 104.dp,
                                    leadingIcon = Icons.Outlined.Tune,
                                    showChevron = false,
                                    labelColor = if (
                                        permissionModeFor(
                                            state.selectedPermissionProfile,
                                            state.approvalPolicy,
                                            state.approvalsReviewer,
                                        ) == PermissionMode.FULL_ACCESS
                                    ) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        null
                                    },
                                    onClick = { policyMenu = true },
                                )
                                PermissionDropdown(
                                    state = state,
                                    expanded = policyMenu,
                                    properties = composerMenuProperties,
                                    onDismiss = { policyMenu = false },
                                    onSetPermissionMode = {
                                        onSetPermissionMode(it)
                                        policyMenu = false
                                    },
                                    onSetPermissionProfile = {
                                        onSetPermissionProfile(it)
                                        policyMenu = false
                                    },
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            if (goalModeActive) {
                                Spacer(Modifier.width(5.dp))
                                Box(
                                    Modifier.width(1.dp).height(18.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant),
                                )
                                Spacer(Modifier.width(3.dp))
                                GoalModeIndicator(
                                    onClear = { goalModeActive = false },
                                    modifier = Modifier.testTag("composer-goal-marker"),
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        ContextUsageRing(
                            usage = state.threadTokenUsage,
                            onClick = onShowStatus,
                            modifier = Modifier.testTag("composer-context"),
                        )
                        Spacer(Modifier.width(2.dp))
                        Box {
                            CompactComposerMenuButton(
                                modifier = Modifier.testTag("composer-model"),
                                label = modelSettingsSummary(
                                    modelId = selectedModel?.id,
                                    effort = state.selectedReasoningEffort,
                                    serviceTier = selectedServiceTier?.name,
                                    translate = composerTranslator::translate,
                                ),
                                maxLabelWidth = 112.dp,
                                enabled = state.models.isNotEmpty(),
                                onClick = {
                                    modelSettingsPage = ModelSettingsPage.ROOT
                                    modelSettingsMenu = true
                                },
                            )
                            ModelSettingsDropdown(
                                state = state,
                                expanded = modelSettingsMenu,
                                page = modelSettingsPage,
                                properties = composerMenuProperties,
                                onDismiss = {
                                    modelSettingsMenu = false
                                    modelSettingsPage = ModelSettingsPage.ROOT
                                },
                                onPageChange = { modelSettingsPage = it },
                                onSetModel = onSetModel,
                                onSetReasoningEffort = onSetReasoningEffort,
                                onSetServiceTier = onSetServiceTier,
                            )
                        }
                        Spacer(Modifier.width(3.dp))
                        val hasDraft = text.text.isNotBlank() || attachments.isNotEmpty() || fileAttachments.isNotEmpty()
                        val showStop = state.isTurnRunning && !hasDraft
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = if (showStop) RoundedCornerShape(CodexRadius.card) else CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            IconButton(
                                onClick = {
                                    if (showStop) {
                                        onStop()
                                        return@IconButton
                                    }
                                    if (hasDraft) {
                                        val exactCommand = text.text.trim()
                                            .takeIf { attachments.isEmpty() && fileAttachments.isEmpty() }
                                            ?.takeIf { it.startsWith('/') && it.drop(1).none(Char::isWhitespace) }
                                            ?.drop(1)
                                            ?.let { name -> allSlashCommands.firstOrNull { it.name.equals(name, true) } }
                                        if (exactCommand != null) {
                                            executeSlashCommand(exactCommand)
                                            text = TextFieldValue()
                                        } else {
                                            val submittedText = inlineGoalObjective ?: text.text
                                            val submittedMentions = selectedMentions
                                            val submittedAttachments = attachments
                                            val submittedFiles = fileAttachments
                                            val submitAsGoal = goalModeActive || inlineGoalObjective != null
                                            text = TextFieldValue()
                                            selectedMentions = emptyList()
                                            attachments = emptyList()
                                            fileAttachments = emptyList()
                                            attachmentError = null
                                            mentionKindFilter = null
                                            goalModeActive = false
                                            restoredPendingSubmission = false
                                            onSend(
                                                submittedText,
                                                submittedMentions,
                                                submittedAttachments,
                                                submittedFiles,
                                                submitAsGoal,
                                            )
                                        }
                                    }
                                },
                                enabled = if (showStop) {
                                    state.activeTurnId != null
                                } else if (goalModeActive || inlineGoalObjective != null) {
                                    text.text.isNotBlank() && !state.isGoalLoading
                                } else {
                                    hasDraft &&
                                        !state.isGoalLoading
                                },
                                modifier = Modifier.testTag("composer-send"),
                            ) {
                                if (showStop) {
                                    Icon(
                                        Icons.Filled.Stop,
                                        contentDescription = "停止",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.ArrowUpward,
                                        contentDescription = "发送",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showRemotePathPicker) {
        RemotePathPickerDialog(
            state = state,
            projectRoot = cwd,
            onNavigate = onLoadRemoteDirectory,
            onSelect = { path ->
                insertAtCursor("${remotePathComposerToken(cwd, path)} ")
                showRemotePathPicker = false
                onClearRemoteDirectory()
            },
            onDismiss = {
                showRemotePathPicker = false
                onClearRemoteDirectory()
            },
        )
    }
}

@Composable
private fun ComposerAddMenu(
    modifier: Modifier = Modifier,
    expanded: Boolean,
    properties: PopupProperties,
    skills: List<ComposerMentionOption>,
    plugins: List<ComposerMentionOption>,
    canBrowseRemoteFiles: Boolean,
    canAttachImage: Boolean,
    canAttachFile: Boolean,
    planModeAvailable: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onBrowseRemoteFiles: () -> Unit,
    onAttachImage: () -> Unit,
    onAttachFile: () -> Unit,
    onOpenGoal: () -> Unit,
    onPlanMode: () -> Unit,
    onMention: (ComposerMentionOption) -> Unit,
) {
    Box {
        IconButton(onClick = onOpen, modifier = modifier.size(32.dp)) {
            Icon(Icons.Outlined.Add, contentDescription = "添加", modifier = Modifier.size(20.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            modifier = Modifier.width(330.dp).heightIn(max = 440.dp),
            properties = properties,
        ) {
            Text(
                "添加",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AddMenuItem(
                icon = Icons.Outlined.FolderOpen,
                title = "远端路径",
                description = "插入远端项目中的文件或目录引用",
                enabled = canBrowseRemoteFiles,
                onClick = onBrowseRemoteFiles,
            )
            AddMenuItem(
                icon = Icons.Outlined.Image,
                title = "图片",
                description = "从 Android 设备添加图片",
                enabled = canAttachImage,
                onClick = onAttachImage,
            )
            AddMenuItem(
                icon = Icons.Outlined.AttachFile,
                title = "本机文件",
                description = "从 Android 选择文件并上传到远端",
                enabled = canAttachFile,
                onClick = onAttachFile,
            )
            AddMenuItem(
                icon = Icons.Outlined.Flag,
                title = "目标",
                description = "设置要持续追求的目标",
                onClick = onOpenGoal,
            )
            AddMenuItem(
                icon = Icons.AutoMirrored.Outlined.List,
                title = "计划模式",
                description = "开启远端计划模式",
                enabled = planModeAvailable,
                onClick = onPlanMode,
            )
            if (skills.isNotEmpty() || plugins.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text(
                    "技能和插件",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                skills.forEach { option ->
                    AddMenuItem(
                        icon = Icons.Outlined.Psychology,
                        title = option.title,
                        description = option.description,
                        onClick = { onMention(option) },
                    )
                }
                plugins.forEach { option ->
                    AddMenuItem(
                        icon = Icons.Outlined.Extension,
                        title = option.title,
                        description = option.description,
                        onClick = { onMention(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AddMenuItem(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    if (description.isNotBlank()) {
                        Text(
                            description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun ProjectPickerDialog(
    state: AppUiState,
    onNavigate: (String) -> Unit,
    onChoose: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onClearCreateError: () -> Unit,
    onLeaveProject: () -> Unit,
    onDismiss: () -> Unit,
) {
    val root = state.projectRoot
    val currentPath = state.projectPickerPath ?: root
    val parentPath = remoteParentPath(currentPath)?.takeIf { remotePathWithinRoot(root, it) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }
    var requestedFolderPath by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.projectPickerPath, state.isProjectFolderCreating, requestedFolderPath) {
        val requested = requestedFolderPath ?: return@LaunchedEffect
        if (!state.isProjectFolderCreating &&
            state.projectFolderCreateError == null &&
            state.projectPickerPath == requested
        ) {
            showCreateFolder = false
            folderName = ""
            requestedFolderPath = null
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("打开项目目录") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        root.trimEnd('/').substringAfterLast('/').ifBlank { root } +
                            currentPath.removePrefix(root).replace("/", " › "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(CodexRadius.panel),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    when {
                        state.isProjectPickerLoading -> Box(
                            Modifier.fillMaxWidth().height(150.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                        state.projectPickerError != null -> Column(
                            Modifier.fillMaxWidth().heightIn(min = 120.dp).padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                state.projectPickerError,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TextButton(onClick = { onNavigate(currentPath) }) { Text("重试") }
                        }
                        else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                            if (parentPath != null) {
                                item(key = "parent") {
                                    RemotePathRow("上一级", true) { onNavigate(parentPath) }
                                }
                            }
                            items(state.projectPickerEntries, key = { it.name }) { entry ->
                                val childPath = appendRemotePath(currentPath, entry.name)
                                RemotePathRow(entry.name, true) { onNavigate(childPath) }
                            }
                            if (state.projectPickerEntries.isEmpty()) {
                                item {
                                    Text(
                                        "该文件夹还没有子目录",
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProjectPickerAction(
                        title = "新建文件夹",
                        subtitle = "命名并创建",
                        icon = Icons.Outlined.CreateNewFolder,
                        emphasized = true,
                        enabled = !state.isProjectPickerLoading,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            folderName = ""
                            requestedFolderPath = null
                            onClearCreateError()
                            showCreateFolder = true
                        },
                    )
                    ProjectPickerAction(
                        title = "不在项目中",
                        subtitle = "使用默认位置",
                        icon = Icons.Outlined.Close,
                        emphasized = false,
                        modifier = Modifier.weight(1f),
                        onClick = onLeaveProject,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onChoose(currentPath) },
                enabled = !state.isProjectPickerLoading,
            ) {
                Text("在此开新任务")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
    if (showCreateFolder) {
        CreateProjectFolderDialog(
            currentPath = currentPath,
            name = folderName,
            isCreating = state.isProjectFolderCreating,
            error = state.projectFolderCreateError,
            onNameChange = {
                folderName = it
                requestedFolderPath = null
                onClearCreateError()
            },
            onCreate = {
                requestedFolderPath = appendRemotePath(currentPath, folderName.trim())
                onCreateFolder(folderName)
            },
            onDismiss = {
                if (!state.isProjectFolderCreating) {
                    showCreateFolder = false
                    requestedFolderPath = null
                    onClearCreateError()
                }
            },
        )
    }
}

@Composable
private fun ProjectPickerAction(
    title: String,
    subtitle: String,
    icon: ImageVector,
    emphasized: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        emphasized -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        emphasized -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        emphasized -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier.height(62.dp).clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(CodexRadius.card),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = contentColor,
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CreateProjectFolderDialog(
    currentPath: String,
    name: String,
    isCreating: Boolean,
    error: String?,
    onNameChange: (String) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
        title = { Text("新建项目文件夹") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "创建位置：$currentPath",
                    style = MonoText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth().testTag("project-folder-name"),
                    label = { Text("文件夹名称") },
                    singleLine = true,
                    enabled = !isCreating,
                    isError = error != null,
                    supportingText = error?.let { message -> { Text(message) } },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onCreate,
                enabled = name.isNotBlank() && !isCreating,
            ) {
                if (isCreating) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(7.dp))
                }
                Text(if (isCreating) "正在创建…" else "创建文件夹")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isCreating) { Text("取消") }
        },
    )
}

@Composable
private fun RemotePathPickerDialog(
    state: AppUiState,
    projectRoot: String,
    onNavigate: (String) -> Unit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val currentPath = state.remoteDirectoryPath ?: projectRoot
    val parentPath = remoteParentPath(currentPath)?.takeIf { parent ->
        remotePathIsWithinRoot(projectRoot, parent)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("文件和文件夹") },
        text = {
            Column {
                Text(
                    currentPath,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                when {
                    state.isRemoteDirectoryLoading -> Box(
                        Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                    state.remoteDirectoryError != null -> Column(
                        Modifier.fillMaxWidth().heightIn(min = 120.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.remoteDirectoryError, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { onNavigate(currentPath) }) { Text("重试") }
                    }
                    else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                        if (parentPath != null) {
                            item(key = "parent") {
                                RemotePathRow("..", true) { onNavigate(parentPath) }
                            }
                        }
                        items(state.remoteDirectoryEntries, key = { "${it.name}:${it.isDirectory}" }) { entry ->
                            val childPath = appendRemotePath(currentPath, entry.name)
                            RemotePathRow(entry.name, entry.isDirectory) {
                                if (entry.isDirectory) onNavigate(childPath) else onSelect(childPath)
                            }
                        }
                        if (state.remoteDirectoryEntries.isEmpty() && parentPath == null) {
                            item { Text("该文件夹为空", Modifier.padding(vertical = 24.dp)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelect(currentPath) }, enabled = !state.isRemoteDirectoryLoading) {
                Text("选择此文件夹")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun RemotePathRow(name: String, directory: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (directory) Icons.Outlined.FolderOpen else Icons.Outlined.Description,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (directory) Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

internal fun appendRemotePath(parent: String, child: String): String {
    val separator = if ('\\' in parent && '/' !in parent) '\\' else '/'
    return parent.trimEnd('/', '\\') + separator + child.trimStart('/', '\\')
}

internal fun remoteParentPath(path: String): String? {
    val trimmed = path.trim().trimEnd('/', '\\')
    if (trimmed.isEmpty() || trimmed == "/" || (trimmed.length == 2 && trimmed[1] == ':')) return null
    val separatorIndex = maxOf(trimmed.lastIndexOf('/'), trimmed.lastIndexOf('\\'))
    if (separatorIndex < 0) return null
    if (separatorIndex == 0) return "/"
    if (separatorIndex == 2 && trimmed.getOrNull(1) == ':') return trimmed.substring(0, 3)
    return trimmed.substring(0, separatorIndex)
}

private fun remotePathIsWithinRoot(root: String, path: String): Boolean {
    val windows = '\\' in root || root.getOrNull(1) == ':'
    val normalizedRoot = root.trimEnd('/', '\\')
    val normalizedPath = path.trimEnd('/', '\\')
    return if (windows) normalizedPath.startsWith(normalizedRoot, ignoreCase = true) else normalizedPath.startsWith(normalizedRoot)
}

internal fun remotePathComposerToken(root: String, path: String): String {
    val windows = '\\' in root || root.getOrNull(1) == ':'
    val separator = if (windows) '\\' else '/'
    val rootPrefix = root.trimEnd('/', '\\') + separator
    val relative = if (path.startsWith(rootPrefix, ignoreCase = windows)) path.substring(rootPrefix.length) else path
    val normalized = relative.replace('\\', '/')
    return if (' ' in normalized) "@\"$normalized\"" else "@$normalized"
}

internal fun TimelineItem.isCompletedPlanForImplementation(): Boolean =
    kind == TimelineKind.PLAN &&
        body.isNotBlank() &&
        (status.isBlank() || status.equals("completed", ignoreCase = true))

@Composable
private fun PlanImplementationCard(
    plan: TimelineItem,
    onImplement: () -> Unit,
    onImplementFresh: () -> Unit,
    onContinuePlanning: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp)
            .padding(horizontal = CodexSpacing.pageGutter, vertical = 4.dp)
            .testTag("plan-implementation-card"),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.AutoMirrored.Outlined.List,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text("计划已生成", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                Text(
                    "电脑版实施流程",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                plan.body,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onContinuePlanning) { Text("继续规划") }
                Spacer(Modifier.width(4.dp))
                OutlinedButton(onClick = onImplementFresh) { Text("新任务实施") }
                Spacer(Modifier.width(6.dp))
                Button(onClick = onImplement) { Text("实施计划") }
            }
        }
    }
}

@Composable
private fun GoalBar(
    goal: ThreadGoal,
    loading: Boolean,
    onEdit: () -> Unit,
    onSetStatus: (ThreadGoalStatus) -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp)
            .animateContentSize()
            .padding(horizontal = CodexSpacing.pageGutter, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Flag,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                goal.objective,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
        "目标 · ${goal.status.displayGoalStatus()}",
                style = MaterialTheme.typography.labelSmall,
                color = goal.status.goalStatusColor(),
            )
        }
        if (loading) {
            CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(7.dp))
        }
        IconButton(onClick = onEdit, enabled = !loading, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "编辑目标", modifier = Modifier.size(18.dp))
        }
        when (goal.status) {
            ThreadGoalStatus.ACTIVE -> IconButton(
                onClick = { onSetStatus(ThreadGoalStatus.PAUSED) },
                enabled = !loading,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Outlined.Pause, contentDescription = "暂停目标", modifier = Modifier.size(18.dp))
            }
            ThreadGoalStatus.PAUSED,
            ThreadGoalStatus.BLOCKED,
            ThreadGoalStatus.USAGE_LIMITED,
            -> IconButton(
                onClick = { onSetStatus(ThreadGoalStatus.ACTIVE) },
                enabled = !loading,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = "恢复目标", modifier = Modifier.size(19.dp))
            }
            ThreadGoalStatus.BUDGET_LIMITED,
            ThreadGoalStatus.COMPLETE,
            -> Unit
        }
        IconButton(onClick = onClear, enabled = !loading, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "清除目标", modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun GoalEditorDialog(
    initialObjective: String,
    isSaving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var objective by remember(initialObjective) { mutableStateOf(initialObjective) }
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(if (initialObjective.isBlank()) "添加目标" else "编辑目标") },
        text = {
            Column {
                OutlinedTextField(
                    value = objective,
                    onValueChange = { objective = it },
                    modifier = Modifier.fillMaxWidth().testTag("goal-editor-input"),
        label = { Text("目标") },
                    minLines = 2,
                    maxLines = 5,
                    enabled = !isSaving,
                )
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(objective) },
                enabled = objective.isNotBlank() && !isSaving,
            ) {
            Text(if (isSaving) "保存中…" else "保存")
            }
        },
        dismissButton = {
        TextButton(onClick = onDismiss, enabled = !isSaving) { Text("取消") }
        },
    )
}

@Composable
private fun ReviewDialog(
    onDismiss: () -> Unit,
    onStart: (ReviewTargetKind, String) -> Unit,
) {
    var target by remember { mutableStateOf(ReviewTargetKind.UNCOMMITTED_CHANGES) }
    var targetValue by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("代码审查") },
        text = {
            Column {
                ReviewTargetOption(
            label = "未提交的变更",
                    selected = target == ReviewTargetKind.UNCOMMITTED_CHANGES,
                    onSelect = { target = ReviewTargetKind.UNCOMMITTED_CHANGES },
                )
                ReviewTargetOption(
            label = "与基准分支比较",
                    selected = target == ReviewTargetKind.BASE_BRANCH,
                    onSelect = { target = ReviewTargetKind.BASE_BRANCH },
                )
                ReviewTargetOption(
            label = "自定义审查",
                    selected = target == ReviewTargetKind.CUSTOM,
                    onSelect = { target = ReviewTargetKind.CUSTOM },
                )
                if (target != ReviewTargetKind.UNCOMMITTED_CHANGES) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = targetValue,
                        onValueChange = { targetValue = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
        Text(if (target == ReviewTargetKind.BASE_BRANCH) "基准分支" else "说明")
                        },
                        minLines = if (target == ReviewTargetKind.CUSTOM) 2 else 1,
                        maxLines = 4,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onStart(target, targetValue) },
                enabled = target == ReviewTargetKind.UNCOMMITTED_CHANGES || targetValue.isNotBlank(),
        ) { Text("开始审查") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ReviewTargetOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, onClick = onSelect)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FeedbackDialog(
    isSubmitting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    val classifications = listOf(
        "bug" to "程序缺陷",
        "bad" to "结果有误",
        "good" to "结果有帮助",
        "other" to "其他",
    )
    var classification by remember { mutableStateOf("bug") }
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.ErrorOutline, contentDescription = null) },
        title = { Text("发送反馈") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                classifications.forEach { (value, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = classification == value,
                            onClick = { classification = value },
                        ).padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = classification == value,
                            onClick = { classification = value },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("详细说明") },
                    minLines = 3,
                    maxLines = 6,
                )
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(classification, reason) }, enabled = !isSubmitting) {
                Text("发送")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun McpStatusDialog(
    state: AppUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onLogin: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("MCP 服务器") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                when {
                    state.isMcpStatusLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("正在加载远程 MCP 状态…")
                    }
                    !state.mcpStatusError.isNullOrBlank() -> Text(
                        state.mcpStatusError,
                        color = MaterialTheme.colorScheme.error,
                    )
                    state.mcpServers.isEmpty() -> Text("未配置 MCP 服务器")
                    else -> state.mcpServers.forEachIndexed { index, server ->
                        if (index > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(server.name, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "${server.toolCount} 个工具 · ${server.resourceCount} 个资源",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (server.authStatus == "notLoggedIn") {
                                TextButton(
                                    onClick = { onLogin(server.name) },
                                    enabled = !state.isMcpLoginStarting,
                                ) {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("登录")
                                }
                            } else {
                                Text(
                                    server.authStatus.displayMcpAuthStatus(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
        dismissButton = {
            TextButton(onClick = onRefresh, enabled = !state.isMcpStatusLoading && !state.isMcpLoginStarting) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("刷新")
            }
        },
    )
}

@Composable
private fun ArchivedTasksDialog(
    state: AppUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onUnarchive: (RemoteThread) -> Unit,
    onDelete: (RemoteThread) -> Unit,
) {
    var searchQuery by remember(state.activeConnection?.id) { mutableStateOf("") }
    val filteredThreads = remember(state.archivedThreads, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) state.archivedThreads else state.archivedThreads.filter { thread ->
            thread.title.contains(query, true) || thread.cwd.contains(query, true)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("已归档任务") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                CompactSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "搜索已归档任务",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                when {
                    state.isArchivedThreadsLoading -> Row(
                        modifier = Modifier.padding(vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("正在加载已归档任务…")
                    }
                    !state.archivedThreadsError.isNullOrBlank() -> Text(
                        state.archivedThreadsError,
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.error,
                    )
                    filteredThreads.isEmpty() -> Text(
                        if (searchQuery.isBlank()) "无已归档任务" else "无匹配的已归档任务",
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    ) {
                        items(filteredThreads, key = { "archived-${it.id}" }) { thread ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        thread.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${thread.cwd} · ${formatThreadTime(thread.updatedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { onUnarchive(thread) }) {
                                    Icon(Icons.Outlined.Unarchive, contentDescription = "恢复任务")
                                }
                                IconButton(onClick = { onDelete(thread) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "永久删除任务",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
        dismissButton = {
            TextButton(onClick = onRefresh, enabled = !state.isArchivedThreadsLoading) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("刷新")
            }
        },
    )
}

@Composable
private fun DeleteArchivedThreadDialog(
    thread: RemoteThread,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
        title = { Text("永久删除任务？") },
        text = { Text("${thread.title}\n\n将删除远程 Codex 历史记录，且无法撤销。") },
        confirmButton = {
            Button(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("删除")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun RemoteStatusDialog(state: AppUiState, onDismiss: () -> Unit) {
    val usage = state.threadTokenUsage
    val contextPercent = if (usage?.modelContextWindow != null && usage.modelContextWindow > 0) {
        usage.totalTokens * 100.0 / usage.modelContextWindow
    } else {
        null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("远程状态") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                StatusLine("任务 ID", state.selectedThreadId ?: "新任务", monospace = true)
                StatusLine("Codex", state.remoteServer?.codexVersion?.ifBlank { "未知" } ?: "未知")
                StatusLine("模型", state.selectedModel ?: "未知")
                StatusLine(
                    "上下文",
                    contextPercent?.let { "${it.toInt().coerceIn(0, 100)}% · ${usage?.totalTokens ?: 0} tokens" }
                        ?: "等待用量数据",
                )
                if (state.isStatusLoading) {
                    Spacer(Modifier.height(12.dp))
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    state.rateLimits?.let { limits ->
                        limits.planType?.let { StatusLine("套餐", it) }
                        limits.primary?.let { StatusLine("主限额", it.displayRateLimit()) }
                        limits.secondary?.let { StatusLine("次限额", it.displayRateLimit()) }
                        when {
                            limits.creditsUnlimited -> StatusLine("额度", "不限量")
                            !limits.creditsBalance.isNullOrBlank() -> StatusLine("额度", limits.creditsBalance)
                        }
                    }
                    state.statusError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

@Composable
private fun StatusLine(label: String, value: String, monospace: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Text(
            label,
            modifier = Modifier.width(112.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            ),
        )
    }
}

private fun String.displayMcpAuthStatus(): String = when (this) {
    "notLoggedIn" -> "未认证"
    "bearerToken" -> "API 密钥"
    "oAuth" -> "OAuth"
    "unsupported" -> "无认证"
    else -> ifBlank { "未知" }
}

private fun com.codex.remote.domain.RateLimitWindowSnapshot.displayRateLimit(): String {
    val reset = resetsAt?.let { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it * 1000)) }
    return buildString {
        append("已用 ${usedPercent.toInt().coerceIn(0, 100)}%")
        if (windowDurationMinutes != null) append(" · ${windowDurationMinutes} 分钟")
        if (reset != null) append(" · $reset 重置")
    }
}

@Composable
private fun ThreadGoalStatus.goalStatusColor(): Color = when (this) {
    ThreadGoalStatus.ACTIVE, ThreadGoalStatus.COMPLETE -> MaterialTheme.colorScheme.secondary
    ThreadGoalStatus.BLOCKED, ThreadGoalStatus.USAGE_LIMITED, ThreadGoalStatus.BUDGET_LIMITED ->
        MaterialTheme.colorScheme.error
    ThreadGoalStatus.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun ThreadGoalStatus.displayGoalStatus(): String = when (this) {
    ThreadGoalStatus.ACTIVE -> "进行中"
    ThreadGoalStatus.PAUSED -> "已暂停"
    ThreadGoalStatus.BLOCKED -> "受阻"
    ThreadGoalStatus.USAGE_LIMITED -> "用量受限"
    ThreadGoalStatus.BUDGET_LIMITED -> "预算受限"
    ThreadGoalStatus.COMPLETE -> "已完成"
}

private val builtInPermissionProfiles = setOf(":workspace", ":danger-full-access", ":read-only")

internal fun permissionModeFor(
    permissionProfile: String?,
    approvalPolicy: String,
    approvalsReviewer: String,
): PermissionMode? {
    if (permissionProfile != null && permissionProfile !in builtInPermissionProfiles) return null
    return when {
        approvalsReviewer == "auto_review" -> PermissionMode.AUTO_REVIEW
        permissionProfile == ":read-only" -> PermissionMode.READ_ONLY
        permissionProfile == ":danger-full-access" || approvalPolicy == "never" -> PermissionMode.FULL_ACCESS
        else -> PermissionMode.ASK
    }
}

private fun permissionModeLabel(state: AppUiState): String = when (
    permissionModeFor(state.selectedPermissionProfile, state.approvalPolicy, state.approvalsReviewer)
) {
    PermissionMode.ASK -> "询问"
    PermissionMode.AUTO_REVIEW -> "替我审批"
    PermissionMode.FULL_ACCESS -> "完全访问"
    PermissionMode.READ_ONLY -> "只读"
    null -> state.selectedPermissionProfile?.removePrefix(":") ?: "询问"
}

@Composable
private fun PermissionDropdown(
    state: AppUiState,
    expanded: Boolean,
    properties: PopupProperties,
    onDismiss: () -> Unit,
    onSetPermissionMode: (PermissionMode) -> Unit,
    onSetPermissionProfile: (String) -> Unit,
) {
    val selectedMode = permissionModeFor(
        state.selectedPermissionProfile,
        state.approvalPolicy,
        state.approvalsReviewer,
    )
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.width(310.dp),
        properties = properties,
    ) {
        PermissionDropdownItem(
            title = "询问",
            description = "需要执行命令或修改文件时询问",
            selected = selectedMode == PermissionMode.ASK,
            onClick = { onSetPermissionMode(PermissionMode.ASK) },
        )
        PermissionDropdownItem(
            title = "替我审批",
            description = "由 Codex 自动审查需要批准的操作",
            selected = selectedMode == PermissionMode.AUTO_REVIEW,
            onClick = { onSetPermissionMode(PermissionMode.AUTO_REVIEW) },
        )
        if (state.permissionProfiles.allowsFullAccessPermission()) {
            PermissionDropdownItem(
                title = "完全访问",
                description = "无需询问即可访问远端工作区和网络",
                selected = selectedMode == PermissionMode.FULL_ACCESS,
                onClick = { onSetPermissionMode(PermissionMode.FULL_ACCESS) },
            )
        }
        PermissionDropdownItem(
            title = "只读",
            description = "允许读取，但不允许修改远端文件",
            selected = selectedMode == PermissionMode.READ_ONLY,
            onClick = { onSetPermissionMode(PermissionMode.READ_ONLY) },
        )
        val customProfiles = state.permissionProfiles.filter { it.id !in builtInPermissionProfiles }
        if (customProfiles.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            customProfiles.forEach { profile ->
                PermissionDropdownItem(
                    title = profile.id,
                    description = profile.description,
                    selected = selectedMode == null && state.selectedPermissionProfile == profile.id,
                    enabled = profile.allowed,
                    onClick = { onSetPermissionProfile(profile.id) },
                )
            }
        }
    }
}

@Composable
private fun PermissionDropdownItem(
    title: String,
    description: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        enabled = enabled,
        onClick = onClick,
        trailingIcon = {
            if (selected) Icon(Icons.Outlined.Check, contentDescription = null)
        },
    )
}

@Composable
private fun ContextUsageRing(
    usage: RemoteThreadTokenUsage?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fraction = if (usage?.modelContextWindow != null && usage.modelContextWindow > 0) {
        (usage.totalTokens.toFloat() / usage.modelContextWindow.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percent = (fraction * 100).toInt()
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val progress = when {
        fraction >= 0.9f -> MaterialTheme.colorScheme.error
        fraction >= 0.7f -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    IconButton(
        onClick = onClick,
        modifier = modifier.size(32.dp).semantics {
            contentDescription = if (usage == null) "上下文用量尚不可用" else "上下文已使用 $percent%"
        },
    ) {
        Canvas(Modifier.size(21.dp)) {
            val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(track, style = stroke)
            if (fraction > 0f) {
                drawArc(
                    color = progress,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    style = stroke,
                )
            }
        }
    }
}

private enum class ModelSettingsPage { ROOT, MODEL, REASONING, SERVICE_TIER }

@Composable
private fun ModelSettingsDropdown(
    state: AppUiState,
    expanded: Boolean,
    page: ModelSettingsPage,
    properties: PopupProperties,
    onDismiss: () -> Unit,
    onPageChange: (ModelSettingsPage) -> Unit,
    onSetModel: (String) -> Unit,
    onSetReasoningEffort: (String) -> Unit,
    onSetServiceTier: (String?) -> Unit,
) {
    val selectedModel = state.models.firstOrNull { it.id == state.selectedModel }
    val selectedTier = selectedModel?.serviceTiers?.firstOrNull { it.id == state.selectedServiceTier }
    val fastTier = selectedModel?.serviceTiers?.firstOrNull { tier ->
        tier.id.equals("fast", ignoreCase = true) || tier.name.equals("fast", ignoreCase = true)
    }
    val showFastToggle = fastTier != null && selectedModel.serviceTiers.size == 1

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.width(300.dp),
        properties = properties,
    ) {
        when (page) {
            ModelSettingsPage.ROOT -> {
                ModelSettingsNavigationRow(
                    label = "模型",
                    value = selectedModel?.displayName ?: "未选择",
                    enabled = state.models.isNotEmpty(),
                    onClick = { onPageChange(ModelSettingsPage.MODEL) },
                )
                ModelSettingsNavigationRow(
                    label = "推理强度",
                    value = state.selectedReasoningEffort?.displayEffort() ?: "默认",
                    enabled = selectedModel?.supportedReasoningEfforts?.isNotEmpty() == true,
                    onClick = { onPageChange(ModelSettingsPage.REASONING) },
                )
                if (selectedModel?.serviceTiers?.isNotEmpty() == true) {
                    HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                    if (showFastToggle) {
                        DropdownMenuItem(
                            text = {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Fast 模式", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        if (state.selectedServiceTier == fastTier.id) "开启" else "关闭",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            trailingIcon = {
                                Switch(
                                    checked = state.selectedServiceTier == fastTier.id,
                                    onCheckedChange = null,
                                )
                            },
                            onClick = {
                                onSetServiceTier(fastTier.id.takeUnless { it == state.selectedServiceTier })
                            },
                        )
                    } else {
                        ModelSettingsNavigationRow(
                            label = "速度",
                            value = selectedTier?.name ?: "标准",
                            onClick = { onPageChange(ModelSettingsPage.SERVICE_TIER) },
                        )
                    }
                }
            }
            ModelSettingsPage.MODEL -> {
                ModelSettingsBackRow("模型") { onPageChange(ModelSettingsPage.ROOT) }
                state.models.forEach { model ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(model.displayName, style = MaterialTheme.typography.labelLarge)
                                if (model.description.isNotBlank()) {
                                    Text(
                                        model.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        onClick = {
                            onSetModel(model.id)
                            onPageChange(ModelSettingsPage.ROOT)
                        },
                        trailingIcon = {
                            if (model.id == state.selectedModel) Icon(Icons.Outlined.Check, contentDescription = null)
                        },
                    )
                }
            }
            ModelSettingsPage.REASONING -> {
                ModelSettingsBackRow("推理强度") { onPageChange(ModelSettingsPage.ROOT) }
                selectedModel?.supportedReasoningEfforts.orEmpty().forEach { effort ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(effort.value.displayEffort(), style = MaterialTheme.typography.labelLarge)
                                if (effort.description.isNotBlank()) {
                                    Text(
                                        effort.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        onClick = {
                            onSetReasoningEffort(effort.value)
                            onPageChange(ModelSettingsPage.ROOT)
                        },
                        trailingIcon = {
                            if (effort.value == state.selectedReasoningEffort) {
                                Icon(Icons.Outlined.Check, contentDescription = null)
                            }
                        },
                    )
                }
            }
            ModelSettingsPage.SERVICE_TIER -> {
                ModelSettingsBackRow("速度") { onPageChange(ModelSettingsPage.ROOT) }
                DropdownMenuItem(
                    text = { Text("标准") },
                    onClick = {
                        onSetServiceTier(null)
                        onPageChange(ModelSettingsPage.ROOT)
                    },
                    trailingIcon = {
                        if (state.selectedServiceTier == null) Icon(Icons.Outlined.Check, contentDescription = null)
                    },
                )
                selectedModel?.serviceTiers.orEmpty().forEach { tier ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(tier.name, style = MaterialTheme.typography.labelLarge)
                                if (tier.description.isNotBlank()) {
                                    Text(
                                        tier.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        onClick = {
                            onSetServiceTier(tier.id)
                            onPageChange(ModelSettingsPage.ROOT)
                        },
                        trailingIcon = {
                            if (tier.id == state.selectedServiceTier) Icon(Icons.Outlined.Check, contentDescription = null)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelSettingsNavigationRow(
    label: String,
    value: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Text(
                    value,
                    modifier = Modifier.widthIn(max = 138.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingIcon = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun ModelSettingsBackRow(title: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(title, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回") },
        onClick = onClick,
    )
    HorizontalDivider(Modifier.padding(horizontal = 12.dp))
}

internal fun modelSettingsSummary(
    modelId: String?,
    effort: String?,
    serviceTier: String?,
    translate: (String) -> String = { it },
): String = listOfNotNull(
    modelId?.removePrefix("gpt-")?.removePrefix("GPT-") ?: "模型",
    effort?.displayEffort()?.let(translate),
    serviceTier?.takeUnless { it.equals("standard", ignoreCase = true) },
).joinToString(" · ")

@Composable
private fun CompactComposerMenuButton(
    label: String,
    maxLabelWidth: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    showChevron: Boolean = true,
    labelColor: Color? = null,
) {
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        labelColor != null -> labelColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = modifier.height(32.dp)
            .clip(RoundedCornerShape(CodexRadius.small))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingIcon?.let {
            Icon(
                it,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = contentColor,
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            label,
            modifier = Modifier.widthIn(max = maxLabelWidth),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showChevron) {
            Spacer(Modifier.width(2.dp))
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = contentColor,
            )
        }
    }
}

@Composable
private fun GoalModeIndicator(
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(32.dp)
            .clip(RoundedCornerShape(CodexRadius.small))
            .clickable(onClick = onClear)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Flag,
            contentDescription = "取消目标标记",
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(5.dp))
        Text(
            "目标",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

internal fun extractGoalSlashObjective(text: String): String? {
    val trimmed = text.trimStart()
    if (!trimmed.startsWith("/goal", ignoreCase = true)) return null
    val suffix = trimmed.drop(5)
    if (suffix.isNotEmpty() && !suffix.first().isWhitespace()) return null
    return suffix.trim()
}

internal enum class SlashCommandAction {
    MODEL, REASONING, SERVICE_TIER, PLAN_MODE, PERMISSIONS, SKILLS, PLUGINS, RENAME, ARCHIVE, COMPACT,
    FORK, REVIEW, INIT, MCP, FEEDBACK,
    GOAL, NEW_TASK, STATUS,
}

internal data class SlashCommand(
    val name: String,
    val description: String,
    val icon: ImageVector,
    val action: SlashCommandAction,
    val value: String? = null,
)

private data class ComposerMentionOption(
    val kind: ComposerMentionKind,
    val title: String,
    val name: String,
    val description: String,
    val path: String,
    val token: String,
)

internal fun desktopSlashCommands(hasThread: Boolean): List<SlashCommand> = buildList {
    add(SlashCommand("model", "选择此任务的模型", Icons.Outlined.SmartToy, SlashCommandAction.MODEL))
    add(SlashCommand("reasoning", "设置推理强度", Icons.Outlined.Psychology, SlashCommandAction.REASONING))
    add(SlashCommand("plan", "将此任务切换到计划模式", Icons.Outlined.Flag, SlashCommandAction.PLAN_MODE))
    add(SlashCommand("permissions", "更改审批行为", Icons.Outlined.Tune, SlashCommandAction.PERMISSIONS))
    add(SlashCommand("skills", "提及远程技能", Icons.Outlined.Psychology, SlashCommandAction.SKILLS))
    add(SlashCommand("plugins", "提及已安装的远程插件", Icons.Outlined.Extension, SlashCommandAction.PLUGINS))
    add(SlashCommand("goal", "将下一条消息设为此任务的目标", Icons.Outlined.Flag, SlashCommandAction.GOAL))
    add(SlashCommand("init", "为此项目创建 AGENTS.md 说明", Icons.Outlined.Description, SlashCommandAction.INIT))
    add(SlashCommand("mcp", "显示远程 MCP 服务器状态", Icons.Outlined.Hub, SlashCommandAction.MCP))
    add(SlashCommand("feedback", "发送关于此任务的反馈", Icons.Outlined.ErrorOutline, SlashCommandAction.FEEDBACK))
    add(SlashCommand("compact", "压缩此任务的上下文", Icons.Outlined.Description, SlashCommandAction.COMPACT))
    if (hasThread) {
        add(SlashCommand("rename", "重命名当前任务", Icons.Outlined.Edit, SlashCommandAction.RENAME))
        add(SlashCommand("archive", "归档当前任务", Icons.Outlined.Archive, SlashCommandAction.ARCHIVE))
        add(SlashCommand("fork", "在新任务中继续", Icons.AutoMirrored.Outlined.CallSplit, SlashCommandAction.FORK))
        add(SlashCommand("review-mode", "审查未提交的变更或其他目标", Icons.Outlined.Code, SlashCommandAction.REVIEW))
    }
    add(SlashCommand("new", "在此项目中新建任务", Icons.Outlined.Add, SlashCommandAction.NEW_TASK))
    add(SlashCommand("status", "显示远程 Codex 连接状态", Icons.Outlined.Computer, SlashCommandAction.STATUS))
}

@Composable
private fun ComposerSuggestionPopup(
    triggerKind: ComposerTriggerKind,
    slashCommands: List<SlashCommand>,
    mentionOptions: List<ComposerMentionOption>,
    fileOptions: List<ComposerMentionOption>,
    loading: Boolean,
    error: String?,
    fileSearchLoading: Boolean,
    fileSearchError: String?,
    mentionKindFilter: ComposerMentionKind?,
    onSlashCommand: (SlashCommand) -> Unit,
    onMention: (ComposerMentionOption) -> Unit,
    onFile: (ComposerMentionOption) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp)
            .padding(horizontal = CodexSpacing.pageGutter),
        shape = RoundedCornerShape(CodexRadius.panel),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 5.dp,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            if (triggerKind == ComposerTriggerKind.SLASH_COMMAND) {
                if (slashCommands.isEmpty()) item { ComposerPopupMessage("未找到命令") }
                items(slashCommands, key = { "slash-${it.name}" }) { command ->
                    ComposerPopupRow(
                        icon = command.icon,
                        title = "/${command.name}",
                        description = command.description,
                        onClick = { onSlashCommand(command) },
                    )
                }
            } else if (triggerKind == ComposerTriggerKind.FILE_MENTION) {
                item {
                    Text(
                        "文件",
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(fileOptions, key = { "file-${it.path}" }) { option ->
                    ComposerPopupRow(
                        icon = Icons.Outlined.Description,
                        title = option.title,
                        description = option.description,
                        onClick = { onFile(option) },
                    )
                }
                if (fileOptions.isEmpty()) {
                    item {
                        ComposerPopupMessage(
                            when {
                                fileSearchLoading -> "正在搜索远端文件…"
                                !fileSearchError.isNullOrBlank() -> fileSearchError
                                else -> "继续输入文件名，或检查当前项目目录"
                            },
                        )
                    }
                }
            } else {
                item {
                    Text(
                        when (mentionKindFilter) {
                            ComposerMentionKind.SKILL -> "技能"
                            ComposerMentionKind.PLUGIN -> "插件"
                            ComposerMentionKind.FILE -> "文件"
                            null -> "技能与插件"
                        },
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(mentionOptions, key = { "mention-${it.kind}-${it.path}" }) { option ->
                    val detail = option.description.takeIf(String::isNotBlank)
                        ?.let { "${option.token} · $it" } ?: option.token
                    ComposerPopupRow(
                        icon = when (option.kind) {
                            ComposerMentionKind.SKILL -> Icons.Outlined.Psychology
                            ComposerMentionKind.PLUGIN -> Icons.Outlined.Extension
                            ComposerMentionKind.FILE -> Icons.Outlined.Description
                        },
                        title = option.title,
                        description = detail,
                        onClick = { onMention(option) },
                    )
                }
                if (mentionOptions.isEmpty()) {
                    item {
                        ComposerPopupMessage(
                            when {
                                loading -> "正在从远程 Codex 加载…"
                                !error.isNullOrBlank() -> error
                                else -> "无匹配的远程技能或已安装插件"
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerPopupRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ComposerPopupMessage(message: String) {
    Text(
        message,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 14.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RemoteAuthenticationState(
    loading: Boolean,
    onLogin: () -> Unit,
    modifier: Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 440.dp).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(16.dp))
            Text("登录远程 Codex", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                "SSH 已连接，但远端 Codex 没有可用账号。登录会发生在远端主机，完成后会自动加载模型。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = onLogin, enabled = !loading) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (loading) "正在启动登录" else "使用 ChatGPT 登录")
            }
        }
    }
}

@Composable
private fun ConnectionState(
    icon: ImageVector?,
    title: String,
    detail: String,
    loading: Boolean,
    modifier: Modifier,
    action: (() -> Unit)? = null,
    actionLabel: String = "连接列表",
    secondaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String = "连接列表",
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 440.dp).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (loading) CircularProgressIndicator(Modifier.size(30.dp), strokeWidth = 2.5.dp)
            else icon?.let { Icon(it, contentDescription = null, modifier = Modifier.size(34.dp)) }
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (action != null) {
                Spacer(Modifier.height(18.dp))
                Button(onClick = action) { Text(actionLabel) }
            }
            if (secondaryAction != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = secondaryAction) { Text(secondaryActionLabel) }
            }
        }
    }
}

@Composable
private fun ApprovalDialog(
    approval: com.codex.remote.domain.ApprovalRequest,
    onDecision: (String, Map<String, List<String>>) -> Unit,
) {
    val answers = remember(approval.requestId) {
        mutableStateMapOf<String, String>().apply {
            approval.questions.forEach { question ->
                this[question.id] = question.options.firstOrNull().orEmpty()
            }
        }
    }
    AlertDialog(
        onDismissRequest = {},
        icon = {
            Icon(
                if (approval.kind == ApprovalKind.FILE_CHANGE) Icons.Outlined.Code else Icons.Outlined.Terminal,
                contentDescription = null,
            )
        },
        title = { Text(approval.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(approval.detail, style = MaterialTheme.typography.bodyMedium)
                if (approval.kind == ApprovalKind.USER_INPUT) {
                    approval.questions.forEach { question ->
                        if (question.header.isNotBlank()) {
                            Text(question.header, style = MaterialTheme.typography.labelLarge)
                        }
                        Text(question.question, style = MaterialTheme.typography.bodyMedium)
                        question.options.forEach { option ->
                            val selected = answers[question.id] == option
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(CodexRadius.small))
                                    .selectable(selected = selected, onClick = { answers[question.id] = option })
                                    .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (selected) Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                                else Spacer(Modifier.width(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(option)
                            }
                        }
                        OutlinedTextField(
                            value = answers[question.id].orEmpty(),
                            onValueChange = { answers[question.id] = it },
                            label = { Text("回复") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(CodexRadius.card),
                    ) {
                        SelectionContainer {
                            Text(approval.detail, Modifier.fillMaxWidth().padding(10.dp), style = MonoText)
                        }
                    }
                    if (approval.kind == ApprovalKind.COMMAND || approval.kind == ApprovalKind.FILE_CHANGE) {
                        Text(
                            "选择“本会话内允许”后，本会话后续同类请求会自动批准。",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onDecision("accept", answers.mapValues { listOf(it.value) })
            }, enabled = approval.kind != ApprovalKind.USER_INPUT || answers.values.all { it.isNotBlank() }) {
                Text(if (approval.kind == ApprovalKind.USER_INPUT) "发送" else "允许一次")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onDecision("decline", emptyMap()) }) { Text("拒绝") }
                if (approval.kind == ApprovalKind.COMMAND || approval.kind == ApprovalKind.FILE_CHANGE) {
                    TextButton(onClick = { onDecision("acceptForSession", emptyMap()) }) { Text("本会话内允许") }
                }
            }
        },
    )
}

@Composable
private fun RenameThreadDialog(
    thread: RemoteThread,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
) {
    var name by remember(thread.id) { mutableStateOf(thread.title) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
        title = { Text("重命名任务") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("任务名称") },
            )
        },
        confirmButton = {
            Button(onClick = { onRename(name.trim()) }, enabled = name.isNotBlank()) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ArchiveThreadDialog(
    thread: RemoteThread,
    onDismiss: () -> Unit,
    onArchive: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
        title = { Text("归档任务？") },
        text = {
            Text("${thread.title} 将从项目列表移除，其远程 Codex 历史会保留在归档中。")
        },
        confirmButton = { Button(onClick = onArchive) { Text("归档") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun RemoteDeviceLoginDialog(
    login: RemoteDeviceLogin,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { Icon(Icons.Outlined.Key, contentDescription = null) },
        title = { Text("登录远程 Codex") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("在浏览器中打开登录页并输入设备码。完成后此窗口会自动关闭。")
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(CodexRadius.card),
                ) {
                    SelectionContainer {
                        Text(
                            login.userCode,
                            Modifier.fillMaxWidth().padding(14.dp),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                        )
                    }
                }
                SelectionContainer {
                    Text(
                        login.verificationUrl,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = { Button(onClick = onOpen) { Text("打开登录页面") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("取消") } },
    )
}

@Composable
internal fun HostKeyConfirmationDialog(
    host: String,
    fingerprint: String,
    onTrust: () -> Unit,
    onReject: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        icon = { Icon(Icons.Outlined.Key, contentDescription = null) },
        title = { Text("验证 SSH 主机") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(host, style = MaterialTheme.typography.titleMedium)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(CodexRadius.card),
                ) {
                    SelectionContainer {
                        Text(fingerprint, Modifier.fillMaxWidth().padding(12.dp), style = MonoText)
                    }
                }
                Text(
                    "请与服务器管理员或 ssh-keygen 输出核对此指纹。确认前不会发送登录凭据。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { Button(onClick = onTrust) { Text("信任并连接") } },
        dismissButton = { TextButton(onClick = onReject) { Text("取消") } },
    )
}

private fun formatThreadTime(epochSeconds: Long): String {
    if (epochSeconds <= 0) return ""
    return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(epochSeconds * 1000))
}

private fun String.displayEffort(): String = when (lowercase()) {
    "none" -> "无"
    "minimal" -> "最低"
    "low" -> "低"
    "medium" -> "中"
    "high" -> "高"
    "xhigh" -> "很高"
    "ultra" -> "极高"
    "max" -> "最高"
    else -> replaceFirstChar { character ->
        if (character.isLowerCase()) character.titlecase() else character.toString()
    }
}

internal fun readComposerImageAttachment(
    context: Context,
    uri: Uri,
    dataSaver: Boolean,
): ComposerImageAttachment {
    val resolver = context.contentResolver
    var displayName = "image"
    var declaredSize: Long? = null
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0) displayName = cursor.getString(nameIndex)?.takeIf(String::isNotBlank) ?: displayName
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) declaredSize = cursor.getLong(sizeIndex)
        }
    }
    val extension = displayName.substringAfterLast('.', "")
        .ifBlank { uri.lastPathSegment.orEmpty().substringAfterLast('.', "") }
    val mimeType = resolver.getType(uri)?.takeIf { it.startsWith("image/") }
        ?: MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(extension.lowercase())
            ?.takeIf { it.startsWith("image/") }
        ?: throw IllegalArgumentException("仅支持图片附件")
    if (declaredSize != null && declaredSize!! > MAX_COMPOSER_IMAGE_BYTES) {
        throw IllegalArgumentException("图片不能超过 20 MB")
    }
    val source = File.createTempFile("composer_image_", ".source", context.cacheDir)
    try {
        val input = resolver.openInputStream(uri) ?: throw IllegalArgumentException("无法读取所选图片")
        var total = 0L
        input.use { inputStream ->
            source.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = inputStream.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    total += read
                    if (total > MAX_COMPOSER_IMAGE_BYTES) {
                        throw IllegalArgumentException("图片不能超过 20 MB")
                    }
                    output.write(buffer, 0, read)
                }
            }
        }
        if (total <= 0L) throw IllegalArgumentException("所选图片为空")

        val maxDimension = if (dataSaver) {
            MAX_COMPOSER_IMAGE_DIMENSION_DATA_SAVER
        } else {
            MAX_COMPOSER_IMAGE_DIMENSION
        }
        val originalLimit = if (dataSaver) 768_000L else 1_500_000L
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        val dimensionsFit = bounds.outWidth in 1..maxDimension && bounds.outHeight in 1..maxDimension
        if (mimeType == "image/gif" ||
            (total <= originalLimit && dimensionsFit)
        ) {
            val bytes = source.readBytes()
            return composerImageAttachment(displayName, mimeType, bytes)
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            if (total <= MAX_COMPOSER_IMAGE_FALLBACK_BYTES) {
                return composerImageAttachment(displayName, mimeType, source.readBytes())
            }
            throw IllegalArgumentException("无法读取图片尺寸，请换一张图片")
        }
        val sampleSize = composerImageSampleSize(
            width = bounds.outWidth,
            height = bounds.outHeight,
            maxDimension = maxDimension,
        )
        val bitmap = BitmapFactory.decodeFile(
            source.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        ) ?: run {
            if (total <= MAX_COMPOSER_IMAGE_FALLBACK_BYTES) {
                return composerImageAttachment(displayName, mimeType, source.readBytes())
            }
            throw IllegalArgumentException("无法压缩图片，请换一张图片")
        }
        val format = when (mimeType) {
            "image/png" -> Bitmap.CompressFormat.PNG
            "image/webp" -> Bitmap.CompressFormat.WEBP
            else -> Bitmap.CompressFormat.JPEG
        }
        val quality = if (dataSaver) 78 else 86
        val encoded = ByteArrayOutputStream().use { output ->
            bitmap.compress(format, quality, output)
            output.toByteArray()
        }
        bitmap.recycle()
        if (encoded.isEmpty()) {
            throw IllegalArgumentException("无法压缩图片，请换一张图片")
        }
        val encodedMimeType = when (format) {
            Bitmap.CompressFormat.PNG -> "image/png"
            Bitmap.CompressFormat.WEBP -> "image/webp"
            else -> "image/jpeg"
        }
        return composerImageAttachment(displayName, encodedMimeType, encoded)
    } finally {
        runCatching { source.delete() }
    }
}

private fun composerImageAttachment(
    displayName: String,
    mimeType: String,
    bytes: ByteArray,
): ComposerImageAttachment = ComposerImageAttachment(
    displayName = displayName,
    mimeType = mimeType,
    dataUrl = "data:$mimeType;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}",
    sizeBytes = bytes.size,
)

internal fun composerImageSampleSize(width: Int, height: Int, maxDimension: Int): Int {
    if (width <= 0 || height <= 0 || maxDimension <= 0) return 1
    var sampleSize = 1
    while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
        sampleSize *= 2
    }
    return sampleSize
}

private fun readComposerFileAttachment(
    context: Context,
    uri: Uri,
    maxBytes: Long,
): ComposerFileAttachment {
    val resolver = context.contentResolver
    var displayName = "file"
    var declaredSize: Long? = null
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0) displayName = cursor.getString(nameIndex)?.takeIf(String::isNotBlank) ?: displayName
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) declaredSize = cursor.getLong(sizeIndex)
        }
    }
    if (declaredSize != null && declaredSize!! > maxBytes) {
        throw IllegalArgumentException("文件不能超过 ${formatAttachmentSize(maxBytes)}")
    }
    val safeName = displayName.replace(Regex("""[\\/:*?"<>|\s]+"""), "_")
        .trim('_', '.')
        .takeLast(96)
        .ifBlank { "file" }
    val directory = File(context.cacheDir, "composer-files").apply { mkdirs() }
    val destination = File(directory, "${UUID.randomUUID()}-$safeName")
    val digest = MessageDigest.getInstance("SHA-256")
    try {
        val input = resolver.openInputStream(uri) ?: throw IllegalArgumentException("无法读取所选文件")
        input.use { source ->
            destination.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = source.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    total += read
                    if (total > maxBytes) {
                        throw IllegalArgumentException("文件不能超过 ${formatAttachmentSize(maxBytes)}")
                    }
                    digest.update(buffer, 0, read)
                    output.write(buffer, 0, read)
                }
            }
        }
        return ComposerFileAttachment(
            displayName = displayName,
            mimeType = resolver.getType(uri) ?: "application/octet-stream",
            localPath = destination.absolutePath,
            sizeBytes = destination.length(),
            sha256 = digest.digest().joinToString("") { byte ->
                (byte.toInt() and 0xff).toString(16).padStart(2, '0')
            },
        )
    } catch (error: Throwable) {
        destination.delete()
        throw error
    }
}

private fun formatAttachmentSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private const val MAX_COMPOSER_IMAGES = 4
private const val MAX_COMPOSER_FILES = 5
private const val MAX_COMPOSER_IMAGE_BYTES = 20 * 1024 * 1024
private const val MAX_COMPOSER_IMAGE_FALLBACK_BYTES = 4L * 1024 * 1024
private const val MAX_COMPOSER_IMAGE_DIMENSION = 2_048
private const val MAX_COMPOSER_IMAGE_DIMENSION_DATA_SAVER = 1_536
