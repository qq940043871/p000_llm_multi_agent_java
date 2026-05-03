package com.multiagent.v2.config.tool;

import com.multiagent.v2.entity.ToolEntity;

public class BrowserTools {

    public static ToolTemplate getNavigateTemplate() {
        return ToolTemplate.builder()
                .name("浏览器导航")
                .description("在浏览器中导航到指定URL，等待页面加载完成")
                .functionName("browser_navigate")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_BROWSER)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"url\":{\"type\":\"string\",\"description\":\"要访问的完整URL地址\"},\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID，用于保持同一浏览器的多个操作，可选\"},\"waitMs\":{\"type\":\"integer\",\"description\":\"页面加载后等待时间（毫秒），默认2000\"}},\"required\":[\"url\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"title\":{\"type\":\"string\"},\"url\":{\"type\":\"string\"},\"sessionId\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getScreenshotTemplate() {
        return ToolTemplate.builder()
                .name("页面截图")
                .description("对当前浏览器页面进行截图保存")
                .functionName("browser_screenshot")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_BROWSER)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID\"},\"savePath\":{\"type\":\"string\",\"description\":\"截图保存路径，可选，默认自动生成\"},\"fullPage\":{\"type\":\"boolean\",\"description\":\"是否截取完整页面，默认true\"}},\"required\":[\"sessionId\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"filePath\":{\"type\":\"string\"},\"message\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getGetContentTemplate() {
        return ToolTemplate.builder()
                .name("获取页面内容")
                .description("获取当前浏览器页面的HTML源码内容")
                .functionName("browser_get_content")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_BROWSER)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID\"}},\"required\":[\"sessionId\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"html\":{\"type\":\"string\"},\"title\":{\"type\":\"string\"},\"url\":{\"type\":\"string\"},\"htmlLength\":{\"type\":\"integer\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getClickTemplate() {
        return ToolTemplate.builder()
                .name("点击元素")
                .description("在页面中点击指定CSS选择器的元素")
                .functionName("browser_click")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_BROWSER)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID\"},\"selector\":{\"type\":\"string\",\"description\":\"CSS选择器，例如：#submit-btn, .login-button\"}},\"required\":[\"sessionId\",\"selector\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"message\":{\"type\":\"string\"},\"currentUrl\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getFillTemplate() {
        return ToolTemplate.builder()
                .name("填写输入框")
                .description("在页面的输入框中填写内容")
                .functionName("browser_fill")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_BROWSER)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID\"},\"selector\":{\"type\":\"string\",\"description\":\"CSS选择器，例如：#username, input[name=email]\"},\"value\":{\"type\":\"string\",\"description\":\"要填写的值\"}},\"required\":[\"sessionId\",\"selector\",\"value\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"message\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getGetElementInfoTemplate() {
        return ToolTemplate.builder()
                .name("获取元素信息")
                .description("获取页面中指定元素的详细信息，包括标签、文本、位置、属性等")
                .functionName("browser_get_element")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_BROWSER)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID\"},\"selector\":{\"type\":\"string\",\"description\":\"CSS选择器\"}},\"required\":[\"sessionId\",\"selector\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"element\":{\"type\":\"object\"},\"selector\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getCloseSessionTemplate() {
        return ToolTemplate.builder()
                .name("关闭浏览器会话")
                .description("关闭指定的浏览器会话，释放资源")
                .functionName("browser_close")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_BROWSER)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID\"}},\"required\":[\"sessionId\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"message\":{\"type\":\"string\"}}}")
                .version("2.0.0")
                .build();
    }
}
