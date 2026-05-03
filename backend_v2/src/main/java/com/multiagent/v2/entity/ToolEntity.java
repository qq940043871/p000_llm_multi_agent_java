package com.multiagent.v2.entity;

import com.multiagent.v2.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "t_tool_v2")
public class ToolEntity extends BaseEntity {

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 256)
    private String description;

    @Column(length = 128)
    private String functionName;

    @Enumerated(EnumType.STRING)
    @Column(length = 32, nullable = false)
    private ToolType toolType = ToolType.FUNCTION;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private ToolCategory category = ToolCategory.CUSTOM;

    @Column(columnDefinition = "TEXT")
    private String inputSchema;

    @Column(columnDefinition = "TEXT")
    private String outputSchema;

    @Column(columnDefinition = "TEXT")
    private String implementation;

    @Column(columnDefinition = "TEXT")
    private String scriptContent;

    @Column(length = 512)
    private String httpUrl;

    @Column(length = 16)
    private String httpMethod;

    @Column(columnDefinition = "TEXT")
    private String httpHeaders;

    @Column(columnDefinition = "TEXT")
    private String contextConfig;

    @Column(length = 64)
    private String provider;

    @Column(length = 64)
    private String version;

    private Integer bindCount = 0;

    public enum ToolType {
        FUNCTION, HTTP, SCRIPT
    }

    public enum ToolCategory {
        BUILTIN_VIDEO, BUILTIN_IMAGE, BUILTIN_WECHAT, BUILTIN_FILE, BUILTIN_TERMINAL, BUILTIN_SEARCH, BUILTIN_PREVIEW, BUILTIN_BROWSER, BUILTIN_UI_TEST, CUSTOM
    }
}
