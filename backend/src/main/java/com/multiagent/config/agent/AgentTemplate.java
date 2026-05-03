package com.multiagent.config.agent;

import com.multiagent.entity.AgentEntity;
import lombok.Getter;

import java.util.function.Consumer;

@Getter
public class AgentTemplate {
    private final String name;
    private final String description;
    private final String persona;
    private final String icon;
    private final AgentEntity.AgentType type;
    private final double temperature;
    private final int maxTokens;
    private final int maxIterations;
    private final String memoryType;
    private final String systemPrompt;

    public AgentTemplate(Builder builder) {
        this.name = builder.name;
        this.description = builder.description;
        this.persona = builder.persona;
        this.icon = builder.icon;
        this.type = builder.type;
        this.temperature = builder.temperature;
        this.maxTokens = builder.maxTokens;
        this.maxIterations = builder.maxIterations;
        this.memoryType = builder.memoryType;
        this.systemPrompt = builder.systemPrompt;
    }

    public AgentEntity toEntity(String modelConfigId, String provider, String modelName) {
        AgentEntity agent = new AgentEntity();
        agent.setName(name);
        agent.setDescription(description);
        agent.setPersona(persona);
        agent.setIcon(icon);
        agent.setType(type);
        agent.setModelConfigId(modelConfigId);
        agent.setProvider(provider);
        agent.setModelName(modelName);
        agent.setTemperature(temperature);
        agent.setMaxTokens(maxTokens);
        agent.setMaxIterations(maxIterations);
        agent.setSystemPrompt(systemPrompt);
        agent.setMemoryType(memoryType);
        agent.setVersion("1.0.0");
        agent.setIsDefault(true);
        return agent;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String name;
        private String description;
        private String persona;
        private String icon;
        private AgentEntity.AgentType type = AgentEntity.AgentType.REACT;
        private double temperature = 0.7;
        private int maxTokens = 4096;
        private int maxIterations = 10;
        private String memoryType = "CONVERSATION";
        private String systemPrompt;

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder persona(String persona) {
            this.persona = persona;
            this.systemPrompt = persona;
            return this;
        }

        public Builder icon(String icon) {
            this.icon = icon;
            return this;
        }

        public Builder type(AgentEntity.AgentType type) {
            this.type = type;
            return this;
        }

        public Builder temperature(double temperature) {
            this.temperature = temperature;
            return this;
        }

        public Builder maxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
            return this;
        }

        public Builder maxIterations(int maxIterations) {
            this.maxIterations = maxIterations;
            return this;
        }

        public Builder memoryType(String memoryType) {
            this.memoryType = memoryType;
            return this;
        }

        public Builder systemPrompt(String systemPrompt) {
            this.systemPrompt = systemPrompt;
            return this;
        }

        public AgentTemplate build() {
            return new AgentTemplate(this);
        }
    }
}
