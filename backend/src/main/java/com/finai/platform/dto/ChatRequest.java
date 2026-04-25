package com.finai.platform.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ChatRequest {

    @NotBlank(message = "Query is required")
    private String query;

    private UUID sessionId;
}
