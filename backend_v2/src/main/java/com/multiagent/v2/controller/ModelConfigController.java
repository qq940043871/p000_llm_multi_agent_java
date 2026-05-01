package com.multiagent.v2.controller;

import com.multiagent.v2.common.result.PageResult;
import com.multiagent.v2.common.result.R;
import com.multiagent.v2.dto.ModelConfigDTO;
import com.multiagent.v2.entity.ModelConfigEntity;
import com.multiagent.v2.service.ModelConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/model-configs")
@RequiredArgsConstructor
public class ModelConfigController {

    private final ModelConfigService modelConfigService;

    @GetMapping
    public R<PageResult<ModelConfigEntity>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return R.ok(modelConfigService.list(page, size));
    }

    @GetMapping("/{id}")
    public R<ModelConfigEntity> getById(@PathVariable Long id) {
        return R.ok(modelConfigService.getById(id));
    }

    @PostMapping
    public R<ModelConfigEntity> create(@Valid @RequestBody ModelConfigDTO dto) {
        return R.ok(modelConfigService.create(dto));
    }

    @PutMapping("/{id}")
    public R<ModelConfigEntity> update(@PathVariable Long id, @Valid @RequestBody ModelConfigDTO dto) {
        return R.ok(modelConfigService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        modelConfigService.delete(id);
        return R.ok();
    }

    @PostMapping("/{id}/toggle-enabled")
    public R<Void> toggleEnabled(@PathVariable Long id) {
        modelConfigService.toggleEnabled(id);
        return R.ok();
    }
}
