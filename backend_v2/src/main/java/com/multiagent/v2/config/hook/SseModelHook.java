package com.multiagent.v2.config.hook;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.hook.HookPosition;
import com.alibaba.cloud.ai.graph.agent.hook.HookPositions;
import com.alibaba.cloud.ai.graph.agent.hook.ModelHook;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@HookPositions({HookPosition.BEFORE_MODEL, HookPosition.AFTER_MODEL})
public class SseModelHook extends ModelHook {

    private final SseEmitter emitter;
    private final String agentName;
    private final Long agentId;
    private final AtomicInteger modelCallCount = new AtomicInteger(0);
    private final List<String> thinkingSteps = Arrays.asList(
        "正在分析用户意图，理解问题核心...",
        "正在检索相关知识，组织推理链条...",
        "正在评估可用工具，规划执行步骤...",
        "正在整合信息，生成完整响应...",
        "正在进行推理迭代，优化回答质量..."
    );

    public SseModelHook(SseEmitter emitter, String agentName, Long agentId) {
        this.emitter = emitter;
        this.agentName = agentName;
        this.agentId = agentId;
    }

    @Override
    public String getName() {
        return "sse_model_hook";
    }

    @Override
    public CompletableFuture<Map<String, Object>> beforeModel(OverAllState state, RunnableConfig config) {
        int callCount = modelCallCount.incrementAndGet();
        log.info("[SSE Model Hook] Agent {} 开始第 {} 次模型调用", agentName, callCount);

        // 发送思考开始事件
        String thinkingContent = getThinkingStep(callCount);
        sendEvent("thinking", Map.of(
                "agentId", agentId,
                "agentName", agentName,
                "content", thinkingContent,
                "step", callCount,
                "type", "thinking_start"
        ));

        return CompletableFuture.completedFuture(Map.of());
    }

    @Override
    public CompletableFuture<Map<String, Object>> afterModel(OverAllState state, RunnableConfig config) {
        int callCount = modelCallCount.get();
        log.info("[SSE Model Hook] Agent {} 第 {} 次模型调用完成", agentName, callCount);

        // 提取最新的助手消息
        Optional<Object> messagesOpt = state.value("messages");
        if (messagesOpt.isPresent()) {
            Object messages = messagesOpt.get();
            if (messages instanceof List) {
                List<?> messageList = (List<?>) messages;
                if (!messageList.isEmpty()) {
                    Object lastMessage = messageList.get(messageList.size() - 1);
                    if (lastMessage instanceof AssistantMessage) {
                        String text = ((AssistantMessage) lastMessage).getText();
                        log.debug("[SSE Model Hook] 助手消息: {}", text != null && text.length() > 200 ? text.substring(0, 200) + "..." : text);

                        // 发送思考完成/推理结果的缩略展示
                        if (text != null && !text.isBlank()) {
                            String preview = text.length() > 100 ? text.substring(0, 100) + "..." : text;
                            sendEvent("thinking", Map.of(
                                    "agentId", agentId,
                                    "agentName", agentName,
                                    "content", "推理完成，正在整理结果: " + preview,
                                    "step", callCount,
                                    "type", "thinking_progress"
                            ));
                        }
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(Map.of());
    }

    private String getThinkingStep(int callCount) {
        int index = (callCount - 1) % thinkingSteps.size();
        return thinkingSteps.get(index);
    }

    private void sendEvent(String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event()
                    .name(eventName)
                    .data(cn.hutool.json.JSONUtil.toJsonStr(data)));
        } catch (Exception e) {
            log.error("[SSE Model Hook] 发送事件失败: {}", eventName, e);
        }
    }
}
