package com.multiagent.repository;

import com.multiagent.entity.McpConfigEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface McpConfigRepository extends JpaRepository<McpConfigEntity, Long> {

    List<McpConfigEntity> findByEnabledTrueAndStatusNot(McpConfigEntity.Status status);

    List<McpConfigEntity> findByProviderAndStatusNot(McpConfigEntity.ProviderType provider, McpConfigEntity.Status status);

    Page<McpConfigEntity> findByStatusNot(McpConfigEntity.Status status, Pageable pageable);
}
