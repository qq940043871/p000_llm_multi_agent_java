package com.multiagent.v2.config.hook;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.hook.AgentHook;
import com.alibaba.cloud.ai.graph.agent.hook.HookPosition;
import com.alibaba.cloud.ai.graph.agent.hook.HookPositions;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Slf4j
@HookPositions({HookPosition.BEFORE_AGENT, HookPosition.AFTER_AGENT})
public class LoggingAgentHook extends AgentHook {
    
    private static final String START_TIME_KEY = "__agent_start_time__";
    
    @Override
    public String getName() {
        return "logging_agent_hook";
    }
    
    @Override
    public CompletableFuture<Map<String, Object>> beforeAgent(OverAllState state, RunnableConfig config) {
        log.info("[Agent执行] === 开始执行 ===");
        long startTime = System.currentTimeMillis();
        return CompletableFuture.completedFuture(Map.of(START_TIME_KEY, startTime));
    }
    
    @Override
    public CompletableFuture<Map<String, Object>> afterAgent(OverAllState state, RunnableConfig config) {
        Optional<Object> startTimeOpt = state.value(START_TIME_KEY);
        if (startTimeOpt.isPresent()) {
            long startTime = (Long) startTimeOpt.get();
            long duration = System.currentTimeMillis() - startTime;
            log.info("[Agent执行] === 执行完成 === 耗时: {}ms", duration);
        } else {
            log.info("[Agent执行] === 执行完成 ===");
        }
        return CompletableFuture.completedFuture(Map.of());
    }
}
