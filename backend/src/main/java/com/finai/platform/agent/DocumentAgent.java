package com.finai.platform.agent;

import com.finai.platform.agent.tools.DocumentCompareTool;
import com.finai.platform.agent.tools.DocumentMetadataTool;
import com.finai.platform.agent.tools.SemanticSearchTool;
import com.finai.platform.entity.AgentTrace;
import com.finai.platform.repository.AgentTraceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.function.FunctionCallback;
import org.springframework.ai.model.function.FunctionCallbackWrapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
@Slf4j
public class DocumentAgent {

    private final ChatModel chatModel;
    private final SemanticSearchTool semanticSearchTool;
    private final DocumentMetadataTool documentMetadataTool;
    private final DocumentCompareTool documentCompareTool;
    private final AgentTraceRepository traceRepository;

    private static final String SYSTEM_PROMPT = """
            You are a Document Analysis Agent specializing in financial documents.
            You have access to the following tools:
            - semantic_search: Search through uploaded documents using semantic similarity
            - get_document_metadata: Get metadata about a specific document
            - compare_documents: Compare two documents on a specific aspect
            
            When answering questions:
            1. Use semantic_search to find relevant document chunks
            2. Always cite your sources with document name, page number, and section
            3. If comparing documents, use the compare_documents tool
            4. Be precise and reference specific data points from the documents
            
            Format citations as [Source: filename, Page X, Section Y].
            """;

    public String processQuery(String query, UUID traceId, UUID queryId) {
        long startTime = System.currentTimeMillis();
        AtomicInteger stepCounter = new AtomicInteger(0);

        log.info("[DocumentAgent] Processing query: traceId={}", traceId);

        // Log the start
        saveTrace(queryId, traceId, "plan", "Analyzing query for document search",
                null, query, null, stepCounter.getAndIncrement());

        try {
            List<FunctionCallback> callbacks = List.of(
                    FunctionCallbackWrapper.builder(semanticSearchTool)
                            .withName("semantic_search")
                            .withDescription("Search documents semantically by query. Returns relevant chunks with source info.")
                            .withInputType(SemanticSearchTool.Request.class)
                            .build(),
                    FunctionCallbackWrapper.builder(documentMetadataTool)
                            .withName("get_document_metadata")
                            .withDescription("Get metadata for a document by its ID")
                            .withInputType(DocumentMetadataTool.Request.class)
                            .build(),
                    FunctionCallbackWrapper.builder(documentCompareTool)
                            .withName("compare_documents")
                            .withDescription("Compare two documents on a specific aspect")
                            .withInputType(DocumentCompareTool.Request.class)
                            .build()
            );

            String result = ChatClient.create(chatModel)
                    .prompt()
                    .system(SYSTEM_PROMPT)
                    .user(query)
                    .functions(callbacks.toArray(new FunctionCallback[0]))
                    .call()
                    .content();

            long latency = System.currentTimeMillis() - startTime;
            saveTrace(queryId, traceId, "result", "Document search complete",
                    null, null, result, stepCounter.getAndIncrement());

            log.info("[DocumentAgent] Completed in {}ms: traceId={}", latency, traceId);
            return result;

        } catch (Exception e) {
            log.error("[DocumentAgent] Error: {}", e.getMessage(), e);
            saveTrace(queryId, traceId, "error", e.getMessage(),
                    null, null, null, stepCounter.getAndIncrement());
            return "I encountered an error searching documents: " + e.getMessage();
        }
    }

    private void saveTrace(UUID queryId, UUID traceId, String action, String description,
                           String toolName, String toolInput, String toolOutput, int step) {
        AgentTrace trace = AgentTrace.builder()
                .queryId(queryId)
                .traceId(traceId)
                .agentName("DocumentAgent")
                .stepOrder(step)
                .action(action + ": " + description)
                .toolName(toolName)
                .toolInput(toolInput)
                .toolOutput(toolOutput)
                .latencyMs(0L)
                .build();
        traceRepository.save(trace);
    }
}
