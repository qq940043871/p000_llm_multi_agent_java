package com.multiagent.controller;

import com.multiagent.common.result.PageResult;
import com.multiagent.common.result.R;
import com.multiagent.dto.AgentDTO;
import com.multiagent.entity.AgentEntity;
import com.multiagent.entity.ChatMessageEntity;
import com.multiagent.service.AgentExecutorService;
import com.multiagent.service.AgentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final AgentExecutorService agentExecutorService;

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
    public Flux<String> stream(
            @PathVariable Long id,
            @RequestParam String input,
            @RequestParam(required = false) String threadId) {
        AgentEntity agent = agentService.getById(id);
        Map<String, Object> prepare = agentService.runAgentStreamPrepare(id, input, threadId);
        String finalThreadId = (String) prepare.get("threadId");

        StringBuilder fullContent = new StringBuilder();
        return agentExecutorService.executeStream(agent, input, finalThreadId)
                .doOnNext(fullContent::append)
                .doOnComplete(() -> {
                    agentService.saveFinalMessage(finalThreadId, id, fullContent.toString());
                    log.info("Stream completed, saved {} characters", fullContent.length());
                })
                .doOnError(err -> log.error("Stream error", err));
    }

    @GetMapping("/chat-history/{threadId}")
    public R<List<ChatMessageEntity>> getChatHistory(@PathVariable String threadId) {
        return R.ok(agentService.getChatHistory(threadId));
    }
}
