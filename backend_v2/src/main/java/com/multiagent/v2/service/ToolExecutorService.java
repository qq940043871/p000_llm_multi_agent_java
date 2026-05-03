package com.multiagent.v2.service;

import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.awt.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ToolExecutorService {

    private final BrowserAutomationService browserAutomationService;
    private final WorkspaceService workspaceService;
    private final RestClient.Builder restClientBuilder;

    @Value("${volcengine.image.api-key:${VOLCENGINE_API_KEY:}}")
    private String volcengineApiKey;

    @Value("${volcengine.image.base-url:https://ark.cn-beijing.volces.com/api/v3/images/generations}")
    private String volcengineBaseUrl;

    @Value("${volcengine.image.default-model:doubao-seedream-4-5-251128}")
    private String volcengineDefaultModel;

    public Map<String, Object> execute(String functionName, Map<String, Object> parameters) {
        log.info("[ToolExecutorService] 收到工具调用请求: functionName={}, parameters={}", functionName, 
                JSONUtil.toJsonStr(parameters));
        // 1. 处理参数可能嵌套在 properties 中的情况
        Map<String, Object> intermediateParams;
        if (parameters.containsKey("properties") && parameters.get("properties") instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> properties = (Map<String, Object>) parameters.get("properties");
            intermediateParams = new HashMap<>(properties);
            // 保留原始参数中的其他字段
            for (Map.Entry<String, Object> entry : parameters.entrySet()) {
                if (!"properties".equals(entry.getKey())) {
                    intermediateParams.put(entry.getKey(), entry.getValue());
                }
            }
        } else {
            intermediateParams = parameters;
        }
        
        // 2. 处理参数值可能嵌套在 {type, value} 结构中的情况
        Map<String, Object> actualParams = new HashMap<>();
        for (Map.Entry<String, Object> entry : intermediateParams.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            actualParams.put(key, extractValue(value));
        }
        
        resolveWorkspacePaths(actualParams);
        log.info("[ToolExecutorService] 处理后参数: functionName={}, actualParams={}", functionName, 
                JSONUtil.toJsonStr(actualParams));
        Map<String, Object> result = new HashMap<>();
        try {
            switch (functionName) {
                case "file_create":
                    result = executeFileCreate(actualParams);
                    break;
                case "file_read":
                    result = executeFileRead(actualParams);
                    break;
                case "file_list":
                    result = executeFileList(actualParams);
                    break;
                case "file_edit":
                    result = executeFileEdit(actualParams);
                    break;
                case "file_delete":
                    result = executeFileDelete(actualParams);
                    break;
                case "terminal_execute":
                    result = executeTerminalCommand(actualParams);
                    break;
                case "preview_open":
                    result = executeOpenPreview(actualParams);
                    break;
                case "web_search":
                    result = executeWebSearch(actualParams);
                    break;
                case "browser_navigate":
                    result = executeBrowserNavigate(actualParams);
                    break;
                case "browser_screenshot":
                    result = executeBrowserScreenshot(actualParams);
                    break;
                case "browser_get_content":
                    result = executeBrowserGetContent(actualParams);
                    break;
                case "browser_click":
                    result = executeBrowserClick(actualParams);
                    break;
                case "browser_fill":
                    result = executeBrowserFill(actualParams);
                    break;
                case "browser_get_element":
                    result = executeBrowserGetElement(actualParams);
                    break;
                case "browser_close":
                    result = executeBrowserClose(actualParams);
                    break;
                case "ui_analyze_layout":
                    result = executeUIAnalyzeLayout(actualParams);
                    break;
                case "ui_check_elements":
                    result = executeUICheckElements(actualParams);
                    break;
                case "image_text2img":
                    result = executeImageText2Img(actualParams);
                    break;
                case "image_img2img":
                    result = executeImageImg2Img(actualParams);
                    break;
                case "image_multi2img":
                    result = executeImageMulti2Img(actualParams);
                    break;
                default:
                    result.put("success", false);
                    result.put("message", "未知的工具: " + functionName);
            }
        } catch (Exception e) {
            log.error("[ToolExecutorService] 执行工具失败: {}", functionName, e);
            result.put("success", false);
            result.put("message", "执行失败: " + e.getMessage());
        }
        log.info("[ToolExecutorService] 工具执行完成: functionName={}, result={}", functionName, 
                JSONUtil.toJsonStr(result));
        return result;
    }

    private Map<String, Object> executeFileCreate(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String filePath = (String) parameters.get("filePath");
        String content = (String) parameters.getOrDefault("content", "");
        Boolean overwrite = (Boolean) parameters.getOrDefault("overwrite", false);

        log.info("[ToolExecutorService] 创建文件: filePath={}, contentLength={}, overwrite={}", 
                filePath, content != null ? content.length() : 0, overwrite);
        
        try {
            File file = new File(filePath);
            
            // 确保父目录存在
            File parentDir = file.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                boolean created = parentDir.mkdirs();
                log.info("[ToolExecutorService] 父目录创建: path={}, success={}", 
                        parentDir.getAbsolutePath(), created);
            }

            if (file.exists() && !overwrite) {
                result.put("success", false);
                result.put("message", "文件已存在，未覆盖");
                result.put("filePath", filePath);
                log.warn("[ToolExecutorService] 文件已存在且未覆盖: {}", filePath);
                return result;
            }

            FileUtil.writeUtf8String(content, file);
            log.info("[ToolExecutorService] 文件创建成功: path={}, size={} bytes", 
                    file.getAbsolutePath(), file.length());
            result.put("success", true);
            result.put("message", "文件创建成功");
            result.put("filePath", filePath);
        } catch (Exception e) {
            log.error("[ToolExecutorService] 创建文件失败", e);
            result.put("success", false);
            result.put("message", "创建文件失败: " + e.getMessage());
            result.put("filePath", filePath);
        }
        return result;
    }

    private Map<String, Object> executeFileRead(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String filePath = (String) parameters.get("filePath");
        Integer offset = (Integer) parameters.get("offset");
        Integer limit = (Integer) parameters.get("limit");

        try {
            File file = new File(filePath);
            if (!file.exists()) {
                result.put("success", false);
                result.put("message", "文件不存在");
                result.put("filePath", filePath);
                return result;
            }

            List<String> lines = FileUtil.readUtf8Lines(file);
            int totalLines = lines.size();

            if (offset != null && offset > 0) {
                lines = lines.subList(Math.min(offset, lines.size()), lines.size());
            }
            if (limit != null && limit > 0 && lines.size() > limit) {
                lines = lines.subList(0, limit);
            }

            String content = String.join("\n", lines);
            result.put("success", true);
            result.put("content", content);
            result.put("filePath", filePath);
            result.put("totalLines", totalLines);
        } catch (Exception e) {
            log.error("读取文件失败", e);
            result.put("success", false);
            result.put("message", "读取文件失败: " + e.getMessage());
            result.put("filePath", filePath);
        }
        return result;
    }

    private Map<String, Object> executeFileList(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String directoryPath = (String) parameters.get("directoryPath");
        String pattern = (String) parameters.get("pattern");
        Boolean recursive = (Boolean) parameters.getOrDefault("recursive", false);

        try {
            File dir = new File(directoryPath);
            if (!dir.exists() || !dir.isDirectory()) {
                result.put("success", false);
                result.put("message", "目录不存在");
                result.put("directoryPath", directoryPath);
                return result;
            }

            List<Map<String, Object>> files = new ArrayList<>();
            File[] fileList = dir.listFiles();
            if (fileList != null) {
                for (File file : fileList) {
                    if (pattern != null && !pattern.isEmpty() && !file.getName().matches(pattern.replace("*", ".*"))) {
                        continue;
                    }
                    Map<String, Object> fileInfo = new HashMap<>();
                    fileInfo.put("name", file.getName());
                    fileInfo.put("path", file.getAbsolutePath());
                    fileInfo.put("isDirectory", file.isDirectory());
                    fileInfo.put("size", file.length());
                    files.add(fileInfo);
                }
            }

            result.put("success", true);
            result.put("files", files);
            result.put("directoryPath", directoryPath);
        } catch (Exception e) {
            log.error("列出文件失败", e);
            result.put("success", false);
            result.put("message", "列出文件失败: " + e.getMessage());
            result.put("directoryPath", directoryPath);
        }
        return result;
    }

    private Map<String, Object> executeFileEdit(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String filePath = (String) parameters.get("filePath");
        String oldString = (String) parameters.get("oldString");
        String newString = (String) parameters.get("newString");
        String appendContent = (String) parameters.get("appendContent");
        String mode = (String) parameters.getOrDefault("mode", "replace");

        try {
            File file = new File(filePath);
            if (!file.exists()) {
                result.put("success", false);
                result.put("message", "文件不存在");
                result.put("filePath", filePath);
                return result;
            }

            if ("append".equals(mode) && appendContent != null && !appendContent.isEmpty()) {
                FileUtil.appendUtf8String(appendContent, file);
                result.put("success", true);
                result.put("message", "内容追加成功");
            } else if ("replace".equals(mode) && oldString != null && !oldString.isEmpty() && newString != null) {
                String content = FileUtil.readUtf8String(file);
                content = content.replace(oldString, newString);
                FileUtil.writeUtf8String(content, file);
                result.put("success", true);
                result.put("message", "内容替换成功");
            } else {
                result.put("success", false);
                result.put("message", "编辑参数不完整");
            }
            result.put("filePath", filePath);
        } catch (Exception e) {
            log.error("编辑文件失败", e);
            result.put("success", false);
            result.put("message", "编辑文件失败: " + e.getMessage());
            result.put("filePath", filePath);
        }
        return result;
    }

    private Map<String, Object> executeFileDelete(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String filePath = (String) parameters.get("filePath");
        Boolean recursive = (Boolean) parameters.getOrDefault("recursive", false);

        try {
            File file = new File(filePath);
            if (!file.exists()) {
                result.put("success", false);
                result.put("message", "文件不存在");
                result.put("filePath", filePath);
                return result;
            }

            if (file.isDirectory() && !recursive) {
                result.put("success", false);
                result.put("message", "删除目录需要设置recursive=true");
                result.put("filePath", filePath);
                return result;
            }

            FileUtil.del(file);
            result.put("success", true);
            result.put("message", "删除成功");
            result.put("filePath", filePath);
        } catch (Exception e) {
            log.error("删除文件失败", e);
            result.put("success", false);
            result.put("message", "删除文件失败: " + e.getMessage());
            result.put("filePath", filePath);
        }
        return result;
    }

    private Map<String, Object> executeTerminalCommand(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String command = (String) parameters.get("command");
        String workingDirectory = (String) parameters.get("workingDirectory");
        Integer timeout = (Integer) parameters.getOrDefault("timeout", 30000);
        Boolean blocking = (Boolean) parameters.getOrDefault("blocking", true);

        try {
            ProcessBuilder processBuilder = new ProcessBuilder();
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                processBuilder.command("cmd.exe", "/c", command);
            } else {
                processBuilder.command("bash", "-c", command);
            }

            if (workingDirectory != null && !workingDirectory.isEmpty()) {
                processBuilder.directory(new File(workingDirectory));
            }

            processBuilder.redirectErrorStream(true);
            Process process = processBuilder.start();

            if (!blocking) {
                result.put("success", true);
                result.put("message", "命令已启动（非阻塞模式）");
                result.put("command", command);
                return result;
            }

            boolean finished = process.waitFor(timeout, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroy();
                result.put("success", false);
                result.put("message", "命令执行超时");
                result.put("command", command);
                return result;
            }

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }

            int exitCode = process.exitValue();
            result.put("success", exitCode == 0);
            result.put("exitCode", exitCode);
            result.put("stdout", output.toString());
            result.put("stderr", "");
            result.put("command", command);
        } catch (Exception e) {
            log.error("执行命令失败", e);
            result.put("success", false);
            result.put("message", "执行命令失败: " + e.getMessage());
            result.put("command", command);
        }
        return result;
    }

    private Map<String, Object> executeOpenPreview(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String url = (String) parameters.get("url");
        String previewType = (String) parameters.getOrDefault("previewType", "web");

        try {
            if (Desktop.isDesktopSupported()) {
                Desktop desktop = Desktop.getDesktop();
                if ("file".equals(previewType)) {
                    File file = new File(url);
                    if (file.exists()) {
                        desktop.open(file);
                    } else {
                        throw new Exception("文件不存在: " + url);
                    }
                } else {
                    desktop.browse(new URI(url));
                }
                result.put("success", true);
                result.put("message", "已打开预览");
                result.put("url", url);
            } else {
                result.put("success", false);
                result.put("message", "当前环境不支持打开预览");
                result.put("url", url);
            }
        } catch (Exception e) {
            log.error("打开预览失败", e);
            result.put("success", false);
            result.put("message", "打开预览失败: " + e.getMessage());
            result.put("url", url);
        }
        return result;
    }

    private Map<String, Object> executeWebSearch(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String query = (String) parameters.get("query");

        try {
            List<Map<String, Object>> results = new ArrayList<>();
            Map<String, Object> placeholderResult = new HashMap<>();
            placeholderResult.put("title", "搜索功能占位符");
            placeholderResult.put("url", "https://www.example.com");
            placeholderResult.put("snippet", "搜索功能需要集成搜索引擎API，当前为模拟结果。搜索关键词: " + query);
            results.add(placeholderResult);

            result.put("success", true);
            result.put("results", results);
            result.put("query", query);
            result.put("message", "搜索功能需要集成搜索引擎API（如Bing Search API、Google Custom Search API等）才能使用真实搜索");
        } catch (Exception e) {
            log.error("搜索失败", e);
            result.put("success", false);
            result.put("message", "搜索失败: " + e.getMessage());
            result.put("query", query);
        }
        return result;
    }

    private Map<String, Object> executeBrowserNavigate(Map<String, Object> parameters) {
        String url = (String) parameters.get("url");
        String sessionId = (String) parameters.getOrDefault("sessionId", UUID.randomUUID().toString());
        Integer waitMs = parameters.containsKey("waitMs") ? ((Number) parameters.get("waitMs")).intValue() : null;
        return browserAutomationService.navigate(sessionId, url, waitMs);
    }

    private Map<String, Object> executeBrowserScreenshot(Map<String, Object> parameters) {
        String sessionId = (String) parameters.get("sessionId");
        String savePath = (String) parameters.get("savePath");
        Boolean fullPage = (Boolean) parameters.get("fullPage");
        return browserAutomationService.screenshot(sessionId, savePath, fullPage);
    }

    private Map<String, Object> executeBrowserGetContent(Map<String, Object> parameters) {
        String sessionId = (String) parameters.get("sessionId");
        return browserAutomationService.getPageContent(sessionId);
    }

    private Map<String, Object> executeBrowserClick(Map<String, Object> parameters) {
        String sessionId = (String) parameters.get("sessionId");
        String selector = (String) parameters.get("selector");
        return browserAutomationService.clickElement(sessionId, selector);
    }

    private Map<String, Object> executeBrowserFill(Map<String, Object> parameters) {
        String sessionId = (String) parameters.get("sessionId");
        String selector = (String) parameters.get("selector");
        String value = (String) parameters.get("value");
        return browserAutomationService.fillInput(sessionId, selector, value);
    }

    private Map<String, Object> executeBrowserGetElement(Map<String, Object> parameters) {
        String sessionId = (String) parameters.get("sessionId");
        String selector = (String) parameters.get("selector");
        return browserAutomationService.getElementInfo(sessionId, selector);
    }

    private Map<String, Object> executeBrowserClose(Map<String, Object> parameters) {
        String sessionId = (String) parameters.get("sessionId");
        return browserAutomationService.closeSession(sessionId);
    }

    private Map<String, Object> executeUIAnalyzeLayout(Map<String, Object> parameters) {
        String sessionId = (String) parameters.get("sessionId");
        return browserAutomationService.analyzeLayout(sessionId);
    }

    private Map<String, Object> executeUICheckElements(Map<String, Object> parameters) {
        String sessionId = (String) parameters.get("sessionId");
        return browserAutomationService.checkElements(sessionId);
    }

    private Map<String, Object> executeImageText2Img(Map<String, Object> parameters) {
        String prompt = (String) parameters.get("prompt");
        String model = (String) parameters.getOrDefault("model", volcengineDefaultModel);
        String size = (String) parameters.getOrDefault("size", "2048x2048");
        String responseFormat = (String) parameters.getOrDefault("responseFormat", "url");
        Boolean watermark = (Boolean) parameters.getOrDefault("watermark", false);
        String savePath = (String) parameters.get("savePath");

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("prompt", prompt);
        requestBody.put("size", size);
        requestBody.put("response_format", responseFormat);
        requestBody.put("watermark", watermark);

        if (parameters.containsKey("seed")) {
            requestBody.put("seed", ((Number) parameters.get("seed")).intValue());
        }

        return callImageGenerationApi(requestBody, savePath, parameters);
    }

    private Map<String, Object> executeImageImg2Img(Map<String, Object> parameters) {
        String prompt = (String) parameters.get("prompt");
        String image = (String) parameters.get("image");
        String model = (String) parameters.getOrDefault("model", volcengineDefaultModel);
        String size = (String) parameters.getOrDefault("size", "2048x2048");
        String responseFormat = (String) parameters.getOrDefault("responseFormat", "url");
        Boolean watermark = (Boolean) parameters.getOrDefault("watermark", false);
        String savePath = (String) parameters.get("savePath");

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("prompt", prompt);
        requestBody.put("image", image);
        requestBody.put("size", size);
        requestBody.put("response_format", responseFormat);
        requestBody.put("watermark", watermark);

        if (parameters.containsKey("seed")) {
            requestBody.put("seed", ((Number) parameters.get("seed")).intValue());
        }
        if (parameters.containsKey("guidanceScale")) {
            requestBody.put("guidance_scale", parameters.get("guidanceScale"));
        }

        return callImageGenerationApi(requestBody, savePath, parameters);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> executeImageMulti2Img(Map<String, Object> parameters) {
        String prompt = (String) parameters.get("prompt");
        Object imagesObj = parameters.get("images");
        String model = (String) parameters.getOrDefault("model", volcengineDefaultModel);
        String size = (String) parameters.getOrDefault("size", "2048x2048");
        String responseFormat = (String) parameters.getOrDefault("responseFormat", "url");
        Boolean watermark = (Boolean) parameters.getOrDefault("watermark", false);
        String savePath = (String) parameters.get("savePath");

        List<String> images;
        if (imagesObj instanceof List) {
            images = (List<String>) imagesObj;
        } else {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "images参数必须是数组");
            return result;
        }

        if (images.size() < 2 || images.size() > 14) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "参考图片数量需在2-14张之间");
            return result;
        }

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("prompt", prompt);
        requestBody.put("image", images);
        requestBody.put("size", size);
        requestBody.put("response_format", responseFormat);
        requestBody.put("watermark", watermark);

        return callImageGenerationApi(requestBody, savePath, parameters);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> callImageGenerationApi(Map<String, Object> requestBody, String savePath, Map<String, Object> originalParams) {
        Map<String, Object> result = new HashMap<>();

        if (volcengineApiKey == null || volcengineApiKey.isBlank()) {
            result.put("success", false);
            result.put("message", "火山引擎API Key未配置，请设置 volcengine.image.api-key 或环境变量 VOLCENGINE_API_KEY");
            return result;
        }

        try {
            log.info("调用火山引擎图片生成API, model={}, prompt长度={}", requestBody.get("model"),
                    ((String) requestBody.getOrDefault("prompt", "")).length());

            RestClient restClient = restClientBuilder.build();

            Map<String, Object> response = restClient.post()
                    .uri(volcengineBaseUrl)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + volcengineApiKey)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(requestBody)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (response == null) {
                result.put("success", false);
                result.put("message", "API返回空响应");
                return result;
            }

            if (response.containsKey("error")) {
                Map<String, Object> error = (Map<String, Object>) response.get("error");
                result.put("success", false);
                result.put("message", "API错误: " + error.get("message"));
                result.put("errorCode", error.get("code"));
                return result;
            }

            List<Map<String, Object>> dataList = (List<Map<String, Object>>) response.get("data");
            if (dataList == null || dataList.isEmpty()) {
                result.put("success", false);
                result.put("message", "API未返回图片数据");
                return result;
            }

            Map<String, Object> firstImage = dataList.get(0);
            String imageUrl = (String) firstImage.get("url");
            String imageBase64 = (String) firstImage.get("b64_json");
            String imageSize = (String) firstImage.get("size");

            Map<String, Object> usage = (Map<String, Object>) response.get("usage");
            int generatedImages = usage != null ? ((Number) usage.getOrDefault("generated_images", 1)).intValue() : 1;

            result.put("success", true);
            result.put("message", "图片生成成功");
            result.put("model", response.get("model"));
            result.put("size", imageSize);
            result.put("generatedImages", generatedImages);

            if (dataList.size() > 1) {
                List<Map<String, Object>> allImages = new ArrayList<>();
                for (Map<String, Object> img : dataList) {
                    Map<String, Object> imgInfo = new HashMap<>();
                    if (img.containsKey("url")) imgInfo.put("url", img.get("url"));
                    if (img.containsKey("b64_json")) imgInfo.put("b64_json", img.get("b64_json"));
                    if (img.containsKey("size")) imgInfo.put("size", img.get("size"));
                    allImages.add(imgInfo);
                }
                result.put("images", allImages);
            }

            if (savePath != null && !savePath.isBlank()) {
                String resolvedSavePath = resolveSavePath(savePath, originalParams);
                String savedPath = saveGeneratedImage(imageUrl, imageBase64, resolvedSavePath);
                if (savedPath != null) {
                    result.put("savedPath", savedPath);
                    result.put("message", "图片生成成功并已保存到: " + savedPath);
                }
            }

            if (imageUrl != null) {
                result.put("imageUrl", imageUrl);
            }
            if (imageBase64 != null) {
                result.put("imageBase64", imageBase64);
            }

        } catch (Exception e) {
            log.error("调用火山引擎图片生成API失败", e);
            result.put("success", false);
            result.put("message", "图片生成失败: " + e.getMessage());
        }

        return result;
    }

    private String resolveSavePath(String savePath, Map<String, Object> originalParams) {
        File file = new File(savePath);
        if (file.isAbsolute()) {
            return savePath;
        }

        Object workspaceIdObj = originalParams.get("_workspaceId");
        if (workspaceIdObj != null) {
            try {
                Long workspaceId;
                if (workspaceIdObj instanceof Number) {
                    workspaceId = ((Number) workspaceIdObj).longValue();
                } else {
                    workspaceId = Long.parseLong(workspaceIdObj.toString());
                }
                com.multiagent.v2.entity.WorkspaceEntity workspace = workspaceService.getById(workspaceId);
                if (workspace.getLocalPath() != null && !workspace.getLocalPath().isBlank()) {
                    return new File(workspace.getLocalPath(), savePath).getAbsolutePath();
                }
            } catch (Exception e) {
                log.warn("解析工作空间保存路径失败", e);
            }
        }

        return savePath;
    }

    private String saveGeneratedImage(String imageUrl, String imageBase64, String savePath) {
        try {
            File targetFile = new File(savePath);
            File parentDir = targetFile.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                parentDir.mkdirs();
            }

            if (imageBase64 != null && !imageBase64.isBlank()) {
                byte[] imageBytes = Base64.getDecoder().decode(imageBase64);
                FileUtil.writeBytes(imageBytes, targetFile);
                log.info("图片已保存(Base64): {}", targetFile.getAbsolutePath());
                return targetFile.getAbsolutePath();
            }

            if (imageUrl != null && !imageUrl.isBlank()) {
                RestClient downloadClient = restClientBuilder.build();
                byte[] imageBytes = downloadClient.get()
                        .uri(imageUrl)
                        .retrieve()
                        .body(byte[].class);
                if (imageBytes != null) {
                    FileUtil.writeBytes(imageBytes, targetFile);
                    log.info("图片已保存(URL): {}", targetFile.getAbsolutePath());
                    return targetFile.getAbsolutePath();
                }
            }
        } catch (Exception e) {
            log.error("保存图片失败: {}", savePath, e);
        }
        return null;
    }

    private void resolveWorkspacePaths(Map<String, Object> parameters) {
        Object workspaceIdObj = parameters.remove("workspaceId");
        if (workspaceIdObj != null) {
            parameters.put("_workspaceId", workspaceIdObj);
        }
        if (workspaceIdObj == null) {
            return;
        }

        Long workspaceId;
        if (workspaceIdObj instanceof Number) {
            workspaceId = ((Number) workspaceIdObj).longValue();
        } else {
            try {
                workspaceId = Long.parseLong(workspaceIdObj.toString());
            } catch (NumberFormatException e) {
                return;
            }
        }

        try {
            com.multiagent.v2.entity.WorkspaceEntity workspace = workspaceService.getById(workspaceId);
            if (workspace.getLocalPath() == null || workspace.getLocalPath().isBlank()) {
                return;
            }

            String localPath = workspace.getLocalPath();

            if (parameters.containsKey("filePath")) {
                String filePath = (String) parameters.get("filePath");
                if (!new File(filePath).isAbsolute()) {
                    parameters.put("filePath", new File(localPath, filePath).getAbsolutePath());
                }
            }

            if (parameters.containsKey("directoryPath")) {
                String dirPath = (String) parameters.get("directoryPath");
                if (!new File(dirPath).isAbsolute()) {
                    parameters.put("directoryPath", new File(localPath, dirPath).getAbsolutePath());
                }
            }

            if (parameters.containsKey("workingDirectory")) {
                String workDir = (String) parameters.get("workingDirectory");
                if (workDir != null && !workDir.isBlank() && !new File(workDir).isAbsolute()) {
                    parameters.put("workingDirectory", new File(localPath, workDir).getAbsolutePath());
                }
            } else {
                parameters.put("workingDirectory", localPath);
            }
        } catch (Exception e) {
            log.warn("解析工作空间路径失败, workspaceId={}", workspaceId, e);
        }
    }

    /**
     * 从可能嵌套的 {type, value} 结构中提取实际值
     */
    private Object extractValue(Object value) {
        if (value instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> valueMap = (Map<String, Object>) value;
            // 如果有 value 字段，优先使用它
            if (valueMap.containsKey("description")) {
                return valueMap.get("description");
            }
            if (valueMap.containsKey("value")) {
                return valueMap.get("value");
            }
            // 如果有 type 字段但没有 value，尝试直接返回原始对象
            // 或者根据 type 进行转换
        }
        // 不是嵌套结构，直接返回
        return value;
    }
}
