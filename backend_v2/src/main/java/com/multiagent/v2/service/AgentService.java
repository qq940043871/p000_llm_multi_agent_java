package com.multiagent.v2.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.common.exception.ForbiddenException;
import com.multiagent.v2.common.result.PageResult;
import com.multiagent.v2.config.agent.AgentFactory;
import com.multiagent.v2.dto.AgentDTO;
import com.multiagent.v2.entity.AgentEntity;
import com.multiagent.v2.entity.ChatMessageEntity;
import com.multiagent.v2.entity.ModelConfigEntity;
import com.multiagent.v2.repository.AgentRepository;
import com.multiagent.v2.repository.ChatMessageRepository;
import com.multiagent.v2.repository.ModelConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;

import java.io.IOException;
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
    private final AgentFactory agentFactory;
    private final ChatModel chatModel;
    private final ModelConfigRepository modelConfigRepository;

    public PageResult<AgentEntity> list(int page, int size, String keyword) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AgentEntity> result;
        if (keyword != null && !keyword.isBlank()) {
            result = agentRepository.searchByKeyword(keyword, pageRequest);
        } else {
            result = agentRepository.findByStatusNot(BaseEntity.Status.DELETED, pageRequest);
        }
        return new PageResult<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public AgentEntity getById(Long id) {
        return agentRepository.findById(id)
                .filter(a -> a.getStatus() != BaseEntity.Status.DELETED)
                .orElseThrow(() -> new RuntimeException("智能体不存在: " + id));
    }

    @Transactional
    public AgentEntity create(AgentDTO dto) {
        AgentEntity entity = new AgentEntity();
        BeanUtil.copyProperties(dto, entity, "toolIds", "skillIds", "type");
        entity.setType(dto.getType() != null ? AgentEntity.AgentType.valueOf(dto.getType()) : AgentEntity.AgentType.REACT);
        if (dto.getToolIds() != null) {
            entity.setToolIds(JSONUtil.toJsonStr(dto.getToolIds()));
        }
        if (dto.getSkillIds() != null) {
            entity.setSkillIds(JSONUtil.toJsonStr(dto.getSkillIds()));
        }
        entity.setVersion("2.0.0");
        return agentRepository.save(entity);
    }

    @Transactional
    public AgentEntity update(Long id, AgentDTO dto) {
        AgentEntity entity = getById(id);
        BeanUtil.copyProperties(dto, entity, "id", "createdAt", "createdBy", "toolIds", "skillIds", "type", "status");
        if (dto.getType() != null) {
            entity.setType(AgentEntity.AgentType.valueOf(dto.getType()));
        }
        if (dto.getToolIds() != null) {
            entity.setToolIds(JSONUtil.toJsonStr(dto.getToolIds()));
        }
        if (dto.getSkillIds() != null) {
            entity.setSkillIds(JSONUtil.toJsonStr(dto.getSkillIds()));
        }
        return agentRepository.save(entity);
    }

    @Transactional
    public AgentEntity copy(Long id) {
        AgentEntity source = getById(id);
        AgentEntity copy = new AgentEntity();
        BeanUtil.copyProperties(source, copy, "id", "createdAt", "updatedAt");
        copy.setName(source.getName() + " (副本)");
        copy.setVersion("2.0.0");
        return agentRepository.save(copy);
    }

    @Transactional
    public void delete(Long id) {
        AgentEntity entity = getById(id);
        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            throw new ForbiddenException("默认智能体不允许删除: " + entity.getName());
        }
        entity.setStatus(BaseEntity.Status.DELETED);
        agentRepository.save(entity);
    }

    @Transactional
    public void toggleStatus(Long id) {
        AgentEntity entity = getById(id);
        entity.setStatus(entity.getStatus() == BaseEntity.Status.ENABLED
                ? BaseEntity.Status.DISABLED
                : BaseEntity.Status.ENABLED);
        agentRepository.save(entity);
    }

    public ChatModel createChatModelForAgent(AgentEntity agent) {
        if (agent.getModelConfigId() != null && !agent.getModelConfigId().isBlank()) {
            try {
                Long modelConfigId = Long.parseLong(agent.getModelConfigId());
                ModelConfigEntity modelConfig = modelConfigRepository.findById(modelConfigId)
                        .filter(m -> m.getStatus() != BaseEntity.Status.DELETED)
                        .orElse(null);
                
                if (modelConfig != null && modelConfig.getEnabled()) {
                    String modelName = agent.getModelName() != null 
                            ? agent.getModelName() 
                            : agentFactory.getDefaultModelName(modelConfig);
                    return agentFactory.createChatModel(
                            modelConfig, 
                            modelName, 
                            agent.getTemperature(), 
                            agent.getMaxTokens()
                    );
                }
            } catch (NumberFormatException e) {
                log.warn("Invalid modelConfigId format: {}", agent.getModelConfigId());
            }
        }
        log.warn("Using default ChatModel for agent: {}", agent.getName());
        return chatModel;
    }

    public Map<String, Object> runAgent(Long agentId, String input, String threadId) {
        AgentEntity agent = getById(agentId);
        if (threadId == null || threadId.isBlank()) {
            threadId = UUID.randomUUID().toString();
        }
        String finalThreadId = threadId;

        log.info("[Agent执行] 开始执行 agentId={}, agentName={}, threadId={}, inputLength={}", 
                agentId, agent.getName(), finalThreadId, input.length());
        log.debug("[Agent执行] 输入内容: {}", input.length() > 500 ? input.substring(0, 500) + "..." : input);

        chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                ChatMessageEntity.MessageType.USER, input, null));

        Map<String, Object> result = new HashMap<>();
        result.put("threadId", finalThreadId);
        result.put("agentId", agentId);
        result.put("agentName", agent.getName());

        try {
            long start = System.currentTimeMillis();

            ChatModel agentChatModel = createChatModelForAgent(agent);
            log.info("[Agent执行] ChatModel创建完成, modelClass={}", agentChatModel.getClass().getSimpleName());

            ReactAgent reactAgent = agentFactory.createReactAgent(agent, agentChatModel);
            log.info("[Agent执行] ReactAgent创建完成, 开始调用call方法");

            var response = reactAgent.call(input);
            String output = response != null ? response.getText() : "";
            long latencyMs = System.currentTimeMillis() - start;

            log.info("[Agent执行] 执行完成, agentId={}, latencyMs={}, outputLength={}", 
                    agentId, latencyMs, output != null ? output.length() : 0);
            log.debug("[Agent执行] 输出内容: {}", output != null && output.length() > 500 
                    ? output.substring(0, 500) + "..." : output);

            chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                    ChatMessageEntity.MessageType.ASSISTANT, output, null));

            result.put("output", output);
            result.put("latencyMs", latencyMs);
        } catch (Exception e) {
            log.error("[Agent执行] 执行失败, agentId={}, agentName={}, error={}", 
                    agentId, agent.getName(), e.getMessage(), e);
            result.put("error", e.getMessage());
            chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                    ChatMessageEntity.MessageType.SYSTEM, "执行错误: " + e.getMessage(), null));
        }
        return result;
    }

    public List<ChatMessageEntity> getChatHistory(String threadId) {
        return chatMessageRepository.findByThreadIdOrderByCreatedAtAsc(threadId);
    }

    public void streamAgent(Long agentId, String input, String threadId, SseEmitter emitter) {
        AgentEntity agent = getById(agentId);
        if (threadId == null || threadId.isBlank()) {
            threadId = UUID.randomUUID().toString();
        }
        String finalThreadId = threadId;

        log.info("[Agent流式] 开始流式执行 agentId={}, agentName={}, threadId={}, inputLength={}", 
                agentId, agent.getName(), finalThreadId, input.length());
        log.debug("[Agent流式] 输入内容: {}", input.length() > 500 ? input.substring(0, 500) + "..." : input);

        chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                ChatMessageEntity.MessageType.USER, input, null));

        StringBuilder fullOutput = new StringBuilder();
        try {
            emitter.send(SseEmitter.event()
                    .name("meta")
                    .data("{\"threadId\":\"" + finalThreadId + "\",\"agentId\":" + agentId
                            + ",\"agentName\":\"" + agent.getName() + "\"}"));

            long start = System.currentTimeMillis();
            ChatModel agentChatModel = createChatModelForAgent(agent);
            log.info("[Agent流式] ChatModel创建完成, modelClass={}", agentChatModel.getClass().getSimpleName());
        
        // 创建 ReactAgent
        ReactAgent reactAgent = agentFactory.createReactAgent(agent, agentChatModel, null, null);
            log.info("[Agent流式] ReactAgent创建完成, 开始调用call方法");
            
            var response = reactAgent.call(input);
            String output = response != null ? response.getText() : "";
            
            log.info("[Agent流式] 同步调用完成, outputLength={}", output != null ? output.length() : 0);
            log.debug("[Agent流式] 输出内容: {}", output != null && output.length() > 500 
                    ? output.substring(0, 500) + "..." : output);
            
            // 将输出分成模拟的流式块发送
            if (output != null && !output.isBlank()) {
                int chunkSize = 20;
                for (int i = 0; i < output.length(); i += chunkSize) {
                    int end = Math.min(i + chunkSize, output.length());
                    String chunk = output.substring(i, end);
                    emitter.send(SseEmitter.event()
                            .name("chunk")
                            .data(chunk));
                    Thread.sleep(30); // 模拟网络延迟
                }
                fullOutput.append(output);
            }
            
            long latencyMs = System.currentTimeMillis() - start;

            log.info("[Agent流式] 全部完成, agentId={}, latencyMs={}, totalOutputLength={}", 
                    agentId, latencyMs, fullOutput.length());

            emitter.send(SseEmitter.event()
                    .name("done")
                    .data("{\"threadId\":\"" + finalThreadId + "\",\"latencyMs\":" + latencyMs + "}"));

            chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                    ChatMessageEntity.MessageType.ASSISTANT, fullOutput.toString(), null));
        } catch (Exception e) {
            log.error("[Agent流式] 执行失败, agentId={}, agentName={}, error={}", 
                    agentId, agent.getName(), e.getMessage(), e);
            try {
                emitter.send(SseEmitter.event()
                        .name("error")
                        .data(e.getMessage() != null ? e.getMessage() : "Unknown error"));
            } catch (IOException ex) {
                log.error("[Agent流式] 发送错误事件失败", ex);
            }
            chatMessageRepository.save(buildMessage(finalThreadId, agentId,
                    ChatMessageEntity.MessageType.SYSTEM, "执行错误: " + e.getMessage(), null));
        }
    }
    
    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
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
