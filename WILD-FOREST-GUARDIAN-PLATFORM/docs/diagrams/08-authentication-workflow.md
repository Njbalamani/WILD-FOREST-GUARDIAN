# Authentication Workflow

```mermaid
sequenceDiagram
  participant U as User
  participant FE as Frontend
  participant BE as Backend
  participant DB as Postgres
  U->>FE: Submit username/password
  FE->>BE: POST /api/auth/login
  BE->>DB: Find user
  BE->>BE: Verify BCrypt password
  BE-->>FE: JWT + user
  FE->>FE: Store token (localStorage)
  FE->>BE: API request + Authorization: Bearer
  BE->>BE: Validate JWT + role
  alt Unauthorized/expired
    BE-->>FE: 401
    FE->>FE: Clear auth
  else Forbidden
    BE-->>FE: 403
  else OK
    BE-->>FE: 200 JSON
  end
```
