package com.multiagent.v2.repository;

import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.entity.WorkspaceEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkspaceRepository extends JpaRepository<WorkspaceEntity, Long> {

    Page<WorkspaceEntity> findByStatusNot(BaseEntity.Status status, Pageable pageable);

    boolean existsByIsDefault(boolean isDefault);
}
