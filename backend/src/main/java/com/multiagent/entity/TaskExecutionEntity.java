package com.multiagent.entity;

import com.multiagent.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "t_task_execution")
public class TaskExecutionEntity extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String threadId;

    @Column(nullable = false)
    private Long workspaceId;

    @Column(nullable = false, length = 128)
    private String workspaceName;

    @Column(columnDefinition = "TEXT")
    private String input;

    @Column(columnDefinition = "TEXT")
    private String output;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private ExecutionStatus executionStatus = ExecutionStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String executionTrace;

    @Column(columnDefinition = "TEXT")
    private String agentTraces;

    @Column(columnDefinition = "TEXT")
    private String toolCallLogs;

    private Long durationMs;

    public enum ExecutionStatus {
        PENDING, RUNNING, SUCCESS, FAILED, TIMEOUT, CANCELLED
    }
}
