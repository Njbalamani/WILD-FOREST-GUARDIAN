# Data Flow (DFD)

## Level 0 - Context
```mermaid
flowchart LR
  User[User] --> System[WILD-FOREST-GUARDIAN-PLATFORM]
  System --> User
  System --> DB[(PostGIS)]
  System --> AI[AI Service]
```

## Level 1 - System
```mermaid
flowchart TB
  U[User] --> FE[Frontend]
  FE --> AUTH[Auth]
  FE --> OPS[Conservation Ops]
  FE --> ANA[Analysis]
  AUTH --> BE[Backend]
  OPS --> BE
  ANA --> BE
  BE --> DB[(DB)]
  BE --> FS[(Files)]
  BE --> AI[AI Service]
```

## Level 2 - AI analysis
```mermaid
flowchart LR
  U[User] --> FE[UI]
  FE --> BE[Backend]
  BE --> FS[(Stored image)]
  BE --> AI[AI endpoint]
  AI --> BE
  BE --> DB[(analysis tables)]
  BE --> FE
```

