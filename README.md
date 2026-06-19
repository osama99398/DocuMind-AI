# DocuMind AI

DocuMind AI is an enterprise knowledge assistant backend that implements a Retrieval Augmented Generation (RAG) workflow for internal company knowledge. It is built with Java 21, Spring Boot 4.1.0, Spring Security, PostgreSQL, Flyway, Apache Tika, and LangChain4j-oriented abstractions, and it now defaults to Google Gemini for both answer generation and embeddings.

The platform is designed to ingest internal documents, break them into searchable chunks, retrieve relevant context for user questions, and return grounded answers with citations. It also includes JWT security, chat/session persistence, audit trails, observability hooks, and extension points for future external knowledge connectors.

---

## 1. What the Project Does

DocuMind AI is intended for enterprise knowledge domains such as:

- HR policies
- employee handbooks
- leave policies
- product documentation
- technical runbooks
- knowledge base articles
- SOPs and internal procedures

Key goals:

- reduce hallucinations by grounding answers in retrieved content
- provide source citations with answers
- secure document and question flows with JWT authentication
- support Docker-based local deployment
- keep the architecture extensible for future vector and connector improvements

---

## 2. Current Project Status

Completed phases:

- Phase 0: baseline project foundation
- Phase 1: platform endpoints and API envelope
- Phase 2: JWT authentication and persistence
- Phase 3: document upload, extraction, chunking, and indexing
- Phase 4: deterministic semantic retrieval
- Phase 5: grounded chat answers with citations and session persistence
- Phase 6: test coverage and quality hardening
- Phase 7: Docker, Compose, and developer deployment docs
- Phase 8: audit trails, observability improvements, and connector extension points

Current implementation notes:

- retrieval now defaults to Google Gemini embeddings via `text-embedding-004`
- the database stack is pgvector-ready, but native pgvector similarity queries are not yet used in application logic
- Google Gemini is now the configured runtime LLM target for both answer generation and embeddings
- when no Gemini API key is configured, the application safely falls back to local deterministic components for both answers and embeddings
- existing documents keep the embedding vectors they were indexed with, so re-upload or re-index older hashing-based content if you want it searched with Gemini embeddings
- connector APIs are present as extension points, but no external provider connector is implemented yet

---

## 3. Feature Summary

Implemented capabilities:

- JWT authentication and role-based authorization
- admin-only document upload, listing, detail fetch, and delete
- document parsing via Apache Tika / PDFBox-backed stack
- text chunking and embedding generation
- semantic search over stored chunks
- grounded chat endpoint with citations
- chat session and turn persistence
- audit trail recording for key operational events
- connector registry/sync extension-point APIs
- Swagger/OpenAPI documentation
- Spring Boot Actuator health/info endpoints
- Docker and Docker Compose support

---

## 4. Technology Stack

### Core platform

- Java 21
- Spring Boot 4.1.0
- Maven Wrapper

### Web / API

- Spring Web MVC
- OpenAPI / Swagger UI via `springdoc-openapi`

### Security

- Spring Security
- JWT (`jjwt`)
- BCrypt password hashing

### Persistence

- Spring Data JPA
- PostgreSQL 16
- Flyway migrations
- H2 for tests

### AI / Retrieval / RAG

- LangChain4j dependencies and abstraction layer
- Google Gemini `gemini-1.5-flash` chat model integration via LangChain4j
- Google Gemini `text-embedding-004` for retrieval embeddings
- deterministic local hashing embedding fallback when Gemini embeddings are unavailable or not configured
- grounded prompt builder and citation-oriented answer generation
- local grounded-answer fallback when Gemini chat generation is unavailable or not configured

### Document processing

- Apache Tika
- Apache PDFBox

### Operations

- SLF4J
- Logback
- Spring Boot Actuator
- request trace IDs with `X-Trace-Id`

### Containerization

- Docker
- Docker Compose
- `pgvector/pgvector:pg16` container image for local database stack

---

## 5. Architecture Overview

High-level flow:

```text
Client / Consumer
        |
        v
Spring Boot REST API
        |
        +--> Auth / JWT / Roles
        +--> Document Management
        +--> Search / Retrieval
        +--> Chat / RAG Orchestration
        +--> Audit / Connector Admin APIs
                 |
                 v
         PostgreSQL + Flyway (+ pgvector-ready DB)
                 ^
                 |
       Tika Extraction / Chunking / Gemini Embedding Pipeline
                  |
                  v
          Google Gemini API (chat + embeddings)
```

Core backend modules:

- `auth` — authentication flows and auth DTOs
- `security` — JWT filter, security config, principals, handlers
- `document` — upload, storage, entities, repositories, admin document APIs
- `ingestion` — text extraction and chunking
- `embedding` — provider-selected embedding generation (`text-embedding-004` + hashing fallback) and vector codec
- `retrieval` — search service, ranking, vector math, search API
- `chat` — session persistence, grounded answers, citations
- `rag` — prompt building and answer generation (`gemini-1.5-flash` + local fallback)
- `audit` — audit event persistence and admin audit API
- `connector` — connector registry and sync extension points
- `common` — API envelopes and exception handling
- `web` — platform endpoints, filters, public-facing adapters

---

## 6. Important APIs

### Platform

- `GET /api/v1/platform/info`
- `GET /api/v1/platform/health`
- `POST /api/v1/platform/echo`

### Authentication

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `GET /api/v1/auth/me`

### Documents

- `POST /api/v1/documents` — admin only
- `GET /api/v1/documents` — admin only
- `GET /api/v1/documents/{id}` — admin only
- `POST /api/v1/documents/{id}/reindex` — admin only
- `DELETE /api/v1/documents/{id}` — admin only

### Retrieval

- `GET /api/v1/search`

### Chat

- `POST /api/v1/chat/ask`
- `GET /api/v1/chat/sessions`
- `GET /api/v1/chat/sessions/{sessionId}`

### Audit

- `GET /api/v1/audit/events` — admin only

### Connectors

- `GET /api/v1/connectors` — admin only
- `POST /api/v1/connectors/{connectorId}/sync` — admin only

All success responses use a standard API envelope. Errors are returned in a structured error format with trace IDs.

---

## 7. Configuration Overview

Primary configuration files:

- `src/main/resources/application.properties`
- `src/main/resources/application-dev.properties`
- `src/main/resources/application-prod.properties`
- `src/main/resources/application-test.properties`

Important environment variables:

| Variable | Purpose | Default |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | `dev` |
| `DOCUMIND_DB_URL` | JDBC connection string | `jdbc:postgresql://localhost:5432/documind` |
| `DOCUMIND_DB_USERNAME` | Database username | `documind` |
| `DOCUMIND_DB_PASSWORD` | Database password | `documind` |
| `DOCUMIND_JWT_SECRET` | JWT signing secret | `change-me-in-prod-change-me-in-prod` |
| `DOCUMIND_LLM_PROVIDER` | answer-generation provider mode | `google-gemini` |
| `DOCUMIND_LLM_CHAT_MODEL` | chat model name | `gemini-1.5-flash` |
| `DOCUMIND_EMBEDDING_PROVIDER` | embedding provider mode | `google-gemini` |
| `DOCUMIND_EMBEDDING_MODEL` | embedding model name | `text-embedding-004` |
| `DOCUMIND_EMBEDDING_DIMENSIONS` | embedding vector size | `768` |
| `DOCUMIND_LLM_EMBEDDING_MODEL` | compatibility alias for embedding model config | `text-embedding-004` |
| `DOCUMIND_GEMINI_API_KEY` | Gemini API key | empty |
| `DOCUMIND_LLM_API_KEY` | generic fallback LLM API key variable | empty |
| `DOCUMIND_LLM_BASE_URL` | optional provider base URL | empty |
| `DOCUMIND_STORAGE_UPLOAD_DIR` | upload storage directory | `./data/uploads` |

`DOCUMIND_EMBEDDING_MODEL` is the primary retrieval embedding setting. `DOCUMIND_LLM_EMBEDDING_MODEL` is still honored as a compatibility alias in configuration.

Important internal config groups:

- `documind.jwt.*`
- `documind.upload.*`
- `documind.storage.*`
- `documind.ingestion.*`
- `documind.embedding.*`
- `documind.llm.*`
- `documind.retrieval.*`
- `documind.audit.*`
- `documind.connector.*`

---

## 8. Database and Persistence

Schema is managed through Flyway migrations in:

- `src/main/resources/db/migration/`

Current persisted areas include:

- users
- documents
- document chunks
- chat sessions
- chat turns
- chat citations
- audit events

Local Docker deployment enables the `vector` extension in PostgreSQL so the database is ready for future native vector retrieval.

---

## 9. Security Model

Roles:

- `ADMIN`
- `USER`

Current access model:

- public access only for selected platform/auth/docs endpoints
- authenticated users can search and chat
- admins can manage documents, inspect audit logs, and use connector admin APIs

Security notes:

- replace `DOCUMIND_JWT_SECRET` before any real deployment
- do not use default database credentials outside local/dev scenarios
- provider-backed LLM credentials should come from environment variables or secret management

---

## 10. Observability and Operations

Operational capabilities currently available:

- trace IDs via `X-Trace-Id`
- structured service logging for auth, ingestion, retrieval, chat, and audit events
- Actuator health and info endpoints
- persisted audit trail for important business/operational events

Examples of audited events:

- document uploaded
- document deleted
- search executed
- chat question asked
- connector sync requested/completed

---

## 11. Local Development and Deployment

This repository supports two main ways to run:

- local Maven run against PostgreSQL
- Docker Compose stack with app + PostgreSQL + pgvector-ready DB

For step-by-step instructions, see:

- `RUNNING_GUIDE.md`

This keeps the main README focused on project understanding while the running guide focuses on execution details.

---

## 12. Testing

The project includes integration and unit test coverage for:

- auth flows
- document upload behavior
- retrieval behavior
- chat grounding behavior
- audit and connector admin flows
- utility/service layers such as chunking, JWT, and prompt generation

Most recent verified checks before this docs refresh:

- Gemini embedding unit tests passed
- application context regression test passed
- representative document and retrieval integration tests passed

Run tests with:

```powershell
.\mvnw.cmd test
```

---

## 13. Project Structure

Important root files:

- `pom.xml`
- `README.md`
- `RUNNING_GUIDE.md`
- `roadmap.md`
- `Dockerfile`
- `docker-compose.yml`
- `.env.example`

Key source locations:

- `src/main/java/org/dev/documindai/`
- `src/main/resources/`
- `src/test/java/org/dev/documindai/`

---

## 14. Known Limitations

- when a Gemini API key is absent, the runtime falls back to local deterministic behavior for both chat generation and embeddings
- no real external document connector implementation exists yet
- no frontend/admin UI is included
- advanced ACL enforcement and multi-tenancy are not implemented

---

## 15. Recommended Next Workstreams

Logical next improvements include:

- first real external connector implementation
- audit dashboard and operational reporting
- stricter production security hardening
- streaming answers and richer conversation features

---

## 16. Supporting Documents

- `RUNNING_GUIDE.md` — execution and deployment guide



