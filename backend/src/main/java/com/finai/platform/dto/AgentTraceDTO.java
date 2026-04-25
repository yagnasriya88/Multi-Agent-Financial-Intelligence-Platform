package com.finai.platform.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AgentTraceDTO {
    private UUID id;
    private UUID queryId;
    private UUID traceId;
    private String agentName;
    private Integer stepOrder;
    private String action;
    private String toolName;
    private String toolInput;
    private String toolOutput;
    private Long latencyMs;
    private Integer tokenCount;
    private Instant createdAt;
}
