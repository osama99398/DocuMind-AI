# 04. Authentication Flow

## Register / Login / Refresh

```mermaid
sequenceDiagram
    participant Client
    participant AuthController
    participant AuthService
    participant UserRepository
    participant PasswordEncoder
    participant JwtService

    Client->>AuthController: POST /api/v1/auth/register
    AuthController->>AuthService: register(request)
    AuthService->>UserRepository: check username/email uniqueness
    AuthService->>PasswordEncoder: encode(password)
    AuthService->>UserRepository: save(user)
    AuthService->>JwtService: generate access token
    AuthService->>JwtService: generate refresh token
    AuthService-->>AuthController: AuthResponse
    AuthController-->>Client: API success response

    Client->>AuthController: POST /api/v1/auth/login
    AuthController->>AuthService: login(request)
    AuthService->>UserRepository: find by username/email
    AuthService->>PasswordEncoder: verify password
    AuthService->>JwtService: generate access token
    AuthService->>JwtService: generate refresh token
    AuthService-->>AuthController: AuthResponse
    AuthController-->>Client: API success response

    Client->>AuthController: POST /api/v1/auth/refresh
    AuthController->>AuthService: refresh(request)
    AuthService->>JwtService: validate refresh token
    AuthService->>UserRepository: load user
    AuthService->>JwtService: generate new access token
    AuthService->>JwtService: generate new refresh token
    AuthService-->>AuthController: AuthResponse
    AuthController-->>Client: API success response
```

## Authenticated Request Path

```mermaid
sequenceDiagram
    participant Client
    participant TraceFilter as TraceIdFilter
    participant JwtFilter as JwtAuthenticationFilter
    participant Security as Spring Security
    participant Controller

    Client->>TraceFilter: HTTP request with/without X-Trace-Id
    TraceFilter->>JwtFilter: attach traceId to request + response
    JwtFilter->>Security: parse Authorization bearer token
    Security->>Controller: authenticated principal available
    Controller-->>Client: secured API response
```

