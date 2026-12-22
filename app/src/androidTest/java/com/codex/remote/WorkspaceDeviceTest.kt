package com.codex.remote

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.codex.remote.data.rpc.CodexRpcClient
import com.codex.remote.data.store.ConnectionStore
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.AuthType
import com.codex.remote.domain.ComposerImageAttachment
import com.codex.remote.domain.ComposerFileAttachment
import com.codex.remote.domain.ComposerMention
import com.codex.remote.domain.ConnectionStatus
import com.codex.remote.domain.CustomDataSaverSettings
import com.codex.remote.domain.DailyTokenUsage
import com.codex.remote.domain.FailedComposerSubmission
import com.codex.remote.domain.FileChangeSummary
import com.codex.remote.domain.PermissionMode
import com.codex.remote.domain.ReasoningEffortOption
import com.codex.remote.domain.RemoteAccount
import com.codex.remote.domain.RemoteCollaborationMode
import com.codex.remote.domain.RemoteModel
import com.codex.remote.domain.RemoteChanges
import com.codex.remote.domain.RemoteChangedFile
import com.codex.remote.domain.RemoteMcpResource
import com.codex.remote.domain.RemoteMcpServerStatus
import com.codex.remote.domain.RemoteMcpTool
import com.codex.remote.domain.RemotePlugin
import com.codex.remote.domain.RemoteProject
import com.codex.remote.domain.RemoteServiceTier
import com.codex.remote.domain.RemoteServerInfo
import com.codex.remote.domain.RemoteSkill
import com.codex.remote.domain.RemoteThread
import com.codex.remote.domain.RemoteThreadTokenUsage
import com.codex.remote.domain.ReviewTargetKind
import com.codex.remote.domain.SavedConnection
import com.codex.remote.domain.ThreadGoal
import com.codex.remote.domain.ThreadGoalStatus
import com.codex.remote.domain.TimelineItem
import com.codex.remote.domain.TimelineKind
import com.codex.remote.ui.screens.WorkspaceScreen
import com.codex.remote.ui.screens.SettingsScreen
import com.codex.remote.ui.screens.readComposerImageAttachment
import com.codex.remote.ui.theme.CodexRemoteTheme
import com.codex.remote.i18n.AppLanguage
import com.codex.remote.i18n.ProvideAppLanguage
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class WorkspaceDeviceTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun wideLayoutKeepsTheThreadListBesideTheConversation() {
        show(mutableStateOf(baseState()))
        val rootWidth = composeRule.onRoot().fetchSemanticsNode().size.width
        assumeTrue(rootWidth >= with(composeRule.density) { 600.dp.toPx() })

        composeRule.onNodeWithText("Codex").assertIsDisplayed()
        composeRule.onNodeWithText("新任务").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription("打开会话").assertCountEquals(0)

        val sidebar = composeRule.onNodeWithText("新任务").fetchSemanticsNode().boundsInRoot
        val composer = composeRule.onNodeWithTag(COMPOSER_INPUT).fetchSemanticsNode().boundsInRoot
        assertTrue(sidebar.right < composer.left)
    }

    @Test
    fun captureReadmeWorkspaceScreens() {
        show(mutableStateOf(readmeState()))

        captureScreenshot("04-workspace-chat.png")
        composeRule.onNodeWithContentDescription("打开会话").performClick()
        captureScreenshot("05-workspace-drawer.png")
    }

    @Test
    fun recentThreadRowsUseCompactLeadingInset() {
        show(mutableStateOf(readmeState()))
        if (composeRule.onAllNodesWithContentDescription("打开会话").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithContentDescription("打开会话").performClick()
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("修复登录模块并发问题").fetchSemanticsNodes().isNotEmpty()
        }

        val sectionLeft = composeRule.onNodeWithText("最近").fetchSemanticsNode().boundsInRoot.left
        val rowTitleLeft = composeRule.onNodeWithTag("sidebar-thread-title-readme-login", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.left
        val maxInset = with(composeRule.density) { 20.dp.toPx() }
        assertTrue(
            "Recent thread row starts ${rowTitleLeft - sectionLeft}px right of its section label",
            rowTitleLeft - sectionLeft <= maxInset,
        )
    }

    @Test
    fun localizedWorkspaceRendersInEnglish() {
        show(mutableStateOf(readmeState()), language = AppLanguage.ENGLISH)

        composeRule.onNodeWithText("Codex").assertExists()
        captureScreenshot("localized-workspace-en.png")
    }

    @Test
    fun localizedWorkspaceDoesNotLeaveChineseUiLabels() {
        show(mutableStateOf(baseState()), language = AppLanguage.ENGLISH)

        val chineseText = collectSemanticsText(composeRule.onRoot().fetchSemanticsNode())
            .filter { text -> text.any { it in '\u3400'..'\u9fff' } }
        assertTrue("Untranslated UI text: $chineseText", chineseText.isEmpty())
    }

    @Test
    fun captureReadmeSettingsScreen() {
        val state = readmeState().copy(
            todayTokenUsage = DailyTokenUsage(
                date = "2026-12-04",
                inputTokens = 18_420,
                outputTokens = 2_360,
                totalTokens = 20_780,
            ),
        )
        composeRule.setContent {
            CodexRemoteTheme(themeMode = com.codex.remote.domain.AppThemeMode.LIGHT) {
                SettingsScreen(
                    state = state,
                    onBack = {},
                    onOpenConnections = {},
                    onOpenRootPicker = {},
                    onNavigateRootPicker = {},
                    onChooseRoot = {},
                    onCloseRootPicker = {},
                    onOpenRemoteSettings = {},
                    onSaveFontSettings = {},
                    onSetThemeMode = {},
                    onSetDataSaverMode = {},
                    onSetSshKeepAliveSeconds = {},
                    onSetNotificationsEnabled = {},
                    onSaveCustomDataSaverSettings = {},
                    onSetPermissionMode = {},
                )
            }
        }

        captureScreenshot("06-settings.png")
    }

    @Test
    fun terminalOpensFromTheWorkspaceHeader() {
        show(mutableStateOf(baseState()))

        composeRule.onAllNodesWithContentDescription("打开终端").assertCountEquals(0)
        composeRule.onNodeWithTag("thread-header-actions").performClick()
        composeRule.onNodeWithText("终端").performClick()
        composeRule.onNodeWithText("终端").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("启动终端").assertIsDisplayed()
    }

    @Test
    fun mcpBrowserShowsToolAndResourceInventory() {
        show(
            mutableStateOf(
                baseState().copy(
                    mcpServers = listOf(
                        RemoteMcpServerStatus(
                            name = "demo-mcp",
                            authStatus = "loggedIn",
                            toolCount = 1,
                            resourceCount = 1,
                            tools = listOf(
                                RemoteMcpTool("search", "Search", "Search the server", "{}"),
                            ),
                            resources = listOf(
                                RemoteMcpResource("readme", "Readme", "ui://readme", "text/html", null),
                            ),
                        ),
                    ),
                ),
            ),
        )

        composeRule.onAllNodesWithContentDescription("打开 MCP").assertCountEquals(0)
        composeRule.onNodeWithTag("thread-header-actions").performClick()
        composeRule.onNodeWithText("MCP").performClick()
        composeRule.onNodeWithText("MCP").assertIsDisplayed()
        composeRule.onAllNodesWithText("demo-mcp")[0].assertIsDisplayed()
        composeRule.onNodeWithText("Search").assertIsDisplayed()
        composeRule.onNodeWithText("Readme").assertIsDisplayed()
    }

    @Test
    fun skillsAndPluginManagerShowsInstalledAndMarketplaceEntries() {
        show(
            mutableStateOf(
                baseState().copy(
                    skills = listOf(
                        RemoteSkill("review", "Review", "Review changed files", "/skills/review", true, emptySet()),
                    ),
                    plugins = listOf(
                        RemotePlugin(
                            "linear@market",
                            "linear",
                            "Linear",
                            "Installed plugin",
                            "market",
                            "plugin://linear@market",
                            true,
                        ),
                    ),
                    marketplacePlugins = listOf(
                        RemotePlugin(
                            "other@market",
                            "other",
                            "Other Plugin",
                            "Marketplace plugin",
                            "market",
                            "plugin://other@market",
                            false,
                            installed = false,
                        ),
                    ),
                ),
            ),
        )

        composeRule.onAllNodesWithContentDescription("打开 Skills 与插件").assertCountEquals(0)
        composeRule.onNodeWithTag("thread-header-actions").performClick()
        composeRule.onNodeWithText("Skills 与插件").performClick()
        composeRule.onNodeWithText("Skills 与插件").assertIsDisplayed()
        composeRule.onNodeWithText("Review").assertIsDisplayed()
        composeRule.onNodeWithText("插件").performClick()
        composeRule.onNodeWithText("Linear").assertExists()
        composeRule.onNodeWithText("Other Plugin").assertExists()
    }

    @Test
    fun composerMatchesDesktopLayoutAndPlanIsCommandDriven() {
        val state = mutableStateOf(baseState())
        val callbacks = WorkspaceCallbacks()
        show(state, callbacks)

        composeRule.onAllNodesWithText("Default", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Plan", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("5.6-sol · 极高 · Fast").assertExists()
        composeRule.onNodeWithTag(COMPOSER_CONTEXT).assertContentDescriptionEquals("上下文已使用 64%")

        val add = composeRule.onNodeWithTag(COMPOSER_ADD).fetchSemanticsNode().boundsInRoot
        val permissions = composeRule.onNodeWithTag(COMPOSER_PERMISSIONS).fetchSemanticsNode().boundsInRoot
        val context = composeRule.onNodeWithTag(COMPOSER_CONTEXT).fetchSemanticsNode().boundsInRoot
        val model = composeRule.onNodeWithTag(COMPOSER_MODEL).fetchSemanticsNode().boundsInRoot
        val send = composeRule.onNodeWithTag(COMPOSER_SEND).fetchSemanticsNode().boundsInRoot
        assertTrue(add.center.x < permissions.center.x)
        assertTrue(permissions.center.x < context.center.x)
        assertTrue(context.center.x < model.center.x)
        assertTrue(model.center.x < send.center.x)

        composeRule.onNodeWithTag(COMPOSER_PERMISSIONS).performClick()
        composeRule.onNodeWithText("替我审批").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(PermissionMode.AUTO_REVIEW, callbacks.permissionMode) }

        composeRule.onNodeWithTag(COMPOSER_INPUT).performTextInput("/plan")
        composeRule.onNodeWithTag(COMPOSER_SEND).performClick()
        composeRule.runOnIdle { assertEquals("plan", callbacks.collaborationMode) }
        composeRule.onAllNodesWithText("Default", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Plan mode", substring = true).assertCountEquals(0)
    }

    @Test
    fun runningProcessBlocksStayCollapsedUntilTheUserExpandsThem() {
        val runningTimeline = listOf(
            TimelineItem("reasoning", TimelineKind.REASONING, title = "Reasoning", body = "private reasoning", status = "inProgress"),
            TimelineItem("cmd-1", TimelineKind.COMMAND, title = "pwd", body = "/workspace/demo", status = "running"),
            TimelineItem("cmd-2", TimelineKind.COMMAND, title = "git status", body = "clean", status = "running"),
            TimelineItem("tool", TimelineKind.TOOL, title = "Remote tool", body = "tool details", status = "started"),
            TimelineItem(
                "files",
                TimelineKind.FILE_CHANGE,
                status = "inProgress",
                fileChanges = listOf(
                    FileChangeSummary(
                        "app/src/Main.kt",
                        "update",
                        "--- a/app/src/Main.kt\n+++ b/app/src/Main.kt\n-old\n+val ready = true",
                    ),
                ),
            ),
        )
        val state = mutableStateOf(
            baseState(timeline = runningTimeline, isTurnRunning = true)
                .copy(showThinkingProcess = true),
        )
        show(state)

        composeRule.onAllNodesWithTag("timeline-tool-body-reasoning").assertCountEquals(0)
        scrollTo("timeline-tool-reasoning")
        composeRule.onNodeWithTag("timeline-tool-reasoning").performClick()
        scrollTo("timeline-tool-body-reasoning")
        composeRule.onNodeWithText("private reasoning").assertIsDisplayed()

        composeRule.onAllNodesWithTag("timeline-tool-body-command-group:cmd-1").assertCountEquals(0)
        scrollTo("timeline-tool-command-group:cmd-1")
        composeRule.onNodeWithTag("timeline-tool-command-group:cmd-1").performClick()
        scrollTo("timeline-tool-body-command-group:cmd-1")
        composeRule.onNodeWithText("运行了多个命令").assertExists()
        composeRule.onNodeWithText("/workspace/demo", substring = true).assertExists()

        composeRule.onAllNodesWithTag("timeline-tool-body-tool").assertCountEquals(0)
        scrollTo("timeline-tool-tool")
        composeRule.onNodeWithTag("timeline-tool-tool").performClick()
        scrollTo("timeline-tool-body-tool")
        composeRule.onNodeWithText("tool details").assertIsDisplayed()

        scrollTo("file-changes-files")
        composeRule.onNodeWithTag("file-changes-files").performClick()
        composeRule.onNodeWithText("+val ready = true").assertExists()
    }

    @Test
    fun markdownBoldCodeAndLatexRenderAsAndroidSpans() {
        val markdown = """## Rendered heading

**bold-rendered** and inline ${'$'}x^2${'$'}.

```kotlin
val answer = 42
```
""".trimIndent()
        show(mutableStateOf(baseState(timeline = listOf(TimelineItem("markdown", TimelineKind.AGENT, body = markdown)))))
        composeRule.onNodeWithTag("timeline-agent-markdown").assertExists()

        lateinit var rendered: Spanned
        composeRule.runOnIdle {
            val textView = composeRule.activity.window.decorView.descendantTextViews()
                .firstOrNull { it.text.toString().contains("bold-rendered") }
            assertNotNull(textView)
            rendered = textView!!.text as Spanned
        }
        val plainText = rendered.toString()
        val spans = rendered.getSpans(0, rendered.length, Any::class.java)
        assertFalse(plainText.contains("**"))
        assertFalse(plainText.contains("```"))
        assertTrue(plainText.contains("val answer = 42"))
        assertTrue(spans.any { span ->
            (span is StyleSpan && span.style and Typeface.BOLD != 0) ||
                span.javaClass.name.contains("StrongEmphasis", ignoreCase = true)
        })
        assertTrue(spans.any { span ->
            span.javaClass.name.contains("latex", ignoreCase = true) ||
                span.javaClass.name.contains("drawable", ignoreCase = true)
        })
    }

    @Test
    fun bottomButtonReachesSentinelAfterLongAgentResponse() {
        val longAnswer = (1..80).joinToString("\n\n") { "Rendered answer paragraph $it" }
        val timeline = buildList {
            repeat(20) { index -> add(TimelineItem("user-$index", TimelineKind.USER, body = "Question $index")) }
            add(TimelineItem("last-answer", TimelineKind.AGENT, body = longAnswer))
        }
        show(mutableStateOf(baseState(timeline = timeline)))

        composeRule.onNodeWithTag(CONVERSATION_BOTTOM).assertIsDisplayed()
        composeRule.onNodeWithTag(CONVERSATION_LIST).performTouchInput { swipeDown() }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag(CONVERSATION_BOTTOM_BUTTON).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(CONVERSATION_BOTTOM_BUTTON).assertIsDisplayed().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag(CONVERSATION_BOTTOM_BUTTON).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag(CONVERSATION_BOTTOM).assertIsDisplayed()
    }

    @Test
    fun loadingFiveOlderTurnsKeepsTheVisibleMessageAnchored() {
        val current = (0 until 10).flatMap { index ->
            listOf(
                TimelineItem("new-user-$index", TimelineKind.USER, body = "Current question $index"),
                TimelineItem("new-agent-$index", TimelineKind.AGENT, body = "Current answer $index"),
            )
        }
        val older = (0 until 5).flatMap { index ->
            listOf(
                TimelineItem("old-user-$index", TimelineKind.USER, body = "Older question $index"),
                TimelineItem("old-agent-$index", TimelineKind.AGENT, body = "Older answer $index"),
            )
        }
        val state = mutableStateOf(baseState(timeline = current).copy(hasOlderHistory = true, olderHistoryCursor = "page-2"))
        val callbacks = WorkspaceCallbacks()
        callbacks.onLoadOlder = {
            callbacks.olderLoads++
            state.value = state.value.copy(isOlderHistoryLoading = true)
        }
        show(state, callbacks)

        repeat(12) {
            if (callbacks.olderLoads > 0) return@repeat
            composeRule.onNodeWithTag(CONVERSATION_LIST).performTouchInput { swipeDown() }
            composeRule.waitForIdle()
        }
        assertEquals(1, callbacks.olderLoads)
        val before = composeRule.onNodeWithTag("timeline-item-new-agent-0").fetchSemanticsNode().boundsInRoot.top
        composeRule.runOnIdle {
            state.value = state.value.copy(
                timeline = older + current,
                isOlderHistoryLoading = false,
                hasOlderHistory = false,
                olderHistoryCursor = null,
            )
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("timeline-item-new-agent-0").fetchSemanticsNodes().isNotEmpty()
        }
        val after = composeRule.onNodeWithTag("timeline-item-new-agent-0").fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "History anchor moved from $before to $after (${abs(after - before)} px)",
            abs(after - before) <= 4f,
        )
        composeRule.onNodeWithTag(CONVERSATION_LIST).performScrollToNode(hasTestTag("timeline-item-old-user-0"))
        composeRule.onNodeWithText("Older question 0").assertIsDisplayed()
    }

    @Test
    fun switchingThreadsClearsDraftAndNeverShowsTheOtherTimeline() {
        val threadA = thread("thread-a", "Thread A")
        val threadB = thread("thread-b", "Thread B")
        val state = mutableStateOf(
            baseState(
                timeline = listOf(TimelineItem("a-message", TimelineKind.USER, body = "thread-a-body")),
                threads = listOf(threadA, threadB),
            ),
        )
        show(state)
        composeRule.onNodeWithTag(COMPOSER_INPUT).performTextInput("draft-a")
        composeRule.onNodeWithTag(COMPOSER_ADD).performClick()
        composeRule.onNodeWithText("目标").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag(COMPOSER_GOAL_MARKER).assertExists()

        composeRule.runOnIdle {
            state.value = state.value.copy(
                selectedThreadId = "thread-b",
                timeline = (0 until 30).map { index ->
                    TimelineItem("b-message-$index", TimelineKind.USER, body = "thread-b-body-$index")
                },
            )
        }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag(CONVERSATION_BOTTOM).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("thread-b-body-29").assertExists()
        composeRule.onNodeWithText("thread-a-body").assertDoesNotExist()
        composeRule.onAllNodesWithTag(CONVERSATION_BOTTOM_BUTTON).assertCountEquals(0)
        composeRule.onAllNodesWithTag(COMPOSER_GOAL_MARKER).assertCountEquals(0)
        assertFalse(composerText().contains("draft-a"))
        composeRule.runOnIdle {
            assertTrue(state.value.acceptsThreadEvent("thread-b"))
            assertFalse(state.value.acceptsThreadEvent("thread-a"))
            assertFalse(state.value.acceptsThreadEvent(null))
        }
    }

    @Test
    fun addMenuUsesDismissibleGoalMarkerAndStillProvidesPlanSkillsAndPlugins() {
        val state = mutableStateOf(
            baseState().copy(
                skills = listOf(RemoteSkill("qa-check", "QA Skill", "Device test skill", "/skills/qa/SKILL.md", true, setOf("/workspace/demo"))),
                plugins = listOf(RemotePlugin("qa@local", "qa-plugin", "QA Plugin", "Device test plugin", "local", "plugin://qa@local", true)),
            ),
        )
        val callbacks = WorkspaceCallbacks()
        show(state, callbacks)

        composeRule.onNodeWithTag(COMPOSER_ADD).performClick()
        composeRule.onNodeWithText("目标").assertIsDisplayed().performClick()
        composeRule.onAllNodesWithText("Unsupported method", substring = true).assertCountEquals(0)
        composeRule.onNodeWithTag(COMPOSER_GOAL_MARKER).assertIsDisplayed().performClick()
        composeRule.onAllNodesWithTag(COMPOSER_GOAL_MARKER).assertCountEquals(0)

        composeRule.onNodeWithTag(COMPOSER_ADD).performClick()
        composeRule.onNodeWithText("目标").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag(COMPOSER_INPUT).performTextInput("ship-device-tests")
        composeRule.onNodeWithTag(COMPOSER_SEND).performClick()
        composeRule.runOnIdle {
            assertEquals(listOf("ship-device-tests" to true), callbacks.sentMessages)
        }
        composeRule.onAllNodesWithTag(COMPOSER_GOAL_MARKER).assertCountEquals(0)

        composeRule.onNodeWithTag(COMPOSER_ADD).performClick()
        composeRule.onNodeWithText("目标").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag(COMPOSER_ADD).performClick()
        composeRule.onNodeWithText("计划模式").assertIsDisplayed().performClick()
        assertEquals("plan", callbacks.collaborationMode)
        composeRule.onAllNodesWithTag(COMPOSER_GOAL_MARKER).assertCountEquals(0)

        composeRule.onNodeWithTag(COMPOSER_ADD).performClick()
        composeRule.onNodeWithText("QA Skill").performScrollTo().performClick()
        assertTrue(composerText().contains("${'$'}qa-check"))
        composeRule.onNodeWithTag(COMPOSER_ADD).performClick()
        composeRule.onNodeWithText("QA Plugin").performScrollTo().performClick()
        assertTrue(composerText().contains("${'$'}qa-plugin"))
    }

    @Test
    fun goalSlashCommandActivatesTheSameMarkerAndOnlyMarksTheNextSend() {
        val state = mutableStateOf(baseState())
        val callbacks = WorkspaceCallbacks()
        show(state, callbacks)

        composeRule.onNodeWithTag(COMPOSER_INPUT).performTextInput("/goal")
        composeRule.onNodeWithTag(COMPOSER_SEND).performClick()
        composeRule.onNodeWithTag(COMPOSER_GOAL_MARKER).assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(callbacks.sentMessages.isEmpty()) }

        composeRule.onNodeWithTag(COMPOSER_INPUT).performTextInput("finish-device-coverage")
        composeRule.onNodeWithTag(COMPOSER_SEND).performClick()
        composeRule.onAllNodesWithTag(COMPOSER_GOAL_MARKER).assertCountEquals(0)
        assertEquals("", composerText())

        composeRule.onNodeWithTag(COMPOSER_INPUT).performTextInput("normal-follow-up")
        composeRule.onNodeWithTag(COMPOSER_SEND).performClick()
        assertEquals("", composerText())
        composeRule.onNodeWithTag(COMPOSER_INPUT).performTextInput("/goal inline-objective")
        composeRule.onNodeWithTag(COMPOSER_SEND).performClick()

        composeRule.runOnIdle {
            assertEquals(
                listOf(
                    "finish-device-coverage" to true,
                    "normal-follow-up" to false,
                    "inline-objective" to true,
                ),
                callbacks.sentMessages,
            )
        }
    }

    @Test
    fun goalMarkerWorksBeforeTheRemoteThreadExists() {
        val state = mutableStateOf(baseState(threads = emptyList()).copy(selectedThreadId = null))
        val callbacks = WorkspaceCallbacks()
        show(state, callbacks)

        composeRule.onNodeWithTag(COMPOSER_ADD).performClick()
        composeRule.onNodeWithText("目标").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag(COMPOSER_GOAL_MARKER).assertIsDisplayed()
        composeRule.onNodeWithTag(COMPOSER_INPUT).performTextInput("create-thread-with-goal")
        composeRule.onNodeWithTag(COMPOSER_SEND).performClick()

        composeRule.runOnIdle {
            assertEquals(listOf("create-thread-with-goal" to true), callbacks.sentMessages)
        }
        composeRule.onAllNodesWithText("请先发送第一条消息", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithTag(COMPOSER_GOAL_MARKER).assertCountEquals(0)
    }

    @Test
    fun goalMessagesAreVisiblyDistinguishedFromNormalMessages() {
        val state = mutableStateOf(
            baseState(
                timeline = listOf(
                    TimelineItem("goal-message", TimelineKind.USER, body = "ship it", isGoal = true),
                    TimelineItem("normal-message", TimelineKind.USER, body = "status update"),
                ),
            ),
        )
        show(state)

        composeRule.onNodeWithTag("timeline-goal-goal-message").assertExists()
        composeRule.onNodeWithText("作为目标发送").assertExists()
        composeRule.onAllNodesWithTag("timeline-goal-normal-message").assertCountEquals(0)
    }

    @Test
    fun completedFileChangesUseStructuredExpandablePresentationAndNoChangesTab() {
        val files = TimelineItem(
            id = "files",
            kind = TimelineKind.FILE_CHANGE,
            status = "completed",
            fileChanges = listOf(
                FileChangeSummary("app/src/Main.kt", "update", "--- a/app/src/Main.kt\n+++ b/app/src/Main.kt\n-old\n+new\n+next"),
                FileChangeSummary("app/src/Status.kt", "add", "--- /dev/null\n+++ b/app/src/Status.kt\n+val ready = true"),
            ),
        )
        show(mutableStateOf(baseState(timeline = listOf(files))))

        composeRule.onNodeWithText("处理过程").performClick()
        composeRule.onNodeWithText("已编辑 2 个文件").assertIsDisplayed()
        composeRule.onNodeWithText("--- a/app/src/Main.kt").assertDoesNotExist()
        composeRule.onNodeWithText("已编辑 2 个文件").performClick()
        composeRule.onNodeWithText("app/src/Main.kt").assertExists()
        composeRule.onNodeWithText("app/src/Status.kt").assertExists()
        composeRule.onNodeWithText("修改").assertExists()
        composeRule.onNodeWithText("新增").assertExists()
        composeRule.onNodeWithText("+2  -1").assertExists()
        composeRule.onAllNodesWithText("Changes").assertCountEquals(0)
        composeRule.onAllNodesWithText("{\"changes\"", substring = true).assertCountEquals(0)
    }

    @Test
    fun failedSubmissionRestoresTextAndFileAttachments() {
        val callbacks = WorkspaceCallbacks()
        val failed = FailedComposerSubmission(
            threadId = "thread-a",
            text = "请重试这条消息",
            mentions = emptyList(),
            images = emptyList(),
            files = listOf(
                ComposerFileAttachment(
                    displayName = "report.pdf",
                    mimeType = "application/pdf",
                    localPath = "/cache/report.pdf",
                    sizeBytes = 1234,
                ),
            ),
            asGoal = false,
        )
        show(
            mutableStateOf(baseState().copy(failedComposerSubmission = failed)),
            callbacks,
        )

        composeRule.onNodeWithTag(COMPOSER_INPUT).assertExists()
        composeRule.onNodeWithText("report.pdf", substring = true).assertExists()
        composeRule.waitUntil(5_000) { callbacks.restoredSubmissions == 1 }
        assertEquals("请重试这条消息", composerText())
    }

    @Test
    fun disconnectedPageOffersReconnectAndConnectionList() {
        val callbacks = WorkspaceCallbacks()
        show(
            mutableStateOf(
                baseState().copy(
                    connectionStatus = ConnectionStatus.ERROR,
                    connectionMessage = "SSH 连接中断",
                ),
            ),
            callbacks,
        )

        composeRule.onNodeWithText("连接失败").assertIsDisplayed()
        composeRule.onNodeWithText("重新连接").performClick()
        composeRule.onNodeWithText("连接列表").performClick()
        composeRule.runOnIdle {
            assertEquals(1, callbacks.reconnects)
            assertEquals(1, callbacks.connectionListOpens)
        }
    }

    @Test
    fun disconnectedStatusAlsoOffersReconnect() {
        val callbacks = WorkspaceCallbacks()
        show(
            mutableStateOf(baseState().copy(connectionStatus = ConnectionStatus.DISCONNECTED)),
            callbacks,
        )

        composeRule.onNodeWithText("已断开").assertIsDisplayed()
        composeRule.onNodeWithText("重新连接").performClick()
        composeRule.runOnIdle { assertEquals(1, callbacks.reconnects) }
    }

    @Test
    fun unsupportedContinuationShowsHostInstructions() {
        show(
            mutableStateOf(
                baseState().copy(
                    remoteServer = RemoteServerInfo(
                        userAgent = "codex-test",
                        codexHome = "/tmp/.codex",
                        platformFamily = "unix",
                        platformOs = "macos",
                        codexVersion = "0.164.0",
                    ),
                    remoteContinuationAvailable = false,
                ),
            ),
        )

        composeRule.onNodeWithContentDescription("了解断线后继续运行").performClick()
        composeRule.onNodeWithText("让任务在断线后继续").assertIsDisplayed()
        composeRule.onNodeWithText("请在我的 Codex 主机上启用常驻", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("复制给主机的话").assertIsDisplayed()
    }

    @Test
    fun changesPageShowsReadOnlyDiffAndReviewActions() {
        show(
            mutableStateOf(
                baseState().copy(
                    changes = RemoteChanges(
                        cwd = "/workspace/demo",
                        branch = "main",
                        files = listOf(
                            RemoteChangedFile(
                                path = "src/Main.kt",
                                status = " M",
                                diff = """
                                    @@ -1 +1 @@
                                    -old
                                    +new
                                """.trimIndent(),
                            ),
                        ),
                    ),
                ),
            ),
        )

        composeRule.onNodeWithTag("thread-header-actions").performClick()
        composeRule.onNodeWithText("查看 Changes").performClick()
        composeRule.onNodeWithText("Changes").assertIsDisplayed()
        composeRule.onNodeWithText("src/Main.kt").performClick()
        composeRule.onNodeWithText("new").assertIsDisplayed()
        composeRule.onNodeWithText("开始审查").assertExists()
    }

    @Test
    fun conversationImagesOpenFullPreview() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(48, 32, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(Color.rgb(20, 120, 220))
        val encoded = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, encoded)
        val dataUrl = "data:image/png;base64," +
            android.util.Base64.encodeToString(encoded.toByteArray(), android.util.Base64.NO_WRAP)
        val remoteFile = File(context.cacheDir, "conversation-preview-test.png")
        remoteFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val state = mutableStateOf(
            baseState(
                timeline = listOf(
                    TimelineItem(
                        id = "user-image-msg",
                        kind = TimelineKind.USER,
                        body = "看图",
                        images = listOf(
                            ComposerImageAttachment(
                                id = "img-1",
                                displayName = "sample.png",
                                mimeType = "image/png",
                                dataUrl = dataUrl,
                            ),
                        ),
                    ),
                    TimelineItem(
                        id = "assistant-image-msg",
                        kind = TimelineKind.AGENT,
                        body = "![remote](/workspace/demo/remote-sample.png)",
                    ),
                ),
            ).copy(
                remoteAssets = mapOf(
                    "/workspace/demo/remote-sample.png" to com.codex.remote.domain.RemoteAssetState(
                        asset = com.codex.remote.domain.RemoteAsset(
                            remotePath = "/workspace/demo/remote-sample.png",
                            localPath = remoteFile.absolutePath,
                            displayName = "remote-sample.png",
                            mimeType = "image/png",
                        ),
                    ),
                ),
            ),
        )
        show(state)

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("timeline-image-img-1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("timeline-image-img-1").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("image-preview-image").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("image-preview").assertIsDisplayed()
        composeRule.onNodeWithTag("image-preview-close").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("image-preview").fetchSemanticsNodes().isEmpty()
        }

        scrollTo("remote-image-/workspace/demo/remote-sample.png")
        composeRule.onNodeWithTag("remote-image-/workspace/demo/remote-sample.png").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("image-preview-image").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("image-preview").assertIsDisplayed()
        composeRule.onNodeWithTag("image-preview-close").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("image-preview").fetchSemanticsNodes().isEmpty()
        }
    }

    private fun scrollTo(tag: String) {
        composeRule.onNodeWithTag(CONVERSATION_LIST).performScrollToNode(hasTestTag(tag))
        composeRule.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun composerText(): String = composeRule.onNodeWithTag(COMPOSER_INPUT)
        .fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun show(
        state: MutableState<AppUiState>,
        callbacks: WorkspaceCallbacks = WorkspaceCallbacks(),
        language: AppLanguage = AppLanguage.ZH_HANS,
    ) {
        composeRule.setContent {
            CodexRemoteTheme(themeMode = com.codex.remote.domain.AppThemeMode.LIGHT) {
                ProvideAppLanguage(language) {
                    WorkspaceScreen(
                    state = state.value,
                    onOpenConnections = { callbacks.connectionListOpens++ },
                    onReconnect = { callbacks.reconnects++ },
                    onNewThread = {},
                    onSelectThread = {},
                    onLoadOlderHistory = callbacks.onLoadOlder,
                    onRenameThread = { _, _ -> },
                    onArchiveThread = {},
                    onLoadArchivedThreads = {},
                    onUnarchiveThread = {},
                    onDeleteArchivedThread = {},
                    onSetThreadPinned = { _, _ -> },
                    onSend = callbacks.onSend,
                    onComposerSubmissionRestored = { callbacks.restoredSubmissions++ },
                    onStop = {},
                    onCompactThread = {},
                    onForkThread = {},
                    onStartReview = { _, _ -> },
                    onRunInit = {},
                    onLoadMcpStatus = {},
                    onReloadMcpServers = {},
                    onStartMcpLogin = {},
                    onMcpAuthorizationHandled = {},
                    onSubmitFeedback = { _, _ -> },
                    onSetGoal = callbacks.onSetGoal,
                    onSetGoalStatus = {},
                    onClearGoal = {},
                    onShowStatus = {},
                    onSetModel = {},
                    onSetReasoningEffort = {},
                    onSetServiceTier = {},
                    onSetCollaborationMode = { callbacks.collaborationMode = it },
                    onSetPermissionProfile = {},
                    onSetPermissionMode = { callbacks.permissionMode = it },
                    onLoadRemoteDirectory = {},
                    onClearRemoteDirectory = {},
                    onOpenProjectPicker = {},
                    onNavigateProjectPicker = {},
                    onChooseProjectDirectory = {},
                    onCreateProjectFolder = {},
                    onClearProjectFolderCreateError = {},
                    onLeaveProject = {},
                    onCloseProjectPicker = {},
                    onSwitchConnection = {},
                    onStartLogin = {},
                    onCancelLogin = {},
                    onOpenSettings = {},
                    onApproval = { _, _ -> },
                    onTrustHostKey = {},
                    onRejectHostKey = {},
                    onDismissNotice = {},
                        onFetchRemoteAsset = { _, _ -> },
                    )
                }
            }
        }
    }

    @Test
    fun composerImageAttachmentIsCompressedBeforeUpload() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File(context.cacheDir, "composer-image-compression-test.jpg")
        val bitmap = Bitmap.createBitmap(4_000, 3_000, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawColor(Color.rgb(20, 90, 180))
            drawCircle(2_000f, 1_500f, 1_200f, android.graphics.Paint().apply {
                color = Color.rgb(240, 120, 40)
            })
        }
        try {
            source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it) }
            bitmap.recycle()

            val attachment = readComposerImageAttachment(
                context = context,
                uri = Uri.fromFile(source),
                dataSaver = true,
            )

            assertTrue(attachment.dataUrl.startsWith("data:image/"))
            assertTrue(attachment.sizeBytes in 1 until source.length().toInt())
        } finally {
            source.delete()
        }
    }

    private fun captureScreenshot(name: String) {
        composeRule.waitForIdle()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.getExternalFilesDir(null), "readme-screenshots").apply {
            mkdirs()
        }
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(400)
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
            ?: composeRule.onRoot().captureToImage().asAndroidBitmap()
        try {
            File(directory, name).outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        } finally {
            bitmap.recycle()
        }
    }
}

@RunWith(AndroidJUnit4::class)
class RemoteStateDeviceTest {
    @Test
    fun goalAndPlanParamsMatchTheOfficialAppServerProtocol() {
        val goalParams = CodexRpcClient.threadGoalSetParams(
            threadId = "thread-a",
            objective = "ship",
            status = ThreadGoalStatus.ACTIVE,
        )
        assertEquals("thread-a", goalParams["threadId"]?.jsonPrimitive?.content)
        assertEquals("ship", goalParams["objective"]?.jsonPrimitive?.content)
        assertEquals("active", goalParams["status"]?.jsonPrimitive?.content)

        val turnParams = CodexRpcClient.turnStartParams(
            threadId = "thread-a",
            text = "plan request",
            cwd = "/workspace/demo",
            model = "gpt-5.6-sol",
            reasoningEffort = "ultra",
            serviceTier = "fast",
            approvalPolicy = "on-request",
            collaborationMode = RemoteCollaborationMode("Plan", "plan", "gpt-5.6-sol", "ultra"),
            mentions = emptyList(),
        )
        assertEquals("plan", turnParams["collaborationMode"]?.jsonObject?.get("mode")?.jsonPrimitive?.content)
        assertEquals("gpt-5.6-sol", turnParams["model"]?.jsonPrimitive?.content)
        assertEquals("ultra", turnParams["effort"]?.jsonPrimitive?.content)
        assertEquals("fast", turnParams["serviceTier"]?.jsonPrimitive?.content)
    }

    @Test
    fun lastUsedServerPersistsAndIsSelectedForAutomaticRestore() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = ConnectionStore(context)
        val suffix = UUID.randomUUID().toString()
        val first = store.save(
            com.codex.remote.domain.ConnectionDraft(
                name = "device-first-$suffix",
                host = "127.0.0.1",
                port = "22",
                username = "tester",
                password = "secret",
            ),
        )
        val second = store.save(
            com.codex.remote.domain.ConnectionDraft(
                name = "device-second-$suffix",
                host = "127.0.0.2",
                port = "22",
                username = "tester",
                password = "secret",
            ),
        )
        try {
            store.recordUsed(first.id)
            val persisted = withTimeout(5_000) {
                store.connections.first { connections ->
                    connections.any { it.id == first.id && it.lastUsedAt > 0 } &&
                        connections.any { it.id == second.id }
                }
            }
            assertEquals(first.id, persisted.lastUsedConnectionOrNull()?.id)
        } finally {
            store.delete(first.id)
            store.delete(second.id)
        }
    }

    @Test
    fun onboardingAndCustomDataSaverSettingsPersist() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = ConnectionStore(context)
        val originalCompleted = withTimeout(5_000) { store.onboardingCompleted.first() }
        val originalCustom = withTimeout(5_000) { store.customDataSaverSettings.first() }
        val custom = CustomDataSaverSettings(
            threadPageSize = 30,
            historyTurns = 3,
            metadataCacheDays = 1,
        )
        try {
            store.saveOnboardingCompleted(true)
            store.saveCustomDataSaverSettings(custom)

            assertTrue(withTimeout(5_000) { store.onboardingCompleted.first() })
            assertEquals(custom, withTimeout(5_000) { store.customDataSaverSettings.first() })
        } finally {
            store.saveOnboardingCompleted(originalCompleted)
            store.saveCustomDataSaverSettings(originalCustom)
        }
    }
}

private class WorkspaceCallbacks {
    var collaborationMode: String? = null
    var permissionMode: PermissionMode? = null
    val sentMessages = mutableListOf<Pair<String, Boolean>>()
    var olderLoads: Int = 0
    var reconnects: Int = 0
    var connectionListOpens: Int = 0
    var restoredSubmissions: Int = 0
    var onLoadOlder: () -> Unit = {}
    var onSetGoal: (String) -> Unit = {}
    var onSend: (String, List<ComposerMention>, List<ComposerImageAttachment>, List<ComposerFileAttachment>, Boolean) -> Unit =
        { text, _, _, _, asGoal -> sentMessages += text.trim() to asGoal }
}

private fun baseState(
    timeline: List<TimelineItem> = emptyList(),
    isTurnRunning: Boolean = false,
    threads: List<RemoteThread> = listOf(thread("thread-a", "Thread A")),
): AppUiState {
    val connection = SavedConnection(
        id = "connection",
        name = "QA Host",
        host = "10.0.2.2",
        username = "tester",
        authType = AuthType.PASSWORD,
        encryptedPassword = "encrypted",
        lastUsedAt = 1,
    )
    val project = RemoteProject(
        id = "/workspace/demo",
        name = "demo",
        path = "/workspace/demo",
        threads = threads,
        updatedAt = 1,
    )
    val model = RemoteModel(
        id = "gpt-5.6-sol",
        displayName = "GPT-5.6-Sol",
        description = "Device test model",
        isDefault = true,
        supportedReasoningEfforts = listOf(ReasoningEffortOption("ultra", "Maximum")),
        defaultReasoningEffort = "ultra",
        inputModalities = setOf("text", "image"),
        serviceTiers = listOf(RemoteServiceTier("fast", "Fast", "Priority processing")),
        defaultServiceTier = "fast",
    )
    return AppUiState(
        savedConnections = listOf(connection),
        activeConnection = connection,
        connectionStatus = com.codex.remote.domain.ConnectionStatus.CONNECTED,
        threads = threads,
        projects = listOf(project),
        selectedProjectPath = project.path,
        selectedThreadId = threads.firstOrNull()?.id,
        timeline = timeline,
        models = listOf(model),
        selectedModel = model.id,
        selectedReasoningEffort = "ultra",
        selectedServiceTier = "fast",
        collaborationModes = listOf(
            RemoteCollaborationMode("Default", "default"),
            RemoteCollaborationMode("Plan", "plan", model.id, "ultra"),
        ),
        selectedCollaborationMode = "default",
        selectedPermissionProfile = ":workspace",
        approvalPolicy = "on-request",
        approvalsReviewer = "user",
        remoteAccount = RemoteAccount("chatgpt", "qa@example.invalid", "plus", false),
        threadTokenUsage = RemoteThreadTokenUsage(128_000, 120_000, 8_000, 200_000),
        isTurnRunning = isTurnRunning,
        activeTurnId = if (isTurnRunning) "turn-a" else null,
        isRestoringLastConnection = false,
    )
}

private fun readmeState(): AppUiState {
    val connection = baseState().activeConnection!!.copy(
        name = "工作室 Mac",
        host = "192.168.1.20",
        username = "demo",
    )
    val threads = listOf(
        thread("readme-login", "修复登录模块并发问题").copy(updatedAt = 1_796_384_400L),
        thread("readme-readme", "整理 GitHub README").copy(updatedAt = 1_796_384_100L),
        thread("readme-token", "增加每日 Token 统计").copy(updatedAt = 1_796_383_800L),
        thread("readme-mcp", "MCP 工具列表优化").copy(updatedAt = 1_796_383_200L),
    )
    val timeline = listOf(
        TimelineItem(
            id = "readme-user",
            kind = TimelineKind.USER,
            body = "检查登录模块的并发问题，并给出最小修复方案。",
        ),
        TimelineItem(
            id = "readme-reasoning",
            kind = TimelineKind.REASONING,
            title = "分析会话竞争",
            body = "定位刷新会话与写入认证状态之间的竞态。",
        ),
        TimelineItem(
            id = "readme-command",
            kind = TimelineKind.COMMAND,
            title = "读取认证与会话代码",
            body = "sed -n '1,220p' app/src/auth/SessionRepository.kt",
            status = "completed",
        ),
        TimelineItem(
            id = "readme-agent",
            kind = TimelineKind.AGENT,
            body = """
                ## 检查结果

                - 会话刷新和认证状态写入缺少统一的串行化边界。
                - 建议用一个 `Mutex` 包住刷新与写入流程，避免旧结果覆盖新状态。
                - 已补充回归测试，覆盖重复刷新和快速切换账号的场景。
            """.trimIndent(),
        ),
    )
    return baseState(timeline = timeline, threads = threads).copy(
        activeConnection = connection,
        savedConnections = listOf(connection),
        selectedThreadId = "readme-login",
        remoteAccount = RemoteAccount("chatgpt", "demo@example.com", "plus", false),
        remoteServer = RemoteServerInfo(
            userAgent = "codex_cli_rs/0.164.0",
            codexHome = "/Users/demo/.codex",
            platformFamily = "unix",
            platformOs = "macos",
            codexVersion = "0.164.0",
        ),
    )
}

private fun thread(id: String, title: String) = RemoteThread(
    id = id,
    title = title,
    cwd = "/workspace/demo",
    updatedAt = 1,
    status = "idle",
)

private fun goal(objective: String) = ThreadGoal(
    threadId = "thread-a",
    objective = objective,
    status = ThreadGoalStatus.ACTIVE,
    tokenBudget = null,
    tokensUsed = 0,
    timeUsedSeconds = 0,
    createdAt = 1,
    updatedAt = 1,
)

private fun View.descendantTextViews(): List<TextView> = buildList {
    if (this@descendantTextViews is TextView) add(this@descendantTextViews)
    if (this@descendantTextViews is ViewGroup) {
        repeat(childCount) { childIndex -> addAll(getChildAt(childIndex).descendantTextViews()) }
    }
}

internal fun collectSemanticsText(node: SemanticsNode): List<String> = buildList {
    node.config.getOrNull(SemanticsProperties.Text)
        ?.forEach { add(it.text) }
    node.children.forEach { addAll(collectSemanticsText(it)) }
}

private const val CONVERSATION_LIST = "conversation-list"
private const val CONVERSATION_BOTTOM = "conversation-bottom"
private const val CONVERSATION_BOTTOM_BUTTON = "conversation-bottom-button"
private const val COMPOSER_INPUT = "composer-input"
private const val COMPOSER_ADD = "composer-add"
private const val COMPOSER_PERMISSIONS = "composer-permissions"
private const val COMPOSER_CONTEXT = "composer-context"
private const val COMPOSER_MODEL = "composer-model"
private const val COMPOSER_SEND = "composer-send"
private const val COMPOSER_GOAL_MARKER = "composer-goal-marker"
