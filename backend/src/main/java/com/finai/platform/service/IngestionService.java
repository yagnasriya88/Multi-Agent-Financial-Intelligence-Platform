package com.finai.platform.service;

import com.finai.platform.entity.*;
import com.finai.platform.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class IngestionService {

    private final DocumentRepository documentRepository;
    private final IngestionJobRepository ingestionJobRepository;
    private final MinioStorageService storageService;
    private final ChunkingService chunkingService;
    private final EmbeddingService embeddingService;
    private final JdbcTemplate jdbcTemplate;

    @Async
    @Transactional
    public void processDocument(UUID documentId) {
        IngestionJob job = ingestionJobRepository.findByDocumentId(documentId)
                .orElseThrow(() -> new RuntimeException("No ingestion job for document: " + documentId));
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        try {
            // Update status to PROCESSING
            job.setStatus(IngestionStatus.PROCESSING);
            job.setStartedAt(Instant.now());
            ingestionJobRepository.save(job);

            log.info("[Ingestion] Processing document: {} ({})", document.getOriginalFilename(), documentId);

            // 1. Download file from MinIO
            InputStream fileStream = storageService.downloadFile(document.getMinioKey());

            // 2. Extract text
            String text = chunkingService.extractText(fileStream, document.getContentType());
            log.info("[Ingestion] Extracted {} characters from {}", text.length(), document.getOriginalFilename());

            // 3. Chunk the text
            List<ChunkingService.ChunkResult> chunks = chunkingService.chunkText(text, documentId);

            // 4. Generate embeddings and store chunks
            int stored = 0;
            for (ChunkingService.ChunkResult chunk : chunks) {
                float[] embedding = embeddingService.generateEmbedding(chunk.content());
                String embeddingStr = embeddingService.embeddingToString(embedding);

                // Insert chunk with embedding using native SQL (for vector type)
                jdbcTemplate.update("""
                    INSERT INTO document_chunks (id, document_id, content, embedding, page_number, 
                                                 section, chunk_index, token_count, metadata, created_at)
                    VALUES (?, ?, ?, ?::vector, ?, ?, ?, ?, ?::jsonb, NOW())
                    """,
                        UUID.randomUUID(),
                        documentId,
                        chunk.content(),
                        embeddingStr,
                        chunk.pageNumber(),
                        chunk.section(),
                        chunk.chunkIndex(),
                        chunk.tokenCount(),
                        "{\"ticker\": \"" + (document.getTicker() != null ? document.getTicker() : "") + "\"}"
                );
                stored++;
            }

            // 5. Update job status
            job.setStatus(IngestionStatus.DONE);
            job.setChunksCreated(stored);
            job.setCompletedAt(Instant.now());
            ingestionJobRepository.save(job);

            log.info("[Ingestion] Completed: {} chunks created for {}", stored, document.getOriginalFilename());

        } catch (Exception e) {
            log.error("[Ingestion] Failed for document {}: {}", documentId, e.getMessage(), e);
            job.setStatus(IngestionStatus.FAILED);
            job.setErrorMessage(e.getMessage());
            job.setCompletedAt(Instant.now());
            ingestionJobRepository.save(job);
        }
    }
}
