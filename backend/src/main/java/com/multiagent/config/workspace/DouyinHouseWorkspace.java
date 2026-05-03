package com.multiagent.config.workspace;

import com.multiagent.entity.WorkspaceEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DouyinHouseWorkspace {
    public static WorkspaceTemplate getTemplate(Map<String, Long> agentNameToId) {
        return WorkspaceTemplate.builder()
                .name("抖音小屋")
                .description("专注于短视频内容创作与剪辑")
                .mode(WorkspaceEntity.CollaborationMode.PARALLEL)
                .sharedContext("这是一个专注于短视频内容创作的工作空间，我们将协同完成从脚本策划到视频生成的全流程创作工作。")
                .agentBindings(List.of(
                        createAgentBinding(agentNameToId.get("内容策划师"), "script-writer"),
                        createAgentBinding(agentNameToId.get("视觉创意师"), "video-designer")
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
