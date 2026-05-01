package com.multiagent.v2.config.agent;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.multiagent.v2.entity.AgentEntity;
import com.multiagent.v2.entity.ModelConfigEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.Builder;

@Slf4j
@Component
public class AgentFactory {

    private final RestClient.Builder restClientBuilder;

    public AgentFactory(RestClient.Builder restClientBuilder) {
        this.restClientBuilder = restClientBuilder;
    }

    public ReactAgent createReactAgent(AgentEntity agentEntity, ChatModel chatModel) {
        String systemPrompt = agentEntity.getSystemPrompt() != null
                ? agentEntity.getSystemPrompt()
                : agentEntity.getPersona();

        String description = agentEntity.getDescription() != null
                ? agentEntity.getDescription()
                : agentEntity.getName();

        Builder builder = ReactAgent.builder()
                .name(agentEntity.getName())
                .description(description)
                .model(chatModel);

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            builder.systemPrompt(systemPrompt);
        }

        return builder.build();
    }

    public ReactAgent createReactAgent(String name, String systemPrompt, ChatModel chatModel) {
        Builder builder = ReactAgent.builder()
                .name(name)
                .description(name)
                .model(chatModel);

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            builder.systemPrompt(systemPrompt);
        }

        return builder.build();
    }

    public ChatModel createChatModel(ModelConfigEntity modelConfig, String modelName, Double temperature, Integer maxTokens) {
        String resolvedBaseUrl = resolveEnvVar(modelConfig.getBaseUrl());
        String resolvedApiKey = resolveEnvVar(modelConfig.getApiKeyRef());
        
        // 清理 baseUrl，移除可能重复的 /v1 后缀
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
            optionsBuilder.maxTokens(maxTokens);
        }

        return OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(optionsBuilder.build())
                .build();
    }

    public ChatModel createChatModel(String baseUrl, String apiKey, String modelName, Double temperature, Integer maxTokens) {
        // 清理 baseUrl，移除可能重复的 /v1 后缀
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
            optionsBuilder.maxTokens(maxTokens);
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
        // 移除末尾可能重复的 /v1
        if (baseUrl.endsWith("/v1")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 3);
        }
        // 移除末尾可能的斜杠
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
