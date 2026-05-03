package com.multiagent.config.workspace;

import com.multiagent.entity.AgentEntity;
import com.multiagent.entity.WorkspaceEntity;
import com.multiagent.repository.AgentRepository;
import com.multiagent.repository.WorkspaceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class WorkspaceInitializer {

    private final WorkspaceRepository workspaceRepository;
    private final AgentRepository agentRepository;

    @Transactional
    public void initDefaultWorkspaces() {
        if (workspaceRepository.existsByIsDefault(true)) {
            log.info("默认工作空间已存在，跳过初始化");
            return;
        }

        List<AgentEntity> defaultAgents = agentRepository.findAll().stream()
                .filter(AgentEntity::getIsDefault)
                .collect(Collectors.toList());
        Map<String, Long> agentNameToId = defaultAgents.stream()
                .collect(Collectors.toMap(AgentEntity::getName, AgentEntity::getId));

        List<WorkspaceTemplate> templates = List.of(
                CodingMouseWorkspace.getTemplate(agentNameToId),
                WechatSpaceWorkspace.getTemplate(agentNameToId),
                DouyinHouseWorkspace.getTemplate(agentNameToId)
        );

        List<WorkspaceEntity> workspaces = templates.stream()
                .map(WorkspaceTemplate::toEntity)
                .toList();

        workspaceRepository.saveAll(workspaces);
        log.info("成功初始化 {} 个默认工作空间", workspaces.size());
    }
}
