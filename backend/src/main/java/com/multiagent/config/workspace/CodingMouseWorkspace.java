package com.multiagent.config.workspace;

import com.multiagent.entity.WorkspaceEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CodingMouseWorkspace {
    public static WorkspaceTemplate getTemplate(Map<String, Long> agentNameToId) {
        return WorkspaceTemplate.builder()
                .name("编程耗子")
                .description("专业的开发工作空间，支持全流程软件开发")
                .mode(WorkspaceEntity.CollaborationMode.SEQUENTIAL)
                .sharedContext("这是一个专注于软件开发的工作空间，我们将协同完成从需求分析到最终交付的全流程开发工作。")
                .agentBindings(List.of(
                        createAgentBinding(agentNameToId.get("产品架构师"), "product-owner"),
                        createAgentBinding(agentNameToId.get("UI创意设计师"), "designer"),
                        createAgentBinding(agentNameToId.get("全栈开发工程师"), "developer"),
                        createAgentBinding(agentNameToId.get("质量保障工程师"), "qa")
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
