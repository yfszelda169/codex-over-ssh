package com.codex.remote.ui.screens

import com.codex.remote.remoteAssetCacheName
import com.codex.remote.projectFolderNameError
import com.codex.remote.appendTerminalOutput
import com.codex.remote.domain.PermissionMode
import com.codex.remote.domain.AppFontSettings
import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.DataSaverMode
import com.codex.remote.domain.RemotePermissionProfile
import com.codex.remote.domain.RemoteThread
import com.codex.remote.domain.TimelineItem
import com.codex.remote.domain.TimelineKind
import com.codex.remote.domain.allowsFullAccessPermission
import com.codex.remote.domain.withoutArchivedThreads
import com.codex.remote.domain.isDataSaverActive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceBehaviorTest {
    @Test
    fun remotePathNavigationSupportsPosixAndWindowsHosts() {
        assertEquals("/srv/app/src", appendRemotePath("/srv/app/", "src"))
        assertEquals("C:\\work\\app\\src", appendRemotePath("C:\\work\\app\\", "src"))
        assertEquals("/srv/app", remoteParentPath("/srv/app/src"))
        assertEquals("C:\\work\\app", remoteParentPath("C:\\work\\app\\src"))
        assertNull(remoteParentPath("/"))
        assertNull(remoteParentPath("C:\\"))
    }

    @Test
    fun selectedRemotePathsBecomeReadableComposerReferences() {
        assertEquals("@src/Main.kt", remotePathComposerToken("/srv/app", "/srv/app/src/Main.kt"))
        assertEquals("@\"docs/release notes.md\"", remotePathComposerToken("C:\\work\\app", "C:\\work\\app\\docs\\release notes.md"))
    }

    @Test
    fun goalSlashCommandExtractsOnlyARealGoalPrefix() {
        assertEquals("Ship release", extractGoalSlashObjective("/goal Ship release"))
        assertEquals("Ship release", extractGoalSlashObjective("  /GOAL   Ship release  "))
        assertEquals("", extractGoalSlashObjective("/goal"))
        assertNull(extractGoalSlashObjective("/goalkeeper is not a command"))
        assertNull(extractGoalSlashObjective("explain /goal"))
    }

    @Test
    fun historicalPlanWithoutStatusIsReadyForImplementation() {
        val plan = TimelineItem(
            id = "plan-1",
            kind = TimelineKind.PLAN,
            body = "1. Change the parser\n2. Add a test",
        )

        assertTrue(plan.isCompletedPlanForImplementation())
    }

    @Test
    fun runningOrEmptyPlanIsNotReadyForImplementation() {
        val running = TimelineItem(
            id = "plan-2",
            kind = TimelineKind.PLAN,
            body = "Still planning",
            status = "inProgress",
        )
        val empty = TimelineItem(
            id = "plan-3",
            kind = TimelineKind.PLAN,
            body = "",
            status = "completed",
        )

        assertFalse(running.isCompletedPlanForImplementation())
        assertFalse(empty.isCompletedPlanForImplementation())
    }

    @Test
    fun reasoningOnlyAutoExpandsWhileItIsRunning() {
        assertTrue("inProgress".isTimelineItemRunning())
        assertTrue("running".isTimelineItemRunning())
        assertFalse("completed".isTimelineItemRunning())
        assertFalse("failed".isTimelineItemRunning())
    }

    @Test
    fun failedComposerDraftStaysInItsOriginalThreadContext() {
        assertTrue(shouldRestoreFailedSubmission(null, null))
        assertTrue(shouldRestoreFailedSubmission("thread-a", "thread-a"))
        assertFalse(shouldRestoreFailedSubmission(null, "thread-a"))
        assertFalse(shouldRestoreFailedSubmission("thread-a", null))
        assertFalse(shouldRestoreFailedSubmission("thread-a", "thread-b"))
    }

    @Test
    fun markdownLatexNormalizationLeavesCodeUntouched() {
        val markdown = """Inline ${'$'}x^2 + y^2${'$'}.
`val raw = "${'$'}notMath${'$'}"`
```kotlin
val block = "${'$'}stillRaw${'$'}"
```
""".trimIndent()

        assertEquals(
            """Inline ${'$'}${'$'}x^2 + y^2${'$'}${'$'}.
`val raw = "${'$'}notMath${'$'}"`
```kotlin
val block = "${'$'}stillRaw${'$'}"
```
""".trimIndent(),
            normalizeLatexMarkdown(markdown),
        )
    }

    @Test
    fun permissionModesDistinguishAutoReviewAndRemoteProfiles() {
        assertEquals(PermissionMode.ASK, permissionModeFor(":workspace", "on-request", "user"))
        assertEquals(PermissionMode.AUTO_REVIEW, permissionModeFor(":workspace", "on-request", "auto_review"))
        assertEquals(PermissionMode.FULL_ACCESS, permissionModeFor(":danger-full-access", "never", "user"))
        assertEquals(PermissionMode.READ_ONLY, permissionModeFor(":read-only", "on-request", "user"))
        assertNull(permissionModeFor("team-policy", "on-request", "user"))
    }

    @Test
    fun fullAccessVisibilityFollowsRemotePermissionProfile() {
        assertTrue(emptyList<RemotePermissionProfile>().allowsFullAccessPermission())
        assertTrue(
            listOf(RemotePermissionProfile(":danger-full-access", "", allowed = true))
                .allowsFullAccessPermission(),
        )
        assertFalse(
            listOf(RemotePermissionProfile(":danger-full-access", "", allowed = false))
                .allowsFullAccessPermission(),
        )
    }

    @Test
    fun fontSettingsClampToSupportedRange() {
        val normalized = AppFontSettings(
            interfaceScale = 0.1f,
            threadListScale = 2f,
            conversationScale = 1.23f,
            composerScale = 0.9f,
        ).normalized()

        assertEquals(AppFontSettings.MIN_SCALE, normalized.interfaceScale)
        assertEquals(AppFontSettings.MAX_SCALE, normalized.threadListScale)
        assertEquals(1.23f, normalized.conversationScale)
        assertEquals(0.9f, normalized.composerScale)
    }

    @Test
    fun archivedThreadsAreRemovedFromRefreshedActiveLists() {
        val active = listOf(
            RemoteThread("active", "Active", "/work", 2, "idle"),
            RemoteThread("archived", "Archived", "/work", 1, "idle"),
        )
        val archived = listOf(RemoteThread("archived", "Archived", "/work", 1, "idle"))

        assertEquals(
            listOf("active"),
            active.withoutArchivedThreads(archived).map { it.id },
        )
    }

    @Test
    fun genericRunCodeTitlesAreHiddenInCommandBody() {
        assertTrue(isGenericCommandTitle("运行了一段代码"))
        assertTrue(isGenericCommandTitle("Run code"))
        assertFalse(isGenericCommandTitle("pwd"))
        assertEquals("$ pwd\n\n/Volumes/codexhub", commandBodyForDisplay("pwd", "/Volumes/codexhub\n"))
        assertEquals("/Volumes/codexhub", commandBodyForDisplay("Run code", "/Volumes/codexhub"))
    }

    @Test
    fun remoteAssetCacheKeepsOriginalFilename() {
        assertEquals("remote-asset-test.txt", remoteAssetCacheName("/Volumes/codexhub/remote-asset-test.txt"))
        assertEquals("shot_one.png", remoteAssetCacheName("/Volumes/codexhub/shot one.png"))
    }

    @Test
    fun projectFolderNamesRejectPathSeparatorsAndHiddenNames() {
        assertNull(projectFolderNameError("我的项目 2026"))
        assertEquals("请输入文件夹名称", projectFolderNameError("   "))
        assertEquals("文件夹名称不能是 . 或 ..", projectFolderNameError(".."))
        assertEquals("文件夹名称不能以 . 开头", projectFolderNameError(".hidden"))
        assertTrue(projectFolderNameError("bad/name")?.contains("不能包含") == true)
        assertTrue(projectFolderNameError("bad\\name")?.contains("不能包含") == true)
    }

    @Test
    fun dataSaverOnlyActivatesForTheSelectedNetworkMode() {
        assertFalse(AppUiState(dataSaverMode = DataSaverMode.OFF).isDataSaverActive)
        assertFalse(
            AppUiState(
                dataSaverMode = DataSaverMode.CELLULAR,
                isMeteredNetwork = false,
            ).isDataSaverActive,
        )
        assertTrue(
            AppUiState(
                dataSaverMode = DataSaverMode.CELLULAR,
                isMeteredNetwork = true,
            ).isDataSaverActive,
        )
        assertTrue(
            AppUiState(
                dataSaverMode = DataSaverMode.ALWAYS,
                isMeteredNetwork = false,
            ).isDataSaverActive,
        )
    }

    @Test
    fun structuredDiffCountsIgnoreFileHeaders() {
        assertEquals(2 to 1, diffLineCounts("--- a/app.kt\n+++ b/app.kt\n-old\n+new\n+next"))
    }

    @Test
    fun adjacentCommandsArePresentedAsOneStableExpandableStep() {
        val timeline = listOf(
            TimelineItem("reasoning", TimelineKind.REASONING, body = "thinking"),
            TimelineItem("cmd-1", TimelineKind.COMMAND, title = "pwd", body = "/srv/app", status = "completed"),
            TimelineItem("cmd-2", TimelineKind.COMMAND, title = "git status", body = "clean", status = "completed"),
            TimelineItem("answer", TimelineKind.AGENT, body = "Done"),
        )

        val presentation = groupConsecutiveCommands(timeline)

        assertEquals(3, presentation.size)
        assertEquals("运行了多个命令", presentation[1].item.title)
        assertEquals("command-group:cmd-1", presentation[1].item.id)
        assertEquals(listOf("cmd-1", "cmd-2"), presentation[1].sourceItemIds)
        assertTrue(presentation[1].item.body.contains("1. pwd"))
        assertTrue(presentation[1].item.body.contains("2. git status"))
    }

    @Test
    fun completedTurnsCollapseProcessIntoOneSummary() {
        val timeline = listOf(
            TimelineItem("user-1", TimelineKind.USER, body = "first", durationMs = 65_000),
            TimelineItem("old-process", TimelineKind.TOOL, body = "old"),
            TimelineItem("answer-1", TimelineKind.AGENT, body = "first answer"),
            TimelineItem("user-2", TimelineKind.USER, body = "second"),
            TimelineItem("current-process", TimelineKind.TOOL, body = "current"),
        )

        assertEquals(
            listOf("user-1", "turn-summary-user-1", "answer-1", "user-2", "current-process"),
            buildConversationPresentation(
                timeline,
                isTurnRunning = true,
                showThinkingProcess = true,
            ).map { it.item.id },
        )
        assertEquals(
            listOf("user-1", "turn-summary-user-1", "answer-1", "user-2", "turn-summary-user-2"),
            buildConversationPresentation(
                timeline,
                isTurnRunning = false,
                showThinkingProcess = true,
            ).map { it.item.id },
        )
        val completed = buildConversationPresentation(
            timeline,
            isTurnRunning = false,
            showThinkingProcess = true,
        )
        assertEquals("用时 1 分 5 秒", completed[1].item.title)
        assertEquals(1, completed[1].processItems.size)
        assertEquals("处理过程", completed.last().item.title)
    }

    @Test
    fun compactModeShowsOnlyThinkingWhileRunningAndFoldsOnConclusion() {
        val running = listOf(
            TimelineItem("user-1", TimelineKind.USER, body = "fix it"),
            TimelineItem("reasoning", TimelineKind.REASONING, body = "private reasoning", status = "inProgress"),
            TimelineItem("cmd-1", TimelineKind.COMMAND, title = "pwd", body = "/srv/app", status = "running"),
        )
        val thinking = buildConversationPresentation(running, isTurnRunning = true)

        assertEquals(listOf("user-1", "turn-thinking-user-1"), thinking.map { it.item.id })
        assertEquals("思考中", thinking[1].item.title)
        assertTrue(thinking[1].isActiveProcess)
        assertEquals(listOf("reasoning", "cmd-1"), thinking[1].processItems.map { it.item.id })

        val withAnswer = running + TimelineItem("answer", TimelineKind.AGENT, body = "Done")
        val streaming = buildConversationPresentation(withAnswer, isTurnRunning = true)

        assertEquals(
            listOf("user-1", "turn-summary-user-1", "answer"),
            streaming.map { it.item.id },
        )
        assertEquals("处理过程", streaming[1].item.title)
        assertEquals(listOf("reasoning", "cmd-1"), streaming[1].processItems.map { it.item.id })

        val completed = buildConversationPresentation(
            listOf(TimelineItem("user-1", TimelineKind.USER, body = "fix it", durationMs = 12_000)) +
                withAnswer.drop(1),
            isTurnRunning = false,
        )
        assertEquals(
            listOf("user-1", "turn-summary-user-1", "answer"),
            completed.map { it.item.id },
        )
        assertEquals("用时 12 秒", completed[1].item.title)
        assertEquals("completed", completed[1].item.status)
    }

    @Test
    fun compactModeShowsThinkingAgainAfterAnIntermediateAnswer() {
        val timeline = listOf(
            TimelineItem("user-1", TimelineKind.USER, body = "fix it"),
            TimelineItem("answer-1", TimelineKind.AGENT, body = "I will inspect first"),
            TimelineItem("cmd-1", TimelineKind.COMMAND, title = "git status", status = "running"),
        )

        val presentation = buildConversationPresentation(timeline, isTurnRunning = true)

        assertEquals(
            listOf("user-1", "answer-1", "turn-thinking-user-1"),
            presentation.map { it.item.id },
        )
        assertEquals("思考中", presentation.last().item.title)
        assertEquals(listOf("cmd-1"), presentation.last().processItems.map { it.item.id })
    }

    @Test
    fun largeComposerImagesAreDownsampledBeforeUpload() {
        assertEquals(4, composerImageSampleSize(width = 4_000, height = 3_000, maxDimension = 1_536))
        assertEquals(2, composerImageSampleSize(width = 4_000, height = 3_000, maxDimension = 2_048))
        assertEquals(1, composerImageSampleSize(width = 1_000, height = 800, maxDimension = 2_048))
    }

    @Test
    fun terminalOutputStripsAnsiAndKeepsTheLatestCharacters() {
        assertEquals(
            "hello\nworld",
            stripTerminalControl("\u001B[32mhello\u001B[0m\r\nworld\u001B]0;title\u0007"),
        )

        val output = appendTerminalOutput("a".repeat(299_999), "bc")
        assertEquals(300_000, output.length)
        assertTrue(output.endsWith("abc"))
    }
}
