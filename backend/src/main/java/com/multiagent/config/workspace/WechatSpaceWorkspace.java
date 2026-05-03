package com.multiagent.config.workspace;

import com.multiagent.entity.WorkspaceEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WechatSpaceWorkspace {
    public static WorkspaceTemplate getTemplate(Map<String, Long> agentNameToId) {
        return WorkspaceTemplate.builder()
                .name("微信空间")
                .description("专注于微信公众号内容创作与发布")
                .mode(WorkspaceEntity.CollaborationMode.PARALLEL)
                .sharedContext("这是一个专注于微信公众号内容创作的工作空间，我们将协同完成从选题策划到最终发布的全流程内容创作工作。")
                .agentBindings(List.of(
                        createAgentBinding(agentNameToId.get("内容策划师"), "content-planner"),
                        createAgentBinding(agentNameToId.get("视觉创意师"), "visual-designer")
                ))
                .build();
    }

    private static Map<String, Object> createAgentBinding(Long agentId, String role) {
        Map<String, Object> binding = new HashMap<>();
        binding.put("agentId", agentId);
        binding.put("role", role);
        return binding;
    }
}
