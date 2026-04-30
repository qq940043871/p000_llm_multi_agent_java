package com.multiagent.repository;

import com.multiagent.entity.TaskExecutionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskExecutionRepository extends JpaRepository<TaskExecutionEntity, Long> {

    Page<TaskExecutionEntity> findByWorkspaceIdOrderByCreatedAtDesc(Long workspaceId, Pageable pageable);

    List<TaskExecutionEntity> findByThreadId(String threadId);
}
