package com.multiagent.v2.config.agent;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * 流式拦截 ChatModel
 * 当有人调用我们的 call() 方法时，我们内部先调用 stream()，实时发送 token，然后把完整结果返回
 */
@Slf4j
public class StreamInterceptingChatModel implements ChatModel {

    private final ChatModel delegate;
    private final SseEmitter emitter;
    private final String agentName;
    private final Long agentId;

    public StreamInterceptingChatModel(
            ChatModel delegate,
            SseEmitter emitter,
            String agentName,
            Long agentId) {
        this.delegate = delegate;
        this.emitter = emitter;
        this.agentName = agentName;
        this.agentId = agentId;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        log.info("[StreamInterceptingChatModel] 拦截到 call() 调用，启动真实流式！");
        StringBuilder fullOutput = new StringBuilder();

        try {
            // 调用真实的 stream()
            delegate.stream(prompt)
                    .doOnNext(chatResponse -> {
                        String token = extractToken(chatResponse);
                        if (token != null && !token.isEmpty()) {
                            fullOutput.append(token);
                            log.debug("[StreamInterceptingChatModel] 发送 token: {}",
                                    token.length() > 30 ? token.substring(0, 30) + "..." : token);
                            sendTokenEvent(token);
                        }
                    })
                    .doOnComplete(() -> {
                        log.info("[StreamInterceptingChatModel] 流式传输完成！");
                    })
                    .doOnError(e -> {
                        log.error("[StreamInterceptingChatModel] 流式传输错误", e);
                    })
                    .blockLast(); // 等待完成

            // 直接再次调用 call() 来获取完整响应，或者我们也可以从流式响应中构建
            log.info("[StreamInterceptingChatModel] 流式完成，再次调用 call() 获取完整响应");
            return delegate.call(prompt);

        } catch (Exception e) {
            log.error("[StreamInterceptingChatModel] 流式拦截失败，回退到原始 call()", e);
            // 如果出错，回退到原始 call()
            return delegate.call(prompt);
        }
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        // 如果直接调用 stream()，就转发并同时发送
        return delegate.stream(prompt)
                .doOnNext(chatResponse -> {
                    String token = extractToken(chatResponse);
                    if (token != null && !token.isEmpty()) {
                        sendTokenEvent(token);
                    }
                });
    }

    @Override
    public ChatOptions getDefaultOptions() {
        return delegate.getDefaultOptions();
    }

    private String extractToken(ChatResponse chatResponse) {
        try {
            if (chatResponse != null && chatResponse.getResults() != null && !chatResponse.getResults().isEmpty()) {
                var result = chatResponse.getResults().get(0);
                if (result != null && result.getOutput() != null && result.getOutput().getText() != null) {
                    return result.getOutput().getText();
                }
            }
        } catch (Exception e) {
            log.warn("[StreamInterceptingChatModel] 提取 token 失败", e);
        }
        return null;
    }

    private void sendTokenEvent(String token) {
        try {
            emitter.send(SseEmitter.event()
                    .name("token")
                    .data(cn.hutool.json.JSONUtil.toJsonStr(Map.of(
                            "agentId", agentId,
                            "agentName", agentName,
                            "token", token
                    ))));
        } catch (Exception e) {
            log.error("[StreamInterceptingChatModel] 发送 SSE token 失败", e);
        }
    }
}
