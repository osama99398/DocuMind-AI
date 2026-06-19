# 03. Data Model

## Core Persistence Model

```mermaid
erDiagram
    USERS {
        uuid id PK
        string username
        string email
        string password_hash
        string role
        boolean enabled
    }

    DOCUMENTS {
        uuid id PK
        string title
        string filename
        string content_type
        string category
        string status
        string uploaded_by
        string storage_path
        string checksum_sha256
        long file_size_bytes
        int extracted_text_length
        int chunk_count
        string failure_reason
        datetime created_at
        datetime updated_at
    }

    DOCUMENT_CHUNKS {
        long id PK
        uuid document_id FK
        int chunk_index
        string content
        int character_count
        string embedding_model
        string embedding_vector
    }

    CHAT_SESSIONS {
        uuid id PK
        uuid user_id
        string username
        string title
        int turn_count
        string last_question
        datetime created_at
        datetime updated_at
    }

    CHAT_TURNS {
        uuid id PK
        uuid session_id FK
        string question
        string answer
        boolean grounded
        string answer_provider
        string answer_model
        int retrieved_chunk_count
        string prompt_snapshot
        datetime created_at
    }

    CHAT_TURN_CITATIONS {
        long id PK
        uuid turn_id FK
        int citation_rank
        long chunk_id
        uuid document_id
        string document_title
        string category
        int chunk_index
        double similarity_score
        string excerpt
    }

    AUDIT_EVENTS {
        uuid id PK
        string event_type
        uuid actor_user_id
        string actor_username
        string resource_type
        string resource_id
        string details
        string trace_id
        datetime created_at
    }

    DOCUMENTS ||--o{ DOCUMENT_CHUNKS : contains
    CHAT_SESSIONS ||--o{ CHAT_TURNS : contains
    CHAT_TURNS ||--o{ CHAT_TURN_CITATIONS : cites
```

## Logical Data Ownership

```mermaid
flowchart TD
    USERS[Users]
    DOCUMENTS[Documents]
    CHUNKS[Document Chunks]
    SESSIONS[Chat Sessions]
    TURNS[Chat Turns]
    CITES[Chat Citations]
    AUDIT[Audit Events]

    USERS --> SESSIONS
    DOCUMENTS --> CHUNKS
    SESSIONS --> TURNS
    TURNS --> CITES
    DOCUMENTS --> CITES
    USERS --> AUDIT
    DOCUMENTS --> AUDIT
    SESSIONS --> AUDIT
```

