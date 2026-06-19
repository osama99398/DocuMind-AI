# 07. Audit and Connectors

## Audit Trail Flow

```mermaid
sequenceDiagram
    participant Service as Business Service
    participant Audit as AuditService
    participant Repo as AuditEventRepository
    participant DB as PostgreSQL

    Service->>Audit: record<Event>(...)
    Audit->>Repo: save(AuditEvent)
    Repo->>DB: insert audit_events row
    Audit-->>Service: completed
```

## Connector Extension-Point Flow

```mermaid
sequenceDiagram
    participant Admin
    participant ConnectorController
    participant SyncService as ConnectorSyncService
    participant Registry as ConnectorRegistryService
    participant Connector as ExternalDocumentConnector
    participant Audit as AuditService

    Admin->>ConnectorController: POST /api/v1/connectors/{id}/sync
    ConnectorController->>SyncService: sync(connectorId, actor, traceId)
    SyncService->>Registry: getConnector(connectorId)
    Registry-->>SyncService: connector implementation
    SyncService->>Audit: recordConnectorSyncRequested(...)
    SyncService->>Connector: sync()
    Connector-->>SyncService: ConnectorSyncResult
    SyncService->>Audit: recordConnectorSyncCompleted(...)
    SyncService-->>ConnectorController: ConnectorSyncResponse
    ConnectorController-->>Admin: API success response
```

## Retry Behavior for Connector Sync

```mermaid
flowchart TD
    Start[Sync Requested] --> Load[Resolve Connector]
    Load --> Attempt[Run Sync Attempt]
    Attempt -->|success| Complete[Return Sync Result]
    Attempt -->|failure| RetryCheck{Attempts Left?}
    RetryCheck -->|yes| Backoff[Sleep Backoff Interval]
    Backoff --> Attempt
    RetryCheck -->|no| Fail[Throw Connector Sync Failure]
```

