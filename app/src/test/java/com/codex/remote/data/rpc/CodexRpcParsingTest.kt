package com.codex.remote.data.rpc

import com.codex.remote.SessionApprovalOverrides
import com.codex.remote.domain.ApprovalKind
import com.codex.remote.domain.TimelineKind
import com.codex.remote.domain.ThreadGoalStatus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodexRpcParsingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun approvalResponsePreservesNumericRequestIdType() {
        val response = CodexRpcClient.approvalResponseMessage(
            JsonPrimitive(0),
            buildJsonObject { put("decision", "acceptForSession") },
        )

        assertEquals(JsonPrimitive(0), response["id"])
        assertEquals(false, response["id"]?.jsonPrimitive?.isString)
    }

    @Test
    fun approvalResponsePreservesStringRequestIdType() {
        val response = CodexRpcClient.approvalResponseMessage(
            JsonPrimitive("approval-0"),
            buildJsonObject { put("decision", "accept") },
        )

        assertEquals(JsonPrimitive("approval-0"), response["id"])
        assertEquals(true, response["id"]?.jsonPrimitive?.isString)
    }

    @Test
    fun approvalDecisionUsesProtocolSpecificValues() {
        val current = CodexRpcClient.approvalDecisionResult(
            method = "item/commandExecution/requestApproval",
            decision = "acceptForSession",
        )
        val legacy = CodexRpcClient.approvalDecisionResult(
            method = "execCommandApproval",
            decision = "acceptForSession",
        )
        val denied = CodexRpcClient.approvalDecisionResult(
            method = "applyPatchApproval",
            decision = "decline",
        )

        assertEquals(
            "acceptForSession",
            current.getValue("decision").jsonPrimitive.content,
        )
        assertEquals(
            "approved_for_session",
            legacy.getValue("decision").jsonPrimitive.content,
        )
        assertEquals(
            "rejected by user",
            denied.getValue("decision").jsonObject
                .getValue("denied").jsonObject
                .getValue("rejection").jsonPrimitive.content,
        )
    }

    @Test
    fun sessionApprovalOverridesAreScopedToThreadAndApprovalKind() {
        val overrides = SessionApprovalOverrides()

        overrides.remember("thread-1", ApprovalKind.COMMAND)
        assertTrue(overrides.shouldAutoApprove("thread-1", ApprovalKind.COMMAND))
        assertTrue(!overrides.shouldAutoApprove("thread-2", ApprovalKind.COMMAND))
        assertTrue(!overrides.shouldAutoApprove("thread-1", ApprovalKind.FILE_CHANGE))
        assertTrue(!overrides.shouldAutoApprove("thread-1", ApprovalKind.PERMISSION))

        overrides.remember("thread-1", ApprovalKind.FILE_CHANGE)
        assertTrue(overrides.shouldAutoApprove("thread-1", ApprovalKind.FILE_CHANGE))

        overrides.clear()
        assertTrue(!overrides.shouldAutoApprove("thread-1", ApprovalKind.COMMAND))
    }

    @Test
    fun threadUnsubscribeUsesOfficialParameterShape() {
        val params = CodexRpcClient.threadUnsubscribeParams("thread-1")

        assertEquals(setOf("threadId"), params.keys)
        assertEquals("thread-1", params.getValue("threadId").jsonPrimitive.content)
    }

    @Test
    fun resumeRecoversActiveTurnIdFromInitialPage() {
        val result = json.parseToJsonElement(
            """
                {
                  "initialTurnsPage": {
                    "data": [
                      {"id": "turn-active", "status": "inProgress"},
                      {"id": "turn-complete", "status": "completed"}
                    ]
                  }
                }
            """.trimIndent(),
        ).jsonObject

        assertEquals("turn-active", CodexRpcClient.activeTurnIdFromResume(result, null))
    }

    @Test
    fun resumeRecoversActiveTurnIdFromLegacyThreadTurns() {
        val thread = json.parseToJsonElement(
            """
                {
                  "turns": [
                    {"id": "turn-complete", "status": "completed"},
                    {"id": "turn-active", "status": {"type": "inProgress"}}
                  ]
                }
            """.trimIndent(),
        ).jsonObject

        assertEquals("turn-active", CodexRpcClient.activeTurnIdFromResume(buildJsonObject {}, thread))
    }

    @Test
    fun parsesAgentMessage() {
        val item = parse(
            """{"type":"agentMessage","id":"agent-1","text":"Done.","phase":"final_answer"}""",
        )

        assertEquals("agent-1", item?.id)
        assertEquals(TimelineKind.AGENT, item?.kind)
        assertEquals("Done.", item?.body)
    }

    @Test
    fun preservesGoalMetadataOnUserMessagesWhenProvided() {
        val item = parse(
            """{"type":"userMessage","id":"goal-1","goal":true,"content":[{"type":"text","text":"Ship it"}]}""",
        )

        assertEquals(TimelineKind.USER, item?.kind)
        assertEquals("Ship it", item?.body)
        assertTrue(item?.isGoal == true)
    }

    @Test
    fun preservesUserMessageImagesForTimelineRendering() {
        val item = parse(
            """{"type":"userMessage","id":"image-message","content":[{"type":"text","text":"Look at this"},{"type":"image","id":"image-1","name":"photo.png","url":"data:image/png;base64,AAAA"}]}""",
        )

        assertEquals(TimelineKind.USER, item?.kind)
        assertEquals("Look at this", item?.body)
        val image = item?.images?.singleOrNull()
        assertEquals("image-1", image?.id)
        assertEquals("photo.png", image?.displayName)
        assertEquals("image/png", image?.mimeType)
        assertEquals("data:image/png;base64,AAAA", image?.dataUrl)
    }

    @Test
    fun keepsImagePlaceholderWhenProtocolOmitsImageUrl() {
        val item = parse(
            """{"type":"userMessage","id":"image-placeholder","content":[{"type":"image"}]}""",
        )

        assertEquals("[Image]", item?.body)
        assertTrue(item?.images?.isEmpty() == true)
    }

    @Test
    fun preservesCompletedPlanStatusForImplementationCard() {
        val item = parse(
            """{"type":"plan","id":"plan-1","text":"1. Change the parser\n2. Add a test","status":"completed"}""",
        )

        assertEquals(TimelineKind.PLAN, item?.kind)
        assertEquals("completed", item?.status)
        assertEquals("1. Change the parser\n2. Add a test", item?.body)
    }

    @Test
    fun parsesCommandWithAggregatedOutput() {
        val item = parse(
            """{"type":"commandExecution","id":"cmd-1","command":"git status --short","cwd":"/repo","status":"completed","aggregatedOutput":" M app.kt\n","exitCode":0}""",
        )

        assertEquals(TimelineKind.COMMAND, item?.kind)
        assertEquals("git status --short", item?.title)
        assertEquals(" M app.kt\n", item?.body)
        assertEquals("completed", item?.status)
    }

    @Test
    fun parsesStructuredFileChanges() {
        val item = parse(
            """{"type":"fileChange","id":"patch-1","status":"completed","changes":[{"path":"a.kt","kind":{"type":"update","move_path":null},"diff":"-a\n+b"},{"path":"b.kt","kind":{"type":"add"},"diff":"+new"}]}""",
        )

        assertEquals(TimelineKind.FILE_CHANGE, item?.kind)
        assertEquals("a.kt, b.kt", item?.title)
        assertEquals(listOf("a.kt", "b.kt"), item?.fileChanges?.map { it.path })
        assertEquals(listOf("update", "add"), item?.fileChanges?.map { it.kind })
        assertEquals(listOf("-a\n+b", "+new"), item?.fileChanges?.map { it.diff })
    }

    @Test
    fun ignoresUnknownForwardCompatibleItem() {
        assertNull(parse("""{"type":"futureItem","id":"next"}"""))
    }

    @Test
    fun parsesOfficialObjectThreadStatus() {
        val thread = CodexRpcClient.parseThread(
            json.parseToJsonElement(
                """{"id":"thread-1","preview":"Remote task","cwd":"/srv/app","updatedAt":42,"status":{"type":"idle"}}""",
            ),
        )

        assertEquals("idle", thread?.status)
        assertEquals("/srv/app", thread?.cwd)
    }

    @Test
    fun parsesRemoteFileMetadataForCaching() {
        val metadata = parseRemoteFileMetadata(
            json.parseToJsonElement(
                """{"size":2048,"modifiedAtMs":1785100300000,"isFile":true}""",
            ).jsonObject,
        )

        assertEquals(2048L, metadata.size)
        assertEquals(1_785_100_300_000L, metadata.modifiedAtMs)
        assertTrue(metadata.isFile)
    }

    @Test
    fun parsesRemoteModelAndPreservesReasoningOrder() {
        val model = CodexRpcClient.parseModel(
            json.parseToJsonElement(
                """{"id":"catalog-sol","model":"gpt-5.6-sol","displayName":"GPT-5.6-Sol","description":"Frontier model","hidden":false,"isDefault":true,"defaultReasoningEffort":"low","supportedReasoningEfforts":[{"reasoningEffort":"low","description":"Fast"},{"reasoningEffort":"ultra","description":"Maximum"}],"inputModalities":["text","image"],"serviceTiers":[{"id":"fast","name":"Fast","description":"Priority processing"}],"defaultServiceTier":"fast"}""",
            ),
        )

        assertEquals("gpt-5.6-sol", model?.id)
        assertEquals("GPT-5.6-Sol", model?.displayName)
        assertEquals("low", model?.defaultReasoningEffort)
        assertEquals(listOf("low", "ultra"), model?.supportedReasoningEfforts?.map { it.value })
        assertEquals(setOf("text", "image"), model?.inputModalities)
        assertEquals(listOf("fast"), model?.serviceTiers?.map { it.id })
        assertEquals("fast", model?.defaultServiceTier)
        assertTrue(model?.isDefault == true)
    }

    @Test
    fun parsesCollaborationModesAndPermissionProfiles() {
        val mode = CodexRpcClient.parseCollaborationMode(
            json.parseToJsonElement(
                """{"name":"Plan","mode":"plan","model":null,"reasoning_effort":"medium"}""",
            ),
        )
        val profile = CodexRpcClient.parsePermissionProfile(
            json.parseToJsonElement(
                """{"id":"workspace-write","description":"Write inside the workspace","allowed":true}""",
            ),
        )

        assertEquals("plan", mode?.mode)
        assertEquals("medium", mode?.reasoningEffort)
        assertEquals("workspace-write", profile?.id)
        assertTrue(profile?.allowed == true)
    }

    @Test
    fun preservesContextCompactionInImportedHistory() {
        val item = parse("""{"type":"contextCompaction","id":"compact-1"}""")

        assertEquals(TimelineKind.COMPACTION, item?.kind)
        assertEquals("Context compacted", item?.title)
    }

    @Test
    fun parsesRemoteAccountRequirementWithoutPretendingToBeReady() {
        val result = json.parseToJsonElement(
            """{"account":null,"requiresOpenaiAuth":true}""",
        ).jsonObject

        val account = CodexRpcClient.parseAccount(result)

        assertNull(account.type)
        assertTrue(account.requiresOpenaiAuth)
        assertTrue(!account.canRunCodex)
    }

    @Test
    fun parsesRemoteSkillInterfaceAndCwd() {
        val skill = CodexRpcClient.parseSkill(
            json.parseToJsonElement(
                """{"name":"deploy","description":"Deploy safely","path":"/home/me/.codex/skills/deploy/SKILL.md","enabled":true,"interface":{"displayName":"Deploy","shortDescription":"Ship this project"}}""",
            ),
            cwd = "/srv/app",
        )

        assertEquals("deploy", skill?.name)
        assertEquals("Deploy", skill?.displayName)
        assertEquals("Ship this project", skill?.description)
        assertEquals(setOf("/srv/app"), skill?.cwds)
    }

    @Test
    fun parsesInstalledPluginIntoExactMentionPath() {
        val plugin = CodexRpcClient.parsePlugin(
            json.parseToJsonElement(
                """{"id":"linear@openai-curated","name":"linear","installed":true,"enabled":true,"availability":"AVAILABLE","interface":{"displayName":"Linear","shortDescription":"Work with issues"}}""",
            ),
            marketplace = "openai-curated",
        )

        assertEquals("Linear", plugin?.displayName)
        assertEquals("plugin://linear@openai-curated", plugin?.mentionPath)
        assertTrue(plugin?.enabled == true)
    }

    @Test
    fun parsesEveryOfficialThreadGoalStatus() {
        val statuses = mapOf(
            "active" to ThreadGoalStatus.ACTIVE,
            "paused" to ThreadGoalStatus.PAUSED,
            "blocked" to ThreadGoalStatus.BLOCKED,
            "usageLimited" to ThreadGoalStatus.USAGE_LIMITED,
            "budgetLimited" to ThreadGoalStatus.BUDGET_LIMITED,
            "complete" to ThreadGoalStatus.COMPLETE,
        )

        statuses.forEach { (wireStatus, expected) ->
            val goal = CodexRpcClient.parseThreadGoal(
                json.parseToJsonElement(
                    """{"threadId":"thread-1","objective":"Ship it","status":"$wireStatus","tokenBudget":12000,"tokensUsed":800,"timeUsedSeconds":14,"createdAt":10,"updatedAt":20}""",
                ),
            )

            assertEquals(expected, goal?.status)
            assertEquals("Ship it", goal?.objective)
            assertEquals(12_000L, goal?.tokenBudget)
            assertEquals(800L, goal?.tokensUsed)
        }
    }

    @Test
    fun buildsOfficialThreadGoalRpcParamsWithoutInventingNullFields() {
        val get = CodexRpcClient.threadGoalGetParams("thread-1")
        val set = CodexRpcClient.threadGoalSetParams(
            threadId = "thread-1",
            objective = "Finish release",
            status = ThreadGoalStatus.ACTIVE,
        )
        val clear = CodexRpcClient.threadGoalClearParams("thread-1")

        assertEquals("thread-1", get["threadId"]?.jsonPrimitive?.content)
        assertEquals("thread-1", set["threadId"]?.jsonPrimitive?.content)
        assertEquals("Finish release", set["objective"]?.jsonPrimitive?.content)
        assertEquals("active", set["status"]?.jsonPrimitive?.content)
        assertTrue(!set.containsKey("tokenBudget"))
        assertEquals("thread-1", clear["threadId"]?.jsonPrimitive?.content)
    }

    @Test
    fun managesRawUserLayerMcpConfigInsteadOfEffectiveConfig() {
        val result = json.parseToJsonElement(
            """
                {
                  "config": {
                    "mcp_servers": {
                      "demo": {
                        "command": "node",
                        "environment_id": "local",
                        "tool_timeout_sec": null
                      }
                    }
                  },
                  "layers": [
                    {
                      "name": {"type": "user", "file": "/home/me/.codex/config.toml"},
                      "config": {
                        "mcp_servers": {
                          "demo": {"command": "node", "args": ["server.js"]}
                        }
                      }
                    }
                  ]
                }
            """.trimIndent(),
        ).jsonObject

        val configs = CodexRpcClient.parseUserMcpServerConfigs(result)
        val written = configs.getValue("demo").toJson()

        assertEquals("node", written["command"]?.jsonPrimitive?.content)
        assertEquals("[\"server.js\"]", written["args"]?.toString())
        assertTrue("environment_id" !in written)
        assertTrue("tool_timeout_sec" !in written)
    }

    @Test
    fun parsesTurnIdsForUserMessagesAndBuildsRevertParams() {
        val turns = json.parseToJsonElement(
            """
                [
                  {"id":"turn-1","items":[{"type":"userMessage","id":"u1","content":[{"type":"text","text":"first"}]}]},
                  {"id":"turn-2","items":[{"type":"userMessage","id":"u2","content":[{"type":"text","text":"second"}]}]}
                ]
            """.trimIndent(),
        ).jsonArray

        val timeline = CodexRpcClient.parseTurnsTimeline(turns, descending = false)
        assertEquals(listOf("turn-1", "turn-2"), timeline.map { it.turnId })

        val params = CodexRpcClient.threadRevertParams("thread-1", "turn-2")
        assertEquals("thread-1", params["threadId"]?.jsonPrimitive?.content)
        assertEquals("turn-2", params["beforeTurnId"]?.jsonPrimitive?.content)
    }

    private fun parse(source: String) = CodexRpcClient.parseTimelineItem(json.parseToJsonElement(source))
}
