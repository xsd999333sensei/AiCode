package com.aicode.feature.agent.domain.session

import com.aicode.core.util.FileLogger
import com.aicode.feature.agent.data.local.dao.AgentMessageDao
import com.aicode.feature.agent.data.local.dao.ChatSessionDao
import com.aicode.feature.agent.data.local.entity.AgentMessageEntity
import com.aicode.feature.agent.data.local.entity.ChatSessionEntity
import com.aicode.feature.agent.domain.model.ReasoningEffort
import com.aicode.feature.agent.presentation.MessageRole
import com.aicode.feature.backup.domain.BackupManager
import com.aicode.feature.settings.data.repository.DefaultModelSettingsRepository
import com.aicode.feature.settings.data.repository.ModelReasoningEffortRepository
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 会话记录的维护性操作：新建会话、改名、置顶、导出、删除消息、从消息分叉。
 *
 * 从 [com.aicode.feature.agent.presentation.AIAgentViewModel] 迁出，理由：
 * 这些操作只依赖 DAO / UseCase / BackupManager，与 Compose 状态无关，
 * 放在 ViewModel 里既无法单测，也让那个类承担了本不属于 UI 协调层的职责。
 *
 * 约定：本类**不**持有任何 StateFlow、不启动协程作用域、不弹 UI。
 * 所有函数都是 suspend，由调用方（ViewModel）决定调度与生命周期；
 * 需要 UI 决策的东西（当前会话、标题文案、选中态切换）留在 ViewModel。
 */
@Singleton
class SessionMaintenanceUseCase @Inject constructor(
    private val sessionUseCase: SessionUseCase,
    private val messagePersistenceUseCase: MessagePersistenceUseCase,
    private val agentMessageDao: AgentMessageDao,
    private val chatSessionDao: ChatSessionDao,
    private val backupManager: BackupManager,
    private val defaultModelSettingsRepository: DefaultModelSettingsRepository,
    private val modelReasoningEffortRepository: ModelReasoningEffortRepository
) {
    private companion object {
        const val TAG = "SessionMaintenanceUseCase"
    }

    // ──────────────────────────────────────────────────────────────
    // 新建会话
    // ──────────────────────────────────────────────────────────────

    /** 新建会话并落库，返回 id。 */
    suspend fun createAndUpsertSession(workspacePath: String): String {
        val session = newSessionEntity(workspacePath)
        sessionUseCase.upsertSession(session)
        return session.id
    }

    /**
     * 创建新会话并按「新会话默认模型」绑定 provider/model；未设置默认时回退全局 active provider。
     * 所有新建会话的入口（冷启动、新建、删除兜底、ensureSession）都走这里。
     */
    suspend fun newSessionEntity(workspacePath: String): ChatSessionEntity {
        val providerId = defaultModelSettingsRepository.getDefaultProviderId().takeIf { it.isNotBlank() }
        val model = defaultModelSettingsRepository.getDefaultModel().takeIf { it.isNotBlank() }
        val effort = if (providerId != null && model != null) {
            modelReasoningEffortRepository.get(providerId, model) ?: ReasoningEffort.MEDIUM.name
        } else {
            ReasoningEffort.MEDIUM.name
        }
        return sessionUseCase.newSessionEntity(
            workspacePath = workspacePath,
            providerId = providerId,
            model = model,
            reasoningEffort = effort
        )
    }

    /** 取工作区第一个会话，没有就新建一个。返回会话 id；工作区为空时返回 null。 */
    suspend fun firstOrCreateSessionOfWorkspace(workspacePath: String): String? {
        if (workspacePath.isBlank()) return null
        return sessionUseCase.getFirstSessionOfWorkspace(workspacePath)?.id
            ?: createAndUpsertSession(workspacePath)
    }

    // ──────────────────────────────────────────────────────────────
    // 改名 / 置顶
    // ──────────────────────────────────────────────────────────────

    /** 重命名会话标题。仅更新 title，不改 updatedAt，列表顺序保持不变。空标题直接忽略。 */
    suspend fun renameSession(id: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        sessionUseCase.updateTitle(id, trimmed)
    }

    /** 设置会话置顶状态。不改 updatedAt。 */
    suspend fun setPinned(id: String, pinned: Boolean) {
        sessionUseCase.updatePinned(id, pinned)
    }

    // ──────────────────────────────────────────────────────────────
    // 导出
    // ──────────────────────────────────────────────────────────────

    /**
     * 导出单个会话为无密码备份格式（tar.gz），流式写入 [output]。
     * 本方法负责关闭 [output]；成功返回 true，失败返回 false（异常不外抛）。
     */
    suspend fun exportSession(sessionId: String, output: OutputStream): Boolean = try {
        backupManager.exportSession(sessionId, output)
        true
    } catch (e: Exception) {
        FileLogger.e(TAG, "exportSession failed", e)
        false
    } finally {
        runCatching { output.close() }
    }

    // ──────────────────────────────────────────────────────────────
    // 消息编辑 / 删除
    // ──────────────────────────────────────────────────────────────

    /** 更新一条消息的正文。失败只记日志，不影响 UI。 */
    suspend fun updateMessageContent(messageId: String, newContent: String) {
        try {
            messagePersistenceUseCase.updateContent(messageId, newContent)
        } catch (e: Exception) {
            FileLogger.e(TAG, "更新消息失败", e)
        }
    }

    /**
     * 删除一条消息；若删除的是 USER 消息，连带删除它之后的消息（后续轮次失去提问前提）。
     * 失败只记日志。
     */
    suspend fun deleteMessage(messageId: String) {
        try {
            val msg = agentMessageDao.getMessageById(messageId)
            if (msg != null && msg.role == MessageRole.USER.name) {
                agentMessageDao.deleteMessagesAfterTimestamp(msg.sessionId, msg.timestamp)
            }
            agentMessageDao.deleteMessageById(messageId)
        } catch (e: Exception) {
            FileLogger.e(TAG, "删除消息失败", e)
        }
    }

    // ──────────────────────────────────────────────────────────────
    // 分叉
    // ──────────────────────────────────────────────────────────────

    /**
     * 从 [messageId] 处分叉新会话：复制该消息（含）之前的全部消息。
     *
     * 复制 provider/model/mode/思考档位/目标等配置，token 计数按复制消息重算，不复制
     * checkpoint/todo/LLM 调用记录（分叉是干净副本）。
     *
     * 截断点按 timestamp 取前缀，与 rewind 同口径；被上下文压缩吞掉的旧消息 UI 不展示、
     * 选不中，分叉点必在压缩摘要之后，摘要行按时间戳自然随副本带走，回放上下文完整。
     *
     * @param forkTitle 新会话标题（调用方用资源串格式化，含原标题）。
     * @return 新会话 id；源消息不属于该会话、不可分叉或复制结果为空时返回 null。
     */
    suspend fun forkFromMessage(
        sourceSessionId: String,
        messageId: String,
        forkTitle: String
    ): String? {
        return try {
            val target = agentMessageDao.getMessageById(messageId)
            if (target == null || target.sessionId != sourceSessionId) return null
            if (target.isCompactionMarker || target.isContextSummary) return null
            val source = chatSessionDao.getById(sourceSessionId) ?: return null

            val copied = trimIncompleteTurnTail(
                agentMessageDao.getMessagesBySessionOnce(sourceSessionId)
                    .filter { it.timestamp <= target.timestamp }
            )
            if (copied.isEmpty()) return null

            val now = System.currentTimeMillis()
            val fork = source.copy(
                id = UUID.randomUUID().toString(),
                title = forkTitle,
                createdAt = now,
                updatedAt = now,
                goalTurnCount = 0,
                goalStartInputTokens = 0,
                goalStartOutputTokens = 0,
                totalInputTokens = copied.sumOf { it.inputTokens },
                totalOutputTokens = copied.sumOf { it.outputTokens },
                lastInputTokens = 0,
                isPinned = false,
                parentId = null,
                subagentType = null
            )
            chatSessionDao.upsert(fork)
            agentMessageDao.insertAll(
                copied.map { it.copy(id = UUID.randomUUID().toString(), sessionId = fork.id) }
            )
            fork.id
        } catch (e: Exception) {
            FileLogger.e(TAG, "分叉会话失败", e)
            null
        }
    }
}

/**
 * 截齐尾部不完整的轮次：末尾是 TOOL 行（配对的 assistant 工具调用被截走）或带
 * toolCalls 的 ASSISTANT 行（工具结果在截断点之后）时从末尾逐行丢弃，保证副本
 * 以完整轮次收尾——否则回放时出现悬挂 tool_use，Anthropic 等端点会直接 400。
 *
 * 纯函数，无 IO / 无 Android 依赖，供单测直接覆盖。
 */
internal fun trimIncompleteTurnTail(messages: List<AgentMessageEntity>): List<AgentMessageEntity> {
    var result = messages
    while (result.isNotEmpty()) {
        val last = result.last()
        val incomplete = last.role == MessageRole.TOOL.name ||
            (last.role == MessageRole.ASSISTANT.name && !last.toolCallsJson.isNullOrBlank())
        if (!incomplete) break
        result = result.dropLast(1)
    }
    return result
}
