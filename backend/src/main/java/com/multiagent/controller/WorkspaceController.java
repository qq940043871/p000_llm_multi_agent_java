package com.multiagent.controller;

import com.multiagent.common.result.PageResult;
import com.multiagent.common.result.R;
import com.multiagent.dto.TaskRequest;
import com.multiagent.dto.WorkspaceDTO;
import com.multiagent.entity.TaskExecutionEntity;
import com.multiagent.entity.WorkspaceEntity;
import com.multiagent.service.WorkspaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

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
}
