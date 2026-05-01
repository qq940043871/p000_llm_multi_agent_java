package com.multiagent.v2.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TaskRequest {

    @NotNull(message = "工作空间ID不能为空")
    private Long workspaceId;

    private String threadId;

    private String input;
}
