package com.aidocqa.backend.repository;

import com.aidocqa.backend.entity.Document;
import com.aidocqa.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByUserOrderByCreatedAtDesc(User user);
    long countByUser(User user);
}
