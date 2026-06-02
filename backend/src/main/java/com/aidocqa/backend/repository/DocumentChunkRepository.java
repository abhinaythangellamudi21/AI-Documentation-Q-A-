package com.aidocqa.backend.repository;

import com.aidocqa.backend.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    List<DocumentChunk> findByDocumentIdOrderByChunkIndex(Long documentId);

    void deleteByDocumentId(Long documentId);

    // pgvector cosine similarity search — finds top K chunks closest to query embedding
    @Query(value = """
        SELECT dc.* FROM document_chunks dc
        WHERE dc.document_id = :documentId
        ORDER BY dc.embedding <=> CAST(:queryEmbedding AS vector)
        LIMIT :topK
        """, nativeQuery = true)
    List<DocumentChunk> findTopKSimilarChunks(
            @Param("documentId") Long documentId,
            @Param("queryEmbedding") String queryEmbedding,
            @Param("topK") int topK
    );
}
