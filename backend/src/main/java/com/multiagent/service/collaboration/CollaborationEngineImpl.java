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
        switch (workspace.getMode()) {
            case ROUTING:
                return routingStrategy.execute(workspace, input, threadId);
            case SEQUENTIAL:
                return sequentialStrategy.execute(workspace, input, threadId);
            case PARALLEL:
                return parallelStrategy.execute(workspace, input, threadId);
            case SUPERVISOR:
                return supervisorStrategy.execute(workspace, input, threadId);
            default:
                throw new IllegalArgumentException("Unknown collaboration mode: " + workspace.getMode());
        }
    }
}
