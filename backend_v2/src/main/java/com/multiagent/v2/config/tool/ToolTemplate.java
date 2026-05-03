package com.multiagent.v2.config.tool;

import com.multiagent.v2.entity.ToolEntity;
import lombok.Getter;

@Getter
public class ToolTemplate {
    private final String name;
    private final String description;
    private final String functionName;
    private final ToolEntity.ToolType toolType;
    private final ToolEntity.ToolCategory category;
    private final String provider;
    private final String inputSchema;
    private final String outputSchema;
    private final String version;

    public ToolTemplate(Builder builder) {
        this.name = builder.name;
        this.description = builder.description;
        this.functionName = builder.functionName;
        this.toolType = builder.toolType;
        this.category = builder.category;
        this.provider = builder.provider;
        this.inputSchema = builder.inputSchema;
        this.outputSchema = builder.outputSchema;
        this.version = builder.version;
    }

    public ToolEntity toEntity() {
        ToolEntity tool = new ToolEntity();
        tool.setName(name);
        tool.setDescription(description);
        tool.setFunctionName(functionName);
        tool.setToolType(toolType);
        tool.setCategory(category);
        tool.setProvider(provider);
        tool.setInputSchema(inputSchema);
        tool.setOutputSchema(outputSchema);
        tool.setVersion(version);
        return tool;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String name;
        private String description;
        private String functionName;
        private ToolEntity.ToolType toolType = ToolEntity.ToolType.FUNCTION;
        private ToolEntity.ToolCategory category = ToolEntity.ToolCategory.CUSTOM;
        private String provider;
        private String inputSchema;
        private String outputSchema;
        private String version = "2.0.0";

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder functionName(String functionName) {
            this.functionName = functionName;
            return this;
        }

        public Builder toolType(ToolEntity.ToolType toolType) {
            this.toolType = toolType;
            return this;
        }

        public Builder category(ToolEntity.ToolCategory category) {
            this.category = category;
            return this;
        }

        public Builder provider(String provider) {
            this.provider = provider;
            return this;
        }

        public Builder inputSchema(String inputSchema) {
            this.inputSchema = inputSchema;
            return this;
        }

        public Builder outputSchema(String outputSchema) {
            this.outputSchema = outputSchema;
            return this;
        }

        public Builder version(String version) {
            this.version = version;
            return this;
        }

        public ToolTemplate build() {
            return new ToolTemplate(this);
        }
    }
}
