package com.aidocqa.backend.repository;

import com.aidocqa.backend.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {
    List<ChatSession> findByDocumentIdAndUserIdOrderByCreatedAtDesc(Long documentId, Long userId);
}
