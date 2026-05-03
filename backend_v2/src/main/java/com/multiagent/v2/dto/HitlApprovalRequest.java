package com.multiagent.v2.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class HitlApprovalRequest {

    @NotNull
    private Long workspaceId;

    @NotBlank
    private String threadId;

    @NotBlank
    private String decision;

    private String toolName;

    private String editedArguments;

    private String rejectReason;
}
