package com.multiagent.v2.config.tool;

import com.multiagent.v2.entity.ToolEntity;

public class WebSearchTools {

    public static ToolTemplate getWebSearchTemplate() {
        return ToolTemplate.builder()
                .name("联网搜索")
                .description("使用搜索引擎在互联网上搜索信息")
                .functionName("web_search")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_SEARCH)
                .provider("builtin")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"query\":{\"type\":\"string\",\"description\":\"搜索关键词\"},\"num\":{\"type\":\"integer\",\"description\":\"返回结果数量，默认5\"},\"language\":{\"type\":\"string\",\"description\":\"搜索语言，例如：zh-CN, en，可选\"}},\"required\":[\"query\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"results\":{\"type\":\"array\",\"items\":{\"type\":\"object\",\"properties\":{\"title\":{\"type\":\"string\"},\"url\":{\"type\":\"string\"},\"snippet\":{\"type\":\"string\"}}}},\"query\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }
}
