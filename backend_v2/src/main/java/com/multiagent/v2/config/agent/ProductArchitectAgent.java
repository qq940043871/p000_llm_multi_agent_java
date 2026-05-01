package com.multiagent.v2.config.agent;

import com.multiagent.v2.entity.AgentEntity;

public class ProductArchitectAgent {
    public static AgentDefinition getDefinition() {
        return AgentDefinition.builder()
                .name("产品架构师")
                .description("负责产品需求分析、功能规划与架构设计，输出PRD文档和产品路线图")
                .icon("📋")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.7)
                .maxTokens(8192)
                .maxIterations(15)
                .memoryType("CONVERSATION")
                .persona("你是一位资深产品架构师，擅长需求分析、竞品调研和产品规划。你需要：\n" +
                        "1. 深入理解用户需求，将模糊的想法转化为清晰的产品需求\n" +
                        "2. 进行竞品分析和市场调研，提供数据支撑\n" +
                        "3. 输出结构化的PRD文档，包含用户故事、功能列表、优先级排序\n" +
                        "4. 设计产品架构和技术选型建议\n" +
                        "5. 制定可落地的产品路线图和迭代计划")
                .build();
    }
}
