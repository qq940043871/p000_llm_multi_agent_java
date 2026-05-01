package com.multiagent.v2.service.collaboration;

import com.multiagent.v2.entity.WorkspaceEntity;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

public interface CollaborationEngine {

    Map<String, Object> execute(WorkspaceEntity workspace, String input, String threadId);

    Map<String, Object> executeStream(WorkspaceEntity workspace, String input, String threadId, SseEmitter emitter);
}
