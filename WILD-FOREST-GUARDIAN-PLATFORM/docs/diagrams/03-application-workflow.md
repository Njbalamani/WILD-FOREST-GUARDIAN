# Application Workflow

```mermaid
flowchart TD
  A[Start services] --> B[User opens frontend]
  B --> C[Login]
  C --> D{JWT valid?}
  D -- No --> C
  D -- Yes --> E[Load dashboard/map/data]
  E --> F[User action: upload image / create record / analyze]
  F --> G[Backend validates + RBAC]
  G --> H{Needs AI?}
  H -- Yes --> I[Call AI service]
  I --> J[Store result + audit]
  H -- No --> J
  J --> K[UI refresh]
```
