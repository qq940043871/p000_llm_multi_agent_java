package com.multiagent.v2.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.common.result.PageResult;
import com.multiagent.v2.dto.ToolDTO;
import com.multiagent.v2.dto.ToolTestRequest;
import com.multiagent.v2.entity.ToolEntity;
import com.multiagent.v2.repository.ToolRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ToolService {

    private final ToolRepository toolRepository;
    private final ToolExecutorService toolExecutorService;

    public PageResult<ToolEntity> list(int page, int size, String keyword) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ToolEntity> result;
        if (keyword != null && !keyword.isBlank()) {
            result = toolRepository.searchByKeyword(keyword, pageRequest);
        } else {
            result = toolRepository.findByStatusNot(BaseEntity.Status.DELETED, pageRequest);
        }
        return new PageResult<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public List<ToolEntity> listBuiltin() {
        List<ToolEntity> builtins = new ArrayList<>();
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_VIDEO, BaseEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_IMAGE, BaseEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_WECHAT, BaseEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_FILE, BaseEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_TERMINAL, BaseEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_SEARCH, BaseEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_PREVIEW, BaseEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_BROWSER, BaseEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_UI_TEST, BaseEntity.Status.DELETED));
        return builtins;
    }

    public ToolEntity getById(Long id) {
        return toolRepository.findById(id)
                .filter(t -> t.getStatus() != BaseEntity.Status.DELETED)
                .orElseThrow(() -> new RuntimeException("工具不存在: " + id));
    }

    @Transactional
    public ToolEntity create(ToolDTO dto) {
        ToolEntity entity = new ToolEntity();
        BeanUtil.copyProperties(dto, entity, "toolType", "category");
        entity.setToolType(dto.getToolType() != null ? ToolEntity.ToolType.valueOf(dto.getToolType()) : ToolEntity.ToolType.FUNCTION);
        entity.setCategory(dto.getCategory() != null ? ToolEntity.ToolCategory.valueOf(dto.getCategory()) : ToolEntity.ToolCategory.CUSTOM);
        entity.setVersion("2.0.0");
        return toolRepository.save(entity);
    }

    @Transactional
    public ToolEntity update(Long id, ToolDTO dto) {
        ToolEntity entity = getById(id);
        BeanUtil.copyProperties(dto, entity, "id", "createdAt", "createdBy", "toolType", "category", "status");
        if (dto.getToolType() != null) {
            entity.setToolType(ToolEntity.ToolType.valueOf(dto.getToolType()));
        }
        if (dto.getCategory() != null) {
            entity.setCategory(ToolEntity.ToolCategory.valueOf(dto.getCategory()));
        }
        return toolRepository.save(entity);
    }

    @Transactional
    public void delete(Long id) {
        ToolEntity entity = getById(id);
        if (entity.getCategory() != ToolEntity.ToolCategory.CUSTOM) {
            throw new RuntimeException("内置工具不可删除");
        }
        entity.setStatus(BaseEntity.Status.DELETED);
        toolRepository.save(entity);
    }

    public Map<String, Object> testTool(ToolTestRequest request) {
        ToolEntity tool;
        if (request.getToolId() != null) {
            tool = getById(request.getToolId());
        } else {
            throw new RuntimeException("请指定toolId");
        }

        Map<String, Object> paramMap = new HashMap<>();
        if (request.getParameters() != null && !request.getParameters().isEmpty()) {
            try {
                paramMap = JSONUtil.toBean(request.getParameters(), Map.class);
            } catch (Exception e) {
                log.warn("解析参数失败，使用空参数", e);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("toolId", tool.getId());
        result.put("toolName", tool.getName());
        result.put("functionName", tool.getFunctionName());
        result.put("category", tool.getCategory().name());

        if (tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_VIDEO ||
            tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_IMAGE ||
            tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_WECHAT) {
            result.put("message", "内置工具测试 - 对接外部服务");
            result.put("parameters", request.getParameters());
            result.put("status", "simulated_success");
            result.put("provider", tool.getProvider());
        } else if (tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_FILE ||
                   tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_TERMINAL ||
                   tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_SEARCH ||
                   tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_PREVIEW ||
                   tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_BROWSER ||
                   tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_UI_TEST) {
            Map<String, Object> executionResult = toolExecutorService.execute(tool.getFunctionName(), paramMap);
            result.putAll(executionResult);
            result.put("status", "executed");
            result.put("provider", "builtin");
        } else {
            result.put("parameters", request.getParameters());
            result.put("status", "ready_for_execution");
            result.put("implementation", tool.getImplementation());
        }
        return result;
    }

    public Map<String, Object> executeTool(String functionName, Map<String, Object> parameters) {
        return toolExecutorService.execute(functionName, parameters);
    }
}
