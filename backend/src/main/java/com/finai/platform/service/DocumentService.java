package com.finai.platform.service;

import com.finai.platform.dto.DocumentDTO;
import com.finai.platform.entity.*;
import com.finai.platform.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final IngestionJobRepository ingestionJobRepository;
    private final DocumentChunkRepository chunkRepository;
    private final MinioStorageService storageService;
    private final IngestionService ingestionService;

    @Value("${minio.bucket}")
    private String bucket;

    @Transactional
    public DocumentDTO uploadDocument(MultipartFile file, String ticker, UUID userId) {
        // Compute file hash for deduplication
        String fileHash = computeHash(file);

        if (documentRepository.existsByFileHash(fileHash)) {
            Document existing = documentRepository.findByFileHash(fileHash).orElseThrow();
            log.info("Document already exists with hash {}, skipping ingestion", fileHash);
            return toDTO(existing, ingestionJobRepository.findByDocumentId(existing.getId()).orElse(null));
        }

        // Upload to MinIO
        String objectKey = storageService.generateObjectKey(file.getOriginalFilename());
        storageService.uploadFile(file, objectKey);

        // Save document metadata
        Document document = Document.builder()
                .filename(objectKey)
                .originalFilename(file.getOriginalFilename())
                .contentType(file.getContentType())
                .fileHash(fileHash)
                .ticker(ticker)
                .fileSize(file.getSize())
                .minioBucket(bucket)
                .minioKey(objectKey)
                .uploadedBy(userId)
                .build();
        document = documentRepository.save(document);

        // Create ingestion job
        IngestionJob job = IngestionJob.builder()
                .documentId(document.getId())
                .status(IngestionStatus.PENDING)
                .build();
        ingestionJobRepository.save(job);

        // Trigger async ingestion
        ingestionService.processDocument(document.getId());

        log.info("Document uploaded: {} ({})", document.getOriginalFilename(), document.getId());
        return toDTO(document, job);
    }

    public List<DocumentDTO> listDocuments() {
        return documentRepository.findAll().stream()
                .map(doc -> toDTO(doc, ingestionJobRepository.findByDocumentId(doc.getId()).orElse(null)))
                .toList();
    }

    public DocumentDTO getDocumentStatus(UUID documentId) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));
        IngestionJob job = ingestionJobRepository.findByDocumentId(documentId).orElse(null);
        return toDTO(doc, job);
    }

    public Document getDocument(UUID documentId) {
        return documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));
    }

    private DocumentDTO toDTO(Document doc, IngestionJob job) {
        //// .chunksCreated(job != null ? job.getChunksCreated() : 0)
        return DocumentDTO.builder()
                .id(doc.getId())
                .filename(doc.getFilename())
                .originalFilename(doc.getOriginalFilename())
                .contentType(doc.getContentType())
                .ticker(doc.getTicker())
                .fileSize(doc.getFileSize())
                .uploadedAt(doc.getUploadedAt())
                .ingestionStatus(job != null ? job.getStatus().name() : "UNKNOWN")
                .chunksCreated(job!=null && job.getChunksCreated()!=null ? job.getChunksCreated(): 0)
                .build();
    }

    private String computeHash(MultipartFile file) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(file.getBytes());
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute file hash", e);
        }
    }
}
