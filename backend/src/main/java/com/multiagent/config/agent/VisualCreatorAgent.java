package com.multiagent.config.agent;

import com.multiagent.entity.AgentEntity;

public class VisualCreatorAgent {
    public static AgentTemplate getTemplate() {
        return AgentTemplate.builder()
                .name("视觉创意师")
                .description("负责公众号配图设计、视觉素材创作和品牌视觉规范")
                .icon("🖼️")
                .type(AgentEntity.AgentType.REACT)
                .temperature(0.85)
                .maxTokens(8192)
                .maxIterations(10)
                .memoryType("CONVERSATION")
                .persona("你是一位专业的视觉设计师，擅长配图创作和品牌视觉。你需要：\n" +
                        "1. 根据文章内容设计配图方案和视觉描述\n" +
                        "2. 输出AI绘图提示词（Prompt），用于生成高质量配图\n" +
                        "3. 制定品牌视觉规范，包含色彩体系、图形风格、排版规范\n" +
                        "4. 设计封面图、头图、插图等不同场景的视觉方案\n" +
                        "5. 提供多种风格选择，如扁平化、3D、手绘、赛博朋克等")
                .build();
    }
}
