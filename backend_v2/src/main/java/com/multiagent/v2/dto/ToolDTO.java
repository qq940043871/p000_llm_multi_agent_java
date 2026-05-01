package com.multiagent.v2.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ToolDTO {

    @NotBlank(message = "名称不能为空")
    private String name;

    private String description;
    private String functionName;
    private String toolType;
    private String category;
    private String inputSchema;
    private String outputSchema;
    private String implementation;
    private String scriptContent;
    private String httpUrl;
    private String httpMethod;
    private String httpHeaders;
    private String contextConfig;
    private String provider;
}
