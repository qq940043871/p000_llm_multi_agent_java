---
name: web-analyzer
description: 网页分析和自动化测试，包括页面导航、截图、布局分析等
---

# 网页分析技能

## 功能说明

此技能用于网页自动化测试和分析，包括页面导航、截图、元素检查等。

## 可用工具

- `browser_navigate` - 导航到指定 URL
- `browser_screenshot` - 截取页面截图
- `ui_analyze_layout` - 分析页面布局
- `ui_check_elements` - 检查页面元素
- `browser_get_content` - 获取页面 HTML 内容
- `browser_close` - 关闭浏览器会话

## 使用方法

1. 首先使用 `browser_navigate` 导航到目标页面
2. 使用 `browser_screenshot` 保存截图（可选）
3. 使用 `ui_analyze_layout` 和 `ui_check_elements` 分析页面
4. 使用 `browser_get_content` 获取 HTML 深入分析（可选）
5. 完成后使用 `browser_close` 释放资源

## 工作流程示例

```
1. browser_navigate(url="https://example.com")
2. browser_screenshot(path="screenshots/page.png")
3. ui_analyze_layout()
4. ui_check_elements()
5. browser_close()
```

## 注意事项

- 同一页面的操作使用相同的 sessionId
- 页面加载需要时间，请耐心等待
- 测试完成后记得调用 `browser_close` 释放浏览器资源
