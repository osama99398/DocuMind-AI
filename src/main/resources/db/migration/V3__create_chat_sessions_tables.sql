CREATE TABLE IF NOT EXISTS chat_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    username VARCHAR(100) NOT NULL,
    title VARCHAR(160) NOT NULL,
    turn_count INTEGER NOT NULL DEFAULT 0,
    last_question VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_chat_sessions_user_updated_at
    ON chat_sessions (user_id, updated_at DESC);

CREATE TABLE IF NOT EXISTS chat_turns (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL,
    question VARCHAR(1000) NOT NULL,
    answer VARCHAR(12000) NOT NULL,
    grounded BOOLEAN NOT NULL,
    answer_provider VARCHAR(120) NOT NULL,
    answer_model VARCHAR(120) NOT NULL,
    retrieved_chunk_count INTEGER NOT NULL,
    prompt_snapshot VARCHAR(20000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_chat_turns_session FOREIGN KEY (session_id) REFERENCES chat_sessions (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_chat_turns_session_created_at
    ON chat_turns (session_id, created_at ASC);

CREATE TABLE IF NOT EXISTS chat_turn_citations (
    id BIGSERIAL PRIMARY KEY,
    turn_id UUID NOT NULL,
    citation_rank INTEGER NOT NULL,
    chunk_id BIGINT,
    document_id UUID,
    document_title VARCHAR(255) NOT NULL,
    category VARCHAR(50),
    chunk_index INTEGER NOT NULL,
    similarity_score DOUBLE PRECISION NOT NULL,
    excerpt VARCHAR(4000) NOT NULL,
    CONSTRAINT fk_chat_turn_citations_turn FOREIGN KEY (turn_id) REFERENCES chat_turns (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_chat_turn_citations_turn_rank
    ON chat_turn_citations (turn_id, citation_rank ASC);

