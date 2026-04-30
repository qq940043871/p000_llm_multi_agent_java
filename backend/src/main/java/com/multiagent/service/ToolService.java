package com.multiagent.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.multiagent.common.result.PageResult;
import com.multiagent.dto.ToolDTO;
import com.multiagent.dto.ToolTestRequest;
import com.multiagent.entity.ToolEntity;
import com.multiagent.repository.ToolRepository;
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

    public PageResult<ToolEntity> list(int page, int size, String keyword) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ToolEntity> result;
        if (keyword != null && !keyword.isBlank()) {
            result = toolRepository.searchByKeyword(keyword, pageRequest);
        } else {
            result = toolRepository.findByStatusNot(ToolEntity.Status.DELETED, pageRequest);
        }
        return new PageResult<>(result.getContent(), result.getTotalElements(), page, size);
    }

    public List<ToolEntity> listBuiltin() {
        List<ToolEntity> builtins = new ArrayList<>();
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_VIDEO, ToolEntity.Status.DELETED));
        builtins.addAll(toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_IMAGE, ToolEntity.Status.DELETED));
        return builtins;
    }

    public ToolEntity getById(Long id) {
        return toolRepository.findById(id)
                .filter(t -> t.getStatus() != ToolEntity.Status.DELETED)
                .orElseThrow(() -> new RuntimeException("工具不存在: " + id));
    }

    @Transactional
    public ToolEntity create(ToolDTO dto) {
        ToolEntity entity = new ToolEntity();
        BeanUtil.copyProperties(dto, entity, "toolType", "category");
        entity.setToolType(dto.getToolType() != null ? ToolEntity.ToolType.valueOf(dto.getToolType()) : ToolEntity.ToolType.FUNCTION);
        entity.setCategory(dto.getCategory() != null ? ToolEntity.ToolCategory.valueOf(dto.getCategory()) : ToolEntity.ToolCategory.CUSTOM);
        entity.setVersion("1.0.0");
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
        entity.setStatus(ToolEntity.Status.DELETED);
        toolRepository.save(entity);
    }

    public Map<String, Object> testTool(ToolTestRequest request) {
        ToolEntity tool;
        if (request.getToolId() != null) {
            tool = getById(request.getToolId());
        } else if (request.getFunctionName() != null) {
            tool = toolRepository.findByStatusNot(ToolEntity.Status.DELETED,
                    PageRequest.of(0, 1)).getContent().stream()
                    .filter(t -> request.getFunctionName().equals(t.getFunctionName()))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("工具不存在: " + request.getFunctionName()));
        } else {
            throw new RuntimeException("请指定toolId或functionName");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("toolId", tool.getId());
        result.put("toolName", tool.getName());
        result.put("functionName", tool.getFunctionName());
        result.put("category", tool.getCategory().name());

        if (tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_VIDEO ||
            tool.getCategory() == ToolEntity.ToolCategory.BUILTIN_IMAGE) {
            result.put("message", "内置工具测试 - 对接火山引擎服务");
            result.put("parameters", request.getParameters());
            result.put("status", "simulated_success");
            result.put("provider", "volcengine");
        } else {
            result.put("parameters", request.getParameters());
            result.put("status", "ready_for_execution");
            result.put("implementation", tool.getImplementation());
        }
        return result;
    }

    @Transactional
    public void initBuiltinTools() {
        if (toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_VIDEO, ToolEntity.Status.DELETED).isEmpty()) {
            ToolEntity videoTool = new ToolEntity();
            videoTool.setName("火山引擎视频生成");
            videoTool.setDescription("调用火山引擎视频模型API生成视频");
            videoTool.setFunctionName("volcengine_video_generate");
            videoTool.setToolType(ToolEntity.ToolType.FUNCTION);
            videoTool.setCategory(ToolEntity.ToolCategory.BUILTIN_VIDEO);
            videoTool.setProvider("volcengine");
            videoTool.setInputSchema("{\"type\":\"object\",\"properties\":{\"prompt\":{\"type\":\"string\",\"description\":\"视频描述\"},\"duration\":{\"type\":\"integer\",\"description\":\"视频时长(秒)\",\"default\":5}},\"required\":[\"prompt\"]}");
            videoTool.setOutputSchema("{\"type\":\"object\",\"properties\":{\"video_url\":{\"type\":\"string\"},\"task_id\":{\"type\":\"string\"}}}");
            videoTool.setVersion("1.0.0");
            toolRepository.save(videoTool);
        }

        if (toolRepository.findByCategoryAndStatusNot(ToolEntity.ToolCategory.BUILTIN_IMAGE, ToolEntity.Status.DELETED).isEmpty()) {
            ToolEntity imageTool = new ToolEntity();
            imageTool.setName("火山引擎图片生成");
            imageTool.setDescription("调用火山引擎图片模型API生成图片");
            imageTool.setFunctionName("volcengine_image_generate");
            imageTool.setToolType(ToolEntity.ToolType.FUNCTION);
            imageTool.setCategory(ToolEntity.ToolCategory.BUILTIN_IMAGE);
            imageTool.setProvider("volcengine");
            imageTool.setInputSchema("{\"type\":\"object\",\"properties\":{\"prompt\":{\"type\":\"string\",\"description\":\"图片描述\"},\"size\":{\"type\":\"string\",\"description\":\"图片尺寸\",\"default\":\"1024x1024\"}},\"required\":[\"prompt\"]}");
            imageTool.setOutputSchema("{\"type\":\"object\",\"properties\":{\"image_url\":{\"type\":\"string\"},\"task_id\":{\"type\":\"string\"}}}");
            imageTool.setVersion("1.0.0");
            toolRepository.save(imageTool);
        }
    }
}
