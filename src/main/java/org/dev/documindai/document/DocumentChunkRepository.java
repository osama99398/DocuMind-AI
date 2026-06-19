package org.dev.documindai.document;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    List<DocumentChunk> findAllByDocumentIdOrderByChunkIndexAsc(UUID documentId);

    Optional<DocumentChunk> findFirstByDocumentIdOrderByChunkIndexAsc(UUID documentId);

    @Query(value = """
            select
                dc.id as chunkId,
                d.id as documentId,
                d.title as documentTitle,
                d.category as category,
                dc.chunk_index as chunkIndex,
                dc.content as content,
                dc.character_count as characterCount,
                1 - (cast(concat('[', dc.embedding_vector, ']') as vector) <=> cast(concat('[', :queryVector, ']') as vector)) as similarityScore
            from document_chunks dc
            join documents d on d.id = dc.document_id
            where d.status = 'INDEXED'
              and d.indexed_embedding_model = :embeddingModel
              and d.indexed_embedding_dimensions = :embeddingDimensions
              and dc.embedding_model = :embeddingModel
              and dc.embedding_vector is not null
              and dc.embedding_vector <> ''
              and (:category is null or d.category = :category)
            order by cast(concat('[', dc.embedding_vector, ']') as vector) <=> cast(concat('[', :queryVector, ']') as vector)
            limit :candidateLimit
            """, nativeQuery = true)
    List<RankedDocumentChunkProjection> searchTopSimilar(
            @Param("queryVector") String queryVector,
            @Param("embeddingModel") String embeddingModel,
            @Param("embeddingDimensions") int embeddingDimensions,
            @Param("category") String category,
            @Param("candidateLimit") int candidateLimit
    );

    void deleteAllByDocumentId(UUID documentId);
}

