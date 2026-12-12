# System Architecture

```mermaid
flowchart TB
  U[Conservation User / Admin] --> B[Browser]
  B --> FE[Frontend\nReact + Vite + TypeScript]
  FE -->|REST /api + JWT| BE[Backend\nSpring Boot 3.5 / Java 21]
  BE --> SEC[Security\nJWT + RBAC + Validation]
  BE --> SVC[Domain Services]
  SVC --> DB[(PostgreSQL + PostGIS)]
  SVC --> CACHE[(Redis)]
  SVC --> STORE[(Local file storage)]
  SVC -->|Base64 JSON| AI[AI Service\nFastAPI heuristics]
  AI --> SVC
  SVC --> AUD[(Audit Logs)]
```

Notes: AI service is internal/demo and unauthenticated by itself; backend enforces auth.

