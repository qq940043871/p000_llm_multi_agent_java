package com.multiagent.v2.entity;

import com.multiagent.v2.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "t_model_config_v2")
public class ModelConfigEntity extends BaseEntity {

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 512)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 32, nullable = false)
    private ProviderType provider;

    @Column(length = 256)
    private String apiKeyRef;

    @Column(length = 512)
    private String baseUrl;

    @Column(columnDefinition = "TEXT")
    private String parameters;

    @Column(columnDefinition = "TEXT")
    private String rateLimitConfig;

    @Column(columnDefinition = "TEXT")
    private String extraConfig;

    private Boolean enabled = true;

    public enum ProviderType {
        XIAOMI_CODING_PLAN,
        VOLCENGINE_CODING_PLAN,
        OPENAI_COMPATIBLE,
        CUSTOM
    }
}
