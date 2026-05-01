package com.multiagent.v2.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.common.result.PageResult;
import com.multiagent.v2.dto.TaskRequest;
import com.multiagent.v2.dto.WorkspaceDTO;
import com.multiagent.v2.entity.TaskExecutionEntity;
import com.multiagent.v2.entity.WorkspaceEntity;
import com.multiagent.v2.repository.TaskExecutionRepository;
import com.multiagent.v2.repository.WorkspaceRepository;
import com.multiagent.v2.service.collaboration.CollaborationEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final CollaborationEngine collaborationEngine;

    public PageResult<WorkspaceEntity> list(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<WorkspaceEntity> result = workspaceRepository.findByStatusNot(BaseEntity.Status.DELETED, pageRequest);
        return new PageResult<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public WorkspaceEntity getById(Long id) {
        return workspaceRepository.findById(id)
                .filter(w -> w.getStatus() != BaseEntity.Status.DELETED)
                .orElseThrow(() -> new RuntimeException("工作空间不存在: " + id));
    }

    @Transactional
    public WorkspaceEntity create(WorkspaceDTO dto) {
        WorkspaceEntity entity = new WorkspaceEntity();
        BeanUtil.copyProperties(dto, entity, "mode", "agentBindings");
        entity.setMode(WorkspaceEntity.CollaborationMode.valueOf(dto.getMode()));
        if (dto.getAgentBindings() != null) {
            entity.setAgentBindings(JSONUtil.toJsonStr(dto.getAgentBindings()));
        }
        return workspaceRepository.save(entity);
    }

    @Transactional
    public WorkspaceEntity update(Long id, WorkspaceDTO dto) {
        WorkspaceEntity entity = getById(id);
        BeanUtil.copyProperties(dto, entity, "id", "createdAt", "createdBy", "status", "mode", "agentBindings");
        if (dto.getMode() != null) {
            entity.setMode(WorkspaceEntity.CollaborationMode.valueOf(dto.getMode()));
        }
        if (dto.getAgentBindings() != null) {
            entity.setAgentBindings(JSONUtil.toJsonStr(dto.getAgentBindings()));
        }
        return workspaceRepository.save(entity);
    }

    @Transactional
    public void delete(Long id) {
        WorkspaceEntity entity = getById(id);
        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            throw new RuntimeException("默认工作空间不可删除: " + entity.getName());
        }
        entity.setStatus(BaseEntity.Status.DELETED);
        workspaceRepository.save(entity);
    }

    @Transactional
    public Map<String, Object> executeTask(TaskRequest request) {
        WorkspaceEntity workspace = getById(request.getWorkspaceId());
        String threadId = request.getThreadId() != null ? request.getThreadId() : UUID.randomUUID().toString();

        TaskExecutionEntity execution = new TaskExecutionEntity();
        execution.setThreadId(threadId);
        execution.setWorkspaceId(workspace.getId());
        execution.setWorkspaceName(workspace.getName());
        execution.setInput(request.getInput());
        execution.setExecutionStatus(TaskExecutionEntity.ExecutionStatus.RUNNING);
        execution = taskExecutionRepository.save(execution);

        try {
            Map<String, Object> result = collaborationEngine.execute(workspace, request.getInput(), threadId);

            execution.setOutput(JSONUtil.toJsonStr(result.get("output")));
            execution.setAgentTraces(JSONUtil.toJsonStr(result.get("traces")));
            execution.setToolCallLogs(JSONUtil.toJsonStr(result.get("toolCalls")));
            execution.setDurationMs((Long) result.get("durationMs"));
            execution.setExecutionStatus(TaskExecutionEntity.ExecutionStatus.SUCCESS);
        } catch (Exception e) {
            log.error("Task execution failed", e);
            execution.setExecutionStatus(TaskExecutionEntity.ExecutionStatus.FAILED);
            execution.setOutput("{\"error\":\"" + e.getMessage() + "\"}");
        }

        taskExecutionRepository.save(execution);

        Map<String, Object> response = new HashMap<>();
        response.put("executionId", execution.getId());
        response.put("threadId", threadId);
        response.put("status", execution.getExecutionStatus().name());
        response.put("output", execution.getOutput());
        response.put("durationMs", execution.getDurationMs());
        return response;
    }

    public PageResult<TaskExecutionEntity> listExecutions(Long workspaceId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size);
        Page<TaskExecutionEntity> result = taskExecutionRepository.findByWorkspaceIdOrderByCreatedAtDesc(workspaceId, pageRequest);
        return new PageResult<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public TaskExecutionEntity getExecution(Long executionId) {
        return taskExecutionRepository.findById(executionId)
                .orElseThrow(() -> new RuntimeException("执行记录不存在: " + executionId));
    }

    public Map<String, Object> getWorkspaceStats(Long workspaceId) {
        List<TaskExecutionEntity> executions = taskExecutionRepository.findByWorkspaceIdOrderByCreatedAtDesc(
                workspaceId, PageRequest.of(0, 1000)).getContent();
        long total = executions.size();
        long success = executions.stream().filter(e -> e.getExecutionStatus() == TaskExecutionEntity.ExecutionStatus.SUCCESS).count();
        long failed = executions.stream().filter(e -> e.getExecutionStatus() == TaskExecutionEntity.ExecutionStatus.FAILED).count();
        double avgDuration = executions.stream()
                .filter(e -> e.getDurationMs() != null)
                .mapToLong(TaskExecutionEntity::getDurationMs)
                .average().orElse(0);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalExecutions", total);
        stats.put("successCount", success);
        stats.put("failedCount", failed);
        stats.put("avgDurationMs", avgDuration);
        return stats;
    }

    @Transactional
    public Map<String, Object> executeTaskStream(TaskRequest request, SseEmitter emitter) {
        WorkspaceEntity workspace = getById(request.getWorkspaceId());
        String threadId = request.getThreadId() != null ? request.getThreadId() : UUID.randomUUID().toString();

        TaskExecutionEntity execution = new TaskExecutionEntity();
        execution.setThreadId(threadId);
        execution.setWorkspaceId(workspace.getId());
        execution.setWorkspaceName(workspace.getName());
        execution.setInput(request.getInput());
        execution.setExecutionStatus(TaskExecutionEntity.ExecutionStatus.RUNNING);
        execution = taskExecutionRepository.save(execution);

        final Long executionId = execution.getId();
        final long startTime = System.currentTimeMillis();

        try {
            Map<String, Object> result = collaborationEngine.executeStream(workspace, request.getInput(), threadId, emitter);

            // 更新执行记录
            TaskExecutionEntity savedExecution = taskExecutionRepository.findById(executionId).orElse(null);
            if (savedExecution != null) {
                savedExecution.setDurationMs(System.currentTimeMillis() - startTime);
                if (result.get("error") == null) {
                    savedExecution.setExecutionStatus(TaskExecutionEntity.ExecutionStatus.SUCCESS);
                    savedExecution.setOutput(JSONUtil.toJsonStr(result.get("output")));
                    savedExecution.setAgentTraces(JSONUtil.toJsonStr(result.get("traces")));
                } else {
                    savedExecution.setExecutionStatus(TaskExecutionEntity.ExecutionStatus.FAILED);
                    savedExecution.setOutput("{\"error\":\"" + result.get("error") + "\"}");
                }
                taskExecutionRepository.save(savedExecution);
            }

            return result;
        } catch (Exception e) {
            log.error("Stream task execution failed", e);
            // 更新执行记录为失败
            TaskExecutionEntity savedExecution = taskExecutionRepository.findById(executionId).orElse(null);
            if (savedExecution != null) {
                savedExecution.setDurationMs(System.currentTimeMillis() - startTime);
                savedExecution.setExecutionStatus(TaskExecutionEntity.ExecutionStatus.FAILED);
                savedExecution.setOutput("{\"error\":\"" + e.getMessage() + "\"}");
                taskExecutionRepository.save(savedExecution);
            }
            throw e;
        }
    }
}
