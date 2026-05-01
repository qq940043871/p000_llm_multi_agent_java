package com.multiagent.v2.entity;

import com.multiagent.v2.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "t_chat_message_v2")
public class ChatMessageEntity extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String threadId;

    @Column(nullable = false)
    private Long agentId;

    @Enumerated(EnumType.STRING)
    @Column(length = 32, nullable = false)
    private MessageType messageType;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(columnDefinition = "TEXT")
    private String toolCalls;

    @Column(columnDefinition = "TEXT")
    private String toolResults;

    @Column(columnDefinition = "TEXT")
    private String thinking;

    private Integer tokenCount;

    @Column(length = 64)
    private String modelName;

    private Long latencyMs;

    public enum MessageType {
        USER, ASSISTANT, SYSTEM, TOOL_CALL, TOOL_RESULT
    }
}
