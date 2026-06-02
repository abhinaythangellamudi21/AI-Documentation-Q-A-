package com.aidocqa.backend.service;

import com.aidocqa.backend.entity.Document;
import com.aidocqa.backend.entity.DocumentChunk;
import com.aidocqa.backend.repository.DocumentChunkRepository;
import com.aidocqa.backend.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PdfProcessingService {

    private static final int CHUNK_SIZE = 500;
    private static final int CHUNK_OVERLAP = 50;

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingService embeddingService;
    private final StorageService storageService;

    @Async
    @Transactional
    public void processDocument(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        document.setStatus(Document.ProcessingStatus.PROCESSING);
        documentRepository.save(document);

        try {
            InputStream fileStream = storageService.downloadFile(document.getS3Key());
            String fullText = extractTextFromPdf(fileStream, document);
            List<String> chunks = splitIntoChunks(fullText);

            log.info("Document {} split into {} chunks", documentId, chunks.size());

            for (int i = 0; i < chunks.size(); i++) {
                String chunkText = chunks.get(i);
                List<Double> embedding = embeddingService.generateEmbedding(chunkText);

                DocumentChunk chunk = DocumentChunk.builder()
                        .document(document)
                        .content(chunkText)
                        .chunkIndex(i)
                        .pageNumber(estimatePageNumber(i, chunks.size(), document.getPageCount()))
                        .embedding(embeddingToVector(embedding))
                        .build();

                chunkRepository.save(chunk);
            }

            document.setStatus(Document.ProcessingStatus.READY);
            document.setProcessedAt(LocalDateTime.now());

        } catch (Exception e) {
            log.error("Failed to process document {}: {}", documentId, e.getMessage(), e);
            document.setStatus(Document.ProcessingStatus.FAILED);
            document.setErrorMessage(e.getMessage());
        }

        documentRepository.save(document);
    }

    private String extractTextFromPdf(InputStream stream, Document document) throws Exception {
        byte[] bytes = stream.readAllBytes();
        try (PDDocument pdf = Loader.loadPDF(bytes)) {
            document.setPageCount(pdf.getNumberOfPages());
            documentRepository.save(document);
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(pdf);
        }
    }

    private List<String> splitIntoChunks(String text) {
        List<String> chunks = new ArrayList<>();
        String[] words = text.split("\\s+");
        int start = 0;
        while (start < words.length) {
            int end = Math.min(start + CHUNK_SIZE, words.length);
            chunks.add(String.join(" ", java.util.Arrays.copyOfRange(words, start, end)));
            start += CHUNK_SIZE - CHUNK_OVERLAP;
        }
        return chunks;
    }

    private String embeddingToVector(List<Double> embedding) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < embedding.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(embedding.get(i));
        }
        sb.append("]");
        return sb.toString();
    }

    private int estimatePageNumber(int chunkIndex, int totalChunks, Integer pageCount) {
        if (pageCount == null || pageCount == 0) return 1;
        return (int) Math.ceil(((double) chunkIndex / totalChunks) * pageCount);
    }
}
