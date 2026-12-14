package com.codex.remote

import com.codex.remote.domain.AppUiState
import com.codex.remote.domain.BackgroundThreadState
import com.codex.remote.domain.RemoteThreadTokenUsage
import com.codex.remote.domain.ThreadActivityPhase
import com.codex.remote.domain.TimelineItem
import com.codex.remote.domain.TimelineKind
import com.codex.remote.domain.threadActivityFor
import com.codex.remote.domain.threadIsUnread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiSessionRuntimeTest {
    @Test
    fun runningSelectionIsStashedForBackgroundTracking() {
        val usage = RemoteThreadTokenUsage(
            totalTokens = 42,
            inputTokens = 30,
            outputTokens = 12,
            modelContextWindow = 1000,
        )
        val state = AppUiState(
            selectedThreadId = "thread-a",
            timelineThreadId = "thread-a",
            timeline = listOf(TimelineItem(id = "item-1", kind = TimelineKind.AGENT, body = "working")),
            isTurnRunning = true,
            activeTurnId = "turn-a",
            threadTokenUsage = usage,
        )

        val background = state.stashSelectedThreadRuntime().backgroundThreads.getValue("thread-a")

        assertTrue(background.isTurnRunning)
        assertEquals("turn-a", background.activeTurnId)
        assertEquals(ThreadActivityPhase.RUNNING, background.phase)
        assertEquals(usage, background.tokenUsage)
        assertEquals("item-1", background.timeline.single().id)
    }

    @Test
    fun idleSelectionIsNotKeptAsBackgroundRuntime() {
        val state = AppUiState(
            selectedThreadId = "thread-a",
            timelineThreadId = "thread-a",
            timeline = listOf(TimelineItem(id = "item-1", kind = TimelineKind.AGENT, body = "done")),
        )

        assertTrue(state.stashSelectedThreadRuntime().backgroundThreads.isEmpty())
    }

    @Test
    fun selectedAndBackgroundActivityAreExposedToSidebar() {
        val running = AppUiState(selectedThreadId = "selected", isTurnRunning = true)
        val background = running.copy(
            backgroundThreads = mapOf(
                "background" to BackgroundThreadState(
                    threadId = "background",
                    phase = ThreadActivityPhase.COMPLETED,
                    unread = true,
                ),
            ),
        )

        assertEquals(ThreadActivityPhase.RUNNING, background.threadActivityFor("selected"))
        assertEquals(ThreadActivityPhase.COMPLETED, background.threadActivityFor("background"))
        assertTrue(background.threadIsUnread("background"))
        assertFalse(background.threadIsUnread("selected"))
        assertNull(background.threadActivityFor("unknown"))
    }
}
