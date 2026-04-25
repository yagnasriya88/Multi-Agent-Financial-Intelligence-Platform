package com.finai.platform.agent;

import com.finai.platform.agent.tools.FetchNewsTool;
import com.finai.platform.agent.tools.PriceHistoryTool;
import com.finai.platform.agent.tools.SentimentAnalysisTool;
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
public class MarketNewsAgent {

    private final ChatModel chatModel;
    private final FetchNewsTool fetchNewsTool;
    private final PriceHistoryTool priceHistoryTool;
    private final SentimentAnalysisTool sentimentAnalysisTool;
    private final AgentTraceRepository traceRepository;

    private static final String SYSTEM_PROMPT = """
            You are a Market News & Data Agent specializing in real-time financial data.
            You have access to the following tools:
            - fetch_news: Fetch recent news articles for a stock ticker
            - get_price_history: Get historical price data for a stock
            - detect_sentiment: Analyze the sentiment of financial text
            
            When answering questions:
            1. Fetch relevant news and price data for the mentioned ticker(s)
            2. Analyze sentiment of news articles when relevant
            3. Provide context about market trends and price movements
            4. Always mention the data source and timeframe
            
            Be data-driven and cite specific numbers, dates, and sources.
            """;

    public String processQuery(String query, UUID traceId, UUID queryId) {
        long startTime = System.currentTimeMillis();
        AtomicInteger stepCounter = new AtomicInteger(0);

        log.info("[MarketNewsAgent] Processing query: traceId={}", traceId);

        saveTrace(queryId, traceId, "plan", "Analyzing query for market data",
                null, query, null, stepCounter.getAndIncrement());

        try {
            List<FunctionCallback> callbacks = List.of(
                    FunctionCallbackWrapper.builder(fetchNewsTool)
                            .withName("fetch_news")
                            .withDescription("Fetch recent news articles for a stock ticker symbol")
                            .withInputType(FetchNewsTool.Request.class)
                            .build(),
                    FunctionCallbackWrapper.builder(priceHistoryTool)
                            .withName("get_price_history")
                            .withDescription("Get historical price data for a stock ticker")
                            .withInputType(PriceHistoryTool.Request.class)
                            .build(),
                    FunctionCallbackWrapper.builder(sentimentAnalysisTool)
                            .withName("detect_sentiment")
                            .withDescription("Analyze sentiment of financial text")
                            .withInputType(SentimentAnalysisTool.Request.class)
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
            saveTrace(queryId, traceId, "result", "Market data analysis complete",
                    null, null, result, stepCounter.getAndIncrement());

            log.info("[MarketNewsAgent] Completed in {}ms: traceId={}", latency, traceId);
            return result;

        } catch (Exception e) {
            log.error("[MarketNewsAgent] Error: {}", e.getMessage(), e);
            saveTrace(queryId, traceId, "error", e.getMessage(),
                    null, null, null, stepCounter.getAndIncrement());
            return "I encountered an error fetching market data: " + e.getMessage();
        }
    }

    private void saveTrace(UUID queryId, UUID traceId, String action, String description,
                           String toolName, String toolInput, String toolOutput, int step) {
        AgentTrace trace = AgentTrace.builder()
                .queryId(queryId)
                .traceId(traceId)
                .agentName("MarketNewsAgent")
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
