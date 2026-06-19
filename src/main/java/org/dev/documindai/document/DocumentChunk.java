package org.dev.documindai.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "document_chunks")
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private KnowledgeDocument document;

    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    @Column(nullable = false, length = 20000)
    private String content;

    @Column(name = "character_count", nullable = false)
    private int characterCount;

    @Column(name = "embedding_model", length = 100)
    private String embeddingModel;

    @Column(name = "embedding_vector", length = 16000)
    private String embeddingVector;

    @jakarta.persistence.Transient
    private Double similarityScore;

    protected DocumentChunk() {
    }

    public DocumentChunk(KnowledgeDocument document, int chunkIndex, String content) {
        this.document = document;
        this.chunkIndex = chunkIndex;
        this.content = content;
        this.characterCount = content.length();
    }

    public Long getId() {
        return id;
    }

    public KnowledgeDocument getDocument() {
        return document;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public String getContent() {
        return content;
    }

    public int getCharacterCount() {
        return characterCount;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public String getEmbeddingVector() {
        return embeddingVector;
    }

    public Double getSimilarityScore() {
        return similarityScore;
    }

    public void setEmbedding(String embeddingModel, String embeddingVector) {
        this.embeddingModel = embeddingModel;
        this.embeddingVector = embeddingVector;
    }

    public void setSimilarityScore(Double similarityScore) {
        this.similarityScore = similarityScore;
    }
}

