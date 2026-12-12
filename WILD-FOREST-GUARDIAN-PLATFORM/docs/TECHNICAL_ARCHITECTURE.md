# Technical Architecture

## Frontend (`frontend/`)
- **Stack**: React 19 + TypeScript + Vite (`vite.config.ts` proxies `/api`, `/actuator`, `/swagger-ui`, `/v3` to `http://localhost:8095`).
- **Entry**: `src/main.tsx` mounts `App`.
- **Routing/Auth**: `src/App.tsx` defines routes; `Guard` requires login; `RoleGuard` restricts admin/audit pages. `src/auth.tsx` stores JWT/user in `localStorage`.
- **API layer**: `src/api.ts` adds Bearer token, handles JSON/form uploads, blob downloads, clears auth on 401.
- **UI**: `src/ui.tsx` layout/nav; pages under `src/pages/` (Dashboard, Map, Satellite, Biodiversity, Fire, Ecology, Restoration, Incidents, Admin/Audit).

## Backend (`backend/`)
- **Stack**: Spring Boot 3.5.5, Java 21, Spring Web/Security/Data JPA/Validation/Actuator/Redis, Postgres + PostGIS (Hibernate Spatial + JTS), Flyway, JJWT, springdoc.
- **Entry**: `WildForestGuardianApplication.java`.
- **Config**: `application.yml` binds env vars (`WFG_*`); `AppProperties` typed config; `OpenApiConfig`; `DataSeeder` seeds synthetic demo data on empty DB when enabled.
- **Security**: stateless JWT (`JwtService`), filter (`JwtAuthenticationFilter`), `SecurityConfig` CORS + endpoint rules + JSON 401/403 handlers.
- **Layers**: controllers (`web/*Controller`) -> services (`service/*`) -> repositories (`repo/*`) -> JPA entities (`domain/*`); DTOs in `dto/ApiDtos.java`.
- **Storage**: `StorageService` stores uploaded files under configured local directory.
- **AI integration**: `AiClient` calls FastAPI with base64 payloads and maps failures to API errors.
- **Audit**: `AuditService` records actions to `audit_logs`.

## AI service (`ai-service/`)
- **Stack**: FastAPI + NumPy + Pillow. `scikit-learn` is listed in requirements but core implemented endpoints use deterministic logic.
- **Endpoint style**: `/health`, `/v1/landcover/classify`, `/v1/change-detection/analyze`, `/v1/wildlife/classify`, `/v1/vegetation/anomaly`, `/v1/fire-risk/estimate`, `/v1/biodiversity/trend`.
- **Design**: stateless, returns JSON with labels/scores/notes and explicit limitation message.

## Data/storage
- PostgreSQL/PostGIS for relational + geometry data.
- Redis configured in compose/config.
- Uploaded images/files stored on local filesystem (`WFG_STORAGE_DIR`).

## Error handling & logging
- Backend uses Spring validation + custom `ApiException`/global handler (standard Spring error responses). 
- AI client returns controlled 4xx/503 style errors when AI rejects input or is unavailable.
- Frontend surfaces API error messages; auth cleared on 401.

