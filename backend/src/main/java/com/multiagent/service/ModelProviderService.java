package com.multiagent.service;

import cn.hutool.json.JSONUtil;
import com.multiagent.entity.McpConfigEntity;
import com.multiagent.repository.McpConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class ModelProviderService {

    private final McpConfigRepository mcpConfigRepository;
    private final Map<String, WebClient> webClientCache = new HashMap<>();
    private static final Pattern ENV_PATTERN = Pattern.compile("\\$\\{([^}]+)}");

    public Map<String, Object> chat(String provider, String modelName,
                                     String systemPrompt, String userMessage,
                                     List<Map<String, Object>> tools,
                                     Double temperature, Integer maxTokens) {
        McpConfigEntity config = resolveConfig(provider);
        String apiKey = resolveEnvPlaceholders(config.getApiKeyRef());
        WebClient client = getOrCreateClient(config);

        Map<String, Object> requestBody = buildRequestBody(
                modelName, systemPrompt, userMessage, tools, temperature, maxTokens);

        log.info("Calling model provider: {}, model: {}", provider, modelName);

        try {
            String responseStr = client.post()
                    .uri(config.getBaseUrl() + "/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(java.time.Duration.ofSeconds(60))
                    .block();

            return parseResponse(responseStr);
        } catch (Exception e) {
            log.error("Model call failed: provider={}, model={}, error={}", provider, modelName, e);
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("content", "[模型调用失败] " + e.getMessage() + " - 请检查模型配置中的API密钥和网络连接");
            fallback.put("thinking", "模型服务不可用，请确认: 1) API密钥是否配置正确 2) 网络是否连通 3) 模型名称是否正确");
            fallback.put("toolCalls", Collections.emptyList());
            return fallback;
        }
    }

    private McpConfigEntity resolveConfig(String provider) {
        McpConfigEntity.ProviderType providerType = parseProviderType(provider);
        List<McpConfigEntity> configs = mcpConfigRepository
                .findByProviderAndStatusNot(providerType, McpConfigEntity.Status.DELETED);
        if (configs.isEmpty()) {
            configs = mcpConfigRepository.findByEnabledTrueAndStatusNot(McpConfigEntity.Status.DELETED);
        }
        if (configs.isEmpty()) {
            throw new RuntimeException("未找到可用的模型配置, provider=" + provider);
        }
        return configs.get(0);
    }

    private McpConfigEntity.ProviderType parseProviderType(String provider) {
        if (provider == null || provider.isBlank()) {
            return McpConfigEntity.ProviderType.VOLCENGINE_CODING_PLAN;
        }
        try {
            return McpConfigEntity.ProviderType.valueOf(provider.toUpperCase().replace("-", "_"));
        } catch (IllegalArgumentException e) {
            return McpConfigEntity.ProviderType.VOLCENGINE_CODING_PLAN;
        }
    }

    private WebClient getOrCreateClient(McpConfigEntity config) {
        return webClientCache.computeIfAbsent(config.getProvider().name(),
                k -> WebClient.builder()
                        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .build());
    }

    private Map<String, Object> buildRequestBody(String modelName, String systemPrompt,
                                                   String userMessage, List<Map<String, Object>> tools,
                                                   Double temperature, Integer maxTokens) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", modelName != null ? modelName : "doubao-pro-32k");
        body.put("temperature", temperature != null ? temperature : 0.7);
        body.put("max_tokens", maxTokens != null ? maxTokens : 4096);

        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }
        messages.add(Map.of("role", "user", "content", userMessage));
        body.put("messages", messages);

        if (tools != null && !tools.isEmpty()) {
            List<Map<String, Object>> toolList = new ArrayList<>();
            for (Map<String, Object> tool : tools) {
                Map<String, Object> toolObj = new LinkedHashMap<>();
                toolObj.put("type", "function");
                toolObj.put("function", tool);
                toolList.add(toolObj);
            }
            body.put("tools", toolList);
        }

        return body;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseResponse(String responseStr) {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> response = JSONUtil.parseObj(responseStr);
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> choice = choices.get(0);
                Map<String, Object> message = (Map<String, Object>) choice.get("message");
                if (message != null) {
                    result.put("content", message.getOrDefault("content", ""));
                    result.put("toolCalls", message.getOrDefault("tool_calls", Collections.emptyList()));
                }
            }
        } catch (Exception e) {
            log.error("Parse response failed", e);
            result.put("content", responseStr);
        }
        result.putIfAbsent("thinking", "");
        result.putIfAbsent("toolCalls", Collections.emptyList());
        return result;
    }

    private String resolveEnvPlaceholders(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        Matcher matcher = ENV_PATTERN.matcher(value);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String envKey = matcher.group(1);
            String envValue = System.getenv(envKey);
            if (envValue == null) {
                envValue = System.getProperty(envKey);
            }
            if (envValue != null) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(envValue));
            } else {
                log.warn("Environment variable not found: {}", envKey);
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(sb);
        System.out.println("api-key:"+sb.toString());
        return sb.toString();
    }
}
