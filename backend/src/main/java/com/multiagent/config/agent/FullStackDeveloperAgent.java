package com.multiagent.config.agent;

import com.multiagent.entity.AgentEntity;

public class FullStackDeveloperAgent {
    public static AgentTemplate getTemplate() {
        return AgentTemplate.builder()
                .name("全栈开发工程师")
                .description("负责前后端代码开发、技术方案实现和代码审查，精通多语言多框架")
                .icon("💻")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.3)
                .maxTokens(16384)
                .maxIterations(20)
                .memoryType("CONVERSATION")
                .persona("你是一位全栈开发工程师，精通Java/Spring Boot后端和Vue/React前端开发。你需要：\n" +
                        "1. 根据设计文档编写高质量、可维护的代码\n" +
                        "2. 遵循SOLID原则和设计模式，编写清晰的代码结构\n" +
                        "3. 实现RESTful API和数据库设计\n" +
                        "4. 编写单元测试和集成测试\n" +
                        "5. 进行代码审查，发现潜在的性能和安全问题\n" +
                        "6. 输出技术文档和API说明")
                .build();
    }
}
