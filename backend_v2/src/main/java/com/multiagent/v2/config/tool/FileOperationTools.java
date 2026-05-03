package com.multiagent.v2.config.tool;

import com.multiagent.v2.entity.ToolEntity;

public class FileOperationTools {

    public static ToolTemplate getCreateFileTemplate() {
        return ToolTemplate.builder()
                .name("创建文件")
                .description("在指定路径创建新文件，可以写入初始内容")
                .functionName("file_create")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_FILE)
                .provider("builtin")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"filePath\":{\"type\":\"string\",\"description\":\"文件完整路径，例如：d:/project/test.txt\"},\"content\":{\"type\":\"string\",\"description\":\"文件初始内容，可为空\"},\"overwrite\":{\"type\":\"boolean\",\"description\":\"如果文件已存在是否覆盖，默认false\"}},\"required\":[\"filePath\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"message\":{\"type\":\"string\"},\"filePath\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getReadFileTemplate() {
        return ToolTemplate.builder()
                .name("阅读文件")
                .description("读取指定文件的内容")
                .functionName("file_read")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_FILE)
                .provider("builtin")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"filePath\":{\"type\":\"string\",\"description\":\"文件完整路径\"},\"offset\":{\"type\":\"integer\",\"description\":\"开始读取的行号，从0开始，可选\"},\"limit\":{\"type\":\"integer\",\"description\":\"读取的行数限制，可选\"}},\"required\":[\"filePath\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"content\":{\"type\":\"string\"},\"filePath\":{\"type\":\"string\"},\"totalLines\":{\"type\":\"integer\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getListFilesTemplate() {
        return ToolTemplate.builder()
                .name("查询文件列表")
                .description("列出指定目录下的所有文件和子目录")
                .functionName("file_list")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_FILE)
                .provider("builtin")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"directoryPath\":{\"type\":\"string\",\"description\":\"目录路径\"},\"pattern\":{\"type\":\"string\",\"description\":\"文件名匹配模式，例如：*.java，可选\"},\"recursive\":{\"type\":\"boolean\",\"description\":\"是否递归查找子目录，默认false\"}},\"required\":[\"directoryPath\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"files\":{\"type\":\"array\",\"items\":{\"type\":\"object\",\"properties\":{\"name\":{\"type\":\"string\"},\"path\":{\"type\":\"string\"},\"isDirectory\":{\"type\":\"boolean\"},\"size\":{\"type\":\"integer\"}}}},\"directoryPath\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getEditFileTemplate() {
        return ToolTemplate.builder()
                .name("编辑文件")
                .description("编辑文件内容，支持替换文本或追加内容")
                .functionName("file_edit")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_FILE)
                .provider("builtin")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"filePath\":{\"type\":\"string\",\"description\":\"文件完整路径\"},\"oldString\":{\"type\":\"string\",\"description\":\"要替换的旧文本，可选\"},\"newString\":{\"type\":\"string\",\"description\":\"新文本，可选\"},\"appendContent\":{\"type\":\"string\",\"description\":\"要追加的内容，可选\"},\"mode\":{\"type\":\"string\",\"description\":\"编辑模式：replace（替换）或 append（追加），默认replace\"}},\"required\":[\"filePath\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"message\":{\"type\":\"string\"},\"filePath\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getDeleteFileTemplate() {
        return ToolTemplate.builder()
                .name("删除文件")
                .description("删除指定文件或目录")
                .functionName("file_delete")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_FILE)
                .provider("builtin")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"filePath\":{\"type\":\"string\",\"description\":\"文件或目录路径\"},\"recursive\":{\"type\":\"boolean\",\"description\":\"是否递归删除目录，默认false\"}},\"required\":[\"filePath\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"message\":{\"type\":\"string\"},\"filePath\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }
}
