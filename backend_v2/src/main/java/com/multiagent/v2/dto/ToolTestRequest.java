package com.multiagent.v2.dto;

import lombok.Data;

@Data
public class ToolTestRequest {

    private Long toolId;
    private String functionName;
    private String parameters;
}
