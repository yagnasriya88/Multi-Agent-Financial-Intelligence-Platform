package com.finai.platform.controller;

import com.finai.platform.dto.DocumentDTO;
import com.finai.platform.entity.DocumentChunk;
import com.finai.platform.repository.DocumentChunkRepository;
import com.finai.platform.security.JwtTokenProvider;
import com.finai.platform.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final DocumentChunkRepository chunkRepository;
    private final JwtTokenProvider jwtTokenProvider;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentDTO> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "ticker", required = false) String ticker,
            @RequestHeader("Authorization") String authHeader) {

        UUID userId = extractUserId(authHeader);
        DocumentDTO result = documentService.uploadDocument(file, ticker, userId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<DocumentDTO> getStatus(@PathVariable UUID id) {
        return ResponseEntity.ok(documentService.getDocumentStatus(id));
    }

    @GetMapping
    public ResponseEntity<List<DocumentDTO>> listDocuments() {
        return ResponseEntity.ok(documentService.listDocuments());
    }

    @GetMapping("/{id}/chunks")
    public ResponseEntity<List<DocumentChunk>> getChunks(@PathVariable UUID id) {
        return ResponseEntity.ok(chunkRepository.findByDocumentIdOrderByChunkIndex(id));
    }

    private UUID extractUserId(String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        return UUID.fromString(jwtTokenProvider.getUserIdFromToken(token));
    }
}
