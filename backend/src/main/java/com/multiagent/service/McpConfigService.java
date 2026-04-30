package com.multiagent.service;

import cn.hutool.core.bean.BeanUtil;
import com.multiagent.common.result.PageResult;
import com.multiagent.dto.McpConfigDTO;
import com.multiagent.entity.McpConfigEntity;
import com.multiagent.repository.McpConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class McpConfigService {

    private final McpConfigRepository mcpConfigRepository;

    public PageResult<McpConfigEntity> list(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<McpConfigEntity> result = mcpConfigRepository.findByStatusNot(McpConfigEntity.Status.DELETED, pageRequest);
        return new PageResult<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public McpConfigEntity getById(Long id) {
        return mcpConfigRepository.findById(id)
                .filter(m -> m.getStatus() != McpConfigEntity.Status.DELETED)
                .orElseThrow(() -> new RuntimeException("模型配置不存在: " + id));
    }

    @Transactional
    public McpConfigEntity create(McpConfigDTO dto) {
        McpConfigEntity entity = new McpConfigEntity();
        BeanUtil.copyProperties(dto, entity, "provider");
        entity.setProvider(McpConfigEntity.ProviderType.valueOf(dto.getProvider()));
        return mcpConfigRepository.save(entity);
    }

    @Transactional
    public McpConfigEntity update(Long id, McpConfigDTO dto) {
        McpConfigEntity entity = getById(id);
        BeanUtil.copyProperties(dto, entity, "id", "createdAt", "createdBy", "status");
        if (dto.getProvider() != null) {
            entity.setProvider(McpConfigEntity.ProviderType.valueOf(dto.getProvider()));
        }
        return mcpConfigRepository.save(entity);
    }

    @Transactional
    public void delete(Long id) {
        McpConfigEntity entity = getById(id);
        entity.setStatus(McpConfigEntity.Status.DELETED);
        mcpConfigRepository.save(entity);
    }

    @Transactional
    public void toggleEnabled(Long id) {
        McpConfigEntity entity = getById(id);
        entity.setEnabled(!entity.getEnabled());
        mcpConfigRepository.save(entity);
    }

    @Transactional
    public void initDefaultConfigs() {
        if (mcpConfigRepository.count() > 0) return;

        McpConfigEntity volcengine = new McpConfigEntity();
        volcengine.setName("火山引擎 CodingPlan");
        volcengine.setDescription("火山引擎AI编程订阅方案 - 默认模型配置");
        volcengine.setProvider(McpConfigEntity.ProviderType.VOLCENGINE_CODING_PLAN);
        volcengine.setBaseUrl("https://ark.cn-beijing.volces.com/api/v3");
        volcengine.setApiKeyRef("${VOLCENGINE_API_KEY}");
        volcengine.setParameters("{\"default_model\":\"doubao-pro-32k\",\"models\":[\"doubao-pro-32k\",\"doubao-pro-128k\",\"doubao-lite-32k\"]}");
        volcengine.setRateLimitConfig("{\"requests_per_minute\":60,\"tokens_per_minute\":100000}");
        mcpConfigRepository.save(volcengine);

        McpConfigEntity xiaomi = new McpConfigEntity();
        xiaomi.setName("小米 CodingPlan");
        xiaomi.setDescription("小米AI编程订阅方案 - 默认模型配置");
        xiaomi.setProvider(McpConfigEntity.ProviderType.XIAOMI_CODING_PLAN);
        xiaomi.setBaseUrl("https://api.xiaomimimo.com/v1");
        xiaomi.setApiKeyRef("${XIAOMI_API_KEY}");
        xiaomi.setParameters("{\"default_model\":\"mimo-chat\",\"models\":[\"mimo-chat\",\"mimo-code\"]}");
        xiaomi.setRateLimitConfig("{\"requests_per_minute\":30,\"tokens_per_minute\":50000}");
        mcpConfigRepository.save(xiaomi);

        log.info("Initialized default model configs for Volcengine and Xiaomi");
    }
}
