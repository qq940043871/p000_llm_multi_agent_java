package com.multiagent.v2.config;

import com.alibaba.cloud.ai.graph.agent.hook.skills.SkillsAgentHook;
import com.alibaba.cloud.ai.graph.skills.registry.SkillRegistry;
import com.alibaba.cloud.ai.graph.skills.registry.classpath.ClasspathSkillRegistry;
import com.alibaba.cloud.ai.graph.skills.registry.filesystem.FileSystemSkillRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Slf4j
@Configuration
public class SkillsConfig {

    @Value("${skills.enabled:true}")
    private boolean skillsEnabled;

    @Value("${skills.source:classpath}")
    private String skillsSource;

    @Value("${skills.classpath.path:skills}")
    private String classpathSkillsPath;

    @Value("${skills.project.directory:./skills}")
    private String projectSkillsDirectory;

    @Value("${skills.auto-reload:false}")
    private boolean autoReload;

    @Bean
    public SkillRegistry skillRegistry() {
        if (!skillsEnabled) {
            log.info("[SkillsConfig] Skills are disabled");
            return null;
        }

        SkillRegistry registry;

        if ("filesystem".equalsIgnoreCase(skillsSource)) {
            registry = FileSystemSkillRegistry.builder()
                    .projectSkillsDirectory(projectSkillsDirectory)
                    .build();
            log.info("[SkillsConfig] Using FileSystemSkillRegistry with directory: {}", projectSkillsDirectory);
        } else {
            registry = ClasspathSkillRegistry.builder()
                    .classpathPath(classpathSkillsPath)
                    .build();
            log.info("[SkillsConfig] Using ClasspathSkillRegistry with path: {}", classpathSkillsPath);
        }

        log.info("[SkillsConfig] Loaded {} skills", registry.size());
        if (registry.size() > 0) {
            log.info("[SkillsConfig] Available skills: {}", registry.listAll());
        }

        return registry;
    }

    @Bean
    public SkillsAgentHook skillsAgentHook(SkillRegistry skillRegistry, 
                                             @Autowired(required = false) SkillToolBindings skillToolBindings) {
        if (!skillsEnabled || skillRegistry == null) {
            log.info("[SkillsConfig] SkillsAgentHook is disabled");
            return null;
        }

        SkillsAgentHook.Builder builder = SkillsAgentHook.builder()
                .skillRegistry(skillRegistry)
                .autoReload(autoReload);

        // 如果有技能-工具绑定，配置渐进式工具披露
        if (skillToolBindings != null) {
            Map<String, List<ToolCallback>> groupedTools = skillToolBindings.getSkillToolBindings();
            if (!groupedTools.isEmpty()) {
                builder.groupedTools(groupedTools);
                log.info("[SkillsConfig] SkillsAgentHook 配置了 {} 个技能的工具绑定", groupedTools.size());
                
                // 打印绑定详情
                groupedTools.forEach((skillName, tools) -> {
                    log.info("[SkillsConfig] - 技能 '{}' 绑定了 {} 个工具: {}", 
                            skillName, 
                            tools.size(),
                            tools.stream().map(tc -> {
                                try {
                                    java.lang.reflect.Method method = tc.getClass().getMethod("name");
                                    return (String) method.invoke(tc);
                                } catch (Exception e) {
                                    return "unknown-tool";
                                }
                            }).toList());
                });
            }
        }

        SkillsAgentHook hook = builder.build();
        log.info("[SkillsConfig] SkillsAgentHook created with autoReload={}, hasGroupedTools={}", 
                autoReload, 
                skillToolBindings != null);
        
        return hook;
    }
}
