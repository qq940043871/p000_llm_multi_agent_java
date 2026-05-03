package com.multiagent.v2.entity;

import com.multiagent.v2.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "t_agent_v2")
public class AgentEntity extends BaseEntity {

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 512)
    private String description;

    @Column(columnDefinition = "TEXT")
    private String persona;

    @Column(length = 512)
    private String icon;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private AgentType type = AgentType.REACT;

    @Column(length = 64)
    private String provider;

    @Column(length = 128)
    private String modelName;

    @Column(length = 256)
    private String modelConfigId;

    private Double temperature;

    private Integer maxTokens;

    @Column(columnDefinition = "TEXT")
    private String systemPrompt;

    @Column(columnDefinition = "TEXT")
    private String toolIds;

    @Column(columnDefinition = "TEXT")
    private String skillIds;

    @Column(length = 64)
    private String memoryType;

    private Integer maxIterations;

    @Column(columnDefinition = "TEXT")
    private String hooksConfig;

    @Column(length = 128)
    private String version;

    @Column(nullable = false)
    private Boolean isDefault = false;

    public enum AgentType {
        REACT, FUNCTION_CALLING, SIMPLE
    }
}
