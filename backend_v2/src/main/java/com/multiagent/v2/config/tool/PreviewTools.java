package com.multiagent.v2.config.tool;

import com.multiagent.v2.entity.ToolEntity;

public class PreviewTools {

    public static ToolTemplate getOpenPreviewTemplate() {
        return ToolTemplate.builder()
                .name("打开预览")
                .description("在浏览器中打开指定的URL或本地文件进行预览")
                .functionName("preview_open")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_PREVIEW)
                .provider("builtin")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"url\":{\"type\":\"string\",\"description\":\"要预览的URL或文件路径\"},\"previewType\":{\"type\":\"string\",\"description\":\"预览类型：web（网页）或 file（文件），默认web\"}},\"required\":[\"url\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"message\":{\"type\":\"string\"},\"url\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }
}
