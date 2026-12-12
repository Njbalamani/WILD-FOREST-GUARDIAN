# Data Flow

## Authentication flow
```mermaid
sequenceDiagram
  participant U as User
  participant FE as Frontend
  participant BE as Backend
  participant DB as Postgres
  U->>FE: Enter credentials
  FE->>BE: POST /api/auth/login
  BE->>DB: Load user + verify password
  BE-->>FE: JWT + user profile
  FE->>BE: GET /api/* with Bearer token
  BE->>BE: Validate JWT + role checks
  BE-->>FE: Authorized response
```

## Satellite image analysis flow
```mermaid
sequenceDiagram
  participant U as User
  participant FE as Frontend
  participant BE as Backend
  participant FS as Storage
  participant AI as AI Service
  participant DB as Postgres
  U->>FE: Upload/select image
  FE->>BE: POST /api/satellite-images (multipart)
  BE->>FS: Store file
  BE->>DB: Save metadata
  U->>FE: Run analysis
  FE->>BE: POST /api/satellite-images/{id}/analyze
  BE->>FS: Read image bytes
  BE->>AI: POST /v1/landcover/classify (base64)
  AI-->>BE: JSON result + limitation
  BE->>DB: Persist analysis JSON
  BE-->>FE: Analysis response
```

## Incident/reporting flow
```mermaid
flowchart LR
  A[Field/report input] --> B[POST/PUT /api/incidents]
  B --> C[Validate + RBAC]
  C --> D[(incidents table)]
  B --> E[Audit log]
  B --> F[Optional evidence upload]
  F --> G[(Local storage + incident_evidence)]
  D --> H[Dashboard/Map/Incidents UI]
```
