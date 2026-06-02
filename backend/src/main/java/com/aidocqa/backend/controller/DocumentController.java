package com.aidocqa.backend.controller;

import com.aidocqa.backend.dto.DocumentResponse;
import com.aidocqa.backend.entity.User;
import com.aidocqa.backend.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Tag(name = "Documents")
@SecurityRequirement(name = "bearerAuth")
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(consumes = "multipart/form-data")
    @Operation(summary = "Upload a PDF document")
    public ResponseEntity<DocumentResponse> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.uploadDocument(file, user));
    }

    @GetMapping
    @Operation(summary = "Get all documents for current user")
    public ResponseEntity<List<DocumentResponse>> getAll(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getUserDocuments(user));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a document by ID")
    public ResponseEntity<DocumentResponse> getById(@PathVariable Long id,
                                                     @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getDocument(id, user));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a document")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal User user) {
        documentService.deleteDocument(id, user);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/share")
    @Operation(summary = "Generate a shareable link for a document")
    public ResponseEntity<Map<String, String>> share(@PathVariable Long id,
                                                      @AuthenticationPrincipal User user) {
        String token = documentService.createShareLink(id, user);
        return ResponseEntity.ok(Map.of("token", token, "url", "/shared/" + token));
    }
}
