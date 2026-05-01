package com.multiagent.repository;

import com.multiagent.entity.WorkspaceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkspaceRepository extends JpaRepository<WorkspaceEntity, Long> {

    Page<WorkspaceEntity> findByStatusNot(WorkspaceEntity.Status status, Pageable pageable);

    List<WorkspaceEntity> findByIsDefaultTrueAndStatusNot(WorkspaceEntity.Status status);

    boolean existsByIsDefault(boolean b);
}
