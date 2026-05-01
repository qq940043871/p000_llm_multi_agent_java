package com.multiagent.v2.repository;

import com.multiagent.v2.common.entity.BaseEntity;
import com.multiagent.v2.entity.ModelConfigEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ModelConfigRepository extends JpaRepository<ModelConfigEntity, Long> {

    List<ModelConfigEntity> findByEnabledTrueAndStatusNot(BaseEntity.Status status);

    List<ModelConfigEntity> findByProviderAndStatusNot(ModelConfigEntity.ProviderType provider, BaseEntity.Status status);

    Page<ModelConfigEntity> findByStatusNot(BaseEntity.Status status, Pageable pageable);

    List<ModelConfigEntity> findByProvider(ModelConfigEntity.ProviderType provider);
}
