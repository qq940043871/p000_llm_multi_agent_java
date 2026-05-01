package com.multiagent.v2.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ModelConfigDTO {

    @NotBlank(message = "名称不能为空")
    private String name;

    private String description;
    private String provider;
    private String apiKeyRef;
    private String baseUrl;
    private String parameters;
    private String rateLimitConfig;
    private String extraConfig;
    private Boolean enabled;
}
