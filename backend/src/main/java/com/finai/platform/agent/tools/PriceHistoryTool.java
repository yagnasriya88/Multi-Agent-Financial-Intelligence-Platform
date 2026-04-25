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
public class PriceHistoryTool implements Function<PriceHistoryTool.Request, PriceHistoryTool.Response> {

    private final WebClient.Builder webClientBuilder;

    @Override
    public Response apply(Request request) {
        log.info("[PriceHistory] ticker={}, period={}", request.ticker, request.period);

        try {
            // In production, call Yahoo Finance API or similar
            // Simulated price data for demo
            List<PricePoint> prices = new ArrayList<>();
            Random random = new Random(request.ticker.hashCode());
            double basePrice = 100 + random.nextDouble() * 200;

            int days = switch (request.period != null ? request.period : "1m") {
                case "1w" -> 7;
                case "1m" -> 30;
                case "3m" -> 90;
                case "1y" -> 365;
                default -> 30;
            };

            for (int i = days; i >= 0; i--) {
                double change = (random.nextDouble() - 0.5) * 5;
                basePrice += change;
                prices.add(new PricePoint(
                        "2024-01-" + String.format("%02d", (i % 28) + 1),
                        Math.round(basePrice * 100.0) / 100.0,
                        Math.round((basePrice + random.nextDouble() * 3) * 100.0) / 100.0,
                        Math.round((basePrice - random.nextDouble() * 3) * 100.0) / 100.0,
                        Math.round((basePrice + (random.nextDouble() - 0.5) * 2) * 100.0) / 100.0,
                        (long) (random.nextDouble() * 10_000_000)
                ));
            }

            return new Response(request.ticker, prices, null);
        } catch (Exception e) {
            log.error("[PriceHistory] Error: {}", e.getMessage());
            return new Response(request.ticker, List.of(), e.getMessage());
        }
    }

    public record Request(
            @JsonProperty(required = true)
            @JsonPropertyDescription("Stock ticker symbol")
            String ticker,

            @JsonPropertyDescription("Time period: 1w, 1m, 3m, 1y (default 1m)")
            String period
    ) {}

    public record Response(String ticker, List<PricePoint> prices, String error) {}

    public record PricePoint(String date, double open, double high, double low, double close, long volume) {}
}
