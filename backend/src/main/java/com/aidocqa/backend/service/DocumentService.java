package com.aidocqa.backend.service;

import com.aidocqa.backend.dto.DocumentResponse;
import com.aidocqa.backend.entity.Document;
import com.aidocqa.backend.entity.SharedLink;
import com.aidocqa.backend.entity.User;
import com.aidocqa.backend.exception.BadRequestException;
import com.aidocqa.backend.exception.ResourceNotFoundException;
import com.aidocqa.backend.repository.DocumentRepository;
import com.aidocqa.backend.repository.SharedLinkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final SharedLinkRepository sharedLinkRepository;
    private final StorageService storageService;
    private final PdfProcessingService pdfProcessingService;

    @Transactional
    public DocumentResponse uploadDocument(MultipartFile file, User user) {
        if (!file.getContentType().equals("application/pdf")) {
            throw new BadRequestException("Only PDF files are supported");
        }

        String s3Key = storageService.uploadFile(file);

        Document document = Document.builder()
                .user(user)
                .title(file.getOriginalFilename().replace(".pdf", ""))
                .originalFilename(file.getOriginalFilename())
                .s3Key(s3Key)
                .fileSize(file.getSize())
                .build();

        document = documentRepository.save(document);
        pdfProcessingService.processDocument(document.getId());

        return toResponse(document);
    }

    public List<DocumentResponse> getUserDocuments(User user) {
        return documentRepository.findByUserOrderByCreatedAtDesc(user)
                .stream().map(this::toResponse).toList();
    }

    public DocumentResponse getDocument(Long id, User user) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!doc.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Access denied");
        }
        return toResponse(doc);
    }

    @Transactional
    public void deleteDocument(Long id, User user) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!doc.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Access denied");
        }
        storageService.deleteFile(doc.getS3Key());
        documentRepository.delete(doc);
    }

    @Transactional
    public String createShareLink(Long documentId, User user) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!doc.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Access denied");
        }
        SharedLink link = SharedLink.builder().document(doc).build();
        sharedLinkRepository.save(link);
        return link.getToken();
    }

    public Document getDocumentByShareToken(String token) {
        SharedLink link = sharedLinkRepository.findByTokenAndIsActiveTrue(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid or expired share link"));
        return link.getDocument();
    }

    private DocumentResponse toResponse(Document doc) {
        return DocumentResponse.builder()
                .id(doc.getId())
                .title(doc.getTitle())
                .originalFilename(doc.getOriginalFilename())
                .fileSize(doc.getFileSize())
                .pageCount(doc.getPageCount())
                .status(doc.getStatus().name())
                .createdAt(doc.getCreatedAt())
                .processedAt(doc.getProcessedAt())
                .build();
    }
}
