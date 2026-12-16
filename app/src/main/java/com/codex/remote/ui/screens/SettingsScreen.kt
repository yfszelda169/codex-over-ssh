package com.codex.remote.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.codex.remote.BuildConfig
import com.codex.remote.domain.AppFontSettings
import com.codex.remote.domain.AppThemeMode
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.ConnectionStatus
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.domain.DailyTokenUsage
import com.codex.remote.domain.PermissionMode
import com.codex.remote.domain.allowsFullAccessPermission
import com.codex.remote.domain.isDataSaverActive
import com.codex.remote.i18n.AppLanguage
import com.codex.remote.i18n.LocalAppLanguage
import com.codex.remote.i18n.LocalLanguageTranslator
import com.codex.remote.i18n.Text
import com.codex.remote.ui.theme.CodexRadius
import com.codex.remote.ui.theme.CodexSlider
import com.codex.remote.ui.theme.CodexSpacing
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onOpenConnections: () -> Unit,
    onOpenRootPicker: () -> Unit,
    onNavigateRootPicker: (String) -> Unit,
    onChooseRoot: (String) -> Unit,
    onCloseRootPicker: () -> Unit,
    onOpenRemoteSettings: () -> Unit,
    onCheckUpdate: () -> Unit = {},
    onSaveFontSettings: (AppFontSettings) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetDataSaverMode: (DataSaverMode) -> Unit,
    onSetSshKeepAliveSeconds: (Int) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetShowThinkingProcess: (Boolean) -> Unit = {},
    onSaveCustomDataSaverSettings: (CustomDataSaverSettings) -> Unit,
    onSetPermissionMode: (PermissionMode) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit = {},
) {
    var showFontSettings by rememberSaveable { mutableStateOf(false) }
    var showThemeSettings by rememberSaveable { mutableStateOf(false) }
    var showDataTransferSettings by rememberSaveable { mutableStateOf(false) }
    var showLanguageSettings by rememberSaveable { mutableStateOf(false) }
    val translator = LocalLanguageTranslator.current
    val resolvedLanguage = LocalAppLanguage.current
    BackHandler(
        enabled = !state.isRootPickerOpen && !showFontSettings && !showThemeSettings &&
            !showDataTransferSettings && !showLanguageSettings,
        onBack = onBack,
    )
    val fullAccessAllowed = when {
        state.connectionStatus != ConnectionStatus.CONNECTED -> null
        else -> state.permissionProfiles.allowsFullAccessPermission()
    }
    val fullAccessEnabled = permissionModeFor(
        state.selectedPermissionProfile,
        state.approvalPolicy,
        state.approvalsReviewer,
    ) == PermissionMode.FULL_ACCESS
    if (showDataTransferSettings) {
        DataTransferSettingsScreen(
            mode = state.dataSaverMode,
            isActive = state.isDataSaverActive,
            isMeteredNetwork = state.isMeteredNetwork,
            customSettings = state.customDataSaverSettings,
            sshKeepAliveSeconds = state.sshKeepAliveSeconds,
            onBack = { showDataTransferSettings = false },
            onSelectMode = onSetDataSaverMode,
            onSetSshKeepAliveSeconds = onSetSshKeepAliveSeconds,
            onSaveCustomSettings = onSaveCustomDataSaverSettings,
        )
        return
    }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val twoColumn = maxWidth >= 840.dp
            val connectionSections: @Composable ColumnScope.() -> Unit = {
                SettingsSectionLabel("连接")
                SettingsCard {
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.Computer, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "远程主机",
                        subtitle = state.activeConnection
                            ?.let { "${it.name} · ${it.username}@${it.host}" }
                            ?: "管理 SSH 主机与凭据",
                        onClick = onOpenConnections,
                    )
                }
                SettingsSectionLabel("本地设置")
                SettingsCard {
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.DarkMode, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "外观",
                        subtitle = themeSummary(state.themeMode),
                        onClick = { showThemeSettings = true },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "字号",
                        subtitle = fontSettingsSummary(state.fontSettings),
                        onClick = { showFontSettings = true },
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = { Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "显示思考过程",
                        subtitle = if (state.showThinkingProcess) {
                            "显示思考过程和运行的命令"
                        } else {
                            "仅显示“思考中”，思考过程和命令折叠"
                        },
                        checked = state.showThinkingProcess,
                        onCheckedChange = onSetShowThinkingProcess,
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "语言",
                        subtitle = appLanguageLabel(state.appLanguage, resolvedLanguage, translator),
                        onClick = { showLanguageSettings = true },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.DataSaverOn, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "数据传输",
                        subtitle = dataSaverSummary(state),
                        onClick = { showDataTransferSettings = true },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.BarChart, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "今日 Token",
                        subtitle = todayTokenSummary(state.todayTokenUsage),
                        onClick = null,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = { Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "任务通知",
                        subtitle = if (state.notificationsEnabled) {
                            "任务完成或需要审批时通知，点击可进入对应会话"
                        } else {
                            "已关闭后台任务通知"
                        },
                        checked = state.notificationsEnabled,
                        onCheckedChange = onSetNotificationsEnabled,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "完全访问权限",
                        subtitle = when {
                            fullAccessAllowed == null -> "连接后读取远端 Codex 主机设置"
                            !fullAccessAllowed -> "远端策略已禁用完全访问"
                            fullAccessEnabled -> "已开启，输入区会显示“完全访问”"
                            else -> "已关闭，输入区会显示“询问”"
                        },
                        enabled = fullAccessAllowed == true,
                        onCheckedChange = { enabled ->
                            onSetPermissionMode(if (enabled) PermissionMode.FULL_ACCESS else PermissionMode.ASK)
                        },
                        checked = fullAccessEnabled,
                    )
                }
            }
            val remoteSections: @Composable ColumnScope.() -> Unit = {
                SettingsSectionLabel("远端设置")
                SettingsCard {
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "根目录",
                        subtitle = state.projectRoot,
                        onClick = onOpenRootPicker,
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "远端设置",
                        subtitle = state.remoteConfig
                            ?.let { "${it.model.ifBlank { "默认模型" }} · ${it.approvalPolicy}" }
                            ?: "模型、审批、功能开关（远端全局）",
                        onClick = onOpenRemoteSettings,
                    )
                }
                SettingsSectionLabel("关于")
                SettingsCard {
                    SettingsRow(
                        icon = { Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        title = "客户端版本",
                        subtitle = "${BuildConfig.VERSION_NAME} 多语言版",
                        onClick = null,
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = {
                            if (state.isUpdateChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        },
                        title = state.availableUpdate?.let { "发现新版本 ${it.versionName}" } ?: "检查更新",
                        subtitle = updateSummary(state),
                        onClick = onCheckUpdate,
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = { Spacer(Modifier.width(22.dp)) },
                        title = "远端 Codex",
                        subtitle = state.remoteServer?.let { server ->
                            server.codexVersion.takeIf(String::isNotBlank)?.let { "Codex $it" }
                                ?: "已连接 · 版本未知"
                        } ?: "未连接",
                        onClick = null,
                    )
                }
                Spacer(Modifier.height(CodexSpacing.xLarge))
            }

            if (twoColumn) {
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1120.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = CodexSpacing.pageGutter),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(Modifier.weight(1f)) { connectionSections() }
                    Column(Modifier.weight(1f)) { remoteSections() }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        Modifier.widthIn(max = 840.dp).fillMaxWidth()
                            .padding(horizontal = CodexSpacing.pageGutter),
                    ) {
                        connectionSections()
                        remoteSections()
                    }
                }
            }
        }
    }

    if (state.isRootPickerOpen) {
        RootPickerDialog(
            state = state,
            onNavigate = onNavigateRootPicker,
            onChoose = onChooseRoot,
            onDismiss = onCloseRootPicker,
        )
    }
    if (showFontSettings) {
        FontSettingsDialog(
            settings = state.fontSettings,
            onDismiss = { showFontSettings = false },
            onSave = {
                onSaveFontSettings(it)
                showFontSettings = false
            },
        )
    }
    if (showThemeSettings) {
        ThemeSettingsDialog(
            selected = state.themeMode,
            onDismiss = { showThemeSettings = false },
            onSelect = onSetThemeMode,
        )
    }
    if (showLanguageSettings) {
        LanguageSettingsDialog(
            selected = state.appLanguage,
            onDismiss = { showLanguageSettings = false },
            onSelect = {
                onSetAppLanguage(it)
                showLanguageSettings = false
            },
        )
    }
}

@Composable
private fun LanguageSettingsDialog(
    selected: AppLanguage,
    onDismiss: () -> Unit,
    onSelect: (AppLanguage) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("应用语言") },
        text = {
            Column {
                Text(
                    "首次打开会跟随系统语言；无法识别的系统语言使用英语。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                AppLanguage.selectable.forEach { language ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clickable { onSelect(language) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == language,
                            onClick = { onSelect(language) },
                        )
                        Text(
                            if (language == AppLanguage.SYSTEM) "跟随系统" else language.endonym,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}

private fun appLanguageLabel(
    language: AppLanguage,
    resolvedLanguage: AppLanguage,
    translator: com.codex.remote.i18n.LanguageTranslator,
): String =
    if (language == AppLanguage.SYSTEM) {
        "${translator.translate("跟随系统")} · ${resolvedLanguage.endonym}"
    } else {
        language.endonym
    }

private fun updateSummary(state: AppUiState): String = when {
    state.availableUpdate != null -> "点击查看更新内容并覆盖安装"
    state.isUpdateChecking -> "正在检查 GitHub Releases…"
    !state.updateCheckError.isNullOrBlank() -> "检查失败：${state.updateCheckError}"
    state.lastUpdateCheckAt > 0 ->
        "已是最新版本 · 上次检查 ${
            SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(state.lastUpdateCheckAt))
        }"
    else -> "从 GitHub Releases 检查最新版本"
}

private fun themeSummary(mode: AppThemeMode): String = when (mode) {
    AppThemeMode.SYSTEM -> "跟随系统 · 自动切换浅色和深色"
    AppThemeMode.LIGHT -> "白色主题 · 始终使用浅色界面"
    AppThemeMode.DARK -> "黑色主题 · 始终使用深色界面"
}

private fun themeLabel(mode: AppThemeMode): String = when (mode) {
    AppThemeMode.SYSTEM -> "跟随系统"
    AppThemeMode.LIGHT -> "白色主题"
    AppThemeMode.DARK -> "黑色主题"
}

private fun themeDescription(mode: AppThemeMode): String = when (mode) {
    AppThemeMode.SYSTEM -> "手机切换深色模式时自动跟随"
    AppThemeMode.LIGHT -> "始终使用明亮的浅色界面"
    AppThemeMode.DARK -> "始终使用低亮度的深色界面"
}

@Composable
private fun fontSettingsSummary(settings: AppFontSettings): String {
    val translator = LocalLanguageTranslator.current
    val interfaceLabel = translator.translate("界面")
    val threadListLabel = translator.translate("列表")
    val conversationLabel = translator.translate("对话")
    val composerLabel = translator.translate("输入")
    return listOf(
        "$interfaceLabel ${fontPercent(settings.interfaceScale)}",
        "$threadListLabel ${fontPercent(settings.threadListScale)}",
        "$conversationLabel ${fontPercent(settings.conversationScale)}",
        "$composerLabel ${fontPercent(settings.composerScale)}",
    ).joinToString(" · ")
}

private fun fontPercent(scale: Float): String = "${(scale * 100).roundToInt()}%"

@Composable
private fun todayTokenSummary(usage: DailyTokenUsage): String {
    val translator = LocalLanguageTranslator.current
    val sent = translator.translate("发送")
    val received = translator.translate("接收")
    val total = translator.translate("合计")
    return "$sent ${tokenCountLabel(usage.inputTokens)} · " +
        "$received ${tokenCountLabel(usage.outputTokens)} · " +
        "$total ${tokenCountLabel(usage.totalTokens)}"
}

internal fun tokenCountLabel(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.CHINA).format(value.coerceAtLeast(0))

@Composable
private fun ThemeSettingsDialog(
    selected: AppThemeMode,
    onDismiss: () -> Unit,
    onSelect: (AppThemeMode) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("外观") },
        text = {
            Column {
                Text(
                    "选择跟随系统，或固定使用白色、黑色主题。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clickable { onSelect(mode) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == mode, onClick = { onSelect(mode) })
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(themeLabel(mode), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                themeDescription(mode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        },
    )
}

@Composable
private fun dataSaverSummary(state: AppUiState): String {
    val translator = LocalLanguageTranslator.current
    return when (state.dataSaverMode) {
        DataSaverMode.OFF -> "关闭 · 使用完整会话和历史"
        DataSaverMode.CELLULAR -> if (state.isDataSaverActive) {
            "移动数据已生效 · 首批会话 · 最近 2 轮 · 图片手动下载"
        } else {
            "仅移动数据 · 当前 Wi‑Fi 使用完整模式"
        }
        DataSaverMode.ALWAYS -> "始终生效 · 首批会话 · 最近 2 轮 · 图片手动下载"
        DataSaverMode.CUSTOM -> if (state.isDataSaverActive) {
            val pageSize = state.customDataSaverSettings.threadPageSize
            val sessionsUnit = translator.translate("条会话")
            val pageLabel = if (pageSize == 0) {
                translator.translate("全部会话")
            } else {
                "$pageSize $sessionsUnit"
            }
            "自定义已生效 · $pageLabel · ${state.customDataSaverSettings.historyTurns} 轮历史"
        } else {
            "自定义 · 当前网络使用完整模式"
        }
    }
}

@Composable
private fun FontSettingsDialog(
    settings: AppFontSettings,
    onDismiss: () -> Unit,
    onSave: (AppFontSettings) -> Unit,
) {
    var interfaceScale by remember(settings) { mutableFloatStateOf(settings.interfaceScale) }
    var threadListScale by remember(settings) { mutableFloatStateOf(settings.threadListScale) }
    var conversationScale by remember(settings) { mutableFloatStateOf(settings.conversationScale) }
    var composerScale by remember(settings) { mutableFloatStateOf(settings.composerScale) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("字号") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "分别调整各区域的文字大小，保存后立即应用。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FontScaleSlider("界面文字", interfaceScale) { interfaceScale = it }
                FontScaleSlider("会话列表", threadListScale) { threadListScale = it }
                FontScaleSlider("对话内容", conversationScale) { conversationScale = it }
                FontScaleSlider("输入框", composerScale) { composerScale = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        AppFontSettings(
                            interfaceScale = interfaceScale,
                            threadListScale = threadListScale,
                            conversationScale = conversationScale,
                            composerScale = composerScale,
                        ),
                    )
                },
            ) { Text("保存") }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        interfaceScale = 1f
                        threadListScale = 1f
                        conversationScale = 1f
                        composerScale = 1f
                    },
                ) { Text("恢复默认") }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
    )
}

@Composable
private fun FontScaleSlider(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                fontPercent(value),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        CodexDesignSlider(
            value = value,
            onValueChange = { onValueChange((it * 20).roundToInt() / 20f) },
            valueRange = AppFontSettings.MIN_SCALE..AppFontSettings.MAX_SCALE,
            contentDescription = title,
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CodexDesignSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val dragged by interactionSource.collectIsDraggedAsState()
    val active = pressed || dragged
    val thumbWidth by animateDpAsState(
        targetValue = if (active) CodexSlider.pressedThumbWidth else CodexSlider.thumbWidth,
        label = "sliderThumbWidth",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (active) CodexSlider.pressedThumbHeight else CodexSlider.thumbHeight,
        label = "sliderThumbHeight",
    )
    val thumbCorner by animateDpAsState(
        targetValue = if (active) CodexSlider.pressedThumbCorner else CodexSlider.thumbCorner,
        label = "sliderThumbCorner",
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (active) CodexSlider.pressedIndicatorWidth else CodexSlider.indicatorWidth,
        label = "sliderIndicatorWidth",
    )
    val indicatorHeight by animateDpAsState(
        targetValue = if (active) CodexSlider.pressedIndicatorHeight else CodexSlider.indicatorHeight,
        label = "sliderIndicatorHeight",
    )
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val thumbShape = RoundedCornerShape(thumbCorner)
    val thumbContainer = if (dark) Color(0xFF3A3A3C) else Color.White
    val thumbBorder = if (dark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.08f)
    val inactiveTrack = if (dark) Color(0xFF3A3A3C) else Color(0xFFC7C7CC)
    val activeTrack = MaterialTheme.colorScheme.primary
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().height(CodexSlider.touchHeight).semantics {
            this.contentDescription = contentDescription
        },
        valueRange = valueRange,
        interactionSource = interactionSource,
        thumb = {
            Box(
                modifier = Modifier
                    .shadow(3.dp, thumbShape)
                    .size(thumbWidth, thumbHeight)
                    .clip(thumbShape)
                    .background(thumbContainer)
                    .border(1.dp, thumbBorder, thumbShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(indicatorWidth, indicatorHeight)
                        .clip(RoundedCornerShape(CodexRadius.capsule))
                        .background(activeTrack),
                )
            }
        },
        track = { sliderState ->
            val range = sliderState.valueRange
            val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
            val fraction = ((sliderState.value - range.start) / span).coerceIn(0f, 1f)
            Canvas(Modifier.fillMaxWidth().height(CodexSlider.trackHeight)) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = inactiveTrack, cornerRadius = radius)
                drawRoundRect(
                    color = activeTrack,
                    size = Size(size.width * fraction, size.height),
                    cornerRadius = radius,
                )
            }
        },
    )
}

@Composable
private fun RootPickerDialog(
    state: AppUiState,
    onNavigate: (String) -> Unit,
    onChoose: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val currentPath = state.rootPickerPath ?: state.projectRoot
    val parentPath = remoteParentPath(currentPath)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置根目录") },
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
                    state.isRootPickerLoading -> Row(
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) { androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
                    state.rootPickerError != null -> Column(Modifier.fillMaxWidth().heightIn(min = 110.dp)) {
                        Text(state.rootPickerError, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { onNavigate(currentPath) }) { Text("重试") }
                    }
                    else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                        if (parentPath != null) {
                            item(key = "parent") {
                                RootPathRow("..") { onNavigate(parentPath) }
                            }
                        }
                        items(state.rootPickerEntries, key = { it.name }) { entry ->
                            RootPathRow(entry.name) { onNavigate(appendRemotePath(currentPath, entry.name)) }
                        }
                        if (state.rootPickerEntries.isEmpty() && parentPath == null) {
                            item { Text("该文件夹为空", Modifier.padding(vertical = 20.dp)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onChoose(currentPath) }, enabled = !state.isRootPickerLoading) {
                Text("设为此根目录")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun RootPathRow(name: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(name, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun SettingsSectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth()
            .padding(start = CodexSpacing.xSmall, top = 18.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CodexRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = CodexSpacing.pageGutter),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun SettingsRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = CodexSpacing.pageGutter, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onClick != null) {
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = CodexSpacing.pageGutter, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}
