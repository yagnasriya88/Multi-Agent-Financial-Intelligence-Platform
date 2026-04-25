package com.finai.platform.service;

import com.finai.platform.agent.OrchestratorAgent;
import com.finai.platform.dto.ChatRequest;
import com.finai.platform.dto.ChatResponse;
import com.finai.platform.entity.ChatMessage;
import com.finai.platform.entity.ChatSession;
import com.finai.platform.repository.ChatMessageRepository;
import com.finai.platform.repository.ChatSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final OrchestratorAgent orchestratorAgent;

    @Transactional
    public ChatSession getOrCreateSession(UUID sessionId, UUID userId) {
        if (sessionId != null) {
            return sessionRepository.findById(sessionId)
                    .orElseGet(() -> createSession(userId));
        }
        return createSession(userId);
    }

    private ChatSession createSession(UUID userId) {
        ChatSession session = ChatSession.builder()
                .userId(userId)
                .title("New Conversation")
                .build();
        return sessionRepository.save(session);
    }

    public Flux<String> streamChat(ChatRequest request, UUID userId) {
        UUID traceId = UUID.randomUUID();
        MDC.put("traceId", traceId.toString());

        ChatSession session = getOrCreateSession(request.getSessionId(), userId);

        // Save user message
        ChatMessage userMessage = ChatMessage.builder()
                .sessionId(session.getId())
                .role("user")
                .content(request.getQuery())
                .traceId(traceId)
                .build();
        messageRepository.save(userMessage);

        // Update session title from first message
        if ("New Conversation".equals(session.getTitle())) {
            String title = request.getQuery().length() > 50
                    ? request.getQuery().substring(0, 50) + "..."
                    : request.getQuery();
            session.setTitle(title);
            sessionRepository.save(session);
        }

        log.info("[Chat] Processing query: traceId={}, sessionId={}", traceId, session.getId());

        // Get conversation history
        List<ChatMessage> history = messageRepository
                .findBySessionIdOrderByCreatedAtAsc(session.getId());

        // Stream response from orchestrator agent
        StringBuilder fullResponse = new StringBuilder();
        UUID sessionId = session.getId();

        return orchestratorAgent.processQuery(request.getQuery(), history, traceId)
                .doOnNext(fullResponse::append)
                .doOnComplete(() -> {
                    // Save assistant message
                    ChatMessage assistantMessage = ChatMessage.builder()
                            .sessionId(sessionId)
                            .role("assistant")
                            .content(fullResponse.toString())
                            .traceId(traceId)
                            .build();
                    messageRepository.save(assistantMessage);
                    log.info("[Chat] Completed: traceId={}", traceId);
                })
                .doOnError(e -> log.error("[Chat] Error: traceId={}, error={}", traceId, e.getMessage()));
    }

    public Map<String, Object> getSessionHistory(UUID sessionId) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found: " + sessionId));
        List<ChatMessage> messages = messageRepository
                .findBySessionIdOrderByCreatedAtAsc(sessionId);

        Map<String, Object> result = new HashMap<>();
        result.put("session", session);
        result.put("messages", messages);
        return result;
    }

    @Transactional
    public void deleteSession(UUID sessionId) {
        messageRepository.deleteBySessionId(sessionId);
        sessionRepository.deleteById(sessionId);
    }
}
