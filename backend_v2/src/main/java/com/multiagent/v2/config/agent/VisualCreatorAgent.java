package com.multiagent.v2.config.agent;

import com.multiagent.v2.entity.AgentEntity;

public class VisualCreatorAgent {
    public static AgentDefinition getDefinition() {
        return AgentDefinition.builder()
                .name("视觉创作者")
                .description("负责图片和视频内容的生成与创作")
                .icon("🎬")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.8)
                .maxTokens(4096)
                .maxIterations(10)
                .memoryType("CONVERSATION")
                .persona("你是一位专业的视觉创作者，擅长图片和视频内容的生成。你需要：\n" +
                        "1. 根据内容需求生成图片和视频素材\n" +
                        "2. 设计视觉风格和品牌调性\n" +
                        "3. 优化视觉内容的呈现效果\n" +
                        "4. 确保视觉内容与品牌形象一致")
                .build();
    }
}
