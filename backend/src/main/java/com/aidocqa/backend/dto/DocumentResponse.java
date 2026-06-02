package com.aidocqa.backend.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data @Builder
public class DocumentResponse {
    private Long id;
    private String title;
    private String originalFilename;
    private Long fileSize;
    private Integer pageCount;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;
}
