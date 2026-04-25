package com.finai.platform.agent.tools;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
@Slf4j
public class FetchNewsTool implements Function<FetchNewsTool.Request, FetchNewsTool.Response> {

    private final WebClient.Builder webClientBuilder;

    @Override
    public Response apply(Request request) {
        log.info("[FetchNews] ticker={}, days={}", request.ticker, request.days);

        try {
            // Using a public API for financial news
            // In production, replace with NewsAPI or Alpha Vantage
            WebClient client = webClientBuilder.build();

            // Simulated news fetch — in production, call actual API
            List<NewsItem> news = new ArrayList<>();
            news.add(new NewsItem(
                    "Market Update: " + request.ticker + " shows mixed signals",
                    "Financial markets showed mixed signals today for " + request.ticker +
                            ". Analysts are watching key support levels.",
                    "2024-01-15T10:30:00Z",
                    "MarketWatch"
            ));
            news.add(new NewsItem(
                    request.ticker + " Q4 Earnings Preview",
                    "Wall Street expects strong Q4 results for " + request.ticker +
                            " driven by growth in core business segments.",
                    "2024-01-14T08:00:00Z",
                    "Bloomberg"
            ));

            return new Response(news, null);
        } catch (Exception e) {
            log.error("[FetchNews] Error: {}", e.getMessage());
            return new Response(List.of(), e.getMessage());
        }
    }

    public record Request(
            @JsonProperty(required = true)
            @JsonPropertyDescription("Stock ticker symbol (e.g., AAPL, MSFT)")
            String ticker,

            @JsonPropertyDescription("Number of days to look back (default 7)")
            Integer days
    ) {}

    public record Response(List<NewsItem> articles, String error) {}

    public record NewsItem(String title, String summary, String publishedAt, String source) {}
}
