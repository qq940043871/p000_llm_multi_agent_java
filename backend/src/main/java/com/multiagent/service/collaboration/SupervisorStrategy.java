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
public class SupervisorStrategy {

    private final AgentRepository agentRepository;
    private final AgentExecutorService agentExecutorService;

    public Map<String, Object> execute(WorkspaceEntity workspace, String input, String threadId) {
        long start = System.currentTimeMillis();
        List<Map<String, Object>> traces = new ArrayList<>();

        List<AgentEntity> agents = resolveAgents(workspace);
        if (agents.isEmpty()) {
            throw new RuntimeException("工作空间未绑定任何智能体");
        }

        AgentEntity supervisor = agents.get(0);
        List<AgentEntity> subAgents = agents.subList(1, agents.size());

        String planningPrompt = buildPlanningPrompt(input, subAgents);
        AgentExecutorService.AgentExecutionResult planResult =
                agentExecutorService.execute(supervisor, planningPrompt, threadId + "-plan");

        Map<String, Object> planTrace = new HashMap<>();
        planTrace.put("step", "supervisor_planning");
        planTrace.put("agentName", supervisor.getName());
        planTrace.put("plan", planResult.getOutput());
        traces.add(planTrace);

        List<String> subResults = new ArrayList<>();
        for (int i = 0; i < subAgents.size(); i++) {
            AgentEntity subAgent = subAgents.get(i);
            String subPrompt = "主管指令:\n" + planResult.getOutput() + "\n\n用户问题:\n" + input;
            AgentExecutorService.AgentExecutionResult subResult =
                    agentExecutorService.execute(subAgent, subPrompt, threadId + "-sub" + i);

            subResults.add(subResult.getOutput());

            Map<String, Object> subTrace = new HashMap<>();
            subTrace.put("step", "sub_agent_execution");
            subTrace.put("agentId", subAgent.getId());
            subTrace.put("agentName", subAgent.getName());
            subTrace.put("output", subResult.getOutput());
            subTrace.put("latencyMs", subResult.getLatencyMs());
            traces.add(subTrace);
        }

        String synthesisPrompt = buildSynthesisPrompt(input, subResults, subAgents);
        AgentExecutorService.AgentExecutionResult synthesisResult =
                agentExecutorService.execute(supervisor, synthesisPrompt, threadId + "-synthesis");

        Map<String, Object> synthTrace = new HashMap<>();
        synthTrace.put("step", "supervisor_synthesis");
        synthTrace.put("agentName", supervisor.getName());
        synthTrace.put("output", synthesisResult.getOutput());
        traces.add(synthTrace);

        Map<String, Object> response = new HashMap<>();
        response.put("output", synthesisResult.getOutput());
        response.put("traces", traces);
        response.put("durationMs", System.currentTimeMillis() - start);
        response.put("mode", "SUPERVISOR");
        return response;
    }

    private String buildPlanningPrompt(String input, List<AgentEntity> subAgents) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是主管智能体，负责协调子智能体完成任务。\n\n");
        sb.append("可用子智能体:\n");
        for (AgentEntity agent : subAgents) {
            sb.append("- ").append(agent.getName());
            if (agent.getPersona() != null) sb.append(": ").append(agent.getPersona());
            sb.append("\n");
        }
        sb.append("\n用户问题: ").append(input);
        sb.append("\n\n请制定执行计划，说明每个子智能体需要完成的具体任务。");
        return sb.toString();
    }

    private String buildSynthesisPrompt(String originalInput, List<String> subResults, List<AgentEntity> subAgents) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是主管智能体，负责整合子智能体的执行结果。\n\n");
        sb.append("原始问题: ").append(originalInput).append("\n\n");
        sb.append("子智能体执行结果:\n");
        for (int i = 0; i < subResults.size(); i++) {
            sb.append("### ").append(subAgents.get(i).getName()).append(":\n");
            sb.append(subResults.get(i)).append("\n\n");
        }
        sb.append("请综合以上结果，给出最终回答。");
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
