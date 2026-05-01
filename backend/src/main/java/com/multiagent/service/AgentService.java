package com.multiagent.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.multiagent.common.exception.ForbiddenException;
import com.multiagent.common.result.PageResult;
import com.multiagent.dto.AgentDTO;
import com.multiagent.entity.AgentEntity;
import com.multiagent.entity.ChatMessageEntity;
import com.multiagent.repository.AgentRepository;
import com.multiagent.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final AgentRepository agentRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AgentExecutorService agentExecutorService;

    public PageResult<AgentEntity> list(int page, int size, String keyword) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AgentEntity> result;
        if (keyword != null && !keyword.isBlank()) {
            result = agentRepository.searchByKeyword(keyword, pageRequest);
        } else {
            result = agentRepository.findByStatusNot(AgentEntity.Status.DELETED, pageRequest);
        }
        return new PageResult<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public AgentEntity getById(Long id) {
        return agentRepository.findById(id)
                .filter(a -> a.getStatus() != AgentEntity.Status.DELETED)
                .orElseThrow(() -> new RuntimeException("智能体不存在: " + id));
    }

    @Transactional
    public AgentEntity create(AgentDTO dto) {
        AgentEntity entity = new AgentEntity();
        BeanUtil.copyProperties(dto, entity, "toolIds", "type");
        entity.setType(dto.getType() != null ? AgentEntity.AgentType.valueOf(dto.getType()) : AgentEntity.AgentType.REACT);
        if (dto.getToolIds() != null) {
            entity.setToolIds(JSONUtil.toJsonStr(dto.getToolIds()));
        }
        entity.setVersion("1.0.0");
        return agentRepository.save(entity);
    }

    @Transactional
    public AgentEntity update(Long id, AgentDTO dto) {
        AgentEntity entity = getById(id);
        BeanUtil.copyProperties(dto, entity, "id", "createdAt", "createdBy", "toolIds", "type", "status");
        if (dto.getType() != null) {
            entity.setType(AgentEntity.AgentType.valueOf(dto.getType()));
        }
        if (dto.getToolIds() != null) {
            entity.setToolIds(JSONUtil.toJsonStr(dto.getToolIds()));
        }
        return agentRepository.save(entity);
    }

    @Transactional
    public AgentEntity copy(Long id) {
        AgentEntity source = getById(id);
        AgentEntity copy = new AgentEntity();
        BeanUtil.copyProperties(source, copy, "id", "createdAt", "updatedAt");
        copy.setName(source.getName() + " (副本)");
        copy.setVersion("1.0.0");
        return agentRepository.save(copy);
    }

    @Transactional
    public void delete(Long id) {
        AgentEntity entity = getById(id);
        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            throw new ForbiddenException("默认智能体不允许删除: " + entity.getName());
        }
        entity.setStatus(AgentEntity.Status.DELETED);
        agentRepository.save(entity);
    }

    @Transactional
    public void toggleStatus(Long id) {
        AgentEntity entity = getById(id);
        entity.setStatus(entity.getStatus() == AgentEntity.Status.ENABLED
                ? AgentEntity.Status.DISABLED
                : AgentEntity.Status.ENABLED);
        agentRepository.save(entity);
    }

    public Map<String, Object> runAgent(Long agentId, String input, String threadId) {
        AgentEntity agent = getById(agentId);
        if (threadId == null || threadId.isBlank()) {
            threadId = UUID.randomUUID().toString();
        }
        String finalThreadId = threadId;

        Map<String, Object> result = new HashMap<>();
        result.put("threadId", finalThreadId);
        result.put("agentId", agentId);
        result.put("agentName", agent.getName());

        chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                ChatMessageEntity.MessageType.USER, input, null));

        try {
            AgentExecutorService.AgentExecutionResult execResult =
                    agentExecutorService.execute(agent, input, finalThreadId);

            chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                    ChatMessageEntity.MessageType.ASSISTANT, execResult.getOutput(),
                    execResult.getToolCalls()));

            result.put("output", execResult.getOutput());
            result.put("toolCalls", execResult.getToolCalls());
            result.put("thinking", execResult.getThinking());
            result.put("latencyMs", execResult.getLatencyMs());
        } catch (Exception e) {
            log.error("Agent execution failed", e);
            result.put("error", e.getMessage());
            chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                    ChatMessageEntity.MessageType.SYSTEM, "执行错误: " + e.getMessage(), null));
        }
        return result;
    }

    public Map<String, Object> runAgentStreamPrepare(Long agentId, String input, String threadId) {
        AgentEntity agent = getById(agentId);
        if (threadId == null || threadId.isBlank()) {
            threadId = UUID.randomUUID().toString();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("threadId", threadId);
        result.put("agentId", agentId);
        result.put("agentName", agent.getName());

        chatMessageRepository.save(buildMessage(threadId, agentId,
                ChatMessageEntity.MessageType.USER, input, null));

        return result;
    }

    @Transactional
    public void saveFinalMessage(String threadId, Long agentId, String content) {
        chatMessageRepository.save(buildMessage(threadId, agentId,
                ChatMessageEntity.MessageType.ASSISTANT, content, null));
    }

    public List<ChatMessageEntity> getChatHistory(String threadId) {
        return chatMessageRepository.findByThreadIdOrderByCreatedAtAsc(threadId);
    }

    private ChatMessageEntity buildMessage(String threadId, Long agentId,
                                            ChatMessageEntity.MessageType type,
                                            String content, String toolCalls) {
        ChatMessageEntity msg = new ChatMessageEntity();
        msg.setThreadId(threadId);
        msg.setAgentId(agentId);
        msg.setMessageType(type);
        msg.setContent(content);
        msg.setToolCalls(toolCalls);
        return msg;
    }
}
