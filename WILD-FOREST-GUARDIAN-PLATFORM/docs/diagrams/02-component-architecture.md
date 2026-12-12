# Component Architecture

```mermaid
flowchart LR
  subgraph Frontend
    R[React Router]
    P[Pages]
    API[api.ts]
    AUTH[auth.tsx]
  end
  subgraph Backend
    C[Controllers]
    SV[Services]
    RP[Repositories]
    DM[Domain/DTO]
    CF[Config/Security]
  end
  subgraph AI
    EP[FastAPI Endpoints]
    H[Heuristic Functions]
  end
  R --> P --> API
  AUTH --> API
  API --> C --> SV --> RP --> DM
  CF --> C
  SV --> EP --> H
```
