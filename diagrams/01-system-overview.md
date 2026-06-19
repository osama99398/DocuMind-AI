# 01. System Overview

## High-Level Architecture

```mermaid
flowchart TD
    U[End User / Admin / API Client] --> API[Spring Boot REST API]

    API --> SEC[Security Layer\nJWT + Roles]
    API --> WEB[Web Controllers\nPlatform / Auth / Documents / Search / Chat / Audit / Connectors]
    WEB --> SVC[Service Layer]

    SVC --> AUTH[Auth Service]
    SVC --> DOC[Document Service]
    SVC --> SEARCH[Search Service]
    SVC --> CHAT[Chat Service]
    SVC --> AUDIT[Audit Service]
    SVC --> CONN[Connector Sync Service]

    DOC --> ING[Ingestion Pipeline\nTika + Chunking + Gemini Embeddings]
    SEARCH --> EMB[Embedding Service\nGemini `text-embedding-004`\n+ hashing fallback]
    CHAT --> RAG[RAG Layer\nPrompt Builder + Gemini Chat\n+ local fallback]

    AUTH --> DB[(PostgreSQL)]
    DOC --> DB
    SEARCH --> DB
    CHAT --> DB
    AUDIT --> DB
    CONN --> DB
    ING --> FS[(Upload Storage)]

    RAG --> GEM[Google Gemini API\nChat + Embeddings]
    EMB --> GEM

    API --> ACT[Actuator / OpenAPI / Trace ID]
```

## Request-Level Component View

```mermaid
flowchart LR
    Client --> Trace[TraceIdFilter]
    Trace --> Jwt[JwtAuthenticationFilter]
    Jwt --> Controller[REST Controller]
    Controller --> Service[Application Service]
    Service --> Repo[Repository / Storage / Helper Services]
    Repo --> DB[(Database)]
    Service --> Response[API Response Envelope]
    Response --> Client
```

