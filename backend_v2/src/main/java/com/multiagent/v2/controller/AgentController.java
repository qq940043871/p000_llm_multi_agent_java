package com.multiagent.v2.controller;

import com.multiagent.v2.common.result.PageResult;
import com.multiagent.v2.common.result.R;
import com.multiagent.v2.dto.AgentDTO;
import com.multiagent.v2.entity.AgentEntity;
import com.multiagent.v2.entity.ChatMessageEntity;
import com.multiagent.v2.service.AgentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/v1/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @GetMapping
    public R<PageResult<AgentEntity>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return R.ok(agentService.list(page, size, keyword));
    }

    @GetMapping("/{id}")
    public R<AgentEntity> getById(@PathVariable Long id) {
        return R.ok(agentService.getById(id));
    }

    @PostMapping
    public R<AgentEntity> create(@Valid @RequestBody AgentDTO dto) {
        return R.ok(agentService.create(dto));
    }

    @PutMapping("/{id}")
    public R<AgentEntity> update(@PathVariable Long id, @Valid @RequestBody AgentDTO dto) {
        return R.ok(agentService.update(id, dto));
    }

    @PostMapping("/{id}/copy")
    public R<AgentEntity> copy(@PathVariable Long id) {
        return R.ok(agentService.copy(id));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        agentService.delete(id);
        return R.ok();
    }

    @PostMapping("/{id}/toggle-status")
    public R<Void> toggleStatus(@PathVariable Long id) {
        agentService.toggleStatus(id);
        return R.ok();
    }

    @PostMapping("/{id}/run")
    public R<Map<String, Object>> run(
            @PathVariable Long id,
            @RequestParam String input,
            @RequestParam(required = false) String threadId) {
        return R.ok(agentService.runAgent(id, input, threadId));
    }

    @GetMapping(value = "/{id}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(
            @PathVariable Long id,
            @RequestParam String input,
            @RequestParam(required = false) String threadId) {
        // 使用 10 分钟的超时时间，确保足够长
        SseEmitter emitter = new SseEmitter(600_000L);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                agentService.streamAgent(id, input, threadId, emitter);
                emitter.complete();
            } catch (Exception e) {
                log.error("Stream execution failed for agent {}", id, e);
                try {
                    emitter.completeWithError(e);
                } catch (Exception e2) {
                    log.error("Failed to complete emitter with error", e2);
                }
            } finally {
                executor.shutdown();
            }
        });
        return emitter;
    }

    @GetMapping("/chat-history/{threadId}")
    public R<List<ChatMessageEntity>> getChatHistory(@PathVariable String threadId) {
        return R.ok(agentService.getChatHistory(threadId));
    }
}
