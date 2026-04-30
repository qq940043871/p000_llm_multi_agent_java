package com.multiagent.service.collaboration;

import com.multiagent.entity.AgentEntity;
import com.multiagent.entity.WorkspaceEntity;
import com.multiagent.repository.AgentRepository;
import com.multiagent.service.AgentExecutorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class ParallelStrategy {

    private final AgentRepository agentRepository;
    private final AgentExecutorService agentExecutorService;
    private final ExecutorService executorService = Executors.newFixedThreadPool(10);

    public Map<String, Object> execute(WorkspaceEntity workspace, String input, String threadId) {
        long start = System.currentTimeMillis();
        List<Map<String, Object>> traces = new ArrayList<>();

        List<AgentEntity> agents = resolveAgents(workspace);
        if (agents.isEmpty()) {
            throw new RuntimeException("工作空间未绑定任何智能体");
        }

        List<Future<AgentExecutorService.AgentExecutionResult>> futures = new ArrayList<>();
        for (int i = 0; i < agents.size(); i++) {
            AgentEntity agent = agents.get(i);
            final int index = i;
            futures.add(executorService.submit(() -> {
                log.info("Parallel execution agent {}: {}", index, agent.getName());
                return agentExecutorService.execute(agent, input, threadId + "-parallel" + index);
            }));
        }

        List<String> outputs = new ArrayList<>();
        for (int i = 0; i < futures.size(); i++) {
            try {
                AgentExecutorService.AgentExecutionResult result = futures.get(i).get(30, TimeUnit.SECONDS);
                outputs.add(result.getOutput());

                Map<String, Object> trace = new HashMap<>();
                trace.put("agentId", agents.get(i).getId());
                trace.put("agentName", agents.get(i).getName());
                trace.put("output", result.getOutput());
                trace.put("latencyMs", result.getLatencyMs());
                traces.add(trace);
            } catch (Exception e) {
                log.error("Parallel execution failed for agent {}", agents.get(i).getName(), e);
                Map<String, Object> trace = new HashMap<>();
                trace.put("agentId", agents.get(i).getId());
                trace.put("agentName", agents.get(i).getName());
                trace.put("error", e.getMessage());
                traces.add(trace);
            }
        }

        String summary = aggregateResults(outputs, agents);

        Map<String, Object> response = new HashMap<>();
        response.put("output", summary);
        response.put("traces", traces);
        response.put("durationMs", System.currentTimeMillis() - start);
        response.put("mode", "PARALLEL");
        return response;
    }

    private String aggregateResults(List<String> outputs, List<AgentEntity> agents) {
        StringBuilder sb = new StringBuilder();
        sb.append("## 并行执行结果汇总\n\n");
        for (int i = 0; i < outputs.size(); i++) {
            sb.append("### ").append(agents.get(i).getName()).append("\n");
            sb.append(outputs.get(i)).append("\n\n");
        }
        return sb.toString();
    }

    private List<AgentEntity> resolveAgents(WorkspaceEntity workspace) {
        List<AgentEntity> agents = new ArrayList<>();
        if (workspace.getAgentBindings() == null || workspace.getAgentBindings().isBlank()) return agents;
        try {
            cn.hutool.json.JSONArray bindings = cn.hutool.json.JSONUtil.parseArray(workspace.getAgentBindings());
            for (int i = 0; i < bindings.size(); i++) {
                cn.hutool.json.JSONObject binding = bindings.getJSONObject(i);
                Long agentId = binding.getLong("agentId");
                if (agentId != null) {
                    agentRepository.findById(agentId).ifPresent(agents::add);
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse agent bindings", e);
        }
        return agents;
    }
}
