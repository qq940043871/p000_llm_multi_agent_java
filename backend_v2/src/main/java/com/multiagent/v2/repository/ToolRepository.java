package com.multiagent.v2.repository;

import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.entity.ToolEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ToolRepository extends JpaRepository<ToolEntity, Long> {

    Page<ToolEntity> findByStatusNot(BaseEntity.Status status, Pageable pageable);

    List<ToolEntity> findByCategoryAndStatusNot(ToolEntity.ToolCategory category, BaseEntity.Status status);

    @Query("SELECT t FROM ToolEntity t WHERE t.status <> 'DELETED' AND " +
           "(LOWER(t.name) LIKE LOWER(CONCAT('%',:keyword,'%')) OR " +
           "LOWER(t.description) LIKE LOWER(CONCAT('%',:keyword,'%')))")
    Page<ToolEntity> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    List<ToolEntity> findByIdIn(List<Long> ids);
}
