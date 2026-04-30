package com.multiagent.repository;

import com.multiagent.entity.WorkspaceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkspaceRepository extends JpaRepository<WorkspaceEntity, Long> {

    Page<WorkspaceEntity> findByStatusNot(WorkspaceEntity.Status status, Pageable pageable);
}
