package com.multiagent.v2.entity;

import com.multiagent.v2.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "t_workspace_v2")
public class WorkspaceEntity extends BaseEntity {

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 512)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 32, nullable = false)
    private CollaborationMode mode = CollaborationMode.ROUTING;

    @Column(columnDefinition = "TEXT")
    private String agentBindings;

    @Column(columnDefinition = "TEXT")
    private String dispatchRules;

    @Column(columnDefinition = "TEXT")
    private String outputConfig;

    @Column(columnDefinition = "TEXT")
    private String sharedContext;

    @Column(columnDefinition = "TEXT")
    private String toolPermissions;

    @Column(nullable = false)
    private Boolean isDefault = false;

    @Column(length = 1024)
    private String localPath;

    public enum CollaborationMode {
        ROUTING, SEQUENTIAL, PARALLEL, SUPERVISOR, LOOP
    }
}
