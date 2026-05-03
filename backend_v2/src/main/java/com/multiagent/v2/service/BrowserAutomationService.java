package com.multiagent.v2.service;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitUntilState;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class BrowserAutomationService {

    private Playwright playwright;
    private Browser browser;
    private final Map<String, BrowserContext> contexts = new ConcurrentHashMap<>();
    private final Map<String, Page> pages = new ConcurrentHashMap<>();

    public synchronized void ensureStarted() {
        if (playwright == null) {
            log.info("启动 Playwright 浏览器引擎...");
            playwright = Playwright.create();
            browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                    .setHeadless(true));
            log.info("Playwright 浏览器引擎启动完成");
        }
    }

    @PreDestroy
    public synchronized void shutdown() {
        log.info("关闭 Playwright 浏览器引擎...");
        pages.clear();
        contexts.clear();
        if (browser != null) {
            browser.close();
        }
        if (playwright != null) {
            playwright.close();
        }
        log.info("Playwright 浏览器引擎已关闭");
    }

    public Map<String, Object> navigate(String sessionId, String url, Integer waitMs) {
        ensureStarted();
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = getOrCreatePage(sessionId);
            page.navigate(url, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));

            if (waitMs != null && waitMs > 0) {
                page.waitForTimeout(waitMs);
            } else {
                page.waitForTimeout(2000);
            }

            String title = page.title();
            String currentUrl = page.url();

            result.put("success", true);
            result.put("title", title);
            result.put("url", currentUrl);
            result.put("sessionId", sessionId);
            result.put("message", "页面导航成功");
        } catch (Exception e) {
            log.error("页面导航失败: {}", url, e);
            result.put("success", false);
            result.put("message", "页面导航失败: " + e.getMessage());
            result.put("url", url);
        }
        return result;
    }

    public Map<String, Object> screenshot(String sessionId, String savePath, Boolean fullPage) {
        ensureStarted();
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = getOrCreatePage(sessionId);
            if (page == null) {
                result.put("success", false);
                result.put("message", "未找到会话对应的页面，请先导航到页面");
                return result;
            }

            String filePath;
            if (savePath != null && !savePath.isEmpty()) {
                filePath = savePath;
            } else {
                filePath = "screenshots/" + sessionId + "_" + System.currentTimeMillis() + ".png";
            }

            Path outputPath = Paths.get(filePath);
            outputPath.getParent().toFile().mkdirs();

            page.screenshot(new Page.ScreenshotOptions()
                    .setPath(outputPath)
                    .setFullPage(fullPage != null ? fullPage : true));

            result.put("success", true);
            result.put("filePath", outputPath.toAbsolutePath().toString());
            result.put("message", "截图保存成功");
            result.put("sessionId", sessionId);
        } catch (Exception e) {
            log.error("截图失败", e);
            result.put("success", false);
            result.put("message", "截图失败: " + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> getPageContent(String sessionId) {
        ensureStarted();
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = getOrCreatePage(sessionId);
            if (page == null) {
                result.put("success", false);
                result.put("message", "未找到会话对应的页面，请先导航到页面");
                return result;
            }

            String html = page.content();
            String title = page.title();
            String url = page.url();

            result.put("success", true);
            result.put("html", html.length() > 50000 ? html.substring(0, 50000) + "\n...[截断]" : html);
            result.put("title", title);
            result.put("url", url);
            result.put("htmlLength", html.length());
            result.put("sessionId", sessionId);
        } catch (Exception e) {
            log.error("获取页面内容失败", e);
            result.put("success", false);
            result.put("message", "获取页面内容失败: " + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> getElementInfo(String sessionId, String selector) {
        ensureStarted();
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = getOrCreatePage(sessionId);
            if (page == null) {
                result.put("success", false);
                result.put("message", "未找到会话对应的页面，请先导航到页面");
                return result;
            }

            ElementHandle element = page.querySelector(selector);
            if (element == null) {
                result.put("success", false);
                result.put("message", "未找到元素: " + selector);
                return result;
            }

            Map<String, Object> elementInfo = new HashMap<>();
            elementInfo.put("tagName", element.evaluate("el => el.tagName"));
            elementInfo.put("textContent", element.textContent());
            elementInfo.put("innerHTML", element.innerHTML());
            elementInfo.put("isVisible", element.isVisible());
            elementInfo.put("isEnabled", element.isEnabled());

            try {
                Object bboxResult = element.evaluate("el => { const r = el.getBoundingClientRect(); return { x: r.x, y: r.y, width: r.width, height: r.height }; }");
                if (bboxResult != null) {
                    elementInfo.put("boundingBox", bboxResult);
                }
            } catch (Exception ignored) {}

            Object attributes = element.evaluate("el => { const attrs = {}; for (const attr of el.attributes) { attrs[attr.name] = attr.value; } return attrs; }");
            elementInfo.put("attributes", attributes);

            result.put("success", true);
            result.put("selector", selector);
            result.put("element", elementInfo);
            result.put("sessionId", sessionId);
        } catch (Exception e) {
            log.error("获取元素信息失败: {}", selector, e);
            result.put("success", false);
            result.put("message", "获取元素信息失败: " + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> clickElement(String sessionId, String selector) {
        ensureStarted();
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = getOrCreatePage(sessionId);
            if (page == null) {
                result.put("success", false);
                result.put("message", "未找到会话对应的页面，请先导航到页面");
                return result;
            }

            page.click(selector, new Page.ClickOptions().setTimeout(5000));
            page.waitForTimeout(1000);

            result.put("success", true);
            result.put("message", "点击元素成功");
            result.put("selector", selector);
            result.put("currentUrl", page.url());
            result.put("sessionId", sessionId);
        } catch (Exception e) {
            log.error("点击元素失败: {}", selector, e);
            result.put("success", false);
            result.put("message", "点击元素失败: " + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> fillInput(String sessionId, String selector, String value) {
        ensureStarted();
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = getOrCreatePage(sessionId);
            if (page == null) {
                result.put("success", false);
                result.put("message", "未找到会话对应的页面，请先导航到页面");
                return result;
            }

            page.fill(selector, value);
            page.waitForTimeout(500);

            result.put("success", true);
            result.put("message", "填写输入框成功");
            result.put("selector", selector);
            result.put("value", value);
            result.put("sessionId", sessionId);
        } catch (Exception e) {
            log.error("填写输入框失败: {}", selector, e);
            result.put("success", false);
            result.put("message", "填写输入框失败: " + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> analyzeLayout(String sessionId) {
        ensureStarted();
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = getOrCreatePage(sessionId);
            if (page == null) {
                result.put("success", false);
                result.put("message", "未找到会话对应的页面，请先导航到页面");
                return result;
            }

            Object layoutAnalysis = page.evaluate("() => {" +
                    "const results = {" +
                    "  viewport: { width: window.innerWidth, height: window.innerHeight }," +
                    "  documentTitle: document.title," +
                    "  sections: []," +
                    "  issues: []" +
                    "};" +
                    "" +
                    "const allElements = document.querySelectorAll('div, section, header, footer, main, nav, aside, article');" +
                    "const viewHeight = window.innerHeight;" +
                    "const viewWidth = window.innerWidth;" +
                    "" +
                    "allElements.forEach(el => {" +
                    "  const rect = el.getBoundingClientRect();" +
                    "  if (rect.width > 0 && rect.height > 0) {" +
                    "    const style = window.getComputedStyle(el);" +
                    "    const info = {" +
                    "      tag: el.tagName.toLowerCase()," +
                    "      id: el.id || ''," +
                    "      className: (el.className || '').toString().substring(0, 100)," +
                    "      rect: { x: Math.round(rect.x), y: Math.round(rect.y), width: Math.round(rect.width), height: Math.round(rect.height) }," +
                    "      display: style.display," +
                    "      position: style.position," +
                    "      overflow: style.overflow," +
                    "      backgroundColor: style.backgroundColor," +
                    "      textContent: (el.textContent || '').substring(0, 80).trim()" +
                    "    };" +
                    "    if (rect.height > 50 || rect.width > viewWidth * 0.5) {" +
                    "      results.sections.push(info);" +
                    "    }" +
                    "    if (rect.x < 0 || rect.y < 0 || rect.x + rect.width > viewWidth + 10) {" +
                    "      results.issues.push('元素溢出视口: ' + (el.id || el.className || el.tagName));" +
                    "    }" +
                    "  }" +
                    "});" +
                    "" +
                    "const buttons = document.querySelectorAll('button, a[role=button], input[type=submit]');" +
                    "results.buttons = Array.from(buttons).map(b => ({" +
                    "  text: (b.textContent || '').trim().substring(0, 50)," +
                    "  visible: b.offsetHeight > 0," +
                    "  disabled: b.disabled" +
                    "})).filter(b => b.text);" +
                    "" +
                    "const inputs = document.querySelectorAll('input, textarea, select');" +
                    "results.inputs = Array.from(inputs).map(i => ({" +
                    "  type: i.type || i.tagName.toLowerCase()," +
                    "  placeholder: i.placeholder || ''," +
                    "  label: i.labels ? Array.from(i.labels).map(l => l.textContent.trim()).join(', ') : ''," +
                    "  visible: i.offsetHeight > 0" +
                    "}));" +
                    "" +
                    "const headings = document.querySelectorAll('h1, h2, h3, h4, h5, h6');" +
                    "results.headings = Array.from(headings).map(h => ({" +
                    "  level: parseInt(h.tagName.charAt(1))," +
                    "  text: (h.textContent || '').trim().substring(0, 80)" +
                    "}));" +
                    "" +
                    "const links = document.querySelectorAll('a[href]');" +
                    "results.links = Array.from(links).map(a => ({" +
                    "  text: (a.textContent || '').trim().substring(0, 50)," +
                    "  href: (a.href || '').substring(0, 100)" +
                    "})).filter(l => l.text);" +
                    "" +
                    "return results;" +
                    "}");

            result.put("success", true);
            result.put("layoutAnalysis", layoutAnalysis);
            result.put("sessionId", sessionId);
            result.put("message", "布局分析完成");
        } catch (Exception e) {
            log.error("布局分析失败", e);
            result.put("success", false);
            result.put("message", "布局分析失败: " + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> checkElements(String sessionId) {
        ensureStarted();
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = getOrCreatePage(sessionId);
            if (page == null) {
                result.put("success", false);
                result.put("message", "未找到会话对应的页面，请先导航到页面");
                return result;
            }

            Object elementCheck = page.evaluate("() => {" +
                    "const results = {" +
                    "  pageTitle: document.title," +
                    "  metaDescription: (document.querySelector('meta[name=description]') || {}).content || ''," +
                    "  lang: document.documentElement.lang || ''," +
                    "  issues: []," +
                    "  suggestions: []," +
                    "  elementStats: {}" +
                    "};" +
                    "" +
                    "const allElements = document.querySelectorAll('*');" +
                    "const tagCounts = {};" +
                    "allElements.forEach(el => {" +
                    "  const tag = el.tagName.toLowerCase();" +
                    "  tagCounts[tag] = (tagCounts[tag] || 0) + 1;" +
                    "});" +
                    "results.elementStats = tagCounts;" +
                    "" +
                    "const images = document.querySelectorAll('img');" +
                    "images.forEach(img => {" +
                    "  if (!img.alt) results.issues.push('图片缺少alt属性: ' + (img.src || '').substring(0, 60));" +
                    "});" +
                    "" +
                    "const inputs = document.querySelectorAll('input, textarea, select');" +
                    "inputs.forEach(input => {" +
                    "  if (!input.id && !input.name) results.issues.push('表单元素缺少id或name: ' + input.type);" +
                    "  const labels = input.labels || [];" +
                    "  if (labels.length === 0 && input.type !== 'hidden' && input.type !== 'submit') {" +
                    "    results.issues.push('表单元素缺少label关联: ' + (input.placeholder || input.name || input.type));" +
                    "  }" +
                    "});" +
                    "" +
                    "const buttons = document.querySelectorAll('button');" +
                    "buttons.forEach(btn => {" +
                    "  const text = (btn.textContent || '').trim();" +
                    "  if (!text && !btn.getAttribute('aria-label')) {" +
                    "    results.issues.push('按钮缺少文本或aria-label');" +
                    "  }" +
                    "});" +
                    "" +
                    "const headings = document.querySelectorAll('h1, h2, h3, h4, h5, h6');" +
                    "let lastLevel = 0;" +
                    "headings.forEach(h => {" +
                    "  const level = parseInt(h.tagName.charAt(1));" +
                    "  if (lastLevel > 0 && level > lastLevel + 1) {" +
                    "    results.issues.push('标题层级跳跃: h' + lastLevel + ' -> h' + level);" +
                    "  }" +
                    "  lastLevel = level;" +
                    "});" +
                    "" +
                    "const h1s = document.querySelectorAll('h1');" +
                    "if (h1s.length === 0) results.suggestions.push('建议添加h1标题');" +
                    "if (h1s.length > 1) results.issues.push('页面存在多个h1标题: ' + h1s.length + '个');" +
                    "" +
                    "const emptyLinks = document.querySelectorAll('a[href]');" +
                    "emptyLinks.forEach(a => {" +
                    "  const text = (a.textContent || '').trim();" +
                    "  if (!text && !a.getAttribute('aria-label')) {" +
                    "    results.issues.push('链接缺少文本: ' + (a.href || '').substring(0, 60));" +
                    "  }" +
                    "});" +
                    "" +
                    "const textNodes = document.querySelectorAll('span, p, div, label');" +
                    "const chinesePattern = /[\\u4e00-\\u9fa5]/;" +
                    "const englishPattern = /[a-zA-Z]/;" +
                    "textNodes.forEach(node => {" +
                    "  const text = (node.textContent || '').trim();" +
                    "  if (text.length > 1 && text.length < 30) {" +
                    "    if (chinesePattern.test(text) && englishPattern.test(text)) {" +
                    "      const hasSpace = /\\s/.test(text);" +
                    "      if (!hasSpace) results.suggestions.push('可能的中英混排缺少空格: \"' + text + '\"');" +
                    "    }" +
                    "  }" +
                    "});" +
                    "" +
                    "return results;" +
                    "}");

            result.put("success", true);
            result.put("elementCheck", elementCheck);
            result.put("sessionId", sessionId);
            result.put("message", "元素检查完成");
        } catch (Exception e) {
            log.error("元素检查失败", e);
            result.put("success", false);
            result.put("message", "元素检查失败: " + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> closeSession(String sessionId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Page page = pages.remove(sessionId);
            if (page != null) {
                page.close();
            }
            BrowserContext context = contexts.remove(sessionId);
            if (context != null) {
                context.close();
            }
            result.put("success", true);
            result.put("message", "会话已关闭");
            result.put("sessionId", sessionId);
        } catch (Exception e) {
            log.error("关闭会话失败", e);
            result.put("success", false);
            result.put("message", "关闭会话失败: " + e.getMessage());
        }
        return result;
    }

    private Page getOrCreatePage(String sessionId) {
        return pages.computeIfAbsent(sessionId, id -> {
            ensureStarted();
            BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                    .setViewportSize(1440, 900));
            contexts.put(id, context);
            return context.newPage();
        });
    }
}
