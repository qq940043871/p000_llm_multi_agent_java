package com.multiagent.repository;

import com.multiagent.entity.ModelConfigEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ModelConfigRepository extends JpaRepository<ModelConfigEntity, Long> {

    List<ModelConfigEntity> findByEnabledTrueAndStatusNot(ModelConfigEntity.Status status);

    List<ModelConfigEntity> findByProviderAndStatusNot(ModelConfigEntity.ProviderType provider, ModelConfigEntity.Status status);

    Page<ModelConfigEntity> findByStatusNot(ModelConfigEntity.Status status, Pageable pageable);

    List<ModelConfigEntity> findByProvider(ModelConfigEntity.ProviderType provider);
}
