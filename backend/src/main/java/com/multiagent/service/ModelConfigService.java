package com.multiagent.service;

import cn.hutool.core.bean.BeanUtil;
import com.multiagent.common.result.PageResult;
import com.multiagent.dto.ModelConfigDTO;
import com.multiagent.entity.ModelConfigEntity;
import com.multiagent.repository.ModelConfigRepository;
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
public class ModelConfigService {

    private final ModelConfigRepository modelConfigRepository;

    public PageResult<ModelConfigEntity> list(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ModelConfigEntity> result = modelConfigRepository.findByStatusNot(ModelConfigEntity.Status.DELETED, pageRequest);
        return new PageResult<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public ModelConfigEntity getById(Long id) {
        return modelConfigRepository.findById(id)
                .filter(m -> m.getStatus() != ModelConfigEntity.Status.DELETED)
                .orElseThrow(() -> new RuntimeException("模型配置不存在: " + id));
    }

    @Transactional
    public ModelConfigEntity create(ModelConfigDTO dto) {
        ModelConfigEntity entity = new ModelConfigEntity();
        BeanUtil.copyProperties(dto, entity, "provider");
        entity.setProvider(ModelConfigEntity.ProviderType.valueOf(dto.getProvider()));
        return modelConfigRepository.save(entity);
    }

    @Transactional
    public ModelConfigEntity update(Long id, ModelConfigDTO dto) {
        ModelConfigEntity entity = getById(id);
        BeanUtil.copyProperties(dto, entity, "id", "createdAt", "createdBy", "status");
        if (dto.getProvider() != null) {
            entity.setProvider(ModelConfigEntity.ProviderType.valueOf(dto.getProvider()));
        }
        return modelConfigRepository.save(entity);
    }

    @Transactional
    public void delete(Long id) {
        ModelConfigEntity entity = getById(id);
        entity.setStatus(ModelConfigEntity.Status.DELETED);
        modelConfigRepository.save(entity);
    }

    @Transactional
    public void toggleEnabled(Long id) {
        ModelConfigEntity entity = getById(id);
        entity.setEnabled(!entity.getEnabled());
        modelConfigRepository.save(entity);
    }

    @Transactional
    public void initDefaultConfigs() {
        if (modelConfigRepository.count() > 0) return;

        ModelConfigEntity volcengine = new ModelConfigEntity();
        volcengine.setName("火山引擎 CodingPlan");
        volcengine.setDescription("火山引擎AI编程订阅方案 - 默认模型配置");
        volcengine.setProvider(ModelConfigEntity.ProviderType.VOLCENGINE_CODING_PLAN);
        volcengine.setBaseUrl("https://ark.cn-beijing.volces.com/api/v3");
        volcengine.setApiKeyRef("${VOLCENGINE_API_KEY}");
        volcengine.setParameters("{\"default_model\":\"doubao-seed-2.0-code\",\"models\":[\"doubao-seed-2.0-code\",\"doubao-seed-2.0-pro\",\"doubao-seed-2.0-lite\"]}");
        volcengine.setRateLimitConfig("{\"requests_per_minute\":60,\"tokens_per_minute\":100000}");
        modelConfigRepository.save(volcengine);

        ModelConfigEntity xiaomi = new ModelConfigEntity();
        xiaomi.setName("小米 CodingPlan");
        xiaomi.setDescription("小米AI编程订阅方案 - 默认模型配置");
        xiaomi.setProvider(ModelConfigEntity.ProviderType.XIAOMI_CODING_PLAN);
        xiaomi.setBaseUrl("https://token-plan-cn.xiaomimimo.com/v1");
        xiaomi.setApiKeyRef("${XIAOMI_API_KEY}");
        xiaomi.setParameters("{\"default_model\":\"mimo-v2.5-pro\",\"models\":[\"mimo-v2.5-pro\",\"mimo-v2.5\"]}");
        xiaomi.setRateLimitConfig("{\"requests_per_minute\":30,\"tokens_per_minute\":50000}");
        modelConfigRepository.save(xiaomi);

        log.info("Initialized default model configs for Volcengine and Xiaomi");
    }
}
