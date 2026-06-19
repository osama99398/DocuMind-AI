# 08. Deployment View

## Docker Deployment Topology

```mermaid
flowchart TD
    User[Developer / Tester] --> Browser[Browser / API Client]
    Browser --> App[DocuMind AI Container\nSpring Boot App :8080]
    App --> DB[(PostgreSQL 16 + pgvector)]
    App --> Uploads[(Persistent Upload Volume)]
    App --> Gemini[Google Gemini API\nchat + embeddings]

    subgraph Docker Compose
        App
        DB
        Uploads
    end
```

## Container/Runtime View

```mermaid
flowchart LR
    subgraph Host Machine
        Client[Swagger / Postman / Browser]
        Compose[docker compose]
    end

    subgraph App Container
        Jar[Spring Boot fat jar]
        Profile[prod profile]
        Storage[/app/data/uploads/]
    end

    Gemini[(Google Gemini API)]

    subgraph DB Container
        Pg[PostgreSQL 16]
        Vector[vector extension enabled]
        DataVol[(postgres_data volume)]
    end

    Client --> Jar
    Compose --> Jar
    Compose --> Pg
    Jar --> Pg
    Jar --> Storage
    Jar --> Gemini
    Pg --> DataVol
```

## Profile View

```mermaid
flowchart TD
    Default[default profile] --> Dev[dev]
    Runtime[local / IDE] --> Dev
    Compose[Docker Compose] --> Prod[prod]
    Tests[Test suite] --> Test[test]
```

