package com.aidocqa.backend.repository;

import com.aidocqa.backend.entity.SharedLink;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SharedLinkRepository extends JpaRepository<SharedLink, Long> {
    Optional<SharedLink> findByTokenAndIsActiveTrue(String token);
}
