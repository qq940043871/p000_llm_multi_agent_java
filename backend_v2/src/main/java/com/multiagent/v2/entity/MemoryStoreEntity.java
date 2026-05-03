package com.multiagent.v2.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Entity
@Table(name = "memory_store", indexes = {
    @Index(name = "idx_memory_namespace", columnList = "namespace_part_0,namespace_part_1,namespace_part_2"),
    @Index(name = "idx_memory_key", columnList = "memory_key")
})
public class MemoryStoreEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "namespace_part_0", length = 255)
    private String namespacePart0;

    @Column(name = "namespace_part_1", length = 255)
    private String namespacePart1;

    @Column(name = "namespace_part_2", length = 255)
    private String namespacePart2;

    @Column(name = "memory_key", nullable = false, length = 255)
    private String memoryKey;

    @Column(name = "memory_value", columnDefinition = "TEXT")
    private String memoryValue;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public List<String> getNamespaceParts() {
        return List.of(
            namespacePart0 != null ? namespacePart0 : "",
            namespacePart1 != null ? namespacePart1 : "",
            namespacePart2 != null ? namespacePart2 : ""
        );
    }

    public void setNamespaceParts(List<String> namespace) {
        if (namespace != null && namespace.size() > 0) {
            this.namespacePart0 = namespace.get(0);
        }
        if (namespace != null && namespace.size() > 1) {
            this.namespacePart1 = namespace.get(1);
        }
        if (namespace != null && namespace.size() > 2) {
            this.namespacePart2 = namespace.get(2);
        }
    }
}
