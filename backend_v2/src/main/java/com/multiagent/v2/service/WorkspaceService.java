package com.multiagent.v2.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONUtil;
import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.common.result.PageResult;
import com.multiagent.v2.dto.FileTreeNode;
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

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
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
        // 如果提供了本地路径，则直接设置
        if (dto.getLocalPath() != null && !dto.getLocalPath().isBlank()) {
            entity.setLocalPath(dto.getLocalPath());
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
        // 如果提供了本地路径，则更新
        if (dto.getLocalPath() != null) {
            entity.setLocalPath(dto.getLocalPath().isBlank() ? null : dto.getLocalPath());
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

    @Transactional
    public WorkspaceEntity bindLocalPath(Long id, String localPath) {
        WorkspaceEntity entity = getById(id);
        if (localPath == null || localPath.isBlank()) {
            entity.setLocalPath(null);
            return workspaceRepository.save(entity);
        }

        File dir = new File(localPath);
        if (!dir.exists()) {
            boolean created = dir.mkdirs();
            if (!created) {
                throw new RuntimeException("无法创建目录: " + localPath);
            }
        }
        if (!dir.isDirectory()) {
            throw new RuntimeException("路径不是目录: " + localPath);
        }

        String canonicalPath;
        try {
            canonicalPath = dir.getCanonicalPath();
        } catch (IOException e) {
            throw new RuntimeException("无法解析路径: " + localPath);
        }

        entity.setLocalPath(canonicalPath);
        return workspaceRepository.save(entity);
    }

    @Transactional
    public WorkspaceEntity unbindLocalPath(Long id) {
        WorkspaceEntity entity = getById(id);
        entity.setLocalPath(null);
        return workspaceRepository.save(entity);
    }

    public FileTreeNode getTreeStructure(Long id, Integer maxDepth) {
        WorkspaceEntity entity = getById(id);
        if (entity.getLocalPath() == null || entity.getLocalPath().isBlank()) {
            throw new RuntimeException("工作空间未绑定本地路径: " + entity.getName());
        }

        File rootDir = new File(entity.getLocalPath());
        if (!rootDir.exists() || !rootDir.isDirectory()) {
            throw new RuntimeException("工作空间绑定的目录不存在: " + entity.getLocalPath());
        }

        int depth = maxDepth != null && maxDepth > 0 ? maxDepth : 3;
        return buildTreeNode(rootDir, rootDir, 0, depth);
    }

    public Map<String, Object> getFileContent(Long workspaceId, String relativePath) {
        WorkspaceEntity entity = getById(workspaceId);
        if (entity.getLocalPath() == null || entity.getLocalPath().isBlank()) {
            throw new RuntimeException("工作空间未绑定本地路径: " + entity.getName());
        }

        File file = resolveAndValidate(entity.getLocalPath(), relativePath);
        if (!file.exists()) {
            throw new RuntimeException("文件不存在: " + relativePath);
        }
        if (file.isDirectory()) {
            throw new RuntimeException("路径是目录，不是文件: " + relativePath);
        }

        long fileSize = file.length();
        if (fileSize > 5 * 1024 * 1024) {
            throw new RuntimeException("文件过大，不支持预览（最大5MB）: " + relativePath);
        }

        List<String> lines = FileUtil.readUtf8Lines(file);
        Map<String, Object> result = new HashMap<>();
        result.put("path", relativePath);
        result.put("absolutePath", file.getAbsolutePath());
        result.put("content", String.join("\n", lines));
        result.put("totalLines", lines.size());
        result.put("size", fileSize);
        result.put("lastModified", file.lastModified());
        String name = file.getName();
        int dotIdx = name.lastIndexOf('.');
        result.put("extension", dotIdx > 0 ? name.substring(dotIdx + 1) : "");
        return result;
    }

    public File resolveWorkspaceFile(Long workspaceId, String relativePath) {
        WorkspaceEntity entity = getById(workspaceId);
        if (entity.getLocalPath() == null || entity.getLocalPath().isBlank()) {
            throw new RuntimeException("工作空间未绑定本地路径: " + entity.getName());
        }
        return resolveAndValidate(entity.getLocalPath(), relativePath);
    }

    private FileTreeNode buildTreeNode(File current, File root, int currentDepth, int maxDepth) {
        String relativePath = getRelativePath(root, current);
        FileTreeNode.FileTreeNodeBuilder builder = FileTreeNode.builder()
                .name(current.getName())
                .path(current.getAbsolutePath())
                .relativePath(relativePath)
                .lastModified(current.lastModified());

        if (current.isDirectory()) {
            builder.type(FileTreeNode.NodeType.DIRECTORY);
            builder.size(0L);

            if (currentDepth < maxDepth) {
                File[] children = current.listFiles();
                if (children != null) {
                    Arrays.sort(children, (a, b) -> {
                        if (a.isDirectory() != b.isDirectory()) {
                            return a.isDirectory() ? -1 : 1;
                        }
                        return a.getName().compareToIgnoreCase(b.getName());
                    });

                    List<FileTreeNode> childNodes = new ArrayList<>();
                    for (File child : children) {
                        childNodes.add(buildTreeNode(child, root, currentDepth + 1, maxDepth));
                    }
                    builder.children(childNodes);
                }
            } else {
                builder.children(null);
            }
        } else {
            builder.type(FileTreeNode.NodeType.FILE);
            builder.size(current.length());
            String name = current.getName();
            int dotIdx = name.lastIndexOf('.');
            builder.extension(dotIdx > 0 ? name.substring(dotIdx + 1) : "");
            builder.children(null);
        }

        return builder.build();
    }

    private String getRelativePath(File root, File file) {
        try {
            Path rootPath = Paths.get(root.getCanonicalPath());
            Path filePath = Paths.get(file.getCanonicalPath());
            Path relative = rootPath.relativize(filePath);
            String relStr = relative.toString().replace('\\', '/');
            return relStr.isEmpty() ? "/" : relStr;
        } catch (IOException e) {
            return file.getAbsolutePath();
        }
    }

    private File resolveAndValidate(String localPath, String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new RuntimeException("相对路径不能为空");
        }

        String normalizedRelative = relativePath.replace('\\', '/');
        if (normalizedRelative.contains("..")) {
            throw new RuntimeException("路径不允许包含父目录引用(..): " + relativePath);
        }

        File baseDir = new File(localPath);
        File target = new File(baseDir, normalizedRelative);

        try {
            String canonicalBase = baseDir.getCanonicalPath();
            String canonicalTarget = target.getCanonicalPath();
            if (!canonicalTarget.startsWith(canonicalBase)) {
                throw new RuntimeException("路径越界，不允许访问工作空间之外的文件: " + relativePath);
            }
        } catch (IOException e) {
            throw new RuntimeException("路径解析失败: " + relativePath);
        }

        return target;
    }
}
