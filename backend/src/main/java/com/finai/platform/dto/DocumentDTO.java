package com.finai.platform.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DocumentDTO {
    private UUID id;
    private String filename;
    private String originalFilename;
    private String contentType;
    private String ticker;
    private Long fileSize;
    private Instant uploadedAt;
    private String ingestionStatus;
    private Integer chunksCreated;
}
