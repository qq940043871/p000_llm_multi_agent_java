package com.multiagent.v2.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 技能与工具绑定配置
 * 实现渐进式工具披露：工具随技能一起激活
 */
@Slf4j
@Configuration
public class SkillToolBindings {

    private final Map<String, List<ToolCallback>> skillToolBindings = new ConcurrentHashMap<>();

    public SkillToolBindings() {
        initializeBindings();
    }

    /**
     * 初始化技能-工具绑定
     */
    private void initializeBindings() {
        log.info("[SkillToolBindings] 初始化技能-工具绑定");

        // 为每个技能绑定对应的工具
        bindSelfImprovingAgentTools();
        bindSummarizeTools();
        bindFindSkillsTools();
        bindGithubTools();
        bindWeatherTools();
        bindNanoPdfTools();
        bindExcelXlsTools();
        bindNotionTools();
        bindBaiduSearchTools();
        bindAgentBrowserTools();

        log.info("[SkillToolBindings] 初始化完成，绑定了 {} 个技能的工具", skillToolBindings.size());
    }

    /**
     * Self-Improving Agent 技能工具
     */
    private void bindSelfImprovingAgentTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        // 自我改进相关的工具示例
        tools.add(createSimpleTool(
            "self_reflect",
            "对之前的回答进行反思和改进，分析优缺点并提出优化建议",
            """
            {
              "type": "object",
              "properties": {
                "previous_answer": {
                  "type": "string",
                  "description": "需要反思的之前回答"
                },
                "feedback": {
                  "type": "string",
                  "description": "用户反馈或改进建议（可选）"
                }
              },
              "required": ["previous_answer"]
            }
            """));
        
        tools.add(createSimpleTool(
            "optimize_response",
            "优化回答的结构、语言和内容，提升质量",
            """
            {
              "type": "object",
              "properties": {
                "content": {
                  "type": "string",
                  "description": "需要优化的内容"
                },
                "style": {
                  "type": "string",
                  "description": "优化风格：concise(简洁), detailed(详细), professional(专业), friendly(友好)"
                }
              },
              "required": ["content"]
            }
            """));

        skillToolBindings.put("self-improving-agent", tools);
        log.info("[SkillToolBindings] 绑定 self-improving-agent 技能，{} 个工具", tools.size());
    }

    /**
     * Summarize 技能工具
     */
    private void bindSummarizeTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        // 文件处理工具
        tools.add(createSimpleTool(
            "summarize_text",
            "对文本内容进行摘要总结",
            """
            {
              "type": "object",
              "properties": {
                "text": {
                  "type": "string",
                  "description": "需要总结的文本内容"
                },
                "length": {
                  "type": "string",
                  "description": "摘要长度：short(短), medium(中), long(长)"
                }
              },
              "required": ["text"]
            }
            """));

        tools.add(createSimpleTool(
            "extract_key_points",
            "从文本中提取关键要点",
            """
            {
              "type": "object",
              "properties": {
                "text": {
                  "type": "string",
                  "description": "需要提取要点的文本"
                }
              },
              "required": ["text"]
            }
            """));

        skillToolBindings.put("summarize", tools);
        log.info("[SkillToolBindings] 绑定 summarize 技能，{} 个工具", tools.size());
    }

    /**
     * Find Skills 技能工具
     */
    private void bindFindSkillsTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        tools.add(createSimpleTool(
            "search_skills",
            "根据关键词搜索相关技能",
            """
            {
              "type": "object",
              "properties": {
                "query": {
                  "type": "string",
                  "description": "搜索关键词"
                },
                "category": {
                  "type": "string",
                  "description": "技能分类（可选）"
                }
              },
              "required": ["query"]
            }
            """));

        tools.add(createSimpleTool(
            "recommend_skills",
            "根据任务需求推荐合适的技能",
            """
            {
              "type": "object",
              "properties": {
                "task_description": {
                  "type": "string",
                  "description": "任务描述"
                }
              },
              "required": ["task_description"]
            }
            """));

        skillToolBindings.put("find-skills", tools);
        log.info("[SkillToolBindings] 绑定 find-skills 技能，{} 个工具", tools.size());
    }

    /**
     * GitHub 技能工具
     */
    private void bindGithubTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        tools.add(createSimpleTool(
            "github_search",
            "在 GitHub 上搜索仓库、代码或问题",
            """
            {
              "type": "object",
              "properties": {
                "query": {
                  "type": "string",
                  "description": "搜索查询"
                },
                "type": {
                  "type": "string",
                  "description": "搜索类型：repositories(仓库), code(代码), issues(问题)"
                }
              },
              "required": ["query"]
            }
            """));

        tools.add(createSimpleTool(
            "github_get_repo",
            "获取 GitHub 仓库的详细信息",
            """
            {
              "type": "object",
              "properties": {
                "owner": {
                  "type": "string",
                  "description": "仓库所有者"
                },
                "repo": {
                  "type": "string",
                  "description": "仓库名称"
                }
              },
              "required": ["owner", "repo"]
            }
            """));

        skillToolBindings.put("github", tools);
        log.info("[SkillToolBindings] 绑定 github 技能，{} 个工具", tools.size());
    }

    /**
     * Weather 技能工具
     */
    private void bindWeatherTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        tools.add(createSimpleTool(
            "get_current_weather",
            "获取指定城市的当前天气",
            """
            {
              "type": "object",
              "properties": {
                "city": {
                  "type": "string",
                  "description": "城市名称"
                },
                "country": {
                  "type": "string",
                  "description": "国家代码（可选）"
                }
              },
              "required": ["city"]
            }
            """));

        tools.add(createSimpleTool(
            "get_weather_forecast",
            "获取指定城市的天气预报",
            """
            {
              "type": "object",
              "properties": {
                "city": {
                  "type": "string",
                  "description": "城市名称"
                },
                "days": {
                  "type": "integer",
                  "description": "预报天数，默认7天"
                }
              },
              "required": ["city"]
            }
            """));

        skillToolBindings.put("weather", tools);
        log.info("[SkillToolBindings] 绑定 weather 技能，{} 个工具", tools.size());
    }

    /**
     * Nano PDF 技能工具
     */
    private void bindNanoPdfTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        tools.add(createSimpleTool(
            "pdf_extract_text",
            "从 PDF 文件中提取文本内容",
            """
            {
              "type": "object",
              "properties": {
                "file_path": {
                  "type": "string",
                  "description": "PDF 文件路径"
                },
                "pages": {
                  "type": "string",
                  "description": "页码范围（可选），例如 '1-5' 或 '1,3,5'"
                }
              },
              "required": ["file_path"]
            }
            """));

        tools.add(createSimpleTool(
            "pdf_get_info",
            "获取 PDF 文件的元信息",
            """
            {
              "type": "object",
              "properties": {
                "file_path": {
                  "type": "string",
                  "description": "PDF 文件路径"
                }
              },
              "required": ["file_path"]
            }
            """));

        skillToolBindings.put("nano-pdf", tools);
        log.info("[SkillToolBindings] 绑定 nano-pdf 技能，{} 个工具", tools.size());
    }

    /**
     * Excel/XLSX 技能工具
     */
    private void bindExcelXlsTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        tools.add(createSimpleTool(
            "excel_read_sheet",
            "读取 Excel 文件的指定工作表",
            """
            {
              "type": "object",
              "properties": {
                "file_path": {
                  "type": "string",
                  "description": "Excel 文件路径"
                },
                "sheet_name": {
                  "type": "string",
                  "description": "工作表名称（可选），默认读取第一个"
                }
              },
              "required": ["file_path"]
            }
            """));

        tools.add(createSimpleTool(
            "excel_get_sheets",
            "获取 Excel 文件的所有工作表名称",
            """
            {
              "type": "object",
              "properties": {
                "file_path": {
                  "type": "string",
                  "description": "Excel 文件路径"
                }
              },
              "required": ["file_path"]
            }
            """));

        skillToolBindings.put("excel-xlsx", tools);
        log.info("[SkillToolBindings] 绑定 excel-xlsx 技能，{} 个工具", tools.size());
    }

    /**
     * Notion 技能工具
     */
    private void bindNotionTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        tools.add(createSimpleTool(
            "notion_read_page",
            "读取 Notion 页面内容",
            """
            {
              "type": "object",
              "properties": {
                "page_id": {
                  "type": "string",
                  "description": "Notion 页面 ID"
                }
              },
              "required": ["page_id"]
            }
            """));

        tools.add(createSimpleTool(
            "notion_search",
            "在 Notion 工作区中搜索内容",
            """
            {
              "type": "object",
              "properties": {
                "query": {
                  "type": "string",
                  "description": "搜索查询"
                }
              },
              "required": ["query"]
            }
            """));

        skillToolBindings.put("notion", tools);
        log.info("[SkillToolBindings] 绑定 notion 技能，{} 个工具", tools.size());
    }

    /**
     * Baidu Search 技能工具
     */
    private void bindBaiduSearchTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        // 复用已有的 web_search 工具
        tools.add(createSimpleTool(
            "baidu_web_search",
            "使用百度搜索引擎进行网页搜索",
            """
            {
              "type": "object",
              "properties": {
                "query": {
                  "type": "string",
                  "description": "搜索关键词"
                },
                "num": {
                  "type": "integer",
                  "description": "返回结果数量，默认10"
                }
              },
              "required": ["query"]
            }
            """));

        skillToolBindings.put("baidu-search", tools);
        log.info("[SkillToolBindings] 绑定 baidu-search 技能，{} 个工具", tools.size());
    }

    /**
     * Agent Browser 技能工具
     */
    private void bindAgentBrowserTools() {
        List<ToolCallback> tools = new ArrayList<>();
        
        tools.add(createSimpleTool(
            "browser_navigate",
            "导航到指定的 URL",
            """
            {
              "type": "object",
              "properties": {
                "url": {
                  "type": "string",
                  "description": "目标 URL"
                }
              },
              "required": ["url"]
            }
            """));

        tools.add(createSimpleTool(
            "browser_click",
            "点击页面上的元素",
            """
            {
              "type": "object",
              "properties": {
                "selector": {
                  "type": "string",
                  "description": "CSS 选择器或 XPath"
                }
              },
              "required": ["selector"]
            }
            """));

        tools.add(createSimpleTool(
            "browser_screenshot",
            "获取当前页面的截图",
            """
            {
              "type": "object",
              "properties": {
                "output_path": {
                  "type": "string",
                  "description": "截图保存路径（可选）"
                }
              }
            }
            """));

        skillToolBindings.put("agent-browser", tools);
        log.info("[SkillToolBindings] 绑定 agent-browser 技能，{} 个工具", tools.size());
    }

    /**
     * 创建简单的工具回调（占位实现）
     * 在实际生产中，这些工具应该有真正的实现
     */
    private ToolCallback createSimpleTool(String name, String description, String inputSchema) {
        return FunctionToolCallback.builder(name, (Map<String, Object> params) -> {
            log.info("[SkillTool] 工具 {} 被调用，参数: {}", name, params);
            
            // 占位实现 - 在实际项目中应该有真正的工具实现
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "工具 " + name + " 已调用（这是占位实现）");
            result.put("params", params);
            return cn.hutool.json.JSONUtil.toJsonStr(result);
        })
        .description(description)
        .inputType(Map.class)
        .inputSchema(inputSchema)
        .build();
    }

    /**
     * 获取所有技能-工具绑定
     */
    public Map<String, List<ToolCallback>> getSkillToolBindings() {
        return new HashMap<>(skillToolBindings);
    }

    /**
     * 获取指定技能的工具列表
     */
    public List<ToolCallback> getToolsForSkill(String skillName) {
        return skillToolBindings.getOrDefault(skillName, new ArrayList<>());
    }

    /**
     * 检查技能是否有绑定的工具
     */
    public boolean hasToolsForSkill(String skillName) {
        return skillToolBindings.containsKey(skillName) && !skillToolBindings.get(skillName).isEmpty();
    }

    /**
     * 获取已绑定工具的技能列表
     */
    public List<String> getSkillsWithTools() {
        return new ArrayList<>(skillToolBindings.keySet());
    }
}
