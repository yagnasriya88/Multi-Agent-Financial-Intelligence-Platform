package com.finai.platform.agent.tools;

import com.finai.platform.entity.DocumentChunk;
import com.finai.platform.repository.DocumentChunkRepository;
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
public class DocumentCompareTool implements Function<DocumentCompareTool.Request, DocumentCompareTool.Response> {

    private final DocumentChunkRepository chunkRepository;

    @Override
    public Response apply(Request request) {
        log.info("[DocumentCompare] docA={}, docB={}, aspect={}", request.docIdA, request.docIdB, request.aspect);

        List<DocumentChunk> chunksA = chunkRepository.findByDocumentIdOrderByChunkIndex(request.docIdA);
        List<DocumentChunk> chunksB = chunkRepository.findByDocumentIdOrderByChunkIndex(request.docIdB);

        // Find chunks relevant to the comparison aspect
        String aspect = request.aspect.toLowerCase();
        List<String> relevantA = chunksA.stream()
                .filter(c -> c.getContent().toLowerCase().contains(aspect))
                .map(DocumentChunk::getContent)
                .limit(3)
                .toList();

        List<String> relevantB = chunksB.stream()
                .filter(c -> c.getContent().toLowerCase().contains(aspect))
                .map(DocumentChunk::getContent)
                .limit(3)
                .toList();

        return new Response(relevantA, relevantB, request.aspect);
    }

    public record Request(
            @JsonProperty(required = true)
            @JsonPropertyDescription("UUID of the first document")
            UUID docIdA,

            @JsonProperty(required = true)
            @JsonPropertyDescription("UUID of the second document")
            UUID docIdB,

            @JsonProperty(required = true)
            @JsonPropertyDescription("The aspect to compare (e.g., 'revenue', 'risk factors', 'guidance')")
            String aspect
    ) {}

    public record Response(List<String> documentAExcerpts, List<String> documentBExcerpts, String aspect) {}
}
