# DocuMind AI Running Guide

This guide explains how to run DocuMind AI locally and with Docker, how to verify the application, and how to exercise the most important APIs.

---

## 1. What This Guide Covers

You can use this guide to:

- start the application locally with Maven
- start the full stack with Docker Compose
- build the application jar
- build and run the Docker image manually
- create a user and obtain a JWT
- promote a local user to `ADMIN`
- upload documents and test search/chat flows
- run the test suite
- troubleshoot common setup issues

---

## 2. Prerequisites

### Local Maven run

You need:

- JDK 21
- Maven Wrapper is already included in the repository
- PostgreSQL 16+ if not using Docker

### Docker run

You need:

- Docker Desktop
- Docker Compose support

### Windows shell

Examples below use Windows PowerShell, matching the current project environment.

---

## 3. Important Files

- `pom.xml`
- `src/main/resources/application.properties`
- `src/main/resources/application-dev.properties`
- `src/main/resources/application-prod.properties`
- `src/main/resources/application-test.properties`
- `.env.example`
- `Dockerfile`
- `docker-compose.yml`
- `docker/postgres/init/01-enable-pgvector.sql`

---

## 4. Environment Variables

Key variables:

| Variable | Description | Default |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | active Spring profile | `dev` |
| `DOCUMIND_DB_URL` | JDBC URL | `jdbc:postgresql://localhost:5432/documind` |
| `DOCUMIND_DB_USERNAME` | DB username | `documind` |
| `DOCUMIND_DB_PASSWORD` | DB password | `documind` |
| `DOCUMIND_JWT_SECRET` | JWT signing secret | `change-me-in-prod-change-me-in-prod` |
| `DOCUMIND_LLM_PROVIDER` | answer-generation mode | `google-gemini` |
| `DOCUMIND_LLM_CHAT_MODEL` | Gemini chat model | `gemini-1.5-flash` |
| `DOCUMIND_EMBEDDING_PROVIDER` | embedding mode | `google-gemini` |
| `DOCUMIND_EMBEDDING_MODEL` | embedding model | `text-embedding-004` |
| `DOCUMIND_EMBEDDING_DIMENSIONS` | embedding vector size | `768` |
| `DOCUMIND_LLM_EMBEDDING_MODEL` | compatibility alias for embedding model config | `text-embedding-004` |
| `DOCUMIND_GEMINI_API_KEY` | Gemini API key | empty |
| `DOCUMIND_LLM_API_KEY` | generic fallback LLM key variable | empty |
| `DOCUMIND_LLM_BASE_URL` | optional LLM base URL | empty |
| `DOCUMIND_STORAGE_UPLOAD_DIR` | upload storage path | `./data/uploads` |

For Docker Compose, you can copy values from `.env.example` into a local `.env` file if desired.

If no Gemini API key is configured, the application falls back to built-in deterministic local behavior for both answer generation and embeddings. This keeps local development and tests stable even without external model credentials.

If you previously indexed documents with hashing-based embeddings, re-upload or re-index them after enabling Gemini embeddings so stored chunk vectors match the new provider.

For normal runtime behavior, keep both `DOCUMIND_LLM_PROVIDER` and `DOCUMIND_EMBEDDING_PROVIDER` set to `google-gemini`.

---

## 5. Run with Docker Compose

This is the easiest full-stack option.

It starts:

- PostgreSQL 16 with pgvector enabled
- the DocuMind AI application

### Start the stack

```powershell
docker compose up --build
```

### Available endpoints

- App: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health: `http://localhost:8080/actuator/health`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

### Stop the stack

```powershell
docker compose down
```

### Stop and remove volumes

```powershell
docker compose down -v
```

---

## 6. Run Locally with Maven

Use this if you want to run the app directly from the IDE or terminal.

### Step 1: Start PostgreSQL

You need a database named `documind`.

### Step 2: Set environment variables

```powershell
$env:SPRING_PROFILES_ACTIVE="dev"
$env:DOCUMIND_DB_URL="jdbc:postgresql://localhost:5432/documind"
$env:DOCUMIND_DB_USERNAME="documind"
$env:DOCUMIND_DB_PASSWORD="documind"
$env:DOCUMIND_JWT_SECRET="change-me-in-prod-change-me-in-prod"
$env:DOCUMIND_LLM_PROVIDER="google-gemini"
$env:DOCUMIND_LLM_CHAT_MODEL="gemini-1.5-flash"
$env:DOCUMIND_EMBEDDING_PROVIDER="google-gemini"
$env:DOCUMIND_EMBEDDING_MODEL="text-embedding-004"
$env:DOCUMIND_EMBEDDING_DIMENSIONS="768"
$env:DOCUMIND_GEMINI_API_KEY="<your-gemini-api-key>"
```

### Step 3: Start the application

```powershell
.\mvnw.cmd spring-boot:run
```

---

## 7. Build the Application

### Run tests

```powershell
.\mvnw.cmd test
```

### Build the jar

```powershell
.\mvnw.cmd clean package
```

The generated jar will be created under:

- `target/documindai-0.0.1-SNAPSHOT.jar`

---

## 8. Build and Run the Docker Image Manually

### Build image

```powershell
docker build -t documind-ai:local .
```

### Run image

If PostgreSQL is already available:

```powershell
docker run --rm -p 8080:8080 `
  -e SPRING_PROFILES_ACTIVE=prod `
  -e DOCUMIND_DB_URL=jdbc:postgresql://host.docker.internal:5432/documind `
  -e DOCUMIND_DB_USERNAME=documind `
  -e DOCUMIND_DB_PASSWORD=documind `
  -e DOCUMIND_JWT_SECRET=change-me-in-prod-change-me-in-prod `
  -e DOCUMIND_LLM_PROVIDER=google-gemini `
  -e DOCUMIND_LLM_CHAT_MODEL=gemini-1.5-flash `
  -e DOCUMIND_EMBEDDING_PROVIDER=google-gemini `
  -e DOCUMIND_EMBEDDING_MODEL=text-embedding-004 `
  -e DOCUMIND_EMBEDDING_DIMENSIONS=768 `
  -e DOCUMIND_GEMINI_API_KEY=<your-gemini-api-key> `
  -e DOCUMIND_STORAGE_UPLOAD_DIR=/app/data/uploads `
  documind-ai:local
```

---

## 9. First-Time API Walkthrough

### 9.1 Register a user

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/v1/auth/register" `
  -ContentType "application/json" `
  -Body '{"username":"alice","email":"alice@example.com","password":"Password123"}'
```

### 9.2 Login

```powershell
$login = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/v1/auth/login" `
  -ContentType "application/json" `
  -Body '{"usernameOrEmail":"alice@example.com","password":"Password123"}'

$token = $login.data.accessToken
```

### 9.3 Promote user to admin

Public registration creates `USER` accounts only. To upload documents, promote the user manually.

### If using Docker Compose PostgreSQL

```powershell
docker exec -it documind-db psql -U documind -d documind -c "UPDATE users SET role = 'ADMIN' WHERE email = 'alice@example.com';"
```

### If using a local PostgreSQL instance

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'alice@example.com';
```

Then log in again to get a new token with the updated role.

### 9.4 Upload a document

Example using Swagger UI is the easiest for multipart requests.

You can also use PowerShell with multipart support through .NET APIs or a tool like Postman.

Required endpoint:

- `POST /api/v1/documents`

Required fields:

- `file`
- `title`
- `category`

### 9.5 Search

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/v1/search?query=leave%20policy" `
  -Headers @{ Authorization = "Bearer $token" }
```

### 9.6 Ask a grounded question

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/v1/chat/ask" `
  -ContentType "application/json" `
  -Headers @{ Authorization = "Bearer $token" } `
  -Body '{"question":"How many annual leave days do employees receive?"}'
```

### 9.7 Review audit events

Admin-only endpoint:

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/v1/audit/events?limit=20" `
  -Headers @{ Authorization = "Bearer $token" }
```

### 9.8 List connector extension points

Admin-only endpoint:

```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/v1/connectors" `
  -Headers @{ Authorization = "Bearer $token" }
```

---

## 10. Recommended Developer Workflow

1. run tests
2. start PostgreSQL or Docker Compose
3. run the app
4. register/login
5. promote a user to admin if testing document ingestion
6. upload sample documents
7. validate search and chat grounding
8. inspect audit events for operational visibility

---

## 11. Useful Endpoints Summary

### Public

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `GET /api/v1/platform/info`
- `GET /api/v1/platform/health`
- `POST /api/v1/platform/echo`
- `GET /swagger-ui.html`
- `GET /v3/api-docs`

### Authenticated user

- `GET /api/v1/auth/me`
- `GET /api/v1/search`
- `POST /api/v1/chat/ask`
- `GET /api/v1/chat/sessions`
- `GET /api/v1/chat/sessions/{sessionId}`

### Admin only

- `POST /api/v1/documents`
- `GET /api/v1/documents`
- `GET /api/v1/documents/{id}`
- `DELETE /api/v1/documents/{id}`
- `GET /api/v1/audit/events`
- `GET /api/v1/connectors`
- `POST /api/v1/connectors/{connectorId}/sync`

---

## 12. Data Storage

### Local filesystem

Uploaded files are stored in:

- `data/uploads`

### Docker Compose volumes

- `postgres_data` — PostgreSQL data
- `app_uploads` — uploaded document storage

---

## 13. Troubleshooting

### Java version issues

If Maven reports Java release/version issues, verify Java 21 is active:

```powershell
java -version
.\mvnw.cmd -version
```

### Port conflicts

If `8080` or `5432` is busy, stop the conflicting process or change mappings in `docker-compose.yml`.

### Authentication failures

- ensure you are using a fresh token after role changes
- ensure the `Authorization` header format is `Bearer <token>`

### Upload failures

- verify the file extension is allowed
- verify file size is within configured limits
- ensure the user has the `ADMIN` role

### Empty or weak search/chat results

- If no Gemini API key is configured, both chat generation and embeddings fall back to local deterministic behavior.
- If your documents were indexed before Gemini embeddings were enabled, re-upload or re-index them so stored chunk vectors match `text-embedding-004`.
- Retrieval still uses application-side ranking logic rather than native pgvector similarity queries, so it is not yet equivalent to a production-grade vector database pipeline.

### Audit endpoint access denied

The audit APIs are admin-only by design.

---

## 14. Known Current Limitations

- native pgvector query-based retrieval is not yet implemented
- already indexed hashing-based content is not automatically migrated to Gemini embeddings
- no frontend UI is included
- connectors are extension points only at this stage

---

## 15. Related Documents

- `README.md` — full project overview
- `roadmap.md` — implementation phases and architecture roadmap


