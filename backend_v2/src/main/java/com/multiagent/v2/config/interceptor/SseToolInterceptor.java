package com.multiagent.v2.config.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallResponse;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@Slf4j
public class SseToolInterceptor extends ToolInterceptor {

    private final SseEmitter emitter;
    private final String agentName;
    private final Long agentId;

    public SseToolInterceptor(SseEmitter emitter, String agentName, Long agentId) {
        this.emitter = emitter;
        this.agentName = agentName;
        this.agentId = agentId;
    }

    @Override
    public String getName() {
        return "sse_tool_interceptor";
    }

    @Override
    public ToolCallResponse interceptToolCall(ToolCallRequest request, ToolCallHandler handler) {
        String toolName = request.getToolName();
        long startTime = System.currentTimeMillis();

        log.info("[SSE Tool Interceptor] >>> Agent {} 开始调用工具: {}", agentName, toolName);

        // 发送工具调用开始事件
        sendEvent("tool-call-start", Map.of(
                "agentId", agentId,
                "agentName", agentName,
                "toolName", toolName,
                "arguments", request.getArguments()
        ));

        try {
            ToolCallResponse response = handler.call(request);
            long duration = System.currentTimeMillis() - startTime;

            log.info("[SSE Tool Interceptor] <<< 工具调用成功: {} (耗时: {}ms)", toolName, duration);

            // 发送工具调用成功事件
            sendEvent("tool-call-end", Map.of(
                    "agentId", agentId,
                    "agentName", agentName,
                    "toolName", toolName,
                    "result", response.getResult(),
                    "duration", duration,
                    "status", "success"
            ));

            return response;
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("[SSE Tool Interceptor] <<< 工具调用失败: {} (耗时: {}ms): {}", toolName, duration, e.getMessage(), e);

            // 发送工具调用失败事件
            sendEvent("tool-call-error", Map.of(
                    "agentId", agentId,
                    "agentName", agentName,
                    "toolName", toolName,
                    "error", e.getMessage(),
                    "duration", duration,
                    "status", "error"
            ));

            return ToolCallResponse.of(
                    request.getToolCallId(),
                    request.getToolName(),
                    "工具执行失败: " + e.getMessage()
            );
        }
    }

    private void sendEvent(String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event()
                    .name(eventName)
                    .data(cn.hutool.json.JSONUtil.toJsonStr(data)));
        } catch (Exception e) {
            log.error("[SSE Tool Interceptor] 发送事件失败: {}", eventName, e);
        }
    }
}
