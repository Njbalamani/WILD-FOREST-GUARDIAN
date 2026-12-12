# Deployment Architecture

```mermaid
flowchart TB
  subgraph DevHost[Local / Single Host]
    FE[Vite dev server :5190]
    BE[Spring Boot :8095]
    AI[FastAPI :8096]
    subgraph Docker
      PG[(PostGIS :55432)]
      RD[(Redis :56379)]
    end
    VOL[(data/uploads + db volumes)]
  end
  FE -->|/api proxy| BE
  BE --> PG
  BE --> RD
  BE --> AI
  BE --> VOL
```

Production (recommended): HTTPS reverse proxy -> frontend/static + backend; private network for DB/Redis/AI; managed secrets.
