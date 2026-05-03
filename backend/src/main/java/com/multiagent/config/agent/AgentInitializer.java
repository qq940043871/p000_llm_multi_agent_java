package com.multiagent.config.agent;

import com.multiagent.entity.AgentEntity;
import com.multiagent.entity.ModelConfigEntity;
import com.multiagent.repository.AgentRepository;
import com.multiagent.repository.ModelConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentInitializer {

    private final AgentRepository agentRepository;
    private final ModelConfigRepository modelConfigRepository;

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

        List<AgentTemplate> templates = List.of(
                ProductArchitectAgent.getTemplate(),
                UIDesignerAgent.getTemplate(),
                FullStackDeveloperAgent.getTemplate(),
                QualityAssuranceAgent.getTemplate(),
                ContentPlannerAgent.getTemplate(),
                VisualCreatorAgent.getTemplate()
        );

        List<AgentEntity> agents = templates.stream()
                .map(template -> template.toEntity(modelConfigId, provider, modelName))
                .toList();

        agentRepository.saveAll(agents);
        log.info("成功初始化 {} 个默认智能体", agents.size());
    }
}
