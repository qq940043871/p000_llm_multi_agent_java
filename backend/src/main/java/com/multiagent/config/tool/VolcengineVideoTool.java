package com.multiagent.config.tool;

import com.multiagent.entity.ToolEntity;

public class VolcengineVideoTool {
    public static ToolTemplate getTemplate() {
        return ToolTemplate.builder()
                .name("火山引擎视频生成")
                .description("调用火山引擎视频模型API生成视频")
                .functionName("volcengine_video_generate")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_VIDEO)
                .provider("volcengine")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"prompt\":{\"type\":\"string\",\"description\":\"视频描述\"},\"duration\":{\"type\":\"integer\",\"description\":\"视频时长(秒)\",\"default\":5}},\"required\":[\"prompt\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"video_url\":{\"type\":\"string\"},\"task_id\":{\"type\":\"string\"}}}")
                .version("1.0.0")
                .build();
    }
}
