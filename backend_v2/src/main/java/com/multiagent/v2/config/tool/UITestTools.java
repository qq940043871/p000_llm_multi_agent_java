package com.multiagent.v2.config.tool;

import com.multiagent.v2.entity.ToolEntity;

public class UITestTools {

    public static ToolTemplate getAnalyzeLayoutTemplate() {
        return ToolTemplate.builder()
                .name("页面布局分析")
                .description("分析当前页面的布局结构，包括视口信息、主要区域、按钮、输入框、标题、链接等，检测溢出问题")
                .functionName("ui_analyze_layout")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_UI_TEST)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID\"}},\"required\":[\"sessionId\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"layoutAnalysis\":{\"type\":\"object\",\"properties\":{\"viewport\":{\"type\":\"object\"},\"sections\":{\"type\":\"array\"},\"issues\":{\"type\":\"array\"},\"buttons\":{\"type\":\"array\"},\"inputs\":{\"type\":\"array\"},\"headings\":{\"type\":\"array\"},\"links\":{\"type\":\"array\"}}}}}")
                .version("2.0.0")
                .build();
    }

    public static ToolTemplate getCheckElementsTemplate() {
        return ToolTemplate.builder()
                .name("页面元素检查")
                .description("检查页面元素的可访问性和命名规范，包括alt属性、label关联、标题层级、中英混排等")
                .functionName("ui_check_elements")
                .toolType(ToolEntity.ToolType.FUNCTION)
                .category(ToolEntity.ToolCategory.BUILTIN_UI_TEST)
                .provider("playwright")
                .inputSchema("{\"type\":\"object\",\"properties\":{\"sessionId\":{\"type\":\"string\",\"description\":\"浏览器会话ID\"}},\"required\":[\"sessionId\"]}")
                .outputSchema("{\"type\":\"object\",\"properties\":{\"success\":{\"type\":\"boolean\"},\"elementCheck\":{\"type\":\"object\",\"properties\":{\"pageTitle\":{\"type\":\"string\"},\"issues\":{\"type\":\"array\"},\"suggestions\":{\"type\":\"array\"},\"elementStats\":{\"type\":\"object\"}}}}}")
                .version("2.0.0")
                .build();
    }
}
