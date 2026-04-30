package com.multiagent.service.collaboration;

import com.multiagent.entity.WorkspaceEntity;
import com.multiagent.repository.AgentRepository;
import com.multiagent.service.AgentExecutorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import com.multiagent.entity.AgentEntity;

import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class CollaborationEngineImpl implements CollaborationEngine {

    private final RoutingStrategy routingStrategy;
    private final SequentialStrategy sequentialStrategy;
    private final ParallelStrategy parallelStrategy;
    private final SupervisorStrategy supervisorStrategy;

    @Override
    public Map<String, Object> execute(WorkspaceEntity workspace, String input, String threadId) {
        log.info("Executing workspace: {}, mode: {}, threadId: {}", workspace.getName(), workspace.getMode(), threadId);
        return switch (workspace.getMode()) {
            case ROUTING -> routingStrategy.execute(workspace, input, threadId);
            case SEQUENTIAL -> sequentialStrategy.execute(workspace, input, threadId);
            case PARALLEL -> parallelStrategy.execute(workspace, input, threadId);
            case SUPERVISOR -> supervisorStrategy.execute(workspace, input, threadId);
        };
    }
}
