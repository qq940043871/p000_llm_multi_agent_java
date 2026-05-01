package com.multiagent.v2.repository;

import com.multiagent.v2.entity.ChatMessageEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, Long> {

    List<ChatMessageEntity> findByThreadIdOrderByCreatedAtAsc(String threadId);

    Page<ChatMessageEntity> findByAgentIdOrderByCreatedAtDesc(Long agentId, Pageable pageable);
}
