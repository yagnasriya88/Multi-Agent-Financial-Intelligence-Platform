package com.finai.platform.agent.tools;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

import java.util.function.Function;

@Component
@RequiredArgsConstructor
@Slf4j
public class SentimentAnalysisTool implements Function<SentimentAnalysisTool.Request, SentimentAnalysisTool.Response> {

    private final ChatModel chatModel;

    @Override
    public Response apply(Request request) {
        log.info("[SentimentAnalysis] Analyzing text of length {}", request.text.length());

        try {
            String prompt = """
                Analyze the sentiment of the following financial text.
                Respond with EXACTLY one of: POSITIVE, NEGATIVE, NEUTRAL
                Then on a new line, provide a confidence score from 0.0 to 1.0.
                Then on a new line, provide a one-sentence explanation.
                
                Text: %s
                """.formatted(request.text.length() > 1000 ? request.text.substring(0, 1000) : request.text);

            String result = ChatClient.create(chatModel)
                    .prompt()
                    .user(prompt)
                    .call()
                    .content();

            String[] lines = result.trim().split("\n");
            String sentiment = lines.length > 0 ? lines[0].trim() : "NEUTRAL";
            double confidence = lines.length > 1 ? parseConfidence(lines[1].trim()) : 0.5;
            String explanation = lines.length > 2 ? lines[2].trim() : "No explanation provided";

            return new Response(sentiment, confidence, explanation);
        } catch (Exception e) {
            log.error("[SentimentAnalysis] Error: {}", e.getMessage());
            return new Response("NEUTRAL", 0.0, "Error analyzing sentiment: " + e.getMessage());
        }
    }

    private double parseConfidence(String text) {
        try {
            return Double.parseDouble(text.replaceAll("[^0-9.]", ""));
        } catch (NumberFormatException e) {
            return 0.5;
        }
    }

    public record Request(
            @JsonProperty(required = true)
            @JsonPropertyDescription("The text to analyze for sentiment")
            String text
    ) {}

    public record Response(String sentiment, double confidence, String explanation) {}
}
