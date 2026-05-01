package com.multiagent.v2.service.collaboration;

import cn.hutool.json.JSONUtil;
import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.config.agent.AgentFactory;
import com.multiagent.v2.entity.AgentEntity;
import com.multiagent.v2.entity.ModelConfigEntity;
import com.multiagent.v2.entity.WorkspaceEntity;
import com.multiagent.v2.repository.AgentRepository;
import com.multiagent.v2.repository.ModelConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.agent.Agent;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.SequentialAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.ParallelAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.LoopAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.LlmRoutingAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.loop.CountLoopStrategy;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class CollaborationEngineImpl implements CollaborationEngine {

    private final AgentRepository agentRepository;
    private final AgentFactory agentFactory;
    private final ChatModel chatModel;
    private final ModelConfigRepository modelConfigRepository;

    @Override
    public Map<String, Object> execute(WorkspaceEntity workspace, String input, String threadId) {
        log.info("[协作引擎] 开始执行 workspace={}, mode={}, threadId={}, inputLength={}", 
                workspace.getName(), workspace.getMode(), threadId, input.length());
        log.debug("[协作引擎] 输入内容: {}", input.length() > 500 ? input.substring(0, 500) + "..." : input);
        long start = System.currentTimeMillis();
        List<Map<String, Object>> traces = new ArrayList<>();

        List<AgentEntity> agents = resolveAgents(workspace);
        if (agents.isEmpty()) {
            throw new RuntimeException("工作空间未绑定任何智能体");
        }
        log.info("[协作引擎] 解析到{}个智能体: {}", agents.size(), 
                agents.stream().map(AgentEntity::getName).collect(Collectors.joining(", ")));

        Map<String, Object> result;
        switch (workspace.getMode()) {
            case SEQUENTIAL:
                result = executeSequential(agents, input, threadId, traces);
                break;
            case PARALLEL:
                result = executeParallel(agents, input, threadId, traces);
                break;
            case ROUTING:
                result = executeRouting(agents, input, threadId, traces);
                break;
            case LOOP:
                result = executeLoop(agents, input, threadId, traces);
                break;
            case SUPERVISOR:
                result = executeSupervisor(agents, input, threadId, traces);
                break;
            default:
                throw new IllegalArgumentException("Unknown collaboration mode: " + workspace.getMode());
        }

        result.put("durationMs", System.currentTimeMillis() - start);
        result.put("mode", workspace.getMode().name());
        result.put("traces", traces);
        log.info("[协作引擎] 执行完成, mode={}, durationMs={}, outputLength={}", 
                workspace.getMode(), result.get("durationMs"), 
                result.get("output") != null ? result.get("output").toString().length() : 0);
        log.debug("[协作引擎] 输出内容: {}", result.get("output") != null && result.get("output").toString().length() > 500 
                ? result.get("output").toString().substring(0, 500) + "..." : result.get("output"));
        return result;
    }

    private Map<String, Object> executeSequential(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces) {
        log.info("[顺序模式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a)))
                .collect(Collectors.toList());

        SequentialAgent sequentialAgent = SequentialAgent.builder()
                .name("sequential_workflow")
                .description("顺序执行工作流")
                .subAgents(reactAgents)
                .build();

        try {
            log.info("[顺序模式] 开始调用SequentialAgent.invoke");
            Optional<OverAllState> stateOpt = sequentialAgent.invoke(input);
            String output = extractOutputFromState(stateOpt);
            log.info("[顺序模式] 执行完成, outputLength={}", output != null ? output.length() : 0);
            log.debug("[顺序模式] 输出内容: {}", output != null && output.length() > 500 
                    ? output.substring(0, 500) + "..." : output);

            for (int i = 0; i < agents.size(); i++) {
                Map<String, Object> trace = new HashMap<>();
                trace.put("step", i + 1);
                trace.put("agentId", agents.get(i).getId());
                trace.put("agentName", agents.get(i).getName());
                traces.add(trace);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("output", output);
            result.put("totalSteps", agents.size());
            return result;
        } catch (Exception e) {
            log.error("[顺序模式] 执行失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("output", "顺序执行失败: " + e.getMessage());
            result.put("totalSteps", agents.size());
            return result;
        }
    }

    private Map<String, Object> executeParallel(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces) {
        log.info("[并行模式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a)))
                .collect(Collectors.toList());

        ParallelAgent parallelAgent = ParallelAgent.builder()
                .name("parallel_workflow")
                .description("并行执行工作流")
                .subAgents(reactAgents)
                .build();

        try {
            log.info("[并行模式] 开始调用ParallelAgent.invoke");
            Optional<OverAllState> stateOpt = parallelAgent.invoke(input);
            String output = extractOutputFromState(stateOpt);
            log.info("[并行模式] 执行完成, outputLength={}", output != null ? output.length() : 0);
            log.debug("[并行模式] 输出内容: {}", output != null && output.length() > 500 
                    ? output.substring(0, 500) + "..." : output);

            for (AgentEntity agent : agents) {
                Map<String, Object> trace = new HashMap<>();
                trace.put("agentId", agent.getId());
                trace.put("agentName", agent.getName());
                traces.add(trace);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("output", output);
            return result;
        } catch (Exception e) {
            log.error("[并行模式] 执行失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("output", "并行执行失败: " + e.getMessage());
            return result;
        }
    }

    private Map<String, Object> executeRouting(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces) {
        log.info("[路由模式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a)))
                .collect(Collectors.toList());

        LlmRoutingAgent routingAgent = LlmRoutingAgent.builder()
                .name("routing_workflow")
                .description("智能路由工作流，根据用户输入选择最合适的智能体")
                .model(chatModel)
                .subAgents(reactAgents)
                .build();

        try {
            log.info("[路由模式] 开始调用LlmRoutingAgent.invoke");
            Optional<OverAllState> stateOpt = routingAgent.invoke(input);
            String output = extractOutputFromState(stateOpt);
            log.info("[路由模式] 执行完成, outputLength={}", output != null ? output.length() : 0);
            log.debug("[路由模式] 输出内容: {}", output != null && output.length() > 500 
                    ? output.substring(0, 500) + "..." : output);

            Map<String, Object> routingTrace = new HashMap<>();
            routingTrace.put("step", "intent_routing");
            routingTrace.put("agentCount", agents.size());
            traces.add(routingTrace);

            Map<String, Object> result = new HashMap<>();
            result.put("output", output);
            return result;
        } catch (Exception e) {
            log.error("[路由模式] 执行失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("output", "路由执行失败: " + e.getMessage());
            return result;
        }
    }

    private Map<String, Object> executeLoop(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces) {
        log.info("[循环模式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a)))
                .collect(Collectors.toList());

        SequentialAgent innerPipeline = SequentialAgent.builder()
                .name("loop_inner_pipeline")
                .description("循环内部顺序流水线")
                .subAgents(reactAgents)
                .build();

        int maxLoopCount = 3;

        LoopAgent loopAgent = LoopAgent.builder()
                .name("loop_workflow")
                .description("循环执行工作流")
                .subAgent(innerPipeline)
                .loopStrategy(new CountLoopStrategy(maxLoopCount))
                .build();

        try {
            log.info("[循环模式] 开始调用LoopAgent.invoke, maxLoopCount={}", maxLoopCount);
            Optional<OverAllState> stateOpt = loopAgent.invoke(input);
            String output = extractOutputFromState(stateOpt);
            log.info("[循环模式] 执行完成, outputLength={}", output != null ? output.length() : 0);
            log.debug("[循环模式] 输出内容: {}", output != null && output.length() > 500 
                    ? output.substring(0, 500) + "..." : output);

            Map<String, Object> loopTrace = new HashMap<>();
            loopTrace.put("step", "loop_execution");
            loopTrace.put("maxLoopCount", maxLoopCount);
            loopTrace.put("agentCount", agents.size());
            traces.add(loopTrace);

            Map<String, Object> result = new HashMap<>();
            result.put("output", output);
            result.put("maxLoopCount", maxLoopCount);
            return result;
        } catch (Exception e) {
            log.error("[循环模式] 执行失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("output", "循环执行失败: " + e.getMessage());
            return result;
        }
    }

    private Map<String, Object> executeSupervisor(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces) {
        log.info("[主管模式] 开始执行, 共{}个智能体", agents.size());

        AgentEntity supervisorEntity = agents.get(0);
        List<AgentEntity> subAgentEntities = agents.subList(1, agents.size());
        log.info("[主管模式] 主管智能体: {}, 子智能体: {}", supervisorEntity.getName(), 
                subAgentEntities.stream().map(AgentEntity::getName).collect(Collectors.joining(", ")));

        ReactAgent supervisorAgent = agentFactory.createReactAgent(supervisorEntity, resolveChatModel(supervisorEntity));

        String planningPrompt = buildPlanningPrompt(input, subAgentEntities);
        try {
            log.info("[主管模式] 开始规划阶段");
            AssistantMessage planResponse = supervisorAgent.call(planningPrompt);
            String plan = planResponse != null ? planResponse.getText() : "";
            log.info("[主管模式] 规划完成, planLength={}", plan.length());
            log.debug("[主管模式] 规划内容: {}", plan.length() > 500 ? plan.substring(0, 500) + "..." : plan);

            Map<String, Object> planTrace = new HashMap<>();
            planTrace.put("step", "supervisor_planning");
            planTrace.put("agentName", supervisorEntity.getName());
            planTrace.put("plan", plan);
            traces.add(planTrace);

            List<String> subResults = new ArrayList<>();
            for (AgentEntity subEntity : subAgentEntities) {
                log.info("[主管模式] 执行子智能体: {}", subEntity.getName());
                ReactAgent subAgent = agentFactory.createReactAgent(subEntity, resolveChatModel(subEntity));
                String subPrompt = "主管指令:\n" + plan + "\n\n用户问题:\n" + input;
                AssistantMessage subResponse = subAgent.call(subPrompt);
                String subOutput = subResponse != null ? subResponse.getText() : "";
                subResults.add(subOutput);
                log.info("[主管模式] 子智能体{}执行完成, outputLength={}", subEntity.getName(), subOutput.length());
                log.debug("[主管模式] 子智能体{}输出: {}", subEntity.getName(), 
                        subOutput.length() > 300 ? subOutput.substring(0, 300) + "..." : subOutput);

                Map<String, Object> subTrace = new HashMap<>();
                subTrace.put("step", "sub_agent_execution");
                subTrace.put("agentId", subEntity.getId());
                subTrace.put("agentName", subEntity.getName());
                traces.add(subTrace);
            }

            String synthesisPrompt = buildSynthesisPrompt(input, subResults, subAgentEntities);
            log.info("[主管模式] 开始综合阶段");
            AssistantMessage synthesisResponse = supervisorAgent.call(synthesisPrompt);
            String finalOutput = synthesisResponse != null ? synthesisResponse.getText() : "";
            log.info("[主管模式] 综合完成, finalOutputLength={}", finalOutput.length());
            log.debug("[主管模式] 最终输出: {}", finalOutput.length() > 500 
                    ? finalOutput.substring(0, 500) + "..." : finalOutput);

            Map<String, Object> synthTrace = new HashMap<>();
            synthTrace.put("step", "supervisor_synthesis");
            synthTrace.put("agentName", supervisorEntity.getName());
            traces.add(synthTrace);

            Map<String, Object> result = new HashMap<>();
            result.put("output", finalOutput);
            return result;
        } catch (Exception e) {
            log.error("[主管模式] 执行失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("output", "主管模式执行失败: " + e.getMessage());
            return result;
        }
    }

    @SuppressWarnings("unchecked")
    private String extractOutputFromState(Optional<OverAllState> stateOpt) {
        if (stateOpt.isEmpty()) {
            return "";
        }
        OverAllState state = stateOpt.get();
        Object messages = state.value("messages").orElse(null);
        if (messages instanceof List) {
            List<Object> messageList = (List<Object>) messages;
            for (int i = messageList.size() - 1; i >= 0; i--) {
                Object msg = messageList.get(i);
                if (msg instanceof AssistantMessage) {
                    return ((AssistantMessage) msg).getText();
                }
            }
        }
        return "";
    }

    private ChatModel resolveChatModel(AgentEntity agent) {
        if (agent.getModelConfigId() != null && !agent.getModelConfigId().isBlank()) {
            try {
                Long modelConfigId = Long.parseLong(agent.getModelConfigId());
                ModelConfigEntity modelConfig = modelConfigRepository.findById(modelConfigId)
                        .filter(m -> m.getStatus() != BaseEntity.Status.DELETED)
                        .orElse(null);
                
                if (modelConfig != null && modelConfig.getEnabled()) {
                    String modelName = agent.getModelName() != null 
                            ? agent.getModelName() 
                            : agentFactory.getDefaultModelName(modelConfig);
                    return agentFactory.createChatModel(
                            modelConfig, 
                            modelName, 
                            agent.getTemperature(), 
                            agent.getMaxTokens()
                    );
                }
            } catch (NumberFormatException e) {
                log.warn("Invalid modelConfigId format: {}", agent.getModelConfigId());
            }
        }
        log.warn("Using default ChatModel for agent: {}", agent.getName());
        return chatModel;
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

    @Override
    public Map<String, Object> executeStream(WorkspaceEntity workspace, String input, String threadId, SseEmitter emitter) {
        log.info("[协作流式] 开始执行 workspace={}, mode={}, threadId={}, inputLength={}", 
                workspace.getName(), workspace.getMode(), threadId, input.length());
        log.debug("[协作流式] 输入内容: {}", input.length() > 500 ? input.substring(0, 500) + "..." : input);
        long start = System.currentTimeMillis();
        List<Map<String, Object>> traces = new ArrayList<>();

        try {
            // 发送开始事件
            sendEvent(emitter, "start", JSONUtil.toJsonStr(Map.of(
                "workspaceId", workspace.getId(),
                "workspaceName", workspace.getName(),
                "mode", workspace.getMode().name(),
                "threadId", threadId
            )));

            List<AgentEntity> agents = resolveAgents(workspace);
            if (agents.isEmpty()) {
                sendEvent(emitter, "error", "工作空间未绑定任何智能体");
                Map<String, Object> errorResult = new HashMap<>();
                errorResult.put("error", "工作空间未绑定任何智能体");
                return errorResult;
            }

            Map<String, Object> result;
            switch (workspace.getMode()) {
                case SEQUENTIAL:
                    result = executeSequentialStream(agents, input, threadId, traces, emitter);
                    break;
                case PARALLEL:
                    result = executeParallelStream(agents, input, threadId, traces, emitter);
                    break;
                case ROUTING:
                    result = executeRoutingStream(agents, input, threadId, traces, emitter);
                    break;
                case LOOP:
                    result = executeLoopStream(agents, input, threadId, traces, emitter);
                    break;
                case SUPERVISOR:
                    result = executeSupervisorStream(agents, input, threadId, traces, emitter);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown collaboration mode: " + workspace.getMode());
            }

            result.put("durationMs", System.currentTimeMillis() - start);
            result.put("mode", workspace.getMode().name());
            result.put("traces", traces);

            // 发送完成事件
            sendEvent(emitter, "done", JSONUtil.toJsonStr(result));
            
            return result;

        } catch (Exception e) {
            log.error("[协作流式] 执行失败", e);
            try {
                sendEvent(emitter, "error", e.getMessage());
            } catch (Exception ex) {
                log.error("Failed to send error event", ex);
            }
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("error", e.getMessage());
            return errorResult;
        }
    }

    private Map<String, Object> executeSequentialStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter) {
        log.info("[顺序流式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a)))
                .collect(Collectors.toList());

        SequentialAgent sequentialAgent = SequentialAgent.builder()
                .name("sequential_workflow")
                .description("顺序执行工作流")
                .subAgents(reactAgents)
                .build();

        try {
            String currentInput = input;
            for (int i = 0; i < agents.size(); i++) {
                AgentEntity agent = agents.get(i);
                
                // 发送进度更新
                sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                    "step", i + 1,
                    "totalSteps", agents.size(),
                    "agentId", agent.getId(),
                    "agentName", agent.getName(),
                    "status", "executing"
                )));

                Map<String, Object> trace = new HashMap<>();
                trace.put("step", i + 1);
                trace.put("agentId", agent.getId());
                trace.put("agentName", agent.getName());
                traces.add(trace);

                // 执行单个Agent并获取输出
                Agent currentAgent = reactAgents.get(i);
                Optional<OverAllState> stateOpt = currentAgent.invoke(currentInput);
                String output = extractOutputFromState(stateOpt);
                currentInput = output;

                // 发送Agent输出
                sendEvent(emitter, "agent-output", JSONUtil.toJsonStr(Map.of(
                    "step", i + 1,
                    "agentId", agent.getId(),
                    "agentName", agent.getName(),
                    "output", output
                )));
            }

            Map<String, Object> result = new HashMap<>();
            result.put("output", currentInput);
            result.put("totalSteps", agents.size());
            return result;
        } catch (Exception e) {
            log.error("[顺序流式] 执行失败", e);
            sendEvent(emitter, "error", "顺序执行失败: " + e.getMessage());
            Map<String, Object> result = new HashMap<>();
            result.put("output", "顺序执行失败: " + e.getMessage());
            result.put("totalSteps", agents.size());
            return result;
        }
    }

    private Map<String, Object> executeParallelStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter) {
        log.info("[并行流式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a)))
                .collect(Collectors.toList());

        ParallelAgent parallelAgent = ParallelAgent.builder()
                .name("parallel_workflow")
                .description("并行执行工作流")
                .subAgents(reactAgents)
                .build();

        try {
            // 发送开始并行
            sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                "mode", "parallel",
                "agentCount", agents.size(),
                "status", "executing"
            )));

            Optional<OverAllState> stateOpt = parallelAgent.invoke(input);
            String output = extractOutputFromState(stateOpt);

            for (AgentEntity agent : agents) {
                Map<String, Object> trace = new HashMap<>();
                trace.put("agentId", agent.getId());
                trace.put("agentName", agent.getName());
                traces.add(trace);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("output", output);
            return result;
        } catch (Exception e) {
            log.error("[并行流式] 执行失败", e);
            sendEvent(emitter, "error", "并行执行失败: " + e.getMessage());
            Map<String, Object> result = new HashMap<>();
            result.put("output", "并行执行失败: " + e.getMessage());
            return result;
        }
    }

    private Map<String, Object> executeRoutingStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter) {
        log.info("[路由流式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a)))
                .collect(Collectors.toList());

        LlmRoutingAgent routingAgent = LlmRoutingAgent.builder()
                .name("routing_workflow")
                .description("智能路由工作流，根据用户输入选择最合适的智能体")
                .model(chatModel)
                .subAgents(reactAgents)
                .build();

        try {
            sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                "mode", "routing",
                "agentCount", agents.size(),
                "status", "executing"
            )));

            Optional<OverAllState> stateOpt = routingAgent.invoke(input);
            String output = extractOutputFromState(stateOpt);

            Map<String, Object> routingTrace = new HashMap<>();
            routingTrace.put("step", "intent_routing");
            routingTrace.put("agentCount", agents.size());
            traces.add(routingTrace);

            Map<String, Object> result = new HashMap<>();
            result.put("output", output);
            return result;
        } catch (Exception e) {
            log.error("[路由流式] 执行失败", e);
            sendEvent(emitter, "error", "路由执行失败: " + e.getMessage());
            Map<String, Object> result = new HashMap<>();
            result.put("output", "路由执行失败: " + e.getMessage());
            return result;
        }
    }

    private Map<String, Object> executeLoopStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter) {
        log.info("[循环流式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a)))
                .collect(Collectors.toList());

        SequentialAgent innerPipeline = SequentialAgent.builder()
                .name("loop_inner_pipeline")
                .description("循环内部顺序流水线")
                .subAgents(reactAgents)
                .build();

        int maxLoopCount = 3;

        LoopAgent loopAgent = LoopAgent.builder()
                .name("loop_workflow")
                .description("循环执行工作流")
                .subAgent(innerPipeline)
                .loopStrategy(new CountLoopStrategy(maxLoopCount))
                .build();

        try {
            for (int i = 0; i < maxLoopCount; i++) {
                sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                    "loop", i + 1,
                    "maxLoopCount", maxLoopCount,
                    "status", "executing"
                )));
            }

            Optional<OverAllState> stateOpt = loopAgent.invoke(input);
            String output = extractOutputFromState(stateOpt);

            Map<String, Object> loopTrace = new HashMap<>();
            loopTrace.put("step", "loop_execution");
            loopTrace.put("maxLoopCount", maxLoopCount);
            loopTrace.put("agentCount", agents.size());
            traces.add(loopTrace);

            Map<String, Object> result = new HashMap<>();
            result.put("output", output);
            result.put("maxLoopCount", maxLoopCount);
            return result;
        } catch (Exception e) {
            log.error("[循环流式] 执行失败", e);
            sendEvent(emitter, "error", "循环执行失败: " + e.getMessage());
            Map<String, Object> result = new HashMap<>();
            result.put("output", "循环执行失败: " + e.getMessage());
            result.put("maxLoopCount", maxLoopCount);
            return result;
        }
    }

    private Map<String, Object> executeSupervisorStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter) {
        log.info("[主管流式] 开始执行, 共{}个智能体", agents.size());

        AgentEntity supervisorEntity = agents.get(0);
        List<AgentEntity> subAgentEntities = agents.subList(1, agents.size());

        ReactAgent supervisorAgent = agentFactory.createReactAgent(supervisorEntity, resolveChatModel(supervisorEntity));

        String planningPrompt = buildPlanningPrompt(input, subAgentEntities);
        try {
            sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                "step", "supervisor_planning",
                "agentName", supervisorEntity.getName(),
                "status", "executing"
            )));

            AssistantMessage planResponse = supervisorAgent.call(planningPrompt);
            String plan = planResponse != null ? planResponse.getText() : "";

            Map<String, Object> planTrace = new HashMap<>();
            planTrace.put("step", "supervisor_planning");
            planTrace.put("agentName", supervisorEntity.getName());
            planTrace.put("plan", plan);
            traces.add(planTrace);

            sendEvent(emitter, "agent-output", JSONUtil.toJsonStr(Map.of(
                "step", "supervisor_planning",
                "agentId", supervisorEntity.getId(),
                "agentName", supervisorEntity.getName(),
                "output", plan
            )));

            List<String> subResults = new ArrayList<>();
            for (int i = 0; i < subAgentEntities.size(); i++) {
                AgentEntity subEntity = subAgentEntities.get(i);
                
                sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                    "step", "sub_agent_execution",
                    "agentId", subEntity.getId(),
                    "agentName", subEntity.getName(),
                    "status", "executing"
                )));

                ReactAgent subAgent = agentFactory.createReactAgent(subEntity, resolveChatModel(subEntity));
                String subPrompt = "主管指令:\n" + plan + "\n\n用户问题:\n" + input;
                AssistantMessage subResponse = subAgent.call(subPrompt);
                String subOutput = subResponse != null ? subResponse.getText() : "";
                subResults.add(subOutput);

                Map<String, Object> subTrace = new HashMap<>();
                subTrace.put("step", "sub_agent_execution");
                subTrace.put("agentId", subEntity.getId());
                subTrace.put("agentName", subEntity.getName());
                traces.add(subTrace);

                sendEvent(emitter, "agent-output", JSONUtil.toJsonStr(Map.of(
                    "step", "sub_agent_execution",
                    "agentId", subEntity.getId(),
                    "agentName", subEntity.getName(),
                    "output", subOutput
                )));
            }

            sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                "step", "supervisor_synthesis",
                "agentName", supervisorEntity.getName(),
                "status", "executing"
            )));

            String synthesisPrompt = buildSynthesisPrompt(input, subResults, subAgentEntities);
            AssistantMessage synthesisResponse = supervisorAgent.call(synthesisPrompt);
            String finalOutput = synthesisResponse != null ? synthesisResponse.getText() : "";

            Map<String, Object> synthTrace = new HashMap<>();
            synthTrace.put("step", "supervisor_synthesis");
            synthTrace.put("agentName", supervisorEntity.getName());
            traces.add(synthTrace);

            Map<String, Object> result = new HashMap<>();
            result.put("output", finalOutput);
            return result;
        } catch (Exception e) {
            log.error("[主管流式] 执行失败", e);
            sendEvent(emitter, "error", "主管模式执行失败: " + e.getMessage());
            Map<String, Object> result = new HashMap<>();
            result.put("output", "主管模式执行失败: " + e.getMessage());
            return result;
        }
    }

    private void sendEvent(SseEmitter emitter, String eventName, String data) {
        try {
            emitter.send(SseEmitter.event()
                    .name(eventName)
                    .data(data));
        } catch (Exception e) {
            log.error("Failed to send event", e);
        }
    }
}
