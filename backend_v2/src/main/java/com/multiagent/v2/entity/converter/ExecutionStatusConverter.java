package com.multiagent.v2.entity.converter;

import com.multiagent.v2.entity.TaskExecutionEntity;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Converter(autoApply = true)
public class ExecutionStatusConverter implements AttributeConverter<TaskExecutionEntity.ExecutionStatus, String> {

    @Override
    public String convertToDatabaseColumn(TaskExecutionEntity.ExecutionStatus status) {
        if (status == null) {
            return null;
        }
        return status.name();
    }

    @Override
    public TaskExecutionEntity.ExecutionStatus convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }

        try {
            // 先尝试直接用名字解析（当前格式）
            return TaskExecutionEntity.ExecutionStatus.valueOf(dbData);
        } catch (IllegalArgumentException e) {
            // 如果失败，尝试用 ordinal 解析（旧数据兼容）
            try {
                int ordinal = Integer.parseInt(dbData);
                TaskExecutionEntity.ExecutionStatus[] values = TaskExecutionEntity.ExecutionStatus.values();
                if (ordinal >= 0 && ordinal < values.length) {
                    log.warn("[ExecutionStatusConverter] 兼容旧数据: ordinal={} -> {}", ordinal, values[ordinal]);
                    return values[ordinal];
                }
            } catch (NumberFormatException nfe) {
                // 忽略，继续处理
            }
            log.error("[ExecutionStatusConverter] 无法解析状态: {}", dbData);
            return TaskExecutionEntity.ExecutionStatus.PENDING; // 降级到默认值
        }
    }
}
