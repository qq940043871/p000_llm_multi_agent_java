package com.multiagent.v2.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class WorkspaceDTO {

    @NotBlank(message = "名称不能为空")
    private String name;

    private String description;
    private String mode;
    private List<AgentBinding> agentBindings;
    private String dispatchRules;
    private String outputConfig;
    private String sharedContext;
    private String toolPermissions;
    private String localPath;

    @Data
    public static class AgentBinding {
        private Long agentId;
        private String agentName;
        private String role;
        private String provider;
        private String modelName;
    }
}
