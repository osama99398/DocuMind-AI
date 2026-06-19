# 02. Module Map

## Package Responsibilities

```mermaid
flowchart TD
    APP[org.dev.documindai]

    APP --> AUTH[auth\nregistration / login / refresh]
    APP --> SECURITY[security\nJWT filter / config / principals]
    APP --> DOCUMENT[document\nupload / metadata / chunks / storage]
    APP --> INGESTION[ingestion\ntext extraction / chunking]
    APP --> EMBEDDING[embedding\nGemini + hashing fallback / vector codec]
    APP --> RETRIEVAL[retrieval\nsearch / ranking / vector math]
    APP --> CHAT[chat\nsessions / turns / citations]
    APP --> RAG[rag\nprompt building / Gemini answer generation]
    APP --> AUDIT[audit\naudit trail / admin audit API]
    APP --> CONNECTOR[connector\nconnector registry / sync API]
    APP --> WEB[web\nplatform endpoints / filters]
    APP --> CONFIG[config\nproperties / OpenAPI config]
    APP --> COMMON[common\nAPI envelopes / exceptions]
    APP --> USER[user\nuser entity / repository / role]
```

## Internal Dependency Map

```mermaid
flowchart LR
    AUTH --> USER
    AUTH --> SECURITY
    DOCUMENT --> INGESTION
    DOCUMENT --> EMBEDDING
    DOCUMENT --> AUDIT
    DOCUMENT --> USER
    RETRIEVAL --> DOCUMENT
    RETRIEVAL --> EMBEDDING
    RETRIEVAL --> AUDIT
    CHAT --> RETRIEVAL
    CHAT --> RAG
    CHAT --> AUDIT
    AUDIT --> USER
    CONNECTOR --> AUDIT
    SECURITY --> USER
    WEB --> CONFIG
    AUTH --> COMMON
    DOCUMENT --> COMMON
    RETRIEVAL --> COMMON
    CHAT --> COMMON
    CONNECTOR --> COMMON
    AUDIT --> COMMON
```

