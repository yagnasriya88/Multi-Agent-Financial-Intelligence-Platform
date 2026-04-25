package com.finai.platform.agent.tools;

import com.finai.platform.entity.DocumentChunk;
import com.finai.platform.repository.DocumentChunkRepository;
import com.finai.platform.service.EmbeddingService;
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
public class SemanticSearchTool implements Function<SemanticSearchTool.Request, SemanticSearchTool.Response> {

    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingService embeddingService;

    @Override
    public Response apply(Request request) {
        log.info("[SemanticSearch] query='{}', topK={}", request.query, request.topK);

        float[] queryEmbedding = embeddingService.generateEmbedding(request.query);
        String embeddingStr = embeddingService.embeddingToString(queryEmbedding);

        int topK = request.topK != null ? request.topK : 5;
        List<DocumentChunk> chunks;

        if (request.documentIds != null && !request.documentIds.isEmpty()) {
            chunks = chunkRepository.findSimilarChunks(embeddingStr, request.documentIds, topK);
        } else {
            chunks = chunkRepository.findSimilarChunksAll(embeddingStr, topK);
        }

        List<ChunkResult> results = chunks.stream()
                .map(c -> new ChunkResult(
                        c.getDocumentId(),
                        c.getContent(),
                        c.getPageNumber(),
                        c.getSection(),
                        c.getChunkIndex()))
                .toList();

        log.info("[SemanticSearch] Found {} results", results.size());
        return new Response(results);
    }

    public record Request(
            @JsonProperty(required = true)
            @JsonPropertyDescription("The search query to find relevant document chunks")
            String query,

            @JsonPropertyDescription("Number of top results to return (default 5)")
            Integer topK,

            @JsonPropertyDescription("Optional list of document IDs to filter by")
            List<UUID> documentIds
    ) {}

    public record Response(List<ChunkResult> results) {}

    public record ChunkResult(UUID documentId, String content, Integer pageNumber,
                               String section, Integer chunkIndex) {}
}
