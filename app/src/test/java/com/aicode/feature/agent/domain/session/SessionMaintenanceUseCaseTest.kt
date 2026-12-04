package com.aicode.feature.agent.domain.session

import com.aicode.feature.agent.data.local.entity.AgentMessageEntity
import com.aicode.feature.agent.presentation.MessageRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [trimIncompleteTurnTail] 的单测。
 *
 * 覆盖场景来自线上故障：分叉副本若以「带 toolCalls 的 assistant」或「tool 结果」结尾，
 * 回放时会向 Anthropic 等端点发出悬挂 tool_use，直接 400。这里锁住「按完整轮次收尾」的契约。
 *
 * 纯 JVM 测试：只 new 数据类，不碰 Room / Android。
 */
class SessionMaintenanceUseCaseTest {

    private var seq = 0L

    private fun msg(role: MessageRole, toolCallsJson: String? = null): AgentMessageEntity {
        val id = "msg-${seq}"
        seq++
        return AgentMessageEntity(
            id = id,
            sessionId = "session-1",
            role = role.name,
            content = "content-$id",
            timestamp = seq,
            toolCallsJson = toolCallsJson
        )
    }

    @Test
    fun `空列表原样返回`() {
        assertEquals(emptyList<AgentMessageEntity>(), trimIncompleteTurnTail(emptyList()))
    }

    @Test
    fun `以 user 结尾的完整轮次保持不变`() {
        val messages = listOf(
            msg(MessageRole.USER),
            msg(MessageRole.ASSISTANT, toolCallsJson = "[{\"id\":\"t1\"}]"),
            msg(MessageRole.TOOL),
            msg(MessageRole.ASSISTANT),
            msg(MessageRole.USER)
        )
        assertEquals(messages, trimIncompleteTurnTail(messages))
    }

    @Test
    fun `末尾单独的 tool 行被丢弃`() {
        val messages = listOf(
            msg(MessageRole.USER),
            msg(MessageRole.ASSISTANT),
            msg(MessageRole.TOOL)
        )
        val trimmed = trimIncompleteTurnTail(messages)
        assertEquals(2, trimmed.size)
        assertEquals(MessageRole.ASSISTANT.name, trimmed.last().role)
    }

    @Test
    fun `末尾带 toolCalls 的 assistant 行被丢弃`() {
        val messages = listOf(
            msg(MessageRole.USER),
            msg(MessageRole.ASSISTANT, toolCallsJson = "[{\"id\":\"t1\"}]")
        )
        val trimmed = trimIncompleteTurnTail(messages)
        assertEquals(1, trimmed.size)
        assertEquals(MessageRole.USER.name, trimmed.last().role)
    }

    @Test
    fun `连续不完整尾部被一路丢弃到最近的 user`() {
        val messages = listOf(
            msg(MessageRole.USER),
            msg(MessageRole.ASSISTANT),
            msg(MessageRole.USER),
            msg(MessageRole.ASSISTANT, toolCallsJson = "[{\"id\":\"t1\"}]"),
            msg(MessageRole.TOOL),
            msg(MessageRole.ASSISTANT, toolCallsJson = "[{\"id\":\"t2\"}]")
        )
        val trimmed = trimIncompleteTurnTail(messages)
        assertEquals(3, trimmed.size)
        assertEquals(MessageRole.USER.name, trimmed.last().role)
    }

    @Test
    fun `整份都是不完整尾部时返回空列表`() {
        val messages = listOf(
            msg(MessageRole.ASSISTANT, toolCallsJson = "[{\"id\":\"t1\"}]"),
            msg(MessageRole.TOOL)
        )
        assertTrue(trimIncompleteTurnTail(messages).isEmpty())
    }

    @Test
    fun `空 toolCallsJson 的 assistant 视为完整`() {
        val messages = listOf(
            msg(MessageRole.USER),
            msg(MessageRole.ASSISTANT, toolCallsJson = "")
        )
        assertEquals(messages, trimIncompleteTurnTail(messages))
    }
}
