package com.multiagent.v2.service;

import com.multiagent.v2.config.agent.AgentFactory;
import com.multiagent.v2.dto.HitlApprovalRequest;
import com.multiagent.v2.entity.AgentEntity;
import com.multiagent.v2.repository.AgentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.action.InterruptionMetadata;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class HitlService {

    private final AgentRepository agentRepository;
    private final AgentFactory agentFactory;
    private final AgentService agentService;

    private final ConcurrentHashMap<String, PendingInterruption> pendingInterruptions = new ConcurrentHashMap<>();

    public void registerInterruption(String threadId, Long agentId, InterruptionMetadata metadata) {
        PendingInterruption pending = new PendingInterruption();
        pending.setThreadId(threadId);
        pending.setAgentId(agentId);
        pending.setMetadata(metadata);
        pending.setCreatedAt(System.currentTimeMillis());
        pendingInterruptions.put(threadId, pending);
        log.info("[HITL] 注册中断: threadId={}, agentId={}, toolFeedbacks={}",
                threadId, agentId, metadata.toolFeedbacks().size());
    }

    public PendingInterruption getPendingInterruption(String threadId) {
        return pendingInterruptions.get(threadId);
    }

    public Map<String, Object> processApproval(HitlApprovalRequest request) {
        String threadId = request.getThreadId();
        PendingInterruption pending = pendingInterruptions.get(threadId);

        if (pending == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("error", "未找到待审批的中断: threadId=" + threadId);
            return result;
        }

        try {
            AgentEntity agentEntity = agentRepository.findById(pending.getAgentId())
                    .orElseThrow(() -> new RuntimeException("智能体不存在: " + pending.getAgentId()));
            ChatModel chatModel = agentService.createChatModelForAgent(agentEntity);
            ReactAgent agent = agentFactory.createReactAgent(agentEntity, chatModel);

            InterruptionMetadata originalMetadata = pending.getMetadata();
            InterruptionMetadata.Builder feedbackBuilder = InterruptionMetadata.builder()
                    .nodeId(originalMetadata.node())
                    .state(originalMetadata.state());

            originalMetadata.toolFeedbacks().forEach(toolFeedback -> {
                InterruptionMetadata.ToolFeedback.FeedbackResult feedbackResult =
                        mapDecision(request.getDecision());

                InterruptionMetadata.ToolFeedback.Builder fbBuilder =
                        InterruptionMetadata.ToolFeedback.builder()
                                .id(toolFeedback.getId())
                                .name(toolFeedback.getName())
                                .arguments(toolFeedback.getArguments())
                                .result(feedbackResult);

                if ("edit".equalsIgnoreCase(request.getDecision())
                        && request.getToolName() != null
                        && request.getToolName().equals(toolFeedback.getName())
                        && request.getEditedArguments() != null) {
                    fbBuilder.arguments(request.getEditedArguments());
                }

                if ("reject".equalsIgnoreCase(request.getDecision())
                        && request.getRejectReason() != null) {
                    fbBuilder.description(request.getRejectReason());
                } else if (toolFeedback.getDescription() != null) {
                    fbBuilder.description(toolFeedback.getDescription());
                }

                feedbackBuilder.addToolFeedback(fbBuilder.build());
            });

            InterruptionMetadata approvalMetadata = feedbackBuilder.build();

            RunnableConfig resumeConfig = RunnableConfig.builder()
                    .threadId(threadId)
                    .addHumanFeedback(approvalMetadata)
                    .resume()
                    .build();

            Optional<NodeOutput> finalResult = agent.invokeAndGetOutput("", resumeConfig);

            pendingInterruptions.remove(threadId);

            Map<String, Object> response = new HashMap<>();
            response.put("threadId", threadId);
            response.put("decision", request.getDecision());
            response.put("completed", true);
            if (finalResult.isPresent()) {
                response.put("result", finalResult.get().toString());
            }
            return response;
        } catch (Exception e) {
            log.error("[HITL] 处理审批失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("error", "审批处理失败: " + e.getMessage());
            return result;
        }
    }

    public List<Map<String, Object>> listPendingInterruptions() {
        List<Map<String, Object>> list = new ArrayList<>();
        pendingInterruptions.forEach((threadId, pending) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("threadId", threadId);
            item.put("agentId", pending.getAgentId());
            item.put("createdAt", pending.getCreatedAt());

            List<Map<String, Object>> toolFeedbacks = new ArrayList<>();
            pending.getMetadata().toolFeedbacks().forEach(tf -> {
                Map<String, Object> tfMap = new HashMap<>();
                tfMap.put("name", tf.getName());
                tfMap.put("arguments", tf.getArguments());
                tfMap.put("description", tf.getDescription());
                toolFeedbacks.add(tfMap);
            });
            item.put("toolFeedbacks", toolFeedbacks);
            list.add(item);
        });
        return list;
    }

    private InterruptionMetadata.ToolFeedback.FeedbackResult mapDecision(String decision) {
        return switch (decision.toLowerCase()) {
            case "approve" -> InterruptionMetadata.ToolFeedback.FeedbackResult.APPROVED;
            case "edit" -> InterruptionMetadata.ToolFeedback.FeedbackResult.EDITED;
            case "reject" -> InterruptionMetadata.ToolFeedback.FeedbackResult.REJECTED;
            default -> InterruptionMetadata.ToolFeedback.FeedbackResult.APPROVED;
        };
    }

    public static class PendingInterruption {
        private String threadId;
        private Long agentId;
        private InterruptionMetadata metadata;
        private long createdAt;

        public String getThreadId() { return threadId; }
        public void setThreadId(String threadId) { this.threadId = threadId; }
        public Long getAgentId() { return agentId; }
        public void setAgentId(Long agentId) { this.agentId = agentId; }
        public InterruptionMetadata getMetadata() { return metadata; }
        public void setMetadata(InterruptionMetadata metadata) { this.metadata = metadata; }
        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    }
}
