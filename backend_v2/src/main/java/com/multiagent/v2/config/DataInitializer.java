package com.multiagent.v2.config;

import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.config.agent.AgentDefinition;
import com.multiagent.v2.config.agent.ProductArchitectAgent;
import com.multiagent.v2.config.agent.UIDesignerAgent;
import com.multiagent.v2.config.agent.FullStackDeveloperAgent;
import com.multiagent.v2.config.agent.QualityAssuranceAgent;
import com.multiagent.v2.config.agent.ContentPlannerAgent;
import com.multiagent.v2.config.agent.VisualCreatorAgent;
import com.multiagent.v2.config.agent.UITestAgent;
import com.multiagent.v2.config.tool.FileOperationTools;
import com.multiagent.v2.config.tool.ImageGenerationTools;
import com.multiagent.v2.config.tool.PreviewTools;
import com.multiagent.v2.config.tool.TerminalTools;
import com.multiagent.v2.config.tool.WebSearchTools;
import com.multiagent.v2.config.tool.BrowserTools;
import com.multiagent.v2.config.tool.UITestTools;
import com.multiagent.v2.entity.AgentEntity;
import com.multiagent.v2.entity.ModelConfigEntity;
import com.multiagent.v2.entity.ToolEntity;
import com.multiagent.v2.entity.WorkspaceEntity;
import com.multiagent.v2.repository.AgentRepository;
import com.multiagent.v2.repository.ModelConfigRepository;
import com.multiagent.v2.repository.ToolRepository;
import com.multiagent.v2.repository.WorkspaceRepository;
import com.multiagent.v2.service.ModelConfigService;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final ModelConfigService modelConfigService;
    private final AgentRepository agentRepository;
    private final ModelConfigRepository modelConfigRepository;
    private final WorkspaceRepository workspaceRepository;
    private final ToolRepository toolRepository;

    @Override
    public void run(String... args) {
        log.info("Initializing default data for V2...");
        modelConfigService.initDefaultConfigs();
        initDefaultAgents();
        initDefaultWorkspaces();
        initBuiltinTools();
        log.info("Default data initialization completed.");
    }

    @Transactional
    public void initDefaultAgents() {
        if (agentRepository.countByIsDefaultTrue() > 0) {
            log.info("默认智能体已存在，跳过初始化");
            return;
        }

        ModelConfigEntity xiaomiConfig = modelConfigRepository
                .findByProvider(ModelConfigEntity.ProviderType.XIAOMI_CODING_PLAN)
                .stream().findFirst().orElse(null);

        String modelConfigId = xiaomiConfig != null ? String.valueOf(xiaomiConfig.getId()) : null;
        String provider = "XIAOMI_CODING_PLAN";
        String modelName = "mimo-v2.5-pro";

        List<AgentDefinition> definitions = List.of(
                ProductArchitectAgent.getDefinition(),
                UIDesignerAgent.getDefinition(),
                FullStackDeveloperAgent.getDefinition(),
                QualityAssuranceAgent.getDefinition(),
                ContentPlannerAgent.getDefinition(),
                VisualCreatorAgent.getDefinition(),
                UITestAgent.getDefinition()
        );

        List<AgentEntity> agents = definitions.stream()
                .map(def -> def.toEntity(modelConfigId, provider, modelName))
                .toList();

        agentRepository.saveAll(agents);
        log.info("成功初始化 {} 个默认智能体 (基于 Spring AI Alibaba ReactAgent)", agents.size());
    }

    @Transactional
    public void initDefaultWorkspaces() {
        if (workspaceRepository.existsByIsDefault(true)) {
            log.info("默认工作空间已存在，跳过初始化");
            return;
        }

        List<AgentEntity> defaultAgents = agentRepository.findByStatusNot(BaseEntity.Status.DELETED)
                .stream()
                .filter(AgentEntity::getIsDefault)
                .collect(Collectors.toList());
        Map<String, Long> agentNameToId = defaultAgents.stream()
                .collect(Collectors.toMap(AgentEntity::getName, AgentEntity::getId));

        createWorkspace("顺序开发流水线", "产品架构师→UI设计师→全栈开发→质量保障，顺序执行",
                WorkspaceEntity.CollaborationMode.SEQUENTIAL, agentNameToId,
                List.of("产品架构师", "UI设计师", "全栈开发工程师", "质量保障工程师"));

        createWorkspace("并行评审工作台", "多角色并行评审同一需求，汇总意见",
                WorkspaceEntity.CollaborationMode.PARALLEL, agentNameToId,
                List.of("产品架构师", "UI设计师", "全栈开发工程师", "质量保障工程师"));

        createWorkspace("智能路由助手", "根据问题类型自动路由到最合适的智能体",
                WorkspaceEntity.CollaborationMode.ROUTING, agentNameToId,
                List.of("产品架构师", "UI设计师", "全栈开发工程师", "质量保障工程师", "内容策划师", "视觉创作者"));

        createWorkspace("迭代优化循环", "循环执行直到质量达标",
                WorkspaceEntity.CollaborationMode.LOOP, agentNameToId,
                List.of("全栈开发工程师", "质量保障工程师"));

        createWorkspace("主管协调模式", "主管智能体协调子智能体完成复杂任务",
                WorkspaceEntity.CollaborationMode.SUPERVISOR, agentNameToId,
                List.of("产品架构师", "全栈开发工程师", "质量保障工程师"));

        log.info("成功初始化默认工作空间 (含 LOOP 模式)");
    }

    @Transactional
    public void initBuiltinTools() {
        initFileTools();
        initTerminalTools();
        initSearchTools();
        initPreviewTools();
        initBrowserTools();
        initUITestTools();
        initImageGenerationTools();
    }

    private void initFileTools() {
        if (!toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_FILE, BaseEntity.Status.DELETED).isEmpty()) {
            log.info("文件工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(FileOperationTools.getCreateFileTemplate().toEntity());
        toolRepository.save(FileOperationTools.getReadFileTemplate().toEntity());
        toolRepository.save(FileOperationTools.getListFilesTemplate().toEntity());
        toolRepository.save(FileOperationTools.getEditFileTemplate().toEntity());
        toolRepository.save(FileOperationTools.getDeleteFileTemplate().toEntity());
        log.info("成功初始化文件工具");
    }

    private void initTerminalTools() {
        if (!toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_TERMINAL, BaseEntity.Status.DELETED).isEmpty()) {
            log.info("终端工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(TerminalTools.getExecuteCommandTemplate().toEntity());
        log.info("成功初始化终端工具");
    }

    private void initSearchTools() {
        if (!toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_SEARCH, BaseEntity.Status.DELETED).isEmpty()) {
            log.info("搜索工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(WebSearchTools.getWebSearchTemplate().toEntity());
        log.info("成功初始化搜索工具");
    }

    private void initPreviewTools() {
        if (!toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_PREVIEW, BaseEntity.Status.DELETED).isEmpty()) {
            log.info("预览工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(PreviewTools.getOpenPreviewTemplate().toEntity());
        log.info("成功初始化预览工具");
    }

    private void initBrowserTools() {
        if (!toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_BROWSER, BaseEntity.Status.DELETED).isEmpty()) {
            log.info("浏览器工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(BrowserTools.getNavigateTemplate().toEntity());
        toolRepository.save(BrowserTools.getScreenshotTemplate().toEntity());
        toolRepository.save(BrowserTools.getGetContentTemplate().toEntity());
        toolRepository.save(BrowserTools.getClickTemplate().toEntity());
        toolRepository.save(BrowserTools.getFillTemplate().toEntity());
        toolRepository.save(BrowserTools.getGetElementInfoTemplate().toEntity());
        toolRepository.save(BrowserTools.getCloseSessionTemplate().toEntity());
        log.info("成功初始化浏览器工具");
    }

    private void initUITestTools() {
        if (!toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_UI_TEST, BaseEntity.Status.DELETED).isEmpty()) {
            log.info("UI测试工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(UITestTools.getAnalyzeLayoutTemplate().toEntity());
        toolRepository.save(UITestTools.getCheckElementsTemplate().toEntity());
        log.info("成功初始化UI测试工具");
    }

    private void initImageGenerationTools() {
        if (!toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_IMAGE, BaseEntity.Status.DELETED).isEmpty()) {
            log.info("图片生成工具已存在，跳过初始化");
            return;
        }

        toolRepository.save(ImageGenerationTools.getTextToImageTemplate().toEntity());
        toolRepository.save(ImageGenerationTools.getImageToImageTemplate().toEntity());
        toolRepository.save(ImageGenerationTools.getMultiImageGenerationTemplate().toEntity());
        log.info("成功初始化图片生成工具（火山引擎Seedream）");
    }

    private void createWorkspace(String name, String description,
                                  WorkspaceEntity.CollaborationMode mode,
                                  Map<String, Long> agentNameToId,
                                  List<String> agentNames) {
        WorkspaceEntity workspace = new WorkspaceEntity();
        workspace.setName(name);
        workspace.setDescription(description);
        workspace.setMode(mode);
        workspace.setIsDefault(true);

        List<Map<String, Object>> bindings = agentNames.stream()
                .filter(agentNameToId::containsKey)
                .map(agentName -> Map.<String, Object>of(
                        "agentId", agentNameToId.get(agentName),
                        "agentName", agentName,
                        "role", "participant"
                ))
                .toList();

        workspace.setAgentBindings(JSONUtil.toJsonStr(bindings));
        workspaceRepository.save(workspace);
    }
}
