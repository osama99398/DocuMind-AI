# 06. Search and RAG Flow

## Semantic Search Flow

```mermaid
sequenceDiagram
    participant User
    participant SearchController
    participant SearchService
    participant Embedder as EmbeddingService
    participant ChunkRepo as DocumentChunkRepository
    participant VectorMath
    participant Audit as AuditService
    participant Gemini as Google Gemini API

    User->>SearchController: GET /api/v1/search?query=...
    SearchController->>SearchService: search(request)
    SearchService->>Embedder: embedQuery(query)
    Embedder->>Gemini: request `text-embedding-004` query embedding
    Gemini-->>Embedder: embedding vector
    SearchService->>ChunkRepo: load indexed chunks
    loop for each candidate chunk
        SearchService->>VectorMath: cosineSimilarity(query, chunk)
    end
    SearchService->>SearchService: apply lexical overlap + threshold + topK
    SearchService-->>SearchController: SearchResponse
    SearchController->>Audit: recordSearchExecuted(...)
    SearchController-->>User: ranked chunk matches
```

## Grounded Chat / RAG Flow

```mermaid
sequenceDiagram
    participant User
    participant ChatController
    participant ChatService
    participant SearchService
    participant PromptBuilder as GroundedPromptBuilder
    participant AnswerGen as AnswerGenerationService
    participant ChatRepo as ChatSession/Turn Repositories
    participant Audit as AuditService
    participant Gemini as Google Gemini API

    User->>ChatController: POST /api/v1/chat/ask
    ChatController->>ChatService: ask(request, actor, traceId)
    ChatService->>ChatRepo: resolve/create session
    ChatService->>SearchService: search(question)
    SearchService-->>ChatService: retrieved matches
    ChatService->>ChatRepo: load recent conversation history
    ChatService->>PromptBuilder: build(question, matches, history)
    PromptBuilder-->>ChatService: grounded prompt
    ChatService->>AnswerGen: generate(answer request)
    AnswerGen->>Gemini: request `gemini-1.5-flash`
    Gemini-->>AnswerGen: answer text
    AnswerGen-->>ChatService: grounded answer
    ChatService->>ChatRepo: persist turn + citations
    ChatService->>Audit: recordChatQuestionAsked(...)
    ChatService-->>ChatController: ChatAskResponse
    ChatController-->>User: answer + citations + session id

    note over SearchService,AnswerGen
        If Gemini is unavailable or not configured,
        runtime falls back to local deterministic behavior.
    end
```

