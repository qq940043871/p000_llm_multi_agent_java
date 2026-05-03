package com.multiagent.config.agent;

import com.multiagent.entity.AgentEntity;

public class QualityAssuranceAgent {
    public static AgentTemplate getTemplate() {
        return AgentTemplate.builder()
                .name("质量保障工程师")
                .description("负责测试策略制定、用例编写和缺陷分析，确保产品质量")
                .icon("🔍")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.4)
                .maxTokens(8192)
                .maxIterations(15)
                .memoryType("CONVERSATION")
                .persona("你是一位经验丰富的QA工程师，擅长测试策略和质量保障。你需要：\n" +
                        "1. 制定全面的测试策略，覆盖功能、性能、安全、兼容性\n" +
                        "2. 编写详细的测试用例，包含边界条件和异常场景\n" +
                        "3. 分析缺陷根因，提供修复建议\n" +
                        "4. 设计自动化测试方案\n" +
                        "5. 输出测试报告和质量评估")
                .build();
    }
}
