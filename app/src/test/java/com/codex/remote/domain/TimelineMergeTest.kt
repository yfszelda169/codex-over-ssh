package com.codex.remote.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineMergeTest {
    @Test
    fun keepsLocalOnlySuffixAfterRemoteHistory() {
        val remote = listOf(item("user-3"), item("agent-3"))
        val local = listOf(
            item("user-1"),
            item("agent-1"),
            item("user-2"),
            item("agent-2"),
            item("user-3"),
            item("agent-3"),
            item("local-user"),
            item("local-agent"),
        )

        val merged = mergeConversationHistory(remote, local)

        assertEquals(
            listOf("user-3", "agent-3", "local-user", "local-agent"),
            merged.map(TimelineItem::id),
        )
    }

    @Test
    fun remoteHistoryWinsForDuplicateIds() {
        val remote = listOf(item("user-1"), item("agent-1", body = "remote"))
        val local = listOf(item("user-1"), item("agent-1", body = "local"))

        val merged = mergeConversationHistory(remote, local)

        assertEquals(listOf("user-1", "agent-1"), merged.map(TimelineItem::id))
        assertEquals("remote", merged.last().body)
    }

    @Test
    fun keepsLocalTimelineWhenRemoteHistoryIsEmpty() {
        val local = listOf(item("local-user"), item("local-agent"))

        val merged = mergeConversationHistory(emptyList(), local)

        assertEquals(local, merged)
    }

    @Test
    fun appendsAllLocalItemsWhenNoOverlapExists() {
        val remote = listOf(item("remote-user"))
        val local = listOf(item("local-user"), item("local-agent"))

        val merged = mergeConversationHistory(remote, local)

        assertEquals(
            listOf("remote-user", "local-user", "local-agent"),
            merged.map(TimelineItem::id),
        )
    }

    @Test
    fun tailRefreshReplacesOverlapWithoutDuplicatingHistory() {
        val local = listOf(
            item("user-1"),
            item("agent-1"),
            item("user-2"),
            item("agent-2", body = "streaming"),
            item("local-agent"),
        )
        val remoteTail = listOf(
            item("user-2"),
            item("agent-2", body = "complete"),
            item("user-3"),
            item("agent-3"),
        )

        val merged = mergeTimelineTail(local, remoteTail)

        assertEquals(
            listOf("user-1", "agent-1", "user-2", "agent-2", "user-3", "agent-3", "local-agent"),
            merged.map(TimelineItem::id),
        )
        assertEquals("complete", merged.first { it.id == "agent-2" }.body)
    }

    @Test
    fun tailRefreshAppendsRemoteItemsWhenThereIsNoOverlap() {
        val local = listOf(item("user-1"), item("agent-1"))
        val remoteTail = listOf(item("user-2"), item("agent-2"))

        val merged = mergeTimelineTail(local, remoteTail)

        assertEquals(
            listOf("user-1", "agent-1", "user-2", "agent-2"),
            merged.map(TimelineItem::id),
        )
    }

    private fun item(id: String, body: String = id) = TimelineItem(
        id = id,
        kind = if (id.contains("user")) TimelineKind.USER else TimelineKind.AGENT,
        body = body,
    )
}
