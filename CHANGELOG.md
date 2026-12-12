# Changelog

All notable changes to this project are documented in this file.

## [1.0.0] - 2026-12-12

### Added
- Spring Boot (Java 21) backend with JWT auth, RBAC, PostGIS/Flyway persistence, Redis config, and audit logging.
- FastAPI AI service with deterministic/heuristic endpoints for land-cover classification, change detection, wildlife image classification, vegetation anomaly, fire-risk estimation, and biodiversity trend analysis.
- React + TypeScript + Vite frontend dashboard (map, satellite, biodiversity, fire, ecology, restoration, incidents, admin/audit views).
- Docker Compose for PostGIS and Redis.
- Project documentation, environment template, and MIT license.

### Fixed
- Backend datasource configuration to force UTC timezone for PostgreSQL connections (prevents startup failure on systems reporting `Asia/Calcutta`).
