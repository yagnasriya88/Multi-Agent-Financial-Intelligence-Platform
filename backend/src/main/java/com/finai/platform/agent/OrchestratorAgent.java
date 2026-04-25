package com.finai.platform.agent;

import com.finai.platform.entity.AgentTrace;
import com.finai.platform.entity.ChatMessage;
import com.finai.platform.repository.AgentTraceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import reactor.core.scheduler.Schedulers;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrchestratorAgent {

    private final ChatModel chatModel;
    private final DocumentAgent documentAgent;
    private final MarketNewsAgent marketNewsAgent;
    private final AgentTraceRepository traceRepository;

    private static final String ORCHESTRATOR_PLAN_PROMPT = """
            You are an Orchestrator Agent for a financial intelligence platform.
            Your job is to decompose user queries into sub-tasks and decide which 
            specialist agents to invoke.
            
            Available agents:
            1. DOCUMENT_AGENT - Searches uploaded financial documents (10-K filings, 
               annual reports, earnings transcripts). Use for questions about specific 
               document content.
            2. MARKET_NEWS_AGENT - Fetches real-time news, price data, and sentiment 
               for stock tickers. Use for questions about current market conditions.
            
            Given the user query, respond with a plan in this EXACT format:
            PLAN:
            - STEP 1: [DOCUMENT_AGENT or MARKET_NEWS_AGENT]: [sub-query to send]
            - STEP 2: [DOCUMENT_AGENT or MARKET_NEWS_AGENT]: [sub-query to send]
            ... (add more steps as needed)
            
            Rules:
            - Use DOCUMENT_AGENT for any question about uploaded documents
            - Use MARKET_NEWS_AGENT for live market data, news, or price questions
            - For questions that need both document context AND live data, use both agents
            - Maximum 4 steps
            - Keep sub-queries specific and actionable
            """;

    private static final String SYNTHESIS_PROMPT = """
            You are a financial intelligence assistant. Synthesize the following 
            information from specialist agents into a clear, comprehensive answer.
            
            IMPORTANT:
            - Include specific citations: [Source: filename, Page X]
            - Reference specific data points and numbers
            - Note any conflicts between document data and market news
            - Be concise but thorough
            - If information is uncertain, say so
            
            User question: %s
            
            Agent Results:
            %s
            
            Provide a well-structured answer with citations.
            """;

    public Flux<String> processQuery(String query, List<ChatMessage> history, UUID traceId) {
        UUID queryId = UUID.randomUUID();
        AtomicInteger stepCounter = new AtomicInteger(0);

        log.info("[Orchestrator] Starting query processing: traceId={}, queryId={}", traceId, queryId);

        Sinks.Many<String> sink = Sinks.many().unicast().onBackpressureBuffer();

        // Process asynchronously
        Flux.defer(() -> {
            try {
                // Step 1: Create execution plan
                saveTrace(queryId, traceId, "plan", "Decomposing query into sub-tasks",
                        null, query, null, stepCounter.getAndIncrement());

                String plan = createPlan(query);

                saveTrace(queryId, traceId, "plan_result", "Plan created",
                        null, null, plan, stepCounter.getAndIncrement());

                log.info("[Orchestrator] Plan: {}", plan);

                // Step 2: Execute plan steps
                StringBuilder agentResults = new StringBuilder();

                String[] lines = plan.split("\n");
                for (String line : lines) {
                    line = line.trim();
                    if (!line.startsWith("- STEP") && !line.startsWith("STEP")) continue;

                    if (line.contains("DOCUMENT_AGENT")) {
                        String subQuery = extractSubQuery(line);
                        saveTrace(queryId, traceId, "dispatch", "Dispatching to DocumentAgent",
                                "DocumentAgent", subQuery, null, stepCounter.getAndIncrement());

                        sink.tryEmitNext("[Searching documents...]\n");

                        String result = documentAgent.processQuery(subQuery, traceId, queryId);
                        agentResults.append("\n--- Document Agent Result ---\n").append(result).append("\n");

                        saveTrace(queryId, traceId, "agent_result", "DocumentAgent response received",
                                "DocumentAgent", null, truncate(result, 500), stepCounter.getAndIncrement());
                    }

                    if (line.contains("MARKET_NEWS_AGENT")) {
                        String subQuery = extractSubQuery(line);
                        saveTrace(queryId, traceId, "dispatch", "Dispatching to MarketNewsAgent",
                                "MarketNewsAgent", subQuery, null, stepCounter.getAndIncrement());

                        sink.tryEmitNext("[Fetching market data...]\n");

                        String result = marketNewsAgent.processQuery(subQuery, traceId, queryId);
                        agentResults.append("\n--- Market News Agent Result ---\n").append(result).append("\n");

                        saveTrace(queryId, traceId, "agent_result", "MarketNewsAgent response received",
                                "MarketNewsAgent", null, truncate(result, 500), stepCounter.getAndIncrement());
                    }
                }

                // Step 3: Synthesize final answer
                saveTrace(queryId, traceId, "synthesis", "Synthesizing final answer",
                        null, null, null, stepCounter.getAndIncrement());

                String synthesisPrompt = SYNTHESIS_PROMPT.formatted(query, agentResults.toString());

                // Stream the synthesis
                ChatClient.create(chatModel)
                        .prompt()
                        .user(synthesisPrompt)
                        .stream()
                        .content()
                        .doOnNext(token -> sink.tryEmitNext(token))
                        .doOnComplete(() -> {
                            saveTrace(queryId, traceId, "complete", "Query fully processed",
                                    null, null, null, stepCounter.getAndIncrement());
                            sink.tryEmitComplete();
                        })
                        .doOnError(e -> sink.tryEmitError(e))
                        .subscribe();

            } catch (Exception e) {
                log.error("[Orchestrator] Error: {}", e.getMessage(), e);
                saveTrace(queryId, traceId, "error", e.getMessage(),
                        null, null, null, stepCounter.getAndIncrement());
                sink.tryEmitNext("I encountered an error processing your query: " + e.getMessage());
                sink.tryEmitComplete();
            }

            return Flux.empty();
        }).subscribeOn(Schedulers.boundedElastic()).subscribe();

        return sink.asFlux();
    }

    private String createPlan(String query) {
        return ChatClient.create(chatModel)
                .prompt()
                .system(ORCHESTRATOR_PLAN_PROMPT)
                .user(query)
                .call()
                .content();
    }

    private String extractSubQuery(String line) {
        int colonIndex = line.lastIndexOf(":");
        if (colonIndex > 0 && colonIndex < line.length() - 1) {
            return line.substring(colonIndex + 1).trim();
        }
        return line;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return null;
        return text.length() > maxLen ? text.substring(0, maxLen) + "..." : text;
    }

    private void saveTrace(UUID queryId, UUID traceId, String action, String description,
                           String toolName, String toolInput, String toolOutput, int step) {
        AgentTrace trace = AgentTrace.builder()
                .queryId(queryId)
                .traceId(traceId)
                .agentName("OrchestratorAgent")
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
