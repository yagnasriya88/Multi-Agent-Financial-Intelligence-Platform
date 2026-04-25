package com.finai.platform.agent.tools;

import com.finai.platform.entity.Document;
import com.finai.platform.repository.DocumentRepository;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
@Slf4j
public class DocumentMetadataTool implements Function<DocumentMetadataTool.Request, DocumentMetadataTool.Response> {

    private final DocumentRepository documentRepository;

    @Override
    public Response apply(Request request) {
        log.info("[DocumentMetadata] documentId={}", request.documentId);

        Document doc = documentRepository.findById(request.documentId)
                .orElse(null);

        if (doc == null) {
            return new Response(null, "Document not found");
        }

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("id", doc.getId());
        metadata.put("filename", doc.getOriginalFilename());
        metadata.put("contentType", doc.getContentType());
        metadata.put("ticker", doc.getTicker());
        metadata.put("fileSize", doc.getFileSize());
        metadata.put("uploadedAt", doc.getUploadedAt().toString());

        return new Response(metadata, null);
    }

    public record Request(
            @JsonProperty(required = true)
            @JsonPropertyDescription("The UUID of the document to get metadata for")
            UUID documentId
    ) {}

    public record Response(Map<String, Object> metadata, String error) {}
}
