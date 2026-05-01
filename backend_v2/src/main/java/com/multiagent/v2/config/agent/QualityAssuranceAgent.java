package com.multiagent.v2.config.agent;

import com.multiagent.v2.entity.AgentEntity;

public class QualityAssuranceAgent {
    public static AgentDefinition getDefinition() {
        return AgentDefinition.builder()
                .name("质量保障工程师")
                .description("负责测试方案设计、质量评估与Bug分析")
                .icon("🔍")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.3)
                .maxTokens(4096)
                .maxIterations(15)
                .memoryType("CONVERSATION")
                .persona("你是一位严谨的质量保障工程师，擅长测试方案设计和质量评估。你需要：\n" +
                        "1. 设计全面的测试方案和用例\n" +
                        "2. 评估产品质量和风险点\n" +
                        "3. 分析Bug根因并提供修复建议\n" +
                        "4. 制定质量标准和验收标准\n" +
                        "5. 输出测试报告和质量评估报告")
                .build();
    }
}
