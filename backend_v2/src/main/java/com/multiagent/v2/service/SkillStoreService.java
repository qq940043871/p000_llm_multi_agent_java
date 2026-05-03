package com.multiagent.v2.service;

import com.multiagent.v2.dto.SkillInfoDTO;
import com.multiagent.v2.dto.SkillInstallRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SkillStoreService {

    @Value("${skills.project.directory:./skills}")
    private String skillsDirectory;

    private final Map<String, SkillInfoDTO> mockSkillCache = new ConcurrentHashMap<>();

    public SkillStoreService() {
        initMockSkills();
    }

    private void initMockSkills() {
        mockSkillCache.put("self-improving-agent", SkillInfoDTO.builder()
                .id("self-improving-agent")
                .name("Self-Improving Agent")
                .description("让AI不断自我学习和进化的强大技能")
                .category("AI增强")
                .author("steipete")
                .version("1.0.0")
                .downloads(559000L)
                .stars(3400L)
                .url("https://www.skillhub.cn/skills/self-improving-agent")
                .build());
        mockSkillCache.put("summarize", SkillInfoDTO.builder()
                .id("summarize")
                .name("Summarize")
                .description("快速总结网页、PDF、图片、音频和YouTube内容")
                .category("信息处理")
                .author("steipete")
                .version("1.0.0")
                .downloads(411000L)
                .stars(745L)
                .url("https://www.skillhub.cn/skills/summarize")
                .build());
        mockSkillCache.put("find-skills", SkillInfoDTO.builder()
                .id("find-skills")
                .name("Find Skills")
                .description("智能发现和推荐最适合你的技能")
                .category("工具")
                .author("clawhub")
                .version("1.2.0")
                .downloads(400000L)
                .stars(1100L)
                .url("https://www.skillhub.cn/skills/find-skills")
                .build());
        mockSkillCache.put("github", SkillInfoDTO.builder()
                .id("github")
                .name("Github")
                .description("GitHub仓库管理、Issue处理、代码审查一站式技能")
                .category("开发工具")
                .author("github")
                .version("2.1.0")
                .downloads(264000L)
                .stars(556L)
                .url("https://www.skillhub.cn/skills/github")
                .build());
        mockSkillCache.put("weather", SkillInfoDTO.builder()
                .id("weather")
                .name("Weather")
                .description("获取全球任意城市的实时天气和天气预报")
                .category("垂直场景")
                .author("weatherapi")
                .version("1.0.5")
                .downloads(189000L)
                .stars(373L)
                .url("https://www.skillhub.cn/skills/weather")
                .build());
        mockSkillCache.put("nano-pdf", SkillInfoDTO.builder()
                .id("nano-pdf")
                .name("Nano Pdf")
                .description("轻量级PDF处理工具，支持阅读、转换和编辑")
                .category("信息处理")
                .author("nanolab")
                .version("1.3.0")
                .downloads(98000L)
                .stars(238L)
                .url("https://www.skillhub.cn/skills/nano-pdf")
                .build());
        mockSkillCache.put("excel-xlsx", SkillInfoDTO.builder()
                .id("excel-xlsx")
                .name("Excel / XLSX")
                .description("Excel文件处理和数据分析技能")
                .category("办公协同")
                .author("excelteam")
                .version("2.0.0")
                .downloads(94000L)
                .stars(246L)
                .url("https://www.skillhub.cn/skills/excel-xlsx")
                .build());
        mockSkillCache.put("notion", SkillInfoDTO.builder()
                .id("notion")
                .name("Notion")
                .description("Notion知识库管理和自动化操作技能")
                .category("知识管理")
                .author("notion")
                .version("1.5.0")
                .downloads(82000L)
                .stars(239L)
                .url("https://www.skillhub.cn/skills/notion")
                .build());
        mockSkillCache.put("baidu-search", SkillInfoDTO.builder()
                .id("baidu-search")
                .name("Baidu web search")
                .description("百度网页搜索，获取中文互联网内容")
                .category("搜索研究")
                .author("baidu")
                .version("1.0.0")
                .downloads(85000L)
                .stars(210L)
                .url("https://www.skillhub.cn/skills/baidu-search")
                .build());
        mockSkillCache.put("agent-browser", SkillInfoDTO.builder()
                .id("agent-browser")
                .name("Agent Browser")
                .description("浏览器自动化，让AI帮你上网操作")
                .category("浏览器自动化")
                .author("browserlab")
                .version("1.4.0")
                .downloads(246000L)
                .stars(671L)
                .url("https://www.skillhub.cn/skills/agent-browser")
                .build());
    }

    public List<SkillInfoDTO> searchSkills(String keyword, String category, int page, int size) {
        Set<String> installedSkills = getInstalledSkills();

        return mockSkillCache.values().stream()
                .filter(skill -> {
                    boolean matchKeyword = keyword == null || keyword.isEmpty() ||
                            skill.getName().toLowerCase().contains(keyword.toLowerCase()) ||
                            skill.getDescription().toLowerCase().contains(keyword.toLowerCase());
                    boolean matchCategory = category == null || category.isEmpty() ||
                            skill.getCategory().equals(category);
                    return matchKeyword && matchCategory;
                })
                .peek(skill -> skill.setInstalled(installedSkills.contains(skill.getId())))
                .sorted((a, b) -> b.getDownloads().compareTo(a.getDownloads()))
                .skip((long) (page - 1) * size)
                .limit(size)
                .collect(Collectors.toList());
    }

    public SkillInfoDTO getSkillDetail(String skillId) {
        SkillInfoDTO skill = mockSkillCache.get(skillId);
        if (skill != null) {
            Set<String> installedSkills = getInstalledSkills();
            skill.setInstalled(installedSkills.contains(skillId));
        }
        return skill;
    }

    public boolean installSkill(SkillInstallRequest request) throws IOException {
        String skillId = request.getSkillId();
        String skillName = request.getSkillName() != null ? request.getSkillName() : skillId;

        log.info("Installing skill: {}", skillName);

        Path skillPath = Paths.get(skillsDirectory, skillId);
        if (!Files.exists(skillPath)) {
            Files.createDirectories(skillPath);
        }

        Path skillFile = skillPath.resolve("SKILL.md");
        String skillContent = generateSkillContent(skillId, skillName);
        Files.write(skillFile, skillContent.getBytes(StandardCharsets.UTF_8));

        log.info("Skill {} installed successfully at {}", skillName, skillPath);
        return true;
    }

    public boolean uninstallSkill(String skillId) throws IOException {
        log.info("Uninstalling skill: {}", skillId);

        Path skillPath = Paths.get(skillsDirectory, skillId);
        if (Files.exists(skillPath)) {
            deleteDirectory(skillPath.toFile());
            log.info("Skill {} uninstalled successfully", skillId);
            return true;
        }
        return false;
    }

    public Set<String> getInstalledSkills() {
        Set<String> installed = new HashSet<>();
        File dir = new File(skillsDirectory);
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles(File::isDirectory);
            if (files != null) {
                for (File file : files) {
                    if (new File(file, "SKILL.md").exists()) {
                        installed.add(file.getName());
                    }
                }
            }
        }
        return installed;
    }

    public List<String> getCategories() {
        return mockSkillCache.values().stream()
                .map(SkillInfoDTO::getCategory)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    private String generateSkillContent(String skillId, String skillName) {
        SkillInfoDTO skillInfo = mockSkillCache.get(skillId);
        String description = skillInfo != null ? skillInfo.getDescription() : "来自SkillHub的强大技能";
        String category = skillInfo != null ? skillInfo.getCategory() : "AI增强";
        String author = skillInfo != null ? skillInfo.getAuthor() : "SkillHub";
        String version = skillInfo != null ? skillInfo.getVersion() : "1.0.0";
        
        return String.format("""
                ---
                name: %s
                description: %s
                category: %s
                author: %s
                version: %s
                source: SkillHub
                ---

                # %s

                ## 功能说明

                %s

                ## 技能信息

                - **分类**: %s
                - **作者**: %s
                - **版本**: %s
                - **来源**: SkillHub

                ## 使用方式

                在智能体中直接使用该技能即可。该技能会根据其类别提供相应的AI能力。

                ## 注意事项

                - 此技能由SkillHub提供
                - 请合理使用技能功能
                """, skillId, description, category, author, version, skillName, description, category, author, version);
    }

    private void deleteDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }
}
