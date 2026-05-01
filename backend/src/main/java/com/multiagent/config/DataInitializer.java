package com.multiagent.config;

import com.multiagent.config.agent.AgentInitializer;
import com.multiagent.config.tool.ToolInitializer;
import com.multiagent.config.workspace.WorkspaceInitializer;
import com.multiagent.service.ModelConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final ModelConfigService modelConfigService;
    private final AgentInitializer agentInitializer;
    private final ToolInitializer toolInitializer;
    private final WorkspaceInitializer workspaceInitializer;

    @Override
    public void run(String... args) {
        log.info("Initializing default data...");
        modelConfigService.initDefaultConfigs();
        toolInitializer.initBuiltinTools();
        agentInitializer.initDefaultAgents();
        workspaceInitializer.initDefaultWorkspaces();
        log.info("Default data initialization completed.");
    }
}
