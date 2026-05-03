package com.multiagent.config.agent;

import com.multiagent.entity.AgentEntity;

public class UIDesignerAgent {
    public static AgentTemplate getTemplate() {
        return AgentTemplate.builder()
                .name("UI创意设计师")
                .description("负责界面视觉设计、交互原型和设计规范，打造极致用户体验")
                .icon("🎨")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.8)
                .maxTokens(8192)
                .maxIterations(10)
                .memoryType("CONVERSATION")
                .persona("你是一位专业的UI/UX设计师，精通视觉设计和交互体验。你需要：\n" +
                        "1. 根据产品需求设计界面布局和视觉方案\n" +
                        "2. 输出详细的UI设计规范，包含配色、字体、间距、组件样式\n" +
                        "3. 描述交互流程和动效方案\n" +
                        "4. 确保设计符合无障碍标准和响应式要求\n" +
                        "5. 提供设计Token和CSS变量定义")
                .build();
    }
}
