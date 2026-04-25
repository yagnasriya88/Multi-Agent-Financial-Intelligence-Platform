package com.finai.platform.repository;

import com.finai.platform.entity.IngestionJob;
import com.finai.platform.entity.IngestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IngestionJobRepository extends JpaRepository<IngestionJob, UUID> {
    Optional<IngestionJob> findByDocumentId(UUID documentId);
    List<IngestionJob> findByStatus(IngestionStatus status);
}
