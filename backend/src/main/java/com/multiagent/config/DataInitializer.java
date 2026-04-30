package com.multiagent.config;

import com.multiagent.service.McpConfigService;
import com.multiagent.service.ToolService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final McpConfigService mcpConfigService;
    private final ToolService toolService;

    @Override
    public void run(String... args) {
        log.info("Initializing default data...");
        mcpConfigService.initDefaultConfigs();
        toolService.initBuiltinTools();
        log.info("Default data initialization completed.");
    }
}
