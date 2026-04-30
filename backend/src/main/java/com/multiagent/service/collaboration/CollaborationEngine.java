package com.multiagent.service.collaboration;

import com.multiagent.entity.WorkspaceEntity;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public interface CollaborationEngine {

    Map<String, Object> execute(WorkspaceEntity workspace, String input, String threadId);
}
