package com.aidocqa.backend.controller;

import com.aidocqa.backend.dto.ChatMessageResponse;
import com.aidocqa.backend.dto.ChatRequest;
import com.aidocqa.backend.entity.User;
import com.aidocqa.backend.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

@RestController
@RequestMapping("/api/documents/{documentId}/chat")
@RequiredArgsConstructor
@Tag(name = "Chat")
@SecurityRequirement(name = "bearerAuth")
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    @Operation(summary = "Ask a question about a document (standard response)")
    public ResponseEntity<ChatMessageResponse> chat(
            @PathVariable Long documentId,
            @Valid @RequestBody ChatRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(chatService.chat(documentId, request, user));
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Ask a question with streaming SSE response")
    public Flux<String> chatStream(
            @PathVariable Long documentId,
            @Valid @RequestBody ChatRequest request,
            @AuthenticationPrincipal User user) {
        return chatService.chatStream(documentId, request, user);
    }

    @GetMapping("/sessions/{sessionId}/messages")
    @Operation(summary = "Get all messages in a chat session")
    public ResponseEntity<List<ChatMessageResponse>> getMessages(
            @PathVariable Long documentId,
            @PathVariable Long sessionId,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(chatService.getSessionMessages(sessionId, user));
    }
}
