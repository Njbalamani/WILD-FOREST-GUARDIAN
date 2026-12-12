# Wild-Forest-Guardian (Backend)

Spring Boot API for the Wild-Forest-Guardian platform.

## Tech
- Java 21, Spring Boot 3.5.5
- Spring Security (JWT), Spring Data JPA, Validation, Actuator
- PostgreSQL/PostGIS + Flyway
- Redis client config
- OpenAPI (springdoc)

## Run
```bash
# from repo root, start infra first
docker compose -f WILD-FOREST-GUARDIAN-PLATFORM/infra/docker-compose.yml up -d

# run backend
cd backend
mvn spring-boot:run
```

Default URL: `http://localhost:8095`  
Swagger UI: `http://localhost:8095/swagger-ui.html`

## Config
Uses `WFG_*` environment variables (see root `.env.example` and `src/main/resources/application.yml`).
Important: datasource is configured for UTC (`TimeZone=UTC`) to avoid PostgreSQL timezone startup failures on Windows.

## Build / validation
```bash
mvn -DskipTests package
```

## Notes
- Demo data seeding runs only when enabled and DB has no users.
- Uploaded files are stored under `WFG_STORAGE_DIR`.
- See root docs for full API and architecture details.


