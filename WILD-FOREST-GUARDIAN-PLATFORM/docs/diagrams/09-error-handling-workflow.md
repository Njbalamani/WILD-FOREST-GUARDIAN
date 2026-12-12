# Error Handling Workflow

```mermaid
flowchart TD
  A[Client request] --> B[Backend validation/security]
  B -->|invalid| C[400/401/403 JSON error]
  B -->|valid| D[Service logic]
  D -->|AI call fails| E[Map to 503/400 ApiException]
  D -->|DB/storage error| F[Handled error / 500]
  D -->|ok| G[200 JSON]
  E --> H[Frontend shows message]
  F --> H
  C --> H
  G --> I[UI updates]
```
