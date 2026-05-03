package com.multiagent.v2.config.hook;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.hook.AgentHook;
import com.alibaba.cloud.ai.graph.agent.hook.HookPosition;
import com.alibaba.cloud.ai.graph.agent.hook.HookPositions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@HookPositions({HookPosition.BEFORE_AGENT, HookPosition.AFTER_AGENT})
public class SseAgentHook extends AgentHook {

    private final SseEmitter emitter;
    private final String agentName;
    private final Long agentId;

    public SseAgentHook(SseEmitter emitter, String agentName, Long agentId) {
        this.emitter = emitter;
        this.agentName = agentName;
        this.agentId = agentId;
    }

    @Override
    public String getName() {
        return "sse_agent_hook";
    }

    @Override
    public CompletableFuture<Map<String, Object>> beforeAgent(OverAllState state, RunnableConfig config) {
        log.info("[SSE Agent Hook] Agent {} 开始执行", agentName);
        sendEvent("agent-start", Map.of(
                "agentId", agentId,
                "agentName", agentName,
                "status", "executing"
        ));
        return CompletableFuture.completedFuture(Map.of());
    }

    @Override
    public CompletableFuture<Map<String, Object>> afterAgent(OverAllState state, RunnableConfig config) {
        log.info("[SSE Agent Hook] Agent {} 执行完成", agentName);
        sendEvent("agent-end", Map.of(
                "agentId", agentId,
                "agentName", agentName,
                "status", "completed"
        ));
        return CompletableFuture.completedFuture(Map.of());
    }

    private void sendEvent(String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event()
                    .name(eventName)
                    .data(cn.hutool.json.JSONUtil.toJsonStr(data)));
        } catch (Exception e) {
            log.error("[SSE Agent Hook] 发送事件失败: {}", eventName, e);
        }
    }
}
