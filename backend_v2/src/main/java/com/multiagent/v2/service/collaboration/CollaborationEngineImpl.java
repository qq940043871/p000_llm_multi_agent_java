package com.multiagent.v2.service.collaboration;

import cn.hutool.json.JSONUtil;
import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.config.agent.AgentFactory;
import com.multiagent.v2.entity.AgentEntity;
import com.multiagent.v2.entity.ModelConfigEntity;
import com.multiagent.v2.entity.WorkspaceEntity;
import com.multiagent.v2.repository.AgentRepository;
import com.multiagent.v2.repository.ChatMessageRepository;
import com.multiagent.v2.repository.ModelConfigRepository;
import com.multiagent.v2.service.HitlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallback;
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
    private final HitlService hitlService;
    private final ChatMessageRepository chatMessageRepository;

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
        Long workspaceId = workspace.getId();
        switch (workspace.getMode()) {
            case SEQUENTIAL:
                result = executeSequential(agents, input, threadId, traces, workspaceId);
                break;
            case PARALLEL:
                result = executeParallel(agents, input, threadId, traces, workspaceId);
                break;
            case ROUTING:
                result = executeRouting(agents, input, threadId, traces, workspaceId);
                break;
            case LOOP:
                result = executeLoop(agents, input, threadId, traces, workspaceId);
                break;
            case SUPERVISOR:
                result = executeSupervisor(agents, input, threadId, traces, workspaceId);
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

    private Map<String, Object> executeSequential(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, Long workspaceId) {
        log.info("[顺序模式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a), workspaceId))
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

    private Map<String, Object> executeParallel(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, Long workspaceId) {
        log.info("[并行模式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a), workspaceId))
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

    private Map<String, Object> executeRouting(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, Long workspaceId) {
        log.info("[路由模式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a), workspaceId))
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

    private Map<String, Object> executeLoop(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, Long workspaceId) {
        log.info("[循环模式] 开始执行, 共{}个智能体", agents.size());

        List<Agent> reactAgents = agents.stream()
                .map(a -> agentFactory.createReactAgent(a, resolveChatModel(a), workspaceId))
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

    private Map<String, Object> executeSupervisor(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, Long workspaceId) {
        log.info("[主管模式] 开始执行, 共{}个智能体", agents.size());

        AgentEntity supervisorEntity = agents.get(0);
        List<AgentEntity> subAgentEntities = agents.subList(1, agents.size());
        log.info("[主管模式] 主管智能体: {}, 子智能体: {}", supervisorEntity.getName(), 
                subAgentEntities.stream().map(AgentEntity::getName).collect(Collectors.joining(", ")));

        ReactAgent supervisorAgent = agentFactory.createReactAgent(supervisorEntity, resolveChatModel(supervisorEntity), workspaceId);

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
                ReactAgent subAgent = agentFactory.createReactAgent(subEntity, resolveChatModel(subEntity), workspaceId);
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
            Long workspaceId = workspace.getId();
            switch (workspace.getMode()) {
                case SEQUENTIAL:
                    result = executeSequentialStream(agents, input, threadId, traces, emitter, workspaceId);
                    break;
                case PARALLEL:
                    result = executeParallelStream(agents, input, threadId, traces, emitter, workspaceId);
                    break;
                case ROUTING:
                    result = executeRoutingStream(agents, input, threadId, traces, emitter, workspaceId);
                    break;
                case LOOP:
                    result = executeLoopStream(agents, input, threadId, traces, emitter, workspaceId);
                    break;
                case SUPERVISOR:
                    result = executeSupervisorStream(agents, input, threadId, traces, emitter, workspaceId);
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

    private Map<String, Object> executeSequentialStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter, Long workspaceId) {
        log.info("[顺序流式] 开始执行, 共{}个智能体", agents.size());

        try {
            String currentInput = input;
            for (int i = 0; i < agents.size(); i++) {
                AgentEntity agent = agents.get(i);
                ChatModel agentChatModel = resolveChatModel(agent);

                sendEvent(emitter, "agent-start", JSONUtil.toJsonStr(Map.of(
                    "step", i + 1,
                    "totalSteps", agents.size(),
                    "agentId", agent.getId(),
                    "agentName", agent.getName(),
                    "status", "executing"
                )));

                sendEvent(emitter, "thinking", JSONUtil.toJsonStr(Map.of(
                    "agentId", agent.getId(),
                    "agentName", agent.getName(),
                    "content", "正在分析任务需求，组织推理思路..."
                )));

                Map<String, Object> trace = new HashMap<>();
                trace.put("step", i + 1);
                trace.put("agentId", agent.getId());
                trace.put("agentName", agent.getName());
                traces.add(trace);

                String output = streamChatModelOutput(agent, agentChatModel, currentInput, emitter, threadId, workspaceId);
                currentInput = output;

                sendEvent(emitter, "agent-end", JSONUtil.toJsonStr(Map.of(
                    "step", i + 1,
                    "agentId", agent.getId(),
                    "agentName", agent.getName(),
                    "status", "completed"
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

    private Map<String, Object> executeParallelStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter, Long workspaceId) {
        log.info("[并行流式] 开始执行, 共{}个智能体", agents.size());

        try {
            sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                "mode", "parallel",
                "agentCount", agents.size(),
                "status", "executing"
            )));

            List<String> outputs = new ArrayList<>();
            for (int i = 0; i < agents.size(); i++) {
                AgentEntity agent = agents.get(i);
                ChatModel agentChatModel = resolveChatModel(agent);

                sendEvent(emitter, "agent-start", JSONUtil.toJsonStr(Map.of(
                    "step", i + 1,
                    "totalSteps", agents.size(),
                    "agentId", agent.getId(),
                    "agentName", agent.getName(),
                    "status", "executing"
                )));

                sendEvent(emitter, "thinking", JSONUtil.toJsonStr(Map.of(
                    "agentId", agent.getId(),
                    "agentName", agent.getName(),
                    "content", "正在并行处理任务，独立分析推理..."
                )));

                Map<String, Object> trace = new HashMap<>();
                trace.put("agentId", agent.getId());
                trace.put("agentName", agent.getName());
                traces.add(trace);

                String output = streamChatModelOutput(agent, agentChatModel, input, emitter, threadId, workspaceId);
                outputs.add(output);

                sendEvent(emitter, "agent-end", JSONUtil.toJsonStr(Map.of(
                    "step", i + 1,
                    "agentId", agent.getId(),
                    "agentName", agent.getName(),
                    "status", "completed"
                )));
            }

            String combinedOutput = String.join("\n\n", outputs);

            Map<String, Object> result = new HashMap<>();
            result.put("output", combinedOutput);
            return result;
        } catch (Exception e) {
            log.error("[并行流式] 执行失败", e);
            sendEvent(emitter, "error", "并行执行失败: " + e.getMessage());
            Map<String, Object> result = new HashMap<>();
            result.put("output", "并行执行失败: " + e.getMessage());
            return result;
        }
    }

    private Map<String, Object> executeRoutingStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter, Long workspaceId) {
        log.info("[路由流式] 开始执行, 共{}个智能体", agents.size());

        try {
            sendEvent(emitter, "thinking", JSONUtil.toJsonStr(Map.of(
                "agentId", "router",
                "agentName", "路由智能体",
                "content", "正在分析用户意图，选择最合适的智能体处理..."
            )));

            sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                "mode", "routing",
                "agentCount", agents.size(),
                "status", "routing"
            )));

            String agentDescriptions = agents.stream()
                    .map(a -> "- " + a.getName() + ": " + (a.getDescription() != null ? a.getDescription() : a.getPersona()))
                    .collect(Collectors.joining("\n"));

            String routingPrompt = "你是一个智能路由器。根据用户输入，从以下智能体中选择最合适的一个来处理：\n\n"
                    + agentDescriptions + "\n\n请只回复最合适的智能体名称，不要回复其他内容。\n\n用户输入：" + input;

            List<Message> routingMessages = new ArrayList<>();
            routingMessages.add(new UserMessage(routingPrompt));

            ChatModel routingChatModel = chatModel;
            StringBuilder routingOutput = new StringBuilder();
            routingChatModel.stream(new org.springframework.ai.chat.prompt.Prompt(routingMessages))
                    .doOnNext(chatResponse -> {
                        String token = chatResponse.getResult() != null
                                && chatResponse.getResult().getOutput() != null
                                && chatResponse.getResult().getOutput().getText() != null
                                ? chatResponse.getResult().getOutput().getText() : "";
                        if (!token.isEmpty()) {
                            routingOutput.append(token);
                            sendEvent(emitter, "token", JSONUtil.toJsonStr(Map.of(
                                "agentId", "router",
                                "agentName", "路由智能体",
                                "token", token
                            )));
                        }
                    })
                    .blockLast();
            final String selectedAgentName = routingOutput.toString().trim();

            AgentEntity selectedAgent = agents.stream()
                    .filter(a -> selectedAgentName.contains(a.getName()))
                    .findFirst()
                    .orElse(agents.get(0));

            log.info("[路由流式] 选择智能体: {}", selectedAgent.getName());

            sendEvent(emitter, "agent-start", JSONUtil.toJsonStr(Map.of(
                "agentId", selectedAgent.getId(),
                "agentName", selectedAgent.getName(),
                "status", "executing",
                "routed", true
            )));

            sendEvent(emitter, "thinking", JSONUtil.toJsonStr(Map.of(
                "agentId", selectedAgent.getId(),
                "agentName", selectedAgent.getName(),
                "content", "已被路由选中，正在深入分析并处理任务..."
            )));

            Map<String, Object> routingTrace = new HashMap<>();
            routingTrace.put("step", "intent_routing");
            routingTrace.put("selectedAgent", selectedAgent.getName());
            routingTrace.put("agentCount", agents.size());
            traces.add(routingTrace);

            ChatModel agentChatModel = resolveChatModel(selectedAgent);
            String output = streamChatModelOutput(selectedAgent, agentChatModel, input, emitter, threadId, workspaceId);

            sendEvent(emitter, "agent-end", JSONUtil.toJsonStr(Map.of(
                "agentId", selectedAgent.getId(),
                "agentName", selectedAgent.getName(),
                "status", "completed"
            )));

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

    private Map<String, Object> executeLoopStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter, Long workspaceId) {
        log.info("[循环流式] 开始执行, 共{}个智能体", agents.size());

        int maxLoopCount = 3;

        try {
            String currentInput = input;
            for (int loop = 0; loop < maxLoopCount; loop++) {
                sendEvent(emitter, "progress", JSONUtil.toJsonStr(Map.of(
                    "loop", loop + 1,
                    "maxLoopCount", maxLoopCount,
                    "status", "executing"
                )));

                sendEvent(emitter, "thinking", JSONUtil.toJsonStr(Map.of(
                    "agentId", "loop_" + (loop + 1),
                    "agentName", "循环轮次 " + (loop + 1),
                    "content", "开始第 " + (loop + 1) + " 轮迭代处理，基于上一轮结果继续优化..."
                )));

                for (int i = 0; i < agents.size(); i++) {
                    AgentEntity agent = agents.get(i);
                    ChatModel agentChatModel = resolveChatModel(agent);

                    sendEvent(emitter, "agent-start", JSONUtil.toJsonStr(Map.of(
                        "loop", loop + 1,
                        "step", i + 1,
                        "agentId", agent.getId(),
                        "agentName", agent.getName(),
                        "status", "executing"
                    )));

                    Map<String, Object> trace = new HashMap<>();
                    trace.put("step", "loop_execution");
                    trace.put("loop", loop + 1);
                    trace.put("agentId", agent.getId());
                    trace.put("agentName", agent.getName());
                    traces.add(trace);

                    currentInput = streamChatModelOutput(agent, agentChatModel, currentInput, emitter, threadId, workspaceId);

                    sendEvent(emitter, "agent-end", JSONUtil.toJsonStr(Map.of(
                        "loop", loop + 1,
                        "step", i + 1,
                        "agentId", agent.getId(),
                        "agentName", agent.getName(),
                        "status", "completed"
                    )));
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("output", currentInput);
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

    private Map<String, Object> executeSupervisorStream(List<AgentEntity> agents, String input, String threadId, List<Map<String, Object>> traces, SseEmitter emitter, Long workspaceId) {
        log.info("[主管流式] 开始执行, 共{}个智能体", agents.size());

        AgentEntity supervisorEntity = agents.get(0);
        List<AgentEntity> subAgentEntities = agents.subList(1, agents.size());
        ChatModel supervisorChatModel = resolveChatModel(supervisorEntity);

        String planningPrompt = buildPlanningPrompt(input, subAgentEntities);
        try {
            sendEvent(emitter, "agent-start", JSONUtil.toJsonStr(Map.of(
                "step", "supervisor_planning",
                "agentId", supervisorEntity.getId(),
                "agentName", supervisorEntity.getName(),
                "status", "executing"
            )));

            sendEvent(emitter, "thinking", JSONUtil.toJsonStr(Map.of(
                "agentId", supervisorEntity.getId(),
                "agentName", supervisorEntity.getName(),
                "content", "正在制定任务规划，分析子任务分配策略..."
            )));

            String plan = streamChatModelOutput(supervisorEntity, supervisorChatModel, planningPrompt, emitter, threadId, workspaceId);

            Map<String, Object> planTrace = new HashMap<>();
            planTrace.put("step", "supervisor_planning");
            planTrace.put("agentName", supervisorEntity.getName());
            planTrace.put("plan", plan);
            traces.add(planTrace);

            sendEvent(emitter, "agent-end", JSONUtil.toJsonStr(Map.of(
                "step", "supervisor_planning",
                "agentId", supervisorEntity.getId(),
                "agentName", supervisorEntity.getName(),
                "status", "completed"
            )));

            List<String> subResults = new ArrayList<>();
            for (int i = 0; i < subAgentEntities.size(); i++) {
                AgentEntity subEntity = subAgentEntities.get(i);
                ChatModel subChatModel = resolveChatModel(subEntity);

                sendEvent(emitter, "agent-start", JSONUtil.toJsonStr(Map.of(
                    "step", "sub_agent_execution",
                    "agentId", subEntity.getId(),
                    "agentName", subEntity.getName(),
                    "status", "executing"
                )));

                sendEvent(emitter, "thinking", JSONUtil.toJsonStr(Map.of(
                    "agentId", subEntity.getId(),
                    "agentName", subEntity.getName(),
                    "content", "收到主管指令，正在执行分配的子任务..."
                )));

                String subPrompt = "主管指令:\n" + plan + "\n\n用户问题:\n" + input;
                String subOutput = streamChatModelOutput(subEntity, subChatModel, subPrompt, emitter, threadId, workspaceId);
                subResults.add(subOutput);

                Map<String, Object> subTrace = new HashMap<>();
                subTrace.put("step", "sub_agent_execution");
                subTrace.put("agentId", subEntity.getId());
                subTrace.put("agentName", subEntity.getName());
                traces.add(subTrace);

                sendEvent(emitter, "agent-end", JSONUtil.toJsonStr(Map.of(
                    "step", "sub_agent_execution",
                    "agentId", subEntity.getId(),
                    "agentName", subEntity.getName(),
                    "status", "completed"
                )));
            }

            sendEvent(emitter, "agent-start", JSONUtil.toJsonStr(Map.of(
                "step", "supervisor_synthesis",
                "agentId", supervisorEntity.getId(),
                "agentName", supervisorEntity.getName(),
                "status", "executing"
            )));

            sendEvent(emitter, "thinking", JSONUtil.toJsonStr(Map.of(
                "agentId", supervisorEntity.getId(),
                "agentName", supervisorEntity.getName(),
                "content", "正在汇总所有子智能体的结果，生成最终综合输出..."
            )));

            String synthesisPrompt = buildSynthesisPrompt(input, subResults, subAgentEntities);
            String finalOutput = streamChatModelOutput(supervisorEntity, supervisorChatModel, synthesisPrompt, emitter, threadId, workspaceId);

            Map<String, Object> synthTrace = new HashMap<>();
            synthTrace.put("step", "supervisor_synthesis");
            synthTrace.put("agentName", supervisorEntity.getName());
            traces.add(synthTrace);

            sendEvent(emitter, "agent-end", JSONUtil.toJsonStr(Map.of(
                "step", "supervisor_synthesis",
                "agentId", supervisorEntity.getId(),
                "agentName", supervisorEntity.getName(),
                "status", "completed"
            )));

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

    private String streamChatModelOutput(AgentEntity agent, ChatModel chatModel, String input, SseEmitter emitter, String threadId, Long workspaceId) {
        if (hasHitlConfigured(agent)) {
            return executeWithHitl(agent, chatModel, input, emitter, workspaceId);
        }

        log.info("[记忆管理] Agent {} 开始执行, threadId={}", agent.getName(), threadId);

        // 检查 Agent 是否绑定了工具
        List<ToolCallback> tools = agentFactory.resolveTools(agent, workspaceId);
        boolean hasTools = tools != null && !tools.isEmpty();
        
        if (hasTools) {
            log.info("[记忆管理] Agent {} 有绑定工具，使用 ReactAgent 同步调用", agent.getName());
            return streamWithReactAgent(agent, chatModel, input, emitter, threadId, workspaceId);
        } else {
            log.info("[记忆管理] Agent {} 无工具绑定，使用 ChatModel 真实流式输出", agent.getName());
            return streamWithChatModelDirectly(agent, chatModel, input, emitter, threadId);
        }
    }

    private String streamWithReactAgent(AgentEntity agent, ChatModel chatModel, String input, SseEmitter emitter, String threadId, Long workspaceId) {
        StringBuilder fullOutput = new StringBuilder();
        
        try {
            // 使用 ReactAgent 来执行，注入 SSE emitter（并且包装了 ChatModel 来支持真实流式）
            ReactAgent reactAgent = agentFactory.createReactAgent(agent, chatModel, workspaceId, null, emitter);
            
            log.info("[流式输出] 开始执行 ReactAgent（带工具调用 + 真实流式）...");
            long startTime = System.currentTimeMillis();
            
            AssistantMessage response = reactAgent.call(input);
            String output = response != null ? response.getText() : "";
            
            long endTime = System.currentTimeMillis();
            log.info("[流式输出] ReactAgent 执行完成，耗时 {} ms", (endTime - startTime));
            
            if (output != null && !output.isEmpty()) {
                fullOutput.append(output);
                
                // 发送最终的 agent-output 事件
                sendEvent(emitter, "agent-output", JSONUtil.toJsonStr(Map.of(
                        "agentId", agent.getId(),
                        "agentName", agent.getName(),
                        "output", output
                )));
            }
        } catch (Exception e) {
            log.error("[流式输出] ReactAgent 执行失败", e);
            sendEvent(emitter, "error", "智能体执行失败: " + e.getMessage());
        }

        log.info("[记忆管理] Agent {} 执行完成", agent.getName());
        return fullOutput.toString();
    }
    


    private String streamWithChatModelDirectly(AgentEntity agent, ChatModel chatModel, String input, SseEmitter emitter, String threadId) {
        StringBuilder fullOutput = new StringBuilder();

        try {
            // 构建消息列表
            List<Message> messages = new ArrayList<>();
            
            // 添加系统提示词
            String systemPrompt = agent.getSystemPrompt() != null ? agent.getSystemPrompt() : agent.getPersona();
            if (systemPrompt != null && !systemPrompt.isBlank()) {
                messages.add(new org.springframework.ai.chat.messages.SystemMessage(systemPrompt));
            }
            
            // 添加用户输入
            messages.add(new org.springframework.ai.chat.messages.UserMessage(input));

            // 使用真正的流式调用
            chatModel.stream(new org.springframework.ai.chat.prompt.Prompt(messages))
                    .doOnNext(chatResponse -> {
                        String token = chatResponse.getResult() != null
                                && chatResponse.getResult().getOutput() != null
                                && chatResponse.getResult().getOutput().getText() != null
                                ? chatResponse.getResult().getOutput().getText() : "";
                        if (!token.isEmpty()) {
                            fullOutput.append(token);
                            sendEvent(emitter, "token", JSONUtil.toJsonStr(Map.of(
                                    "agentId", agent.getId(),
                                    "agentName", agent.getName(),
                                    "token", token
                            )));
                        }
                    })
                    .doOnComplete(() -> {
                        log.info("[流式输出] Agent {} 流式调用完成", agent.getName());
                        sendEvent(emitter, "agent-output", JSONUtil.toJsonStr(Map.of(
                                "agentId", agent.getId(),
                                "agentName", agent.getName(),
                                "output", fullOutput.toString()
                        )));
                    })
                    .doOnError(e -> {
                        log.error("[流式输出] Agent {} 流式调用失败", agent.getName(), e);
                        sendEvent(emitter, "error", "智能体执行失败: " + e.getMessage());
                    })
                    .blockLast();

        } catch (Exception e) {
            log.error("[流式输出] ChatModel 流式调用失败", e);
            sendEvent(emitter, "error", "智能体执行失败: " + e.getMessage());
        }

        log.info("[记忆管理] Agent {} 流式执行完成", agent.getName());
        return fullOutput.toString();
    }

    private boolean hasHitlConfigured(AgentEntity agent) {
        String hooksConfig = agent.getHooksConfig();
        if (hooksConfig == null || hooksConfig.isBlank()) {
            return false;
        }
        try {
            cn.hutool.json.JSONObject config = cn.hutool.json.JSONUtil.parseObj(hooksConfig);
            cn.hutool.json.JSONObject hitlConfig = config.getJSONObject("humanInTheLoop");
            return hitlConfig != null && hitlConfig.getBool("enabled", false);
        } catch (Exception e) {
            return false;
        }
    }

    private String executeWithHitl(AgentEntity agent, ChatModel chatModel, String input, SseEmitter emitter, Long workspaceId) {
        log.info("[HITL] Agent {} 配置了人工介入，使用 call 方法", agent.getName());

        ReactAgent reactAgent = agentFactory.createReactAgent(agent, chatModel, workspaceId);

        try {
            var response = reactAgent.call(input);
            String output = response != null ? response.getText() : "";
            if (output != null && !output.isEmpty()) {
                int chunkSize = 2;
                for (int i = 0; i < output.length(); i += chunkSize) {
                    int end = Math.min(i + chunkSize, output.length());
                    String chunk = output.substring(i, end);
                    sendEvent(emitter, "token", JSONUtil.toJsonStr(Map.of(
                        "agentId", agent.getId(),
                        "agentName", agent.getName(),
                        "token", chunk
                    )));
                    Thread.sleep(30);
                }
            }
            return output;
        } catch (Exception e) {
            log.error("[HITL] 执行失败", e);
            sendEvent(emitter, "error", "HITL 执行失败: " + e.getMessage());
            return "执行失败: " + e.getMessage();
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

    private List<com.multiagent.v2.entity.ChatMessageEntity> loadMemory(String threadId, Long agentId) {
        if (threadId == null || threadId.isBlank()) {
            return Collections.emptyList();
        }
        try {
            List<com.multiagent.v2.entity.ChatMessageEntity> allMessages =
                    chatMessageRepository.findByThreadIdOrderByCreatedAtAsc(threadId);
            List<com.multiagent.v2.entity.ChatMessageEntity> filtered = allMessages.stream()
                    .filter(m -> m.getAgentId() != null && m.getAgentId().equals(agentId))
                    .toList();
            int maxMemory = 20;
            if (filtered.size() > maxMemory) {
                filtered = filtered.subList(filtered.size() - maxMemory, filtered.size());
            }
            log.debug("[记忆] Agent {} 加载了 {} 条历史消息 (threadId={})", agentId, filtered.size(), threadId);
            return filtered;
        } catch (Exception e) {
            log.warn("[记忆] 加载历史消息失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
