# AI Processing Pipeline

```mermaid
flowchart LR
  IN[Image/metrics input] --> API[Backend API]
  API --> B64[Read bytes / encode base64]
  B64 --> AI[FastAPI endpoint]
  AI --> P[Preprocess/compute heuristic]
  P --> R[JSON score + label + limitation]
  R --> API
  API --> DB[(Persist analysis JSON)]
  API --> UI[Return to frontend]
```

Note: heuristic/demo pipeline, not trained ML.
