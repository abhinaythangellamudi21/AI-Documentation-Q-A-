package com.aidocqa.backend.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder
public class ChatMessageResponse {
    private Long id;
    private String role;
    private String content;
    private List<SourceReference> sources;
    private LocalDateTime createdAt;

    @Data @Builder
    public static class SourceReference {
        private Long chunkId;
        private Integer pageNumber;
        private String excerpt;
    }
}
