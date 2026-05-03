package com.multiagent.v2.config.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallResponse;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolInterceptor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LoggingToolInterceptor extends ToolInterceptor {
    
    @Override
    public String getName() {
        return "logging_tool_interceptor";
    }
    
    @Override
    public ToolCallResponse interceptToolCall(ToolCallRequest request, ToolCallHandler handler) {
        String toolName = request.getToolName();
        long startTime = System.currentTimeMillis();
        
        log.info("[工具调用] >>> 开始执行: {}", toolName);
        log.debug("[工具调用] 参数: {}", request.getArguments());
        
        try {
            ToolCallResponse response = handler.call(request);
            long duration = System.currentTimeMillis() - startTime;
            
            log.info("[工具调用] <<< 执行成功: {} (耗时: {}ms)", toolName, duration);
            
            return response;
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("[工具调用] <<< 执行失败: {} (耗时: {}ms): {}", toolName, duration, e.getMessage(), e);
            
            return ToolCallResponse.of(
                    request.getToolCallId(),
                    request.getToolName(),
                    "工具执行失败: " + e.getMessage()
            );
        }
    }
}
