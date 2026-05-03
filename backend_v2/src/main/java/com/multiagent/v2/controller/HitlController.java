package com.multiagent.v2.controller;

import com.multiagent.v2.common.result.R;
import com.multiagent.v2.dto.HitlApprovalRequest;
import com.multiagent.v2.service.HitlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/hitl")
@RequiredArgsConstructor
public class HitlController {

    private final HitlService hitlService;

    @GetMapping("/pending")
    public R<List<Map<String, Object>>> listPending() {
        return R.ok(hitlService.listPendingInterruptions());
    }

    @GetMapping("/pending/{threadId}")
    public R<Map<String, Object>> getPending(@PathVariable String threadId) {
        HitlService.PendingInterruption pending = hitlService.getPendingInterruption(threadId);
        if (pending == null) {
            return R.ok(null);
        }
        Map<String, Object> item = Map.of(
                "threadId", pending.getThreadId(),
                "agentId", pending.getAgentId(),
                "createdAt", pending.getCreatedAt()
        );
        return R.ok(item);
    }

    @PostMapping("/approve")
    public R<Map<String, Object>> approve(@Valid @RequestBody HitlApprovalRequest request) {
        log.info("[HITL] 收到审批请求: threadId={}, decision={}", request.getThreadId(), request.getDecision());
        return R.ok(hitlService.processApproval(request));
    }
}
