package com.multiagent.v2.config.hook;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.hook.HookPosition;
import com.alibaba.cloud.ai.graph.agent.hook.HookPositions;
import com.alibaba.cloud.ai.graph.agent.hook.ModelHook;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@HookPositions({HookPosition.BEFORE_MODEL, HookPosition.AFTER_MODEL})
public class LoggingModelHook extends ModelHook {
    
    private static final String CALL_COUNT_KEY = "__model_call_count__";
    private static final String TOTAL_TIME_KEY = "__total_model_time__";
    private static final String START_TIME_KEY = "__call_start_time__";
    
    @Override
    public String getName() {
        return "logging_model_hook";
    }
    
    @Override
    public CompletableFuture<Map<String, Object>> beforeModel(OverAllState state, RunnableConfig config) {
        int currentCount = config.context().containsKey(CALL_COUNT_KEY) 
                ? (int) config.context().get(CALL_COUNT_KEY) : 0;
        
        log.info("[模型调用] --- 第 {} 次调用 ---", currentCount + 1);
        
        long startTime = System.currentTimeMillis();
        config.context().put(START_TIME_KEY, startTime);
        
        return CompletableFuture.completedFuture(Map.of());
    }
    
    @Override
    public CompletableFuture<Map<String, Object>> afterModel(OverAllState state, RunnableConfig config) {
        int currentCount = config.context().containsKey(CALL_COUNT_KEY) 
                ? (int) config.context().get(CALL_COUNT_KEY) : 0;
        
        int newCount = currentCount + 1;
        config.context().put(CALL_COUNT_KEY, newCount);
        
        if (config.context().containsKey(START_TIME_KEY)) {
            long startTime = (long) config.context().get(START_TIME_KEY);
            long duration = System.currentTimeMillis() - startTime;
            
            long totalTime = config.context().containsKey(TOTAL_TIME_KEY) 
                    ? (long) config.context().get(TOTAL_TIME_KEY) : 0L;
            long newTotalTime = totalTime + duration;
            config.context().put(TOTAL_TIME_KEY, newTotalTime);
            
            log.info("[模型调用] 第 {} 次调用完成: 耗时 {}ms, 累计 {} 次, 总耗时 {}ms, 平均 {}ms", 
                    newCount, duration, newCount, newTotalTime, newTotalTime / newCount);
        }
        
        return CompletableFuture.completedFuture(Map.of());
    }
}
