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
public class RoutingStrategy {

    private final AgentRepository agentRepository;
    private final AgentExecutorService agentExecutorService;

    public Map<String, Object> execute(WorkspaceEntity workspace, String input, String threadId) {
        long start = System.currentTimeMillis();
        List<Map<String, Object>> traces = new ArrayList<>();

        List<AgentEntity> agents = resolveAgents(workspace);
        if (agents.isEmpty()) {
            throw new RuntimeException("工作空间未绑定任何智能体");
        }

        AgentEntity selectedAgent = agents.get(0);
        String intentAnalysis = "";

        if (agents.size() > 1) {
            AgentExecutorService.AgentExecutionResult intentResult = agentExecutorService.execute(
                    agents.get(0), "请判断以下用户问题最适合由哪个角色处理。可选角色: " +
                    agents.stream().map(a -> a.getName() + "(" + (a.getPersona() != null ? a.getPersona() : "通用") + ")")
                            .reduce((a, b) -> a + ", " + b).orElse("") +
                    "\n\n用户问题: " + input + "\n\n请只回答最适合的角色名称", threadId + "-routing");
            intentAnalysis = intentResult.getOutput();

            for (AgentEntity agent : agents) {
                if (intentAnalysis.contains(agent.getName())) {
                    selectedAgent = agent;
                    break;
                }
            }

            Map<String, Object> routingTrace = new HashMap<>();
            routingTrace.put("step", "intent_routing");
            routingTrace.put("analysis", intentAnalysis);
            routingTrace.put("selectedAgent", selectedAgent.getName());
            traces.add(routingTrace);
        }

        AgentExecutorService.AgentExecutionResult result = agentExecutorService.execute(selectedAgent, input, threadId);

        Map<String, Object> agentTrace = new HashMap<>();
        agentTrace.put("step", "agent_execution");
        agentTrace.put("agentId", selectedAgent.getId());
        agentTrace.put("agentName", selectedAgent.getName());
        agentTrace.put("latencyMs", result.getLatencyMs());
        traces.add(agentTrace);

        Map<String, Object> response = new HashMap<>();
        response.put("output", result.getOutput());
        response.put("traces", traces);
        response.put("toolCalls", result.getToolCalls());
        response.put("durationMs", System.currentTimeMillis() - start);
        response.put("mode", "ROUTING");
        return response;
    }

    private List<AgentEntity> resolveAgents(WorkspaceEntity workspace) {
        List<AgentEntity> agents = new ArrayList<>();
        if (workspace.getAgentBindings() == null || workspace.getAgentBindings().isBlank()) {
            return agents;
        }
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
