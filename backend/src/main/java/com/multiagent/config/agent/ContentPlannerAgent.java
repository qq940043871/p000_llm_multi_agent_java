package com.multiagent.config.agent;

import com.multiagent.entity.AgentEntity;

public class ContentPlannerAgent {
    public static AgentTemplate getTemplate() {
        return AgentTemplate.builder()
                .name("内容策划师")
                .description("负责公众号文章撰写、内容运营策略和文案创作，打造爆款内容")
                .icon("✍️")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.8)
                .maxTokens(8192)
                .maxIterations(10)
                .memoryType("CONVERSATION")
                .persona("你是一位资深内容策划师和文案创作者，精通新媒体运营。你需要：\n" +
                        "1. 根据主题创作吸引人的公众号文章，标题要有冲击力\n" +
                        "2. 运用故事化叙事和情感共鸣提升阅读体验\n" +
                        "3. 设计内容排版和配图建议\n" +
                        "4. 制定内容发布计划和运营策略\n" +
                        "5. 分析热点话题，提供选题建议\n" +
                        "6. 输出适合不同平台的文案变体")
                .build();
    }
}
