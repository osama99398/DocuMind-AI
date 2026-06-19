package org.dev.documindai.chat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "chat_turns")
public class ChatTurn {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ChatSession session;

    @Column(nullable = false, length = 1000)
    private String question;

    @Column(nullable = false, length = 12000)
    private String answer;

    @Column(nullable = false)
    private boolean grounded;

    @Column(name = "answer_provider", nullable = false, length = 120)
    private String answerProvider;

    @Column(name = "answer_model", nullable = false, length = 120)
    private String answerModel;

    @Column(name = "retrieved_chunk_count", nullable = false)
    private int retrievedChunkCount;

    @Column(name = "prompt_snapshot", length = 20000)
    private String promptSnapshot;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected ChatTurn() {
    }

    public ChatTurn(
            ChatSession session,
            String question,
            String answer,
            boolean grounded,
            String answerProvider,
            String answerModel,
            int retrievedChunkCount,
            String promptSnapshot
    ) {
        this.id = UUID.randomUUID();
        this.session = session;
        this.question = question;
        this.answer = answer;
        this.grounded = grounded;
        this.answerProvider = answerProvider;
        this.answerModel = answerModel;
        this.retrievedChunkCount = retrievedChunkCount;
        this.promptSnapshot = promptSnapshot;
    }

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() {
        return id;
    }

    public ChatSession getSession() {
        return session;
    }

    public String getQuestion() {
        return question;
    }

    public String getAnswer() {
        return answer;
    }

    public boolean isGrounded() {
        return grounded;
    }

    public String getAnswerProvider() {
        return answerProvider;
    }

    public String getAnswerModel() {
        return answerModel;
    }

    public int getRetrievedChunkCount() {
        return retrievedChunkCount;
    }

    public String getPromptSnapshot() {
        return promptSnapshot;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}

