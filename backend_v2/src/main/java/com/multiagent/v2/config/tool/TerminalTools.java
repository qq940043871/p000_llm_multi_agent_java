package com.multiagent.v2.config.tool;

import com.multiagent.v2.entity.ToolEntity;

public class TerminalTools {

    public static ToolTemplate getExecuteCommandTemplate() {
        return ToolTemplate.builder()
                .name("执行终端命令")
                .description("在终端中执行命令并返回输出结果")
                .functionName("terminal_execute")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_TERMINAL)
                .provider("builtin")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"command\":{\"type\":\"string\",\"description\":\"要执行的命令，例如：dir 或 ls\"},\"workingDirectory\":{\"type\":\"string\",\"description\":\"工作目录，可选，默认为项目根目录\"},\"timeout\":{\"type\":\"integer\",\"description\":\"超时时间（毫秒），默认30000\"},\"blocking\":{\"type\":\"boolean\",\"description\":\"是否阻塞等待命令完成，默认true\"}},\"required\":[\"command\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"exitCode\":{\"type\":\"integer\"},\"stdout\":{\"type\":\"string\"},\"stderr\":{\"type\":\"string\"},\"command\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }
}
