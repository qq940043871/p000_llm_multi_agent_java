package com.multiagent.v2.controller;

import com.multiagent.v2.common.result.R;
import com.multiagent.v2.dto.SkillInfoDTO;
import com.multiagent.v2.dto.SkillInstallRequest;
import com.multiagent.v2.service.SkillStoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/skill-store")
@RequiredArgsConstructor
@Tag(name = "技能商店", description = "技能浏览、安装和管理")
public class SkillStoreController {

    private final SkillStoreService skillStoreService;

    @GetMapping("/skills")
    @Operation(summary = "搜索技能", description = "按关键词或分类搜索技能")
    public R<List<SkillInfoDTO>> searchSkills(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            List<SkillInfoDTO> skills = skillStoreService.searchSkills(keyword, category, page, size);
            return R.ok(skills);
        } catch (Exception e) {
            log.error("搜索技能失败", e);
            return R.fail("搜索技能失败: " + e.getMessage());
        }
    }

    @GetMapping("/skills/{skillId}")
    @Operation(summary = "获取技能详情", description = "获取指定技能的详细信息")
    public R<SkillInfoDTO> getSkillDetail(@PathVariable String skillId) {
        try {
            SkillInfoDTO skill = skillStoreService.getSkillDetail(skillId);
            if (skill == null) {
                return R.fail("技能不存在");
            }
            return R.ok(skill);
        } catch (Exception e) {
            log.error("获取技能详情失败", e);
            return R.fail("获取技能详情失败: " + e.getMessage());
        }
    }

    @PostMapping("/skills/install")
    @Operation(summary = "安装技能", description = "从 SkillHub 安装指定技能")
    public R<Void> installSkill(@RequestBody SkillInstallRequest request) {
        try {
            boolean success = skillStoreService.installSkill(request);
            if (success) {
                return R.ok();
            } else {
                return R.fail("安装技能失败");
            }
        } catch (IOException e) {
            log.error("安装技能失败", e);
            return R.fail("安装技能失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/skills/{skillId}")
    @Operation(summary = "卸载技能", description = "卸载已安装的技能")
    public R<Void> uninstallSkill(@PathVariable String skillId) {
        try {
            boolean success = skillStoreService.uninstallSkill(skillId);
            if (success) {
                return R.ok();
            } else {
                return R.fail("卸载技能失败，技能可能不存在");
            }
        } catch (IOException e) {
            log.error("卸载技能失败", e);
            return R.fail("卸载技能失败: " + e.getMessage());
        }
    }

    @GetMapping("/skills/installed")
    @Operation(summary = "获取已安装技能", description = "获取本地已安装的技能列表")
    public R<Set<String>> getInstalledSkills() {
        try {
            Set<String> installed = skillStoreService.getInstalledSkills();
            return R.ok(installed);
        } catch (Exception e) {
            log.error("获取已安装技能失败", e);
            return R.fail("获取已安装技能失败: " + e.getMessage());
        }
    }

    @GetMapping("/categories")
    @Operation(summary = "获取技能分类", description = "获取所有技能分类列表")
    public R<List<String>> getCategories() {
        try {
            List<String> categories = skillStoreService.getCategories();
            return R.ok(categories);
        } catch (Exception e) {
            log.error("获取技能分类失败", e);
            return R.fail("获取技能分类失败: " + e.getMessage());
        }
    }
}
