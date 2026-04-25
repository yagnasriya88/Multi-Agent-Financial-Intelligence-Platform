package com.finai.platform.dto;

import lombok.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ChatResponse {
    private UUID sessionId;
    private UUID traceId;
    private String content;
    private List<Citation> citations;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Citation {
        private UUID documentId;
        private String filename;
        private Integer pageNumber;
        private String section;
        private String snippet;
    }
}
