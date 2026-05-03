package com.multiagent.v2.controller;

import com.alibaba.cloud.ai.graph.agent.hook.skills.SkillsAgentHook;
import com.alibaba.cloud.ai.graph.skills.registry.SkillRegistry;
import com.multiagent.v2.common.result.R;
import com.multiagent.v2.config.SkillToolBindings;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/skill-management")
@RequiredArgsConstructor
@Tag(name = "技能管理", description = "技能系统状态管理和监控")
public class SkillManagementController {

    private final SkillRegistry skillRegistry;
    private final SkillsAgentHook skillsAgentHook;
    private final SkillToolBindings skillToolBindings;

    @GetMapping("/status")
    @Operation(summary = "获取技能系统状态", description = "获取技能系统的整体状态信息")
    public R<SkillSystemStatus> getSkillSystemStatus() {
        try {
            SkillSystemStatus status = new SkillSystemStatus();
            
            // 技能注册表状态
            if (skillRegistry != null) {
                status.setSkillRegistryEnabled(true);
                status.setSkillRegistryType(skillRegistry.getRegistryType());
                status.setSkillCount(skillRegistry.size());
                // listAll() 返回 SkillMetadata 列表，提取名称
                List<String> skillNames = new ArrayList<>();
                for (Object meta : skillRegistry.listAll()) {
                    try {
                        java.lang.reflect.Method nameMethod = meta.getClass().getMethod("getName");
                        skillNames.add((String) nameMethod.invoke(meta));
                    } catch (Exception e) {
                        log.warn("[SkillManagement] 无法获取技能名称", e);
                    }
                }
                status.setSkillNames(skillNames);
            } else {
                status.setSkillRegistryEnabled(false);
            }

            // Skills Hook 状态
            if (skillsAgentHook != null) {
                status.setSkillsHookEnabled(true);
                status.setAutoReloadEnabled(isAutoReloadEnabled());
                status.setHookSkillCount(skillsAgentHook.getSkillCount());
            } else {
                status.setSkillsHookEnabled(false);
            }

            // 工具绑定状态
            if (skillToolBindings != null) {
                status.setToolBindingsEnabled(true);
                status.setSkillsWithTools(skillToolBindings.getSkillsWithTools());
                
                // 统计工具总数
                int totalTools = 0;
                Map<String, Integer> skillToolCounts = new HashMap<>();
                for (String skillName : skillToolBindings.getSkillsWithTools()) {
                    List<ToolCallback> tools = skillToolBindings.getToolsForSkill(skillName);
                    int count = tools.size();
                    totalTools += count;
                    skillToolCounts.put(skillName, count);
                }
                status.setTotalToolsBound(totalTools);
                status.setSkillToolCounts(skillToolCounts);
            } else {
                status.setToolBindingsEnabled(false);
            }

            log.info("[SkillManagement] 获取系统状态: {}", status);
            return R.ok(status);
        } catch (Exception e) {
            log.error("[SkillManagement] 获取系统状态失败", e);
            return R.fail("获取系统状态失败: " + e.getMessage());
        }
    }

    @GetMapping("/skills/{skillName}/detail")
    @Operation(summary = "获取技能详情", description = "获取指定技能的详细信息，包括绑定的工具")
    public R<SkillDetail> getSkillDetail(@PathVariable String skillName) {
        try {
            SkillDetail detail = new SkillDetail();
            detail.setSkillName(skillName);

            // 检查技能是否存在
            if (skillRegistry != null && skillRegistry.contains(skillName)) {
                detail.setSkillExists(true);
                // 尝试获取技能路径（通过反射）
                try {
                    java.lang.reflect.Method getPathMethod = skillRegistry.getClass().getMethod("getSkillPath", String.class);
                    String skillPath = (String) getPathMethod.invoke(skillRegistry, skillName);
                    detail.setSkillPath(skillPath);
                } catch (Exception e) {
                    log.debug("[SkillManagement] 无法获取技能路径", e);
                }
                // 读取技能内容（截断避免太大）
                String content = skillRegistry.readSkillContent(skillName);
                if (content != null && content.length() > 500) {
                    content = content.substring(0, 500) + "...[已截断]";
                }
                detail.setSkillContent(content);
            } else {
                detail.setSkillExists(false);
            }

            // 检查工具绑定
            if (skillToolBindings != null && skillToolBindings.hasToolsForSkill(skillName)) {
                detail.setHasBoundTools(true);
                List<ToolCallback> tools = skillToolBindings.getToolsForSkill(skillName);
                detail.setToolCount(tools.size());
                
                // 收集工具信息
                List<ToolInfo> toolInfos = new ArrayList<>();
                for (ToolCallback tool : tools) {
                    try {
                        java.lang.reflect.Method nameMethod = tool.getClass().getMethod("name");
                        String toolName = (String) nameMethod.invoke(tool);
                        
                        java.lang.reflect.Method descMethod = tool.getClass().getMethod("description");
                        String toolDesc = (String) descMethod.invoke(tool);
                        
                        toolInfos.add(new ToolInfo(toolName, toolDesc));
                    } catch (Exception e) {
                        log.warn("[SkillManagement] 获取工具信息失败", e);
                    }
                }
                detail.setBoundTools(toolInfos);
            } else {
                detail.setHasBoundTools(false);
            }

            log.info("[SkillManagement] 获取技能详情: {}", skillName);
            return R.ok(detail);
        } catch (Exception e) {
            log.error("[SkillManagement] 获取技能详情失败: {}", skillName, e);
            return R.fail("获取技能详情失败: " + e.getMessage());
        }
    }

    @PostMapping("/reload")
    @Operation(summary = "重新加载技能", description = "强制重新加载所有技能（需要 SkillRegistry 支持 reload）")
    public R<String> reloadSkills() {
        try {
            if (skillRegistry != null) {
                try {
                    skillRegistry.reload();
                    log.info("[SkillManagement] 技能已重新加载");
                    return R.ok("技能重新加载成功");
                } catch (UnsupportedOperationException e) {
                    log.warn("[SkillManagement] SkillRegistry 不支持 reload", e);
                    return R.fail("当前 SkillRegistry 不支持 reload 操作");
                }
            } else {
                return R.fail("SkillRegistry 未启用");
            }
        } catch (Exception e) {
            log.error("[SkillManagement] 重新加载技能失败", e);
            return R.fail("重新加载技能失败: " + e.getMessage());
        }
    }

    /**
     * 检查是否启用了自动重载（通过反射检查）
     */
    private boolean isAutoReloadEnabled() {
        try {
            // 这里我们无法直接访问 SkillsAgentHook 的 autoReload 字段
            // 但在配置时我们已经记录了相关信息
            // 返回一个默认值，实际可以通过其他方式获取
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    // ============= DTO 类 =============

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillSystemStatus {
        private boolean skillRegistryEnabled;
        private String skillRegistryType;
        private int skillCount;
        private List<String> skillNames;
        private boolean skillsHookEnabled;
        private boolean autoReloadEnabled;
        private int hookSkillCount;
        private boolean toolBindingsEnabled;
        private List<String> skillsWithTools;
        private int totalToolsBound;
        private Map<String, Integer> skillToolCounts;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillDetail {
        private String skillName;
        private boolean skillExists;
        private String skillPath;
        private String skillContent;
        private boolean hasBoundTools;
        private int toolCount;
        private List<ToolInfo> boundTools;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToolInfo {
        private String name;
        private String description;
    }
}
