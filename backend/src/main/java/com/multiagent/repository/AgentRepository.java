package com.multiagent.repository;

import com.multiagent.entity.AgentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AgentRepository extends JpaRepository<AgentEntity, Long> {

    Page<AgentEntity> findByStatusNot(AgentEntity.Status status, Pageable pageable);

    List<AgentEntity> findByStatusNot(AgentEntity.Status status);

    @Query("SELECT a FROM AgentEntity a WHERE a.status <> 'DELETED' AND " +
           "(LOWER(a.name) LIKE LOWER(CONCAT('%',:keyword,'%')) OR " +
           "LOWER(a.description) LIKE LOWER(CONCAT('%',:keyword,'%')))")
    Page<AgentEntity> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    long countByStatusNot(AgentEntity.Status status);

    long countByIsDefaultTrue();
}
