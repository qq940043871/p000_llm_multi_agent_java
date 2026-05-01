package com.multiagent.v2.controller;

import com.multiagent.v2.common.result.PageResult;
import com.multiagent.v2.common.result.R;
import com.multiagent.v2.dto.ToolDTO;
import com.multiagent.v2.dto.ToolTestRequest;
import com.multiagent.v2.entity.ToolEntity;
import com.multiagent.v2.service.ToolService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/tools")
@RequiredArgsConstructor
public class ToolController {

    private final ToolService toolService;

    @GetMapping
    public R<PageResult<ToolEntity>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return R.ok(toolService.list(page, size, keyword));
    }

    @GetMapping("/builtin")
    public R<List<ToolEntity>> listBuiltin() {
        return R.ok(toolService.listBuiltin());
    }

    @GetMapping("/{id}")
    public R<ToolEntity> getById(@PathVariable Long id) {
        return R.ok(toolService.getById(id));
    }

    @PostMapping
    public R<ToolEntity> create(@Valid @RequestBody ToolDTO dto) {
        return R.ok(toolService.create(dto));
    }

    @PutMapping("/{id}")
    public R<ToolEntity> update(@PathVariable Long id, @Valid @RequestBody ToolDTO dto) {
        return R.ok(toolService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        toolService.delete(id);
        return R.ok();
    }

    @PostMapping("/test")
    public R<Map<String, Object>> test(@RequestBody ToolTestRequest request) {
        return R.ok(toolService.testTool(request));
    }
}
