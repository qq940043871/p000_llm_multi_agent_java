package com.multiagent.service.collaboration;

import com.multiagent.entity.AgentEntity;
import com.multiagent.entity.WorkspaceEntity;
import com.multiagent.repository.AgentRepository;
import com.multiagent.service.AgentExecutorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class SequentialStrategy {

    private final AgentRepository agentRepository;
    private final AgentExecutorService agentExecutorService;

    public Map<String, Object> execute(WorkspaceEntity workspace, String input, String threadId) {
        long start = System.currentTimeMillis();
        List<Map<String, Object>> traces = new ArrayList<>();

        List<AgentEntity> agents = resolveAgents(workspace);
        if (agents.isEmpty()) {
            throw new RuntimeException("工作空间未绑定任何智能体");
        }

        String currentInput = input;
        String finalOutput = "";

        for (int i = 0; i < agents.size(); i++) {
            AgentEntity agent = agents.get(i);
            log.info("Sequential step {}/{}: agent={}", i + 1, agents.size(), agent.getName());

            String stepPrompt = currentInput;
            if (i > 0) {
                stepPrompt = "前一步骤的输出:\n" + currentInput + "\n\n请基于以上内容继续处理。";
            }

            AgentExecutorService.AgentExecutionResult result =
                    agentExecutorService.execute(agent, stepPrompt, threadId + "-step" + i);

            Map<String, Object> trace = new HashMap<>();
            trace.put("step", i + 1);
            trace.put("agentId", agent.getId());
            trace.put("agentName", agent.getName());
            trace.put("output", result.getOutput());
            trace.put("latencyMs", result.getLatencyMs());
            traces.add(trace);

            currentInput = result.getOutput();
            finalOutput = result.getOutput();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("output", finalOutput);
        response.put("traces", traces);
        response.put("durationMs", System.currentTimeMillis() - start);
        response.put("mode", "SEQUENTIAL");
        response.put("totalSteps", agents.size());
        return response;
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
