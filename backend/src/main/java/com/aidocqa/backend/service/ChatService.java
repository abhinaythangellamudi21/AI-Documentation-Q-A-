package com.aidocqa.backend.service;

import com.aidocqa.backend.dto.ChatMessageResponse;
import com.aidocqa.backend.dto.ChatRequest;
import com.aidocqa.backend.entity.*;
import com.aidocqa.backend.exception.BadRequestException;
import com.aidocqa.backend.exception.ResourceNotFoundException;
import com.aidocqa.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final DocumentRepository documentRepository;
    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final RagService ragService;

    @Transactional
    public ChatMessageResponse chat(Long documentId, ChatRequest request, User user) {
        Document document = getDocumentForUser(documentId, user);
        ChatSession session = getOrCreateSession(request.getSessionId(), document, user);

        saveMessage(session, ChatMessage.Role.USER, request.getQuestion(), null);

        RagService.RagResult result = ragService.answer(documentId, request.getQuestion());

        String sourceChunkIds = result.sourceChunks().stream()
                .map(c -> String.valueOf(c.getId()))
                .reduce((a, b) -> a + "," + b).orElse("");

        ChatMessage assistantMsg = saveMessage(session, ChatMessage.Role.ASSISTANT,
                result.answer(), sourceChunkIds);

        return toChatMessageResponse(assistantMsg, result.sourceChunks());
    }

    public Flux<String> chatStream(Long documentId, ChatRequest request, User user) {
        Document document = getDocumentForUser(documentId, user);
        ChatSession session = getOrCreateSession(request.getSessionId(), document, user);
        saveMessage(session, ChatMessage.Role.USER, request.getQuestion(), null);
        return ragService.answerStream(documentId, request.getQuestion());
    }

    public List<ChatMessageResponse> getSessionMessages(Long sessionId, User user) {
        return messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId)
                .stream().map(m -> toChatMessageResponse(m, List.of())).toList();
    }

    private Document getDocumentForUser(Long documentId, User user) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!doc.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Access denied");
        }
        if (doc.getStatus() != Document.ProcessingStatus.READY) {
            throw new BadRequestException("Document is still being processed");
        }
        return doc;
    }

    private ChatSession getOrCreateSession(Long sessionId, Document document, User user) {
        if (sessionId != null) {
            return sessionRepository.findById(sessionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        }
        ChatSession session = ChatSession.builder()
                .document(document)
                .user(user)
                .title("Chat on " + document.getTitle())
                .build();
        return sessionRepository.save(session);
    }

    private ChatMessage saveMessage(ChatSession session, ChatMessage.Role role, String content, String sourceChunkIds) {
        ChatMessage msg = ChatMessage.builder()
                .session(session)
                .role(role)
                .content(content)
                .sourceChunkIds(sourceChunkIds)
                .build();
        return messageRepository.save(msg);
    }

    private ChatMessageResponse toChatMessageResponse(ChatMessage msg, List<DocumentChunk> chunks) {
        List<ChatMessageResponse.SourceReference> sources = chunks.stream()
                .map(c -> ChatMessageResponse.SourceReference.builder()
                        .chunkId(c.getId())
                        .pageNumber(c.getPageNumber())
                        .excerpt(c.getContent().substring(0, Math.min(150, c.getContent().length())) + "...")
                        .build())
                .toList();

        return ChatMessageResponse.builder()
                .id(msg.getId())
                .role(msg.getRole().name())
                .content(msg.getContent())
                .sources(sources)
                .createdAt(msg.getCreatedAt())
                .build();
    }
}
