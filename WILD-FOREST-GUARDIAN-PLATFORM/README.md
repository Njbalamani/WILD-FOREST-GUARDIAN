# WILD-FOREST-GUARDIAN-PLATFORM (Technical Manual)

This is the detailed implementation manual for the `WILD-FOREST-GUARDIAN-PLATFORM/` application (the complete application folder inside this repository).

## 1. Project overview
A demo conservation platform composed of:
- `backend/` - Spring Boot REST API (JWT/RBAC/PostGIS/Flyway)
- `ai-service/` - FastAPI deterministic heuristic analysis service
- `frontend/` - React + TypeScript + Vite dashboard
- `infra/` - Docker Compose for PostGIS + Redis

## 2. Architecture
See:
- [docs/SYSTEM_ARCHITECTURE.md](docs/SYSTEM_ARCHITECTURE.md)
- [docs/TECHNICAL_ARCHITECTURE.md](docs/TECHNICAL_ARCHITECTURE.md)
- [docs/diagrams/](docs/diagrams/)

## 3. Complete directory structure
```text
WILD-FOREST-GUARDIAN-PLATFORM/
├── ai-service/        # FastAPI app, requirements
├── backend/           # Spring Boot source, Flyway migrations, pom.xml
├── frontend/          # React/Vite app
├── infra/             # docker-compose.yml (PostGIS, Redis)
├── docs/              # architecture, API, security, testing, diagrams
├── scripts/           # utility placeholder
├── tests/             # no automated suites committed
└── .env.example
```

## 4. Installation
Prereqs: Java 21+, Maven 3.9+, Node 20+, Python 3.11+, Docker.
```bash
# from repo root
docker compose -f WILD-FOREST-GUARDIAN-PLATFORM/infra/docker-compose.yml up -d
```

## 5. Backend setup
```bash
cd WILD-FOREST-GUARDIAN-PLATFORM/backend
mvn spring-boot:run
```
Runs on `http://localhost:8095`.

## 6. Frontend setup
```bash
cd WILD-FOREST-GUARDIAN-PLATFORM/frontend
npm install
npm run dev
```
Runs on `http://localhost:5190` and proxies `/api` to backend.

## 7. AI service setup
```bash
cd WILD-FOREST-GUARDIAN-PLATFORM/ai-service
python -m venv .venv
# activate venv
pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8096
```

## 8. Database setup
- PostGIS container via `infra/docker-compose.yml`.
- Flyway auto-migrates on backend startup.
- Default local DB: `wildforest` on `localhost:55432`.

## 9. Environment variables
See root `.env.example`. Key vars: `WFG_DB_URL`, `WFG_DB_USER`, `WFG_DB_PASSWORD`, `WFG_JWT_SECRET`, `WFG_AI_URL`, `WFG_STORAGE_DIR`, `WFG_CORS_ORIGINS`, `WFG_DEMO_SEED`.

## 10. API documentation
- [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md)
- Swagger UI (running): `http://localhost:8095/swagger-ui.html`

## 11. Docker setup
Only PostGIS and Redis are containerized by default:
```bash
docker compose -f WILD-FOREST-GUARDIAN-PLATFORM/infra/docker-compose.yml up -d
```

## 12. Testing
```bash
cd WILD-FOREST-GUARDIAN-PLATFORM/backend && mvn -DskipTests package
cd WILD-FOREST-GUARDIAN-PLATFORM/frontend && npm run build
python -m py_compile WILD-FOREST-GUARDIAN-PLATFORM/ai-service/app/main.py
```
No automated unit/integration suites are committed. See [docs/TESTING.md](docs/TESTING.md).

## 13. Troubleshooting
See [docs/TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md). Common issue: PostgreSQL timezone startup error on Windows - fixed by `TimeZone=UTC` datasource config.

## 14. Deployment
See [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

## 15. Security
See [docs/SECURITY.md](docs/SECURITY.md) and root [../SECURITY.md](../SECURITY.md). Never commit secrets.

## 16. License
MIT - see [../LICENSE](../LICENSE).


