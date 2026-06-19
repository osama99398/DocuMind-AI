package org.dev.documindai.chat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.dev.documindai.document.DocumentCategory;

import java.util.UUID;

@Entity
@Table(name = "chat_turn_citations")
public class ChatTurnCitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "turn_id", nullable = false)
    private ChatTurn turn;

    @Column(name = "citation_rank", nullable = false)
    private int citationRank;

    @Column(name = "chunk_id")
    private Long chunkId;

    @Column(name = "document_id")
    private UUID documentId;

    @Column(name = "document_title", nullable = false, length = 255)
    private String documentTitle;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private DocumentCategory category;

    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    @Column(name = "similarity_score", nullable = false)
    private double similarityScore;

    @Column(nullable = false, length = 4000)
    private String excerpt;

    protected ChatTurnCitation() {
    }

    public ChatTurnCitation(
            ChatTurn turn,
            int citationRank,
            Long chunkId,
            UUID documentId,
            String documentTitle,
            DocumentCategory category,
            int chunkIndex,
            double similarityScore,
            String excerpt
    ) {
        this.turn = turn;
        this.citationRank = citationRank;
        this.chunkId = chunkId;
        this.documentId = documentId;
        this.documentTitle = documentTitle;
        this.category = category;
        this.chunkIndex = chunkIndex;
        this.similarityScore = similarityScore;
        this.excerpt = excerpt;
    }

    public Long getId() {
        return id;
    }

    public ChatTurn getTurn() {
        return turn;
    }

    public int getCitationRank() {
        return citationRank;
    }

    public Long getChunkId() {
        return chunkId;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public String getDocumentTitle() {
        return documentTitle;
    }

    public DocumentCategory getCategory() {
        return category;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public double getSimilarityScore() {
        return similarityScore;
    }

    public String getExcerpt() {
        return excerpt;
    }
}

