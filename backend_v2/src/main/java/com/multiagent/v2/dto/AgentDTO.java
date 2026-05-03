package com.multiagent.v2.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class AgentDTO {

    @NotBlank(message = "名称不能为空")
    private String name;

    private String description;
    private String persona;
    private String icon;
    private String type;
    private String provider;
    private String modelName;
    private String modelConfigId;
    private Double temperature;
    private Integer maxTokens;
    private String systemPrompt;
    private List<Long> toolIds;
    private List<String> skillIds;
    private String memoryType;
    private Integer maxIterations;
    private String hooksConfig;
}
