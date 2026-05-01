package com.multiagent.service;

import cn.hutool.json.JSONUtil;
import com.multiagent.entity.AgentEntity;
import com.multiagent.entity.ToolEntity;
import com.multiagent.repository.ToolRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentExecutorService {

    private final ModelProviderService modelProviderService;
    private final ToolRepository toolRepository;

    public AgentExecutionResult execute(AgentEntity agent, String input, String threadId) {
        long start = System.currentTimeMillis();
        AgentExecutionResult result = new AgentExecutionResult();
        result.setThreadId(threadId);

        try {
            List<Map<String, Object>> toolDefs = resolveToolDefinitions(agent);

            String systemPrompt = buildSystemPrompt(agent);

            Map<String, Object> response = modelProviderService.chat(
                    agent.getProvider(),
                    agent.getModelName(),
                    systemPrompt,
                    input,
                    toolDefs,
                    agent.getTemperature(),
                    agent.getMaxTokens());

            result.setOutput((String) response.getOrDefault("content", ""));
            result.setThinking((String) response.getOrDefault("thinking", ""));
            result.setToolCalls(JSONUtil.toJsonStr(response.getOrDefault("toolCalls", Collections.emptyList())));
            result.setLatencyMs(System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("Agent execution error for agent {}: {}", agent.getId(), e.getMessage(), e);
            result.setOutput("执行异常: " + e.getMessage());
            result.setLatencyMs(System.currentTimeMillis() - start);
            throw new RuntimeException("智能体执行失败: " + e.getMessage(), e);
        }

        return result;
    }

    public Flux<String> executeStream(AgentEntity agent, String input, String threadId) {
        try {
            List<Map<String, Object>> toolDefs = resolveToolDefinitions(agent);
            String systemPrompt = buildSystemPrompt(agent);

            return modelProviderService.chatStream(
                    agent.getProvider(),
                    agent.getModelName(),
                    systemPrompt,
                    input,
                    toolDefs,
                    agent.getTemperature(),
                    agent.getMaxTokens());
        } catch (Exception e) {
            log.error("Agent stream execution error for agent {}: {}", agent.getId(), e.getMessage(), e);
            return Flux.just("执行异常: " + e.getMessage());
        }
    }

    private List<Map<String, Object>> resolveToolDefinitions(AgentEntity agent) {
        List<Map<String, Object>> toolDefs = new ArrayList<>();
        if (agent.getToolIds() == null || agent.getToolIds().isBlank()) {
            return toolDefs;
        }

        List<Long> toolIds = JSONUtil.toList(agent.getToolIds(), Long.class);
        List<ToolEntity> tools = toolRepository.findByIdIn(toolIds);

        for (ToolEntity tool : tools) {
            Map<String, Object> def = new LinkedHashMap<>();
            def.put("name", tool.getFunctionName() != null ? tool.getFunctionName() : tool.getName());
            def.put("description", tool.getDescription());
            if (tool.getInputSchema() != null && !tool.getInputSchema().isBlank()) {
                def.put("parameters", JSONUtil.parseObj(tool.getInputSchema()));
            }
            toolDefs.add(def);
        }
        return toolDefs;
    }

    private String buildSystemPrompt(AgentEntity agent) {
        StringBuilder sb = new StringBuilder();
        if (agent.getPersona() != null && !agent.getPersona().isBlank()) {
            sb.append("角色: ").append(agent.getPersona()).append("\n\n");
        }
        if (agent.getSystemPrompt() != null && !agent.getSystemPrompt().isBlank()) {
            sb.append(agent.getSystemPrompt());
        }
        return sb.toString();
    }

    @Data
    public static class AgentExecutionResult {
        private String threadId;
        private String output;
        private String thinking;
        private String toolCalls;
        private long latencyMs;
    }
}
