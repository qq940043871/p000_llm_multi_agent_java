package com.multiagent.v2.controller;

import com.multiagent.v2.common.result.PageResult;
import com.multiagent.v2.common.result.R;
import com.multiagent.v2.dto.FileTreeNode;
import com.multiagent.v2.dto.TaskRequest;
import com.multiagent.v2.dto.WorkspaceDTO;
import com.multiagent.v2.entity.TaskExecutionEntity;
import com.multiagent.v2.entity.WorkspaceEntity;
import com.multiagent.v2.service.WorkspaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping("/v1/workspaces")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    @GetMapping
    public R<PageResult<WorkspaceEntity>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return R.ok(workspaceService.list(page, size));
    }

    @GetMapping("/{id}")
    public R<WorkspaceEntity> getById(@PathVariable Long id) {
        return R.ok(workspaceService.getById(id));
    }

    @PostMapping
    public R<WorkspaceEntity> create(@Valid @RequestBody WorkspaceDTO dto) {
        return R.ok(workspaceService.create(dto));
    }

    @PutMapping("/{id}")
    public R<WorkspaceEntity> update(@PathVariable Long id, @Valid @RequestBody WorkspaceDTO dto) {
        return R.ok(workspaceService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        workspaceService.delete(id);
        return R.ok();
    }

    @PostMapping("/execute")
    public R<Map<String, Object>> executeTask(@Valid @RequestBody TaskRequest request) {
        return R.ok(workspaceService.executeTask(request));
    }

    @GetMapping("/{id}/executions")
    public R<PageResult<TaskExecutionEntity>> listExecutions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return R.ok(workspaceService.listExecutions(id, page, size));
    }

    @GetMapping("/executions/{executionId}")
    public R<TaskExecutionEntity> getExecution(@PathVariable Long executionId) {
        return R.ok(workspaceService.getExecution(executionId));
    }

    @GetMapping("/{id}/stats")
    public R<Map<String, Object>> getStats(@PathVariable Long id) {
        return R.ok(workspaceService.getWorkspaceStats(id));
    }

    @PostMapping(value = "/execute/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter executeTaskStream(@Valid @RequestBody TaskRequest request) {
        // 使用 10 分钟的超时时间，确保足够长
        SseEmitter emitter = new SseEmitter(600_000L);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                workspaceService.executeTaskStream(request, emitter);
                emitter.complete();
            } catch (Exception e) {
                log.error("Stream execution failed for workspace {}", request.getWorkspaceId(), e);
                try {
                    emitter.completeWithError(e);
                } catch (Exception ex) {
                    log.error("Failed to complete emitter with error", ex);
                }
            } finally {
                executor.shutdown();
            }
        });
        return emitter;
    }

    @PutMapping("/{id}/bind-path")
    public R<WorkspaceEntity> bindLocalPath(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String localPath = body.get("localPath");
        return R.ok(workspaceService.bindLocalPath(id, localPath));
    }

    @DeleteMapping("/{id}/bind-path")
    public R<WorkspaceEntity> unbindLocalPath(@PathVariable Long id) {
        return R.ok(workspaceService.unbindLocalPath(id));
    }

    @GetMapping("/{id}/tree")
    public R<FileTreeNode> getTreeStructure(
            @PathVariable Long id,
            @RequestParam(required = false) Integer maxDepth) {
        return R.ok(workspaceService.getTreeStructure(id, maxDepth));
    }

    @GetMapping("/{id}/file-content")
    public R<Map<String, Object>> getFileContent(
            @PathVariable Long id,
            @RequestParam String path) {
        return R.ok(workspaceService.getFileContent(id, path));
    }
}
