package com.multiagent.service;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RuntimeUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class ToolExecutorService {

    public Map<String, Object> execute(String functionName, Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        try {
            switch (functionName) {
                case "file_create":
                    result = executeFileCreate(parameters);
                    break;
                case "file_read":
                    result = executeFileRead(parameters);
                    break;
                case "file_list":
                    result = executeFileList(parameters);
                    break;
                case "file_edit":
                    result = executeFileEdit(parameters);
                    break;
                case "file_delete":
                    result = executeFileDelete(parameters);
                    break;
                case "terminal_execute":
                    result = executeTerminalCommand(parameters);
                    break;
                case "preview_open":
                    result = executeOpenPreview(parameters);
                    break;
                case "web_search":
                    result = executeWebSearch(parameters);
                    break;
                default:
                    result.put("success", false);
                    result.put("message", "未知的工具: " + functionName);
            }
        } catch (Exception e) {
            log.error("执行工具失败: {}", functionName, e);
            result.put("success", false);
            result.put("message", "执行失败: " + e.getMessage());
        }
        return result;
    }

    private Map<String, Object> executeFileCreate(Map<String, Object> parameters) {
        Map<String, Object> result = new HashMap<>();
        String filePath = (String) parameters.get("filePath");
        String content = (String) parameters.getOrDefault("content", "");
        Boolean overwrite = (Boolean) parameters.getOrDefault("overwrite", false);

        try {
            File file = new File(filePath);
            
            if (file.exists() && !overwrite) {
                result.put("success", false);
                result.put("message", "文件已存在，未覆盖");
                result.put("filePath", filePath);
                return result;
            }

            FileUtil.writeUtf8String(content, file);
            result.put("success", true);
            result.put("message", "文件创建成功");
            result.put("filePath", filePath);
        } catch (Exception e) {
            log.error("创建文件失败", e);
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
                    if (StrUtil.isNotBlank(pattern) && !file.getName().matches(pattern.replace("*", ".*"))) {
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

            if ("append".equals(mode) && StrUtil.isNotBlank(appendContent)) {
                FileUtil.appendUtf8String(appendContent, file);
                result.put("success", true);
                result.put("message", "内容追加成功");
            } else if ("replace".equals(mode) && StrUtil.isNotBlank(oldString) && newString != null) {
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

            if (StrUtil.isNotBlank(workingDirectory)) {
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
                        throw new IOException("文件不存在: " + url);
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
        Integer num = (Integer) parameters.getOrDefault("num", 5);
        String language = (String) parameters.get("language");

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
}
