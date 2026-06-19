# DocuMind AI Diagrams

This directory contains the core architecture and flow diagrams for the DocuMind AI project.

All diagrams use Mermaid syntax so they can be rendered in Markdown viewers that support Mermaid, including many modern IDEs and Git platforms.

## Diagram Index

1. [`01-system-overview.md`](./01-system-overview.md)
   - high-level platform architecture
   - major runtime building blocks

2. [`02-module-map.md`](./02-module-map.md)
   - package/module responsibilities
   - internal dependency map

3. [`03-data-model.md`](./03-data-model.md)
   - core database entities
   - relationships between users, documents, chat, and audit tables

4. [`04-auth-flow.md`](./04-auth-flow.md)
   - registration/login/refresh flow
   - request authentication path

5. [`05-document-ingestion-flow.md`](./05-document-ingestion-flow.md)
   - upload, storage, extraction, chunking, embedding, indexing

6. [`06-search-and-rag-flow.md`](./06-search-and-rag-flow.md)
   - semantic search flow
   - grounded answer generation flow

7. [`07-audit-and-connectors.md`](./07-audit-and-connectors.md)
   - audit trail flow
   - connector extension-point flow

8. [`08-deployment-view.md`](./08-deployment-view.md)
   - local Docker deployment
   - runtime/container view

## Notes

- The current runtime defaults to Google Gemini for both chat generation and retrieval embeddings.
- Retrieval embeddings use Gemini `text-embedding-004` with a local hashing fallback when Gemini is unavailable or not configured.
- Answer generation uses Gemini `gemini-1.5-flash` with a grounded local fallback when Gemini is unavailable or not configured.
- PostgreSQL is `pgvector`-ready, but native vector similarity queries are still a future enhancement.
- Connector APIs exist as extension points; no external provider connector is implemented yet.

