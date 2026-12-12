<div align="center">

# WILD-FOREST-GUARDIAN

### AI-Powered Wildlife Protection, Forest Monitoring & Conservation Platform

<img src="WILD-FOREST-GUARDIAN-PLATFORM/frontend/public/icons.svg" alt="Wild-Forest-Guardian" width="120" />

[![Java](https://img.shields.io/badge/Java-21-2f6f4e?logo=openjdk&logoColor=white)](WILD-FOREST-GUARDIAN-PLATFORM/backend/pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.5-6db33f?logo=springboot&logoColor=white)](WILD-FOREST-GUARDIAN-PLATFORM/backend/pom.xml)
[![React](https://img.shields.io/badge/React-19-149eca?logo=react&logoColor=white)](WILD-FOREST-GUARDIAN-PLATFORM/frontend/package.json)
[![FastAPI](https://img.shields.io/badge/FastAPI-AI%20Service-009688?logo=fastapi&logoColor=white)](WILD-FOREST-GUARDIAN-PLATFORM/ai-service/requirements.txt)
[![PostGIS](https://img.shields.io/badge/PostgreSQL-PostGIS-336791?logo=postgresql&logoColor=white)](WILD-FOREST-GUARDIAN-PLATFORM/infra/docker-compose.yml)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

**[Overview](#project-introduction)** · **[Features](#key-features)** · **[Architecture](#system-architecture)** · **[Install](#installation-guide)** · **[API](#api-documentation)** · **[Docs](WILD-FOREST-GUARDIAN-PLATFORM/docs/README.md)** · **[Security](#security-architecture)**

</div>

---

## Complete Application Location

The complete working application is inside **[WILD-FOREST-GUARDIAN-PLATFORM/](WILD-FOREST-GUARDIAN-PLATFORM/)**.

### [Explore Complete Project Documentation](WILD-FOREST-GUARDIAN-PLATFORM/README.md)

## Project Introduction

**WILD-FOREST-GUARDIAN** is a full-stack conservation operations platform that brings forest geospatial data, wildlife observations, imagery analysis, fire-risk workflows, incidents, and restoration tracking into one role-based system.

### Problem
Conservation teams often work with disconnected tools for map data, incident reports, field observations, camera captures, and environmental signals. That fragmentation slows response and weakens auditability.

### Why this project
This repository demonstrates a practical, inspectable platform for conservation monitoring workflows: authenticated APIs, geospatial storage, a dashboard UI, and an explainable AI/analytics microservice with explicit limitations.

### Objectives
- Centralize conservation records and operational workflows.
- Provide map/dashboard visibility for field and admin teams.
- Support role-based access and audit trails.
- Integrate image/risk/trend analysis through a dedicated service.
- Keep setup reproducible with documented local deployment.

### Intended users
- Conservation admins/officers
- Wildlife researchers
- Field officers
- Auditors/reviewers

### Technical innovation (actual)
- PostGIS-backed conservation domain model.
- Separate AI microservice for analysis endpoints.
- Evidence/incident/audit workflow in one backend.
- Transparent heuristic AI outputs (limitation included in responses).

### Practical applications
- Demo/portfolio conservation operations system.
- Foundation for integrating validated ML models and real sensor feeds.

> **Status note:** This is a working demo with seeded synthetic data. AI endpoints are deterministic heuristics, not validated production detection models.

## Key Features

### Implemented (code-verified)
| Category | Capability |
|---|---|
| AI-powered capabilities | Land-cover image analysis, before/after change detection, vegetation anomaly scoring, fire-risk estimation, biodiversity trend analysis, wildlife image heuristic classification |
| Wildlife protection | Species catalog, observation records, sensitive-location masking by role, observation image upload/classification |
| Forest monitoring | Forest regions/zones/observation points, satellite image records, map overview GeoJSON |
| Environmental intelligence | Environmental metrics storage, vegetation anomaly endpoint, fire-risk assessment records |
| Detection & alerts | Incident creation/status tracking, evidence/notes, fire response actions (in-app workflow; no SMS/email/push) |
| Dashboard functionality | Summary dashboard, map, satellite, biodiversity, fire, ecology, restoration, incidents, users/audit pages |
| Security | JWT auth, RBAC, BCrypt passwords, CORS config, security headers, audit logs |
| Reporting & analytics | Audit log API/UI, dashboard metrics, trend/risk analysis responses |

### Planned / not implemented
- Real trained CV/ML models and accuracy benchmarks
- Live camera/sensor ingestion, SMS/email/push alerts
- Automated satellite ingestion pipelines
- CI/CD and production-grade observability

## Technology Stack

| Layer | Technologies (actual) |
|---|---|
| Frontend | React 19, TypeScript, Vite, React Router, Leaflet/React-Leaflet |
| Backend | Java 21, Spring Boot 3.5.5, Spring Web/Security/Data JPA/Validation/Actuator, JJWT, springdoc |
| AI/ML | Python, FastAPI, NumPy, Pillow, scikit-learn (dependency), deterministic heuristic logic |
| Database | PostgreSQL + PostGIS (Hibernate Spatial/JTS, Flyway migrations) |
| Infra/DevOps | Docker Compose (PostGIS, Redis), local storage, Maven, npm |
| Testing | Maven build/package, Vite production build, TypeScript build (no automated unit tests committed) |

## System Architecture

```mermaid
flowchart LR
  U[User Browser] --> FE[React Frontend :5190]
  FE -->|/api + JWT| BE[Spring Boot API :8095]
  BE --> DB[(PostGIS :55432)]
  BE --> R[(Redis :56379)]
  BE --> FS[(Local Upload Storage)]
  BE --> AI[FastAPI AI Service :8096]
```

More: [System Architecture](WILD-FOREST-GUARDIAN-PLATFORM/docs/SYSTEM_ARCHITECTURE.md) · [Diagrams](WILD-FOREST-GUARDIAN-PLATFORM/docs/diagrams/)

## Application Workflow

```mermaid
flowchart TD
  A[Login] --> B[JWT issued]
  B --> C[Open dashboard/map/module]
  C --> D[Create/upload/query data]
  D --> E{Analysis needed?}
  E -- Yes --> F[Backend calls AI service]
  F --> G[Persist result + audit]
  E -- No --> G
  G --> H[UI renders updated state]
```

## Data Flow Diagrams
- [DFD Level 0/1/2](WILD-FOREST-GUARDIAN-PLATFORM/docs/diagrams/05-data-flow.md)
- [AI Pipeline](WILD-FOREST-GUARDIAN-PLATFORM/docs/diagrams/04-ai-processing-pipeline.md)

## Installation Guide

### Prerequisites
- Java 21+, Maven 3.9+
- Node.js 20+ and npm
- Python 3.11+
- Docker Desktop / Docker Engine

### Clone
```bash
git clone https://github.com/Njbalamani/WILD-FOREST-GUARDIAN.git
cd WILD-FOREST-GUARDIAN
```

### 1. Start infrastructure (PostGIS + Redis)
```bash
docker compose -f WILD-FOREST-GUARDIAN-PLATFORM/infra/docker-compose.yml up -d
```

### 2. Start AI service
```bash
cd WILD-FOREST-GUARDIAN-PLATFORM/ai-service
python -m venv .venv
# Windows: .venv\Scripts\activate
# macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8096
```

### 3. Start backend
```bash
cd WILD-FOREST-GUARDIAN-PLATFORM/backend
mvn spring-boot:run
```

### 4. Start frontend
```bash
cd WILD-FOREST-GUARDIAN-PLATFORM/frontend
npm install
npm run dev
```

## Environment Configuration

Use [.env.example](.env.example) (also copied to `WILD-FOREST-GUARDIAN-PLATFORM/.env.example`). Never commit real secrets.

| Variable | Purpose | Example | Required |
|---|---|---|---|
| `WFG_DB_URL` | JDBC URL (PostGIS) | `jdbc:postgresql://localhost:55432/wildforest?TimeZone=UTC` | Yes |
| `WFG_DB_USER` / `WFG_DB_PASSWORD` | DB credentials | `wildforest` / `change-me` | Yes |
| `WFG_JWT_SECRET` | JWT signing secret (>=32 bytes) | `replace-with-random-secret...` | Yes |
| `WFG_AI_URL` | AI service base URL | `http://localhost:8096` | Yes |
| `WFG_STORAGE_DIR` | Upload storage path | `./data/uploads` | Yes |
| `WFG_CORS_ORIGINS` | Allowed frontend origins | `http://localhost:5190` | Yes |
| `WFG_DEMO_SEED` | Seed demo data on empty DB | `true` (local only) | No |
| `WFG_DEMO_*_PASSWORD` | Demo user passwords (local seed) | `change-me` | No |

## Running the Application

| Service | Dev command | URL |
|---|---|---|
| Frontend | `npm run dev` (in `WILD-FOREST-GUARDIAN-PLATFORM/frontend`) | http://localhost:5190 |
| Backend | `mvn spring-boot:run` (in `WILD-FOREST-GUARDIAN-PLATFORM/backend`) | http://localhost:8095 |
| AI service | `uvicorn app.main:app --host 127.0.0.1 --port 8096` | http://localhost:8096 |
| PostGIS/Redis | `docker compose -f WILD-FOREST-GUARDIAN-PLATFORM/infra/docker-compose.yml up -d` | 55432 / 56379 |

Demo users are created only when DB is empty and seeding is enabled. Credentials come from env/config; change defaults outside local demo.

## API Documentation

| Method | Endpoint | Description | Auth |
|---|---|---|---:|
| POST | `/api/auth/login` | Login, returns JWT | No |
| GET | `/api/auth/me` | Current user profile | Yes |
| GET | `/api/dashboard/summary` | Dashboard metrics | Yes |
| GET/POST | `/api/forests`, `/api/zones`, `/api/species`, `/api/incidents` | Core CRUD/list endpoints | Yes |
| POST | `/api/satellite-images/{id}/analyze` | Land-cover analysis | Yes |
| POST | `/api/satellite-images/change-detection` | Before/after change analysis | Yes |
| POST | `/api/ai/fire-risk-estimate` | Fire-risk estimate | Yes |

Full map: [API Documentation](WILD-FOREST-GUARDIAN-PLATFORM/docs/API_DOCUMENTATION.md). Swagger UI when running: `http://localhost:8095/swagger-ui.html`.

## Database Architecture

- PostgreSQL + PostGIS, managed by Flyway (`WILD-FOREST-GUARDIAN-PLATFORM/backend/src/main/resources/db/migration/`).
- Core entities: users, forests/zones/points, species/observations/camera traps, satellite images/analyses, fire/ecology, restoration/field ops, incidents/evidence/notes, audit logs.
- ER diagram: [06-database-er.md](WILD-FOREST-GUARDIAN-PLATFORM/docs/diagrams/06-database-er.md)

## AI Architecture

- Separate FastAPI service (`WILD-FOREST-GUARDIAN-PLATFORM/ai-service/app/main.py`).
- Deterministic heuristic endpoints for land cover, change detection, vegetation anomaly, fire risk, biodiversity trend, wildlife image token heuristic.
- Responses include explicit limitation text.
- Details: [AI/ML Documentation](WILD-FOREST-GUARDIAN-PLATFORM/docs/AI_ML_DOCUMENTATION.md)

## Security Architecture

- JWT stateless auth + RBAC roles.
- BCrypt password hashing.
- Env-based secrets and CORS allowlist.
- Upload size limits and controlled local storage.
- Sensitive observation location masking.
- Audit logging.
- See: [Security](WILD-FOREST-GUARDIAN-PLATFORM/docs/SECURITY.md)

## Project Screenshots

No fabricated screenshots are included. The UI can be captured locally after running the stack.

| View | Status |
|---|---|
| Dashboard / Map / Satellite / Biodiversity / Fire / Incidents | Run locally and capture real screenshots into `WILD-FOREST-GUARDIAN-PLATFORM/docs/images/` |

## Complete Project Structure

```text
WILD-FOREST-GUARDIAN-PLATFORM/
├── README.md                         # GitHub landing page (this file)
├── LICENSE                           # MIT
├── CONTRIBUTING.md
├── CODE_OF_CONDUCT.md
├── SECURITY.md
├── CHANGELOG.md
├── .env.example
├── .gitignore
└── WILD-FOREST-GUARDIAN-PLATFORM/             # Main project
    ├── README.md                     # Technical manual
    ├── ai-service/                   # FastAPI heuristic AI service
    ├── backend/                      # Spring Boot API (Java 21)
    ├── frontend/                     # React + Vite UI
    ├── infra/docker-compose.yml      # PostGIS + Redis
    ├── docs/                         # Docs + Mermaid diagrams
    ├── scripts/
    └── tests/
```

## Testing

No automated unit/integration test suites are committed. Validation performed:

| Check | Result |
|---|---|
| `mvn -DskipTests package` (backend) | PASS |
| `npm run build` (frontend) | PASS |
| Python compile (`ai-service/app/main.py`) | PASS |
| Docker compose config (`infra/docker-compose.yml`) | PASS |

Details: [Testing](WILD-FOREST-GUARDIAN-PLATFORM/docs/TESTING.md)

## Deployment Guide

- Local: Docker Compose + run AI/backend/frontend separately.
- Production baseline: HTTPS reverse proxy, managed Postgres/Redis, secret manager, disable demo seed, private AI service.
- See: [Deployment](WILD-FOREST-GUARDIAN-PLATFORM/docs/DEPLOYMENT.md) and [deployment diagram](WILD-FOREST-GUARDIAN-PLATFORM/docs/diagrams/07-deployment-architecture.md)

## Performance & Monitoring

- Spring Actuator health/info/metrics exposed (health details restricted).
- Stateless JWT API; Redis/PostGIS infrastructure available.
- Logging via Spring/FastAPI defaults.
- No production monitoring stack bundled.

## Roadmap

| Status | Item |
|---|---|
| Completed | Core backend API, RBAC, PostGIS schema, React dashboard, AI heuristic service, docs |
| In progress | Documentation hardening and repo structure standardization |
| Planned | Automated tests/CI, validated ML models, real sensor/camera ingestion, notifications, production observability |

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

MIT License - [LICENSE](LICENSE) (Copyright (c) 2026 N J Bala Manikantan).

## Acknowledgements

Spring Boot, React, FastAPI, PostgreSQL/PostGIS, Redis, Leaflet, Vite, and the open-source ecosystem.

## Author

**N J Bala Manikantan**  
GitHub: https://github.com/Njbalamani  
Repository: https://github.com/Njbalamani/WILD-FOREST-GUARDIAN

---

<div align="center">

**Wild-Forest-Guardian** - AI-powered conservation operations demo platform.  
[Back to top](#wild-forest-guardian)

</div>




