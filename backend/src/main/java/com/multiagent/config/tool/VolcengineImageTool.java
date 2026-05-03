package com.multiagent.config.tool;

import com.multiagent.entity.ToolEntity;

public class VolcengineImageTool {
    public static ToolTemplate getTemplate() {
        return ToolTemplate.builder()
                .name("火山引擎图片生成")
                .description("调用火山引擎图片模型API生成图片")
                .functionName("volcengine_image_generate")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_IMAGE)
                .provider("volcengine")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"prompt\":{\"type\":\"string\",\"description\":\"图片描述\"},\"size\":{\"type\":\"string\",\"description\":\"图片尺寸\",\"default\":\"1024x1024\"}},\"required\":[\"prompt\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"image_url\":{\"type\":\"string\"},\"task_id\":{\"type\":\"string\"}}}")
                .version("1.0.0")
                .build();
    }
}
