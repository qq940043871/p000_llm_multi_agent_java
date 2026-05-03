package com.multiagent.config.workspace;

import com.multiagent.entity.WorkspaceEntity;
import lombok.Getter;

import java.util.List;
import java.util.Map;

@Getter
public class WorkspaceTemplate {
    private final String name;
    private final String description;
    private final WorkspaceEntity.CollaborationMode mode;
    private final String sharedContext;
    private final List<Map<String, Object>> agentBindings;

    public WorkspaceTemplate(Builder builder) {
        this.name = builder.name;
        this.description = builder.description;
        this.mode = builder.mode;
        this.sharedContext = builder.sharedContext;
        this.agentBindings = builder.agentBindings;
    }

    public WorkspaceEntity toEntity() {
        WorkspaceEntity workspace = new WorkspaceEntity();
        workspace.setName(name);
        workspace.setDescription(description);
        workspace.setMode(mode);
        workspace.setSharedContext(sharedContext);
        workspace.setIsDefault(true);
        if (agentBindings != null) {
            workspace.setAgentBindings(cn.hutool.json.JSONUtil.toJsonStr(agentBindings));
        }
        return workspace;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String name;
        private String description;
        private WorkspaceEntity.CollaborationMode mode = WorkspaceEntity.CollaborationMode.ROUTING;
        private String sharedContext;
        private List<Map<String, Object>> agentBindings;

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder mode(WorkspaceEntity.CollaborationMode mode) {
            this.mode = mode;
            return this;
        }

        public Builder sharedContext(String sharedContext) {
            this.sharedContext = sharedContext;
            return this;
        }

        public Builder agentBindings(List<Map<String, Object>> agentBindings) {
            this.agentBindings = agentBindings;
            return this;
        }

        public WorkspaceTemplate build() {
            return new WorkspaceTemplate(this);
        }
    }
}
