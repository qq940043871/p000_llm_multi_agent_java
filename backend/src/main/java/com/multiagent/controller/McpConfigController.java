package com.multiagent.controller;

import com.multiagent.common.result.PageResult;
import com.multiagent.common.result.R;
import com.multiagent.dto.McpConfigDTO;
import com.multiagent.entity.McpConfigEntity;
import com.multiagent.service.McpConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/mcp-configs")
@RequiredArgsConstructor
public class McpConfigController {

    private final McpConfigService mcpConfigService;

    @GetMapping
    public R<PageResult<McpConfigEntity>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return R.ok(mcpConfigService.list(page, size));
    }

    @GetMapping("/{id}")
    public R<McpConfigEntity> getById(@PathVariable Long id) {
        return R.ok(mcpConfigService.getById(id));
    }

    @PostMapping
    public R<McpConfigEntity> create(@Valid @RequestBody McpConfigDTO dto) {
        return R.ok(mcpConfigService.create(dto));
    }

    @PutMapping("/{id}")
    public R<McpConfigEntity> update(@PathVariable Long id, @Valid @RequestBody McpConfigDTO dto) {
        return R.ok(mcpConfigService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        mcpConfigService.delete(id);
        return R.ok();
    }

    @PostMapping("/{id}/toggle-enabled")
    public R<Void> toggleEnabled(@PathVariable Long id) {
        mcpConfigService.toggleEnabled(id);
        return R.ok();
    }
}
