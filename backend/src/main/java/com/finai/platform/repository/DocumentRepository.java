package com.finai.platform.repository;

import com.finai.platform.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    Optional<Document> findByFileHash(String fileHash);
    boolean existsByFileHash(String fileHash);
}
