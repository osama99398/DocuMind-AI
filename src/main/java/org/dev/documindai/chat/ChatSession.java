package org.dev.documindai.chat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "chat_sessions")
public class ChatSession {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 100)
    private String username;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "turn_count", nullable = false)
    private int turnCount;

    @Column(name = "last_question", length = 1000)
    private String lastQuestion;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected ChatSession() {
    }

    public ChatSession(UUID userId, String username, String openingQuestion) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.username = username;
        this.title = createTitle(openingQuestion);
        this.lastQuestion = normalizeQuestion(openingQuestion);
        this.turnCount = 0;
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getTitle() {
        return title;
    }

    public int getTurnCount() {
        return turnCount;
    }

    public String getLastQuestion() {
        return lastQuestion;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void recordTurn(String question) {
        String normalized = normalizeQuestion(question);
        if (turnCount == 0) {
            this.title = createTitle(normalized);
        }
        this.lastQuestion = normalized;
        this.turnCount += 1;
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    private String normalizeQuestion(String question) {
        return question == null ? "" : question.trim().replaceAll("\\s+", " ");
    }

    private String createTitle(String question) {
        String normalized = normalizeQuestion(question);
        if (normalized.length() <= 80) {
            return normalized;
        }
        return normalized.substring(0, 77) + "...";
    }
}

