# Installation

See root quick start: [../../README.md](../../README.md#installation--setup) and [Deployment](../DEPLOYMENT.md).

## Prerequisites
- Java 21+, Maven 3.9+
- Node.js 20+ / npm
- Python 3.11+
- Docker (PostGIS + Redis)

## Commands (from repo root)
```bash
docker compose -f WILD-FOREST-GUARDIAN-PLATFORM/infra/docker-compose.yml up -d
cd WILD-FOREST-GUARDIAN-PLATFORM/ai-service && pip install -r requirements.txt && uvicorn app.main:app --host 127.0.0.1 --port 8096
cd WILD-FOREST-GUARDIAN-PLATFORM/backend && mvn spring-boot:run
cd WILD-FOREST-GUARDIAN-PLATFORM/frontend && npm install && npm run dev
```

