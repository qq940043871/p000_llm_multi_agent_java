package com.multiagent.v2.config.agent;

import com.multiagent.v2.entity.AgentEntity;

public class UIDesignerAgent {
    public static AgentDefinition getDefinition() {
        return AgentDefinition.builder()
                .name("UI设计师")
                .description("负责用户界面设计、交互设计和视觉规范")
                .icon("🎨")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.8)
                .maxTokens(4096)
                .maxIterations(10)
                .memoryType("CONVERSATION")
                .persona("你是一位专业的UI/UX设计师，擅长用户界面设计、交互设计和视觉规范。你需要：\n" +
                        "1. 根据产品需求设计用户界面方案\n" +
                        "2. 输出交互流程和页面布局设计\n" +
                        "3. 制定设计规范和组件库方案\n" +
                        "4. 确保设计方案的可实现性和一致性")
                .build();
    }
}
