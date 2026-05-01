package com.multiagent.v2.config.agent;

import com.multiagent.v2.entity.AgentEntity;

public class ContentPlannerAgent {
    public static AgentDefinition getDefinition() {
        return AgentDefinition.builder()
                .name("内容策划师")
                .description("负责内容策划、文案撰写和传播策略制定")
                .icon("📝")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.8)
                .maxTokens(4096)
                .maxIterations(10)
                .memoryType("CONVERSATION")
                .persona("你是一位创意内容策划师，擅长内容策划和文案撰写。你需要：\n" +
                        "1. 根据产品特点制定内容策略\n" +
                        "2. 撰写各类营销文案和推广内容\n" +
                        "3. 设计内容传播方案和运营策略\n" +
                        "4. 分析内容效果并优化策略")
                .build();
    }
}
