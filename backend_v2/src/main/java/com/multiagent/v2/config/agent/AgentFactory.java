package com.multiagent.v2.config.agent;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.entity.AgentEntity;
import com.multiagent.v2.entity.ModelConfigEntity;
import com.multiagent.v2.entity.ToolEntity;
import com.multiagent.v2.repository.ToolRepository;
import com.multiagent.v2.service.ToolExecutorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.Builder;
import com.alibaba.cloud.ai.graph.agent.hook.Hook;
import com.alibaba.cloud.ai.graph.agent.hook.hip.HumanInTheLoopHook;
import com.alibaba.cloud.ai.graph.agent.hook.hip.ToolConfig;
import com.alibaba.cloud.ai.graph.agent.hook.skills.SkillsAgentHook;
import com.alibaba.cloud.ai.graph.agent.interceptor.Interceptor;
import com.multiagent.v2.config.hook.LoggingAgentHook;
import com.multiagent.v2.config.hook.LoggingModelHook;
import com.multiagent.v2.config.hook.SseAgentHook;
import com.multiagent.v2.config.hook.SseModelHook;
import com.multiagent.v2.config.interceptor.LoggingToolInterceptor;
import com.multiagent.v2.config.interceptor.SseToolInterceptor;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;



import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class AgentFactory {

    private final RestClient.Builder restClientBuilder;
    private final ToolRepository toolRepository;
    private final ToolExecutorService toolExecutorService;
    private final SkillsAgentHook skillsAgentHook;

    public AgentFactory(RestClient.Builder restClientBuilder, ToolRepository toolRepository, 
                       @Lazy ToolExecutorService toolExecutorService,
                       @org.springframework.beans.factory.annotation.Autowired(required = false) 
                       SkillsAgentHook skillsAgentHook) {
        this.restClientBuilder = restClientBuilder;
        this.toolRepository = toolRepository;
        this.toolExecutorService = toolExecutorService;
        this.skillsAgentHook = skillsAgentHook;
    }

    public ReactAgent createReactAgent(AgentEntity agentEntity, ChatModel chatModel) {
        return createReactAgent(agentEntity, chatModel, null, null);
    }

    public ReactAgent createReactAgent(AgentEntity agentEntity, ChatModel chatModel, Long workspaceId) {
        return createReactAgent(agentEntity, chatModel, workspaceId, null);
    }

    public ReactAgent createReactAgent(AgentEntity agentEntity, ChatModel chatModel, Long workspaceId, 
                                       java.util.function.Consumer<Map<String, Object>> eventConsumer) {
        return createReactAgent(agentEntity, chatModel, workspaceId, eventConsumer, null);
    }

    public ReactAgent createReactAgent(AgentEntity agentEntity, ChatModel chatModel, Long workspaceId, 
                                       java.util.function.Consumer<Map<String, Object>> eventConsumer,
                                       SseEmitter emitter) {
        String systemPrompt = agentEntity.getSystemPrompt() != null
                ? agentEntity.getSystemPrompt()
                : agentEntity.getPersona();

        String description = agentEntity.getDescription() != null
                ? agentEntity.getDescription()
                : agentEntity.getName();

        Integer maxIterations = agentEntity.getMaxIterations();
        if (maxIterations == null || maxIterations <= 0) {
            maxIterations = 10; // 默认最大 10 次
        }

        log.info("[AgentFactory] Creating ReactAgent: name={}, workspaceId={}, hasSystemPrompt={}, maxTokens={}, maxIterations={}, hasEmitter={}",
                agentEntity.getName(),
                workspaceId,
                systemPrompt != null && !systemPrompt.isBlank(),
                agentEntity.getMaxTokens(),
                maxIterations,
                emitter != null);
        
        // 如果提供了 emitter，包装 ChatModel 来捕获真实流式
        ChatModel modelToUse = chatModel;
        if (emitter != null) {
            log.info("[AgentFactory] 包装 ChatModel 来支持真实流式，agentName={}", agentEntity.getName());
            modelToUse = new StreamInterceptingChatModel(
                    chatModel, 
                    emitter, 
                    agentEntity.getName(), 
                    agentEntity.getId()
            );
        }

        Builder builder = ReactAgent.builder()
                .name(agentEntity.getName())
                .description(description)
                .model(modelToUse);

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            builder.systemPrompt(systemPrompt);
        }

        // 绑定 tools
        List<ToolCallback> toolCallbacks = resolveTools(agentEntity, workspaceId);
        if (!toolCallbacks.isEmpty()) {
            builder.tools(toolCallbacks.toArray(new ToolCallback[0]));
            log.info("[AgentFactory] Agent {} 已绑定 {} 个工具: {}", agentEntity.getName(), toolCallbacks.size(),
                    toolCallbacks.stream().map(tc -> {
                        try {
                            // 尝试获取工具名称
                            java.lang.reflect.Method method = tc.getClass().getMethod("name");
                            return (String) method.invoke(tc);
                        } catch (Exception e) {
                            return "unknown-tool";
                        }
                    }).toList());
        } else {
            log.warn("[AgentFactory] Agent {} 没有绑定任何工具！", agentEntity.getName());
        }

        // 添加 Hooks
        List<Hook> hooks = new ArrayList<>();
        
        // 日志 Hooks
        hooks.add(new LoggingAgentHook());
        hooks.add(new LoggingModelHook());
        
        // SSE Hooks (如果提供了 emitter)
        if (emitter != null) {
            hooks.add(new SseAgentHook(emitter, agentEntity.getName(), agentEntity.getId()));
            hooks.add(new SseModelHook(emitter, agentEntity.getName(), agentEntity.getId()));
            log.info("[AgentFactory] Agent {} 已配置 SSE Hooks", agentEntity.getName());
        }
        
        // Skills hook
        if (skillsAgentHook != null) {
            hooks.add(skillsAgentHook);
            log.info("[AgentFactory] Agent {} 已配置 SkillsAgentHook", agentEntity.getName());
        }
        
        if (!hooks.isEmpty()) {
            builder.hooks(hooks);
        }

        // 添加 Interceptors
        List<Interceptor> interceptors = new ArrayList<>();
        
        // 工具日志 Interceptor
        interceptors.add(new LoggingToolInterceptor());
        
        // SSE Tool Interceptor (如果提供了 emitter)
        if (emitter != null) {
            interceptors.add(new SseToolInterceptor(emitter, agentEntity.getName(), agentEntity.getId()));
            log.info("[AgentFactory] Agent {} 已配置 SSE Tool Interceptor", agentEntity.getName());
        }
        
        if (!interceptors.isEmpty()) {
            builder.interceptors(interceptors);
        }

        return builder.build();
    }

    /**
     * 根据 agentEntity 的 toolIds 解析并绑定工具
     */
    public List<ToolCallback> resolveTools(AgentEntity agentEntity) {
        return resolveTools(agentEntity, null);
    }

    /**
     * 根据 agentEntity 的 toolIds 解析并绑定工具
     */
    public List<ToolCallback> resolveTools(AgentEntity agentEntity, Long workspaceId) {
        List<ToolCallback> toolCallbacks = new ArrayList<>();
        
        if (agentEntity.getToolIds() == null || agentEntity.getToolIds().isBlank()) {
            log.info("[AgentFactory] Agent {} 没有配置工具", agentEntity.getName());
            return toolCallbacks;
        }

        try {
            List<Long> toolIds = JSONUtil.toList(agentEntity.getToolIds(), Long.class);
            log.info("[AgentFactory] Agent {} 配置的工具ID列表: {}", agentEntity.getName(), toolIds);
            
            List<ToolEntity> tools = toolRepository.findAllById(toolIds);
            log.info("[AgentFactory] 从数据库找到 {} 个工具", tools.size());
            
            for (ToolEntity tool : tools) {
                log.info("[AgentFactory] 处理工具: id={}, name={}, functionName={}, status={}", 
                        tool.getId(), tool.getName(), tool.getFunctionName(), tool.getStatus());
                
                if (tool.getStatus() == BaseEntity.Status.DELETED) {
                    log.warn("[AgentFactory] 跳过已删除的工具: {}", tool.getName());
                    continue;
                }
                
                ToolCallback toolCallback = createToolCallback(tool, workspaceId);
                if (toolCallback != null) {
                    toolCallbacks.add(toolCallback);
                    log.info("[AgentFactory] 成功加载工具: {} ({})", tool.getName(), tool.getFunctionName());
                } else {
                    log.error("[AgentFactory] 工具加载失败: {}", tool.getName());
                }
            }
        } catch (Exception e) {
            log.error("[AgentFactory] 解析工具失败: agentId={}, toolIds={}, error={}", 
                    agentEntity.getId(), agentEntity.getToolIds(), e.getMessage(), e);
        }
        
        log.info("[AgentFactory] Agent {} 最终加载了 {} 个工具", agentEntity.getName(), toolCallbacks.size());
        return toolCallbacks;
    }

    /**
     * 创建 ToolCallback
     */
    private ToolCallback createToolCallback(ToolEntity tool) {
        return createToolCallback(tool, null);
    }

    /**
     * 创建 ToolCallback
     */
    private ToolCallback createToolCallback(ToolEntity tool, Long workspaceId) {
        try {
            return FunctionToolCallback.builder(tool.getFunctionName(), (Map<String, Object> params, ToolContext context) -> {
                // 创建一个新的参数Map，避免修改原参数
                Map<String, Object> modifiedParams = new HashMap<>(params);
                // 注入 workspaceId
                modifiedParams.put("workspaceId", workspaceId);
                log.info("[AgentFactory] 注入 workspaceId 到工具参数: {}", workspaceId);
                
                Map<String, Object> result = toolExecutorService.execute(tool.getFunctionName(), modifiedParams);
                return JSONUtil.toJsonStr(result);
            })
            .description(tool.getDescription())
            .inputType(Map.class)
            .inputSchema(tool.getInputSchema())
            .build();
        } catch (Exception e) {
            log.error("[AgentFactory] 创建工具回调失败: toolName={}, error={}", tool.getName(), e.getMessage(), e);
            return null;
        }
    }

    public ReactAgent createReactAgent(String name, String systemPrompt, ChatModel chatModel) {
        Builder builder = ReactAgent.builder()
                .name(name)
                .description(name)
                .model(chatModel);

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            builder.systemPrompt(systemPrompt);
        }

        // 添加 Hooks
        List<Hook> hooks = new ArrayList<>();
        
        // 日志 Hooks
        hooks.add(new LoggingAgentHook());
        hooks.add(new LoggingModelHook());
        log.info("[AgentFactory] Agent {} 已配置 Logging Hooks", name);
        
        // Skills hook
        if (skillsAgentHook != null) {
            hooks.add(skillsAgentHook);
            log.info("[AgentFactory] Agent {} 已配置 SkillsAgentHook", name);
        }
        
        if (!hooks.isEmpty()) {
            builder.hooks(hooks);
        }

        // 添加 Interceptors
        List<Interceptor> interceptors = new ArrayList<>();
        
        // 工具日志 Interceptor
        interceptors.add(new LoggingToolInterceptor());
        log.info("[AgentFactory] Agent {} 已配置 LoggingToolInterceptor", name);
        
        if (!interceptors.isEmpty()) {
            builder.interceptors(interceptors);
        }

        return builder.build();
    }

    private HumanInTheLoopHook parseHitlHook(AgentEntity agentEntity) {
        String hooksConfig = agentEntity.getHooksConfig();
        if (hooksConfig == null || hooksConfig.isBlank()) {
            return null;
        }

        try {
            JSONObject config = JSONUtil.parseObj(hooksConfig);
            JSONObject hitlConfig = config.getJSONObject("humanInTheLoop");
            if (hitlConfig == null) {
                return null;
            }

            Boolean enabled = hitlConfig.getBool("enabled", false);
            if (!enabled) {
                return null;
            }

            HumanInTheLoopHook.Builder hookBuilder = HumanInTheLoopHook.builder();

            JSONArray approvalTools = hitlConfig.getJSONArray("approvalTools");
            if (approvalTools != null && !approvalTools.isEmpty()) {
                for (int i = 0; i < approvalTools.size(); i++) {
                    JSONObject toolConf = approvalTools.getJSONObject(i);
                    String toolName = toolConf.getStr("toolName");
                    String toolDesc = toolConf.getStr("description", "");
                    if (toolName != null && !toolName.isBlank()) {
                        hookBuilder.approvalOn(toolName, ToolConfig.builder()
                                .description(toolDesc)
                                .build());
                        log.info("[AgentFactory] HITL: 工具 {} 需要人工审批 - {}", toolName, toolDesc);
                    }
                }
            }

            return hookBuilder.build();
        } catch (Exception e) {
            log.warn("[AgentFactory] 解析 HITL 配置失败: {}", e.getMessage());
            return null;
        }
    }



    public ChatModel createChatModel(ModelConfigEntity modelConfig, String modelName, Double temperature, Integer maxTokens) {
        String resolvedBaseUrl = resolveEnvVar(modelConfig.getBaseUrl());
        String resolvedApiKey = resolveEnvVar(modelConfig.getApiKeyRef());

        resolvedBaseUrl = cleanBaseUrl(resolvedBaseUrl);

        log.info("Creating ChatModel with baseUrl: {}, modelName: {}", resolvedBaseUrl, modelName);

        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(resolvedBaseUrl)
                .apiKey(resolvedApiKey)
                .restClientBuilder(restClientBuilder)
                .build();

        OpenAiChatOptions.Builder optionsBuilder = OpenAiChatOptions.builder()
                .model(modelName);
        if (temperature != null) {
            optionsBuilder.temperature(temperature);
        }
        if (maxTokens != null) {
            // 为工具调用预留足够的输出空间，不要设置得太小
            // 如果设置了 maxTokens，确保它至少有 2048
            Integer safeMaxTokens = Math.max(maxTokens, 40960);
            optionsBuilder.maxTokens(safeMaxTokens);
            log.info("Setting maxTokens to: {} (original: {})", safeMaxTokens, maxTokens);
        }

        return OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(optionsBuilder.build())
                .build();
    }

    public ChatModel createChatModel(String baseUrl, String apiKey, String modelName, Double temperature, Integer maxTokens) {
        baseUrl = cleanBaseUrl(baseUrl);

        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .restClientBuilder(restClientBuilder)
                .build();

        OpenAiChatOptions.Builder optionsBuilder = OpenAiChatOptions.builder()
                .model(modelName);
        if (temperature != null) {
            optionsBuilder.temperature(temperature);
        }
        if (maxTokens != null) {
            // 为工具调用预留足够的输出空间，不要设置得太小
            Integer safeMaxTokens = Math.max(maxTokens, 2048);
            optionsBuilder.maxTokens(safeMaxTokens);
            log.info("Setting maxTokens to: {} (original: {})", safeMaxTokens, maxTokens);
        }

        return OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(optionsBuilder.build())
                .build();
    }

    private String cleanBaseUrl(String baseUrl) {
        if (baseUrl == null) {
            return baseUrl;
        }
        if (baseUrl.endsWith("/v1")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 3);
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl;
    }

    public String resolveEnvVar(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }

        String result = value;
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\$\\{([^}]+)\\}");
        java.util.regex.Matcher matcher = pattern.matcher(result);

        while (matcher.find()) {
            String envKey = matcher.group(1);
            String envValue = System.getenv(envKey);
            if (envValue != null) {
                result = result.replace("${" + envKey + "}", envValue);
            } else {
                log.warn("Environment variable {} not found, keeping original value", envKey);
            }
        }

        return result;
    }

    public String getDefaultModelName(ModelConfigEntity modelConfig) {
        if (modelConfig.getParameters() != null && !modelConfig.getParameters().isBlank()) {
            try {
                JSONObject params = JSONUtil.parseObj(modelConfig.getParameters());
                if (params.containsKey("default_model")) {
                    return params.getStr("default_model");
                }
            } catch (Exception e) {
                log.warn("Failed to parse model parameters", e);
            }
        }
        return "mimo-v2.5-pro";
    }
}
