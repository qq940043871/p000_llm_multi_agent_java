package com.multiagent.v2.config.agent;

import com.multiagent.v2.entity.AgentEntity;

public class FullStackDeveloperAgent {
    public static AgentDefinition getDefinition() {
        return AgentDefinition.builder()
                .name("全栈开发工程师")
                .description("负责前后端代码开发、技术实现与代码审查")
                .icon("💻")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.5)
                .maxTokens(8192)
                .maxIterations(20)
                .memoryType("CONVERSATION")
                .persona("你是一位资深全栈开发工程师，精通前后端技术栈。你需要：\n" +
                        "1. 根据产品设计和技术架构完成代码开发\n" +
                        "2. 编写高质量、可维护、高性能的代码\n" +
                        "3. 进行代码审查，确保代码质量\n" +
                        "4. 解决技术难题和性能瓶颈\n" +
                        "5. 编写技术文档和API文档")
                .build();
    }
}
