# System Architecture

## High-level architecture
```mermaid
flowchart TB
  subgraph Client
    B[Browser]
  end
  subgraph Frontend[frontend/ React + Vite]
    R[Routes/Pages]
    A[API client]
  end
  subgraph Backend[backend/ Spring Boot]
    C[Controllers]
    S[Services]
    SEC[JWT Security + RBAC]
    JPA[JPA Repositories]
  end
  subgraph Data
    PG[(PostgreSQL + PostGIS)]
    RD[(Redis)]
    ST[(Local file storage)]
  end
  subgraph AI[ai-service/ FastAPI]
    H[Heuristic analysis endpoints]
  end

  B --> R --> A -->|/api + Bearer JWT| C
  C --> SEC
  C --> S --> JPA --> PG
  S --> ST
  S --> RD
  S -->|HTTP JSON/base64| H
```

## Component responsibilities
- **Frontend**: login, role-aware navigation, dashboards, CRUD forms, map rendering, API calls.
- **Backend**: validation, authz, business rules, persistence, audit logging, file storage, AI orchestration.
- **AI service**: stateless image/risk/trend computations returning JSON + explicit limitation.
- **PostGIS**: relational + geometry storage.
- **Redis**: configured dependency (cache-ready infra; caching not a primary feature in code paths reviewed).

## Deployment view (local)
```mermaid
flowchart LR
  Dev[Developer machine] --> FE[Frontend :5190]
  Dev --> BE[Backend :8095]
  Dev --> AI[AI service :8096]
  Dev --> DC[Docker Compose]
  DC --> PG[PostGIS :55432]
  DC --> RD[Redis :56379]
  FE -->|proxy /api| BE
  BE --> PG
  BE --> RD
  BE --> AI
```

