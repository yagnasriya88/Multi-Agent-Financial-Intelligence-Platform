package com.finai.platform.controller;

import com.finai.platform.dto.AgentTraceDTO;
import com.finai.platform.entity.AgentTrace;
import com.finai.platform.repository.AgentTraceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/agents")
@RequiredArgsConstructor
public class AgentTraceController {

    private final AgentTraceRepository traceRepository;

    @GetMapping("/trace/{queryId}")
    public ResponseEntity<List<AgentTraceDTO>> getTrace(@PathVariable UUID queryId) {
        List<AgentTrace> traces = traceRepository.findByQueryIdOrderByStepOrderAsc(queryId);
        List<AgentTraceDTO> dtos = traces.stream()
                .map(this::toDTO)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    private AgentTraceDTO toDTO(AgentTrace trace) {
        return AgentTraceDTO.builder()
                .id(trace.getId())
                .queryId(trace.getQueryId())
                .traceId(trace.getTraceId())
                .agentName(trace.getAgentName())
                .stepOrder(trace.getStepOrder())
                .action(trace.getAction())
                .toolName(trace.getToolName())
                .toolInput(trace.getToolInput())
                .toolOutput(trace.getToolOutput())
                .latencyMs(trace.getLatencyMs())
                .tokenCount(trace.getTokenCount())
                .createdAt(trace.getCreatedAt())
                .build();
    }
}
