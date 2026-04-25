package com.finai.platform.repository;

import com.finai.platform.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, UUID> {

    List<DocumentChunk> findByDocumentIdOrderByChunkIndex(UUID documentId);

    void deleteByDocumentId(UUID documentId);

    long countByDocumentId(UUID documentId);

    @Query(value = """
        SELECT dc.* FROM document_chunks dc
        WHERE dc.document_id IN :documentIds
        ORDER BY dc.embedding <=> cast(:embedding as vector)
        LIMIT :topK
        """, nativeQuery = true)
    List<DocumentChunk> findSimilarChunks(
            @Param("embedding") String embedding,
            @Param("documentIds") List<UUID> documentIds,
            @Param("topK") int topK);

    @Query(value = """
        SELECT dc.* FROM document_chunks dc
        ORDER BY dc.embedding <=> cast(:embedding as vector)
        LIMIT :topK
        """, nativeQuery = true)
    List<DocumentChunk> findSimilarChunksAll(
            @Param("embedding") String embedding,
            @Param("topK") int topK);
}
